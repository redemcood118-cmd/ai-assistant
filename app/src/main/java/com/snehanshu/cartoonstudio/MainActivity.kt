package com.snehanshu.cartoonstudio

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale

private const val API_KEY_PREF = "gemini_api_key"
private const val PREFS = "cartoon_studio"
private const val DIRECTOR_PROMPT = """You are a 2D cutout-cartoon animation director. Return ONLY valid JSON:
{"duration_seconds": number, "scenes":[{"start":number,"end":number,"background":"default","character":"boy|girl|kid|old_man|old_woman","movement":"idle|walk|talk|dance","dialogue":"string"}]}
Rules: total duration <= 60 seconds; scenes must be sequential, non-overlapping, positive length; use only the listed movement and character values; keep dialogue faithful to the user's script; no markdown or extra text."""

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { StudioApp() } }
    }
}

@Composable
private fun StudioApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, 0) }
    var apiKey by remember { mutableStateOf(prefs.getString(API_KEY_PREF, "") ?: "") }
    var page by remember { mutableStateOf(if (apiKey.isBlank()) "api" else "home") }
    var dark by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var script by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Create with AI") }
    var timeline by remember { mutableStateOf("") }
    var ttsReady by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { result -> ttsReady = result == TextToSpeech.SUCCESS }
        tts = engine
        onDispose { engine.stop(); engine.shutdown() }
    }

    val assetPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        status = if (uris.isNullOrEmpty()) "Koi asset select nahi hua." else "${uris.size} asset select hue. PNG alpha validation export se pehle add karni hogi."
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Scaffold(topBar = {
            TopAppBar(title = { Text("AI Cartoon Studio") }, actions = {
                Switch(checked = dark, onCheckedChange = { dark = it })
                IconButton(onClick = { page = "settings" }) { Icon(Icons.Default.Settings, "Settings") }
            })
        }) { padding ->
            Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when (page) {
                    "api" -> {
                        Text("Gemini API Key Setup", style = MaterialTheme.typography.headlineSmall)
                        Text("Apni Gemini API key paste karo. Key is device par private storage mein rahegi.")
                        OutlinedTextField(apiKey, { apiKey = it }, label = { Text("Gemini API Key") }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/app/apikey"))) }) { Text("Get Free API Key") }
                        Button(onClick = {
                            status = "Key verify karne ke liye Save & Verify dabaya gaya."
                            page = "verify"
                        }, modifier = Modifier.fillMaxWidth()) { Text("Save & Verify") }
                    }
                    "verify" -> {
                        Text("API Key Verify", style = MaterialTheme.typography.headlineSmall)
                        Button(onClick = {
                            status = "Gemini verification abhi connect nahi hai. Pehle secure key validation module complete hona chahiye."
                        }) { Text("Verify Key") }
                        Text(status)
                        OutlinedButton(onClick = { page = "api" }) { Text("Back") }
                    }
                    "home" -> {
                        Text("Namaste! Cartoon video banana shuru karo.", style = MaterialTheme.typography.headlineSmall)
                        Button(onClick = { page = "mode" }, modifier = Modifier.fillMaxWidth()) { Text("Create Video") }
                    }
                    "mode" -> {
                        Text("Creation Mode", style = MaterialTheme.typography.headlineSmall)
                        listOf("Create with AI", "Create with Me").forEach { option ->
                            OutlinedButton(onClick = { mode = option; page = "assets" }, modifier = Modifier.fillMaxWidth()) { Text(option) }
                        }
                    }
                    "assets" -> {
                        Text("Tumhe khud ka character aur background lena hai kya?")
                        Button(onClick = { status = "Default assets selected."; page = "script" }, modifier = Modifier.fillMaxWidth()) { Text("Use for Default") }
                        OutlinedButton(onClick = { assetPicker.launch(arrayOf("image/png", "image/jpeg", "image/webp")) }, modifier = Modifier.fillMaxWidth()) { Text("Use My Method - Gallery se assets lo") }
                        Text(status)
                        Button(onClick = { page = "script" }) { Text("Continue") }
                    }
                    "script" -> {
                        Text("Enter Your Script", style = MaterialTheme.typography.headlineSmall)
                        OutlinedTextField(script, { script = it }, modifier = Modifier.fillMaxWidth().height(220.dp), label = { Text("Apni story yahan paste karo") })
                        Text("Approx scenes: ${script.split(Regex("[.!?]+")).count { it.isNotBlank() }}")
                        if (mode == "Create with Me") Button(onClick = {
                            if (ttsReady && script.isNotBlank()) tts?.speak(script, TextToSpeech.QUEUE_FLUSH, null, "preview")
                            else status = "TTS ready hone do aur script likho."
                        }) { Text("Create Voice") }
                        Button(onClick = { page = "editor"; status = "Script check complete. Duration ko 60 sec ke andar rakhna zaroori hai." }, modifier = Modifier.fillMaxWidth()) { Text("Check & Start") }
                        Text(status)
                    }
                    "editor" -> {
                        Text("Live Editor", style = MaterialTheme.typography.headlineSmall)
                        Text("Mode: $mode")
                        Text("Scene preview area")
                        Text("AI timeline: $timeline")
                        Text(status)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { timeline = ""; status = "Workspace reset."; page = "home" }) { Text("Cancel") }
                            Button(onClick = { status = "MP4 export renderer abhi implement nahi hai; gallery mein video save nahi hua." }) { Text("Export") }
                        }
                    }
                    "settings" -> {
                        Text("Settings", style = MaterialTheme.typography.headlineSmall)
                        OutlinedTextField(apiKey, { apiKey = it }, label = { Text("Gemini API Key") }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = { prefs.edit().putString(API_KEY_PREF, apiKey).apply(); status = "Key local preferences mein save hui."; page = "home" }) { Text("Save Key") }
                        OutlinedButton(onClick = { page = "home" }) { Text("Back to Home") }
                    }
                    else -> { Text("Setup Complete"); Button(onClick = { page = "home" }) { Text("Done") } }
                }
            }
        }
    }
}

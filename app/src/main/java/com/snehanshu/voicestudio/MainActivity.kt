package com.snehanshu.voicestudio

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.content.ContentValues
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager

private val Ink = Color(0xFF172033)
private val Muted = Color(0xFF718096)
private val Accent = Color(0xFF536DFE)
private val Page = Color(0xFFF7F8FC)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ready by mutableStateOf(false)
    private var voices by mutableStateOf<List<Voice>>(emptyList())
    private var status by mutableStateOf("Preparing speech engine…")
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Screen() }
        // Initialize optional phone TTS after the UI is installed.
        try {
            tts = TextToSpeech(applicationContext, this)
        } catch (error: Exception) {
            ready = false
            status = "Phone TTS is unavailable. Check Android Text-to-Speech settings."
        }
    }
    override fun onInit(result: Int) {
        runOnUiThread {
            try {
                ready = result == TextToSpeech.SUCCESS
                if (ready) {
                    voices = tts?.voices
                        ?.sortedWith(compareByDescending<Voice> { it.quality }.thenBy { it.locale.displayName })
                        ?: emptyList()
                    status = if (voices.isEmpty()) {
                        "No voices found. Install voice data in Android Text-to-Speech settings."
                    } else {
                        "Phone TTS is ready"
                    }
                } else {
                    ready = false
                    status = "Text-to-Speech could not start. The app is still available."
                }
            } catch (error: Exception) {
                ready = false
                voices = emptyList()
                status = "Unable to load phone voices. The app is still available."
            }
        }
    }
    private fun speak(name: String, text: String, realisticMode: Boolean = false) {
        if (!ready || text.isBlank()) {
            status = "Phone TTS is not ready. Check the Text-to-Speech settings."
            return
        }
        try {
            val requested = voices.firstOrNull { it.name == name }
            val chosen = if (realisticMode && requested != null) {
                val group = when {
                    isFemaleVoice(requested) -> voices.filter { isFemaleVoice(it) }
                    isMaleVoice(requested) -> voices.filter { isMaleVoice(it) }
                    else -> voices
                }
                group.maxWithOrNull(compareBy<Voice> { it.quality }
                    .thenBy { if (it.isNetworkConnectionRequired) 1 else 0 }) ?: requested
            } else requested
            chosen?.let { tts?.voice = it }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voice-preview")
            if (realisticMode && chosen != null) {
                status = "Realistic Mode: using the highest-quality available " +
                    (if (chosen.isNetworkConnectionRequired) "online" else "offline") + " voice."
            }
        } catch (error: Exception) {
            status = "Voice preview failed. Please try another installed voice."
        }
    }

    @Composable private fun Screen() {
        var tab by remember { mutableIntStateOf(0) }
        var realisticMode by remember { mutableStateOf(getPreferences(MODE_PRIVATE).getBoolean("realistic_mode", false)) }
        var female by remember { mutableStateOf(getPreferences(MODE_PRIVATE).getString("female", "") ?: "") }
        var male by remember { mutableStateOf(getPreferences(MODE_PRIVATE).getString("male", "") ?: "") }
        var sample by remember { mutableStateOf("Hello, can you hear my voice?") }
        var testChoice by remember { mutableStateOf("female") }
        val detectedFemale = voices.filter { isFemaleVoice(it) }
        val detectedMale = voices.filter { isMaleVoice(it) }
        // Android engines do not consistently expose gender metadata in voice names.
        // Keep the picker usable by showing every installed voice as a fallback.
        val femaleList = (detectedFemale.ifEmpty { voices }).distinctBy { it.name }
        val maleList = (detectedMale.ifEmpty { voices }).distinctBy { it.name }

        MaterialTheme(colorScheme = lightColorScheme(primary = Accent, background = Page, surface = Color.White)) {
            Scaffold(containerColor = Page, bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(tab == 0, { tab = 0 }, icon = { Icon(Icons.Rounded.RecordVoiceOver, null) }, label = { Text("Home") })
                    NavigationBarItem(tab == 1, { tab = 1 }, icon = { Icon(Icons.Rounded.Security, null) }, label = { Text("Permissions") })
                }
            }) { pad ->
                LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item {
                        Spacer(Modifier.height(14.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(26.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(Color(0xFF243B75), Color(0xFF536DFE), Color(0xFF7B61D1))))
                                    .padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("VOICE STUDIO", color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(if (tab == 0) "Your voice.\nYour style." else "Your controls.\nYour choice.", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    if (tab == 0) "Create a clean, natural listening experience with your installed phone voices."
                                    else "Manage optional app permissions from one simple place.",
                                    color = Color.White.copy(alpha = 0.88f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                                        Text(if (ready) "TTS READY" else "CHECKING TTS", color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                                        Text(if (realisticMode) "REALISTIC ON" else "REALISTIC OFF", color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    if (tab == 0) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("REALISTIC MODE", color = Ink, fontWeight = FontWeight.Bold)
                                            Text("Use the best available voice quality for both Female and Male.", color = Muted, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Switch(checked = realisticMode, onCheckedChange = {
                                            realisticMode = it
                                            getPreferences(MODE_PRIVATE).edit().putBoolean("realistic_mode", it).apply()
                                        })
                                    }
                                    Text("1. Select default voices", color = Ink, fontWeight = FontWeight.Bold)
                                    Text("When ON, the app automatically chooses the highest-rated available voice in the selected gender group. Online voices need internet; actual sound quality depends on your phone's TTS engine and installed voice data.", color = Muted, style = MaterialTheme.typography.bodySmall)
                                    Text("FEMALE VOICE", color = Accent, fontWeight = FontWeight.Bold)
                                    VoicePicker(femaleList, female, { female = it }, { speak(it, sample, realisticMode) })
                                    Text("MALE VOICE", color = Accent, fontWeight = FontWeight.Bold)
                                    VoicePicker(maleList, male, { male = it }, { speak(it, sample, realisticMode) })
                                    Button(onClick = { getPreferences(MODE_PRIVATE).edit().putString("female", female).putString("male", male).apply() }, modifier = Modifier.fillMaxWidth(), enabled = female.isNotBlank() && male.isNotBlank()) { Text("Save Selection") }
                                }
                            }
                        }
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("2. Text to speech", color = Ink, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(sample, { sample = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Enter text") }, minLines = 3)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(testChoice == "female", { testChoice = "female" }, label = { Text("Female") })
                                        FilterChip(testChoice == "male", { testChoice = "male" }, label = { Text("Male") })
                                    }
                                    Button(onClick = { speak(if (testChoice == "female") female else male, sample, realisticMode) }, enabled = ready && sample.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Test Voice") }
                                    Button(onClick = { saveText(sample) }, enabled = sample.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(6.dp)); Text("Save Text") }
                                    Text(status, color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("3. Floating panel", color = Ink, fontWeight = FontWeight.Bold)
                                    Text("Open a compact text-to-speech panel above other apps.", color = Muted, style = MaterialTheme.typography.bodySmall)
                                    Button(onClick = {
                                        if (!Settings.canDrawOverlays(this@MainActivity)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                                        else startService(Intent(this@MainActivity, FloatingVoiceService::class.java).putExtra("female", female).putExtra("male", male).putExtra("realistic_mode", realisticMode))
                                    }, modifier = Modifier.fillMaxWidth()) { Text("Get Started") }
                                }
                            }
                        }
                    } else {
                        item { PermissionCard("Display over other apps", "Required for the floating panel.", Settings.canDrawOverlays(this@MainActivity), "Get Permission") { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) } }
                        item { PermissionCard("Notifications", "Optional service status notifications. No promotional notifications are sent.", Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED, "Get Permission") { if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) } }
                        item { Text("This build does not request microphone, SMS, call-log, or broad storage access. Shizuku integration is not included.", color = Muted, style = MaterialTheme.typography.bodySmall) }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }

    private fun saveText(text: String) {
        if (text.isBlank()) return
        try {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "VoiceStudio-" + System.currentTimeMillis() + ".txt")
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
            }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri == null) { status = "Could not save text."; return }
            contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            status = "Text saved in Downloads."
        } catch (_: Exception) { status = "Save failed. Please try again." }
    }

    private fun isFemaleVoice(voice: Voice): Boolean { val n = voice.name.lowercase(); return n.contains("female") || n.contains("woman") || n.contains("fem") || n.contains("#f") || n.contains("_f_") || n.contains("-f-") }
    private fun isMaleVoice(voice: Voice): Boolean { val n = voice.name.lowercase(); if (n.contains("female") || n.contains("woman") || n.contains("fem")) return false; return n.contains("male") || n.contains("man") || n.contains("masc") || n.contains("#m") || n.contains("_m_") || n.contains("-m-") }

    @Composable private fun VoicePicker(list: List<Voice>, selected: String, onSelect: (String) -> Unit, onTest: (String) -> Unit) {
        var expanded by remember { mutableStateOf(false) }
        Column {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(list.firstOrNull { it.name == selected }?.let { "${it.locale.displayName} • ${it.name}" } ?: if (list.isEmpty()) "No installed voices found" else "Choose an installed voice", maxLines = 2)
                Spacer(Modifier.weight(1f)); Icon(Icons.Rounded.ArrowDropDown, null)
            }
            if (expanded) {
                AlertDialog(
                    onDismissRequest = { expanded = false },
                    title = { Text("Choose an installed voice") },
                    text = {
                        if (list.isEmpty()) {
                            Text("No installed voices were found. Add voice data in Android Text-to-Speech settings.")
                        } else {
                            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                                items(list.size) { index ->
                                    val voice = list[index]
                                    TextButton(
                                        onClick = { onSelect(voice.name); expanded = false },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("${voice.locale.displayName} — ${voice.name}", color = Ink)
                                            Text(
                                                "Quality ${voice.quality} • " + if (voice.isNetworkConnectionRequired) "Online voice" else "Offline voice",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Muted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { expanded = false }) { Text("Close") } }
                )
            }
            if (selected.isNotBlank()) TextButton(onClick = { onTest(selected) }) { Icon(Icons.Rounded.PlayCircle, null); Text("Test selected voice") }
        }
    }
    @Composable private fun PermissionCard(title: String, description: String, granted: Boolean, action: String, onClick: () -> Unit) {
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(if (granted) "Granted" else "Not granted", color = if (granted) Color(0xFF16845B) else Muted, style = MaterialTheme.typography.labelSmall)
                }
                Text(description, color = Muted, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = onClick) { Text(action) }
            }
        }
    }
    override fun onDestroy() { tts?.stop(); tts?.shutdown(); super.onDestroy() }
}

package com.snehanshu.voicestudio

import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val Blue = Color(0xFF3267E3)
private val Navy = Color(0xFF172746)
private val Muted = Color(0xFF71809A)
private val Back = Color(0xFFF4F7FC)
private data class SoundItem(val uri: String, val name: String)

class MainActivity : ComponentActivity() {
    private var player: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SoundBoxScreen() }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun SoundBoxScreen() {
        val context = LocalContext.current
        val prefs = remember { getSharedPreferences("soundbox_library", MODE_PRIVATE) }
        val sounds = remember {
            mutableStateListOf<SoundItem>().apply {
                prefs.getString("items", "").orEmpty().split("|").filter { it.isNotBlank() }.forEach { record ->
                    val p = record.split(":", limit = 2)
                    if (p.size == 2) try {
                        add(SoundItem(
                            String(Base64.decode(p[0], Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8),
                            String(Base64.decode(p[1], Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
                        ))
                    } catch (_: Exception) { }
                }
            }
        }
        var playingUri by remember { mutableStateOf<String?>(null) }
        var pendingUri by remember { mutableStateOf<String?>(null) }
        var nameInput by remember { mutableStateOf("") }
        var deleteTarget by remember { mutableStateOf<SoundItem?>(null) }
        var message by remember { mutableStateOf("Your sounds stay on this device.") }

        fun saveLibrary() {
            val raw = sounds.joinToString("|") { item ->
                val u = Base64.encodeToString(item.uri.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP)
                val n = Base64.encodeToString(item.name.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP)
                u + ":" + n
            }
            prefs.edit().putString("items", raw).apply()
        }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                try { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
                pendingUri = uri.toString()
                nameInput = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')?.substringBeforeLast('.')?.ifBlank { "My Sound" } ?: "My Sound"
            }
        }

        DisposableEffect(Unit) {
            onDispose { player?.release(); player = null }
        }

        MaterialTheme(colorScheme = lightColorScheme(primary = Blue, background = Back, surface = Color.White)) {
            Scaffold(
                containerColor = Back,
                topBar = {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(15.dp), color = Blue.copy(alpha = .10f)) {
                            Icon(Icons.Rounded.GraphicEq, null, tint = Blue, modifier = Modifier.padding(11.dp).size(26.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("SoundBox", color = Navy, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Your personal sound library", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                        Surface(shape = CircleShape, color = Color.White) {
                            Icon(Icons.Rounded.OfflineBolt, "Offline", tint = Blue, modifier = Modifier.padding(10.dp))
                        }
                    }
                },
                floatingActionButton = {
                    ExtendedFloatingActionButton(
                        onClick = { picker.launch(arrayOf("audio/*")) },
                        containerColor = Blue, contentColor = Color.White,
                        icon = { Icon(Icons.Rounded.Add, null) }, text = { Text("Add Voice", fontWeight = FontWeight.SemiBold) }
                    )
                }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Navy) {
                        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("YOUR AUDIO SPACE", color = Color.White.copy(alpha = .68f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(7.dp))
                                Text(sounds.size.toString() + if (sounds.size == 1) " saved sound" else " saved sounds", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text("Import audio and give every sound a name.", color = Color.White.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
                            }
                            Icon(Icons.Rounded.LibraryMusic, null, tint = Color.White, modifier = Modifier.size(42.dp))
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("My Sounds", color = Navy, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("Tap to play / pause", color = Muted, style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.height(12.dp))
                    if (sounds.isEmpty()) {
                        Surface(Modifier.fillMaxWidth().weight(1f), shape = RoundedCornerShape(24.dp), color = Color.White) {
                            Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Surface(shape = CircleShape, color = Blue.copy(alpha = .09f)) {
                                    Icon(Icons.Rounded.LibraryAdd, null, tint = Blue, modifier = Modifier.padding(20.dp).size(38.dp))
                                }
                                Spacer(Modifier.height(16.dp))
                                Text("No sounds added yet", color = Navy, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                Text("Tap Add Voice to choose an audio file from your phone.", color = Muted, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(sounds, key = { it.uri }) { item ->
                                val active = playingUri == item.uri
                                Surface(
                                    Modifier.fillMaxWidth().combinedClickable(
                                        onClick = {
                                            if (playingUri == item.uri && player?.isPlaying == true) {
                                                player?.pause()
                                                message = "Paused: " + item.name
                                            } else if (playingUri == item.uri && player != null) {
                                                try { player?.start(); message = "Playing: " + item.name } catch (_: Exception) { message = "Could not resume this audio." }
                                            } else {
                                                try {
                                                    player?.release()
                                                    player = MediaPlayer().apply {
                                                        setDataSource(context, Uri.parse(item.uri))
                                                        setOnCompletionListener { playingUri = null; message = "Finished: " + item.name }
                                                        prepare()
                                                        start()
                                                    }
                                                    playingUri = item.uri
                                                    message = "Playing: " + item.name
                                                } catch (_: Exception) {
                                                    player?.release(); player = null; playingUri = null
                                                    message = "Unable to play this audio file."
                                                }
                                            }
                                        },
                                        onLongClick = { deleteTarget = item }
                                    ),
                                    shape = RoundedCornerShape(18.dp), color = Color.White
                                ) {
                                    Row(Modifier.padding(horizontal = 15.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = RoundedCornerShape(13.dp), color = if (active) Blue else Blue.copy(alpha = .09f)) {
                                            Icon(if (active && player?.isPlaying == true) Icons.Rounded.Equalizer else Icons.Rounded.MusicNote, null, tint = if (active) Color.White else Blue, modifier = Modifier.padding(12.dp).size(22.dp))
                                        }
                                        Spacer(Modifier.width(13.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(item.name, color = Navy, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(if (active && player?.isPlaying == true) "Now playing" else "Audio file", color = Muted, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Icon(if (active && player?.isPlaying == true) Icons.Rounded.PauseCircleFilled else Icons.Rounded.PlayCircleFilled, null, tint = Blue, modifier = Modifier.size(31.dp))
                                    }
                                }
                            }
                        }
                    }
                    Text(message, color = Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        }

        pendingUri?.let { uri ->
            AlertDialog(
                onDismissRequest = { pendingUri = null },
                title = { Text("Name your sound", color = Navy, fontWeight = FontWeight.Bold) },
                text = { OutlinedTextField(nameInput, { nameInput = it }, label = { Text("Sound name") }, singleLine = true) },
                confirmButton = {
                    TextButton(onClick = {
                        if (nameInput.isNotBlank()) {
                            sounds.add(SoundItem(uri, nameInput.trim()))
                            saveLibrary()
                            message = "Added: " + nameInput.trim()
                        }
                        pendingUri = null
                    }, enabled = nameInput.isNotBlank()) { Text("Add") }
                },
                dismissButton = { TextButton(onClick = { pendingUri = null }) { Text("Cancel") } }
            )
        }

        deleteTarget?.let { item ->
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                title = { Text("Delete sound?") },
                text = { Text("Remove " + item.name + " from your SoundBox library? The original phone file will not be deleted.") },
                confirmButton = {
                    TextButton(onClick = {
                        if (playingUri == item.uri) { player?.release(); player = null; playingUri = null }
                        sounds.remove(item)
                        saveLibrary()
                        message = "Removed: " + item.name
                        deleteTarget = null
                    }) { Text("Delete", color = Color(0xFFD04455)) }
                },
                dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
            )
        }
    }
}

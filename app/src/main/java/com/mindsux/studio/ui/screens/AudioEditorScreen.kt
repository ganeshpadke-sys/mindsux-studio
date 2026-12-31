package com.mindsux.studio.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.mindsux.studio.ui.theme.BlueAccent
import com.mindsux.studio.ui.theme.DangerRed
import com.mindsux.studio.ui.theme.ObsidianBg
import com.mindsux.studio.ui.theme.PurplePrimary
import com.mindsux.studio.ui.theme.SurfaceBorder
import com.mindsux.studio.ui.theme.SurfaceDark
import com.mindsux.studio.ui.theme.SurfaceElevated
import com.mindsux.studio.ui.theme.TextSecondary
import com.mindsux.studio.ui.viewmodel.EditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioEditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val timeline by viewModel.timeline.collectAsState()
    val selectedAudioId by viewModel.selectedAudioId.collectAsState()
    val isRecording by viewModel.isRecordingVoice.collectAsState()
    val amplitude by viewModel.recordingAmplitude.collectAsState()

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.importAudioUris(uris, isVoiceover = false)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startVoiceoverRecording()
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                title = { Text("Audio & Voiceover Mixer", color = Color.White, fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { audioPicker.launch(arrayOf("audio/mpeg", "audio/mp4", "audio/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.AudioFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Music")
                }

                Button(
                    onClick = {
                        if (isRecording) {
                            viewModel.stopVoiceoverRecording()
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) viewModel.startVoiceoverRecording()
                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecording) DangerRed else BlueAccent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = null,
                        tint = if (isRecording) Color.White else Color.Black
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (isRecording) "Stop Rec" else "Record Voice",
                        color = if (isRecording) Color.White else Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isRecording) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceElevated)
                        .padding(12.dp)
                ) {
                    Text("Recording Voiceover...", color = DangerRed, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { amplitude.coerceIn(0.05f, 1f) },
                        color = DangerRed,
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(timeline.audioTracks, key = { it.id }) { audio ->
                    val isSel = audio.id == selectedAudioId
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceDark)
                            .border(
                                width = if (isSel) 2.dp else 1.dp,
                                color = if (isSel) BlueAccent else SurfaceBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { viewModel.selectAudio(audio.id) }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(audio.displayName, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${if (audio.isVoiceover) "Voiceover" else "Music"} • ${audio.effectiveDurationMs / 1000f}s",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            IconButton(onClick = { viewModel.deleteAudioClip(audio.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed)
                            }
                        }

                        // Waveform Canvas
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianBg)
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            val samples = audio.waveformSamples.ifEmpty { List(48) { 0.4f } }
                            val step = size.width / samples.size
                            samples.forEachIndexed { idx, amp ->
                                val h = size.height * amp.coerceIn(0.08f, 1f) * audio.volume.coerceIn(0.2f, 1.2f)
                                drawLine(
                                    color = if (audio.isVoiceover) PurplePrimary else BlueAccent,
                                    start = Offset(idx * step, size.height),
                                    end = Offset(idx * step, (size.height - h).coerceAtLeast(0f)),
                                    strokeWidth = (step * 0.65f).coerceAtLeast(2f)
                                )
                            }
                        }

                        Text("Volume: ${(audio.volume * 100).toInt()}%", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = audio.volume,
                            onValueChange = { viewModel.updateAudioClip(audio.copy(volume = it)) },
                            valueRange = 0f..1.5f
                        )

                        Text(
                            "Fade In: ${audio.fadeInMs}ms  |  Fade Out: ${audio.fadeOutMs}ms",
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.weight(1f)) {
                                Slider(
                                    value = audio.fadeInMs.toFloat(),
                                    onValueChange = { viewModel.updateAudioClip(audio.copy(fadeInMs = it.toLong())) },
                                    valueRange = 0f..2500f
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                Slider(
                                    value = audio.fadeOutMs.toFloat(),
                                    onValueChange = { viewModel.updateAudioClip(audio.copy(fadeOutMs = it.toLong())) },
                                    valueRange = 0f..2500f
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.mindsux.studio.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindsux.studio.data.model.ExportResolution
import com.mindsux.studio.data.model.ExportSettings
import com.mindsux.studio.media.ExportState
import com.mindsux.studio.media.MediaMetadataHelper
import com.mindsux.studio.ui.theme.BlueAccent
import com.mindsux.studio.ui.theme.DangerRed
import com.mindsux.studio.ui.theme.ObsidianBg
import com.mindsux.studio.ui.theme.PurplePrimary
import com.mindsux.studio.ui.theme.SuccessGreen
import com.mindsux.studio.ui.theme.SurfaceBorder
import com.mindsux.studio.ui.theme.SurfaceDark
import com.mindsux.studio.ui.theme.TextSecondary
import com.mindsux.studio.ui.viewmodel.EditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appSettings by viewModel.appSettings.collectAsState()
    val timeline by viewModel.timeline.collectAsState()
    val exportState by viewModel.exportState.collectAsState()

    var resolution by remember { mutableStateOf(appSettings.defaultResolution) }
    var fps by remember { mutableIntStateOf(appSettings.defaultFps) }
    var includeWatermark by remember { mutableStateOf(timeline.watermarkEnabled) }
    val freeMb = remember { MediaMetadataHelper.getAvailableStorageMb(context) }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg),
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.resetExportState()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                title = { Text("Export Video (MP4)", color = Color.White, fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceDark)
                    .border(1.dp, SurfaceBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Canvas: ${timeline.aspectRatio.label}", color = BlueAccent, fontWeight = FontWeight.Bold)
                Text("Codec: H.264 Video + AAC Audio (MP4)", color = TextSecondary)
                Text("Available Storage: ${freeMb} MB", color = if (freeMb < 200) DangerRed else TextSecondary)

                Text("Resolution", color = Color.White, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExportResolution.entries.forEach { res ->
                        FilterChip(
                            selected = resolution == res,
                            onClick = { resolution = res },
                            label = { Text(res.label) }
                        )
                    }
                }

                Text("Frame Rate", color = Color.White, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(30, 60).forEach { targetFps ->
                        FilterChip(
                            selected = fps == targetFps,
                            onClick = { fps = targetFps },
                            label = { Text("$targetFps FPS") }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Include MindSuX Watermark", color = Color.White)
                    Switch(checked = includeWatermark, onCheckedChange = { includeWatermark = it })
                }
            }

            when (val state = exportState) {
                ExportState.Idle -> {
                    Button(
                        onClick = {
                            viewModel.startExport(
                                ExportSettings(
                                    resolution = resolution,
                                    fps = fps,
                                    includeWatermark = includeWatermark
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start Export", fontWeight = FontWeight.Bold)
                    }
                }

                is ExportState.Exporting -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceDark)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(state.statusMessage, color = Color.White, fontWeight = FontWeight.SemiBold)
                        LinearProgressIndicator(
                            progress = { state.progress },
                            color = PurplePrimary,
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                        OutlinedButton(
                            onClick = { viewModel.cancelExport() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cancel Export", color = DangerRed)
                        }
                    }
                }

                is ExportState.Completed -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceDark)
                            .border(1.dp, SuccessGreen, RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                            Text("Export Complete & Saved to Gallery!", color = SuccessGreen, fontWeight = FontWeight.Bold)
                        }
                        Text("File: ${state.outputFile.name}", color = TextSecondary)
                        Button(
                            onClick = {
                                val intent = viewModel.createShareIntent(state.outputFile)
                                context.startActivity(Intent.createChooser(intent, "Share MindSuX Video"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BlueAccent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = Color.Black)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share Video", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                is ExportState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceDark)
                            .border(1.dp, DangerRed, RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Export Failed", color = DangerRed, fontWeight = FontWeight.Bold)
                        Text(state.message, color = TextSecondary)
                        Button(
                            onClick = { viewModel.resetExportState() },
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Try Again")
                        }
                    }
                }
            }
        }
    }
}

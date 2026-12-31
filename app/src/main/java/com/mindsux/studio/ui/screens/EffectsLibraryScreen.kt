package com.mindsux.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindsux.studio.data.model.TransitionType
import com.mindsux.studio.data.model.VideoEffectType
import com.mindsux.studio.ui.theme.BlueAccent
import com.mindsux.studio.ui.theme.ObsidianBg
import com.mindsux.studio.ui.theme.PurplePrimary
import com.mindsux.studio.ui.theme.SurfaceBorder
import com.mindsux.studio.ui.theme.SurfaceDark
import com.mindsux.studio.ui.theme.TextSecondary
import com.mindsux.studio.ui.viewmodel.EditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EffectsLibraryScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit
) {
    val timeline by viewModel.timeline.collectAsState()
    val selectedClip = viewModel.getSelectedClip()
    var intensity by remember(selectedClip?.id) {
        mutableFloatStateOf(selectedClip?.effectIntensity ?: 0.6f)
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
                title = { Text("Effects & Transitions", color = Color.White, fontWeight = FontWeight.Bold) }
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
            if (selectedClip == null) {
                Text("Add a video or image clip to apply effects.", color = TextSecondary)
            } else {
                Text(
                    text = "Target Clip: ${selectedClip.displayName}",
                    color = BlueAccent,
                    fontWeight = FontWeight.Bold
                )

                Text("Effect Intensity: ${(intensity * 100).toInt()}%", color = TextSecondary)
                Slider(value = intensity, onValueChange = { intensity = it }, valueRange = 0.1f..1.0f)

                Text("Cinematic Video Effects", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                VideoEffectType.entries.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { effect ->
                            val isSel = selectedClip.effectType == effect
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) PurplePrimary.copy(alpha = 0.22f) else SurfaceDark)
                                    .border(
                                        width = if (isSel) 2.dp else 1.dp,
                                        color = if (isSel) PurplePrimary else SurfaceBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.updateClipEffect(effect, intensity) }
                                    .padding(14.dp)
                            ) {
                                Text(effect.label, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text("Clip Transitions", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                TransitionType.entries.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { tr ->
                            val isSel = selectedClip.transitionIn == tr
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) BlueAccent.copy(alpha = 0.2f) else SurfaceDark)
                                    .border(
                                        width = if (isSel) 2.dp else 1.dp,
                                        color = if (isSel) BlueAccent else SurfaceBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.updateClipTransition(tr) }
                                    .padding(14.dp)
                            ) {
                                Text(tr.label, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

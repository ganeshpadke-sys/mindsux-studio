package com.mindsux.studio.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindsux.studio.data.model.FontFamilyOption
import com.mindsux.studio.data.model.TextAlignOption
import com.mindsux.studio.data.model.TextAnimationType
import com.mindsux.studio.data.model.TextOverlayItem
import com.mindsux.studio.ui.theme.BlueAccent
import com.mindsux.studio.ui.theme.DangerRed
import com.mindsux.studio.ui.theme.ObsidianBg
import com.mindsux.studio.ui.theme.PurplePrimary
import com.mindsux.studio.ui.theme.SurfaceBorder
import com.mindsux.studio.ui.theme.SurfaceDark
import com.mindsux.studio.ui.theme.TextSecondary
import com.mindsux.studio.ui.viewmodel.EditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit
) {
    val timeline by viewModel.timeline.collectAsState()
    val selectedTextId by viewModel.selectedTextId.collectAsState()
    val playheadMs by viewModel.playheadMs.collectAsState()

    val existing = timeline.textOverlays.find { it.id == selectedTextId }

    var textValue by remember(existing?.id) { mutableStateOf(existing?.text ?: "") }
    var fontSizeSp by remember(existing?.id) { mutableFloatStateOf(existing?.fontSizeSp ?: 26f) }
    var selectedColor by remember(existing?.id) { mutableLongStateOf(existing?.colorHex ?: 0xFFFFFFFF) }
    var selectedFont by remember(existing?.id) { mutableStateOf(existing?.fontFamily ?: FontFamilyOption.DEVANAGARI_BOLD) }
    var selectedAlign by remember(existing?.id) { mutableStateOf(existing?.alignment ?: TextAlignOption.CENTER) }
    var selectedAnim by remember(existing?.id) { mutableStateOf(existing?.animation ?: TextAnimationType.WORD_HIGHLIGHT) }
    var isWordByWord by remember(existing?.id) { mutableStateOf(existing?.isWordByWord ?: false) }
    var posY by remember(existing?.id) { mutableFloatStateOf(existing?.posY ?: 0.65f) }
    var durationMs by remember(existing?.id) {
        mutableFloatStateOf(((existing?.endTimeMs ?: (playheadMs + 3000L)) - (existing?.startTimeMs ?: playheadMs)).toFloat().coerceAtLeast(500f))
    }

    val srtPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) viewModel.importSrtUri(uri)
    }

    val colorSwatches = listOf(0xFFFFFFFF, 0xFFFACC15, 0xFFA855F7, 0xFF38BDF8, 0xFFEF4444, 0xFF10B981)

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
                title = { Text("Text & Captions (हिंदी/मराठी/EN)", color = Color.White, fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = textValue,
                onValueChange = { textValue = it },
                label = { Text("Enter English, हिंदी or मराठी text") },
                minLines = 2,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = SurfaceBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Quick Motivational Snippets (Marathi / Hindi / English)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "स्वतःवर विश्वास ठेवा!" to FontFamilyOption.DEVANAGARI_BOLD,
                    "हार मत मानो, लगे रहो।" to FontFamilyOption.DEVANAGARI_BOLD,
                    "DISCIPLINE > MOTIVATION" to FontFamilyOption.SANS_BOLD
                ).forEach { (sample, font) ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            textValue = sample
                            selectedFont = font
                        },
                        label = { Text(sample) }
                    )
                }
            }

            Text("Font Family", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontFamilyOption.entries.forEach { font ->
                    FilterChip(
                        selected = selectedFont == font,
                        onClick = { selectedFont = font },
                        label = { Text(font.label) }
                    )
                }
            }

            Text("Text Color", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                colorSwatches.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (selectedColor == hex) 3.dp else 1.dp,
                                color = if (selectedColor == hex) BlueAccent else Color.White.copy(alpha = 0.3f),
                                shape = CircleShape
                            )
                            .clickable { selectedColor = hex }
                    )
                }
            }

            Text("Size: ${fontSizeSp.toInt()}sp  |  Vertical Pos: ${(posY * 100).toInt()}%", color = TextSecondary)
            Slider(value = fontSizeSp, onValueChange = { fontSizeSp = it }, valueRange = 16f..48f)
            Slider(value = posY, onValueChange = { posY = it }, valueRange = 0.12f..0.88f)

            Text("Duration: ${durationMs.toLong() / 1000f}s", color = TextSecondary)
            Slider(value = durationMs, onValueChange = { durationMs = it }, valueRange = 500f..15000f)

            Text("Alignment", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextAlignOption.entries.forEach { align ->
                    FilterChip(
                        selected = selectedAlign == align,
                        onClick = { selectedAlign = align },
                        label = { Text(align.label) }
                    )
                }
            }

            Text("Animation", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextAnimationType.entries.forEach { anim ->
                    FilterChip(
                        selected = selectedAnim == anim,
                        onClick = { selectedAnim = anim },
                        label = { Text(anim.label) }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Word-by-Word Highlight", color = Color.White)
                Switch(checked = isWordByWord, onCheckedChange = { isWordByWord = it })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (textValue.isNotBlank()) {
                            val start = existing?.startTimeMs ?: playheadMs
                            val item = (existing ?: TextOverlayItem(text = textValue)).copy(
                                text = textValue,
                                startTimeMs = start,
                                endTimeMs = start + durationMs.toLong(),
                                fontSizeSp = fontSizeSp,
                                colorHex = selectedColor,
                                fontFamily = selectedFont,
                                alignment = selectedAlign,
                                animation = selectedAnim,
                                isWordByWord = isWordByWord,
                                posY = posY
                            )
                            viewModel.addOrUpdateText(item)
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (existing != null) "Update Text" else "Add to Timeline", fontWeight = FontWeight.Bold)
                }

                if (existing != null) {
                    IconButton(
                        onClick = {
                            viewModel.deleteText(existing.id)
                            onBack()
                        }
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed)
                    }
                }
            }

            OutlinedButton(
                onClick = { srtPicker.launch(arrayOf("application/x-subrip", "text/plain", "*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Subtitles, contentDescription = null, tint = BlueAccent)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Import .SRT Subtitles", color = Color.White)
            }

            if (timeline.textOverlays.isNotEmpty()) {
                Text("All Captions (${timeline.textOverlays.size})", color = Color.White, fontWeight = FontWeight.Bold)
                timeline.textOverlays.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceDark)
                            .border(1.dp, SurfaceBorder, RoundedCornerShape(10.dp))
                            .clickable { viewModel.selectText(item.id) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.text, color = Color.White, maxLines = 1)
                            Text(
                                "${item.startTimeMs / 1000f}s - ${item.endTimeMs / 1000f}s • ${item.animation.label}",
                                color = TextSecondary,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        IconButton(onClick = { viewModel.deleteText(item.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed)
                        }
                    }
                }
            }
        }
    }
}

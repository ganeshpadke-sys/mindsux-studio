package com.mindsux.studio.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.mindsux.studio.data.model.ColorFilterPreset
import com.mindsux.studio.data.model.TextAnimationType
import com.mindsux.studio.data.model.VideoClip
import com.mindsux.studio.data.model.VideoEffectType
import com.mindsux.studio.ui.theme.BlueAccent
import com.mindsux.studio.ui.theme.DangerRed
import com.mindsux.studio.ui.theme.ObsidianBg
import com.mindsux.studio.ui.theme.PurplePrimary
import com.mindsux.studio.ui.theme.SurfaceBorder
import com.mindsux.studio.ui.theme.SurfaceDark
import com.mindsux.studio.ui.theme.SurfaceElevated
import com.mindsux.studio.ui.theme.TextSecondary
import com.mindsux.studio.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.delay
import kotlin.math.sin

private enum class EditorToolSheet {
    NONE, TRIM, SPEED, TRANSFORM, CROP, ADJUST, KEYFRAME, TEMPLATES
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoEditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit,
    onOpenMediaImport: () -> Unit,
    onOpenAudioEditor: () -> Unit,
    onOpenTextEditor: () -> Unit,
    onOpenEffectsLibrary: () -> Unit,
    onOpenExport: () -> Unit
) {
    val context = LocalContext.current
    val project by viewModel.currentProject.collectAsState()
    val timeline by viewModel.timeline.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val canRedo by viewModel.canRedo.collectAsState()
    val playheadMs by viewModel.playheadMs.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val selectedClipId by viewModel.selectedClipId.collectAsState()
    val timelineZoom by viewModel.timelineZoom.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()
    val reverseProgress by viewModel.reverseProgress.collectAsState()

    var activeSheet by remember { mutableStateOf(EditorToolSheet.NONE) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    // Determine active clip at playhead
    val activeClipInfo = remember(timeline.clips, playheadMs) {
        var cursor = 0L
        var result: Triple<VideoClip, Long, Int>? = null
        for (i in timeline.clips.indices) {
            val c = timeline.clips[i]
            val dur = c.effectiveDurationMs
            if (playheadMs in cursor..(cursor + dur)) {
                result = Triple(c, playheadMs - cursor, i)
                break
            }
            cursor += dur
        }
        result ?: timeline.clips.firstOrNull()?.let { Triple(it, 0L, 0) }
    }

    // ExoPlayer for video clip playback
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    // Sync ExoPlayer when active clip changes
    val currentActiveClip = activeClipInfo?.first
    LaunchedEffect(currentActiveClip?.id, currentActiveClip?.uriString, currentActiveClip?.trimStartMs, currentActiveClip?.trimEndMs) {
        if (currentActiveClip != null && !currentActiveClip.isImage) {
            val item = MediaItem.Builder()
                .setUri(Uri.parse(currentActiveClip.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(currentActiveClip.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(currentActiveClip.trimEndMs.coerceAtLeast(currentActiveClip.trimStartMs + 200L))
                        .build()
                )
                .build()
            exoPlayer.setMediaItem(item)
            exoPlayer.prepare()
            exoPlayer.volume = currentActiveClip.volume
            exoPlayer.setPlaybackSpeed(currentActiveClip.speed)
            if (isPlaying) exoPlayer.play() else exoPlayer.pause()
        } else {
            exoPlayer.pause()
        }
    }

    LaunchedEffect(isPlaying, currentActiveClip?.id) {
        if (currentActiveClip != null && !currentActiveClip.isImage) {
            if (isPlaying) exoPlayer.play() else exoPlayer.pause()
        }
    }

    // Timeline playback ticker
    LaunchedEffect(isPlaying, timeline.totalDurationMs) {
        while (isPlaying) {
            delay(40L)
            val next = playheadMs + 40L
            if (next >= timeline.totalDurationMs) {
                viewModel.setPlaying(false)
                viewModel.setPlayhead(0L)
            } else {
                viewModel.setPlayhead(next)
            }
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg),
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.saveCurrentProject(silent = true)
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                title = {
                    Text(
                        text = project?.name ?: "Editor",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    IconButton(onClick = { viewModel.undo() }, enabled = canUndo) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (canUndo) Color.White else TextSecondary.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(onClick = { viewModel.redo() }, enabled = canRedo) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = if (canRedo) Color.White else TextSecondary.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(onClick = { viewModel.saveCurrentProject(silent = false) }) {
                        Icon(Icons.Default.Save, contentDescription = "Save", tint = BlueAccent)
                    }
                    Button(
                        onClick = {
                            viewModel.saveCurrentProject(silent = true)
                            onOpenExport()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (reverseProgress != null) {
                LinearProgressIndicator(
                    progress = { reverseProgress ?: 0f },
                    color = BlueAccent,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 1. TOP: VIDEO PREVIEW CANVAS
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.46f)
                    .background(Color.Black)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(timeline.aspectRatio.ratio)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF05050A))
                        .border(1.dp, SurfaceBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (currentActiveClip == null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Empty Timeline", color = TextSecondary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = onOpenMediaImport,
                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                            ) {
                                Text("Import Video / Photo")
                            }
                        }
                    } else {
                        val localMs = activeClipInfo?.second ?: 0L
                        val dur = currentActiveClip.effectiveDurationMs.coerceAtLeast(1L)
                        val progress = (localMs.toFloat() / dur).coerceIn(0f, 1f)
                        val effectScale = when (currentActiveClip.effectType) {
                            VideoEffectType.ZOOM_IN -> 1f + 0.2f * currentActiveClip.effectIntensity * progress
                            VideoEffectType.ZOOM_OUT -> 1f + 0.2f * currentActiveClip.effectIntensity * (1f - progress)
                            else -> 1f
                        }
                        val shakeX = if (currentActiveClip.effectType == VideoEffectType.CAMERA_SHAKE) {
                            sin(localMs / 45f) * 8f * currentActiveClip.effectIntensity
                        } else 0f

                        val previewModifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = effectScale * (if (currentActiveClip.flipHorizontal) -1f else 1f)
                                scaleY = effectScale * (if (currentActiveClip.flipVertical) -1f else 1f)
                                rotationZ = currentActiveClip.rotationDegrees.toFloat()
                                translationX = shakeX
                            }

                        if (currentActiveClip.isImage) {
                            AsyncImage(
                                model = currentActiveClip.uriString,
                                contentDescription = currentActiveClip.displayName,
                                contentScale = ContentScale.Crop,
                                colorFilter = buildPreviewColorFilter(currentActiveClip),
                                modifier = previewModifier
                            )
                        } else {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        player = exoPlayer
                                        useController = false
                                        layoutParams = FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                    }
                                },
                                modifier = previewModifier
                            )
                        }

                        // Image overlays
                        timeline.imageOverlays.filter { playheadMs in it.startTimeMs..it.endTimeMs }.forEach { img ->
                            AsyncImage(
                                model = img.uriString,
                                contentDescription = img.displayName,
                                modifier = Modifier
                                    .size((90 * img.scale / 0.35f).dp)
                                    .alpha(img.opacity)
                                    .rotate(img.rotation)
                            )
                        }

                        // Text & Subtitle overlays
                        timeline.textOverlays.filter { playheadMs in it.startTimeMs..it.endTimeMs }.forEach { item ->
                            val align = when (item.alignment) {
                                com.mindsux.studio.data.model.TextAlignOption.LEFT -> TextAlign.Start
                                com.mindsux.studio.data.model.TextAlignOption.CENTER -> TextAlign.Center
                                com.mindsux.studio.data.model.TextAlignOption.RIGHT -> TextAlign.End
                            }
                            val bg = if (item.isSubscribeCta) Color(0xFFE11D48) else Color(item.backgroundHex)
                            val yBias = (item.posY - 0.5f) * 2f

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.88f)
                                    .align(Alignment.Center)
                                    .graphicsLayer {
                                        translationY = yBias * 140f
                                    }
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = item.text,
                                    color = Color(item.colorHex),
                                    fontSize = (item.fontSizeSp * 0.52f).sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = align
                                )
                            }
                        }

                        // Watermark
                        if (timeline.watermarkEnabled) {
                            Text(
                                text = timeline.watermarkText,
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            )
                        }
                    }
                }
            }

            // Playback & Timecode Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${formatTime(playheadMs)} / ${formatTime(timeline.totalDurationMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.setPlayhead(0L) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.FastRewind, contentDescription = "Start", tint = Color.White)
                    }
                    IconButton(
                        onClick = { viewModel.setPlaying(!isPlaying) },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(PurplePrimary)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.setTimelineZoom(timelineZoom - 0.25f) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom Out", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { viewModel.setTimelineZoom(timelineZoom + 0.25f) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom In", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // 2. MIDDLE: MULTI-TRACK TIMELINE
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.36f)
                    .background(ObsidianBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Scrub bar
                Slider(
                    value = playheadMs.toFloat(),
                    onValueChange = { viewModel.setPlayhead(it.toLong()) },
                    valueRange = 0f..timeline.totalDurationMs.coerceAtLeast(1000L).toFloat(),
                    colors = SliderDefaults.colors(thumbColor = BlueAccent, activeTrackColor = PurplePrimary),
                    modifier = Modifier.height(24.dp)
                )

                // Video Track
                Text("VIDEO TRACK", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    timeline.clips.forEach { clip ->
                        val isSel = clip.id == selectedClipId
                        val widthDp = ((clip.effectiveDurationMs / 1000f) * 34f * timelineZoom).coerceIn(68f, 260f)
                        Box(
                            modifier = Modifier
                                .width(widthDp.dp)
                                .height(54.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceElevated)
                                .border(
                                    width = if (isSel) 2.dp else 1.dp,
                                    color = if (isSel) PurplePrimary else SurfaceBorder,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { viewModel.selectClip(clip.id) }
                        ) {
                            AsyncImage(
                                model = clip.uriString,
                                contentDescription = clip.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().alpha(0.7f)
                            )
                            Text(
                                text = "${clip.effectiveDurationMs / 1000f}s",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                            if (isSel) {
                                Row(modifier = Modifier.align(Alignment.TopEnd)) {
                                    IconButton(
                                        onClick = { viewModel.moveClip(clip.id, -1) },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(Icons.Default.ChevronLeft, contentDescription = "Move Left", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.moveClip(clip.id, 1) },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(Icons.Default.ChevronRight, contentDescription = "Move Right", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Quick Add Clip Button
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceDark)
                            .border(1.dp, PurplePrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenMediaImport),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Clip", tint = PurplePrimary)
                    }
                }

                // Text & Subtitle Track
                Text("TEXT & SUBTITLES (${timeline.textOverlays.size})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    timeline.textOverlays.forEach { txt ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF311B6B))
                                .border(1.dp, PurplePrimary.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                .clickable {
                                    viewModel.selectText(txt.id)
                                    viewModel.setPlayhead(txt.startTimeMs)
                                    onOpenTextEditor()
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = txt.text.take(22),
                                color = Color.White,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SurfaceDark)
                            .border(1.dp, SurfaceBorder, RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenTextEditor)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("+ Text / SRT", color = BlueAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Audio Track with Waveforms
                Text("AUDIO & VOICEOVER (${timeline.audioTracks.size})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    timeline.audioTracks.forEach { audio ->
                        Column(
                            modifier = Modifier
                                .width(140.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0E293B))
                                .border(1.dp, BlueAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .clickable {
                                    viewModel.selectAudio(audio.id)
                                    onOpenAudioEditor()
                                }
                                .padding(6.dp)
                        ) {
                            Text(
                                text = audio.displayName,
                                color = Color.White,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                                val samples = audio.waveformSamples.ifEmpty { List(24) { 0.4f } }
                                val barW = size.width / samples.size
                                samples.forEachIndexed { i, amp ->
                                    val h = size.height * amp.coerceIn(0.1f, 1f)
                                    drawLine(
                                        color = BlueAccent,
                                        start = Offset(i * barW, size.height),
                                        end = Offset(i * barW, size.height - h),
                                        strokeWidth = (barW * 0.65f).coerceAtLeast(1.5f)
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SurfaceDark)
                            .border(1.dp, SurfaceBorder, RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenAudioEditor)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Text("+ Music / Voice", color = BlueAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 3. BOTTOM: EDITING TOOLBAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .border(1.dp, SurfaceBorder)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToolbarButton("Import", Icons.Default.Add, onClick = onOpenMediaImport)
                ToolbarButton("Split", Icons.Default.ContentCut) { viewModel.splitSelectedClipAtPlayhead() }
                ToolbarButton("Trim", Icons.Default.Tune) { activeSheet = EditorToolSheet.TRIM }
                ToolbarButton("Speed", Icons.Default.Speed) { activeSheet = EditorToolSheet.SPEED }
                ToolbarButton("Reverse", Icons.Default.FastRewind) { viewModel.reverseSelectedClip() }
                ToolbarButton("Rotate/Flip", Icons.Default.RotateRight) { activeSheet = EditorToolSheet.TRANSFORM }
                ToolbarButton("Crop", Icons.Default.Crop) { activeSheet = EditorToolSheet.CROP }
                ToolbarButton("Adjust", Icons.Default.Tune) { activeSheet = EditorToolSheet.ADJUST }
                ToolbarButton("Audio", Icons.Default.GraphicEq, onClick = onOpenAudioEditor)
                ToolbarButton("Text", Icons.Default.TextFields, onClick = onOpenTextEditor)
                ToolbarButton("Effects", Icons.Default.AutoAwesome, onClick = onOpenEffectsLibrary)
                ToolbarButton("Keyframe", Icons.Default.Key) { activeSheet = EditorToolSheet.KEYFRAME }
                ToolbarButton("Templates", Icons.Default.AutoAwesome) { activeSheet = EditorToolSheet.TEMPLATES }
                ToolbarButton("Delete", Icons.Default.Delete, tint = DangerRed) { viewModel.deleteSelectedClip() }
            }
        }
    }

    // Interactive Bottom Sheets for Clip Tools
    if (activeSheet != EditorToolSheet.NONE) {
        val selectedClip = viewModel.getSelectedClip()
        ModalBottomSheet(
            onDismissRequest = { activeSheet = EditorToolSheet.NONE },
            containerColor = SurfaceDark
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeSheet) {
                    EditorToolSheet.TRIM -> {
                        if (selectedClip != null) {
                            Text("Trim Clip: ${selectedClip.displayName}", color = Color.White, fontWeight = FontWeight.Bold)
                            var start by remember(selectedClip.id) { mutableFloatStateOf(selectedClip.trimStartMs.toFloat()) }
                            var end by remember(selectedClip.id) { mutableFloatStateOf(selectedClip.trimEndMs.toFloat()) }
                            Text("Start: ${start.toLong() / 1000f}s", color = TextSecondary)
                            Slider(
                                value = start,
                                onValueChange = { start = it.coerceAtMost(end - 250f) },
                                valueRange = 0f..selectedClip.sourceDurationMs.toFloat()
                            )
                            Text("End: ${end.toLong() / 1000f}s", color = TextSecondary)
                            Slider(
                                value = end,
                                onValueChange = { end = it.coerceAtLeast(start + 250f) },
                                valueRange = 0f..selectedClip.sourceDurationMs.toFloat()
                            )
                            Button(
                                onClick = {
                                    viewModel.trimSelectedClip(start.toLong(), end.toLong())
                                    activeSheet = EditorToolSheet.NONE
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Apply Trim") }
                        } else {
                            Text("Select a clip first", color = TextSecondary)
                        }
                    }

                    EditorToolSheet.SPEED -> {
                        if (selectedClip != null) {
                            Text("Speed: ${selectedClip.speed}x", color = Color.White, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0.5f, 0.75f, 1.0f, 1.5f, 2.0f, 3.0f).forEach { spd ->
                                    FilterChip(
                                        selected = selectedClip.speed == spd,
                                        onClick = { viewModel.setClipSpeed(spd) },
                                        label = { Text("${spd}x") }
                                    )
                                }
                            }
                        }
                    }

                    EditorToolSheet.TRANSFORM -> {
                        Text("Rotate & Flip", color = Color.White, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { viewModel.rotateSelectedClip() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.RotateRight, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Rotate 90°")
                            }
                            Button(
                                onClick = { viewModel.flipSelectedClip(horizontal = true) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Flip, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Flip H")
                            }
                            Button(
                                onClick = { viewModel.flipSelectedClip(horizontal = false) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Flip V")
                            }
                        }
                    }

                    EditorToolSheet.CROP -> {
                        if (selectedClip != null) {
                            Text("Crop & Resize Frame", color = Color.White, fontWeight = FontWeight.Bold)
                            var inset by remember(selectedClip.id) { mutableFloatStateOf(selectedClip.cropLeft) }
                            Text("Zoom Crop Inset: ${(inset * 100).toInt()}%", color = TextSecondary)
                            Slider(
                                value = inset,
                                onValueChange = {
                                    inset = it
                                    viewModel.updateClipCrop(it, it, 1f - it, 1f - it)
                                },
                                valueRange = 0f..0.35f
                            )
                        }
                    }

                    EditorToolSheet.ADJUST -> {
                        if (selectedClip != null) {
                            Text("Color & Filters", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Brightness: ${(selectedClip.brightness * 100).toInt()}%", color = TextSecondary)
                            Slider(
                                value = selectedClip.brightness,
                                onValueChange = { viewModel.updateClipAdjustments(brightness = it) },
                                valueRange = -0.5f..0.5f
                            )
                            Text("Contrast: ${(selectedClip.contrast * 100).toInt()}%", color = TextSecondary)
                            Slider(
                                value = selectedClip.contrast,
                                onValueChange = { viewModel.updateClipAdjustments(contrast = it) },
                                valueRange = -0.5f..0.5f
                            )
                            Text("Saturation: ${selectedClip.saturation.toInt()}", color = TextSecondary)
                            Slider(
                                value = selectedClip.saturation,
                                onValueChange = { viewModel.updateClipAdjustments(saturation = it) },
                                valueRange = -80f..80f
                            )
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ColorFilterPreset.entries.forEach { filter ->
                                    FilterChip(
                                        selected = selectedClip.colorFilter == filter,
                                        onClick = { viewModel.updateClipAdjustments(filter = filter) },
                                        label = { Text(filter.label) }
                                    )
                                }
                            }
                        }
                    }

                    EditorToolSheet.KEYFRAME -> {
                        Text("Keyframe Animation", color = Color.White, fontWeight = FontWeight.Bold)
                        var scale by remember { mutableFloatStateOf(1.15f) }
                        Text("Target Scale at Playhead: ${String.format("%.2f", scale)}x", color = TextSecondary)
                        Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.8f..1.8f)
                        Button(
                            onClick = {
                                viewModel.addKeyframeToSelectedClip(scale, 0f, 0f, 0f)
                                activeSheet = EditorToolSheet.NONE
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add Keyframe at Playhead") }
                    }

                    EditorToolSheet.TEMPLATES -> {
                        Text("MindSuX Shorts Elements", color = Color.White, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("MindSuX Watermark", color = Color.White)
                            Switch(checked = timeline.watermarkEnabled, onCheckedChange = { viewModel.toggleWatermark(it) })
                        }
                        Button(
                            onClick = {
                                viewModel.addSubscribeCtaTemplate()
                                activeSheet = EditorToolSheet.NONE
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add Subscribe CTA Badge") }
                        Button(
                            onClick = {
                                viewModel.addHookTemplate("DISCIPLINE BEATS TALENT.")
                                activeSheet = EditorToolSheet.NONE
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add Animated Hook Text") }
                    }

                    EditorToolSheet.NONE -> Unit
                }
            }
        }
    }
}

@Composable
private fun ToolbarButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(label, color = tint, fontSize = 10.sp)
    }
}

private fun buildPreviewColorFilter(clip: VideoClip): ColorFilter? {
    val sat = (1f + clip.saturation / 100f).coerceIn(0f, 2f)
    val matrix = ColorMatrix().apply {
        setToSaturation(if (clip.colorFilter == ColorFilterPreset.NOIR) 0f else sat)
    }
    return ColorFilter.colorMatrix(matrix)
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    val tenths = (ms % 1000L) / 100L
    return String.format("%02d:%02d.%d", min, sec, tenths)
}

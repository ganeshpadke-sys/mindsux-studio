package com.mindsux.studio.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.OverlayEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.mindsux.studio.data.model.AspectRatioMode
import com.mindsux.studio.data.model.ExportResolution
import com.mindsux.studio.data.model.ExportSettings
import com.mindsux.studio.data.model.ProjectTimeline
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

sealed class ExportState {
    data object Idle : ExportState()
    data class Exporting(val progress: Float, val statusMessage: String) : ExportState()
    data class Completed(val outputFile: File, val galleryUri: Uri?) : ExportState()
    data class Error(val message: String) : ExportState()
}

@OptIn(UnstableApi::class)
class ExportManager(private val context: Context) {
    private var activeTransformer: Transformer? = null
    private var progressJob: Job? = null

    fun startExport(
        timeline: ProjectTimeline,
        settings: ExportSettings,
        projectName: String,
        scope: CoroutineScope,
        onStateChange: (ExportState) -> Unit
    ) {
        if (timeline.clips.isEmpty()) {
            onStateChange(ExportState.Error("Add at least one video or image clip before exporting."))
            return
        }

        // Low storage check (require at least 150 MB free)
        val availMb = MediaMetadataHelper.getAvailableStorageMb(context)
        if (availMb < 150) {
            onStateChange(ExportState.Error("Low storage: only ${availMb}MB free. Free up at least 150MB to export."))
            return
        }

        val (outW, outH) = computeOutputDimensions(timeline.aspectRatio, settings.resolution)
        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = projectName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "MindSuX_Short" }
        val outputFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.mp4")

        val videoItems = timeline.clips.map { clip ->
            val mediaItemBuilder = MediaItem.Builder().setUri(Uri.parse(clip.uriString))
            if (clip.isImage) {
                mediaItemBuilder.setImageDurationMs(clip.effectiveDurationMs)
            } else {
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 200L))
                        .build()
                )
            }

            val videoEffects = Media3EffectFactory.buildVideoEffects(
                clip = clip,
                targetAspect = timeline.aspectRatio,
                outputWidth = outW,
                outputHeight = outH
            ).toMutableList()

            if (settings.fps == 30) {
                videoEffects += FrameDropEffect.createSimpleFrameDropEffect(60f, 30f)
            }

            val audioProcessors = Media3EffectFactory.buildAudioProcessors(clip)

            EditedMediaItem.Builder(mediaItemBuilder.build())
                .setRemoveAudio(clip.isImage || clip.volume <= 0.01f)
                .setFrameRate(settings.fps)
                .setEffects(Effects(audioProcessors, videoEffects))
                .build()
        }

        val sequences = mutableListOf<EditedMediaItemSequence>()
        sequences += EditedMediaItemSequence.Builder(videoItems).build()

        // Mix background audio & voiceover tracks
        for (audio in timeline.audioTracks) {
            val audioItem = MediaItem.Builder()
                .setUri(Uri.parse(audio.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(audio.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(audio.trimEndMs.coerceAtLeast(audio.trimStartMs + 200L))
                        .build()
                )
                .build()

            val audioProc = FadeVolumeAudioProcessor(
                volume = audio.volume,
                fadeInMs = audio.fadeInMs,
                fadeOutMs = audio.fadeOutMs,
                totalDurationMs = audio.effectiveDurationMs
            )

            val editedAudio = EditedMediaItem.Builder(audioItem)
                .setRemoveVideo(true)
                .setEffects(Effects(listOf(audioProc), emptyList()))
                .build()

            sequences += EditedMediaItemSequence.Builder(listOf(editedAudio)).build()
        }

        // Global overlay effect for text, subtitles, image overlays & watermark
        val overlay = TimelineBitmapOverlay(
            context = context,
            timeline = timeline,
            canvasWidth = outW,
            canvasHeight = outH,
            includeWatermark = settings.includeWatermark
        )
        val compositionEffects = Effects(emptyList(), listOf(OverlayEffect(listOf(overlay))))

        val composition = Composition.Builder(sequences)
            .setEffects(compositionEffects)
            .build()

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    progressJob?.cancel()
                    val galleryUri = saveVideoToGallery(outputFile, "${safeName}.mp4")
                    onStateChange(ExportState.Completed(outputFile, galleryUri))
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    progressJob?.cancel()
                    onStateChange(
                        ExportState.Error(
                            exportException.localizedMessage ?: "Export failed due to device codec limits."
                        )
                    )
                }
            })
            .build()

        activeTransformer = transformer
        onStateChange(ExportState.Exporting(0f, "Encoding ${outW}x${outH} @ ${settings.fps}fps H.264..."))
        transformer.start(composition, outputFile.absolutePath)

        val progressHolder = ProgressHolder()
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val state = transformer.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onStateChange(
                        ExportState.Exporting(
                            progress = (progressHolder.progress / 100f).coerceIn(0f, 0.99f),
                            statusMessage = "Rendering ${progressHolder.progress}% (${outW}x${outH})..."
                        )
                    )
                }
                delay(200)
            }
        }
    }

    fun cancelExport() {
        progressJob?.cancel()
        activeTransformer?.cancel()
        activeTransformer = null
    }

    private fun computeOutputDimensions(
        aspect: AspectRatioMode,
        resolution: ExportResolution
    ): Pair<Int, Int> {
        val shortSide = resolution.shortDimension
        return when (aspect) {
            AspectRatioMode.PORTRAIT_9_16 -> shortSide to (shortSide * 16 / 9)
            AspectRatioMode.LANDSCAPE_16_9 -> (shortSide * 16 / 9) to shortSide
            AspectRatioMode.SQUARE_1_1 -> shortSide to shortSide
        }
    }

    fun saveVideoToGallery(file: File, displayName: String): Uri? {
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/MindSuX Studio")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (_: Exception) {
            null
        }
    }

    fun createShareIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}

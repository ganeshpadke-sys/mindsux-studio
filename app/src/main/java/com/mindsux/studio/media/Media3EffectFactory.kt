package com.mindsux.studio.media

import android.graphics.Matrix
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.Crop
import androidx.media3.effect.GaussianBlur
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.SpeedChangeEffect
import com.mindsux.studio.data.model.AspectRatioMode
import com.mindsux.studio.data.model.ColorFilterPreset
import com.mindsux.studio.data.model.TransitionType
import com.mindsux.studio.data.model.VideoClip
import com.mindsux.studio.data.model.VideoEffectType
import kotlin.math.sin

@OptIn(UnstableApi::class)
object Media3EffectFactory {

    fun buildVideoEffects(
        clip: VideoClip,
        targetAspect: AspectRatioMode,
        outputWidth: Int,
        outputHeight: Int
    ): List<Effect> {
        val effects = mutableListOf<Effect>()

        // 1. Crop (normalized 0..1 -> Media3 NDC -1..1)
        if (clip.cropLeft > 0.01f || clip.cropTop > 0.01f ||
            clip.cropRight < 0.99f || clip.cropBottom < 0.99f
        ) {
            val ndcLeft = (clip.cropLeft * 2f - 1f).coerceIn(-1f, 0.8f)
            val ndcRight = (clip.cropRight * 2f - 1f).coerceIn(ndcLeft + 0.1f, 1f)
            val ndcTop = (1f - clip.cropTop * 2f).coerceIn(-0.8f, 1f)
            val ndcBottom = (1f - clip.cropBottom * 2f).coerceIn(-1f, ndcTop - 0.1f)
            effects += Crop(ndcLeft, ndcRight, ndcBottom, ndcTop)
        }

        // 2. Rotate & Flip
        if (clip.rotationDegrees != 0 || clip.flipHorizontal || clip.flipVertical) {
            val builder = ScaleAndRotateTransformation.Builder()
            if (clip.rotationDegrees != 0) {
                builder.setRotationDegrees(clip.rotationDegrees.toFloat())
            }
            if (clip.flipHorizontal || clip.flipVertical) {
                builder.setScale(
                    if (clip.flipHorizontal) -1f else 1f,
                    if (clip.flipVertical) -1f else 1f
                )
            }
            effects += builder.build()
        }

        // 3. Speed change
        if (clip.speed != 1.0f) {
            effects += SpeedChangeEffect(clip.speed.coerceIn(0.25f, 4.0f))
        }

        // 4. Brightness, Contrast, Saturation
        if (clip.brightness != 0f) {
            effects += Brightness(clip.brightness.coerceIn(-0.9f, 0.9f))
        }
        if (clip.contrast != 0f) {
            effects += Contrast(clip.contrast.coerceIn(-0.9f, 0.9f))
        }
        if (clip.saturation != 0f) {
            effects += HslAdjustment.Builder()
                .adjustSaturation(clip.saturation.coerceIn(-100f, 100f))
                .build()
        }

        // 5. Color Filter Presets
        when (clip.colorFilter) {
            ColorFilterPreset.NONE -> Unit
            ColorFilterPreset.MOODY_DARK -> {
                effects += Brightness(-0.08f)
                effects += Contrast(0.22f)
                effects += HslAdjustment.Builder().adjustSaturation(-20f).build()
            }
            ColorFilterPreset.TEAL_ORANGE -> {
                effects += RgbAdjustment.Builder()
                    .setRedScale(1.12f)
                    .setGreenScale(0.98f)
                    .setBlueScale(1.08f)
                    .build()
                effects += Contrast(0.15f)
            }
            ColorFilterPreset.WARM_GOLD -> {
                effects += RgbAdjustment.Builder()
                    .setRedScale(1.16f)
                    .setGreenScale(1.05f)
                    .setBlueScale(0.82f)
                    .build()
            }
            ColorFilterPreset.HIGH_CONTRAST -> {
                effects += Contrast(0.35f)
                effects += HslAdjustment.Builder().adjustSaturation(15f).build()
            }
            ColorFilterPreset.NOIR -> {
                effects += RgbFilter.createGrayscaleFilter()
                effects += Contrast(0.25f)
            }
            ColorFilterPreset.PURPLE_GLOW -> {
                effects += RgbAdjustment.Builder()
                    .setRedScale(1.08f)
                    .setGreenScale(0.86f)
                    .setBlueScale(1.26f)
                    .build()
            }
            ColorFilterPreset.VINTAGE -> {
                effects += RgbAdjustment.Builder()
                    .setRedScale(1.10f)
                    .setGreenScale(1.02f)
                    .setBlueScale(0.84f)
                    .build()
                effects += Contrast(-0.08f)
            }
        }

        // 6. Effects & Keyframe Animation
        val clipDurMs = clip.effectiveDurationMs.coerceAtLeast(500L)
        if (clip.effectType != VideoEffectType.NONE || clip.keyframes.isNotEmpty() || clip.transitionIn != TransitionType.NONE) {
            when (clip.effectType) {
                VideoEffectType.BLUR -> {
                    val sigma = (clip.effectIntensity * 12f).coerceIn(1f, 15f)
                    effects += GaussianBlur(sigma)
                }
                VideoEffectType.GLOW -> {
                    effects += Brightness(0.08f * clip.effectIntensity)
                    effects += Contrast(0.12f * clip.effectIntensity)
                }
                else -> Unit
            }

            if (clip.effectType in listOf(
                    VideoEffectType.ZOOM_IN,
                    VideoEffectType.ZOOM_OUT,
                    VideoEffectType.CAMERA_SHAKE
                ) || clip.keyframes.isNotEmpty() || clip.transitionIn in listOf(
                    TransitionType.ZOOM_IN,
                    TransitionType.SLIDE_LEFT
                )
            ) {
                effects += MatrixTransformation { presentationTimeUs ->
                    val tMs = presentationTimeUs / 1000L
                    val progress = (tMs.toFloat() / clipDurMs.toFloat()).coerceIn(0f, 1f)
                    val matrix = Matrix()
                    var scale = 1f
                    var tx = 0f
                    var ty = 0f
                    var rot = 0f

                    when (clip.effectType) {
                        VideoEffectType.ZOOM_IN -> scale *= 1f + (0.25f * clip.effectIntensity * progress)
                        VideoEffectType.ZOOM_OUT -> scale *= 1f + (0.25f * clip.effectIntensity * (1f - progress))
                        VideoEffectType.CAMERA_SHAKE -> {
                            tx += sin(tMs / 45f) * 0.025f * clip.effectIntensity
                            ty += sin(tMs / 63f) * 0.025f * clip.effectIntensity
                        }
                        else -> Unit
                    }

                    // Transition In
                    if (tMs < clip.transitionDurationMs) {
                        val trProgress = (tMs.toFloat() / clip.transitionDurationMs.coerceAtLeast(100L)).coerceIn(0f, 1f)
                        when (clip.transitionIn) {
                            TransitionType.ZOOM_IN -> scale *= (1.35f - 0.35f * trProgress)
                            TransitionType.SLIDE_LEFT -> tx += (1f - trProgress) * 0.5f
                            else -> Unit
                        }
                    }

                    // Keyframes interpolation
                    if (clip.keyframes.size >= 2) {
                        val sorted = clip.keyframes.sortedBy { it.timeOffsetMs }
                        val prev = sorted.lastOrNull { it.timeOffsetMs <= tMs } ?: sorted.first()
                        val next = sorted.firstOrNull { it.timeOffsetMs > tMs } ?: sorted.last()
                        val span = (next.timeOffsetMs - prev.timeOffsetMs).coerceAtLeast(1L)
                        val k = ((tMs - prev.timeOffsetMs).toFloat() / span).coerceIn(0f, 1f)
                        scale *= prev.scale + (next.scale - prev.scale) * k
                        tx += prev.offsetX + (next.offsetX - prev.offsetX) * k
                        ty += prev.offsetY + (next.offsetY - prev.offsetY) * k
                        rot += prev.rotation + (next.rotation - prev.rotation) * k
                    }

                    matrix.postScale(scale, scale)
                    if (rot != 0f) matrix.postRotate(rot)
                    if (tx != 0f || ty != 0f) matrix.postTranslate(tx, ty)
                    matrix
                }
            }
        }

        // 7. Target aspect ratio & resolution presentation
        effects += Presentation.createForWidthAndHeight(
            outputWidth,
            outputHeight,
            Presentation.LAYOUT_SCALE_TO_FIT
        )

        return effects
    }

    fun buildAudioProcessors(clip: VideoClip): List<AudioProcessor> {
        val processors = mutableListOf<AudioProcessor>()
        if (clip.speed != 1.0f) {
            processors += SonicAudioProcessor().apply {
                setSpeed(clip.speed.coerceIn(0.25f, 4.0f))
                setPitch(1.0f)
            }
        }
        if (clip.volume != 1.0f || clip.fadeInMs > 0L || clip.fadeOutMs > 0L) {
            processors += FadeVolumeAudioProcessor(
                volume = clip.volume,
                fadeInMs = clip.fadeInMs,
                fadeOutMs = clip.fadeOutMs,
                totalDurationMs = clip.effectiveDurationMs
            )
        }
        return processors
    }
}

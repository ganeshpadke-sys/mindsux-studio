package com.mindsux.studio.media

import android.content.Context
import com.mindsux.studio.data.model.AspectRatioMode
import com.mindsux.studio.data.model.ProjectTimeline
import com.mindsux.studio.data.model.ShortsPresetCategory
import com.mindsux.studio.data.model.TextAnimationType
import com.mindsux.studio.data.model.TextOverlayItem
import com.mindsux.studio.data.model.TransitionType
import com.mindsux.studio.data.model.VideoClip
import com.mindsux.studio.data.model.VideoEffectType

object ShortsPresetBuilder {
    suspend fun buildPresetTimeline(
        context: Context,
        preset: ShortsPresetCategory
    ): ProjectTimeline {
        val bgUri = CinematicBackgroundGenerator.generatePresetBackground(context, preset)

        val introClip = VideoClip(
            uriString = bgUri.toString(),
            displayName = "${preset.title} Intro",
            isImage = true,
            sourceDurationMs = 3000L,
            trimStartMs = 0L,
            trimEndMs = 3000L,
            colorFilter = preset.filter,
            effectType = VideoEffectType.ZOOM_IN,
            effectIntensity = 0.6f,
            transitionIn = TransitionType.FADE
        )

        val mainClip = VideoClip(
            uriString = bgUri.toString(),
            displayName = "${preset.title} Body",
            isImage = true,
            sourceDurationMs = 6000L,
            trimStartMs = 0L,
            trimEndMs = 6000L,
            colorFilter = preset.filter,
            effectType = VideoEffectType.ZOOM_OUT,
            effectIntensity = 0.45f,
            transitionIn = TransitionType.ZOOM_IN
        )

        val outroClip = VideoClip(
            uriString = bgUri.toString(),
            displayName = "${preset.title} Outro",
            isImage = true,
            sourceDurationMs = 3000L,
            trimStartMs = 0L,
            trimEndMs = 3000L,
            colorFilter = preset.filter,
            effectType = VideoEffectType.GLOW,
            effectIntensity = 0.5f,
            transitionIn = TransitionType.FADE
        )

        val hookText = TextOverlayItem(
            text = preset.hookLine,
            startTimeMs = 0L,
            endTimeMs = 3000L,
            fontSizeSp = 30f,
            colorHex = 0xFFFFFFFF,
            highlightColorHex = preset.accentColorHex,
            backgroundHex = 0xAA09090F,
            posX = 0.5f,
            posY = 0.42f,
            animation = TextAnimationType.HOOK_PULSE,
            isHookText = true
        )

        val bodySubtitle = TextOverlayItem(
            text = preset.bodyLine,
            startTimeMs = 3000L,
            endTimeMs = 9000L,
            fontSizeSp = 24f,
            colorHex = 0xFFFFFFFF,
            highlightColorHex = preset.accentColorHex,
            backgroundHex = 0x9909090F,
            posX = 0.5f,
            posY = 0.66f,
            animation = TextAnimationType.WORD_HIGHLIGHT,
            isWordByWord = true
        )

        val ctaText = TextOverlayItem(
            text = preset.ctaLine,
            startTimeMs = 9000L,
            endTimeMs = 12000L,
            fontSizeSp = 22f,
            colorHex = 0xFFFFFFFF,
            posX = 0.5f,
            posY = 0.78f,
            animation = TextAnimationType.POP_UP,
            isSubscribeCta = true
        )

        return ProjectTimeline(
            clips = listOf(introClip, mainClip, outroClip),
            textOverlays = listOf(hookText, bodySubtitle, ctaText),
            aspectRatio = AspectRatioMode.PORTRAIT_9_16,
            watermarkEnabled = true,
            watermarkText = "MindSuX Studio"
        )
    }
}

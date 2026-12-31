package com.mindsux.studio.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class AspectRatioMode(val label: String, val width: Int, val height: Int, val ratio: Float) {
    PORTRAIT_9_16("9:16 Shorts", 1080, 1920, 9f / 16f),
    LANDSCAPE_16_9("16:9 Wide", 1920, 1080, 16f / 9f),
    SQUARE_1_1("1:1 Square", 1080, 1080, 1f)
}

@Serializable
enum class ColorFilterPreset(val label: String) {
    NONE("Original"),
    MOODY_DARK("Moody Dark"),
    TEAL_ORANGE("Teal & Orange"),
    WARM_GOLD("Warm Gold"),
    HIGH_CONTRAST("High Contrast"),
    NOIR("Noir B&W"),
    PURPLE_GLOW("MindSuX Purple"),
    VINTAGE("Vintage Film")
}

@Serializable
enum class TransitionType(val label: String) {
    NONE("None"),
    FADE("Smooth Fade"),
    ZOOM_IN("Zoom Punch"),
    SLIDE_LEFT("Slide Left"),
    FLASH("Flash Cut")
}

@Serializable
enum class VideoEffectType(val label: String) {
    NONE("None"),
    ZOOM_IN("Slow Zoom In"),
    ZOOM_OUT("Slow Zoom Out"),
    CAMERA_SHAKE("Camera Shake"),
    BLUR("Cinematic Blur"),
    GLOW("Soft Glow"),
    FLASH("Strobe Flash"),
    SMOOTH_FADE("Fade In/Out")
}

@Serializable
enum class TextAnimationType(val label: String) {
    NONE("Static"),
    FADE_IN("Fade In"),
    POP_UP("Pop Up"),
    SLIDE_UP("Slide Up"),
    TYPEWRITER("Typewriter"),
    WORD_HIGHLIGHT("Word-by-Word"),
    HOOK_PULSE("Hook Pulse")
}

@Serializable
enum class FontFamilyOption(val label: String) {
    SANS_BOLD("Modern Sans Bold"),
    DEVANAGARI_BOLD("Devanagari Bold (हिंदी/मराठी)"),
    DEVANAGARI_REGULAR("Devanagari Clean (हिंदी/मराठी)"),
    SERIF_CINEMATIC("Cinematic Serif"),
    MONOSPACE_TECH("Tech Mono")
}

@Serializable
enum class TextAlignOption(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

@Serializable
enum class ShortsPresetCategory(
    val title: String,
    val subtitle: String,
    val hookLine: String,
    val bodyLine: String,
    val ctaLine: String,
    val filter: ColorFilterPreset,
    val accentColorHex: Long
) {
    MOTIVATION(
        title = "Motivation",
        subtitle = "High-energy drive & daily fire",
        hookLine = "STOP WAITING. START NOW.",
        bodyLine = "Every morning you have two choices: keep sleeping with your dreams, or wake up and chase them.",
        ctaLine = "FOLLOW MINDSUX FOR DAILY FIRE",
        filter = ColorFilterPreset.MOODY_DARK,
        accentColorHex = 0xFF8B5CF6
    ),
    FOCUS(
        title = "Focus",
        subtitle = "Deep work & zero distraction",
        hookLine = "LOCK IN. SILENCE THE NOISE.",
        bodyLine = "One hour of pure unbroken focus beats ten hours of distracted effort.",
        ctaLine = "SAVE THIS FOR YOUR STUDY SESSION",
        filter = ColorFilterPreset.TEAL_ORANGE,
        accentColorHex = 0xFF38BDF8
    ),
    WILLPOWER(
        title = "Willpower",
        subtitle = "Unbreakable mental strength",
        hookLine = "PAIN IS TEMPORARY. PRIDE IS FOREVER.",
        bodyLine = "When your mind says quit, that is the exact moment your willpower is forged.",
        ctaLine = "SUBSCRIBE TO MINDSUX STUDIO",
        filter = ColorFilterPreset.HIGH_CONTRAST,
        accentColorHex = 0xFFEF4444
    ),
    GROWTH_MINDSET(
        title = "Growth Mindset",
        subtitle = "Learn, adapt, evolve daily",
        hookLine = "UPGRADE YOUR MINDSET 1% DAILY.",
        bodyLine = "Failure is not the opposite of success. It is the raw data you need to level up.",
        ctaLine = "SHARE WITH A FRIEND WHO NEEDS THIS",
        filter = ColorFilterPreset.WARM_GOLD,
        accentColorHex = 0xFFF59E0B
    ),
    OVERTHINKING(
        title = "Overthinking",
        subtitle = "Calm clarity & action over fear",
        hookLine = "OVERTHINKING KILLS MORE DREAMS THAN FAILURE.",
        bodyLine = "Action cures anxiety. Take the next small step today and let clarity follow.",
        ctaLine = "BREATHE. ACT. SUBSCRIBE.",
        filter = ColorFilterPreset.PURPLE_GLOW,
        accentColorHex = 0xFFA855F7
    ),
    DISCIPLINE(
        title = "Discipline",
        subtitle = "Consistency when motivation fades",
        hookLine = "DISCIPLINE > MOTIVATION.",
        bodyLine = "Motivation gets you started. Discipline is doing what needs to be done even when you don't feel like it.",
        ctaLine = "JOIN THE MINDSUX DISCIPLINE CLUB",
        filter = ColorFilterPreset.NOIR,
        accentColorHex = 0xFF6366F1
    ),
    SELF_IMPROVEMENT(
        title = "Self Improvement",
        subtitle = "Habits, health, and mastery",
        hookLine = "BECOME UNRECOGNIZABLE IN 90 DAYS.",
        bodyLine = "Fix your sleep. Guard your attention. Train your body. Read every single day.",
        ctaLine = "START DAY 1 TODAY • SUBSCRIBE",
        filter = ColorFilterPreset.VINTAGE,
        accentColorHex = 0xFF10B981
    )
}

@Serializable
data class Keyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeOffsetMs: Long = 0L,
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotation: Float = 0f,
    val alpha: Float = 1f
)

@Serializable
data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val displayName: String,
    val isImage: Boolean = false,
    val sourceDurationMs: Long = 5000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 5000L,
    val speed: Float = 1.0f,
    val isReversed: Boolean = false,
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    val volume: Float = 1.0f,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val brightness: Float = 0f, // -1f..1f
    val contrast: Float = 0f,   // -1f..1f
    val saturation: Float = 0f, // -100f..100f
    val colorFilter: ColorFilterPreset = ColorFilterPreset.NONE,
    val transitionIn: TransitionType = TransitionType.NONE,
    val transitionDurationMs: Long = 500L,
    val effectType: VideoEffectType = VideoEffectType.NONE,
    val effectIntensity: Float = 0.5f,
    val keyframes: List<Keyframe> = emptyList()
) {
    val effectiveDurationMs: Long
        get() {
            val trimmed = (trimEndMs - trimStartMs).coerceAtLeast(200L)
            return (trimmed / speed.coerceIn(0.25f, 4.0f)).toLong().coerceAtLeast(200L)
        }
}

@Serializable
data class AudioClip(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val displayName: String,
    val isVoiceover: Boolean = false,
    val startTimeOnTimelineMs: Long = 0L,
    val sourceDurationMs: Long = 10000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 10000L,
    val volume: Float = 0.85f,
    val fadeInMs: Long = 300L,
    val fadeOutMs: Long = 500L,
    val waveformSamples: List<Float> = emptyList()
) {
    val effectiveDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(200L)
}

@Serializable
data class TextOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 3000L,
    val fontSizeSp: Float = 32f,
    val colorHex: Long = 0xFFFFFFFF,
    val shadowColorHex: Long = 0xCC000000,
    val outlineColorHex: Long = 0xFF000000,
    val backgroundHex: Long = 0x00000000,
    val fontFamily: FontFamilyOption = FontFamilyOption.SANS_BOLD,
    val alignment: TextAlignOption = TextAlignOption.CENTER,
    val posX: Float = 0.5f, // 0f..1f normalized
    val posY: Float = 0.5f, // 0f..1f normalized
    val animation: TextAnimationType = TextAnimationType.POP_UP,
    val isWordByWord: Boolean = false,
    val highlightColorHex: Long = 0xFFA855F7,
    val isHookText: Boolean = false,
    val isWatermark: Boolean = false,
    val isSubscribeCta: Boolean = false
)

@Serializable
data class ImageOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val displayName: String,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 3000L,
    val posX: Float = 0.5f,
    val posY: Float = 0.5f,
    val scale: Float = 0.35f,
    val rotation: Float = 0f,
    val opacity: Float = 1f
)

@Serializable
data class ProjectTimeline(
    val clips: List<VideoClip> = emptyList(),
    val audioTracks: List<AudioClip> = emptyList(),
    val textOverlays: List<TextOverlayItem> = emptyList(),
    val imageOverlays: List<ImageOverlayItem> = emptyList(),
    val aspectRatio: AspectRatioMode = AspectRatioMode.PORTRAIT_9_16,
    val watermarkEnabled: Boolean = true,
    val watermarkText: String = "MindSuX Studio"
) {
    val totalDurationMs: Long
        get() {
            val videoEnd = clips.sumOf { it.effectiveDurationMs }
            val textEnd = textOverlays.maxOfOrNull { it.endTimeMs } ?: 0L
            val imgEnd = imageOverlays.maxOfOrNull { it.endTimeMs } ?: 0L
            val audioEnd = audioTracks.maxOfOrNull { it.startTimeOnTimelineMs + it.effectiveDurationMs } ?: 0L
            return maxOf(videoEnd, textEnd, imgEnd, audioEnd, 1000L)
        }
}

@Serializable
data class ExportSettings(
    val resolution: ExportResolution = ExportResolution.HD_1080P,
    val fps: Int = 30,
    val includeWatermark: Boolean = true
)

@Serializable
enum class ExportResolution(val label: String, val shortDimension: Int) {
    HD_720P("720p HD", 720),
    HD_1080P("1080p Full HD", 1080)
}

@Serializable
data class AppSettings(
    val defaultResolution: ExportResolution = ExportResolution.HD_1080P,
    val defaultFps: Int = 30,
    val proxyPreviewEnabled: Boolean = true,
    val lowRamMode: Boolean = true,
    val autosaveEnabled: Boolean = true,
    val showWatermarkByDefault: Boolean = true
)

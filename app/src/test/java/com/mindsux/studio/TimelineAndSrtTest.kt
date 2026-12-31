package com.mindsux.studio

import com.mindsux.studio.data.model.AspectRatioMode
import com.mindsux.studio.data.model.ProjectTimeline
import com.mindsux.studio.data.model.VideoClip
import com.mindsux.studio.media.SrtParser
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineAndSrtTest {

    @Test
    fun parseDevanagariSrt_extractsTimedCues() {
        val srt = """
            1
            00:00:00,500 --> 00:00:03,200
            स्वतःवर विश्वास ठेवा!

            2
            00:00:03,500 --> 00:00:06,000
            Discipline beats motivation.
        """.trimIndent()

        val items = SrtParser.parse(srt)
        assertEquals(2, items.size)
        assertEquals(500L, items[0].startTimeMs)
        assertEquals(3200L, items[0].endTimeMs)
        assertTrue(items[0].text.contains("विश्वास"))
        assertEquals(3500L, items[1].startTimeMs)
    }

    @Test
    fun clipEffectiveDuration_accountsForSpeedAndTrim() {
        val clip = VideoClip(
            uriString = "file:///test.mp4",
            displayName = "test.mp4",
            sourceDurationMs = 10_000L,
            trimStartMs = 2_000L,
            trimEndMs = 8_000L,
            speed = 2.0f
        )
        assertEquals(3_000L, clip.effectiveDurationMs)
    }

    @Test
    fun timelineJsonRoundTrip_preservesState() {
        val original = ProjectTimeline(
            clips = listOf(VideoClip(uriString = "file:///a.mp4", displayName = "a.mp4")),
            aspectRatio = AspectRatioMode.PORTRAIT_9_16
        )
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<ProjectTimeline>(encoded)
        assertEquals(original.aspectRatio, decoded.aspectRatio)
        assertEquals(1, decoded.clips.size)
    }
}

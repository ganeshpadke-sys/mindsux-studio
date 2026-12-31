package com.mindsux.studio.media

import com.mindsux.studio.data.model.FontFamilyOption
import com.mindsux.studio.data.model.TextAnimationType
import com.mindsux.studio.data.model.TextOverlayItem

object SrtParser {
    private val timeRegex = Regex(
        """(\d{1,2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{3})"""
    )

    fun parse(srtContent: String): List<TextOverlayItem> {
        val blocks = srtContent.replace("\r\n", "\n").trim().split(Regex("\n{2,}"))
        val items = mutableListOf<TextOverlayItem>()
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size < 2) continue
            val timeLineIndex = lines.indexOfFirst { timeRegex.containsMatchIn(it) }
            if (timeLineIndex < 0) continue
            val match = timeRegex.find(lines[timeLineIndex]) ?: continue
            val startMs = toMillis(
                match.groupValues[1].toLong(),
                match.groupValues[2].toLong(),
                match.groupValues[3].toLong(),
                match.groupValues[4].toLong()
            )
            val endMs = toMillis(
                match.groupValues[5].toLong(),
                match.groupValues[6].toLong(),
                match.groupValues[7].toLong(),
                match.groupValues[8].toLong()
            ).coerceAtLeast(startMs + 300L)

            val textLines = lines.drop(timeLineIndex + 1)
            val text = textLines.joinToString("\n")
                .replace(Regex("<[^>]+>"), "")
                .trim()
            if (text.isNotEmpty()) {
                val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
                items += TextOverlayItem(
                    text = text,
                    startTimeMs = startMs,
                    endTimeMs = endMs,
                    fontSizeSp = 24f,
                    colorHex = 0xFFFFFFFF,
                    backgroundHex = 0x9909090F,
                    fontFamily = if (hasDevanagari) FontFamilyOption.DEVANAGARI_BOLD else FontFamilyOption.SANS_BOLD,
                    posX = 0.5f,
                    posY = 0.80f,
                    animation = TextAnimationType.WORD_HIGHLIGHT,
                    isWordByWord = true
                )
            }
        }
        return items
    }

    private fun toMillis(h: Long, m: Long, s: Long, ms: Long): Long {
        return ((h * 3600L) + (m * 60L) + s) * 1000L + ms
    }
}

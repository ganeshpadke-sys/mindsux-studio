package com.mindsux.studio.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import com.mindsux.studio.data.model.FontFamilyOption
import com.mindsux.studio.data.model.ImageOverlayItem
import com.mindsux.studio.data.model.ProjectTimeline
import com.mindsux.studio.data.model.TextAlignOption
import com.mindsux.studio.data.model.TextAnimationType
import com.mindsux.studio.data.model.TextOverlayItem
import java.io.File
import kotlin.math.sin

@OptIn(UnstableApi::class)
class TimelineBitmapOverlay(
    private val context: Context,
    private val timeline: ProjectTimeline,
    private val canvasWidth: Int,
    private val canvasHeight: Int,
    private val includeWatermark: Boolean
) : BitmapOverlay() {

    private var frameBitmap: Bitmap? = null
    private var frameCanvas: Canvas? = null
    private val cachedImages = mutableMapOf<String, Bitmap?>()

    private val devanagariBold: Typeface by lazy {
        val path = "/system/fonts/NotoSansDevanagari-Bold.ttf"
        if (File(path).exists()) Typeface.createFromFile(path)
        else Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    private val devanagariRegular: Typeface by lazy {
        val path = "/system/fonts/NotoSansDevanagari-Regular.ttf"
        if (File(path).exists()) Typeface.createFromFile(path)
        else Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    private fun ensureBitmap(): Bitmap {
        val existing = frameBitmap
        if (existing != null && !existing.isRecycled) return existing
        val bmp = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        frameBitmap = bmp
        frameCanvas = Canvas(bmp)
        return bmp
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val bmp = ensureBitmap()
        val canvas = frameCanvas ?: Canvas(bmp).also { frameCanvas = it }
        bmp.eraseColor(Color.TRANSPARENT)

        val timeMs = presentationTimeUs / 1000L

        // 1. Draw image overlays
        for (img in timeline.imageOverlays) {
            if (timeMs in img.startTimeMs..img.endTimeMs) {
                drawImageOverlay(canvas, img)
            }
        }

        // 2. Draw text & subtitle overlays
        for (item in timeline.textOverlays) {
            if (timeMs in item.startTimeMs..item.endTimeMs) {
                drawTextOverlay(canvas, item, timeMs)
            }
        }

        // 3. Draw MindSuX Watermark if enabled
        if (includeWatermark && timeline.watermarkEnabled) {
            drawWatermark(canvas, timeline.watermarkText)
        }

        return bmp
    }

    private fun drawImageOverlay(canvas: Canvas, img: ImageOverlayItem) {
        val bmp = cachedImages.getOrPut(img.uriString) {
            try {
                context.contentResolver.openInputStream(Uri.parse(img.uriString))?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } catch (_: Exception) {
                null
            }
        } ?: return

        val targetW = (canvasWidth * img.scale).coerceIn(48f, canvasWidth.toFloat())
        val aspect = bmp.height.toFloat() / bmp.width.coerceAtLeast(1)
        val targetH = targetW * aspect

        val cx = img.posX * canvasWidth
        val cy = img.posY * canvasHeight

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(img.rotation)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = (img.opacity * 255).toInt().coerceIn(0, 255)
        }
        val dst = RectF(-targetW / 2f, -targetH / 2f, targetW / 2f, targetH / 2f)
        canvas.drawBitmap(bmp, null, dst, paint)
        canvas.restore()
    }

    private fun drawTextOverlay(canvas: Canvas, item: TextOverlayItem, timeMs: Long) {
        val elapsed = (timeMs - item.startTimeMs).coerceAtLeast(0L)
        val total = (item.endTimeMs - item.startTimeMs).coerceAtLeast(1L)
        val progress = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)

        var alpha = 1f
        var scale = 1f
        var offsetY = 0f

        when (item.animation) {
            TextAnimationType.FADE_IN -> {
                alpha = (elapsed / 350f).coerceIn(0f, 1f)
            }
            TextAnimationType.POP_UP -> {
                val t = (elapsed / 250f).coerceIn(0f, 1f)
                scale = 0.7f + 0.3f * t
                alpha = t
            }
            TextAnimationType.SLIDE_UP -> {
                val t = (elapsed / 300f).coerceIn(0f, 1f)
                offsetY = (1f - t) * (canvasHeight * 0.05f)
                alpha = t
            }
            TextAnimationType.HOOK_PULSE -> {
                scale = 1f + 0.04f * sin(elapsed / 140f)
            }
            else -> Unit
        }

        val displayText = if (item.animation == TextAnimationType.TYPEWRITER) {
            val charCount = ((progress * 1.4f).coerceAtMost(1f) * item.text.length).toInt().coerceAtLeast(1)
            item.text.take(charCount)
        } else {
            item.text
        }

        val scaleFactor = canvasWidth / 360f
        val textSizePx = item.fontSizeSp * scaleFactor

        val typeface = when (item.fontFamily) {
            FontFamilyOption.SANS_BOLD -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            FontFamilyOption.DEVANAGARI_BOLD -> devanagariBold
            FontFamilyOption.DEVANAGARI_REGULAR -> devanagariRegular
            FontFamilyOption.SERIF_CINEMATIC -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            FontFamilyOption.MONOSPACE_TECH -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = textSizePx
            this.typeface = typeface
            color = item.colorHex.toInt()
            this.alpha = (alpha * 255).toInt().coerceIn(0, 255)
            setShadowLayer(8f, 2f, 4f, item.shadowColorHex.toInt())
        }

        val maxTextWidth = (canvasWidth * 0.86f).toInt().coerceAtLeast(100)
        val layoutAlign = when (item.alignment) {
            TextAlignOption.LEFT -> Layout.Alignment.ALIGN_NORMAL
            TextAlignOption.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlignOption.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }

        // Word-by-word highlight rendering
        if (item.isWordByWord || item.animation == TextAnimationType.WORD_HIGHLIGHT) {
            val words = displayText.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isNotEmpty()) {
                val activeWordIdx = (progress * words.size).toInt().coerceIn(0, words.lastIndex)
                val highlightedLine = words.joinToString(" ")
                val staticLayout = StaticLayout.Builder.obtain(
                    highlightedLine, 0, highlightedLine.length, textPaint, maxTextWidth
                ).setAlignment(layoutAlign).build()

                val cx = item.posX * canvasWidth
                val cy = item.posY * canvasHeight + offsetY

                canvas.save()
                canvas.translate(cx - maxTextWidth / 2f, cy - staticLayout.height / 2f)
                canvas.scale(scale, scale, maxTextWidth / 2f, staticLayout.height / 2f)

                if (Color.alpha(item.backgroundHex.toInt()) > 0) {
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = item.backgroundHex.toInt()
                    }
                    canvas.drawRoundRect(
                        RectF(-16f, -12f, maxTextWidth + 16f, staticLayout.height + 12f),
                        18f, 18f, bgPaint
                    )
                }

                // Draw active word badge at top of subtitle block
                val activeWord = words[activeWordIdx]
                val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = item.highlightColorHex.toInt()
                }
                val pillW = textPaint.measureText(activeWord) + 28f
                val pillX = (maxTextWidth - pillW) / 2f
                canvas.drawRoundRect(
                    RectF(pillX, -textSizePx * 1.25f, pillX + pillW, -8f),
                    14f, 14f, pillPaint
                )
                val activePaint = TextPaint(textPaint).apply { color = Color.WHITE }
                canvas.drawText(activeWord, pillX + 14f, -textSizePx * 0.35f, activePaint)

                staticLayout.draw(canvas)
                canvas.restore()
                return
            }
        }

        val staticLayout = StaticLayout.Builder.obtain(
            displayText, 0, displayText.length, textPaint, maxTextWidth
        ).setAlignment(layoutAlign).build()

        val cx = item.posX * canvasWidth
        val cy = item.posY * canvasHeight + offsetY

        canvas.save()
        canvas.translate(cx - maxTextWidth / 2f, cy - staticLayout.height / 2f)
        canvas.scale(scale, scale, maxTextWidth / 2f, staticLayout.height / 2f)

        if (Color.alpha(item.backgroundHex.toInt()) > 0 || item.isSubscribeCta) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (item.isSubscribeCta) 0xFFE11D48.toInt() else item.backgroundHex.toInt()
            }
            canvas.drawRoundRect(
                RectF(-20f, -14f, maxTextWidth + 20f, staticLayout.height + 14f),
                20f, 20f, bgPaint
            )
        }

        // Outline pass
        if (Color.alpha(item.outlineColorHex.toInt()) > 0) {
            val outlinePaint = TextPaint(textPaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                color = item.outlineColorHex.toInt()
                clearShadowLayer()
            }
            StaticLayout.Builder.obtain(displayText, 0, displayText.length, outlinePaint, maxTextWidth)
                .setAlignment(layoutAlign)
                .build()
                .draw(canvas)
        }

        staticLayout.draw(canvas)
        canvas.restore()
    }

    private fun drawWatermark(canvas: Canvas, text: String) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x88FFFFFF.toInt()
            textSize = canvasWidth * 0.032f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(4f, 1f, 2f, 0xAA000000.toInt())
        }
        val margin = canvasWidth * 0.04f
        canvas.drawText(text, margin, margin + paint.textSize, paint)
    }

    override fun release() {
        super.release()
        frameBitmap?.recycle()
        frameBitmap = null
        cachedImages.values.forEach { it?.recycle() }
        cachedImages.clear()
    }
}

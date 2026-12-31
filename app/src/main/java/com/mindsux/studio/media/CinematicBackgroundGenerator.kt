package com.mindsux.studio.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import com.mindsux.studio.data.model.ShortsPresetCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

object CinematicBackgroundGenerator {
    suspend fun generatePresetBackground(
        context: Context,
        preset: ShortsPresetCategory
    ): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "backgrounds").apply { mkdirs() }
        val file = File(dir, "bg_${preset.name.lowercase()}.png")
        if (file.exists() && file.length() > 0) {
            return@withContext Uri.fromFile(file)
        }

        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val accent = preset.accentColorHex.toInt()
        val darkAccent = (accent and 0x00FFFFFF) or 0x55000000
        bgPaint.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(0xFF06060C.toInt(), 0xFF100C22.toInt(), 0xFF05050A.toInt()),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Subtle atmospheric radial glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        glowPaint.shader = RadialGradient(
            w * 0.5f, h * 0.35f, w * 0.85f,
            intArrayOf(darkAccent, 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)

        // Cinematic dust particles
        val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(preset.ordinal * 997)
        for (i in 0 until 75) {
            particlePaint.color = if (i % 4 == 0) accent else 0xFFFFFFFF.toInt()
            particlePaint.alpha = rng.nextInt(25, 110)
            val cx = rng.nextFloat() * w
            val cy = rng.nextFloat() * h
            val r = rng.nextFloat() * 4.5f + 1.5f
            canvas.drawCircle(cx, cy, r, particlePaint)
        }

        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        bmp.recycle()
        Uri.fromFile(file)
    }
}

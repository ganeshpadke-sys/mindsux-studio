package com.mindsux.studio.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class MediaProbeResult(
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val isImage: Boolean
)

object MediaMetadataHelper {
    private const val THUMB_CACHE_MAX_KB = 16 * 1024 // 16 MB cap for 4GB RAM devices
    private val thumbCache = object : LruCache<String, Bitmap>(THUMB_CACHE_MAX_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount / 1024
        }
    }

    fun getDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme == "file") {
            return uri.lastPathSegment ?: "media_file"
        }
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx) ?: "media_file"
            }
        }
        return uri.lastPathSegment ?: "media_file"
    }

    suspend fun probeMedia(context: Context, uri: Uri, forceImage: Boolean = false): MediaProbeResult =
        withContext(Dispatchers.IO) {
            val name = getDisplayName(context, uri)
            val mime = context.contentResolver.getType(uri).orEmpty()
            val isImage = forceImage || mime.startsWith("image/") ||
                name.endsWith(".jpg", true) || name.endsWith(".jpeg", true) || name.endsWith(".png", true)

            if (isImage) {
                return@withContext MediaProbeResult(
                    displayName = name,
                    durationMs = 4000L,
                    width = 1080,
                    height = 1920,
                    isImage = true
                )
            }

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.coerceAtLeast(500L) ?: 5000L
                val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 1080
                val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 1920
                MediaProbeResult(name, duration, width, height, false)
            } catch (_: Exception) {
                MediaProbeResult(name, 5000L, 1080, 1920, false)
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }

    suspend fun getVideoThumbnail(
        context: Context,
        uri: Uri,
        timeMs: Long = 0L,
        targetWidth: Int = 160
    ): Bitmap? = withContext(Dispatchers.IO) {
        val key = "${uri}_${timeMs / 500}_$targetWidth"
        thumbCache.get(key)?.let { if (!it.isRecycled) return@withContext it }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val raw = retriever.getFrameAtTime(
                timeMs * 1000L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            ) ?: return@withContext null
            val ratio = raw.height.toFloat() / raw.width.coerceAtLeast(1)
            val targetHeight = (targetWidth * ratio).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(raw, targetWidth, targetHeight, true)
            if (scaled != raw) raw.recycle()
            thumbCache.put(key, scaled)
            scaled
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    fun getAvailableStorageMb(context: Context): Long {
        val stat = StatFs(context.filesDir.absolutePath)
        return (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)
    }

    fun clearThumbnailCache() {
        thumbCache.evictAll()
    }
}

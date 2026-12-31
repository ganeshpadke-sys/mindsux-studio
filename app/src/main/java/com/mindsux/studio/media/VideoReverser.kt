package com.mindsux.studio.media

import android.content.Context
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object VideoReverser {
    suspend fun reverseClip(
        context: Context,
        sourceUri: Uri,
        trimStartMs: Long,
        trimEndMs: Long,
        onProgress: (Float) -> Unit
    ): Result<Uri> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        try {
            val dir = File(context.cacheDir, "reversed").apply { mkdirs() }
            val outFile = File(dir, "rev_${System.currentTimeMillis()}.mp4")

            retriever.setDataSource(context, sourceUri)
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 720
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1280

            // Cap resolution to 720p max for entry-level devices (Redmi 12C 4GB RAM)
            val scale = minOf(720f / rawW.coerceAtLeast(1), 1280f / rawH.coerceAtLeast(1), 1f)
            val width = ((rawW * scale).toInt() / 16) * 16
            val height = ((rawH * scale).toInt() / 16) * 16
            val safeW = width.coerceAtLeast(320)
            val safeH = height.coerceAtLeast(320)

            val fps = 24
            val durationMs = (trimEndMs - trimStartMs).coerceIn(300L, 20_000L)
            val totalFrames = ((durationMs / 1000f) * fps).toInt().coerceIn(8, 480)

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, safeW, safeH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 2_500_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()

            for (i in 0 until totalFrames) {
                val progress = i.toFloat() / totalFrames
                onProgress(progress * 0.95f)
                val sourceTimeUs = (trimEndMs - ((durationMs * i) / totalFrames)) * 1000L
                val frame = retriever.getFrameAtTime(sourceTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    val canvas: Canvas = inputSurface.lockCanvas(null)
                    try {
                        val destRect = android.graphics.Rect(0, 0, safeW, safeH)
                        canvas.drawBitmap(frame, null, destRect, null)
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                        frame.recycle()
                    }
                }

                while (true) {
                    val outIdx = encoder.dequeueOutputBuffer(bufferInfo, 2000)
                    if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    } else if (outIdx >= 0) {
                        val encoded = encoder.getOutputBuffer(outIdx)
                        if (encoded != null && bufferInfo.size > 0 && muxerStarted) {
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            bufferInfo.presentationTimeUs = (i * 1_000_000L) / fps
                            muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                    } else {
                        break
                    }
                }
            }

            encoder.signalEndOfInputStream()
            while (true) {
                val outIdx = encoder.dequeueOutputBuffer(bufferInfo, 5000)
                if (outIdx >= 0) {
                    val encoded = encoder.getOutputBuffer(outIdx)
                    if (encoded != null && bufferInfo.size > 0 && muxerStarted &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    ) {
                        encoded.position(bufferInfo.offset)
                        encoded.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                    }
                    encoder.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    break
                }
            }

            onProgress(1f)
            Result.success(Uri.fromFile(outFile))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try {
                encoder?.stop()
                encoder?.release()
            } catch (_: Exception) {
            }
            try {
                muxer?.stop()
                muxer?.release()
            } catch (_: Exception) {
            }
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }
}

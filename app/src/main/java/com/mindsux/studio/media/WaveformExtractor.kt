package com.mindsux.studio.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs

object WaveformExtractor {
    suspend fun extractWaveform(
        context: Context,
        uri: Uri,
        bucketCount: Int = 72
    ): List<Float> = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) {
                return@withContext List(bucketCount) { 0.15f }
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = audioFormat.getString(MediaFormat.KEY_MIME)!!
            val durationUs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                audioFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1_000_000L)
            } else {
                5_000_000L
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(audioFormat, null, null, 0)
            codec.start()

            val buckets = FloatArray(bucketCount)
            val bufferInfo = MediaCodec.BufferInfo()
            var isInputDone = false
            var isOutputDone = false
            var processedFrames = 0
            val maxFramesToSample = 400 // Cap work for fast UI on Redmi 12C

            while (!isOutputDone && processedFrames < maxFramesToSample) {
                if (!isInputDone) {
                    val inIdx = codec.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val inputBuffer = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inputBuffer, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            isInputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                            // Skip ahead slightly on very long files for speed
                            if (durationUs > 20_000_000L) {
                                val nextStep = extractor.sampleTime + (durationUs / (bucketCount * 2))
                                if (nextStep < durationUs) extractor.seekTo(nextStep, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 5000)
                if (outIdx >= 0) {
                    val outBuffer = codec.getOutputBuffer(outIdx)
                    if (outBuffer != null && bufferInfo.size > 0) {
                        outBuffer.position(bufferInfo.offset)
                        outBuffer.limit(bufferInfo.offset + bufferInfo.size)
                        val shortBuffer = outBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        var peak = 0
                        val step = (shortBuffer.remaining() / 32).coerceAtLeast(1)
                        var idx = 0
                        while (idx < shortBuffer.remaining()) {
                            val amp = abs(shortBuffer.get(idx).toInt())
                            if (amp > peak) peak = amp
                            idx += step
                        }
                        val bucketIdx = ((bufferInfo.presentationTimeUs.toDouble() / durationUs) * bucketCount)
                            .toInt().coerceIn(0, bucketCount - 1)
                        val norm = (peak / 32767f).coerceIn(0.08f, 1f)
                        if (norm > buckets[bucketIdx]) buckets[bucketIdx] = norm
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    processedFrames++
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        isOutputDone = true
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && isInputDone) {
                    break
                }
            }

            // Fill empty buckets smoothly
            for (i in buckets.indices) {
                if (buckets[i] == 0f) {
                    buckets[i] = 0.15f + (i % 3) * 0.08f
                }
            }
            buckets.toList()
        } catch (_: Exception) {
            List(bucketCount) { i -> 0.2f + ((i * 7) % 5) * 0.12f }
        } finally {
            try {
                codec?.stop()
                codec?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
    }
}

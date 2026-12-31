package com.mindsux.studio.media

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
class FadeVolumeAudioProcessor(
    private val volume: Float = 1.0f,
    private val fadeInMs: Long = 0L,
    private val fadeOutMs: Long = 0L,
    private val totalDurationMs: Long = 0L
) : BaseAudioProcessor() {

    private var processedBytes: Long = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        processedBytes = 0L
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val bytesPerSecond = (inputAudioFormat.sampleRate * inputAudioFormat.channelCount * 2).coerceAtLeast(1)

        val shortIn = inputBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val shortOut = outputBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()

        val count = shortIn.remaining()
        for (i in 0 until count) {
            val currentMs = ((processedBytes + i * 2L) * 1000L) / bytesPerSecond
            var gain = volume
            if (fadeInMs > 0 && currentMs < fadeInMs) {
                gain *= (currentMs.toFloat() / fadeInMs.toFloat()).coerceIn(0f, 1f)
            }
            if (fadeOutMs > 0 && totalDurationMs > fadeOutMs && currentMs > (totalDurationMs - fadeOutMs)) {
                val rem = (totalDurationMs - currentMs).coerceAtLeast(0L)
                gain *= (rem.toFloat() / fadeOutMs.toFloat()).coerceIn(0f, 1f)
            }
            val sample = (shortIn.get(i) * gain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            shortOut.put(sample.toShort())
        }

        processedBytes += remaining
        inputBuffer.position(inputBuffer.limit())
        outputBuffer.position(0)
        outputBuffer.limit(remaining)
    }

    override fun onFlush() {
        processedBytes = 0L
    }

    override fun onReset() {
        processedBytes = 0L
    }
}

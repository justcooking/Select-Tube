package com.selecttube.app.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Real-time loudness leveling (Stable Volume) audio processor for Media3 / ExoPlayer.
 *
 * Operates directly on 16-bit PCM frames inside [androidx.media3.exoplayer.audio.DefaultAudioSink],
 * ensuring consistent behavior across Android API 26+, speakers, and Bluetooth codecs without
 * relying on OEM-specific `DynamicsProcessing` audio HAL effects.
 *
 * DSP design:
 * - Rolling RMS loudness estimation with a noise-floor gate (~-45 dBFS) to prevent boosting hiss
 *   during quiet pauses.
 * - Upward gain capped at +12 dB and downward attenuation at -12 dB around a -16 dBFS target RMS.
 * - Asymmetric smoothing: fast attack (~25 ms) to catch sudden loud spikes, slow release (~400 ms)
 *   so volume adjustments feel natural and non-pumpy.
 * - Soft-knee `tanh` limiter on the output to prevent harsh digital clipping.
 */
@UnstableApi
class StableVolumeAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var enabled: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                if (!value) {
                    currentGain = 1.0f
                    smoothedRms = TARGET_RMS
                }
            }
        }

    @Volatile
    private var currentGain: Float = 1.0f

    @Volatile
    private var smoothedRms: Float = TARGET_RMS

    private var attackCoeff: Float = 0.0f
    private var releaseCoeff: Float = 0.0f

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8_000).toFloat()
        // Attack ~25 ms, release ~400 ms per frame
        attackCoeff = exp(-1.0f / (ATTACK_SECONDS * sampleRate))
        releaseCoeff = exp(-1.0f / (RELEASE_SECONDS * sampleRate))
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        if (!enabled) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val totalSamples = remaining / 2
        val totalFrames = totalSamples / channels
        if (totalFrames <= 0) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        // Keep input order consistent for reading 16-bit little-endian PCM samples.
        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        // 1. Measure block RMS energy across all channels
        val startPos = inputBuffer.position()
        var sumSquares = 0.0
        for (i in 0 until totalSamples) {
            val sample = inputBuffer.getShort(startPos + i * 2) / 32768.0
            sumSquares += sample * sample
        }
        val blockRms = sqrt(sumSquares / totalSamples).toFloat()

        // 2. Determine target gain only when signal is above the noise floor
        val targetGain = if (blockRms > NOISE_FLOOR_RMS) {
            // Smooth RMS envelope (faster upward tracking, slower decay)
            val rmsWeight = if (blockRms > smoothedRms) 0.35f else 0.08f
            smoothedRms += (blockRms - smoothedRms) * rmsWeight
            (TARGET_RMS / smoothedRms.coerceAtLeast(NOISE_FLOOR_RMS))
                .coerceIn(MIN_GAIN, MAX_GAIN)
        } else {
            // Gently drift toward unity gain during silence so background hiss isn't boosted
            1.0f
        }

        // 3. Apply sample-by-sample smoothed gain + soft-knee limiter
        val coeff = if (targetGain < currentGain) attackCoeff else releaseCoeff
        var gain = currentGain

        for (frame in 0 until totalFrames) {
            gain = coeff * gain + (1.0f - coeff) * targetGain
            for (ch in 0 until channels) {
                val raw = inputBuffer.short / 32768.0f
                val amplified = raw * gain
                val limited = softLimit(amplified)
                val outSample = (limited * 32767.0f).toInt().coerceIn(-32768, 32767).toShort()
                outputBuffer.putShort(outSample)
            }
        }

        // Copy any trailing partial-frame bytes if present
        while (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer.get())
        }

        currentGain = gain
        outputBuffer.flip()
    }

    override fun onFlush() {
        currentGain = 1.0f
        smoothedRms = TARGET_RMS
    }

    override fun onReset() {
        currentGain = 1.0f
        smoothedRms = TARGET_RMS
    }

    private fun softLimit(sample: Float): Float {
        val absVal = abs(sample)
        if (absVal <= LIMITER_THRESHOLD) return sample
        val sign = if (sample >= 0f) 1f else -1f
        val excess = absVal - LIMITER_THRESHOLD
        val headroom = 1.0f - LIMITER_THRESHOLD
        return sign * (LIMITER_THRESHOLD + headroom * tanh(excess / headroom))
    }

    companion object {
        // -16 dBFS target RMS loudness
        private const val TARGET_RMS = 0.1585f

        // -45 dBFS noise-floor gate
        private const val NOISE_FLOOR_RMS = 0.0056f

        // +12 dB max boost / -12 dB max cut
        private const val MAX_GAIN = 3.98f
        private const val MIN_GAIN = 0.25f

        // Soft limiter knee threshold (-1.5 dBFS approx)
        private const val LIMITER_THRESHOLD = 0.85f

        private const val ATTACK_SECONDS = 0.025f
        private const val RELEASE_SECONDS = 0.400f
    }
}

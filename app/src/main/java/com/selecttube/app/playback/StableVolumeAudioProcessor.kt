package com.selecttube.app.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Real-time automatic loudness normalizer ("Stable Volume") implemented as a Media3
 * [BaseAudioProcessor].
 *
 * Operates directly on decoded 16-bit PCM inside ExoPlayer's audio pipeline so loudness
 * leveling behaves identically across Android versions (API 26+), OEM audio HALs,
 * speakers, wired headphones, and Bluetooth codecs.
 *
 * Design:
 * - Rolling RMS envelope with fast attack (~25 ms) and slow release (~420 ms)
 * - Noise-floor gate (-45 dBFS) so quiet pauses never pump background mic hiss
 * - Bounded gain (-12 dB .. +11 dB) targeting -15 dBFS RMS
 * - Smooth gain ramping on enable/disable to avoid clicks or pops
 * - Soft-knee tanh peak limiter above 0.85 full-scale to prevent clipping distortion
 */
@OptIn(UnstableApi::class)
class StableVolumeAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var enabled: Boolean = false

    private var sampleRate: Int = 48_000
    private var channelCount: Int = 2
    private var frameBuffer: FloatArray = FloatArray(2)

    private var rmsAttackAlpha: Float = 0.01f
    private var rmsReleaseAlpha: Float = 0.0005f
    private var gainAttackAlpha: Float = 0.01f
    private var gainReleaseAlpha: Float = 0.0004f

    private var rmsSquared: Float = TARGET_RMS * TARGET_RMS * 0.25f
    private var currentGain: Float = 1.0f

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
        channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        if (frameBuffer.size < channelCount) {
            frameBuffer = FloatArray(channelCount)
        }

        // Per-sample exponential smoothing coefficients derived from time constants
        rmsAttackAlpha = timeConstantToAlpha(0.025f, sampleRate)
        rmsReleaseAlpha = timeConstantToAlpha(0.420f, sampleRate)
        gainAttackAlpha = timeConstantToAlpha(0.020f, sampleRate)
        gainReleaseAlpha = timeConstantToAlpha(0.450f, sampleRate)

        return inputAudioFormat
    }

    override fun onFlush() {
        rmsSquared = TARGET_RMS * TARGET_RMS * 0.25f
        currentGain = 1.0f
    }

    override fun onReset() {
        rmsSquared = TARGET_RMS * TARGET_RMS * 0.25f
        currentGain = 1.0f
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)

        // Zero-overhead passthrough once disabled and gain has settled back to unity
        if (!enabled && abs(currentGain - 1.0f) < 0.002f) {
            currentGain = 1.0f
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        val channels = channelCount
        val bytesPerFrame = channels * 2
        val frameCount = remaining / bytesPerFrame
        val isActive = enabled

        for (frame in 0 until frameCount) {
            var energySum = 0f
            for (ch in 0 until channels) {
                val sample = inputBuffer.short.toFloat() * INV_SHORT_MAX
                frameBuffer[ch] = sample
                energySum += sample * sample
            }
            val frameEnergy = energySum / channels

            val envAlpha = if (frameEnergy > rmsSquared) rmsAttackAlpha else rmsReleaseAlpha
            rmsSquared += envAlpha * (frameEnergy - rmsSquared)
            val rms = sqrt(rmsSquared.coerceAtLeast(1e-12f))

            val desiredGain = when {
                !isActive -> 1.0f
                rms < NOISE_FLOOR_RMS -> currentGain + 0.0005f * (1.0f - currentGain)
                else -> (TARGET_RMS / rms).coerceIn(MIN_GAIN, MAX_GAIN)
            }

            val gainAlpha = if (desiredGain < currentGain) gainAttackAlpha else gainReleaseAlpha
            currentGain += gainAlpha * (desiredGain - currentGain)

            for (ch in 0 until channels) {
                val scaled = frameBuffer[ch] * currentGain
                val limited = softLimit(scaled)
                val pcm = (limited * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                outputBuffer.putShort(pcm.toShort())
            }
        }

        // Copy any trailing partial-frame bytes defensively
        while (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer.get())
        }

        outputBuffer.flip()
    }

    private fun softLimit(sample: Float): Float {
        val absVal = abs(sample)
        if (absVal <= LIMITER_KNEE) return sample
        val excess = (absVal - LIMITER_KNEE) / LIMITER_HEADROOM
        val shaped = LIMITER_KNEE + LIMITER_HEADROOM * tanh(excess.toDouble()).toFloat()
        return if (sample >= 0f) shaped else -shaped
    }

    private fun timeConstantToAlpha(seconds: Float, rate: Int): Float {
        return (1.0 - exp(-1.0 / (seconds * rate))).toFloat().coerceIn(0.00001f, 1.0f)
    }

    companion object {
        private const val INV_SHORT_MAX = 1f / 32768f

        // -15 dBFS target RMS level
        private val TARGET_RMS = 10f.pow(-15f / 20f)

        // -45 dBFS noise-floor gate
        private val NOISE_FLOOR_RMS = 10f.pow(-45f / 20f)

        // Bounded gain window: -12 dB .. +11 dB
        private val MIN_GAIN = 10f.pow(-12f / 20f)
        private val MAX_GAIN = 10f.pow(11f / 20f)

        private const val LIMITER_KNEE = 0.85f
        private const val LIMITER_HEADROOM = 0.13f
    }
}

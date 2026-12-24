package com.selecttube.app.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Real-time loudness normalizer (AGC + noise-floor gate + soft-knee limiter) for ExoPlayer.
 *
 * Operates directly on 16-bit PCM samples inside Media3's audio sink so behavior is consistent
 * across Android 8+ (API 26+), speakers, wired headphones, and Bluetooth earbuds.
 */
@UnstableApi
class StableVolumeAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var isEnabled: Boolean = false

    private var smoothedGain: Float = 1.0f
    private var rmsEnvelope: Float = 0.0f
    private var attackCoeff: Float = 0.0f
    private var releaseCoeff: Float = 0.0f
    private var rmsCoeff: Float = 0.0f

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        val sampleRate = inputAudioFormat.sampleRate.toFloat().coerceAtLeast(8_000f)
        // Fast attack (~25ms) to catch sudden loud bursts, slow release (~400ms) to avoid pumping
        attackCoeff = exp(-1.0f / (sampleRate * 0.025f))
        releaseCoeff = exp(-1.0f / (sampleRate * 0.400f))
        // Rolling RMS window (~150ms)
        rmsCoeff = exp(-1.0f / (sampleRate * 0.150f))
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        if (!isEnabled || inputAudioFormat.channelCount <= 0) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        val channels = inputAudioFormat.channelCount
        val frameCount = remaining / (2 * channels)
        if (frameCount <= 0) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        val sampleScale = 1.0f / 32768.0f
        for (f in 0 until frameCount) {
            var frameSumSq = 0.0f
            val basePos = inputBuffer.position()
            for (c in 0 until channels) {
                val sample = inputBuffer.getShort(basePos + c * 2).toFloat() * sampleScale
                frameSumSq += sample * sample
            }
            val framePower = frameSumSq / channels
            rmsEnvelope = rmsCoeff * rmsEnvelope + (1.0f - rmsCoeff) * framePower
            val rms = sqrt(rmsEnvelope.coerceAtLeast(0.0f))

            val targetGain = if (rms > NOISE_FLOOR_LINEAR) {
                (TARGET_RMS_LINEAR / rms).coerceIn(MIN_GAIN_LINEAR, MAX_GAIN_LINEAR)
            } else {
                // Hold or gently relax toward unity during near-silence so background hiss isn't boosted
                1.0f
            }

            val coeff = if (targetGain < smoothedGain) attackCoeff else releaseCoeff
            smoothedGain = coeff * smoothedGain + (1.0f - coeff) * targetGain

            for (c in 0 until channels) {
                val raw = inputBuffer.getShort().toFloat() * sampleScale
                val boosted = raw * smoothedGain
                val limited = softLimit(boosted)
                val pcmOut = (limited * 32767.0f).toInt().coerceIn(-32768, 32767).toShort()
                outputBuffer.putShort(pcmOut)
            }
        }

        // Copy any trailing leftover byte if buffer wasn't frame-aligned
        if (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer)
        }
        outputBuffer.flip()
    }

    override fun onFlush() {
        smoothedGain = 1.0f
        rmsEnvelope = 0.0f
    }

    override fun onReset() {
        smoothedGain = 1.0f
        rmsEnvelope = 0.0f
    }

    private fun softLimit(sample: Float): Float {
        val absVal = abs(sample)
        if (absVal <= LIMITER_THRESHOLD) return sample
        val sign = if (sample >= 0f) 1f else -1f
        val excess = (absVal - LIMITER_THRESHOLD) / (1f - LIMITER_THRESHOLD)
        return sign * (LIMITER_THRESHOLD + (1f - LIMITER_THRESHOLD) * tanh(excess.toDouble()).toFloat())
    }

    companion object {
        // Target RMS loudness: ~ -16 dBFS
        private val TARGET_RMS_LINEAR = 10.0.pow(-16.0 / 20.0).toFloat()
        // Noise floor gate: ~ -45 dBFS (avoid boosting silence / room hiss)
        private val NOISE_FLOOR_LINEAR = 10.0.pow(-45.0 / 20.0).toFloat()
        // Cap upward boost at +12 dB and attenuation at -18 dB
        private val MAX_GAIN_LINEAR = 10.0.pow(12.0 / 20.0).toFloat()
        private val MIN_GAIN_LINEAR = 10.0.pow(-18.0 / 20.0).toFloat()
        // Soft-knee limiter engages above 0.85 full scale
        private const val LIMITER_THRESHOLD = 0.85f
    }
}

package com.selecttube.app.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Real-time automatic gain control (Stable Volume) audio processor for Media3 ExoPlayer.
 *
 * Operates directly on 16-bit PCM audio inside DefaultAudioSink so behavior is identical
 * across Android API 26–35, Bluetooth earbuds, and built-in speakers without relying on
 * OEM-dependent DynamicsProcessing HALs.
 *
 * Tuning:
 * - Target RMS loudness: ~-16 dBFS (comfortable speech/video level)
 * - Noise-floor gate: -45 dBFS (prevents boosting background hiss during pauses)
 * - Max upward boost: +10 dB; max attenuation: -12 dB
 * - Asymmetric smoothing: fast attack (~25 ms) for sudden spikes, slow release (~400 ms)
 * - Soft-knee tanh limiter near full scale to prevent clipping/distortion
 */
@UnstableApi
class StableVolumeAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var enabled: Boolean = false

    private var sampleRateHz: Int = 44_100
    private var channelCount: Int = 2

    private var currentRms: Float = 0f
    private var currentGain: Float = 1f

    private var rmsCoeff: Float = 0f
    private var attackCoeff: Float = 0f
    private var releaseCoeff: Float = 0f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRateHz = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
        channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        updateCoefficients()
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        if (!enabled) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        val frameBytes = channelCount * 2
        val frameCount = remaining / frameBytes
        if (frameCount == 0) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        var rms = currentRms
        var gain = currentGain

        for (frame in 0 until frameCount) {
            val frameStart = inputBuffer.position()
            var sumSq = 0f
            for (ch in 0 until channelCount) {
                val sample = inputBuffer.getShort(frameStart + ch * 2) / 32768f
                sumSq += sample * sample
            }
            val frameRms = sqrt(sumSq / channelCount)
            rms = rms + rmsCoeff * (frameRms - rms)

            val desiredGain = if (rms > NOISE_GATE_LINEAR) {
                (TARGET_RMS_LINEAR / rms).coerceIn(MIN_GAIN_LINEAR, MAX_GAIN_LINEAR)
            } else {
                1f
            }

            val smoothCoeff = if (desiredGain < gain) attackCoeff else releaseCoeff
            gain += smoothCoeff * (desiredGain - gain)

            for (ch in 0 until channelCount) {
                val rawSample = inputBuffer.short / 32768f
                val scaled = rawSample * gain
                val limited = if (abs(scaled) > LIMITER_KNEE) {
                    tanh(scaled.toDouble()).toFloat()
                } else {
                    scaled
                }
                val outSample = (limited.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                outputBuffer.putShort(outSample)
            }
        }

        // Copy any trailing partial-frame bytes untouched
        if (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer)
        }

        currentRms = rms
        currentGain = gain
        outputBuffer.flip()
    }

    override fun onFlush() {
        currentRms = 0f
        currentGain = 1f
    }

    override fun onReset() {
        currentRms = 0f
        currentGain = 1f
    }

    private fun updateCoefficients() {
        val sr = sampleRateHz.toFloat()
        rmsCoeff = 1f - exp(-1f / max(1f, sr * 0.050f))      // ~50 ms RMS window
        attackCoeff = 1f - exp(-1f / max(1f, sr * 0.025f))   // ~25 ms fast attack
        releaseCoeff = 1f - exp(-1f / max(1f, sr * 0.400f))  // ~400 ms smooth release
    }

    companion object {
        private val TARGET_RMS_LINEAR = 10.0.pow(-16.0 / 20.0).toFloat()   // -16 dBFS
        private val NOISE_GATE_LINEAR = 10.0.pow(-45.0 / 20.0).toFloat()   // -45 dBFS
        private val MAX_GAIN_LINEAR = 10.0.pow(10.0 / 20.0).toFloat()      // +10 dB max boost
        private val MIN_GAIN_LINEAR = 10.0.pow(-12.0 / 20.0).toFloat()     // -12 dB max cut
        private const val LIMITER_KNEE = 0.85f
    }
}

package com.example.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Real-time DJ one-knob biquad sweep filter for Media3 ExoPlayer.
 * sweep in [-1.0, -0.03): Low-Pass Filter (muffled club build-up)
 * sweep in [-0.03, +0.03]: Clean transparent bypass
 * sweep in (+0.03, +1.0]: High-Pass Filter (crisp air sweep)
 */
@OptIn(UnstableApi::class)
class DjBiquadFilterAudioProcessor : BaseAudioProcessor() {

    private data class BiquadCoeffs(
        val bypass: Boolean = true,
        val b0: Double = 1.0,
        val b1: Double = 0.0,
        val b2: Double = 0.0,
        val a1: Double = 0.0,
        val a2: Double = 0.0
    )

    private val coeffLock = Any()

    private var sweepValue: Float = 0.0f
    private var fxEnabled: Boolean = true
    private var sampleRateHz: Int = 44100

    @Volatile
    private var coeffs: BiquadCoeffs = BiquadCoeffs(bypass = true)

    private var channels: Int = 2

    private var x1 = DoubleArray(8)
    private var x2 = DoubleArray(8)
    private var y1 = DoubleArray(8)
    private var y2 = DoubleArray(8)

    fun updateFilter(enabled: Boolean, sweep: Float) {
        synchronized(coeffLock) {
            val clamped = sweep.coerceIn(-1f, 1f)
            if (fxEnabled == enabled && sweepValue == clamped) return
            fxEnabled = enabled
            sweepValue = clamped
            coeffs = computeCoefficientsLocked()
        }
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        channels = inputAudioFormat.channelCount.coerceIn(1, 8)
        resetState()
        synchronized(coeffLock) {
            sampleRateHz = inputAudioFormat.sampleRate.coerceAtLeast(8000)
            coeffs = computeCoefficientsLocked()
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val c = coeffs

        if (c.bypass) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        val lb0 = c.b0
        val lb1 = c.b1
        val lb2 = c.b2
        val la1 = c.a1
        val la2 = c.a2
        val chCount = channels

        var ch = 0
        while (inputBuffer.remaining() >= 2) {
            val sampleInt = inputBuffer.short.toInt()
            val x0 = sampleInt / 32768.0
            val rawY0 = lb0 * x0 + lb1 * x1[ch] + lb2 * x2[ch] - la1 * y1[ch] - la2 * y2[ch]
            val y0 = if (rawY0.isFinite()) rawY0 else 0.0

            x2[ch] = x1[ch]
            x1[ch] = x0
            y2[ch] = y1[ch]
            y1[ch] = y0

            val clamped = (y0 * 32767.0).coerceIn(-32768.0, 32767.0).toInt().toShort()
            outputBuffer.putShort(clamped)

            ch++
            if (ch >= chCount) ch = 0
        }

        // Copy any trailing byte safely if present
        while (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer.get())
        }

        outputBuffer.flip()
    }

    override fun onFlush() {
        resetState()
    }

    override fun onReset() {
        resetState()
    }

    private fun resetState() {
        x1 = DoubleArray(8)
        x2 = DoubleArray(8)
        y1 = DoubleArray(8)
        y2 = DoubleArray(8)
    }

    private fun computeCoefficientsLocked(): BiquadCoeffs {
        val s = sweepValue
        if (!fxEnabled || abs(s) <= 0.03f) {
            return BiquadCoeffs(bypass = true)
        }

        val sr = sampleRateHz.toDouble().coerceAtLeast(8000.0)
        val nyquist = sr * 0.45
        val q = 1.15 // Subtle resonant DJ curve

        return if (s < 0f) {
            // Low-Pass sweep: -0.03 -> 16000Hz down to -1.0 -> 260Hz
            val t = ((-s - 0.03f) / 0.97f).coerceIn(0f, 1f).toDouble()
            val cutoff = (16000.0 * (260.0 / 16000.0).pow(t)).coerceIn(180.0, nyquist)
            val omega = 2.0 * PI * cutoff / sr
            val cosW = cos(omega)
            val sinW = sin(omega)
            val alpha = sinW / (2.0 * q)
            val a0 = 1.0 + alpha

            BiquadCoeffs(
                bypass = false,
                b0 = ((1.0 - cosW) * 0.5) / a0,
                b1 = (1.0 - cosW) / a0,
                b2 = ((1.0 - cosW) * 0.5) / a0,
                a1 = (-2.0 * cosW) / a0,
                a2 = (1.0 - alpha) / a0
            )
        } else {
            // High-Pass sweep: +0.03 -> 80Hz up to +1.0 -> 4400Hz
            val t = ((s - 0.03f) / 0.97f).coerceIn(0f, 1f).toDouble()
            val cutoff = (80.0 * (4400.0 / 80.0).pow(t)).coerceIn(60.0, nyquist)
            val omega = 2.0 * PI * cutoff / sr
            val cosW = cos(omega)
            val sinW = sin(omega)
            val alpha = sinW / (2.0 * q)
            val a0 = 1.0 + alpha

            BiquadCoeffs(
                bypass = false,
                b0 = ((1.0 + cosW) * 0.5) / a0,
                b1 = (-(1.0 + cosW)) / a0,
                b2 = ((1.0 + cosW) * 0.5) / a0,
                a1 = (-2.0 * cosW) / a0,
                a2 = (1.0 - alpha) / a0
            )
        }
    }
}

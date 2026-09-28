package com.anandgaur.lensiq.haptics

import javax.inject.Inject
import javax.inject.Singleton

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.RequiresApi

/**
 * FEATURE 4 — a physical AI vocabulary. Each pattern means exactly ONE thing, so
 * users learn to "feel" what the AI sees within minutes:
 *
 *   • Face detected      → one gentle pulse            (40ms @ amp 60)
 *   • Text detected      → two short pulses            (waveform)
 *   • Object detected    → pulse whose strength scales with confidence
 *   • Low confidence     → one slow, soft pulse        ("I'm not sure")
 *   • Photo captured     → one strong, clear buzz      (80ms @ amp 150)
 *
 * Meaningful, not noisy. Every call is a no-op if the device has no vibrator.
 */
@Singleton
class HapticFeedbackController @Inject constructor(
    private val vibrator: Vibrator,
) {
    private val hasAmplitudeControl: Boolean by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator.hasAmplitudeControl()
    }

    fun onFaceDetected() = oneShot(durationMs = 40, amplitude = 60)

    fun onTextDetected() = waveform(
        timings = longArrayOf(0, 30, 60, 30),
        amplitudes = intArrayOf(0, 90, 0, 90),
    )

    /** Amplitude scales with detector confidence (0..1) → firmer buzz = surer AI. */
    fun onObjectDetected(confidence: Float) {
        val amp = (60 + (confidence.coerceIn(0f, 1f) * 195)).toInt().coerceIn(1, 255)
        oneShot(durationMs = 50, amplitude = amp)
    }

    /** Slow, soft pulse — the AI is uncertain. */
    fun onLowConfidence() = oneShot(durationMs = 120, amplitude = 40)

    /** Strong, unmistakable buzz on shutter. */
    fun onPhotoCapture() = oneShot(durationMs = 80, amplitude = 150)

    private fun oneShot(durationMs: Long, amplitude: Int) {
        if (!vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val amp = if (hasAmplitudeControl) amplitude else VibrationEffect.DEFAULT_AMPLITUDE
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amp))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    }

    private fun waveform(timings: LongArray, amplitudes: IntArray) {
        if (!vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = if (hasAmplitudeControl) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(timings, -1)
        }
    }
}

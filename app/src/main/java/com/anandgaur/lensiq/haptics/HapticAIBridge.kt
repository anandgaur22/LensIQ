package com.anandgaur.lensiq.haptics

import javax.inject.Inject
import javax.inject.Singleton

import com.anandgaur.lensiq.domain.model.Detection

/**
 * FEATURE 4 — translates AI detection results into the haptic vocabulary.
 *
 * Sits between the detectors and [HapticFeedbackController]. Checks the user's
 * haptics preference first (some love the feedback, some find it distracting),
 * then routes each kind of detection to its one true pattern. Debounced so a
 * steadily-detected object doesn't buzz on every single frame.
 */
@Singleton
class HapticAIBridge @Inject constructor(
    private val haptics: HapticFeedbackController,
) {
    /** Mirrors the "Haptic feedback" toggle AND the remote kill switch. */
    @Volatile var enabled: Boolean = true

    private var lastFaceAt = 0L
    private var lastObjectAt = 0L
    private var lastTextAt = 0L

    fun onDetections(detections: List<Detection>) {
        if (!enabled || detections.isEmpty()) return
        val now = System.currentTimeMillis()

        val face = detections.firstOrNull { it.isFace }
        if (face != null && now - lastFaceAt > DEBOUNCE_MS) {
            lastFaceAt = now
            haptics.onFaceDetected()
            return // a face is the headline; don't stack an object buzz on top
        }

        val best = detections.maxByOrNull { it.confidence } ?: return
        if (now - lastObjectAt <= DEBOUNCE_MS) return
        lastObjectAt = now
        if (best.confidence >= HIGH_CONFIDENCE) {
            haptics.onObjectDetected(best.confidence)
        } else {
            haptics.onLowConfidence()
        }
    }

    fun onTextDetected() {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastTextAt <= DEBOUNCE_MS) return
        lastTextAt = now
        haptics.onTextDetected()
    }

    fun onPhotoCapture() {
        // Shutter feedback is always useful; not gated by the AI-haptics toggle.
        haptics.onPhotoCapture()
    }

    companion object {
        private const val HIGH_CONFIDENCE = 0.6f
        private const val DEBOUNCE_MS = 1_200L
    }
}

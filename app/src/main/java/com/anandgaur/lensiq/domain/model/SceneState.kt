package com.anandgaur.lensiq.domain.model

import androidx.compose.runtime.Immutable

/**
 * Aggregated, UI-facing state produced by the four independent AI pipelines.
 * Each field is updated on its own timescale and none blocks another.
 */
@Immutable
data class SceneState(
    // Fast layer — MediaPipe, ~5 FPS.
    val detections: List<Detection> = emptyList(),
    // Rich layer — Gemini, every ~5s.
    val sceneDescription: String = "",
    // Accessibility — ML Kit OCR.
    val detectedText: String = "",
    // Estimated distance (metres) to the nearest salient object, if ARCore is available.
    val nearestDistanceMeters: Float? = null,
)

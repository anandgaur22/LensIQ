package com.anandgaur.lensiq.domain.model

import androidx.compose.runtime.Immutable

/**
 * A single object detected by the fast on-device MediaPipe pipeline.
 *
 * Bounding box is expressed in the coordinate space of the analysed image
 * (see [imageWidth]/[imageHeight]). The overlay converts these to screen
 * coordinates at draw time — never store screen coordinates here, because the
 * preview can be resized independently of the analysis resolution.
 */
@Immutable
data class Detection(
    val label: String,
    val confidence: Float,
    // Bounding box in image pixels.
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    // The dimensions of the frame these coordinates were computed against.
    val imageWidth: Int,
    val imageHeight: Int,
    // Rotation (degrees) the source frame was captured at, so the overlay can align.
    val rotationDegrees: Int = 0,
) {
    val confidencePercent: Int get() = (confidence * 100).toInt()

    val isFace: Boolean
        get() = label.equals("person", ignoreCase = true) ||
            label.equals("face", ignoreCase = true)
}

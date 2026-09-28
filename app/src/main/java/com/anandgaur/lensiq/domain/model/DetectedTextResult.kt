package com.anandgaur.lensiq.domain.model

/** Result of an OCR pass over a single frame. */
data class DetectedTextResult(
    val text: String,
    val isNew: Boolean,
)

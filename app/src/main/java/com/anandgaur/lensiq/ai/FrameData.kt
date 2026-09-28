package com.anandgaur.lensiq.ai

import android.graphics.Bitmap

/**
 * An owned, upright RGB snapshot of one camera frame plus timing metadata.
 *
 * Critically, [bitmap] is a COPY that outlives the originating ImageProxy — the
 * proxy is closed the instant [MultiAIFrameAnalyser.analyze] returns, but the
 * async pipelines (MediaPipe detectAsync, Gemini network calls) keep working
 * long after. They must never touch the ImageProxy directly.
 */
data class FrameData(
    val bitmap: Bitmap,
    val timestampMs: Long,
    val frameIndex: Long,
)

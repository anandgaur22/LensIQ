package com.anandgaur.lensiq.ai

import javax.inject.Inject
import javax.inject.Singleton

import android.graphics.Bitmap
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.tasks.await

/**
 * FEATURE 3 (Phase 1) — immediate, on-device tagging with ML Kit Image Labeling.
 *
 * Runs the instant a photo is captured (<100 ms) so the shot lands in the
 * gallery already tagged ("dog", "outdoor", "sunny"). This NEVER blocks the
 * shutter — capture happens first, then this runs on the returned bitmap.
 */
@Singleton
class ImmediateTagger @Inject constructor() {

    private val labeler = ImageLabeling.getClient(
        ImageLabelerOptions.Builder()
            .setConfidenceThreshold(CONFIDENCE_THRESHOLD)
            .build()
    )

    suspend fun tag(bitmap: Bitmap): List<String> = try {
        val image = InputImage.fromBitmap(bitmap, 0)
        labeler.process(image).await()
            .sortedByDescending { it.confidence }
            .map { it.text }
    } catch (t: Throwable) {
        Log.w(TAG, "immediate tagging failed: ${t.message}")
        emptyList()
    }

    companion object {
        private const val TAG = "ImmediateTagger"
        private const val CONFIDENCE_THRESHOLD = 0.75f
    }
}

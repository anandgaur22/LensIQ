package com.anandgaur.lensiq.accessibility

import javax.inject.Inject
import javax.inject.Singleton
import dagger.hilt.android.qualifiers.ApplicationContext

import android.content.Context

/**
 * FEATURE 2 (optional) — distance-to-object estimation.
 *
 * The ARCore dependency has been removed for now because its native library is
 * not 16 KB-page aligned (an Android 15 / Google Play requirement) and the depth
 * feature is not yet implemented. This class keeps the intended API so the rest
 * of the app can consume distances once real depth is wired in; until then it
 * reports "unsupported" and the narrator simply omits distance.
 *
 * TODO: Re-add a 16 KB-aligned ARCore build and implement `estimateDistance`
 *       with `frame.hitTest(x, y)` against a live ARCore Session + GL surface
 *       (see README → "ARCore distance estimation"). Restore the availability
 *       check via `ArCoreApk.getInstance().checkAvailability(context)`.
 */
@Singleton
class DistanceEstimator @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** True once a 16 KB-aligned ARCore Session is available. Stubbed to false. */
    fun isSupported(): Boolean = false

    /**
     * Estimate distance (metres) to the object centred at the normalised point
     * (x, y) in [0,1]. Returns null while depth is unavailable.
     */
    @Suppress("UNUSED_PARAMETER")
    fun estimateDistance(normalizedX: Float, normalizedY: Float): Float? = null

    /** Format a distance for speech, rounding to a helpful granularity. */
    fun describe(meters: Float): String {
        val rounded = (meters * 2).toInt() / 2f // nearest 0.5 m
        return "about $rounded metres away"
    }
}

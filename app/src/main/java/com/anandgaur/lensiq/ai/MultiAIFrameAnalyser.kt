package com.anandgaur.lensiq.ai

import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy

/**
 * THE single-analyser dispatch — the architectural heart of LensIQ.
 *
 * CameraX allows exactly ONE ImageAnalysis.Analyzer, but we need to feed several
 * AI pipelines. So this one analyser converts each frame once and dispatches to
 * every pipeline. Crucially, the pipelines run INDEPENDENTLY: each owns its own
 * rate limiting, coroutine scope and failure handling, so a slow Gemini call can
 * never stall the fast on-device object detector or haptics.
 *
 * Rules that are non-negotiable:
 *   • Use STRATEGY_KEEP_ONLY_LATEST on the ImageAnalysis (set at bind time) so
 *     frames are dropped rather than queued.
 *   • ALWAYS close the ImageProxy in a finally block — the #1 cause of
 *     CameraX + AI freezes/crashes.
 */
class MultiAIFrameAnalyser(
    private val objectDetector: ObjectDetectorPipeline,
    private val geminiSceneAnalyser: GeminiSceneAnalyser,
    private val textDetector: TextInSceneDetector,
) : ImageAnalysis.Analyzer {

    private var frameIndex = 0L

    override fun analyze(imageProxy: ImageProxy) {
        try {
            val bitmap = imageProxy.toUprightBitmap()
            val frame = FrameData(
                bitmap = bitmap,
                timestampMs = System.currentTimeMillis(),
                frameIndex = frameIndex++,
            )

            // Fan out. Each call returns immediately; heavy work happens on the
            // pipeline's own thread/scope. None can block another.
            objectDetector.process(frame)        // fast, on-device, every 6th frame
            geminiSceneAnalyser.maybeProcess(frame) // rich, rate-limited to 5 s
            textDetector.processFrame(frame)     // OCR for accessibility
        } catch (t: Throwable) {
            Log.w(TAG, "frame dispatch failed: ${t.message}")
        } finally {
            imageProxy.close() // CRITICAL — always, even on error.
        }
    }

    companion object {
        private const val TAG = "MultiAIFrameAnalyser"
    }
}

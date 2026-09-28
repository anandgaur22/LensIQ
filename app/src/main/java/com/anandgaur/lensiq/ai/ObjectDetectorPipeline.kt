package com.anandgaur.lensiq.ai

import javax.inject.Inject
import javax.inject.Singleton
import dagger.hilt.android.qualifiers.ApplicationContext

import android.content.Context
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetectorResult
import com.anandgaur.lensiq.domain.model.Detection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * FEATURE 1 (fast layer) — on-device object detection with MediaPipe.
 *
 * Runs in [RunningMode.LIVE_STREAM] with a GPU delegate. To avoid thermal
 * throttling (30 FPS continuous inference cooks the SoC in ~4 minutes and
 * shreds battery), we only submit every 6th frame → ~5 FPS, which is
 * imperceptibly different to the user but hugely kinder to the device.
 *
 * Results arrive asynchronously on MediaPipe's callback thread; we publish them
 * to [detections] and also invoke [onResults] so the ViewModel can fan them out
 * to haptics and narration without blocking the camera thread.
 *
 * TODO: Download the EfficientDet-Lite0 model and place it at
 *       app/src/main/assets/efficientdet_lite0.tflite (see README).
 */
@Singleton
class ObjectDetectorPipeline @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private var detector: ObjectDetector? = null

    private val _detections = MutableStateFlow<List<Detection>>(emptyList())
    val detections: StateFlow<List<Detection>> = _detections.asStateFlow()

    /** Optional side-channel for haptics/narration. Set by the ViewModel. */
    var onResults: ((List<Detection>) -> Unit)? = null

    /** True while the pipeline is allowed to run (gated by the remote kill switch). */
    @Volatile var enabled: Boolean = true

    fun initialize() {
        if (detector != null) return
        detector = createDetector(useGpu = true) ?: createDetector(useGpu = false)
        if (detector == null) {
            Log.e(TAG, "ObjectDetector failed to init — is $MODEL_ASSET in assets/?")
        }
    }

    private fun createDetector(useGpu: Boolean): ObjectDetector? = try {
        val base = BaseOptions.builder()
            .setModelAssetPath(MODEL_ASSET)
            .setDelegate(if (useGpu) Delegate.GPU else Delegate.CPU)
            .build()

        val options = ObjectDetector.ObjectDetectorOptions.builder()
            .setBaseOptions(base)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setScoreThreshold(SCORE_THRESHOLD)
            .setMaxResults(MAX_RESULTS)
            .setResultListener(::onDetectorResult)
            .setErrorListener { e -> Log.w(TAG, "detect error: ${e.message}") }
            .build()

        ObjectDetector.createFromOptions(context, options)
    } catch (t: Throwable) {
        Log.w(TAG, "createDetector(gpu=$useGpu) failed: ${t.message}")
        null
    }

    /**
     * Called for EVERY frame by the analyzer. Cheap frame-skip lives here so the
     * pipeline owns its own rate limiting (5 FPS from a 30 FPS stream).
     */
    fun process(frame: FrameData) {
        if (!enabled) return
        if (frame.frameIndex % FRAME_INTERVAL != 0L) return
        val det = detector ?: return
        try {
            val mpImage = BitmapImageBuilder(frame.bitmap).build()
            det.detectAsync(mpImage, frame.timestampMs)
        } catch (t: Throwable) {
            Log.w(TAG, "detectAsync failed: ${t.message}")
        }
    }

    private fun onDetectorResult(result: ObjectDetectorResult, input: com.google.mediapipe.framework.image.MPImage) {
        val w = input.width
        val h = input.height
        val mapped = result.detections().mapNotNull { d ->
            val category = d.categories().maxByOrNull { it.score() } ?: return@mapNotNull null
            val box = d.boundingBox()
            Detection(
                label = category.categoryName(),
                confidence = category.score(),
                left = box.left,
                top = box.top,
                right = box.right,
                bottom = box.bottom,
                imageWidth = w,
                imageHeight = h,
            )
        }
        _detections.value = mapped
        onResults?.invoke(mapped)
    }

    fun close() {
        detector?.close()
        detector = null
    }

    companion object {
        private const val TAG = "ObjectDetectorPipeline"
        const val MODEL_ASSET = "efficientdet_lite0.tflite"
        // Every 6th frame of a 30 FPS stream ≈ 5 FPS.
        const val FRAME_INTERVAL = 6L
        private const val SCORE_THRESHOLD = 0.4f
        private const val MAX_RESULTS = 5
    }
}

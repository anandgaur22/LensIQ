package com.anandgaur.lensiq.ai

import javax.inject.Inject
import javax.inject.Singleton

import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * FEATURE 2 — text-in-scene OCR with ML Kit. Reads menus, signs, medicine
 * bottles for blind users. Runs on its own light cadence and only announces
 * NEW text (so it doesn't repeat the same sign every frame).
 */
@Singleton
class TextInSceneDetector @Inject constructor() {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val inFlight = AtomicBoolean(false)
    @Volatile private var lastRunAt = 0L
    @Volatile private var lastText = ""

    private val _detectedText = MutableStateFlow("")
    val detectedText: StateFlow<String> = _detectedText.asStateFlow()

    /** Invoked with freshly-detected (new) text — wired to the narrator. */
    var onNewText: ((String) -> Unit)? = null

    @Volatile var enabled: Boolean = true

    fun processFrame(frame: FrameData) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastRunAt < OCR_INTERVAL_MS) return
        if (!inFlight.compareAndSet(false, true)) return
        lastRunAt = now

        // Bitmap is already upright, so rotation = 0.
        val image = InputImage.fromBitmap(frame.bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { result ->
                val text = result.text.trim()
                if (text.isNotEmpty() && text != lastText) {
                    lastText = text
                    _detectedText.value = text
                    onNewText?.invoke(text)
                }
            }
            .addOnFailureListener { e -> Log.w(TAG, "OCR failed: ${e.message}") }
            .addOnCompleteListener { inFlight.set(false) }
    }

    companion object {
        private const val TAG = "TextInSceneDetector"
        private const val OCR_INTERVAL_MS = 1_500L
    }
}

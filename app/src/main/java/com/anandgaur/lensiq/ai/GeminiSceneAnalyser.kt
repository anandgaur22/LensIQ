package com.anandgaur.lensiq.ai

import javax.inject.Inject
import javax.inject.Singleton

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * FEATURE 1 (rich layer) — semantic scene understanding with Gemini 2.0 Flash.
 *
 * Runs on a completely separate timescale from the MediaPipe pipeline: at most
 * once every [GEMINI_INTERVAL_MS] (5 s), on its OWN coroutine scope + IO
 * dispatcher. A slow network round-trip here can NEVER delay object detection or
 * haptics — that independence is the whole point of the architecture.
 *
 * Fails silently: on any error we keep publishing the last good description.
 */
@Singleton
class GeminiSceneAnalyser @Inject constructor(
    private val geminiModels: GeminiModels,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = AtomicBoolean(false)
    @Volatile private var lastRunAt = 0L

    private val _sceneDescription = MutableStateFlow("")
    val sceneDescription: StateFlow<String> = _sceneDescription.asStateFlow()

    @Volatile var enabled: Boolean = true

    /** Called every frame; internally rate-limited to one call per 5 s. */
    fun maybeProcess(frame: FrameData) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastRunAt < GEMINI_INTERVAL_MS) return
        // Only one request in flight at a time — drop frames rather than queue.
        if (!inFlight.compareAndSet(false, true)) return
        lastRunAt = now

        // Snapshot the bitmap on the caller's thread so we don't race the frame.
        val snapshot = frame.bitmap.copy(Bitmap.Config.ARGB_8888, false)

        scope.launch {
            try {
                val model = geminiModels.sceneModel ?: return@launch
                val response = model.generateContent(
                    content {
                        image(snapshot)
                        text(PROMPT)
                    }
                )
                response.text?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    _sceneDescription.value = it
                }
            } catch (t: Throwable) {
                // Silent fail — keep the last description on screen.
                Log.w(TAG, "Gemini scene call failed: ${t.message}")
            } finally {
                snapshot.recycle()
                inFlight.set(false)
            }
        }
    }

    companion object {
        private const val TAG = "GeminiSceneAnalyser"
        const val GEMINI_INTERVAL_MS = 5_000L
        private const val PROMPT =
            "Describe this scene in one sentence for a visually impaired person. " +
                "Be specific and factual."
    }
}

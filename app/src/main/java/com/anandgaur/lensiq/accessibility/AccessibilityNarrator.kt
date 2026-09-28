package com.anandgaur.lensiq.accessibility

import javax.inject.Inject
import javax.inject.Singleton
import dagger.hilt.android.qualifiers.ApplicationContext

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import com.anandgaur.lensiq.domain.model.Detection
import java.util.Locale

/**
 * FEATURE 2 — the voice of LensIQ. Speaks the world to someone who cannot see
 * the screen.
 *
 * Discipline is everything here: we speak only when something NEW appears or
 * changes, and never more than once every [MIN_SPEECH_INTERVAL_MS]. Constant
 * chatter would be useless; meaningful, spaced updates are usable.
 */
@Singleton
class AccessibilityNarrator @Inject constructor(
    @ApplicationContext context: Context,
) {
    private var tts: TextToSpeech? = null
    private var ready = false

    @Volatile private var lastSpokenAt = 0L
    @Volatile private var lastSummary = ""

    /** Master switch — mirrors the user's "Audio descriptions" toggle. */
    @Volatile var enabled: Boolean = false

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.setSpeechRate(0.9f) // slightly slower for clarity
                ready = true
            } else {
                Log.w(TAG, "TTS init failed: $status")
            }
        }
    }

    /**
     * Build a concise spoken summary from the current detections + scene text
     * and speak it — but only if it's new and enough time has passed.
     */
    fun maybeNarrate(detections: List<Detection>, sceneDescription: String) {
        if (!enabled || !ready) return

        val topItems = detections
            .sortedByDescending { it.confidence }
            .map { it.label }
            .distinct()
            .take(3)

        val summary = buildString {
            if (topItems.isNotEmpty()) append("I can see: ${topItems.joinToString(", ")}. ")
            if (sceneDescription.isNotEmpty()) append(sceneDescription)
        }.trim()

        if (summary.isEmpty() || summary == lastSummary) return

        val now = System.currentTimeMillis()
        if (now - lastSpokenAt < MIN_SPEECH_INTERVAL_MS) return

        lastSummary = summary
        lastSpokenAt = now
        speak(summary)
    }

    /** Announce detected text immediately (used by the OCR pipeline). */
    fun announceText(text: String) {
        if (!enabled || !ready) return
        speak("Text detected: $text")
    }

    /** One-off announcement, e.g. toggle state — bypasses the change/rate gates. */
    fun announce(message: String) {
        if (!ready) return
        speak(message)
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, text.hashCode().toString())
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }

    companion object {
        private const val TAG = "AccessibilityNarrator"
        const val MIN_SPEECH_INTERVAL_MS = 3_000L
    }
}

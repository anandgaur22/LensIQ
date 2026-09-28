package com.anandgaur.lensiq.ai

import javax.inject.Inject
import javax.inject.Singleton

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig

/**
 * Central, lazy, fail-soft access to Gemini 2.0 Flash via Firebase AI Logic.
 *
 * Model creation is wrapped in try/catch and memoised: if Firebase isn't
 * configured (no google-services.json) the models resolve to null and every
 * caller simply skips its Gemini work. Nothing crashes — this is the "silent
 * fail, keep last good state" principle applied at the source.
 *
 * TODO: Requires Firebase set up + app/google-services.json. See README.
 */
@Singleton
class GeminiModels @Inject constructor() {

    /** Rich scene description model — plain-text, conversational. */
    val sceneModel: GenerativeModel? by lazy { buildModel { } }

    /** Deep-tagging model — forced JSON output, low temperature for stability. */
    val taggingModel: GenerativeModel? by lazy {
        buildModel {
            responseMimeType = "application/json"
            temperature = 0.1f
        }
    }

    private fun buildModel(
        configBlock: com.google.firebase.ai.type.GenerationConfig.Builder.() -> Unit,
    ): GenerativeModel? = try {
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(
                modelName = MODEL_NAME,
                generationConfig = generationConfig(configBlock),
            )
    } catch (t: Throwable) {
        Log.w(TAG, "Gemini unavailable — is google-services.json present? ${t.message}")
        null
    }

    companion object {
        private const val TAG = "GeminiModels"
        // Gemini 2.0 Flash: fast, cheap, multimodal — ideal for live scene use.
        const val MODEL_NAME = "gemini-3.5-flash"
    }
}

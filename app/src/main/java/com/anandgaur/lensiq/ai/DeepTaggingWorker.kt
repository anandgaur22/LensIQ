package com.anandgaur.lensiq.ai

import androidx.hilt.work.HiltWorker
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.anandgaur.lensiq.data.remote.RemoteConfigManager
import com.anandgaur.lensiq.data.repository.PhotoRepository
import com.anandgaur.lensiq.domain.model.DeepTags
import com.google.firebase.ai.type.content
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

/**
 * FEATURE 3 (Phase 2) — deep semantic tagging with Gemini, minutes after
 * capture, on WiFi only. Runs silently in the background via WorkManager and
 * NEVER blocks the camera shutter (Design Principle #4).
 *
 * Gemini is asked for structured JSON ([DeepTags]) with responseMimeType =
 * "application/json" and a low temperature for stable output.
 */
@HiltWorker
class DeepTaggingWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val geminiModels: GeminiModels,
    private val photoRepository: PhotoRepository,
    private val remoteConfig: RemoteConfigManager,
) : CoroutineWorker(appContext, params) {

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    override suspend fun doWork(): Result {
        // Remote kill switch — skip cleanly if deep tagging is disabled.
        if (!remoteConfig.deepTaggingEnabled.first()) return Result.success()

        val photoId = inputData.getLong(KEY_PHOTO_ID, -1L)
        val uriString = inputData.getString(KEY_PHOTO_URI) ?: return Result.failure()
        if (photoId < 0) return Result.failure()

        val model = geminiModels.taggingModel ?: return Result.success() // no Firebase → skip
        val bitmap = loadBitmap(uriString) ?: return Result.failure()

        return try {
            val response = model.generateContent(
                content {
                    image(bitmap)
                    text(PROMPT)
                }
            )
            val raw = response.text ?: return Result.retry()
            val tags = json.decodeFromString(DeepTags.serializer(), raw.extractJson())
            photoRepository.applyDeepTags(photoId, tags)
            Result.success()
        } catch (t: Throwable) {
            Log.w(TAG, "deep tagging failed: ${t.message}")
            // Transient (network) failures → retry with backoff.
            Result.retry()
        } finally {
            bitmap.recycle()
        }
    }

    private fun loadBitmap(uriString: String): Bitmap? = try {
        val uri = Uri.parse(uriString)
        applicationContext.contentResolver.openInputStream(uri)?.use { stream ->
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 } // downscale for the API
            BitmapFactory.decodeStream(stream, null, opts)
        }
    } catch (t: Throwable) {
        Log.w(TAG, "loadBitmap failed: ${t.message}")
        null
    }

    /** Gemini usually returns clean JSON, but strip stray markdown fences if present. */
    private fun String.extractJson(): String {
        val start = indexOf('{')
        val end = lastIndexOf('}')
        return if (start >= 0 && end > start) substring(start, end + 1) else this
    }

    companion object {
        private const val TAG = "DeepTaggingWorker"
        const val KEY_PHOTO_ID = "photo_id"
        const val KEY_PHOTO_URI = "photo_uri"

        private const val PROMPT = """
            Analyse this photo and return ONLY JSON with this exact schema:
            {
              "scene": "short scene description",
              "objects": ["up to 8 notable objects"],
              "activities": ["activities visible"],
              "mood": "one-word mood",
              "timeOfDay": "morning|afternoon|evening|night|unknown",
              "searchKeywords": ["10 useful search keywords"]
            }
        """

        /** Build a WiFi-constrained background request for one photo. */
        fun buildRequest(photoId: Long, photoUri: String): WorkRequest =
            OneTimeWorkRequestBuilder<DeepTaggingWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.UNMETERED) // WiFi only
                        .build()
                )
                .setInputData(
                    workDataOf(
                        KEY_PHOTO_ID to photoId,
                        KEY_PHOTO_URI to photoUri,
                    )
                )
                .build()
    }
}

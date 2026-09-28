package com.anandgaur.lensiq.data.repository

import javax.inject.Inject
import javax.inject.Singleton

import com.anandgaur.lensiq.data.local.PhotoDao
import com.anandgaur.lensiq.data.local.PhotoEntity
import com.anandgaur.lensiq.domain.model.DeepTags
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for the searchable photo library. Wraps [PhotoDao] and
 * hides Room from the presentation/AI layers.
 */
@Singleton
class PhotoRepository @Inject constructor(
    private val dao: PhotoDao,
) {
    fun observeAll(): Flow<List<PhotoEntity>> = dao.observeAll()

    fun search(query: String): Flow<List<PhotoEntity>> = dao.search(query.trim())

    suspend fun getById(id: Long): PhotoEntity? = dao.getById(id)

    /** Phase 1 — insert the photo with immediate ML Kit tags, return its row id. */
    suspend fun insertWithImmediateTags(
        uri: String,
        capturedAt: Long,
        immediateTags: List<String>,
    ): Long = dao.insert(
        PhotoEntity(
            uri = uri,
            capturedAt = capturedAt,
            immediateTags = immediateTags.joinToString(","),
        )
    )

    /** Phase 2 — enrich an existing row with Gemini deep tags. */
    suspend fun applyDeepTags(id: Long, tags: DeepTags) {
        val existing = dao.getById(id) ?: return
        dao.update(
            existing.copy(
                scene = tags.scene,
                objects = tags.objects.joinToString(","),
                activities = tags.activities.joinToString(","),
                mood = tags.mood,
                timeOfDay = tags.timeOfDay,
                searchKeywords = tags.searchKeywords.joinToString(","),
                deepTagged = true,
            )
        )
    }
}

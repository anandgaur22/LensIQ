package com.anandgaur.lensiq.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A captured photo and everything the AI learned about it.
 *
 * Tags are stored as denormalised, comma-joined strings so the gallery can run
 * a cheap `LIKE` full-text search across every tag column in one query. This is
 * intentional: it keeps natural-language search ("photos with dogs") a single
 * SQL statement with no joins.
 *
 * The lifecycle of the tag columns mirrors the two-phase tagging design:
 *  - [immediateTags] is populated synchronously on capture by ML Kit (<100ms).
 *  - [scene]..[searchKeywords] are filled in minutes later by [DeepTaggingWorker].
 */
@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val capturedAt: Long,

    // Phase 1 — immediate ML Kit labels (comma-joined, e.g. "dog,outdoor,sunny").
    val immediateTags: String = "",

    // Phase 2 — Gemini deep tags (filled in by the background worker).
    val scene: String = "",
    val objects: String = "",
    val activities: String = "",
    val mood: String = "",
    val timeOfDay: String = "",
    val searchKeywords: String = "",

    // True once DeepTaggingWorker has successfully enriched this row.
    val deepTagged: Boolean = false,
) {
    /** Everything searchable, joined — handy for display. */
    val allTags: List<String>
        get() = (immediateTags + "," + objects + "," + searchKeywords + "," + activities)
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
}

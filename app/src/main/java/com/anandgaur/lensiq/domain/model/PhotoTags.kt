package com.anandgaur.lensiq.domain.model

import kotlinx.serialization.Serializable

/**
 * The structured JSON contract returned by Gemini during Phase-2 deep tagging.
 * [DeepTaggingWorker][com.anandgaur.lensiq.ai.DeepTaggingWorker] asks Gemini for
 * exactly this shape via responseMimeType = "application/json".
 */
@Serializable
data class DeepTags(
    val scene: String = "",
    val objects: List<String> = emptyList(),
    val activities: List<String> = emptyList(),
    val mood: String = "",
    val timeOfDay: String = "",
    val searchKeywords: List<String> = emptyList(),
)

package com.anandgaur.lensiq.data.prefs

import javax.inject.Inject
import javax.inject.Singleton

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * User-facing feature toggles, persisted with DataStore.
 *
 * These are the *user's* switches (distinct from [RemoteConfigManager]'s remote
 * kill switches). A feature runs only if BOTH the user toggle and the remote
 * flag are enabled.
 */
@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val NARRATION = booleanPreferencesKey("narration_enabled")
        val SCENE_AI = booleanPreferencesKey("scene_ai_enabled")
        val AUTO_TAGGING = booleanPreferencesKey("auto_tagging_enabled")
        val DISTANCE = booleanPreferencesKey("distance_enabled")
    }

    data class Settings(
        val hapticsEnabled: Boolean = true,
        val narrationEnabled: Boolean = false,
        val sceneAiEnabled: Boolean = true,
        val autoTaggingEnabled: Boolean = true,
        val distanceEnabled: Boolean = false,
    )

    val settings: Flow<Settings> = dataStore.data.map { p ->
        Settings(
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            narrationEnabled = p[Keys.NARRATION] ?: false,
            sceneAiEnabled = p[Keys.SCENE_AI] ?: true,
            autoTaggingEnabled = p[Keys.AUTO_TAGGING] ?: true,
            distanceEnabled = p[Keys.DISTANCE] ?: false,
        )
    }

    suspend fun setHaptics(enabled: Boolean) = edit(Keys.HAPTICS, enabled)
    suspend fun setNarration(enabled: Boolean) = edit(Keys.NARRATION, enabled)
    suspend fun setSceneAi(enabled: Boolean) = edit(Keys.SCENE_AI, enabled)
    suspend fun setAutoTagging(enabled: Boolean) = edit(Keys.AUTO_TAGGING, enabled)
    suspend fun setDistance(enabled: Boolean) = edit(Keys.DISTANCE, enabled)

    private suspend fun edit(key: Preferences.Key<Boolean>, value: Boolean) {
        dataStore.edit { it[key] = value }
    }
}

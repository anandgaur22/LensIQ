package com.anandgaur.lensiq.data.remote

import javax.inject.Inject
import javax.inject.Singleton

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Remote kill switches — Design Principle #5.
 *
 * Every AI feature checks its flag here before running, so any single feature
 * can be disabled instantly server-side (e.g. if Gemini costs spike or a model
 * misbehaves in the field) without shipping an app update.
 *
 * Defaults are "enabled" so the app is fully functional offline / before the
 * first fetch completes. Values are exposed as [StateFlow] so pipelines react
 * live if a flag flips mid-session.
 *
 * TODO: Back this with Firebase Remote Config:
 *   1. Add `implementation("com.google.firebase:firebase-config")` (BOM-managed).
 *   2. In [initialize], call `remoteConfig.setDefaultsAsync(...)` then
 *      `fetchAndActivate()` and copy the booleans into the flows below.
 *   Until then these behave as always-on local flags.
 */
@Singleton
class RemoteConfigManager @Inject constructor() {

    private val _objectDetectionEnabled = MutableStateFlow(true)
    val objectDetectionEnabled: StateFlow<Boolean> = _objectDetectionEnabled.asStateFlow()

    private val _sceneUnderstandingEnabled = MutableStateFlow(true)
    val sceneUnderstandingEnabled: StateFlow<Boolean> = _sceneUnderstandingEnabled.asStateFlow()

    private val _ocrEnabled = MutableStateFlow(true)
    val ocrEnabled: StateFlow<Boolean> = _ocrEnabled.asStateFlow()

    private val _deepTaggingEnabled = MutableStateFlow(true)
    val deepTaggingEnabled: StateFlow<Boolean> = _deepTaggingEnabled.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(true)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    fun initialize() {
        // TODO: fetch from Firebase Remote Config and update the flows.
        // Left as always-on defaults for now.
    }
}

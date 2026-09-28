package com.anandgaur.lensiq

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.anandgaur.lensiq.data.remote.RemoteConfigManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point.
 *
 * - [@HiltAndroidApp] generates the application-level Hilt component.
 * - Implements [Configuration.Provider] so WorkManager can inject dependencies
 *   into [DeepTaggingWorker][com.anandgaur.lensiq.ai.DeepTaggingWorker] via Hilt.
 */
@HiltAndroidApp
class LensIQApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var remoteConfig: RemoteConfigManager

    override fun onCreate() {
        super.onCreate()
        // Install Firebase App Check (debug provider in debug builds, Play
        // Integrity in release). Firebase AI Logic / Gemini requires this — the
        // debug build logs a token to register in the Firebase console.
        AppCheckInstaller.install()

        // Kick off a fetch of the kill-switch flags. Safe to fail silently — the
        // manager falls back to "feature enabled" defaults until values arrive.
        remoteConfig.initialize()
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}

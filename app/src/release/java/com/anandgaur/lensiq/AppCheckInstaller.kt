package com.anandgaur.lensiq

import android.util.Log
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * RELEASE build App Check via Play Integrity (real device attestation).
 * Requires the app's SHA-256 registered in the Firebase console and Play
 * Integrity enabled under App Check.
 */
object AppCheckInstaller {
    fun install() {
        try {
            FirebaseAppCheck.getInstance()
                .installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
        } catch (t: Throwable) {
            Log.w("AppCheckInstaller", "App Check not installed: ${t.message}")
        }
    }
}

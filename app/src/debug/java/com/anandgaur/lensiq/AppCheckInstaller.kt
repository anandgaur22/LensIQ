package com.anandgaur.lensiq

import android.util.Log
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * DEBUG build App Check. Firebase AI Logic (Gemini) requires App Check; without
 * a provider you get the "debug token" error.
 *
 * On first run this logs a debug token under the tag "DebugAppCheckProvider".
 * Copy it into: Firebase console → App Check → Apps → (your app) → Manage debug
 * tokens → Add. After that, Gemini calls from this debug build are authorised.
 */
object AppCheckInstaller {
    fun install() {
        try {
            FirebaseAppCheck.getInstance()
                .installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
        } catch (t: Throwable) {
            // Firebase not configured (no google-services.json) — safe to ignore.
            Log.w("AppCheckInstaller", "App Check not installed: ${t.message}")
        }
    }
}

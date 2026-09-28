plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    // TODO: Requires app/google-services.json (download from Firebase console).
    //       Comment this line out if you have not set up Firebase yet — the app
    //       will still compile, but Gemini scene understanding / deep tagging
    //       will be disabled at runtime (they fail silently by design).
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.anandgaur.lensiq"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.anandgaur.lensiq"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        // 16 KB page-size support: store .so files uncompressed and let AGP 8.5+
        // page-align them (Android 15 / Google Play requirement).
        jniLibs {
            useLegacyPackaging = false
        }
    }
}

dependencies {
    // --- Compose / core ---
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)

    // --- Coroutines ---
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)

    // --- Hilt ---
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // --- Room ---
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // --- CameraX ---
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    // --- MediaPipe (fast on-device object detection) ---
    implementation(libs.mediapipe.tasks.vision)

    // --- ML Kit (immediate tagging + OCR) ---
    implementation(libs.mlkit.image.labeling)
    implementation(libs.mlkit.text.recognition)

    // --- Firebase AI Logic (Gemini 2.0 Flash) ---
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.ai)
    // App Check — required by Firebase AI Logic. Debug provider prints a token
    // to register in the Firebase console; Play Integrity is used in release.
    debugImplementation(libs.firebase.appcheck.debug)
    releaseImplementation(libs.firebase.appcheck.playintegrity)

    // --- WorkManager (background deep tagging) ---
    implementation(libs.androidx.work.runtime.ktx)

    // --- Coil (image loading in gallery) ---
    implementation(libs.coil.compose)

    // --- ARCore removed: its native lib is not 16 KB-page aligned and the
    //     distance feature is a stub. Re-add a 16 KB-aligned ARCore build when
    //     you implement live depth (see DistanceEstimator TODO). ---

    // --- DataStore (settings) ---
    implementation(libs.androidx.datastore.preferences)

    // --- Accompanist (runtime permissions in Compose) ---
    implementation(libs.accompanist.permissions)

    // --- Tests ---
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

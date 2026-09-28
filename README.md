# LensIQ — an AI camera that understands what it sees

LensIQ is a production-structured Android app (Kotlin + Jetpack Compose, MVVM + Clean Architecture + Hilt) that runs **four independent AI features off a single camera frame stream**:

1. **Real-time scene understanding** — MediaPipe object detection (fast, on-device) + Gemini 2.0 Flash scene descriptions (rich, rate-limited).
2. **Accessibility** — TTS narration, ML Kit OCR of on-screen text, and an ARCore distance-estimation hook.
3. **Auto-tagging** — two-phase: instant ML Kit tags on capture, deep Gemini JSON tags in the background on WiFi.
4. **Haptic feedback** — a learnable physical vocabulary where one vibration pattern means one thing.

The core architectural rule: **the four pipelines never block each other.** A slow Gemini network call cannot delay the on-device object detector or haptics. Each pipeline has its own coroutine scope, its own rate limiting, and its own fail-soft error handling.

---

## Architecture at a glance

```
CameraX ImageAnalysis (STRATEGY_KEEP_ONLY_LATEST, RGBA_8888)
        │  one analyser only
        ▼
MultiAIFrameAnalyser.analyze(imageProxy)      ← always closes imageProxy in finally
        │  convert once → upright Bitmap (FrameData)
        ├─▶ ObjectDetectorPipeline   MediaPipe LIVE_STREAM · every 6th frame (~5 FPS) · GPU
        ├─▶ GeminiSceneAnalyser      Gemini 2.0 Flash · once / 5 s · own IO scope · silent fail
        └─▶ TextInSceneDetector      ML Kit OCR · light cadence · announces only NEW text

LensIQViewModel (orchestrator)
        ├─ merges pipeline flows → SceneState (detections, sceneDescription, detectedText)
        ├─ routes detections → HapticAIBridge + AccessibilityNarrator (off the camera thread)
        └─ onPhotoCaptured():  shutter haptic → ML Kit immediate tags → save → enqueue DeepTaggingWorker
```

Three deliberately different timescales: **MediaPipe ~200 ms**, **Gemini every 5 s**, **WorkManager minutes later**.

### Package layout (`com.anandgaur.lensiq`)

| Package | Contents |
|---|---|
| `ai/` | `MultiAIFrameAnalyser`, `ObjectDetectorPipeline`, `GeminiSceneAnalyser`, `TextInSceneDetector`, `ImmediateTagger`, `DeepTaggingWorker`, `GeminiModels`, `ImageUtils`, `FrameData` |
| `accessibility/` | `AccessibilityNarrator` (TTS), `DistanceEstimator` (ARCore hook) |
| `haptics/` | `HapticFeedbackController`, `HapticAIBridge` |
| `data/` | Room (`PhotoEntity`, `PhotoDao`, `LensIQDatabase`), `PhotoRepository`, `PhotoStorage`, `prefs/SettingsRepository` (DataStore), `remote/RemoteConfigManager` (kill switches) |
| `domain/model/` | `Detection`, `SceneState`, `DeepTags` |
| `presentation/` | `camera/` (`LensIQViewModel`, `CameraScreen`, `DetectionOverlay`), `gallery/`, `settings/`, `navigation/`, `common/` |
| `di/` | `AppModule`, `DatabaseModule` |

---

## Setup

### 1. Prerequisites
- Android Studio (matching the Gradle/AGP versions in `gradle/libs.versions.toml`).
- A **physical device** (camera, vibrator, GPU, and Gemini all behave far better than on an emulator).
- `minSdk 24`, `targetSdk 36`.

### 2. MediaPipe object-detection model (required for bounding boxes)
Download **EfficientDet-Lite0** and drop it in `app/src/main/assets/`:

```
app/src/main/assets/efficientdet_lite0.tflite
```

Direct link:
`https://storage.googleapis.com/mediapipe-models/object_detector/efficientdet_lite0/int8/latest/efficientdet_lite0.tflite`

The filename must match `ObjectDetectorPipeline.MODEL_ASSET`. Without it, the app still runs — the fast detection layer simply stays quiet.

### 3. Firebase (required for Gemini scene understanding + deep tagging)
LensIQ uses **Gemini 2.0 Flash via Firebase AI Logic** (`com.google.firebase:firebase-ai`).

1. Create a Firebase project at <https://console.firebase.google.com>.
2. Add an Android app with application id **`com.anandgaur.lensiq`**.
3. Enable the **Firebase AI Logic** API (Gemini Developer API backend) in the console.
4. Download **`google-services.json`** and place it at `app/google-services.json`.
5. **App Check (fixes the "debug token" error).** Firebase AI Logic requires App Check. This project installs it automatically — the **debug** provider in debug builds, **Play Integrity** in release (`src/debug` + `src/release` → `AppCheckInstaller`). On first debug run, Logcat prints a token under the tag **`DebugAppCheckProvider`** (e.g. `Enter this debug secret … : xxxxxxxx-xxxx-…`). Copy it into **Firebase console → App Check → Apps → (your app) → Manage debug tokens → Add**. Gemini calls from the debug build are then authorised. For release, register your app's SHA-256 and enable Play Integrity under App Check.

The `com.google.gms.google-services` plugin is applied in `app/build.gradle.kts`.
**If you skip Firebase for now**, comment out that plugin line — the app still compiles and runs; Gemini features fail silently (`GeminiModels` returns null models, and the scene/tagging code no-ops).

### 4. Permissions
Declared in `AndroidManifest.xml`:

| Permission | Why |
|---|---|
| `CAMERA` | Core capture + analysis (runtime-requested in `CameraScreen`) |
| `VIBRATE` | Haptic AI vocabulary |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Gemini calls + WiFi-constrained deep tagging |
| `RECORD_AUDIO` | Reserved for optional voice control of the narrator (TTS itself needs none — remove if unused) |
| `WRITE_EXTERNAL_STORAGE` (maxSdk 28) | Legacy photo saving on API ≤ 28 |

### 5. Build & run
```
./gradlew :app:installDebug
```

---

## The four features in detail

### 1 · Real-time scene understanding
- **`ObjectDetectorPipeline`** — MediaPipe `RunningMode.LIVE_STREAM`, GPU delegate (falls back to CPU), processes only every **6th** frame (~5 FPS). Running full 30 FPS inference thermally throttles the SoC in ~4 minutes and drains the battery for no perceptible gain.
- **`GeminiSceneAnalyser`** — snapshots the bitmap, runs at most once per **5 s** on its own `Dispatchers.IO` scope, prompts *“Describe this scene in one sentence for a visually impaired person. Be specific and factual.”*, and **keeps the last description on any error**.
- **`DetectionOverlay`** — a transparent `Canvas` over the CameraX preview draws live boxes + `"dog 92%"` labels; the Gemini sentence sits at the bottom.

### 2 · Accessibility (designed in from the start)
- **`AccessibilityNarrator`** — `TextToSpeech` at rate 0.9; speaks only when the summary **changes** and at most once per **3 s**: *“I can see: dog, chair, person. A dog sitting on a sofa in a living room.”*
- **`AccessibilityToggle`** — a Compose switch with full `semantics` (`contentDescription` + `stateDescription`) that announces its own on/off state.
- **`TextInSceneDetector`** — ML Kit OCR; on **new** text the narrator says *“Text detected: …”* (menus, medicine bottles, signs).
- **`DistanceEstimator`** — ARCore availability check + intended `estimateDistance()` API. See ARCore note below.

### 3 · Auto-tagging (two-phase — never blocks the shutter)
- **Phase 1 · `ImmediateTagger`** — ML Kit Image Labeling (confidence ≥ 0.75) runs on the captured bitmap; the photo lands in the gallery already tagged.
- **Phase 2 · `DeepTaggingWorker`** — a `CoroutineWorker` (WorkManager, `NetworkType.UNMETERED` = WiFi) asks Gemini for strict JSON (`responseMimeType = "application/json"`, `temperature 0.1`): `scene, objects[≤8], activities, mood, timeOfDay, searchKeywords[10]`.
- **Search** — `PhotoDao.search()` does one `LIKE` sweep across every tag column, so *“dogs”*, *“outdoor sunset”*, *“cooking”* just work.

### 4 · Haptic feedback (a language, not noise)
`HapticFeedbackController` (API 26+ `VibrationEffect`, guarded by `hasVibrator()` / `hasAmplitudeControl()`):

| Event | Pattern |
|---|---|
| Face detected | one gentle pulse (40 ms, amp 60) |
| Text detected | two short pulses (waveform) |
| Object detected | one pulse, amplitude scales with confidence |
| AI uncertain | one slow, soft pulse |
| Photo captured | one strong buzz (80 ms, amp 150) |

`HapticAIBridge` checks the user's `haptics_enabled` preference (and the remote kill switch), debounces, and routes each detection to its one pattern. The Settings screen documents every pattern and lets users turn it off.

---

## Non-negotiable design principles (and where they live)

1. **Separate fast and slow AI** — independent scopes + rate limits in each pipeline; `MultiAIFrameAnalyser` only fans out.
2. **Accessibility from the start** — `AccessibilityNarrator`, semantics on toggles, haptic vocabulary.
3. **Haptics are a language** — one pattern = one meaning, documented in Settings, always toggleable.
4. **Two-phase tagging** — capture and Phase-1 tags never wait on Gemini; Phase 2 is WorkManager.
5. **Kill switch** — `RemoteConfigManager` gates every AI feature (wire it to Firebase Remote Config; see TODO in that file).
6. **Always close `imageProxy`** — in `MultiAIFrameAnalyser.analyze`'s `finally`.

---

## ARCore distance estimation (optional, device-gated)
`DistanceEstimator.isSupported()` checks `ArCoreApk`. Full depth measurement needs a live ARCore `Session` sharing the camera with CameraX and a GL surface for `frame.hitTest()` → `hitResult.distance`; that is a substantial subsystem, so `estimateDistance()` is stubbed with a clear TODO and the app degrades gracefully (no distance announced) on unsupported devices.

## TODO markers to resolve before shipping
- `app/src/main/assets/efficientdet_lite0.tflite` — add the MediaPipe model.
- `app/google-services.json` — add for Gemini (or comment out the `google-services` plugin).
- `RemoteConfigManager` — wire to Firebase Remote Config (`firebase-config`).
- `DistanceEstimator.estimateDistance()` — implement against a live ARCore Session.

## Toolchain (important)
This project targets a **stable AGP 8 toolchain** because Hilt is a hard requirement and the Hilt Gradle plugin does **not** work on AGP 9 (support was added then reverted upstream — Dagger issues [#5083](https://github.com/google/dagger/issues/5083) / [#5061]). The pinned, mutually-compatible versions are:

| Tool | Version |
|---|---|
| Android Gradle Plugin | 8.7.3 |
| Gradle wrapper | 8.9 |
| Kotlin | 2.0.21 |
| KSP | 2.0.21-1.0.28 |
| Compose BOM | 2024.12.01 |
| Hilt | 2.57 |
| Room | 2.6.1 |
| compileSdk / targetSdk | 35 |
| minSdk | 24 |
| JDK (Gradle) | 21 |

If you must be on AGP 9, you would have to drop the Hilt Gradle plugin and wire DI manually — this project keeps Hilt, so it stays on AGP 8.

## 16 KB page-size compatibility (Android 15)
Google Play requires apps targeting Android 15+ to support 16 KB memory pages, which means every bundled native `.so` must be 16 KB-aligned. Handled here by:
- **MediaPipe** bumped to `0.10.26.1` (first release with 16 KB-aligned `libmediapipe_tasks_vision_jni.so` + LiteRT).
- **ARCore dependency removed** — its native lib isn't 16 KB-aligned and the distance feature is only a stub. `DistanceEstimator` now reports "unsupported"; re-add a 16 KB-aligned ARCore build when you implement live depth.
- `packaging { jniLibs { useLegacyPackaging = false } }` so AGP stores/aligns native libs correctly (AGP 8.5+ page-aligns the APK automatically).

## Notes / caveats
- KSP (not kapt) powers annotation processing for both Hilt and Room.
- Gemini model name is `gemini-2.0-flash` (see `GeminiModels.MODEL_NAME`).
- The version set above is chosen to be internally consistent; if Android Studio prompts to upgrade AGP, **decline** unless you're prepared to re-solve the Hilt/AGP-9 incompatibility.

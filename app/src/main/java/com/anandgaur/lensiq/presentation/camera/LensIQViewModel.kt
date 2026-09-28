package com.anandgaur.lensiq.presentation.camera

import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.anandgaur.lensiq.accessibility.AccessibilityNarrator
import com.anandgaur.lensiq.ai.DeepTaggingWorker
import com.anandgaur.lensiq.ai.GeminiSceneAnalyser
import com.anandgaur.lensiq.ai.ImmediateTagger
import com.anandgaur.lensiq.ai.MultiAIFrameAnalyser
import com.anandgaur.lensiq.ai.ObjectDetectorPipeline
import com.anandgaur.lensiq.ai.TextInSceneDetector
import com.anandgaur.lensiq.data.PhotoStorage
import com.anandgaur.lensiq.data.prefs.SettingsRepository
import com.anandgaur.lensiq.data.remote.RemoteConfigManager
import com.anandgaur.lensiq.data.repository.PhotoRepository
import com.anandgaur.lensiq.domain.model.SceneState
import com.anandgaur.lensiq.haptics.HapticAIBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * THE orchestrator. Owns all four independent pipelines and the state the UI
 * observes, coordinating three different timescales without letting any one
 * block another:
 *   • Fast on-device MediaPipe  (~5 FPS)
 *   • Medium Gemini inference   (every 5 s)
 *   • Slow background tagging    (WorkManager, minutes later)
 */
@HiltViewModel
class LensIQViewModel @Inject constructor(
    private val objectDetector: ObjectDetectorPipeline,
    private val geminiSceneAnalyser: GeminiSceneAnalyser,
    private val textDetector: TextInSceneDetector,
    private val narrator: AccessibilityNarrator,
    private val hapticBridge: HapticAIBridge,
    private val immediateTagger: ImmediateTagger,
    private val photoStorage: PhotoStorage,
    private val photoRepository: PhotoRepository,
    private val settingsRepository: SettingsRepository,
    private val remoteConfig: RemoteConfigManager,
    private val workManager: WorkManager,
) : ViewModel() {

    /** The single ImageAnalysis.Analyzer the CameraScreen binds to CameraX. */
    val analyzer: MultiAIFrameAnalyser =
        MultiAIFrameAnalyser(objectDetector, geminiSceneAnalyser, textDetector)

    /** Aggregated UI state, merged from the independent pipeline flows. */
    val uiState: StateFlow<SceneState> = combine(
        objectDetector.detections,
        geminiSceneAnalyser.sceneDescription,
        textDetector.detectedText,
    ) { detections, scene, text ->
        SceneState(
            detections = detections,
            sceneDescription = scene,
            detectedText = text,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SceneState())

    private val _captureFeedback = MutableStateFlow<String?>(null)
    val captureFeedback: StateFlow<String?> = _captureFeedback.asStateFlow()

    private var narrationEnabled = false
    private var autoTaggingEnabled = true

    init {
        objectDetector.initialize()

        // Route fast detections to haptics + narration (side-channels), off the
        // camera thread's critical path.
        objectDetector.onResults = { detections ->
            hapticBridge.onDetections(detections)
            if (narrationEnabled) {
                narrator.maybeNarrate(detections, geminiSceneAnalyser.sceneDescription.value)
            }
        }

        // New OCR text → buzz + speak.
        textDetector.onNewText = { text ->
            hapticBridge.onTextDetected()
            if (narrationEnabled) narrator.announceText(text)
        }

        // Live-apply user settings + remote kill switches to every pipeline.
        combine(
            settingsRepository.settings,
            remoteConfig.objectDetectionEnabled,
            remoteConfig.sceneUnderstandingEnabled,
            remoteConfig.ocrEnabled,
            remoteConfig.hapticsEnabled,
        ) { s, remoteObj, remoteScene, remoteOcr, remoteHaptics ->
            objectDetector.enabled = s.sceneAiEnabled && remoteObj
            geminiSceneAnalyser.enabled = s.sceneAiEnabled && remoteScene
            textDetector.enabled = remoteOcr
            narrator.enabled = s.narrationEnabled
            hapticBridge.enabled = s.hapticsEnabled && remoteHaptics
            narrationEnabled = s.narrationEnabled
            autoTaggingEnabled = s.autoTaggingEnabled
        }.launchIn(viewModelScope)
    }

    /**
     * onCapture — Phase 1 runs immediately, Phase 2 is scheduled for later.
     * Note the ordering: the shutter (haptic) fires first, tagging never blocks.
     */
    fun onPhotoCaptured(bitmap: Bitmap) {
        hapticBridge.onPhotoCapture()
        viewModelScope.launch {
            val capturedAt = System.currentTimeMillis()

            // Phase 1 — immediate on-device tags (<100 ms) + persist.
            val immediateTags = if (autoTaggingEnabled) immediateTagger.tag(bitmap) else emptyList()
            val uri = withContext(Dispatchers.IO) { photoStorage.save(bitmap, capturedAt) }

            if (uri == null) {
                _captureFeedback.value = "Couldn't save photo"
                return@launch
            }

            val photoId = photoRepository.insertWithImmediateTags(
                uri = uri.toString(),
                capturedAt = capturedAt,
                immediateTags = immediateTags,
            )
            _captureFeedback.value = "Saved" +
                if (immediateTags.isNotEmpty()) " · ${immediateTags.take(3).joinToString(", ")}" else ""

            // Phase 2 — schedule Gemini deep tagging on WiFi, minutes later.
            if (autoTaggingEnabled && remoteConfig.deepTaggingEnabled.value) {
                workManager.enqueue(DeepTaggingWorker.buildRequest(photoId, uri.toString()))
            }
        }
    }

    /** Whether audio descriptions are on — surfaced to the camera toggle. */
    val narrationOn: StateFlow<Boolean> = settingsRepository.settings
        .map { it.narrationEnabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setNarration(on: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNarration(on)
            narrator.announce(if (on) "Audio descriptions on" else "Audio descriptions off")
        }
    }

    fun consumeCaptureFeedback() { _captureFeedback.value = null }

    override fun onCleared() {
        super.onCleared()
        objectDetector.onResults = null
        textDetector.onNewText = null
        objectDetector.close()
        narrator.shutdown()
    }
}

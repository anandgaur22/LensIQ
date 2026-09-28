package com.anandgaur.lensiq.presentation.camera

import android.Manifest
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anandgaur.lensiq.presentation.common.AppBackground
import com.anandgaur.lensiq.presentation.common.BrandGradient
import com.anandgaur.lensiq.presentation.common.GlassCard
import com.anandgaur.lensiq.presentation.common.GradientTitle
import com.anandgaur.lensiq.presentation.common.AccessibilityToggle
import com.anandgaur.lensiq.ui.theme.Indigo
import com.anandgaur.lensiq.ui.theme.Ink
import com.anandgaur.lensiq.ui.theme.InkSoft
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.util.concurrent.Executors

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraScreen(viewModel: LensIQViewModel = hiltViewModel()) {
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
    if (cameraPermission.status.isGranted) {
        CameraContent(viewModel)
    } else {
        PermissionPrompt(onRequest = { cameraPermission.launchPermissionRequest() })
    }
}

@Composable
private fun CameraContent(viewModel: LensIQViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val narrationOn by viewModel.narrationOn.collectAsStateWithLifecycle()
    val feedback by viewModel.captureFeedback.collectAsStateWithLifecycle()

    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    val imageCapture = remember { ImageCapture.Builder().build() }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) { onDispose { analysisExecutor.shutdown() } }

    LaunchedEffect(Unit) {
        try {
            val cameraProvider = ProcessCameraProvider.getInstance(context).get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
                .also { it.setAnalyzer(analysisExecutor, viewModel.analyzer) }

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis,
                imageCapture,
            )
        } catch (t: Throwable) {
            // Binding can fail on emulators without a camera; never fatal.
        }
    }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            kotlinx.coroutines.delay(2500)
            viewModel.consumeCaptureFeedback()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        DetectionOverlay(detections = state.detections, modifier = Modifier.fillMaxSize())

        // ---- Top bar: brand wordmark + accessibility pill ----
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassCard(
                cornerRadius = 50.dp,
                alpha = 0.82f,
                elevation = 10.dp,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Indigo, modifier = Modifier.size(18.dp))
                    GradientTitle(
                        text = "LensIQ AI",
                        modifier = Modifier.padding(start = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            AccessibilityToggle(enabled = narrationOn, onToggle = viewModel::setNarration)
        }

        // ---- Bottom stack: scene caption + shutter ----
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val caption = buildString {
                if (state.sceneDescription.isNotEmpty()) append(state.sceneDescription)
                if (state.detectedText.isNotEmpty()) {
                    if (isNotEmpty()) append("\n")
                    append("Text: ${state.detectedText.take(120)}")
                }
            }
            AnimatedVisibility(visible = caption.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                GlassCard(cornerRadius = 22.dp, alpha = 0.80f) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Indigo,
                            modifier = Modifier.size(18.dp).padding(top = 2.dp),
                        )
                        Text(
                            text = caption,
                            color = Ink,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .padding(start = 10.dp)
                                .fillMaxWidth()
                                .semantics { contentDescription = caption },
                        )
                    }
                }
            }

            AnimatedVisibility(visible = feedback != null, enter = fadeIn(), exit = fadeOut()) {
                feedback?.let {
                    GlassCard(
                        cornerRadius = 50.dp,
                        alpha = 0.9f,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(it, color = Indigo, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            ShutterButton(onClick = { capturePhoto(imageCapture, context, viewModel) })
        }
    }
}

@Composable
private fun ShutterButton(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(80.dp)
            .shadow(16.dp, CircleShape, spotColor = Indigo)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.9f))
            .border(3.dp, Color.White, CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Capture photo" },
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(BrandGradient),
        )
    }
}

private fun capturePhoto(
    imageCapture: ImageCapture,
    context: android.content.Context,
    viewModel: LensIQViewModel,
) {
    imageCapture.takePicture(
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val bitmap = image.toBitmap().rotate(image.imageInfo.rotationDegrees)
                image.close()
                viewModel.onPhotoCaptured(bitmap)
            }

            override fun onError(exception: ImageCaptureException) {
                // Swallow — a failed capture must never crash the camera.
            }
        }
    )
}

private fun Bitmap.rotate(degrees: Int): Bitmap {
    if (degrees == 0) return this
    val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
    return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
}

@Composable
private fun PermissionPrompt(onRequest: () -> Unit) {
    AppBackground {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            GlassCard(
                modifier = Modifier.padding(28.dp),
                cornerRadius = 28.dp,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(8.dp),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Indigo, modifier = Modifier.size(40.dp))
                    GradientTitle("LensIQ", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Allow camera access so LensIQ can see, describe, and tag the world around you.",
                        textAlign = TextAlign.Center,
                        color = InkSoft,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(BrandGradient)
                            .clickable(onClick = onRequest)
                            .padding(horizontal = 28.dp, vertical = 12.dp)
                            .semantics { contentDescription = "Grant camera access" },
                    ) {
                        Text("Enable camera", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

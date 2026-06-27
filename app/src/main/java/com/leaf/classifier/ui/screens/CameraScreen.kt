package com.leaf.classifier.ui.screens

import android.graphics.Bitmap
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.leaf.classifier.utils.ImageUtils
import java.util.concurrent.Executors

private const val TAG = "CameraScreen"

/**
 * Camera Screen — shows a live CameraX preview with a capture button.
 *
 * When the user taps the shutter:
 *  1. CameraX takes a single picture via [ImageCapture].
 *  2. The resulting [ImageProxy] is converted to a [Bitmap] by [ImageUtils].
 *  3. [onImageCaptured] is called with the bitmap so the app can navigate
 *     to the Result screen and run inference.
 */
@Composable
fun CameraScreen(
    onImageCaptured: (Bitmap) -> Unit,
    onBack: () -> Unit
) {
    val context       = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Executor used by CameraX for capture callbacks (off the main thread)
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    // Hold references to CameraX use-cases so we can trigger capture
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isCapturing  by remember { mutableStateOf(false) }

    // Clean up executor when the composable leaves composition
    DisposableEffect(Unit) {
        onDispose { cameraExecutor.shutdown() }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {

        // ── Live Camera Preview ───────────────────────────────────────────
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()

                        // Preview use-case: feeds frames to the PreviewView surface
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }

                        // ImageCapture use-case: triggered on shutter press
                        val capture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build()
                        imageCapture = capture

                        // Select the rear-facing camera
                        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                        // Bind everything to the lifecycle so CameraX manages start/stop
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner, cameraSelector, preview, capture
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Camera setup failed", e)
                        errorMessage = "Camera failed to start: ${e.localizedMessage}"
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // ── Error overlay ─────────────────────────────────────────────────
        errorMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .align(Alignment.Center)
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        // ── Top bar with back button ──────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(44.dp)
                    .background(Color.Black.copy(alpha = 0.4f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
        }

        // ── Corner frame overlay to guide framing ─────────────────────────
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(260.dp)
                .border(
                    width = 2.dp,
                    color = Color.White.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(16.dp)
                )
        )

        // ── Bottom shutter controls ───────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.5f))
                .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isCapturing) {
                // Show spinner while the capture callback is being processed
                CircularProgressIndicator(
                    color    = Color.White,
                    modifier = Modifier.size(56.dp)
                )
            } else {
                // Shutter button — outer ring + inner circle design
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .border(3.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = {
                            val capture = imageCapture ?: return@IconButton
                            isCapturing = true

                            // Take a single picture, receive result as ImageProxy.
                            // The callback fires on cameraExecutor (background thread),
                            // so any UI/state update must be posted to the main thread.
                            capture.takePicture(
                                cameraExecutor,
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        // imageProxyToBitmap() closes the ImageProxy internally
                                        val bitmap = ImageUtils.imageProxyToBitmap(image)

                                        // Post to main thread — Compose state & navigation
                                        // must never be touched from a background thread
                                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                                            isCapturing = false
                                            if (bitmap != null) {
                                                onImageCaptured(bitmap)
                                            } else {
                                                errorMessage = "Failed to process image. Please try again."
                                            }
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        Log.e(TAG, "Capture failed", exception)
                                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                                            errorMessage = "Capture failed: ${exception.localizedMessage}"
                                            isCapturing = false
                                        }
                                    }
                                }
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Camera,
                            contentDescription = "Take photo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }
    }
}

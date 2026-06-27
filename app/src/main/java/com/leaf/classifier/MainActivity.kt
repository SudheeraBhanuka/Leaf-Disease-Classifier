package com.leaf.classifier

import android.Manifest
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.leaf.classifier.ml.Classifier
import com.leaf.classifier.ui.AppState
import com.leaf.classifier.ui.Screen
import com.leaf.classifier.ui.screens.*
import com.leaf.classifier.ui.theme.LeafClassifierTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * MainActivity — single activity that hosts the entire Compose navigation graph.
 *
 * Navigation flow:
 *   Home → Camera → Result → (Recapture → Camera | Home → Home)
 *
 * The [Classifier] is created once and kept alive for the lifetime of the
 * activity to avoid reloading the model on every classification.
 */
@OptIn(ExperimentalPermissionsApi::class)
class MainActivity : ComponentActivity() {

    // TFLite classifier — initialised lazily on first use
    private lateinit var classifier: Classifier

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialise the classifier (loads the .tflite model from assets)
        classifier = Classifier(applicationContext)

        setContent {
            LeafClassifierTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LeafApp(classifier = classifier)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Free TFLite interpreter resources
        if (::classifier.isInitialized) classifier.close()
    }
}

/**
 * Root composable that manages navigation and shared state.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun LeafApp(classifier: Classifier) {
    val navController = rememberNavController()
    val appState      = remember { AppState() }
    val scope         = rememberCoroutineScope()

    // Track whether we're currently running inference
    var isLoading by remember { mutableStateOf(false) }

    // Camera permission state managed by Accompanist
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)

    NavHost(
        navController    = navController,
        startDestination = Screen.Home.route
    ) {

        // ── Home ────────────────────────────────────────────────────────
        composable(Screen.Home.route) {
            HomeScreen(
                onCaptureClick = {
                    if (cameraPermission.status.isGranted) {
                        navController.navigate(Screen.Camera.route)
                    } else {
                        // Navigate to permission screen if not yet granted
                        navController.navigate("permission")
                    }
                }
            )
        }

        // ── Permission ──────────────────────────────────────────────────
        composable("permission") {
            PermissionScreen(
                onRequestPermission = {
                    cameraPermission.launchPermissionRequest()
                }
            )
            // Watch for permission being granted and navigate to camera
            LaunchedEffect(cameraPermission.status.isGranted) {
                if (cameraPermission.status.isGranted) {
                    navController.navigate(Screen.Camera.route) {
                        popUpTo("permission") { inclusive = true }
                    }
                }
            }
        }

        // ── Camera ──────────────────────────────────────────────────────
        composable(Screen.Camera.route) {
            CameraScreen(
                onImageCaptured = { bitmap: Bitmap ->
                    // Store bitmap (we are already on main thread here)
                    appState.capturedBitmap = bitmap
                    isLoading = true

                    // Navigate immediately so user sees the image while inference runs
                    navController.navigate(Screen.Result.route)

                    scope.launch {
                        // Run TFLite inference off the main thread to avoid ANR
                        val results = withContext(Dispatchers.Default) {
                            try {
                                classifier.classify(bitmap)
                            } catch (e: Exception) {
                                android.util.Log.e("MainActivity", "Inference failed", e)
                                emptyList()
                            }
                        }
                        // Results are set back on main thread (scope is Main by default)
                        appState.results = results
                        isLoading = false
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        // ── Result ──────────────────────────────────────────────────────
        composable(Screen.Result.route) {
            ResultScreen(
                bitmap    = appState.capturedBitmap,
                results   = appState.results,
                isLoading = isLoading,
                onRecapture = {
                    // Clear previous results and go back to camera
                    appState.reset()
                    navController.navigate(Screen.Camera.route) {
                        popUpTo(Screen.Result.route) { inclusive = true }
                    }
                },
                onHome = {
                    // Clear state and return to home screen
                    appState.reset()
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }
    }
}

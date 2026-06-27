package com.leaf.classifier.ui

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.leaf.classifier.ml.ClassificationResult

/**
 * Simple shared state holder that carries the captured image and
 * inference results between screens.  No ViewModel overhead needed
 * for a single-activity app of this scope.
 */
class AppState {
    /** The bitmap captured from CameraX */
    var capturedBitmap: Bitmap? by mutableStateOf(null)

    /** Results produced by the TFLite classifier */
    var results: List<ClassificationResult> by mutableStateOf(emptyList())

    fun reset() {
        capturedBitmap = null
        results = emptyList()
    }
}

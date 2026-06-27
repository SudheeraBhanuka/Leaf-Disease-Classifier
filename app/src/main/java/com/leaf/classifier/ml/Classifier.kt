package com.leaf.classifier.ml

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * Represents a single class prediction with its label and probability score.
 */
data class ClassificationResult(
    val label: String,
    val probability: Float
)

/**
 * Loads and runs the TensorFlow Lite model stored in assets/model.tflite.
 *
 * HOW IT WORKS:
 *  1. The model file is memory-mapped from assets for efficient loading.
 *  2. An input ByteBuffer is created with the correct shape (224×224×3 floats).
 *  3. The bitmap is resized and each RGB pixel is normalized to [0, 1].
 *  4. The interpreter runs inference and fills the output probability array.
 *  5. Results are paired with labels, sorted by probability descending.
 *
 * ── Where to put your files ──────────────────────────────────────────────────
 *  • Model  → app/src/main/assets/model.tflite
 *  • Labels → app/src/main/assets/labels.txt  (one label per line)
 * ────────────────────────────────────────────────────────────────────────────
 */
class Classifier(private val context: Context) {

    companion object {
        private const val MODEL_FILE   = "model.tflite"
        private const val LABELS_FILE  = "labels.txt"

        // Input image dimensions expected by most image-classification models.
        // Change these if your model uses a different input size.
        private const val INPUT_SIZE   = 224
        private const val PIXEL_SIZE   = 3          // RGB
        private const val FLOAT_BYTES  = 4

        // Normalization: divide pixel values by 255 to get [0,1].
        // If your model uses [-1,1] normalization, change to:
        //   val normalised = (pixel / 127.5f) - 1f
        private const val PIXEL_MAX    = 255.0f
    }

    private val interpreter: Interpreter by lazy { loadInterpreter() }
    private val labels: List<String>      by lazy { loadLabels() }

    // ── Model loading ────────────────────────────────────────────────────────

    /** Memory-maps the .tflite file so the OS can page it in efficiently. */
    private fun loadModelFile(): MappedByteBuffer {
        val assetFd   = context.assets.openFd(MODEL_FILE)
        val inputStream = FileInputStream(assetFd.fileDescriptor)
        val fileChannel = inputStream.channel
        return fileChannel.map(
            FileChannel.MapMode.READ_ONLY,
            assetFd.startOffset,
            assetFd.declaredLength
        )
    }

    private fun loadInterpreter(): Interpreter {
        val options = Interpreter.Options().apply {
            numThreads = 4   // Use 4 threads for faster inference on multi-core CPUs
        }
        return Interpreter(loadModelFile(), options)
    }

    /** Reads labels.txt from assets, one label per line. */
    private fun loadLabels(): List<String> {
        return try {
            context.assets.open(LABELS_FILE)
                .bufferedReader()
                .readLines()
                .filter { it.isNotBlank() }
        } catch (e: Exception) {
            // If no labels.txt is found, generate generic class names
            val outputShape = interpreter.getOutputTensor(0).shape()
            val numClasses  = if (outputShape.isNotEmpty()) outputShape[1] else 1
            List(numClasses) { i -> "Class $i" }
        }
    }

    // ── Inference ────────────────────────────────────────────────────────────

    /**
     * Runs the model on [bitmap] and returns a list of [ClassificationResult]
     * sorted from highest to lowest probability.
     */
    fun classify(bitmap: Bitmap): List<ClassificationResult> {
        val inputBuffer  = preprocessBitmap(bitmap)
        val numClasses   = labels.size

        // Output buffer: [1][numClasses] float array
        val outputArray  = Array(1) { FloatArray(numClasses) }

        // Run inference
        interpreter.run(inputBuffer, outputArray)

        // Pair each score with its label and sort descending
        return labels.mapIndexed { index, label ->
            ClassificationResult(
                label       = label,
                probability = outputArray[0].getOrElse(index) { 0f }
            )
        }.sortedByDescending { it.probability }
    }

    /**
     * Resizes the bitmap to INPUT_SIZE×INPUT_SIZE, then packs
     * normalised RGB floats into a ByteBuffer.
     */
    private fun preprocessBitmap(bitmap: Bitmap): ByteBuffer {
        // Resize to the model's expected input size
        val resized = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true)

        // Allocate buffer: width × height × channels × bytes-per-float
        val buffer = ByteBuffer.allocateDirect(
            INPUT_SIZE * INPUT_SIZE * PIXEL_SIZE * FLOAT_BYTES
        ).apply { order(ByteOrder.nativeOrder()) }

        // Iterate over every pixel and write normalised R, G, B channels
        val intValues = IntArray(INPUT_SIZE * INPUT_SIZE)
        resized.getPixels(intValues, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)

        for (pixel in intValues) {
            val r = ((pixel shr 16) and 0xFF) / PIXEL_MAX
            val g = ((pixel shr 8)  and 0xFF) / PIXEL_MAX
            val b = ( pixel         and 0xFF) / PIXEL_MAX
            buffer.putFloat(r)
            buffer.putFloat(g)
            buffer.putFloat(b)
        }

        buffer.rewind()
        return buffer
    }

    /** Release interpreter resources when no longer needed. */
    fun close() {
        interpreter.close()
    }
}

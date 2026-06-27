package com.leaf.classifier.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.camera.core.ImageProxy

/**
 * Utility functions for converting CameraX ImageProxy frames to Bitmap.
 *
 * FIX: We use JPEG buffer conversion instead of toBitmap() which can crash
 * on some devices/API levels due to YUV_420_888 handling issues.
 */
object ImageUtils {

    /**
     * Converts a CameraX [ImageProxy] to a correctly-rotated [Bitmap].
     *
     * CameraX's ImageCapture delivers frames as JPEG when using
     * OnImageCapturedCallback, so we read the JPEG byte buffer directly.
     * This is more reliable than YUV → Bitmap conversion across all devices.
     *
     * IMPORTANT: We close the ImageProxy internally after reading.
     *
     * @param imageProxy The image captured by CameraX.
     * @return A correctly-rotated ARGB_8888 Bitmap, or null on failure.
     */
    fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap? {
        return try {
            // Read the JPEG bytes from the first plane's buffer
            val buffer = imageProxy.planes[0].buffer
            buffer.rewind()                      // ensure we read from the start
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)

            // Decode JPEG bytes → Bitmap
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: return null

            // Rotate to match display orientation
            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
            if (rotationDegrees != 0) {
                rotateBitmap(bitmap, rotationDegrees.toFloat())
            } else {
                bitmap
            }
        } catch (e: Exception) {
            android.util.Log.e("ImageUtils", "Failed to convert ImageProxy to Bitmap", e)
            null
        } finally {
            // Always close the ImageProxy to release the camera buffer
            imageProxy.close()
        }
    }

    /** Rotates a bitmap by the given angle without cropping. */
    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

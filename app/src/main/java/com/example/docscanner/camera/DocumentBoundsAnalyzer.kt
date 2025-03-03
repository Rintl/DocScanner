package com.example.docscanner.ui.camera

import android.graphics.PointF
import android.media.Image
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Analyzer for detecting document boundaries in camera preview
 */
class DocumentBoundsAnalyzer(
    private val listener: (List<PointF>?) -> Unit
) : ImageAnalysis.Analyzer {

    private var lastProcessTimeMs = 0L
    private val processingInterval = 300L // Process no more than once every 300ms
    private val isProcessing = AtomicBoolean(false)

    @androidx.camera.core.ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val currentTime = System.currentTimeMillis()

        // Skip processing if we processed recently or if we're already processing
        if (currentTime - lastProcessTimeMs < processingInterval || isProcessing.get()) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        try {
            isProcessing.set(true)

            // Simple detection based on image dimensions and rotation
            val corners = detectDocumentCorners(
                mediaImage.width,
                mediaImage.height,
                imageProxy.imageInfo.rotationDegrees
            )

            // Update last processing time
            lastProcessTimeMs = currentTime

            // Notify listener with detected bounds
            listener(corners)
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing image: ${e.message}", e)
            listener(null)
        } finally {
            isProcessing.set(false)
            imageProxy.close()
        }
    }

    /**
     * Simple document bounds detection
     * Returns rectangle with margins from image edges
     */
    private fun detectDocumentCorners(
        width: Int,
        height: Int,
        rotationDegrees: Int
    ): List<PointF> {
        try {
            // Determine dimensions accounting for rotation
            val imageWidth: Int
            val imageHeight: Int

            if (rotationDegrees == 90 || rotationDegrees == 270) {
                // Rotation 90/270 swaps width and height
                imageWidth = height
                imageHeight = width
            } else {
                imageWidth = width
                imageHeight = height
            }

            // Calculate margin (20% from edges)
            val offsetX = imageWidth * 0.2f
            val offsetY = imageHeight * 0.2f

            // Create rectangle simulating document bounds
            return listOf(
                PointF(offsetX, offsetY),                        // Top-left
                PointF(imageWidth - offsetX, offsetY),           // Top-right
                PointF(imageWidth - offsetX, imageHeight - offsetY), // Bottom-right
                PointF(offsetX, imageHeight - offsetY)           // Bottom-left
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting document bounds: ${e.message}", e)
            return emptyList()
        }
    }

    companion object {
        private const val TAG = "DocumentBoundsAnalyzer"
    }
}
package com.example.docscanner.ui.camera

import android.graphics.PointF
import android.media.Image
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy

/**
 * Анализатор изображений для простого определения границ документа
 * Использует заглушку вместо реальной обработки OpenCV
 */
class DocumentBoundsAnalyzer(
    private val listener: (List<PointF>?) -> Unit
) : ImageAnalysis.Analyzer {

    private var lastProcessTimeMs = 0L
    private val processingInterval = 300L // Обрабатываем не чаще, чем раз в 300 мс

    @androidx.camera.core.ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastProcessTimeMs < processingInterval) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            try {
                val corners = detectDocumentCorners(
                    mediaImage.width,
                    mediaImage.height,
                    imageProxy.imageInfo.rotationDegrees
                )
                listener(corners)
                lastProcessTimeMs = currentTime
            } catch (e: Exception) {
                Log.e(TAG, "Ошибка анализа изображения: ${e.message}")
                // При ошибках очищаем границы, передавая null
                listener(null)
            }
        }

        imageProxy.close()
    }

    /**
     * Упрощенное обнаружение границ документа
     * Возвращает прямоугольник с отступами от краев изображения
     */
    private fun detectDocumentCorners(
        width: Int,
        height: Int,
        rotationDegrees: Int
    ): List<PointF> {
        try {
            // Определяем размеры с учетом возможного поворота
            val imageWidth: Int
            val imageHeight: Int

            if (rotationDegrees == 90 || rotationDegrees == 270) {
                // Поворот на 90 или 270 градусов меняет ширину и высоту местами
                imageWidth = height
                imageHeight = width
            } else {
                imageWidth = width
                imageHeight = height
            }

            // Определяем смещение от краев (20% от размера)
            val offsetX = imageWidth * 0.2f
            val offsetY = imageHeight * 0.2f

            // Создаем прямоугольник, имитирующий документ
            val docCorners = ArrayList<PointF>()
            docCorners.add(PointF(offsetX, offsetY)) // Верхний левый
            docCorners.add(PointF(imageWidth - offsetX, offsetY)) // Верхний правый
            docCorners.add(PointF(imageWidth - offsetX, imageHeight - offsetY)) // Нижний правый
            docCorners.add(PointF(offsetX, imageHeight - offsetY)) // Нижний левый

            return docCorners
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка при определении границ документа: ${e.message}")
            return emptyList()
        }
    }

    companion object {
        private const val TAG = "DocumentBoundsAnalyzer"
    }
}
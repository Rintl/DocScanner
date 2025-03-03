package com.example.docscanner.ui.camera

import android.graphics.PointF
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy

/**
 * Анализатор изображений для определения границ документа
 * В будущем здесь будет использоваться JavaCV для точного определения границ
 */
class DocumentBoundsAnalyzer(
    private val listener: (List<PointF>?) -> Unit
) : ImageAnalysis.Analyzer {

    private var lastProcessTimeMs = 0L
    private val processingInterval = 500L // Обрабатываем не чаще, чем раз в 500 мс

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
                // Пока просто используем заглушку для определения углов документа
                val corners = detectDocumentCorners(
                    mediaImage.width,
                    mediaImage.height
                )

                listener(corners)
                lastProcessTimeMs = currentTime
            } catch (e: Exception) {
                Log.e(TAG, "Ошибка анализа изображения: ${e.message}")
            }
        }

        imageProxy.close()
    }

    private fun detectDocumentCorners(
        width: Int,
        height: Int
    ): List<PointF>? {
        try {
            // Упрощенная версия, возвращающая углы прямоугольника
            // В будущей реализации будет использоваться JavaCV

            // Создаем четыре угла прямоугольника
            val margin = 100f
            val docCorners = ArrayList<PointF>()
            docCorners.add(PointF(margin, margin))
            docCorners.add(PointF(width - margin, margin))
            docCorners.add(PointF(width - margin, height - margin))
            docCorners.add(PointF(margin, height - margin))

            return docCorners
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка обработки изображения: ${e.message}")
            return null
        }
    }

    companion object {
        private const val TAG = "DocumentBoundsAnalyzer"
    }
}
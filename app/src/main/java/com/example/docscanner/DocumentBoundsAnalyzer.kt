package com.example.docscanner.ui.camera

import android.graphics.PointF
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import org.bytedeco.javacv.AndroidFrameConverter
import org.bytedeco.javacv.OpenCVFrameConverter
import org.bytedeco.opencv.global.opencv_core
import org.bytedeco.opencv.global.opencv_imgproc
import org.bytedeco.opencv.opencv_core.*
import java.nio.ByteBuffer

/**
 * Анализатор изображений для обнаружения границ документа с JavaCV
 */
class DocumentBoundsAnalyzer(
    private val listener: (List<PointF>?) -> Unit
) : ImageAnalysis.Analyzer {

    private var lastProcessTimeMs = 0L
    private val processingInterval = 500L // Обрабатываем не чаще чем раз в 500 мс
    private val matToFrameConverter = OpenCVFrameConverter.ToMat()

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
                val inputImage = InputImage.fromMediaImage(
                    mediaImage, imageProxy.imageInfo.rotationDegrees
                )

                val corners = detectDocumentCorners(
                    inputImage.byteBuffer,
                    inputImage.width,
                    inputImage.height,
                    inputImage.rotationDegrees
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
        buffer: ByteBuffer,
        width: Int,
        height: Int,
        rotation: Int
    ): List<PointF>? {
        try {
            // Конвертируем ByteBuffer в массив байтов
            val data = ByteArray(buffer.remaining())
            buffer.get(data)

            // Создаем Mat с JavaCV
            val yuv = Mat(height + height / 2, width, opencv_core.CV_8UC1)
            yuv.data().put(data)

            // Конвертируем YUV в BGR с JavaCV
            val mat = Mat()
            opencv_imgproc.cvtColor(yuv, mat, opencv_imgproc.COLOR_YUV2BGR_NV21)

            // Поворачиваем изображение, если нужно
            val rotatedMat = rotateImageIfNeeded(mat, rotation)

            // Обнаруживаем границы документа
            val documentCorners = findDocumentCorners(rotatedMat)

            // Освобождаем ресурсы
            yuv.release()
            mat.release()
            if (rotatedMat != mat) {
                rotatedMat.release()
            }

            return documentCorners
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка при обработке изображения: ${e.message}")
            return null
        }
    }

    private fun rotateImageIfNeeded(mat: Mat, rotation: Int): Mat {
        if (rotation == 0) return mat

        val rotatedMat = Mat()
        val center = Point(mat.cols() / 2, mat.rows() / 2)

        // Создаем матрицу вращения с JavaCV
        val rotationMatrix = Mat(2, 3, opencv_core.CV_64F)
        opencv_imgproc.getRotationMatrix2D(center, rotation.toDouble(), 1.0).copyTo(rotationMatrix)

        opencv_imgproc.warpAffine(
            mat, rotatedMat, rotationMatrix,
            Size(mat.cols(), mat.rows())
        )

        rotationMatrix.release()
        return rotatedMat
    }

    private fun findDocumentCorners(inputMat: Mat): List<PointF>? {
        // Подготовка изображения
        val grayMat = Mat()
        val blurredMat = Mat()
        val cannyMat = Mat()
        val dilatedMat = Mat()

        // Конвертируем в оттенки серого с JavaCV
        opencv_imgproc.cvtColor(inputMat, grayMat, opencv_imgproc.COLOR_BGR2GRAY)

        // Применяем размытие по Гауссу
        opencv_imgproc.GaussianBlur(grayMat, blurredMat, Size(5, 5), 0.0)

        // Применяем детектор границ Кэнни
        opencv_imgproc.Canny(blurredMat, cannyMat, 50.0, 200.0)

        // Расширяем границы для лучшего обнаружения контуров
        val kernel = opencv_imgproc.getStructuringElement(
            opencv_imgproc.MORPH_RECT,
            Size(3, 3)
        )
        opencv_imgproc.dilate(cannyMat, dilatedMat, kernel)

        // Находим контуры
        val contours = opencv_core.MatVector()
        val hierarchy = Mat()
        opencv_imgproc.findContours(
            dilatedMat, contours, hierarchy,
            opencv_imgproc.RETR_EXTERNAL, opencv_imgproc.CHAIN_APPROX_SIMPLE
        )

        // Ищем наибольший контур (предположительно документ)
        var largestContourArea = 0.0
        var largestContourIdx = -1

        for (i in 0 until contours.size().toLong()) {
            val contour = contours.get(i)
            val contourArea = opencv_imgproc.contourArea(contour)
            if (contourArea > largestContourArea) {
                largestContourArea = contourArea
                largestContourIdx = i.toInt()
            }
        }

        // Если не нашли достаточно большой контур
        if (largestContourIdx == -1 ||
            largestContourArea < inputMat.cols() * inputMat.rows() * 0.1) {

            // Освобождаем ресурсы
            grayMat.release()
            blurredMat.release()
            cannyMat.release()
            dilatedMat.release()
            hierarchy.release()
            kernel.release()
            contours.release()

            return null
        }

        // Аппроксимируем контур для получения многоугольника
        val contour = contours.get(largestContourIdx)
        val contour2f = Mat()
        contour.convertTo(contour2f, opencv_core.CV_32F)

        val epsilon = 0.02 * opencv_imgproc.arcLength(contour2f, true)
        val approxCurve = Mat()
        opencv_imgproc.approxPolyDP(contour2f, approxCurve, epsilon, true)

        // Если многоугольник не четырехугольник
        if (approxCurve.rows() != 4) {
            // Пробуем найти наилучшее приближение к прямоугольнику
            val rect = opencv_imgproc.boundingRect(contour)
            val points = ArrayList<PointF>()

            points.add(PointF(rect.x().toFloat(), rect.y().toFloat()))
            points.add(PointF((rect.x() + rect.width()).toFloat(), rect.y().toFloat()))
            points.add(PointF((rect.x() + rect.width()).toFloat(), (rect.y() + rect.height()).toFloat()))
            points.add(PointF(rect.x().toFloat(), (rect.y() + rect.height()).toFloat()))

            // Освобождаем ресурсы
            grayMat.release()
            blurredMat.release()
            cannyMat.release()
            dilatedMat.release()
            hierarchy.release()
            kernel.release()
            contours.release()
            contour2f.release()
            approxCurve.release()

            return points
        }

        // Преобразуем углы в PointF
        val docCorners = ArrayList<PointF>()
        for (i in 0 until approxCurve.rows()) {
            val point = approxCurve.ptr(i)
            val x = point.getFloat(0)
            val y = point.getFloat(1)
            docCorners.add(PointF(x, y))
        }

        // Сортируем углы по часовой стрелке
        val sortedCorners = sortCorners(docCorners)

        // Освобождаем ресурсы
        grayMat.release()
        blurredMat.release()
        cannyMat.release()
        dilatedMat.release()
        hierarchy.release()
        kernel.release()
        contours.release()
        contour2f.release()
        approxCurve.release()

        return sortedCorners
    }

    private fun sortCorners(corners: ArrayList<PointF>): ArrayList<PointF> {
        if (corners.size != 4) return corners

        // Находим центр многоугольника
        var centerX = 0f
        var centerY = 0f

        for (point in corners) {
            centerX += point.x
            centerY += point.y
        }

        centerX /= 4
        centerY /= 4

        // Сортируем углы относительно центра
        val topLeft = PointF()
        val topRight = PointF()
        val bottomRight = PointF()
        val bottomLeft = PointF()

        for (point in corners) {
            if (point.x < centerX && point.y < centerY) {
                topLeft.set(point.x, point.y)
            } else if (point.x > centerX && point.y < centerY) {
                topRight.set(point.x, point.y)
            } else if (point.x > centerX && point.y > centerY) {
                bottomRight.set(point.x, point.y)
            } else if (point.x < centerX && point.y > centerY) {
                bottomLeft.set(point.x, point.y)
            }
        }

        val sortedCorners = ArrayList<PointF>()
        sortedCorners.add(topLeft)
        sortedCorners.add(topRight)
        sortedCorners.add(bottomRight)
        sortedCorners.add(bottomLeft)

        return sortedCorners
    }

    companion object {
        private const val TAG = "DocumentBoundsAnalyzer"
    }
}
package com.example.docscanner.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.example.docscanner.data.AppPreferences
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.bytedeco.javacv.AndroidFrameConverter
import org.bytedeco.javacv.OpenCVFrameConverter
import org.bytedeco.opencv.global.opencv_core
import org.bytedeco.opencv.global.opencv_imgproc
import org.bytedeco.opencv.opencv_core.*
import java.io.IOException
import java.util.Locale
import java.util.regex.Pattern

object OcrProcessor {
    private const val TAG = "OcrProcessor"
    private val frameToMatConverter = OpenCVFrameConverter.ToMat()
    private val androidConverter = AndroidFrameConverter()

    /**
     * Обработка изображения для распознавания текста
     */
    suspend fun processImage(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        try {
            val preferences = AppPreferences(context)
            val enhanceImage = preferences.getAutoEnhance()

            Log.d(TAG, "Начало обработки изображения: $uri")

            // Загружаем и подготавливаем изображение
            var bitmap = loadBitmapFromUri(context, uri)
            Log.d(TAG, "Изображение загружено: ${bitmap.width}x${bitmap.height}")

            // Улучшаем изображение, если это включено в настройках
            if (enhanceImage) {
                bitmap = enhanceImageForOcr(bitmap)
                Log.d(TAG, "Изображение улучшено для OCR")
            }

            // Используем ML Kit для распознавания текста
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)

            val result = recognizer.process(image).await()
            val rawText = result.text

            Log.d(TAG, "Распознанный текст (необработанный): '$rawText'")

            // Очищаем и обрабатываем распознанный текст
            val cleanedText = cleanText(rawText)
            Log.d(TAG, "Очищенный текст: '$cleanedText'")

            // Освобождаем ресурсы
            bitmap.recycle()
            recognizer.close()

            return@withContext if (cleanedText.isBlank()) "Текст не распознан" else cleanedText
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка при обработке изображения: ${e.message}", e)
            return@withContext "Ошибка при распознавании текста: ${e.message}"
        }
    }

    /**
     * Загрузка Bitmap из Uri с коррекцией ориентации изображения
     */
    private fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap {
        val inputStream = context.contentResolver.openInputStream(uri)

        // Получаем информацию о ориентации изображения
        val exif = inputStream?.let {
            try {
                ExifInterface(it)
            } catch (e: IOException) {
                Log.w(TAG, "Не удалось получить EXIF данные: ${e.message}")
                null
            } finally {
                it.close()
            }
        }

        // Загружаем изображение
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }

        // Определяем подходящий размер для обработки OCR
        val targetWidth = 2048
        val targetHeight = 2048
        val scale = calculateInSampleSize(options, targetWidth, targetHeight)

        options.apply {
            inJustDecodeBounds = false
            inSampleSize = scale
        }

        var bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IOException("Не удалось загрузить изображение из Uri: $uri")

        // Применяем правильную ориентацию
        exif?.let {
            val orientation = it.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.preScale(-1f, 1f)
                    matrix.postRotate(270f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.preScale(-1f, 1f)
                    matrix.postRotate(90f)
                }
            }

            if (!matrix.isIdentity) {
                try {
                    val rotatedBitmap = Bitmap.createBitmap(
                        bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
                    )
                    // Освобождаем оригинальный bitmap, если создан новый
                    if (rotatedBitmap != bitmap) {
                        bitmap.recycle()
                        bitmap = rotatedBitmap
                    }
                } catch (e: OutOfMemoryError) {
                    Log.e(TAG, "Ошибка памяти при повороте изображения", e)
                }
            }
        }

        return bitmap
    }

    /**
     * Расчет размера сэмплирования для оптимизации загрузки большого изображения
     */
    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2

            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }

        return inSampleSize
    }

    /**
     * Улучшение изображения для лучшего OCR с использованием JavaCV
     */
    private fun enhanceImageForOcr(inputBitmap: Bitmap): Bitmap {
        // Конвертируем Bitmap в Mat через JavaCV
        val frame = androidConverter.convert(inputBitmap)
        val inputMat = frameToMatConverter.convert(frame)

        // Конвертируем в оттенки серого
        val grayMat = Mat()
        opencv_imgproc.cvtColor(inputMat, grayMat, opencv_imgproc.COLOR_BGRA2GRAY)

        // Увеличиваем контрастность с использованием адаптивного выравнивания гистограммы (CLAHE)
        val enhancedMat = Mat()
        val clahe = opencv_imgproc.createCLAHE(2.0, Size(8, 8))
        clahe.apply(grayMat, enhancedMat)

        // Удаляем шум с помощью билатерального фильтра
        val denoisedMat = Mat()
        opencv_imgproc.bilateralFilter(enhancedMat, denoisedMat, 11, 17.0, 17.0)

        // Повышаем резкость с помощью фильтра
        val sharpenedMat = Mat()
        val kernel = Mat(3, 3, opencv_core.CV_32F)
        // Заполняем ядро для повышения резкости
        val kernelData = floatArrayOf(0f, -1f, 0f, -1f, 5f, -1f, 0f, -1f, 0f)
        kernel.data().put(kernelData.map { it.toByte() }.toByteArray())

        opencv_imgproc.filter2D(denoisedMat, sharpenedMat, -1, kernel)

        // Преобразуем обратно в Bitmap
        opencv_imgproc.cvtColor(sharpenedMat, sharpenedMat, opencv_imgproc.COLOR_GRAY2BGRA)
        val resultFrame = frameToMatConverter.convert(sharpenedMat)
        val resultBitmap = androidConverter.convert(resultFrame)

        // Освобождаем ресурсы
        inputMat.release()
        grayMat.release()
        enhancedMat.release()
        denoisedMat.release()
        sharpenedMat.release()
        kernel.release()

        return resultBitmap
    }

    /**
     * Очистка распознанного текста от мусора
     */
    private fun cleanText(rawText: String): String {
        if (rawText.isBlank()) return ""

        return rawText
            .split("\n")
            .asSequence()
            .map { it.trim() }
            .filter { line ->
                line.length > 3 && // отфильтровываем очень короткие строки
                        line.contains(Regex("[а-яА-ЯёЁa-zA-Z]")) && // проверяем наличие букв
                        !line.matches(Regex("^[0-9%\\s/-]+$")) && // отфильтровываем строки только из чисел и символов
                        !hasUnwantedPatterns(line) // отфильтровываем нежелательные паттерны
            }
            .joinToString("\n")
            .replace(Regex("[^а-яА-ЯёЁa-zA-Z0-9\\s.,!?;:()'\"-]"), "") // удаляем странные символы
            .replace(Regex("\\s+"), " ") // заменяем множественные пробелы одним
            .trim()
    }

    /**
     * Проверка на наличие нежелательных паттернов в тексте
     */
    private fun hasUnwantedPatterns(text: String): Boolean {
        val lowerText = text.lowercase(Locale.getDefault())

        // Список нежелательных фраз и паттернов
        val unwantedPatterns = listOf(
            "сохранить", "пересказать", "coxpahvte", "lepenckacaTb",
            "подпись", "печать", "doc", "pdf", "егиан", "wood",
            "www\\.", "http[s]?://", "скан", "отсканировано"
        )

        for (pattern in unwantedPatterns) {
            if (Pattern.compile(pattern, Pattern.CASE_INSENSITIVE).matcher(lowerText).find()) {
                return true
            }
        }

        return false
    }
}
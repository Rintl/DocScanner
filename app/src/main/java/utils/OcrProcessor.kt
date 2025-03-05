package com.example.docscanner.utils

import android.content.Context
import android.graphics.*
import android.net.Uri
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.MessageDigest
import java.util.*
import java.util.regex.Pattern
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Результат процесса распознавания текста с изображения
 */
sealed class OcrResult {
    data class Success(val text: String) : OcrResult()
    data class Error(val exception: Exception) : OcrResult()
    data object NoTextDetected : OcrResult()
}

/**
 * Кеш для сохранения результатов OCR
 */
@Singleton
class OcrCache @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private val cacheExpirationTime = 24 * 60 * 60 * 1000L // 24 часа

    /**
     * Получить кешированный результат OCR
     */
    suspend fun getCachedOcrResult(imageHash: String): String? {
        val cacheData = dataStore.data.firstOrNull() ?: return null
        val cachedResult = cacheData[stringPreferencesKey("ocr_$imageHash")] ?: return null
        val cachedTime = cacheData[longPreferencesKey("ocr_time_$imageHash")] ?: return null

        // Проверка, не истек ли срок кеша
        if (System.currentTimeMillis() - cachedTime > cacheExpirationTime) {
            return null
        }

        return cachedResult
    }

    /**
     * Сохранить результат OCR в кеш
     */
    suspend fun cacheOcrResult(imageHash: String, result: String) {
        dataStore.edit { preferences ->
            preferences[stringPreferencesKey("ocr_$imageHash")] = result
            preferences[longPreferencesKey("ocr_time_$imageHash")] = System.currentTimeMillis()
        }
    }
}

/**
 * Класс для распознавания текста на изображениях
 */
@Singleton
class OcrProcessor @Inject constructor(
    private val context: Context,
    private val ocrCache: OcrCache
) {
    companion object {
        private const val TAG = "OcrProcessor"
        private const val MAX_DIMENSION = 1536
    }

    private val textRecognizer: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    /**
     * Обработать изображение и распознать текст
     */
    suspend fun processImage(uri: Uri, useCache: Boolean = true): OcrResult = withContext(Dispatchers.IO) {
        try {
            // Проверяем кеш, если разрешено использование кеша
            if (useCache) {
                val imageHash = calculateImageHash(uri)
                val cachedResult = ocrCache.getCachedOcrResult(imageHash)

                if (cachedResult != null) {
                    Log.d(TAG, "Using cached OCR result for image")
                    return@withContext if (cachedResult.isBlank()) {
                        OcrResult.NoTextDetected
                    } else {
                        OcrResult.Success(cachedResult)
                    }
                }
            }

            Log.d(TAG, "Starting image processing: $uri")

            // Загружаем и подготавливаем изображение
            var bitmap = loadBitmapFromUri(uri)
            Log.d(TAG, "Image loaded: ${bitmap.width}x${bitmap.height}")

            // Обрабатываем изображение для лучшего распознавания текста
            bitmap = preprocessImageForOcr(bitmap)

            // Используем ML Kit для распознавания текста
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = textRecognizer.process(image).await()
            var text = processTextBlocks(result)

            // Очищаем текст от шумов
            text = cleanText(text)
            Log.d(TAG, "Processed and cleaned text: '$text'")

            // Сохраняем результат в кеш
            if (useCache) {
                val imageHash = calculateImageHash(uri)
                ocrCache.cacheOcrResult(imageHash, text)
            }

            // Освобождаем ресурсы
            bitmap.recycle()

            return@withContext if (text.isBlank()) {
                OcrResult.NoTextDetected
            } else {
                OcrResult.Success(text)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Image processing error: ${e.message}", e)
            return@withContext OcrResult.Error(e)
        }
    }

    /**
     * Загрузить битмап из Uri с коррекцией ориентации
     */
    private fun loadBitmapFromUri(uri: Uri): Bitmap {
        val inputStream = context.contentResolver.openInputStream(uri)

        // Получаем информацию об ориентации изображения
        val exif = inputStream?.let {
            try {
                ExifInterface(it)
            } catch (e: IOException) {
                Log.w(TAG, "Could not get EXIF data: ${e.message}")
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
        val scale = calculateInSampleSize(options, MAX_DIMENSION, MAX_DIMENSION)

        options.apply {
            inJustDecodeBounds = false
            inSampleSize = scale
            inPreferredConfig = Bitmap.Config.ARGB_8888 // Лучшее качество для OCR
        }

        var bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IOException("Could not load image from Uri: $uri")

        // Применяем корректную ориентацию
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
                    // Освобождаем оригинальный битмап, если был создан новый
                    if (rotatedBitmap != bitmap) {
                        bitmap.recycle()
                        bitmap = rotatedBitmap
                    }
                } catch (e: OutOfMemoryError) {
                    Log.e(TAG, "Out of memory error rotating image", e)
                }
            }
        }

        return bitmap
    }

    /**
     * Предварительная обработка изображения для OCR
     */
    private fun preprocessImageForOcr(bitmap: Bitmap): Bitmap {
        // Изменяем размер, если изображение слишком большое
        val width = bitmap.width
        val height = bitmap.height

        if (width <= MAX_DIMENSION && height <= MAX_DIMENSION) {
            // Если размер в пределах допустимого, просто улучшаем качество
            return enhanceImageForOcr(bitmap)
        }

        val ratio = width.toFloat() / height.toFloat()
        val newWidth: Int
        val newHeight: Int

        if (width > height) {
            newWidth = MAX_DIMENSION
            newHeight = (MAX_DIMENSION / ratio).toInt()
        } else {
            newHeight = MAX_DIMENSION
            newWidth = (MAX_DIMENSION * ratio).toInt()
        }

        val resizedBitmap = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)

        // Если создан новый битмап, освобождаем старый
        if (resizedBitmap != bitmap) {
            bitmap.recycle()
        }

        // Улучшаем качество для OCR
        return enhanceImageForOcr(resizedBitmap)
    }

    /**
     * Улучшение качества изображения для OCR
     */
    private fun enhanceImageForOcr(bitmap: Bitmap): Bitmap {
        val enhancedBitmap = Bitmap.createBitmap(bitmap.width, bitmap.height, bitmap.config)
        val canvas = Canvas(enhancedBitmap)

        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(
                ColorMatrix().apply {
                    // Увеличиваем контраст
                    setSaturation(1.3f)
                    // Улучшаем чёткость
                    val contrast = 0.2f
                    val brightness = 0.0f
                    val matrix = floatArrayOf(
                        1 + contrast, 0f, 0f, 0f, brightness,
                        0f, 1 + contrast, 0f, 0f, brightness,
                        0f, 0f, 1 + contrast, 0f, brightness,
                        0f, 0f, 0f, 1f, 0f
                    )
                    set(matrix)
                }
            )
        }

        canvas.drawBitmap(bitmap, 0f, 0f, paint)

        // Если создан новый битмап, освобождаем старый
        if (enhancedBitmap != bitmap) {
            bitmap.recycle()
        }

        return enhancedBitmap
    }

    /**
     * Вычислить оптимальный размер для загрузки больших изображений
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
     * Обработать блоки текста для сохранения структуры документа
     */
    private fun processTextBlocks(result: Text): String {
        val blockBuilder = StringBuilder()

        for (block in result.textBlocks) {
            for (line in block.lines) {
                blockBuilder.append(line.text).append("\n")
            }
            // Добавляем дополнительный перенос строки между блоками для лучшего форматирования
            blockBuilder.append("\n")
        }

        return blockBuilder.toString().trim()
    }

    /**
     * Очистить распознанный текст от шумов
     */
    private fun cleanText(rawText: String): String {
        if (rawText.isBlank()) return ""

        return rawText
            .split("\n")
            .asSequence()
            .map { it.trim() }
            .filter { line ->
                line.length > 2 && // фильтруем очень короткие строки
                        line.contains(Regex("[а-яА-ЯёЁa-zA-Z0-9]")) && // проверяем наличие букв или цифр
                        !line.matches(Regex("^[0-9%\\s/-]+$")) && // фильтруем строки только с цифрами и символами
                        !hasUnwantedPatterns(line) // фильтруем нежелательные шаблоны
            }
            .joinToString("\n")
            .replace(Regex("\\s{3,}"), " ") // заменяем множественные пробелы одним
            .trim()
    }

    /**
     * Проверить наличие нежелательных шаблонов в тексте
     */
    private fun hasUnwantedPatterns(text: String): Boolean {
        val lowerText = text.lowercase(Locale.getDefault())

        // Список нежелательных фраз и шаблонов
        val unwantedPatterns = listOf(
            "сканировано", "отсканировано", "scan", "scanned with",
            "камер", "camera", "сохранить", "сохранено", "save", "saved",
            "принтер", "printer", "печать", "printed",
            "www\\.", "http[s]?://", "email", "@gmail", "@mail", "@yandex",
            "doc scanner", "docscanner", "scanner app"
        )

        for (pattern in unwantedPatterns) {
            if (Pattern.compile(pattern, Pattern.CASE_INSENSITIVE).matcher(lowerText).find()) {
                return true
            }
        }

        return false
    }

    /**
     * Вычислить хеш изображения для кеширования
     */
    private fun calculateImageHash(uri: Uri): String {
        val inputStream = context.contentResolver.openInputStream(uri)
        val bytes = inputStream?.readBytes()?.takeLast(4096)?.toByteArray() ?: return ""
        inputStream.close()

        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(bytes)
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
}
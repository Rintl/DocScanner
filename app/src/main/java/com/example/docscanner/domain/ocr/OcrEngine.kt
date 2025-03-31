package com.example.docscanner.domain.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.example.docscanner.util.ImageProcessor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import java.io.File
import java.io.IOException

/**
 * Результат распознавания текста
 */
data class OcrResult(
    val text: String,                    // Распознанный текст
    val confidence: Float,              // Общая уверенность в распознавании
    val blocks: List<TextBlock> = emptyList(), // Блоки текста
    val language: String = "ru",        // Определенный язык
    val processingTimeMs: Long = 0      // Время обработки
) {
    /** Блок текста с координатами и уверенностью */
    data class TextBlock(
        val text: String,
        val boundingBox: android.graphics.Rect?,
        val confidence: Float,
        val lines: List<TextLine> = emptyList()
    )

    /** Строка текста */
    data class TextLine(
        val text: String,
        val boundingBox: android.graphics.Rect?,
        val elements: List<TextElement> = emptyList()
    )

    /** Элемент текста (слово) */
    data class TextElement(
        val text: String,
        val boundingBox: android.graphics.Rect?
    )
}

/**
 * Движок для распознавания текста на изображениях документов
 */
@Singleton
class OcrEngine @Inject constructor(
    private val context: Context,
    private val imageProcessor: ImageProcessor
) {
    private val textRecognizer: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    /**
     * Распознает текст с изображения по URI
     */
    suspend fun recognizeText(uri: Uri, enhanceImage: Boolean = true): OcrResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()

        try {
            Timber.d("Начало распознавания текста: $uri")

            // Загружаем изображение с учетом ориентации из EXIF
            var bitmap = loadBitmapWithCorrectOrientation(uri)

            // Оптимизируем изображение для OCR
            if (enhanceImage) {
                bitmap = imageProcessor.enhanceImageForOcr(bitmap)
            }

            // Создаем InputImage для ML Kit
            val image = InputImage.fromBitmap(bitmap, 0)

            // Распознаем текст
            val result = textRecognizer.process(image).await()

            // Обрабатываем результаты распознавания
            val ocrResult = processRecognitionResult(result)

            val endTime = System.currentTimeMillis()

            // Очищаем ресурсы
            bitmap.recycle()

            return@withContext ocrResult.copy(processingTimeMs = endTime - startTime)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при распознавании текста")
            val endTime = System.currentTimeMillis()
            return@withContext OcrResult(
                text = "",
                confidence = 0f,
                language = "ru",
                processingTimeMs = endTime - startTime
            )
        }
    }

    /**
     * Распознает текст с изображения из файла
     */
    suspend fun recognizeText(file: File, enhanceImage: Boolean = true): OcrResult = withContext(Dispatchers.IO) {
        try {
            return@withContext recognizeText(Uri.fromFile(file), enhanceImage)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при распознавании текста из файла")
            return@withContext OcrResult(
                text = "",
                confidence = 0f,
                language = "ru"
            )
        }
    }

    /**
     * Распознает текст с Bitmap изображения
     */
    suspend fun recognizeText(bitmap: Bitmap, enhanceImage: Boolean = true): OcrResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()

        try {
            // Рабочая копия битмапа
            var processedBitmap = bitmap

            // Оптимизируем изображение для OCR
            if (enhanceImage) {
                processedBitmap = imageProcessor.enhanceImageForOcr(bitmap)
            }

            // Создаем InputImage для ML Kit
            val image = InputImage.fromBitmap(processedBitmap, 0)

            // Распознаем текст
            val result = textRecognizer.process(image).await()

            // Обрабатываем результаты распознавания
            val ocrResult = processRecognitionResult(result)

            val endTime = System.currentTimeMillis()

            // Очищаем ресурсы, если создали новый битмап
            if (processedBitmap != bitmap) {
                processedBitmap.recycle()
            }

            return@withContext ocrResult.copy(processingTimeMs = endTime - startTime)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при распознавании текста из bitmap")
            val endTime = System.currentTimeMillis()
            return@withContext OcrResult(
                text = "",
                confidence = 0f,
                language = "ru",
                processingTimeMs = endTime - startTime
            )
        }
    }

    /**
     * Загружает битмап с правильной ориентацией на основе EXIF
     */
    private fun loadBitmapWithCorrectOrientation(uri: Uri): Bitmap {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Не удалось открыть поток из Uri")

        // Определяем ориентацию из EXIF
        val exif = try {
            ExifInterface(inputStream)
        } catch (e: Exception) {
            Timber.w("Не удалось прочитать EXIF: ${e.message}")
            null
        } finally {
            inputStream.close()
        }

        // Определяем размеры изображения для оптимальной загрузки
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }

        // Определяем масштаб для загрузки изображения
        val maxDimension = 2048 // Оптимальное разрешение для OCR
        val scale = calculateSampleSize(options, maxDimension)

        options.apply {
            inJustDecodeBounds = false
            inSampleSize = scale
            inPreferredConfig = Bitmap.Config.ARGB_8888 // Лучшее качество для OCR
        }

        // Загружаем изображение
        val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: throw IOException("Не удалось загрузить изображение")

        // Поворачиваем согласно EXIF
        val matrix = Matrix()

        exif?.let {
            val orientation = it.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )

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
                else -> {} // Не требуется трансформация
            }
        }

        // Применяем трансформацию, если нужно
        val rotatedBitmap = if (!matrix.isIdentity) {
            try {
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            } catch (e: OutOfMemoryError) {
                Timber.e(e, "Не хватает памяти для поворота изображения")
                bitmap
            }
        } else {
            bitmap
        }

        // Освобождаем память исходного битмапа, если создан новый
        if (rotatedBitmap != bitmap) {
            bitmap.recycle()
        }

        return rotatedBitmap
    }

    /**
     * Вычисляет масштаб для загрузки изображения с оптимальным разрешением
     */
    private fun calculateSampleSize(options: BitmapFactory.Options, maxDimension: Int): Int {
        val width = options.outWidth
        val height = options.outHeight
        var inSampleSize = 1

        if (width > maxDimension || height > maxDimension) {
            val halfWidth = width / 2
            val halfHeight = height / 2

            // Вычисляем наибольший inSampleSize, при котором обе стороны меньше maxDimension
            while ((halfWidth / inSampleSize) >= maxDimension || (halfHeight / inSampleSize) >= maxDimension) {
                inSampleSize *= 2
            }
        }

        return inSampleSize
    }

    /**
     * Обрабатывает результаты распознавания текста
     */
    private fun processRecognitionResult(result: Text): OcrResult {
        // Извлекаем текст
        val fullText = result.text

        // Создаем список блоков с оценкой уверенности
        val blocks = result.textBlocks.map { block ->
            // Рассчитываем уверенность для блока
            val blockConfidence = calculateBlockConfidence(block)

            // Извлекаем линии текста
            val lines = block.lines.map { line ->
                val elements = line.elements.map { element ->
                    OcrResult.TextElement(
                        text = element.text,
                        boundingBox = element.boundingBox
                    )
                }

                OcrResult.TextLine(
                    text = line.text,
                    boundingBox = line.boundingBox,
                    elements = elements
                )
            }

            OcrResult.TextBlock(
                text = block.text,
                boundingBox = block.boundingBox,
                confidence = blockConfidence,
                lines = lines
            )
        }

        // Определяем язык
        val language = detectLanguage(fullText)

        // Рассчитываем общую уверенность как среднее по блокам
        val overallConfidence = if (blocks.isNotEmpty()) {
            blocks.sumOf { it.confidence.toDouble() }.toFloat() / blocks.size
        } else {
            0f
        }

        // Очищаем и форматируем текст
        val cleanedText = cleanupText(fullText)

        return OcrResult(
            text = cleanedText,
            confidence = overallConfidence,
            blocks = blocks,
            language = language
        )
    }

    /**
     * Рассчитывает уверенность для блока текста
     */
    private fun calculateBlockConfidence(block: Text.TextBlock): Float {
        // Нет строк - нет уверенности
        if (block.lines.isEmpty()) return 0f

        var totalScore = 0f

        // Учитываем количество строк (больше строк - выше уверенность)
        val lineScore = minOf(1f, block.lines.size / 5f)

        // Учитываем количество элементов (больше слов - выше уверенность)
        var wordCount = 0
        var validWordCount = 0

        for (line in block.lines) {
            wordCount += line.elements.size

            // Учитываем "нормальные" слова (длиннее 2 символов)
            validWordCount += line.elements.count { it.text.length > 2 }
        }

        // Больше слов - выше уверенность
        val wordScore = minOf(1f, wordCount / 20f)

        // Больше валидных слов - выше уверенность
        val wordValidityScore = if (wordCount > 0) {
            validWordCount.toFloat() / wordCount
        } else {
            0f
        }

        // Комбинируем все факторы
        totalScore = (lineScore * 0.3f) + (wordScore * 0.3f) + (wordValidityScore * 0.4f)

        return totalScore
    }

    /**
     * Очищает и форматирует распознанный текст
     */
    private fun cleanupText(text: String): String {
        if (text.isBlank()) return ""

        return text
            .split("\n")
            .map { it.trim() }
            .filter { line ->
                line.isNotEmpty() && // Не пустые строки
                        line.length > 1 && // Не отдельные символы
                        line.matches(Regex(".*[a-zA-Zа-яА-ЯёЁ0-9].*")) // Содержит буквы или цифры
            }
            .joinToString("\n")
            .replace(Regex("\\s{3,}"), " ") // Заменяем множественные пробелы
    }

    /**
     * Определяет язык текста
     */
    private fun detectLanguage(text: String): String {
        val cyrillicPattern = Regex("[а-яА-ЯёЁ]")
        val latinPattern = Regex("[a-zA-Z]")

        val cyrillicCount = cyrillicPattern.findAll(text).count()
        val latinCount = latinPattern.findAll(text).count()

        return if (cyrillicCount > latinCount) "ru" else "en"
    }
}
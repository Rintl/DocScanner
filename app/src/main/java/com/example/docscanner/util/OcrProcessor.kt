package com.example.docscanner.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.example.docscanner.domain.ocr.DocumentClassifier
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Результат OCR с информацией о распознанном тексте
 */
data class OcrResult(
    val text: String,
    val confidence: Float,
    val blocks: List<Block> = emptyList(),
    val language: String = "ru",
    val documentType: String = "Документ"
) {
    data class Block(
        val text: String,
        val boundingBox: android.graphics.Rect?,
        val lines: List<Line>,
        val confidence: Float
    )

    data class Line(
        val text: String,
        val boundingBox: android.graphics.Rect?,
        val elements: List<Element>
    )

    data class Element(
        val text: String,
        val boundingBox: android.graphics.Rect?
    )
}

/**
 * Процессор для распознавания текста на изображениях
 */
@Singleton
class OcrProcessor @Inject constructor(
    private val context: Context
) {
    private val recognizer: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    /**
     * Процесс распознавания текста с изображения
     *
     * @param uri URI изображения для обработки
     * @return OcrResult с распознанным текстом и дополнительной информацией
     */
    suspend fun processImage(uri: Uri): OcrResult = withContext(Dispatchers.IO) {
        try {
            // Загружаем изображение с учетом ориентации
            val bitmap = loadBitmapWithCorrectOrientation(uri)

            // Предобрабатываем изображение для улучшения OCR
            val preparedBitmap = preprocessImageForOcr(bitmap)

            // Создаем InputImage для ML Kit
            val inputImage = InputImage.fromBitmap(preparedBitmap, 0)

            // Распознаем текст с помощью ML Kit
            val result = recognizer.process(inputImage).await()

            // Преобразуем результат ML Kit в наш формат
            val ocrResult = convertMlKitResult(result)

            // Освобождаем ресурсы
            if (preparedBitmap != bitmap) {
                preparedBitmap.recycle()
            }
            bitmap.recycle()

            return@withContext ocrResult
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при обработке изображения для OCR")
            return@withContext OcrResult("", 0f)
        }
    }

    /**
     * Загружает изображение с учетом ориентации в EXIF
     */
    private fun loadBitmapWithCorrectOrientation(uri: Uri): Bitmap {
        val inputStream = context.contentResolver.openInputStream(uri)

        // Получаем информацию об ориентации из EXIF
        val exif = inputStream?.let {
            try {
                ExifInterface(it)
            } catch (e: IOException) {
                null
            } finally {
                it.close()
            }
        }

        // Определяем размеры изображения
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }

        // Вычисляем масштаб для загрузки с оптимальным разрешением для OCR
        // (слишком большие изображения не нужны для OCR)
        val maxSize = 2048
        val scale = calculateSampleSize(options, maxSize, maxSize)

        options.apply {
            inJustDecodeBounds = false
            inSampleSize = scale
            inPreferredConfig = Bitmap.Config.ARGB_8888 // Лучшее качество для OCR
        }

        // Загружаем изображение с учетом масштаба
        var bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IOException("Не удалось загрузить изображение")

        // Применяем поворот на основе EXIF данных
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
                val rotatedBitmap = Bitmap.createBitmap(
                    bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
                )
                if (rotatedBitmap != bitmap) {
                    bitmap.recycle()
                    bitmap = rotatedBitmap
                }
            }
        }

        return bitmap
    }

    /**
     * Предобработка изображения для улучшения OCR
     */
    private fun preprocessImageForOcr(original: Bitmap): Bitmap {
        // Здесь можно добавить более сложную предобработку,
        // например, бинаризацию, нормализацию контрастности и т.д.
        // Но для простоты оставим это пока как есть
        return original
    }

    /**
     * Вычисляет оптимальный размер для загрузки изображения
     */
    private fun calculateSampleSize(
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
     * Преобразует результат ML Kit в наш формат
     */
    private fun convertMlKitResult(mlKitResult: Text): OcrResult {
        // Собираем блоки текста
        val blocks = mlKitResult.textBlocks.map { block ->
            val lines = block.lines.map { line ->
                val elements = line.elements.map { element ->
                    OcrResult.Element(
                        text = element.text,
                        boundingBox = element.boundingBox
                    )
                }
                OcrResult.Line(
                    text = line.text,
                    boundingBox = line.boundingBox,
                    elements = elements
                )
            }

            // Вычисляем примерную уверенность для блока
            val confidence = calculateBlockConfidence(block)

            OcrResult.Block(
                text = block.text,
                boundingBox = block.boundingBox,
                lines = lines,
                confidence = confidence
            )
        }

        // Вычисляем общую уверенность как среднее по блокам
        val confidence = if (blocks.isNotEmpty()) {
            blocks.sumOf { it.confidence.toDouble() }.toFloat() / blocks.size
        } else {
            0f
        }

        // Определяем тип документа
        val fullText = mlKitResult.text
        val documentType = DocumentClassifier.classifyDocument(fullText)

        return OcrResult(
            text = cleanOcrText(fullText),
            confidence = confidence,
            blocks = blocks,
            language = detectLanguage(fullText),
            documentType = documentType
        )
    }

    /**
     * Вычисляет уверенность распознавания для блока текста
     */
    private fun calculateBlockConfidence(block: Text.TextBlock): Float {
        // Простая эвристика: чем больше элементов в блоке,
        // тем выше уверенность (предполагаем, что это связный текст)
        val lineCount = block.lines.size
        if (lineCount == 0) return 0f

        val wordCount = block.lines.sumOf { it.elements.size }
        val averageWordsPerLine = wordCount.toFloat() / lineCount

        // Эвристика: более длинные слова обычно имеют более высокую уверенность
        val averageWordLength = block.text.length.toFloat() / (wordCount.coerceAtLeast(1))

        return (0.3f * lineCount / 10 + 0.4f * averageWordsPerLine / 5 + 0.3f * averageWordLength / 5)
            .coerceIn(0f, 1f)
    }

    /**
     * Очищает текст OCR от артефактов и форматирует его
     */
    private fun cleanOcrText(text: String): String {
        if (text.isBlank()) return ""

        return text
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .replace(Regex("\\s{3,}"), " ") // Убираем лишние пробелы
    }

    /**
     * Определяет язык текста (простая эвристика)
     */
    private fun detectLanguage(text: String): String {
        val cyrillicRegex = Regex("[а-яА-ЯёЁ]")
        val latinRegex = Regex("[a-zA-Z]")

        val cyrillicCount = cyrillicRegex.findAll(text).count()
        val latinCount = latinRegex.findAll(text).count()

        return if (cyrillicCount > latinCount) "ru" else "en"
    }
}
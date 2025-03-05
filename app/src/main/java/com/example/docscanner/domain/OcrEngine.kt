package com.example.docscanner.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.example.docscanner.data.repository.PreferencesRepository
import com.example.docscanner.util.ImageProcessor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Результат распознавания текста
 *
 * @property text распознанный текст
 * @property confidence уверенность в распознавании (от 0 до 1)
 * @property language предполагаемый язык текста
 * @property blocks блоки текста
 */
data class OcrResult(
    val text: String,
    val confidence: Float,
    val language: String = "ru",
    val blocks: List<TextBlock> = emptyList()
)

/**
 * Блок текста
 *
 * @property text текст блока
 * @property boundingBox ограничивающий прямоугольник
 * @property confidence уверенность в распознавании
 */
data class TextBlock(
    val text: String,
    val boundingBox: android.graphics.Rect?,
    val confidence: Float
)

/**
 * Движок для распознавания текста с изображений
 */
@Singleton
class OcrEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val imageProcessor: ImageProcessor
) {
    private val recognizer: TextRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /**
     * Распознает текст с изображения
     *
     * @param context контекст приложения
     * @param uri URI изображения
     * @return результат распознавания
     */
    suspend fun recognizeText(context: Context, uri: Uri): OcrResult = withContext(Dispatchers.IO) {
        try {
            Timber.d("Starting OCR for $uri")

            // Загружаем битмап с учетом ориентации
            var bitmap = loadBitmapWithCorrectOrientation(context, uri)

            // При необходимости улучшаем изображение
            if (preferencesRepository.getAutoEnhance()) {
                bitmap = imageProcessor.enhanceImageForOcr(bitmap)
            }

            // Создаем InputImage из битмапа
            val image = InputImage.fromBitmap(bitmap, 0)

            // Распознаем текст
            val result = recognizer.process(image).await()

            // Преобразуем результат в наш формат
            return@withContext processOcrResult(result)
        } catch (e: Exception) {
            Timber.e(e, "Error during OCR")
            throw e
        }
    }

    /**
     * Обрабатывает результат распознавания и вычисляет уверенность
     */
    private fun processOcrResult(result: Text): OcrResult {
        // Получаем полный текст
        val fullText = result.text

        // Рассчитываем примерную уверенность на основе длины текста и количества блоков
        var confidence = 0f
        val blocks = mutableListOf<TextBlock>()

        if (result.textBlocks.isNotEmpty()) {
            var totalChars = 0
            var totalConfidence = 0f

            for (block in result.textBlocks) {
                // Преобразуем блок
                val boundingBox = block.boundingBox

                // Вычисляем уверенность для блока (на основе количества распознанных строк и слов)
                val blockConfidence = calculateBlockConfidence(block)
                totalConfidence += blockConfidence * block.text.length
                totalChars += block.text.length

                blocks.add(
                    TextBlock(
                        text = block.text,
                        boundingBox = boundingBox,
                        confidence = blockConfidence
                    )
                )
            }

            // Средневзвешенная уверенность
            confidence = if (totalChars > 0) totalConfidence / totalChars else 0f
        }

        // Определяем язык на основе распознанного текста (упрощенно)
        val language = detectLanguage(fullText)

        return OcrResult(
            text = cleanupText(fullText),
            confidence = confidence,
            language = language,
            blocks = blocks
        )
    }

    /**
     * Рассчитывает уверенность для блока текста
     */
    private fun calculateBlockConfidence(block: Text.TextBlock): Float {
        // Если есть мало строк или слов, скорее всего это ошибка распознавания
        if (block.lines.isEmpty()) return 0f

        var lineConfidence = 0f

        for (line in block.lines) {
            // Оцениваем строку по наличию слов
            val wordCount = line.elements.size
            var lineScore = wordCount / 10f // Максимум 1.0 для строк с 10+ словами
            if (lineScore > 1f) lineScore = 1f

            // Проверяем длину слов
            var validWordCount = 0
            for (element in line.elements) {
                if (element.text.length >= 2) {
                    validWordCount++
                }
            }

            // Коэффициент "нормальных" слов
            val wordValidityFactor = if (wordCount > 0) validWordCount.toFloat() / wordCount else 0f

            // Итоговая оценка для строки
            lineConfidence += lineScore * wordValidityFactor
        }

        // Средняя уверенность по строкам
        return (lineConfidence / block.lines.size).coerceIn(0f, 1f)
    }

    /**
     * Определяет язык текста (упрощенно)
     */
    private fun detectLanguage(text: String): String {
        // Подсчитываем количество кириллических и латинских символов
        var cyrillicCount = 0
        var latinCount = 0

        for (c in text) {
            when {
                c in 'а'..'я' || c in 'А'..'Я' || c == 'ё' || c == 'Ё' -> cyrillicCount++
                c in 'a'..'z' || c in 'A'..'Z' -> latinCount++
            }
        }

        // Определяем преобладающий алфавит
        return when {
            cyrillicCount > latinCount -> "ru"
            else -> "en"
        }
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
                line.length > 1 && // фильтруем очень короткие строки
                        line.contains(Regex("[а-яА-ЯёЁa-zA-Z0-9]")) && // проверяем наличие букв или цифр
                        !line.matches(Regex("^[0-9%\\s/-]+$")) // фильтруем строки только с цифрами и символами
            }
            .joinToString("\n")
            .replace(Regex("\\s{3,}"), " ") // заменяем множественные пробелы
            .trim()
    }

    /**
     * Загружает битмап с правильной ориентацией
     */
    private fun loadBitmapWithCorrectOrientation(context: Context, uri: Uri): Bitmap {
        val inputStream = context.contentResolver.openInputStream(uri)

        // Получаем информацию об ориентации из EXIF
        val exif = inputStream?.let {
            try {
                ExifInterface(it)
            } catch (e: IOException) {
                Timber.w("Could not get EXIF data: ${e.message}")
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

        // Определяем размер изображения для загрузки
        // Для OCR не требуется очень большое разрешение, достаточно ~1500-2000 пикселей
        val maxDimension = 2048
        val scale = calculateSampleSize(options, maxDimension, maxDimension)

        options.apply {
            inJustDecodeBounds = false
            inSampleSize = scale
            inPreferredConfig = Bitmap.Config.ARGB_8888 // Лучшее качество для OCR
        }

        var bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IOException("Не удалось загрузить изображение")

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
                    // Освобождаем оригинальный битмап, если создался новый
                    if (rotatedBitmap != bitmap) {
                        bitmap.recycle()
                        bitmap = rotatedBitmap
                    }
                } catch (e: OutOfMemoryError) {
                    Timber.e(e, "Недостаточно памяти для поворота изображения")
                }
            }
        }

        return bitmap
    }

    /**
     * Вычисляет коэффициент масштабирования для оптимальной загрузки изображения
     */
    private fun calculateSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        // Получаем размеры изображения
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1

        // Вычисляем наименьший коэффициент масштабирования
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2

            // Увеличиваем коэффициент, пока одно из измерений не станет меньше требуемого
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }

        return inSampleSize
    }
}
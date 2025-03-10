package com.example.docscanner.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.docscanner.BuildConfig
import com.example.docscanner.data.model.Document
import com.example.docscanner.data.model.ExtractedField
import com.example.docscanner.util.BitmapUtils
import com.example.docscanner.util.FileUtils
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Процессор документов с использованием ИИ для расширенного анализа и извлечения данных
 */
@Singleton
class AIDocumentProcessor @Inject constructor(
    private val context: Context,
    private val documentUnderstandingService: DocumentUnderstandingService,
    private val contentExtractionService: ContentExtractionService
) {
    // Распознаватель текста ML Kit
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /**
     * Обработка документа с использованием ИИ для извлечения всех данных
     * @param uri URI изображения документа
     * @return Результат обработки документа
     */
    suspend fun processDocument(uri: Uri): DocumentProcessingResult = withContext(Dispatchers.IO) {
        try {
            // Шаг 1: Распознавание текста с изображения
            val bitmap = BitmapUtils.getBitmapFromUri(context, uri)
            val extractedText = extractText(bitmap)

            // Шаг 2: Определение типа документа
            val documentType = classifyDocumentType(extractedText)

            // Шаг 3: Извлечение структурированных данных
            val extractedFields = extractDataFields(extractedText, documentType)

            // Шаг 4: Определение ключевых слов и меток (тегов)
            val keywords = extractKeywords(extractedText, documentType)
            val suggestedTags = generateTags(extractedText, documentType)

            // Шаг 5: Генерация краткого содержания
            val summary = generateSummary(extractedText, documentType)

            // Формируем и возвращаем результат
            DocumentProcessingResult(
                rawText = extractedText,
                documentType = documentType,
                extractedFields = extractedFields,
                keywords = keywords,
                suggestedTags = suggestedTags,
                summary = summary,
                confidence = calculateConfidence(extractedFields),
                processingTime = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при обработке документа")
            DocumentProcessingResult(
                rawText = "",
                documentType = "unknown",
                extractedFields = emptyList(),
                keywords = "",
                suggestedTags = emptyList(),
                summary = "Ошибка при обработке документа: ${e.message}",
                confidence = 0f,
                processingTime = System.currentTimeMillis(),
                errorMessage = e.message
            )
        }
    }

    /**
     * Извлечение текста из изображения
     */
    private suspend fun extractText(bitmap: Bitmap): String {
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = textRecognizer.process(image).await()
            formatRecognizedText(result)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка распознавания текста")
            ""
        }
    }

    /**
     * Форматирование распознанного текста
     */
    private fun formatRecognizedText(result: Text): String {
        val blocks = result.textBlocks
        if (blocks.isEmpty()) return ""

        return blocks.joinToString("\n\n") { block ->
            block.lines.joinToString("\n") { it.text }
        }
    }

    /**
     * Классификация типа документа
     */
    private suspend fun classifyDocumentType(text: String): String {
        if (text.isBlank()) return "unknown"

        return try {
            documentUnderstandingService.classifyDocument(text)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка классификации документа")
            // Используем стандартный классификатор как запасной вариант
            localClassifyDocument(text)
        }
    }

    /**
     * Локальная классификация документа (без API)
     */
    private fun localClassifyDocument(text: String): String {
        val lowerText = text.lowercase()

        return when {
            lowerText.contains("счет") || lowerText.contains("invoice") ||
                    lowerText.contains("итого") || lowerText.contains("сумма") -> "invoice"

            lowerText.contains("договор") || lowerText.contains("contract") ||
                    lowerText.contains("соглашение") || lowerText.contains("agreement") -> "contract"

            lowerText.contains("акт") || lowerText.contains("выполненных работ") ||
                    lowerText.contains("услуг") -> "act"

            lowerText.contains("накладная") || lowerText.contains("поставка") ||
                    lowerText.contains("товарная") -> "waybill"

            lowerText.contains("заявление") || lowerText.contains("прошу") -> "application"

            lowerText.contains("справка") || lowerText.contains("удостоверение") -> "certificate"

            lowerText.contains("приказ") || lowerText.contains("распоряжение") -> "order"

            else -> "document"
        }
    }

    /**
     * Извлечение структурированных полей из документа
     */
    private suspend fun extractDataFields(text: String, documentType: String): List<ExtractedField> {
        if (text.isBlank()) return emptyList()

        return try {
            // Запрос к сервису извлечения данных
            contentExtractionService.extractFields(text, documentType)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка извлечения полей")
            // Используем локальное извлечение как запасной вариант
            localExtractFields(text, documentType)
        }
    }

    /**
     * Локальное извлечение полей документа (без API)
     */
    private fun localExtractFields(text: String, documentType: String): List<ExtractedField> {
        val fields = mutableListOf<ExtractedField>()
        val lowerText = text.lowercase()

        // Извлечение даты
        val dateRegex = Regex("(\\d{1,2}[./]\\d{1,2}[./]\\d{2,4})")
        dateRegex.find(text)?.value?.let {
            fields.add(ExtractedField("date", it, 0.9f))
        }

        // Извлечение номера
        val numberRegex = Regex("(?:№|номер|н/н|N)\\s*(\\d+(?:[\\/-]\\d+)*)")
        numberRegex.find(text)?.groups?.get(1)?.value?.let {
            fields.add(ExtractedField("number", it, 0.85f))
        }

        // Извлечение суммы (для счетов)
        if (documentType == "invoice") {
            val sumRegex = Regex("(?:сумма|итого|всего|total)\\s*:?\\s*(\\d+(?:[\\s.,]\\d+)*)")
            sumRegex.find(lowerText)?.groups?.get(1)?.value?.let {
                fields.add(ExtractedField("amount", it.replace(" ", ""), 0.8f))
            }
        }

        // Извлечение компании/организации
        val companyRegex = Regex("(?:ООО|ЗАО|ОАО|АО|ИП)\\s+[«\"]?([^»\"]+)[»\"]?")
        companyRegex.find(text)?.groups?.get(1)?.value?.let {
            fields.add(ExtractedField("organization", it.trim(), 0.75f))
        }

        // Извлечение ИНН
        val innRegex = Regex("(?:ИНН)\\s*(\\d{10,12})")
        innRegex.find(text)?.groups?.get(1)?.value?.let {
            fields.add(ExtractedField("inn", it, 0.95f))
        }

        return fields
    }

    /**
     * Извлечение ключевых слов из текста документа
     */
    private suspend fun extractKeywords(text: String, documentType: String): String {
        if (text.isBlank()) return ""

        try {
            return documentUnderstandingService.extractKeywords(text, documentType)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка извлечения ключевых слов")
            // Запасной вариант - простое извлечение частых слов
            return localExtractKeywords(text)
        }
    }

    /**
     * Локальное извлечение ключевых слов (без API)
     */
    private fun localExtractKeywords(text: String): String {
        val words = text.lowercase()
            .replace(Regex("[^а-яёa-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length > 3 }
            .groupBy { it }
            .mapValues { it.value.size }
            .entries
            .sortedByDescending { it.value }
            .take(10)
            .map { it.key }

        return words.joinToString(", ")
    }

    /**
     * Генерация тегов для документа
     */
    private suspend fun generateTags(text: String, documentType: String): List<String> {
        if (text.isBlank()) return emptyList()

        try {
            return documentUnderstandingService.suggestTags(text, documentType)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка генерации тегов")
            // Возвращаем тип документа как базовый тег
            return listOf(documentType)
        }
    }

    /**
     * Генерация краткого содержания документа
     */
    private suspend fun generateSummary(text: String, documentType: String): String {
        if (text.isBlank()) return ""
        if (text.length < 200) return text

        try {
            return documentUnderstandingService.generateSummary(text, documentType)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка генерации краткого содержания")
            // Возвращаем первые несколько предложений
            return text.split(Regex("[.!?]\\s")).take(3).joinToString(". ") + "."
        }
    }

    /**
     * Расчет общей уверенности в результатах распознавания
     */
    private fun calculateConfidence(fields: List<ExtractedField>): Float {
        if (fields.isEmpty()) return 0f
        return fields.map { it.confidence }.average().toFloat()
    }

    /**
     * Создает объект документа из результатов обработки
     */
    fun createDocumentFromResult(
        processingResult: DocumentProcessingResult,
        imagePath: String
    ): Document {
        // Создаем название документа
        val title = when {
            processingResult.extractedFields.any { it.name == "number" } -> {
                val number = processingResult.extractedFields.first { it.name == "number" }.value
                "${processingResult.documentType.capitalize()} №$number"
            }
            else -> "${processingResult.documentType.capitalize()} ${System.currentTimeMillis()}"
        }

        // Создаем документ с данными из результата обработки
        return Document(
            title = title,
            category = processingResult.documentType,
            textContent = processingResult.rawText,
            imagePath = imagePath,
            keywords = processingResult.keywords,
            tags = processingResult.suggestedTags,
            ocrConfidence = processingResult.confidence
        )
    }
}

/**
 * Результат обработки документа ИИ
 */
data class DocumentProcessingResult(
    val rawText: String,                      // Распознанный текст
    val documentType: String,                 // Тип документа
    val extractedFields: List<ExtractedField>,// Извлеченные поля
    val keywords: String,                     // Ключевые слова
    val suggestedTags: List<String>,          // Предлагаемые теги
    val summary: String,                      // Краткое содержание
    val confidence: Float,                    // Уверенность в результате
    val processingTime: Long,                 // Время обработки
    val errorMessage: String? = null          // Сообщение об ошибке, если есть
)
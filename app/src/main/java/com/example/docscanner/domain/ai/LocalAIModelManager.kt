package com.example.docscanner.domain.ai

import android.content.Context
import com.example.docscanner.domain.ocr.DocumentClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Менеджер для локальных AI моделей, выполняющий операции по анализу документов
 * без необходимости в облачных API
 */
@Singleton
class LocalAIModelManager @Inject constructor(
    private val context: Context
) {
    // Стоп-слова для фильтрации
    private val stopWords = setOf(
        "и", "в", "на", "с", "по", "к", "у", "от", "из", "о", "для", "при", "за", "до", "то", "не",
        "что", "это", "так", "как", "или", "но", "а", "же", "все", "еще", "уже", "только", "чтобы",
        "the", "a", "an", "of", "to", "in", "on", "for", "with", "by", "at", "from", "about", "as",
        "and", "or", "but", "not", "that", "this", "it", "is", "are", "was", "were", "be", "have", "has"
    )

    /**
     * Классифицирует тип документа на основе текста
     */
    suspend fun classifyDocumentType(text: String): String = withContext(Dispatchers.Default) {
        try {
            // Используем встроенную классификацию из DocumentClassifier
            return@withContext DocumentClassifier.classifyDocument(text)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при классификации документа локально")

            // Простой запасной алгоритм
            val lowerText = text.lowercase(Locale.getDefault())
            return@withContext when {
                lowerText.contains("счет") || lowerText.contains("invoice") ||
                        lowerText.contains("оплат") || lowerText.contains("плат") -> "Счет"
                lowerText.contains("договор") || lowerText.contains("контракт") ||
                        lowerText.contains("соглашение") -> "Договор"
                lowerText.contains("акт") || lowerText.contains("выполненных работ") -> "Акт"
                lowerText.contains("чек") || lowerText.contains("receipt") ||
                        lowerText.contains("кассовый") -> "Чек"
                lowerText.contains("накладная") || lowerText.contains("waybill") ||
                        lowerText.contains("поставка") -> "Накладная"
                lowerText.contains("письмо") || lowerText.contains("обращение") ||
                        lowerText.contains("уведомление") -> "Письмо"
                else -> "Документ"
            }
        }
    }

    /**
     * Извлекает ключевые слова из текста
     */
    suspend fun extractKeywords(text: String, maxKeywords: Int = 10): String = withContext(Dispatchers.Default) {
        try {
            // Используем встроенное извлечение ключевых слов
            return@withContext DocumentClassifier.extractKeywords(text)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при извлечении ключевых слов локально")

            // Простой алгоритм TF-IDF (упрощённая версия)
            val words = text.lowercase(Locale.getDefault())
                .replace(Regex("[^а-яёa-z0-9\\s]"), " ")
                .split(Regex("\\s+"))
                .filter { it.length > 3 } // Отфильтровываем короткие слова
                .filter { it !in stopWords } // Отфильтровываем стоп-слова

            // Подсчитываем частоту слов
            val wordFrequency = words.groupingBy { it }.eachCount()

            // Сортируем по частоте и берём topN
            val topKeywords = wordFrequency.entries
                .sortedByDescending { it.value }
                .take(maxKeywords)
                .map { it.key }

            return@withContext topKeywords.joinToString(", ")
        }
    }

    /**
     * Предлагает теги для документа
     */
    suspend fun suggestTags(text: String, documentType: String, maxTags: Int = 5): List<String> = withContext(Dispatchers.Default) {
        try {
            val suggestedTags = mutableListOf<String>()

            // Добавляем тип документа как тег
            suggestedTags.add(documentType)

            // Извлекаем даты
            val date = DocumentClassifier.extractDate(text)
            if (date != null) {
                val yearPattern = Regex("\\d{4}")
                val yearMatch = yearPattern.find(date)
                if (yearMatch != null) {
                    suggestedTags.add(yearMatch.value)
                }
            }

            // Извлекаем названия компаний
            val companyName = DocumentClassifier.extractCompanyName(text)
            if (companyName != null) {
                suggestedTags.add(companyName)
            }

            // Добавляем ключевые слова как теги
            val keywords = extractKeywords(text, maxTags - suggestedTags.size)
            val additionalTags = keywords
                .split(", ")
                .filter { it.isNotBlank() }
                .take(maxTags - suggestedTags.size)

            suggestedTags.addAll(additionalTags)

            // Возвращаем только уникальные теги
            return@withContext suggestedTags.distinct().take(maxTags)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при формировании тегов локально")

            // В случае ошибки, возвращаем только тип документа
            return@withContext listOf(documentType)
        }
    }

    /**
     * Генерирует краткое содержание документа
     */
    suspend fun generateSummary(text: String, maxLength: Int = 200): String = withContext(Dispatchers.Default) {
        try {
            // Если текст короткий, возвращаем его целиком
            if (text.length <= maxLength) {
                return@withContext text
            }

            // Находим несколько первых предложений
            val sentences = text.split(Regex("[.!?]\\s"))
                .filter { it.isNotBlank() }

            // Строим краткое содержание из первых предложений
            val summary = StringBuilder()
            var currentLength = 0

            for (sentence in sentences) {
                val sentenceWithPunctuation = "$sentence. "
                if (currentLength + sentenceWithPunctuation.length > maxLength) {
                    break
                }

                summary.append(sentenceWithPunctuation)
                currentLength += sentenceWithPunctuation.length
            }

            return@withContext summary.toString().trim()
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при генерации краткого содержания")

            // В случае ошибки, возвращаем начало текста
            return@withContext text.take(maxLength).let {
                if (it.length < text.length) "$it..." else it
            }
        }
    }
}
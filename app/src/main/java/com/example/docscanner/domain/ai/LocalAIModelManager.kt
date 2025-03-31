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
            DocumentClassifier.classifyDocument(text)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при классификации документа локально")

            // Простой запасной алгоритм
            val lowerText = text.lowercase(Locale.getDefault())
            when {
                lowerText.contains("счет") || lowerText.contains("invoice") ||
                        lowerText.contains("оплат") || lowerText.contains("плат") -> "invoice"
                lowerText.contains("договор") || lowerText.contains("контракт") ||
                        lowerText.contains("соглашение") -> "contract"
                lowerText.contains("акт") || lowerText.contains("выполненных работ") -> "act"
                lowerText.contains("чек") || lowerText.contains("receipt") ||
                        lowerText.contains("кассовый") -> "receipt"
                lowerText.contains("накладная") || lowerText.contains("waybill") ||
                        lowerText.contains("поставка") -> "waybill"
                lowerText.contains("письмо") || lowerText.contains("обращение") ||
                        lowerText.contains("уведомление") -> "letter"
                else -> "document"
            }
        }
    }

    /**
     * Извлекает ключевые слова из текста
     */
    suspend fun extractKeywords(text: String, maxKeywords: Int = 10): String = withContext(Dispatchers.Default) {
        try {
            // Используем встроенное извлечение ключевых слов
            DocumentClassifier.extractKeywords(text)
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

            topKeywords.joinToString(", ")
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
            suggestedTags.distinct().take(maxTags)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при формировании тегов локально")

            // В случае ошибки, возвращаем только тип документа
            listOf(documentType)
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

            summary.toString().trim()
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при генерации краткого содержания")

            // В случае ошибки, возвращаем начало текста
            text.take(maxLength).let {
                if (it.length < text.length) "$it..." else it
            }
        }
    }

    /**
     * Проверяет, есть ли в тексте чувствительная информация (ИНН, паспорт и т.д.)
     */
    suspend fun containsSensitiveInfo(text: String): Boolean = withContext(Dispatchers.Default) {
        try {
            val innPattern = Regex("\\b\\d{10}\\b|\\b\\d{12}\\b") // ИНН физлиц и организаций
            val passportPattern = Regex("\\b\\d{4}\\s*\\d{6}\\b") // Паспорт РФ: серия и номер
            val phonePattern = Regex("\\b(?:\\+7|8)[\\s-]?\\(?\\d{3}\\)?[\\s-]?\\d{3}[\\s-]?\\d{2}[\\s-]?\\d{2}\\b") // Телефон

            innPattern.containsMatchIn(text) ||
                    passportPattern.containsMatchIn(text) ||
                    phonePattern.containsMatchIn(text)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при проверке чувствительной информации")
            false
        }
    }

    /**
     * Маскирует чувствительную информацию в тексте
     */
    suspend fun maskSensitiveInfo(text: String): String = withContext(Dispatchers.Default) {
        try {
            var maskedText = text

            // Маскируем ИНН
            val innPattern = Regex("\\b(\\d{10})\\b|\\b(\\d{12})\\b")
            maskedText = innPattern.replace(maskedText) { matchResult ->
                val inn = matchResult.value
                val firstDigits = inn.take(4)
                val lastDigits = inn.takeLast(1)
                "$firstDigits${"*".repeat(inn.length - 5)}$lastDigits"
            }

            // Маскируем паспорт
            val passportPattern = Regex("\\b(\\d{4})\\s*(\\d{6})\\b")
            maskedText = passportPattern.replace(maskedText) { matchResult ->
                val (series, number) = matchResult.destructured
                "$series ******"
            }

            // Маскируем телефон
            val phonePattern = Regex("\\b((?:\\+7|8)[\\s-]?\\(?\\d{3}\\)?[\\s-]?)(\\d{3})[\\s-]?(\\d{2})[\\s-]?(\\d{2})\\b")
            maskedText = phonePattern.replace(maskedText) { matchResult ->
                val (prefix, middle, lastFour1, lastFour2) = matchResult.destructured
                "$prefix***-**$lastFour2"
            }

            maskedText
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при маскировании чувствительной информации")
            text
        }
    }
}
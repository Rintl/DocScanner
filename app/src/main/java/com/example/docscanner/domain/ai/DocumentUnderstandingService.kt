package com.example.docscanner.domain.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Сервис для анализа и понимания документов с использованием AI
 */
@Singleton
class DocumentUnderstandingService @Inject constructor(
    private val context: Context,
    private val localAIModelManager: LocalAIModelManager
) {
    companion object {
        private const val MAX_TEXT_LENGTH = 5000 // Максимальная длина текста для обработки

        // Режимы работы сервиса
        private const val MODE_LOCAL_ONLY = "local_only"     // Только локальные модели
    }

    // Текущий режим работы сервиса - только локальные модели
    private val serviceMode = MODE_LOCAL_ONLY

    /**
     * Классификация типа документа
     */
    suspend fun classifyDocument(text: String): String = withContext(Dispatchers.IO) {
        val truncatedText = text.take(MAX_TEXT_LENGTH)

        try {
            // В данной реализации используем только локальные модели
            classifyDocumentLocal(truncatedText)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при классификации документа")
            "document" // Тип по умолчанию
        }
    }

    /**
     * Классификация документа локально
     */
    private suspend fun classifyDocumentLocal(text: String): String {
        return localAIModelManager.classifyDocumentType(text)
    }

    /**
     * Извлечение ключевых слов из текста
     */
    suspend fun extractKeywords(text: String, documentType: String): String = withContext(Dispatchers.IO) {
        val truncatedText = text.take(MAX_TEXT_LENGTH)

        try {
            extractKeywordsLocal(truncatedText)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при извлечении ключевых слов")
            // В случае ошибки возвращаем пустую строку
            ""
        }
    }

    /**
     * Локальное извлечение ключевых слов
     */
    private suspend fun extractKeywordsLocal(text: String): String {
        return localAIModelManager.extractKeywords(text)
    }

    /**
     * Предложить теги для документа
     */
    suspend fun suggestTags(text: String, documentType: String): List<String> = withContext(Dispatchers.IO) {
        try {
            suggestTagsLocal(text, documentType)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при генерации тегов")
            listOf(documentType) // Базовый тег как запасной вариант
        }
    }

    /**
     * Локальное предложение тегов
     */
    private suspend fun suggestTagsLocal(text: String, documentType: String): List<String> {
        return localAIModelManager.suggestTags(text, documentType)
    }

    /**
     * Генерация краткого содержания документа
     */
    suspend fun generateSummary(text: String, documentType: String): String = withContext(Dispatchers.IO) {
        try {
            // Если текст слишком короткий, возвращаем его как есть
            if (text.length < 200) return@withContext text

            generateSummaryLocal(text)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при генерации краткого содержания")
            // Возвращаем первый абзац как запасной вариант
            text.split("\n\n").firstOrNull()?.take(200) ?: text.take(200)
        }
    }

    /**
     * Локальная генерация краткого содержания
     */
    private suspend fun generateSummaryLocal(text: String): String {
        return localAIModelManager.generateSummary(text)
    }

    /**
     * Анализ тональности документа (положительная, отрицательная, нейтральная)
     */
    suspend fun analyzeSentiment(text: String): SentimentResult = withContext(Dispatchers.IO) {
        try {
            val truncatedText = text.take(MAX_TEXT_LENGTH)
            val sentiment = extractSentimentLocal(truncatedText)
            SentimentResult(sentiment, 0.7f) // Фиксированная уверенность, т.к. это простая реализация
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при анализе тональности")
            SentimentResult(Sentiment.NEUTRAL, 0.5f)
        }
    }

    /**
     * Локальный анализ тональности
     */
    private fun extractSentimentLocal(text: String): Sentiment {
        // Очень упрощенный анализ тональности на основе ключевых слов
        val lowerText = text.lowercase()

        // Список позитивных слов
        val positiveWords = listOf(
            "успешно", "положительно", "согласен", "одобрено", "благодарим",
            "принято", "подтверждаем", "удовлетворительно", "завершено", "выполнено"
        )

        // Список негативных слов
        val negativeWords = listOf(
            "отказ", "отклонено", "ошибка", "задолженность", "просрочено",
            "отрицательно", "претензия", "нарушение", "неудовлетворительно", "штраф"
        )

        // Подсчет позитивных и негативных слов
        var positiveCount = 0
        var negativeCount = 0

        for (word in positiveWords) {
            positiveCount += countWordOccurrences(lowerText, word)
        }

        for (word in negativeWords) {
            negativeCount += countWordOccurrences(lowerText, word)
        }

        // Определение тональности
        return when {
            positiveCount > negativeCount * 2 -> Sentiment.POSITIVE
            negativeCount > positiveCount * 2 -> Sentiment.NEGATIVE
            else -> Sentiment.NEUTRAL
        }
    }

    /**
     * Подсчет вхождений слова в текст
     */
    private fun countWordOccurrences(text: String, word: String): Int {
        val regex = Regex("\\b$word\\b")
        return regex.findAll(text).count()
    }

    /**
     * Анализ защищенных данных в документе (PII)
     */
    suspend fun detectSensitiveData(text: String): List<SensitiveDataResult> = withContext(Dispatchers.IO) {
        try {
            detectSensitiveDataLocal(text)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при обнаружении чувствительной информации")
            emptyList()
        }
    }

    /**
     * Локальное обнаружение чувствительной информации
     */
    private fun detectSensitiveDataLocal(text: String): List<SensitiveDataResult> {
        val results = mutableListOf<SensitiveDataResult>()

        // Паттерны для различных типов чувствительной информации
        val patterns = mapOf(
            SensitiveDataType.INN to Regex("\\b\\d{10}\\b|\\b\\d{12}\\b"), // ИНН физлиц и организаций
            SensitiveDataType.PASSPORT to Regex("\\b\\d{4}\\s*\\d{6}\\b"), // Паспорт РФ: серия и номер
            SensitiveDataType.PHONE to Regex("\\b(?:\\+7|8)[\\s-]?\\(?\\d{3}\\)?[\\s-]?\\d{3}[\\s-]?\\d{2}[\\s-]?\\d{2}\\b"), // Телефон
            SensitiveDataType.EMAIL to Regex("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b"), // Email
            SensitiveDataType.CREDIT_CARD to Regex("\\b(?:\\d{4}[\\s-]?){4}\\b") // Номер кредитной карты
        )

        // Поиск совпадений
        for ((type, regex) in patterns) {
            val matches = regex.findAll(text)
            matches.forEach { match ->
                results.add(
                    SensitiveDataResult(
                        type = type,
                        value = match.value,
                        start = match.range.first,
                        end = match.range.last + 1
                    )
                )
            }
        }

        return results
    }
}

/**
 * Типы тональностей документа
 */
enum class Sentiment {
    POSITIVE,
    NEGATIVE,
    NEUTRAL
}

/**
 * Результат анализа тональности
 */
data class SentimentResult(
    val sentiment: Sentiment,
    val confidence: Float
)

/**
 * Типы чувствительной информации
 */
enum class SensitiveDataType {
    INN,
    PASSPORT,
    PHONE,
    EMAIL,
    CREDIT_CARD
}

/**
 * Результат обнаружения чувствительной информации
 */
data class SensitiveDataResult(
    val type: SensitiveDataType,
    val value: String,
    val start: Int,
    val end: Int
)
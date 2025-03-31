package com.example.docscanner.domain.ai

import android.content.Context
import com.example.docscanner.BuildConfig
import com.example.docscanner.delete.converter.EnterpriseAuthManager
import com.example.docscanner.network.ApiService
import com.example.docscanner.network.models.DocumentAnalysisRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Сервис для понимания документов с использованием внешнего API или локальных моделей
 */
@Singleton
class DocumentUnderstandingService @Inject constructor(
    private val context: Context,
    private val apiService: ApiService,
    private val authManager: EnterpriseAuthManager,
    private val localAIModelManager: LocalAIModelManager
) {
    companion object {
        private const val MAX_TEXT_LENGTH = 5000 // Максимальная длина текста для API
        private const val API_TIMEOUT_MS = 30000L // Таймаут API запроса

        // Режимы работы сервиса
        private const val MODE_API_ONLY = "api_only"         // Только API
        private const val MODE_LOCAL_ONLY = "local_only"     // Только локальные модели
        private const val MODE_HYBRID = "hybrid"             // Гибридный режим
        private const val MODE_API_FALLBACK = "api_fallback" // API с локальным запасным вариантом
    }

    // Текущий режим работы сервиса
    private val serviceMode = BuildConfig.AI_SERVICE_MODE ?: MODE_API_FALLBACK

    /**
     * Классификация типа документа
     */
    suspend fun classifyDocument(text: String): String = withContext(Dispatchers.IO) {
        val truncatedText = text.take(MAX_TEXT_LENGTH)

        try {
            when (serviceMode) {
                MODE_API_ONLY -> classifyDocumentApi(truncatedText)
                MODE_LOCAL_ONLY -> classifyDocumentLocal(truncatedText)
                MODE_HYBRID -> {
                    // В гибридном режиме используем и API, и локальные модели и объединяем результаты
                    val apiResult = try {
                        classifyDocumentApi(truncatedText)
                    } catch (e: Exception) {
                        null
                    }

                    val localResult = classifyDocumentLocal(truncatedText)

                    // Если API вернул результат, используем его, иначе локальный
                    apiResult ?: localResult
                }
                else -> { // MODE_API_FALLBACK
                    try {
                        classifyDocumentApi(truncatedText)
                    } catch (e: Exception) {
                        Timber.e(e, "Ошибка классификации через API, используем локальную модель")
                        classifyDocumentLocal(truncatedText)
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при классификации документа")
            "document" // Тип по умолчанию
        }
    }

    /**
     * Классификация документа через API
     */
    private suspend fun classifyDocumentApi(text: String): String {
        val request = DocumentAnalysisRequest(
            text = text,
            language = "ru",
            operation = "classify"
        )

        val token = authManager.getAuthToken()
        val response = if (token != null) {
            apiService.analyzeDocument("Bearer $token", request)
        } else {
            apiService.analyzeDocument(request)
        }

        return if (response.isSuccessful && response.body() != null) {
            response.body()!!.documentType
        } else {
            throw HttpException(response)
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
            when (serviceMode) {
                MODE_API_ONLY -> extractKeywordsApi(truncatedText, documentType)
                MODE_LOCAL_ONLY -> extractKeywordsLocal(truncatedText)
                MODE_HYBRID -> {
                    val apiResult = try {
                        extractKeywordsApi(truncatedText, documentType)
                    } catch (e: Exception) {
                        null
                    }

                    val localResult = extractKeywordsLocal(truncatedText)

                    // Объединяем результаты, если оба доступны
                    if (apiResult != null) {
                        val combined = (apiResult.split(", ") + localResult.split(", "))
                            .distinct()
                            .take(15)
                            .joinToString(", ")
                        combined
                    } else {
                        localResult
                    }
                }
                else -> { // MODE_API_FALLBACK
                    try {
                        extractKeywordsApi(truncatedText, documentType)
                    } catch (e: Exception) {
                        Timber.e(e, "Ошибка извлечения ключевых слов через API, используем локальную модель")
                        extractKeywordsLocal(truncatedText)
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при извлечении ключевых слов")
            extractKeywordsLocal(truncatedText) // Запасной вариант
        }
    }

    /**
     * Извлечение ключевых слов через API
     */
    private suspend fun extractKeywordsApi(text: String, documentType: String): String {
        val request = DocumentAnalysisRequest(
            text = text,
            language = "ru",
            operation = "extract_keywords",
            documentType = documentType
        )

        val token = authManager.getAuthToken()
        val response = if (token != null) {
            apiService.analyzeDocument("Bearer $token", request)
        } else {
            apiService.analyzeDocument(request)
        }

        return if (response.isSuccessful && response.body() != null) {
            response.body()!!.keywords
        } else {
            throw HttpException(response)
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
        val truncatedText = text.take(MAX_TEXT_LENGTH)

        try {
            when (serviceMode) {
                MODE_API_ONLY -> suggestTagsApi(truncatedText, documentType)
                MODE_LOCAL_ONLY -> suggestTagsLocal(truncatedText, documentType)
                MODE_HYBRID -> {
                    val apiResult = try {
                        suggestTagsApi(truncatedText, documentType)
                    } catch (e: Exception) {
                        null
                    }

                    val localResult = suggestTagsLocal(truncatedText, documentType)

                    // Объединяем и ограничиваем количество тегов
                    (apiResult ?: emptyList()) + localResult
                }
                else -> { // MODE_API_FALLBACK
                    try {
                        suggestTagsApi(truncatedText, documentType)
                    } catch (e: Exception) {
                        Timber.e(e, "Ошибка предложения тегов через API, используем локальную модель")
                        suggestTagsLocal(truncatedText, documentType)
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при генерации тегов")
            listOf(documentType) // Базовый тег как запасной вариант
        }
    }

    /**
     * Предложение тегов через API
     */
    private suspend fun suggestTagsApi(text: String, documentType: String): List<String> {
        val request = DocumentAnalysisRequest(
            text = text,
            language = "ru",
            operation = "suggest_tags",
            documentType = documentType
        )

        val token = authManager.getAuthToken()
        val response = if (token != null) {
            apiService.analyzeDocument("Bearer $token", request)
        } else {
            apiService.analyzeDocument(request)
        }

        return if (response.isSuccessful && response.body() != null) {
            response.body()!!.tags
        } else {
            throw HttpException(response)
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
        val truncatedText = text.take(MAX_TEXT_LENGTH)

        try {
            when (serviceMode) {
                MODE_API_ONLY -> generateSummaryApi(truncatedText, documentType)
                MODE_LOCAL_ONLY -> generateSummaryLocal(truncatedText)
                MODE_HYBRID, MODE_API_FALLBACK -> {
                    try {
                        generateSummaryApi(truncatedText, documentType)
                    } catch (e: Exception) {
                        Timber.e(e, "Ошибка генерации краткого содержания через API, используем локальную модель")
                        generateSummaryLocal(truncatedText)
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при генерации краткого содержания")
            // Возвращаем первый абзац как запасной вариант
            text.split("\n\n").firstOrNull() ?: text.take(200)
        }
    }

    /**
     * Генерация краткого содержания через API
     */
    private suspend fun generateSummaryApi(text: String, documentType: String): String {
        val request = DocumentAnalysisRequest(
            text = text,
            language = "ru",
            operation = "summarize",
            documentType = documentType
        )

        val token = authManager.getAuthToken()
        val response = if (token != null) {
            apiService.analyzeDocument("Bearer $token", request)
        } else {
            apiService.analyzeDocument(request)
        }

        return if (response.isSuccessful && response.body() != null) {
            response.body()!!.summary
        } else {
            throw HttpException(response)
        }
    }

    /**
     * Локальная генерация краткого содержания
     */
    private suspend fun generateSummaryLocal(text: String): String {
        return localAIModelManager.generateSummary(text)
    }
}
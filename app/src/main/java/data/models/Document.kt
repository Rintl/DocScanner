package com.example.docscanner.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Модель данных документа для представления в UI
 */
@Parcelize
data class Document(
    val id: Long = 0,
    val title: String,
    val category: String,
    val textContent: String = "",
    val imagePath: String,
    val date: String,
    val dateModified: String,
    val keywords: String = "",
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    val categoryColor: String = "#607D8B",
    val tags: List<String> = emptyList(),
    val ocrConfidence: Float = 0f,
    val fileSize: Long = 0
) : Parcelable {

    /**
     * Получает размер файла в человекочитаемом формате
     */
    fun getFormattedFileSize(): String {
        return when {
            fileSize < 1024 -> "$fileSize B"
            fileSize < 1024 * 1024 -> "${fileSize / 1024} KB"
            else -> String.format("%.2f MB", fileSize.toFloat() / (1024 * 1024))
        }
    }

    /**
     * Получает короткий фрагмент текста для предпросмотра
     */
    fun getTextPreview(maxLength: Int = 100): String {
        return if (textContent.length > maxLength) {
            textContent.take(maxLength) + "..."
        } else {
            textContent
        }
    }

    /**
     * Проверяет, является ли документ пустым (без текста)
     */
    fun isEmpty(): Boolean {
        return textContent.isBlank()
    }

    /**
     * Проверяет, имеет ли документ высокое качество OCR
     */
    fun hasHighQualityOcr(): Boolean {
        return ocrConfidence > 0.8f
    }

    /**
     * Проверяет, содержит ли документ указанный текст
     */
    fun containsText(query: String): Boolean {
        if (query.isBlank()) return true

        val lowerQuery = query.lowercase()
        return title.lowercase().contains(lowerQuery) ||
                textContent.lowercase().contains(lowerQuery) ||
                keywords.lowercase().contains(lowerQuery) ||
                tags.any { it.lowercase().contains(lowerQuery) }
    }

    companion object {
        /**
         * Создает пустой документ
         */
        fun createEmpty(): Document {
            return Document(
                id = 0,
                title = "",
                category = "Документ",
                textContent = "",
                imagePath = "",
                date = "",
                dateModified = "",
                keywords = "",
                isFavorite = false,
                isArchived = false
            )
        }
    }
}
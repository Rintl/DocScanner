package com.example.docscanner.ui.model

import com.example.docscanner.data.model.Category
import com.example.docscanner.data.model.Document
import com.example.docscanner.data.model.Tag

/**
 * Общий класс для состояния UI с загрузкой, ошибкой и данными
 */
sealed class UiState<out T> {
    object Loading : UiState<Nothing>()
    data class Error(val message: String) : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()

    /**
     * Получить данные из состояния или null, если состояние не Success
     */
    fun getDataOrNull(): T? {
        return when (this) {
            is Success -> data
            else -> null
        }
    }

    /**
     * Проверить, является ли состояние успешным
     */
    fun isSuccess(): Boolean = this is Success

    /**
     * Проверить, находится ли состояние в процессе загрузки
     */
    fun isLoading(): Boolean = this is Loading

    /**
     * Проверить, произошла ли ошибка
     */
    fun isError(): Boolean = this is Error

    /**
     * Получить сообщение об ошибке или пустую строку
     */
    fun getErrorMessage(): String {
        return when (this) {
            is Error -> message
            else -> ""
        }
    }

    /**
     * Преобразовать одно состояние в другое с помощью функции трансформации
     */
    fun <R> map(transform: (T) -> R): UiState<R> {
        return when (this) {
            is Loading -> Loading
            is Error -> Error(message)
            is Success -> Success(transform(data))
        }
    }
}

/**
 * Состояние списка документов
 */
data class DocumentListUiState(
    val documents: List<Document> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedCategoryId: Long? = null,
    val filterByFavorites: Boolean = false,
    val searchQuery: String = "",
    val sortOption: SortOption = SortOption.DATE_MODIFIED_DESC
) {
    /**
     * Проверяет, применены ли фильтры
     */
    fun hasActiveFilters(): Boolean {
        return selectedCategoryId != null || filterByFavorites || searchQuery.isNotBlank()
    }

    /**
     * Варианты сортировки документов
     */
    enum class SortOption {
        DATE_MODIFIED_DESC,
        DATE_MODIFIED_ASC,
        TITLE_ASC,
        TITLE_DESC,
        CATEGORY
    }
}

/**
 * Состояние списка категорий
 */
data class CategoryListUiState(
    val categories: List<Category> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * Состояние списка тегов
 */
data class TagListUiState(
    val tags: List<Tag> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedTags: List<Tag> = emptyList()
) {
    /**
     * Получить выбранные теги
     */
    fun getSelectedTagIds(): List<Long> {
        return selectedTags.map { it.id }
    }

    /**
     * Проверить, выбран ли тег
     */
    fun isTagSelected(tagId: Long): Boolean {
        return selectedTags.any { it.id == tagId }
    }
}

/**
 * Состояние детального просмотра документа
 */
data class DocumentDetailUiState(
    val document: Document? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isEditMode: Boolean = false
)

/**
 * Состояние редактирования документа
 */
data class DocumentEditUiState(
    val document: Document? = null,
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Long = 1,
    val availableTags: List<Tag> = emptyList(),
    val selectedTags: List<Tag> = emptyList(),
    val recognizedText: String = "",
    val isTextRecognitionInProgress: Boolean = false,
    val textRecognitionError: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null
)

/**
 * Состояние поиска документов
 */
data class SearchUiState(
    val query: String = "",
    val results: List<Document> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedCategoryId: Long? = null,
    val showFavoritesOnly: Boolean = false,
    val sortOption: DocumentListUiState.SortOption = DocumentListUiState.SortOption.DATE_MODIFIED_DESC,
    val expandedFilters: Boolean = false
)

/**
 * Состояние экрана настроек
 */
data class SettingsUiState(
    val darkModeEnabled: Boolean = false,
    val autoDetectDocumentEnabled: Boolean = true,
    val useFlashEnabled: Boolean = false,
    val highQualityScanEnabled: Boolean = true,
    val showGridEnabled: Boolean = true,
    val autoEnhanceImagesEnabled: Boolean = true,
    val defaultCategoryId: Long = 1,
    val categories: List<Category> = emptyList(),
    val ocrEnabled: Boolean = true,
    val autoSaveEnabled: Boolean = false,
    val askDocumentNameEnabled: Boolean = true,
    val appVersion: String = "1.0.0",
    val totalStorage: String = "0 MB",
    val documentCount: Int = 0,
    val isLoading: Boolean = false
)
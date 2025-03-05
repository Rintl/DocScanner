package com.example.docscanner.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.docscanner.data.model.Document
import com.example.docscanner.data.repository.CategoryRepository
import com.example.docscanner.data.repository.DocumentRepository
import com.example.docscanner.data.repository.PreferencesRepository
import com.example.docscanner.ui.model.DocumentListUiState
import com.example.docscanner.ui.model.SearchUiState
import com.example.docscanner.util.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * ViewModel для поиска документов
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val documentRepository: DocumentRepository,
    private val categoryRepository: CategoryRepository,
    private val preferencesRepository: PreferencesRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    // Состояние UI
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState

    init {
        loadRecentSearches()
    }

    /**
     * Загружает историю поисковых запросов
     */
    private fun loadRecentSearches() {
        viewModelScope.launch {
            val recentSearches = preferencesRepository.getRecentSearches()
            _uiState.update {
                it.copy(recentSearches = recentSearches)
            }
        }
    }

    /**
     * Выполняет поиск
     */
    fun search(query: String) {
        if (query.isBlank() && !hasActiveFilters()) {
            // Если запрос пустой и нет активных фильтров, очищаем результаты
            _uiState.update {
                it.copy(
                    query = query,
                    results = emptyList()
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                query = query,
                isLoading = true,
                error = null
            )
        }

        // Сохраняем поисковый запрос в истории (если он не пустой)
        if (query.isNotBlank()) {
            saveSearchQuery(query)
        }

        viewModelScope.launch {
            try {
                // Получаем параметры поиска из текущего состояния
                val categoryId = _uiState.value.selectedCategoryId
                val isFavoriteOnly = _uiState.value.showFavoritesOnly
                val sortOption = _uiState.value.sortOption

                // Преобразуем параметры сортировки
                val sortBy = when (sortOption) {
                    DocumentListUiState.SortOption.TITLE_ASC,
                    DocumentListUiState.SortOption.TITLE_DESC -> "title"
                    DocumentListUiState.SortOption.CATEGORY -> "category"
                    else -> "date_modified"
                }

                val sortDirection = when (sortOption) {
                    DocumentListUiState.SortOption.DATE_MODIFIED_ASC,
                    DocumentListUiState.SortOption.TITLE_ASC -> "ASC"
                    else -> "DESC"
                }

                // Выполняем расширенный поиск
                documentRepository.advancedSearchDocuments(
                    query = query,
                    categoryId = categoryId,
                    isFavoriteOnly = isFavoriteOnly,
                    fromDate = null,
                    toDate = null,
                    sortBy = sortBy,
                    sortDirection = sortDirection
                )
                    .combine(categoryRepository.getAllCategories()) { documents, categories ->
                        // Обогащаем документы информацией о категориях
                        documents.map { document ->
                            val category = categories.find { it.id == document.categoryId }
                            document.copy(
                                category = category?.name ?: "Документ",
                                categoryColor = category?.color ?: "#607D8B"
                            )
                        }
                    }
                    .flowOn(ioDispatcher)
                    .collect { documents ->
                        _uiState.update {
                            it.copy(
                                results = documents,
                                isLoading = false,
                                error = null
                            )
                        }
                    }
            } catch (e: Exception) {
                Timber.e(e, "Error searching documents")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Ошибка при поиске документов"
                    )
                }
            }
        }
    }

    /**
     * Сохраняет поисковый запрос в истории
     */
    private fun saveSearchQuery(query: String) {
        if (query.length < 2) return

        viewModelScope.launch {
            // Добавляем запрос в историю
            val currentSearches = _uiState.value.recentSearches.toMutableList()

            // Удаляем дубликаты
            currentSearches.remove(query)

            // Добавляем новый запрос в начало
            currentSearches.add(0, query)

            // Ограничиваем размер истории
            val limitedSearches = currentSearches.take(10)

            // Сохраняем в SharedPreferences
            preferencesRepository.setRecentSearches(limitedSearches)

            // Обновляем UI
            _uiState.update {
                it.copy(recentSearches = limitedSearches)
            }
        }
    }

    /**
     * Удаляет запрос из истории
     */
    fun removeSearchQuery(query: String) {
        viewModelScope.launch {
            val currentSearches = _uiState.value.recentSearches.toMutableList()
            currentSearches.remove(query)

            // Сохраняем обновленную историю
            preferencesRepository.setRecentSearches(currentSearches)

            // Обновляем UI
            _uiState.update {
                it.copy(recentSearches = currentSearches)
            }
        }
    }

    /**
     * Очищает историю поисков
     */
    fun clearSearchHistory() {
        viewModelScope.launch {
            preferencesRepository.setRecentSearches(emptyList())

            // Обновляем UI
            _uiState.update {
                it.copy(recentSearches = emptyList())
            }
        }
    }

    /**
     * Устанавливает фильтр по категории
     */
    fun setSelectedCategory(categoryId: Long?) {
        _uiState.update {
            it.copy(selectedCategoryId = categoryId)
        }

        // Перезапускаем поиск с новыми фильтрами
        search(_uiState.value.query)
    }

    /**
     * Устанавливает фильтр по избранным
     */
    fun setShowFavoritesOnly(showFavoritesOnly: Boolean) {
        _uiState.update {
            it.copy(showFavoritesOnly = showFavoritesOnly)
        }

        // Перезапускаем поиск с новыми фильтрами
        search(_uiState.value.query)
    }

    /**
     * Устанавливает порядок сортировки
     */
    fun setSortOption(sortOption: DocumentListUiState.SortOption) {
        _uiState.update {
            it.copy(sortOption = sortOption)
        }

        // Перезапускаем поиск с новыми фильтрами
        search(_uiState.value.query)
    }

    /**
     * Сбрасывает все фильтры
     */
    fun resetFilters() {
        _uiState.update {
            it.copy(
                selectedCategoryId = null,
                showFavoritesOnly = false,
                sortOption = DocumentListUiState.SortOption.DATE_MODIFIED_DESC
            )
        }

        // Перезапускаем поиск с новыми фильтрами
        search(_uiState.value.query)
    }

    /**
     * Переключает видимость панели фильтров
     */
    fun toggleFiltersExpanded() {
        _uiState.update {
            it.copy(expandedFilters = !it.expandedFilters)
        }
    }

    /**
     * Проверяет, есть ли активные фильтры
     */
    private fun hasActiveFilters(): Boolean {
        return _uiState.value.selectedCategoryId != null ||
                _uiState.value.showFavoritesOnly
    }

    /**
     * Переключает избранное для документа
     */
    fun toggleFavorite(documentId: Long) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val success = documentRepository.toggleFavorite(documentId)
                if (!success) {
                    Timber.e("Failed to toggle favorite for document $documentId")
                }

                // Обновляем результаты поиска
                search(_uiState.value.query)
            } catch (e: Exception) {
                Timber.e(e, "Error toggling favorite")
            }
        }
    }

    /**
     * Удаляет документ
     */
    fun deleteDocument(documentId: Long) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val success = documentRepository.deleteDocument(documentId)
                if (!success) {
                    Timber.e("Failed to delete document $documentId")
                }

                // Обновляем результаты поиска
                search(_uiState.value.query)
            } catch (e: Exception) {
                Timber.e(e, "Error deleting document")
            }
        }
    }

    /**
     * Обновляет заголовок документа
     */
    fun updateDocumentTitle(documentId: Long, newTitle: String) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val success = documentRepository.updateDocumentTitle(documentId, newTitle)
                if (!success) {
                    Timber.e("Failed to update title for document $documentId")
                }

                // Обновляем результаты поиска
                search(_uiState.value.query)
            } catch (e: Exception) {
                Timber.e(e, "Error updating document title")
            }
        }
    }
}
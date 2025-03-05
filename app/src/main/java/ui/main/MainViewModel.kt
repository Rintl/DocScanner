package com.example.docscanner.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.docscanner.data.model.Document
import com.example.docscanner.data.repository.CategoryRepository
import com.example.docscanner.data.repository.DocumentRepository
import com.example.docscanner.data.repository.PreferencesRepository
import com.example.docscanner.ui.model.DocumentListUiState
import com.example.docscanner.ui.model.DocumentListUiState.SortOption
import com.example.docscanner.util.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel для главного экрана приложения
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val documentRepository: DocumentRepository,
    private val categoryRepository: CategoryRepository,
    private val preferencesRepository: PreferencesRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    // Состояние данных
    private val _uiState = MutableStateFlow(DocumentListUiState())
    val uiState: StateFlow<DocumentListUiState> = _uiState

    // Тема приложения
    private val _darkMode = MutableStateFlow(false)
    val darkMode: StateFlow<Boolean> = _darkMode

    init {
        loadInitialData()
    }

    /**
     * Загрузка начальных данных
     */
    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                // Загружаем настройки темы
                _darkMode.value = preferencesRepository.getDarkMode()

                // Подписываемся на список документов с учетом сортировки и фильтров
                documentRepository.getAllDocuments()
                    .combine(categoryRepository.getAllCategories()) { documents, categories ->
                        // Соединяем документы с информацией о категориях
                        documents.map { document ->
                            val category = categories.find { it.id == document.categoryId }
                            document.copy(
                                category = category?.name ?: "Документ",
                                categoryColor = category?.color ?: "#607D8B"
                            )
                        }
                    }
                    .flowOn(ioDispatcher)
                    .catch { e ->
                        Timber.e(e, "Error loading documents")
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = e.message ?: "Ошибка загрузки документов"
                            )
                        }
                    }
                    .collect { documents ->
                        _uiState.update { currentState ->
                            val filteredDocuments = applyFilters(documents, currentState)
                            val sortedDocuments = applySorting(filteredDocuments, currentState.sortOption)

                            currentState.copy(
                                documents = sortedDocuments,
                                isLoading = false,
                                error = null
                            )
                        }
                    }
            } catch (e: Exception) {
                Timber.e(e, "Error in loadInitialData")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Ошибка загрузки данных"
                    )
                }
            }
        }
    }

    /**
     * Получение последних документов
     */
    fun loadRecentDocuments(limit: Int = 10) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                documentRepository.getRecentDocuments(limit)
                    .combine(categoryRepository.getAllCategories()) { documents, categories ->
                        documents.map { document ->
                            val category = categories.find { it.id == document.categoryId }
                            document.copy(
                                category = category?.name ?: "Документ",
                                categoryColor = category?.color ?: "#607D8B"
                            )
                        }
                    }
                    .flowOn(ioDispatcher)
                    .catch { e ->
                        Timber.e(e, "Error loading recent documents")
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = e.message ?: "Ошибка загрузки недавних документов"
                            )
                        }
                    }
                    .collect { documents ->
                        _uiState.update {
                            it.copy(
                                documents = documents,
                                isLoading = false,
                                error = null
                            )
                        }
                    }
            } catch (e: Exception) {
                Timber.e(e, "Error in loadRecentDocuments")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Ошибка загрузки недавних документов"
                    )
                }
            }
        }
    }

    /**
     * Получение избранных документов
     */
    fun loadFavoriteDocuments() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                documentRepository.getFavoriteDocuments()
                    .combine(categoryRepository.getAllCategories()) { documents, categories ->
                        documents.map { document ->
                            val category = categories.find { it.id == document.categoryId }
                            document.copy(
                                category = category?.name ?: "Документ",
                                categoryColor = category?.color ?: "#607D8B"
                            )
                        }
                    }
                    .flowOn(ioDispatcher)
                    .catch { e ->
                        Timber.e(e, "Error loading favorite documents")
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = e.message ?: "Ошибка загрузки избранных документов"
                            )
                        }
                    }
                    .collect { documents ->
                        _uiState.update {
                            it.copy(
                                documents = documents,
                                isLoading = false,
                                error = null
                            )
                        }
                    }
            } catch (e: Exception) {
                Timber.e(e, "Error in loadFavoriteDocuments")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Ошибка загрузки избранных документов"
                    )
                }
            }
        }
    }

    /**
     * Поиск документов
     */
    fun searchDocuments(query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, searchQuery = query) }

            try {
                if (query.isBlank()) {
                    // Если запрос пустой, возвращаемся к полному списку с учетом фильтров
                    loadInitialData()
                    return@launch
                }

                documentRepository.searchDocuments(query)
                    .combine(categoryRepository.getAllCategories()) { documents, categories ->
                        documents.map { document ->
                            val category = categories.find { it.id == document.categoryId }
                            document.copy(
                                category = category?.name ?: "Документ",
                                categoryColor = category?.color ?: "#607D8B"
                            )
                        }
                    }
                    .catch { e ->
                        Timber.e(e, "Error searching documents")
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = e.message ?: "Ошибка поиска документов"
                            )
                        }
                    }
                    .collect { documents ->
                        val filteredDocuments = applyFilters(documents, _uiState.value)
                        _uiState.update {
                            it.copy(
                                documents = filteredDocuments,
                                isLoading = false,
                                error = null
                            )
                        }
                    }
            } catch (e: Exception) {
                Timber.e(e, "Error in searchDocuments")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Ошибка поиска документов"
                    )
                }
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
        loadInitialData()
    }

    /**
     * Устанавливает фильтр по избранным
     */
    fun setFilterByFavorites(filterByFavorites: Boolean) {
        _uiState.update {
            it.copy(filterByFavorites = filterByFavorites)
        }
        loadInitialData()
    }

    /**
     * Устанавливает порядок сортировки
     */
    fun setSortOption(sortOption: SortOption) {
        _uiState.update {
            it.copy(sortOption = sortOption)
        }
        loadInitialData()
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
            } catch (e: Exception) {
                Timber.e(e, "Error updating document title")
            }
        }
    }

    /**
     * Переключает тему приложения
     */
    fun toggleDarkMode() {
        viewModelScope.launch {
            val newValue = !_darkMode.value
            _darkMode.value = newValue
            preferencesRepository.setDarkMode(newValue)
        }
    }

    /**
     * Применяет фильтры к списку документов
     */
    private fun applyFilters(documents: List<Document>, state: DocumentListUiState): List<Document> {
        var filteredDocuments = documents

        // Фильтр по категории
        if (state.selectedCategoryId != null) {
            filteredDocuments = filteredDocuments.filter { it.categoryId == state.selectedCategoryId }
        }

        // Фильтр по избранным
        if (state.filterByFavorites) {
            filteredDocuments = filteredDocuments.filter { it.isFavorite }
        }

        // Фильтр по поисковому запросу
        if (state.searchQuery.isNotBlank()) {
            filteredDocuments = filteredDocuments.filter { it.containsText(state.searchQuery) }
        }

        return filteredDocuments
    }

    /**
     * Применяет сортировку к списку документов
     */
    private fun applySorting(documents: List<Document>, sortOption: SortOption): List<Document> {
        return when (sortOption) {
            SortOption.DATE_MODIFIED_DESC -> documents.sortedByDescending { it.dateModified }
            SortOption.DATE_MODIFIED_ASC -> documents.sortedBy { it.dateModified }
            SortOption.TITLE_ASC -> documents.sortedBy { it.title.lowercase() }
            SortOption.TITLE_DESC -> documents.sortedByDescending { it.title.lowercase() }
            SortOption.CATEGORY -> documents.sortedBy { it.category.lowercase() }
        }
    }
}
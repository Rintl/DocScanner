package com.example.docscanner.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.docscanner.data.AppPreferences
import com.example.docscanner.data.models.DocumentUiModel
import com.example.docscanner.data.repositories.DocumentData
import com.example.docscanner.data.repositories.DocumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel для главного экрана приложения
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val documentRepository: DocumentRepository,
    private val appPreferences: AppPreferences
) : ViewModel() {

    // Настройки темы
    val darkMode = appPreferences.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // Состояние загрузки
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // Выбранная категория для фильтрации
    private val _selectedCategoryId = MutableStateFlow<Long?>(null)
    val selectedCategoryId: StateFlow<Long?> = _selectedCategoryId

    // Поиск
    private val _searchQuery = MutableStateFlow("")
    private val _sortBy = MutableStateFlow("date_modified")
    private val _searchResults = MutableStateFlow<List<DocumentUiModel>>(emptyList())
    val searchResults: StateFlow<List<DocumentUiModel>> = _searchResults

    // Документы
    val documents = documentRepository.getAllDocuments()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Комбинируем документы и категорию для фильтрации
    val filteredDocuments = combine(
        documents,
        _selectedCategoryId
    ) { docs, categoryId ->
        if (categoryId == null) {
            docs
        } else {
            docs.filter { it.category == categoryId.toString() }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Недавние документы
    val recentDocuments = documentRepository.getRecentDocuments(10)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Избранные документы
    val favoriteDocuments = documentRepository.getFavoriteDocuments()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    /**
     * Переключить темный режим
     */
    fun toggleDarkMode() {
        viewModelScope.launch {
            val currentValue = darkMode.value
            appPreferences.setDarkMode(!currentValue)
        }
    }

    /**
     * Установить выбранную категорию для фильтрации
     */
    fun setSelectedCategory(categoryId: Long?) {
        _selectedCategoryId.value = categoryId
    }

    /**
     * Поиск документов
     */
    fun searchDocuments(query: String, sortBy: String = "date_modified") {
        _searchQuery.value = query
        _sortBy.value = sortBy

        viewModelScope.launch {
            _isLoading.value = true
            try {
                val results = documentRepository.searchDocuments(query, sortBy)
                    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())
                _searchResults.value = results.value
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Переключить избранное состояние документа
     */
    fun toggleFavorite(documentId: Long) {
        viewModelScope.launch {
            documentRepository.toggleFavorite(documentId)
        }
    }

    /**
     * Удалить документ
     */
    fun deleteDocument(documentId: Long) {
        viewModelScope.launch {
            documentRepository.deleteDocument(documentId)
        }
    }

    /**
     * Обновить заголовок документа
     */
    fun updateDocumentTitle(documentId: Long, newTitle: String) {
        if (newTitle.isBlank()) return

        viewModelScope.launch {
            documentRepository.updateDocumentTitle(documentId, newTitle)
        }
    }

    /**
     * Архивировать документ
     */
    fun archiveDocument(documentId: Long) {
        viewModelScope.launch {
            documentRepository.archiveDocument(documentId)
        }
    }

    /**
     * Добавить новый документ
     */
    fun addDocument(document: DocumentData, onComplete: (Long) -> Unit) {
        viewModelScope.launch {
            val documentId = documentRepository.addDocument(document)
            onComplete(documentId)
        }
    }
}
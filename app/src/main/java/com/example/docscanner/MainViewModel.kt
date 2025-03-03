package com.example.docscanner.viewmodel

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.docscanner.data.AppPreferences
import com.example.docscanner.data.Category
import com.example.docscanner.data.DatabaseHelper
import com.example.docscanner.data.Document
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val dbHelper = DatabaseHelper(application)
    private val preferences = AppPreferences(application)

    // Настройки темы
    val darkMode = mutableStateOf(preferences.getDarkMode())

    // Документы
    private val _documents = MutableStateFlow<List<Document>>(emptyList())
    val documents: StateFlow<List<Document>> = _documents

    private val _recentDocuments = MutableStateFlow<List<Document>>(emptyList())
    val recentDocuments: StateFlow<List<Document>> = _recentDocuments

    private val _favoriteDocuments = MutableStateFlow<List<Document>>(emptyList())
    val favoriteDocuments: StateFlow<List<Document>> = _favoriteDocuments

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories

    // Состояние загрузки
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // Поиск
    private val _searchResults = MutableStateFlow<List<Document>>(emptyList())
    val searchResults: StateFlow<List<Document>> = _searchResults

    // Выбранная категория для фильтрации
    private val _selectedCategoryId = MutableStateFlow<Long?>(null)
    val selectedCategoryId: StateFlow<Long?> = _selectedCategoryId

    init {
        loadAllData()
    }

    fun loadAllData() {
        viewModelScope.launch {
            _isLoading.value = true

            withContext(Dispatchers.IO) {
                _documents.value = dbHelper.getAllDocuments()
                _recentDocuments.value = dbHelper.getRecentDocuments()
                _favoriteDocuments.value = dbHelper.getFavoriteDocuments()
                _categories.value = dbHelper.getAllCategories()
            }

            _isLoading.value = false
        }
    }

    fun toggleDarkMode() {
        darkMode.value = !darkMode.value
        preferences.setDarkMode(darkMode.value)
    }

    fun toggleFavorite(documentId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dbHelper.toggleFavorite(documentId)

            // Обновляем списки документов
            _documents.value = dbHelper.getAllDocuments()
            _favoriteDocuments.value = dbHelper.getFavoriteDocuments()
            _recentDocuments.value = dbHelper.getRecentDocuments()
        }
    }

    fun deleteDocument(documentId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dbHelper.deleteDocument(documentId)

            // Обновляем списки документов
            _documents.value = dbHelper.getAllDocuments()
            _favoriteDocuments.value = dbHelper.getFavoriteDocuments()
            _recentDocuments.value = dbHelper.getRecentDocuments()

            // Если есть результаты поиска, обновляем и их
            if (_searchResults.value.isNotEmpty()) {
                _searchResults.value = _searchResults.value.filter { it.id != documentId }
            }
        }
    }

    fun updateDocumentTitle(documentId: Long, newTitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dbHelper.updateDocumentTitle(documentId, newTitle)

            // Обновляем списки документов
            _documents.value = dbHelper.getAllDocuments()
            _favoriteDocuments.value = dbHelper.getFavoriteDocuments()
            _recentDocuments.value = dbHelper.getRecentDocuments()

            // Обновляем результаты поиска, если есть
            if (_searchResults.value.isNotEmpty()) {
                _searchResults.value = _searchResults.value.map {
                    if (it.id == documentId) it.copy(title = newTitle) else it
                }
            }
        }
    }

    fun archiveDocument(documentId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dbHelper.archiveDocument(documentId)

            // Обновляем списки документов
            _documents.value = dbHelper.getAllDocuments()
            _favoriteDocuments.value = dbHelper.getFavoriteDocuments()
            _recentDocuments.value = dbHelper.getRecentDocuments()

            // Обновляем результаты поиска, если есть
            if (_searchResults.value.isNotEmpty()) {
                _searchResults.value = _searchResults.value.filter { it.id != documentId }
            }
        }
    }

    fun searchDocuments(query: String, filterOptions: Map<String, Any> = emptyMap()) {
        if (query.length < 2 && filterOptions.isEmpty()) {
            _searchResults.value = emptyList()
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true

            val results = if (query.length >= 2) {
                dbHelper.searchDocuments(query, filterOptions)
            } else {
                // Если поисковый запрос короткий, применяем только фильтры к общему списку
                dbHelper.getAllDocuments().filter { doc ->
                    var matches = true

                    // Применяем фильтры
                    if (filterOptions.containsKey("categoryId")) {
                        val categoryId = filterOptions["categoryId"] as Long
                        matches = matches && doc.category == _categories.value.find { it.id == categoryId }?.name
                    }

                    if (filterOptions.containsKey("isFavorite") && filterOptions["isFavorite"] as Boolean) {
                        matches = matches && doc.isFavorite
                    }

                    matches
                }
            }

            _searchResults.value = results
            _isLoading.value = false
        }
    }

    fun setSelectedCategory(categoryId: Long?) {
        _selectedCategoryId.value = categoryId

        // Применяем фильтр категории
        if (categoryId != null) {
            val filterOptions = mapOf("categoryId" to categoryId)
            searchDocuments("", filterOptions)
        } else {
            // Если категория не выбрана, сбрасываем результаты поиска
            _searchResults.value = emptyList()
        }
    }

    fun getDefaultCategoryId(): Long {
        val defaultCategoryName = preferences.getDefaultCategory()
        return _categories.value.find { it.name == defaultCategoryName }?.id ?: 1L
    }

    fun addCategory(name: String, color: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dbHelper.addCategory(name, color)
            _categories.value = dbHelper.getAllCategories()
        }
    }

    fun updateCategory(id: Long, name: String, color: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dbHelper.updateCategory(id, name, color)
            _categories.value = dbHelper.getAllCategories()

            // Обновляем списки документов, чтобы отразить изменение категорий
            _documents.value = dbHelper.getAllDocuments()
            _favoriteDocuments.value = dbHelper.getFavoriteDocuments()
            _recentDocuments.value = dbHelper.getRecentDocuments()
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dbHelper.deleteCategory(id)
            _categories.value = dbHelper.getAllCategories()

            // Сбрасываем выбранную категорию, если она была удалена
            if (_selectedCategoryId.value == id) {
                _selectedCategoryId.value = null
            }

            // Обновляем списки документов
            _documents.value = dbHelper.getAllDocuments()
            _favoriteDocuments.value = dbHelper.getFavoriteDocuments()
            _recentDocuments.value = dbHelper.getRecentDocuments()
        }
    }
}
package com.example.docscanner.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.docscanner.data.daos.CategoryDao
import com.example.docscanner.data.entities.CategoryEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

/**
 * ViewModel для работы с категориями
 */
@HiltViewModel
class CategoryViewModel @Inject constructor(
    private val categoryDao: CategoryDao
) : ViewModel() {

    private val _categories = MutableStateFlow<List<CategoryEntity>>(emptyList())
    val categories: StateFlow<List<CategoryEntity>> = _categories

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    init {
        loadCategories()
    }

    /**
     * Загрузить список категорий
     */
    fun loadCategories() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                categoryDao.getAllCategories()
                    .catch { e ->
                        _error.value = e.message
                    }
                    .collectLatest {
                        _categories.value = it
                        _isLoading.value = false
                    }
            } catch (e: Exception) {
                _error.value = e.message
                _isLoading.value = false
            }
        }
    }

    /**
     * Добавить новую категорию
     */
    fun addCategory(name: String, color: String, onComplete: (Boolean) -> Unit) {
        if (name.isBlank()) {
            _error.value = "Название категории не может быть пустым"
            onComplete(false)
            return
        }

        viewModelScope.launch {
            try {
                val category = CategoryEntity(
                    name = name,
                    color = color
                )
                val id = categoryDao.insertCategory(category)
                onComplete(id > 0)
            } catch (e: Exception) {
                _error.value = e.message
                onComplete(false)
            }
        }
    }

    /**
     * Обновить существующую категорию
     */
    fun updateCategory(id: Long, name: String, color: String, onComplete: (Boolean) -> Unit) {
        if (name.isBlank()) {
            _error.value = "Название категории не может быть пустым"
            onComplete(false)
            return
        }

        viewModelScope.launch {
            try {
                val exists = categoryDao.categoryExists(id)
                if (!exists) {
                    throw IOException("Категория не найдена")
                }

                val result = categoryDao.updateCategoryById(id, name, color)
                onComplete(result > 0)
            } catch (e: Exception) {
                _error.value = e.message
                onComplete(false)
            }
        }
    }

    /**
     * Удалить категорию
     */
    fun deleteCategory(id: Long, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                // Не даем удалить стандартные категории (ID <= 5)
                if (id <= 5) {
                    throw IOException("Нельзя удалить стандартную категорию")
                }

                val result = categoryDao.deleteCategoryById(id)
                onComplete(result > 0)
            } catch (e: Exception) {
                _error.value = e.message
                onComplete(false)
            }
        }
    }

    /**
     * Сбросить ошибку
     */
    fun clearError() {
        _error.value = null
    }
}
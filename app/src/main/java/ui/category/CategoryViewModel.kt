package com.example.docscanner.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.docscanner.data.model.Category
import com.example.docscanner.data.repository.CategoryRepository
import com.example.docscanner.data.repository.DocumentRepository
import com.example.docscanner.data.repository.PreferencesRepository
import com.example.docscanner.ui.model.CategoryListUiState
import com.example.docscanner.util.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel для управления категориями документов
 */
@HiltViewModel
class CategoryViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val documentRepository: DocumentRepository,
    private val preferencesRepository: PreferencesRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    // Состояние UI
    private val _uiState = MutableStateFlow(CategoryListUiState())
    val uiState: StateFlow<CategoryListUiState> = _uiState

    // ID категории по умолчанию
    private val _defaultCategoryId = MutableStateFlow(1L)
    val defaultCategoryId: StateFlow<Long> = _defaultCategoryId

    init {
        loadCategories()
        loadDefaultCategoryId()
    }

    /**
     * Загружает список всех категорий
     */
    fun loadCategories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                // Получаем список категорий и их использование
                categoryRepository.getAllCategories()
                    .map { categories ->
                        // Для каждой категории получаем количество документов
                        categories.map { category ->
                            val documentCount = categoryRepository.getDocumentCountInCategory(category.id)
                            category.copy(documentCount = documentCount)
                        }
                    }
                    .collect { categories ->
                        _uiState.update {
                            it.copy(
                                categories = categories,
                                isLoading = false,
                                error = null
                            )
                        }
                    }
            } catch (e: Exception) {
                Timber.e(e, "Error loading categories")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Ошибка загрузки категорий"
                    )
                }
            }
        }
    }

    /**
     * Загружает ID категории по умолчанию
     */
    private fun loadDefaultCategoryId() {
        viewModelScope.launch {
            _defaultCategoryId.value = preferencesRepository.getDefaultCategory()
        }
    }

    /**
     * Добавляет новую категорию
     */
    fun addCategory(name: String, color: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (name.isBlank()) {
            onError("Название категории не может быть пустым")
            return
        }

        viewModelScope.launch(ioDispatcher) {
            try {
                val categoryId = categoryRepository.addCategory(name, color)

                if (categoryId > 0) {
                    // Перезагружаем список категорий
                    loadCategories()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onSuccess()
                    }
                } else {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onError("Категория с таким названием уже существует")
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Error adding category")
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onError(e.message ?: "Ошибка при добавлении категории")
                }
            }
        }
    }

    /**
     * Обновляет существующую категорию
     */
    fun updateCategory(id: Long, name: String, color: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (name.isBlank()) {
            onError("Название категории не может быть пустым")
            return
        }

        viewModelScope.launch(ioDispatcher) {
            try {
                val success = categoryRepository.updateCategory(id, name, color)

                if (success) {
                    // Перезагружаем список категорий
                    loadCategories()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onSuccess()
                    }
                } else {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onError("Не удалось обновить категорию")
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Error updating category")
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onError(e.message ?: "Ошибка при обновлении категории")
                }
            }
        }
    }

    /**
     * Удаляет категорию
     */
    fun deleteCategory(id: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        // Нельзя удалять системные категории
        val category = _uiState.value.categories.find { it.id == id }
        if (category == null || category.isSystem) {
            onError("Нельзя удалить системную категорию")
            return
        }

        viewModelScope.launch(ioDispatcher) {
            try {
                val success = categoryRepository.deleteCategory(id)

                if (success) {
                    // Перезагружаем список категорий
                    loadCategories()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onSuccess()
                    }
                } else {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onError("Не удалось удалить категорию")
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Error deleting category")
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onError(e.message ?: "Ошибка при удалении категории")
                }
            }
        }
    }

    /**
     * Устанавливает категорию по умолчанию
     */
    fun setDefaultCategory(categoryId: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                // Проверяем, существует ли категория
                val category = categoryRepository.getCategoryById(categoryId)
                if (category == null) {
                    onError("Категория не найдена")
                    return@launch
                }

                // Сохраняем ID категории по умолчанию
                preferencesRepository.setDefaultCategoryId(categoryId)
                _defaultCategoryId.value = categoryId

                onSuccess()
            } catch (e: Exception) {
                Timber.e(e, "Error setting default category")
                onError(e.message ?: "Ошибка при установке категории по умолчанию")
            }
        }
    }

    /**
     * Обновляет порядок категорий
     */
    fun updateCategoryPositions(idToPositionMap: Map<Long, Int>) {
        viewModelScope.launch(ioDispatcher) {
            try {
                categoryRepository.updateCategoryPositions(idToPositionMap)
                // Перезагружаем список категорий для обновления UI
                loadCategories()
            } catch (e: Exception) {
                Timber.e(e, "Error updating category positions")
            }
        }
    }

    /**
     * Получает категорию по ID
     */
    fun getCategoryById(id: Long): Category? {
        return _uiState.value.categories.find { it.id == id }
    }
}
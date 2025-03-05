package com.example.docscanner.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.docscanner.data.repository.CategoryRepository
import com.example.docscanner.data.repository.DocumentRepository
import com.example.docscanner.data.repository.TagRepository
import com.example.docscanner.ui.model.DocumentDetailUiState
import com.example.docscanner.util.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel для экрана детального просмотра документа
 */
@HiltViewModel
class DocumentDetailViewModel @Inject constructor(
    private val documentRepository: DocumentRepository,
    private val categoryRepository: CategoryRepository,
    private val tagRepository: TagRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // ID документа передается через аргументы навигации
    private val documentId: Long = requireNotNull(savedStateHandle["documentId"])

    // Состояние UI
    private val _uiState = MutableStateFlow(DocumentDetailUiState())
    val uiState: StateFlow<DocumentDetailUiState> = _uiState

    init {
        loadDocument()
    }

    /**
     * Загружает документ и его теги
     */
    fun loadDocument() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                withContext(ioDispatcher) {
                    val document = documentRepository.getDocumentById(documentId)

                    // Если документ найден, получаем его теги
                    if (document != null) {
                        tagRepository.getTagsForDocument(documentId).collect { tags ->
                            val tagNames = tags.map { it.name }

                            // Обновляем документ с полученными тегами
                            _uiState.update {
                                it.copy(
                                    document = document.copy(tags = tagNames),
                                    isLoading = false,
                                    error = null
                                )
                            }
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = "Документ не найден"
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Error loading document details")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Ошибка загрузки документа"
                    )
                }
            }
        }
    }

    /**
     * Переключает режим редактирования
     */
    fun toggleEditMode() {
        _uiState.update {
            it.copy(isEditMode = !it.isEditMode)
        }
    }

    /**
     * Переключает избранное для документа
     */
    fun toggleFavorite() {
        viewModelScope.launch(ioDispatcher) {
            try {
                val success = documentRepository.toggleFavorite(documentId)
                if (success) {
                    // Перезагружаем документ для обновления UI
                    loadDocument()
                } else {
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
    fun deleteDocument(onSuccess: () -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val success = documentRepository.deleteDocument(documentId)
                if (success) {
                    withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onSuccess()
                    }
                } else {
                    Timber.e("Failed to delete document $documentId")
                }
            } catch (e: Exception) {
                Timber.e(e, "Error deleting document")
            }
        }
    }

    /**
     * Архивирует/разархивирует документ
     */
    fun toggleArchive(onSuccess: () -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val success = documentRepository.toggleArchive(documentId)
                if (success) {
                    withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onSuccess()
                    }
                } else {
                    Timber.e("Failed to toggle archive for document $documentId")
                }
            } catch (e: Exception) {
                Timber.e(e, "Error toggling archive")
            }
        }
    }

    /**
     * Обновляет заголовок документа
     */
    fun updateTitle(newTitle: String) {
        if (newTitle.isBlank()) return

        viewModelScope.launch(ioDispatcher) {
            try {
                val success = documentRepository.updateDocumentTitle(documentId, newTitle)
                if (success) {
                    // Перезагружаем документ для обновления UI
                    loadDocument()
                } else {
                    Timber.e("Failed to update title for document $documentId")
                }
            } catch (e: Exception) {
                Timber.e(e, "Error updating document title")
            }
        }
    }
}
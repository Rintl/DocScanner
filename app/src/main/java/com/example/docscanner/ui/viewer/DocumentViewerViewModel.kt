package com.example.docscanner.ui.viewer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.docscanner.data.models.DocumentUiModel
import com.example.docscanner.data.repositories.DocumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/**
 * Состояние UI для экрана просмотра документа
 */
data class DocumentViewerUiState(
    val isLoading: Boolean = false,
    val document: DocumentUiModel? = null,
    val documentImage: Bitmap? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel для экрана просмотра документа
 */
@HiltViewModel
class DocumentViewerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val documentRepository: DocumentRepository
) : ViewModel() {

    private val documentId: Long = savedStateHandle["documentId"] ?: 0L

    private val _uiState = MutableStateFlow(DocumentViewerUiState(isLoading = true))
    val uiState: StateFlow<DocumentViewerUiState> = _uiState.asStateFlow()

    init {
        loadDocument(documentId)
    }

    /**
     * Загрузить данные документа
     */
    private fun loadDocument(id: Long) {
        if (id <= 0L) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Недействительный ID документа"
                )
            }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val document = documentRepository.getDocumentById(id)
                if (document == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Документ не найден"
                        )
                    }
                    return@launch
                }

                // Загружаем изображение
                val imagePath = document.imagePath
                val imageFile = File(imagePath)
                val bitmap = if (imageFile.exists()) {
                    BitmapFactory.decodeFile(imagePath)
                } else {
                    null
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        document = document,
                        documentImage = bitmap
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Ошибка загрузки документа: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    /**
     * Переключить избранное
     */
    fun toggleFavorite() {
        val documentId = uiState.value.document?.id ?: return

        viewModelScope.launch {
            try {
                documentRepository.toggleFavorite(documentId)

                // Обновляем состояние UI
                val currentDocument = _uiState.value.document
                if (currentDocument != null) {
                    _uiState.update {
                        it.copy(
                            document = currentDocument.copy(
                                isFavorite = !currentDocument.isFavorite
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        errorMessage = "Ошибка при изменении избранного: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    /**
     * Удалить документ
     */
    fun deleteDocument(onDeleted: () -> Unit) {
        val documentId = uiState.value.document?.id ?: return

        viewModelScope.launch {
            try {
                val result = documentRepository.deleteDocument(documentId)
                if (result) {
                    onDeleted()
                } else {
                    _uiState.update {
                        it.copy(
                            errorMessage = "Не удалось удалить документ"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        errorMessage = "Ошибка при удалении документа: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    /**
     * Очистить сообщение об ошибке
     */
    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
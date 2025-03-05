package com.example.docscanner.ui.scan

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.docscanner.data.model.Category
import com.example.docscanner.data.repository.CategoryRepository
import com.example.docscanner.data.repository.DocumentRepository
import com.example.docscanner.data.repository.PreferencesRepository
import com.example.docscanner.domain.DocumentClassifier
import com.example.docscanner.domain.OcrEngine
import com.example.docscanner.ui.model.DocumentEditUiState
import com.example.docscanner.util.FileUtils
import com.example.docscanner.util.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject

/**
 * ViewModel для экрана предпросмотра отсканированного изображения и распознавания текста
 */
@HiltViewModel
class ScannedImageViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val documentRepository: DocumentRepository,
    private val categoryRepository: CategoryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val ocrEngine: OcrEngine,
    private val documentClassifier: DocumentClassifier,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // URI изображения, переданный в аргументах
    private val imageUriString: String? = savedStateHandle["imageUri"]
    private val imageUri: Uri? = imageUriString?.let { Uri.parse(it) }

    // Состояние UI
    private val _uiState = MutableStateFlow(DocumentEditUiState())
    val uiState: StateFlow<DocumentEditUiState> = _uiState

    // Обработчик ошибок для корутин
    private val errorHandler = CoroutineExceptionHandler { _, throwable ->
        Timber.e(throwable, "Error in ScannedImageViewModel coroutine")
        _uiState.update {
            it.copy(
                isTextRecognitionInProgress = false,
                textRecognitionError = throwable.message ?: "Неизвестная ошибка"
            )
        }
    }

    init {
        loadCategories()
        if (preferencesRepository.getEnableOcr()) {
            processImage()
        }
    }

    /**
     * Загружает список категорий
     */
    private fun loadCategories() {
        viewModelScope.launch(errorHandler) {
            val categories = categoryRepository.getAllCategories().first()

            // Получаем категорию по умолчанию
            val defaultCategoryId = preferencesRepository.getDefaultCategory()

            _uiState.update {
                it.copy(
                    categories = categories,
                    selectedCategoryId = defaultCategoryId
                )
            }
        }
    }

    /**
     * Обрабатывает изображение и распознает текст
     */
    fun processImage() {
        if (imageUri == null) {
            _uiState.update {
                it.copy(textRecognitionError = "Изображение не найдено")
            }
            return
        }

        _uiState.update {
            it.copy(
                isTextRecognitionInProgress = true,
                textRecognitionError = null
            )
        }

        viewModelScope.launch(errorHandler + ioDispatcher) {
            try {
                // Распознаем текст
                val ocrResult = ocrEngine.recognizeText(context, imageUri)

                // Определяем категорию документа на основе распознанного текста
                val categoryName = documentClassifier.classifyDocument(ocrResult.text)
                val keywords = documentClassifier.extractKeywords(ocrResult.text)

                // Находим ID категории по имени
                val categoryId = _uiState.value.categories
                    .find { it.name == categoryName }?.id ?: 1L

                // Генерируем заголовок документа
                val title = generateTitle(ocrResult.text, categoryName)

                _uiState.update {
                    it.copy(
                        recognizedText = ocrResult.text,
                        selectedCategoryId = categoryId,
                        document = it.document?.copy(
                            title = title,
                            textContent = ocrResult.text,
                            keywords = keywords,
                            category = categoryName,
                            ocrConfidence = ocrResult.confidence
                        ),
                        isTextRecognitionInProgress = false
                    )
                }

                // Автосохранение, если включено
                if (preferencesRepository.getAutoSave()) {
                    saveDocument()
                }
            } catch (e: Exception) {
                Timber.e(e, "Error processing image")
                _uiState.update {
                    it.copy(
                        isTextRecognitionInProgress = false,
                        textRecognitionError = e.message ?: "Ошибка обработки изображения"
                    )
                }
            }
        }
    }

    /**
     * Генерирует заголовок документа на основе распознанного текста
     */
    private fun generateTitle(text: String, category: String): String {
        // Использовать первую строку или первые слова текста
        val firstLine = text.split("\n").firstOrNull()?.trim() ?: ""

        return when {
            firstLine.length > 5 -> {
                // Обрезать если слишком длинный
                if (firstLine.length > 30) "${firstLine.take(30)}..." else firstLine
            }
            else -> {
                // Если первая строка слишком короткая, использовать категорию и timestamp
                "$category ${System.currentTimeMillis()}"
            }
        }
    }

    /**
     * Обновляет выбранную категорию
     */
    fun updateCategory(categoryId: Long) {
        _uiState.update {
            it.copy(selectedCategoryId = categoryId)
        }
    }

    /**
     * Сохраняет документ в базу данных
     */
    fun saveDocument(onSuccess: () -> Unit = {}) {
        val currentState = _uiState.value
        val uri = imageUri ?: return

        _uiState.update {
            it.copy(
                isSaving = true,
                saveError = null
            )
        }

        viewModelScope.launch(errorHandler + ioDispatcher) {
            try {
                // Копируем файл в постоянное хранилище
                val permanentImagePath = saveImageToPermanentStorage(uri)

                if (permanentImagePath != null) {
                    // Получаем категорию
                    val categoryId = currentState.selectedCategoryId

                    // Сохраняем документ
                    val documentId = documentRepository.addDocument(
                        title = currentState.document?.title ?: "Новый документ",
                        categoryId = categoryId,
                        textContent = currentState.recognizedText,
                        imagePath = permanentImagePath,
                        keywords = currentState.document?.keywords ?: "",
                        ocrConfidence = currentState.document?.ocrConfidence ?: 0f
                    )

                    withContext(kotlinx.coroutines.Dispatchers.Main) {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                saveError = null
                            )
                        }
                        onSuccess()
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            saveError = "Ошибка сохранения изображения"
                        )
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Error saving document")
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveError = e.message ?: "Ошибка сохранения документа"
                    )
                }
            }
        }
    }

    /**
     * Копирует изображение в постоянное хранилище
     */
    private suspend fun saveImageToPermanentStorage(uri: Uri): String? {
        return withContext(ioDispatcher) {
            try {
                // Создаем директорию для хранения
                val storageDir = File(context.getExternalFilesDir(null), "Documents")
                if (!storageDir.exists()) {
                    storageDir.mkdirs()
                }

                // Создаем новый файл
                val fileName = "DOC_${System.currentTimeMillis()}.jpg"
                val destinationFile = File(storageDir, fileName)

                // Копируем файл
                FileUtils.copyUriToFile(context, uri, destinationFile)

                return@withContext destinationFile.absolutePath
            } catch (e: Exception) {
                Timber.e(e, "Error saving image to permanent storage")
                return@withContext null
            }
        }
    }

    /**
     * Обновляет заголовок документа
     */
    fun updateTitle(title: String) {
        _uiState.update {
            it.copy(
                document = it.document?.copy(title = title)
            )
        }
    }

    /**
     * Обновляет распознанный текст
     */
    fun updateRecognizedText(text: String) {
        _uiState.update {
            it.copy(
                recognizedText = text,
                document = it.document?.copy(textContent = text)
            )
        }
    }

    /**
     * Повторно запускает распознавание текста
     */
    fun retryTextRecognition() {
        processImage()
    }
}
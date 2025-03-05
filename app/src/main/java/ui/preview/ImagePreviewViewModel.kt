package com.example.docscanner.ui.preview

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.docscanner.data.AppPreferences
import com.example.docscanner.data.repositories.DocumentData
import com.example.docscanner.data.repositories.DocumentRepository
import com.example.docscanner.utils.Classifier
import com.example.docscanner.utils.OcrProcessor
import com.example.docscanner.utils.OcrResult
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/**
 * Состояние UI для экрана предпросмотра
 */
data class ImagePreviewUiState(
    val imageUri: Uri? = null,
    val bitmap: Bitmap? = null,
    val recognizedText: String = "",
    val title: String = "",
    val categoryId: Long = 1,
    val keywords: String = "",
    val isProcessing: Boolean = false,
    val errorMessage: String? = null
)

/**
 * ViewModel для экрана предпросмотра изображения
 */
@HiltViewModel
class ImagePreviewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val ocrProcessor: OcrProcessor,
    private val documentRepository: DocumentRepository,
    private val appPreferences: AppPreferences,
    @ApplicationContext private val context: Context
) : ViewModel() {

    companion object {
        private const val EXTRA_IMAGE_URI = "extra_image_uri"
    }

    private val _uiState = MutableStateFlow(ImagePreviewUiState(isProcessing = true))
    val uiState: StateFlow<ImagePreviewUiState> = _uiState.asStateFlow()

    init {
        // Получаем URI изображения из savedStateHandle
        val imageUriString = savedStateHandle.get<String>(EXTRA_IMAGE_URI)
        if (imageUriString != null) {
            val uri = Uri.parse(imageUriString)
            _uiState.update { it.copy(imageUri = uri) }
            loadImage(uri)
            processImage(uri)
        } else {
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    errorMessage = "Missing image URI"
                )
            }
        }
    }

    /**
     * Загрузить изображение для отображения
     */
    private fun loadImage(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()

                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(bitmap = bitmap) }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            errorMessage = "Error loading image: ${e.localizedMessage}",
                            isProcessing = false
                        )
                    }
                }
            }
        }
    }

    /**
     * Обработать изображение для распознавания текста
     */
    fun processImage() {
        val uri = _uiState.value.imageUri ?: return
        processImage(uri)
    }

    private fun processImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, errorMessage = null) }

            try {
                // Если OCR отключен в настройках, пропускаем распознавание
                if (!appPreferences.getEnableOcr()) {
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            recognizedText = ""
                        )
                    }
                    return@launch
                }

                when (val result = ocrProcessor.processImage(uri)) {
                    is OcrResult.Success -> {
                        val text = result.text
                        // Определяем категорию документа
                        val category = Classifier.classifyDocument(text)
                        val categoryId = getCategoryIdByName(category)

                        // Извлекаем ключевые слова
                        val keywords = Classifier.extractKeywords(text)

                        // Генерируем заголовок
                        val title = generateTitle(text, category)

                        _uiState.update {
                            it.copy(
                                isProcessing = false,
                                recognizedText = text,
                                title = title,
                                categoryId = categoryId,
                                keywords = keywords
                            )
                        }
                    }
                    is OcrResult.NoTextDetected -> {
                        _uiState.update {
                            it.copy(
                                isProcessing = false,
                                recognizedText = "",
                                title = "Document ${System.currentTimeMillis()}",
                                categoryId = 1,
                                keywords = ""
                            )
                        }
                    }
                    is OcrResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isProcessing = false,
                                errorMessage = "OCR error: ${result.exception.localizedMessage}"
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        errorMessage = "Error: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    /**
     * Сохранить документ
     */
    fun saveDocument(onComplete: (Boolean, Long) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }

            try {
                val currentState = _uiState.value
                val imageUri = currentState.imageUri ?: throw IOException("Missing image URI")

                // Сохраняем изображение в постоянное хранилище
                val permanentFilePath = saveToPermanentStorage(imageUri)
                    ?: throw IOException("Failed to save image")

                // Создаем объект с данными документа
                val documentData = DocumentData(
                    title = currentState.title.takeIf { it.isNotBlank() }
                        ?: "Document ${System.currentTimeMillis()}",
                    categoryId = currentState.categoryId,
                    textContent = currentState.recognizedText,
                    imagePath = permanentFilePath,
                    keywords = currentState.keywords
                )

                // Сохраняем в базу данных
                val documentId = documentRepository.addDocument(documentData)

                _uiState.update { it.copy(isProcessing = false) }
                onComplete(true, documentId)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        errorMessage = "Error saving document: ${e.localizedMessage}"
                    )
                }
                onComplete(false, -1)
            }
        }
    }

    /**
     * Получить ID категории по имени
     */
    private suspend fun getCategoryIdByName(categoryName: String): Long {
        // В реальном приложении здесь должен быть запрос в базу данных
        // Для простоты возвращаем фиксированные ID для стандартных категорий
        return when (categoryName) {
            "Счет" -> 2
            "Договор" -> 3
            "Письмо" -> 4
            "Чек" -> 5
            else -> 1 // "Документ" - категория по умолчанию
        }
    }

    /**
     * Сохранить изображение в постоянное хранилище
     */
    private suspend fun saveToPermanentStorage(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            // Создаем директорию для постоянного хранения, если она не существует
            val storageDir = File(context.getExternalFilesDir(null), "Documents")
            if (!storageDir.exists()) {
                storageDir.mkdirs()
            }

            // Создаем новый файл
            val sourceFile = File(uri.path ?: "")
            val fileName = "DOC_${System.currentTimeMillis()}.jpg"
            val destinationFile = File(storageDir, fileName)

            // Копируем файл
            val inputStream = context.contentResolver.openInputStream(uri)
            if (inputStream != null) {
                inputStream.use { input ->
                    destinationFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                return@withContext destinationFile.absolutePath
            }
            return@withContext null
        } catch (e: IOException) {
            return@withContext null
        }
    }

    /**
     * Генерировать заголовок документа
     */
    private fun generateTitle(text: String, category: String): String {
        // Используем первую строку или первые несколько слов
        val firstLine = text.split("\n").firstOrNull()?.trim() ?: ""

        return if (firstLine.length > 5) {
            // Обрезаем, если слишком длинный
            if (firstLine.length > 30) {
                firstLine.take(30) + "..."
            } else {
                firstLine
            }
        } else {
            // Если первая строка слишком короткая/пустая, используем категорию и временную метку
            val timeStamp = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
            "$category $timeStamp"
        }
    }

    /**
     * Обновить заголовок
     */
    fun updateTitle(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    /**
     * Обновить категорию
     */
    fun updateCategory(categoryId: Long) {
        _uiState.update { it.copy(categoryId = categoryId) }
    }

    /**
     * Обновить ключевые слова
     */
    fun updateKeywords(keywords: String) {
        _uiState.update { it.copy(keywords = keywords) }
    }

    /**
     * Очистить ошибку
     */
    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
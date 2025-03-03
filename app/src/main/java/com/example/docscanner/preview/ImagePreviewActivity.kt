package com.example.docscanner.ui.preview

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.docscanner.data.DatabaseHelper
import com.example.docscanner.databinding.ActivityImagePreviewBinding
import com.example.docscanner.ui.edit.DocumentEditActivity
import com.example.docscanner.utils.Classifier
import com.example.docscanner.utils.OcrProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

class ImagePreviewActivity : AppCompatActivity() {
    private lateinit var binding: ActivityImagePreviewBinding
    private lateinit var imageUri: Uri
    private var recognizedText: String = ""
    private var isProcessing: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityImagePreviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Получаем URI изображения
        val uriString = intent.getStringExtra(EXTRA_IMAGE_URI)
        if (uriString == null) {
            Toast.makeText(this, "Ошибка загрузки изображения", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        imageUri = Uri.parse(uriString)

        // Загружаем изображение
        try {
            val inputStream = contentResolver.openInputStream(imageUri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            binding.imageView.setImageBitmap(bitmap)
            inputStream?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка при загрузке изображения: ${e.message}", e)
            Toast.makeText(this, "Не удалось открыть изображение", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Настраиваем UI
        setupUI()

        // Автоматически начинаем распознавание текста
        processImage()
    }

    private fun setupUI() {
        // Кнопка возврата
        binding.backButton.setOnClickListener {
            finish()
        }

        // Кнопка повторного сканирования
        binding.rescanButton.setOnClickListener {
            if (!isProcessing) {
                processImage()
            }
        }

        // Кнопка редактирования
        binding.editButton.setOnClickListener {
            if (recognizedText.isNotBlank()) {
                navigateToEdit()
            } else {
                Toast.makeText(this, "Дождитесь окончания распознавания текста", Toast.LENGTH_SHORT).show()
            }
        }

        // Кнопка сохранения
        binding.saveButton.setOnClickListener {
            if (recognizedText.isNotBlank()) {
                saveDocument()
            } else {
                Toast.makeText(this, "Дождитесь окончания распознавания текста", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun processImage() {
        binding.progressBar.visibility = View.VISIBLE
        binding.textPreview.text = "Распознавание текста..."
        isProcessing = true

        lifecycleScope.launch {
            try {
                // Распознаем текст
                recognizedText = OcrProcessor.processImage(this@ImagePreviewActivity, imageUri)

                // Показываем предпросмотр текста
                if (recognizedText.isBlank() || recognizedText == "Текст не распознан") {
                    binding.textPreview.text = "Не удалось распознать текст. Попробуйте сделать более четкое фото."
                } else {
                    // Обрезаем текст для предпросмотра, если он слишком длинный
                    val previewText = if (recognizedText.length > 300) {
                        recognizedText.take(300) + "..."
                    } else {
                        recognizedText
                    }
                    binding.textPreview.text = previewText
                }
            } catch (e: Exception) {
                Log.e(TAG, "Ошибка при обработке изображения: ${e.message}", e)
                binding.textPreview.text = "Ошибка при распознавании текста"
            } finally {
                binding.progressBar.visibility = View.GONE
                isProcessing = false
            }
        }
    }

    private fun navigateToEdit() {
        val intent = Intent(this, DocumentEditActivity::class.java).apply {
            putExtra(DocumentEditActivity.EXTRA_IMAGE_URI, imageUri.toString())
            putExtra(DocumentEditActivity.EXTRA_TEXT, recognizedText)
        }
        startActivity(intent)
    }

    private fun saveDocument() {
        val category = Classifier.classifyDocument(recognizedText)
        val keywords = Classifier.extractKeywords(recognizedText)
        val title = generateTitle(recognizedText, category)

        // Копируем файл в постоянное хранилище
        val permanentFilePath = saveToPermanentStorage()

        if (permanentFilePath != null) {
            // Сохраняем в базу данных
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val dbHelper = DatabaseHelper(this@ImagePreviewActivity)

                    // Получаем ID категории
                    val categories = dbHelper.getAllCategories()
                    val categoryId = categories.find { it.name == category }?.id ?: 1L

                    val documentId = dbHelper.addDocument(
                        title = title,
                        categoryId = categoryId,
                        textContent = recognizedText,
                        imagePath = permanentFilePath,
                        keywords = keywords
                    )

                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@ImagePreviewActivity,
                            "Документ сохранен",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Ошибка при сохранении документа: ${e.message}", e)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@ImagePreviewActivity,
                            "Ошибка при сохранении документа",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        } else {
            Toast.makeText(this, "Не удалось сохранить изображение", Toast.LENGTH_SHORT).show()
        }
    }

    private fun generateTitle(text: String, category: String): String {
        // Берем первую строку текста или первые несколько слов
        val firstLine = text.split("\n").firstOrNull()?.trim() ?: ""

        return if (firstLine.length > 5) {
            // Если строка слишком длинная, обрезаем
            if (firstLine.length > 30) {
                firstLine.take(30) + "..."
            } else {
                firstLine
            }
        } else {
            // Если первая строка слишком короткая или пустая, используем категорию и дату
            "$category ${System.currentTimeMillis()}"
        }
    }

    private fun saveToPermanentStorage(): String? {
        try {
            // Создаем директорию для постоянного хранения, если еще не создана
            val storageDir = File(getExternalFilesDir(null), "Documents")
            if (!storageDir.exists()) {
                storageDir.mkdirs()
            }

            // Создаем новый файл
            val sourceFile = File(imageUri.path ?: "")
            val fileName = "DOC_${System.currentTimeMillis()}.jpg"
            val destinationFile = File(storageDir, fileName)

            // Копируем файл
            sourceFile.inputStream().use { input ->
                destinationFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            return destinationFile.absolutePath
        } catch (e: IOException) {
            Log.e(TAG, "Ошибка при сохранении файла: ${e.message}", e)
            return null
        }
    }

    companion object {
        const val EXTRA_IMAGE_URI = "extra_image_uri"
        private const val TAG = "ImagePreviewActivity"
    }
}
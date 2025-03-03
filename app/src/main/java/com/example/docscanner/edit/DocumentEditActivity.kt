package com.example.docscanner.ui.edit

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.docscanner.R
import com.example.docscanner.data.Category
import com.example.docscanner.data.DatabaseHelper
import com.example.docscanner.databinding.ActivityDocumentEditBinding
import com.example.docscanner.utils.Classifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

class DocumentEditActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDocumentEditBinding
    private lateinit var imageUri: Uri
    private lateinit var dbHelper: DatabaseHelper
    private var documentText: String = ""
    private var categories: List<Category> = emptyList()
    private var selectedCategoryId: Long = 1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDocumentEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Инициализируем базу данных
        dbHelper = DatabaseHelper(this)

        // Настраиваем toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.edit_document)

        // Получаем данные из intent
        imageUri = Uri.parse(intent.getStringExtra(EXTRA_IMAGE_URI) ?: "")
        documentText = intent.getStringExtra(EXTRA_TEXT) ?: ""

        // Загружаем изображение
        try {
            val inputStream = contentResolver.openInputStream(imageUri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            binding.imageView.setImageBitmap(bitmap)
            inputStream?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка при загрузке изображения: ${e.message}", e)
        }

        // Заполняем поле редактирования текста
        binding.textEditField.setText(documentText)

        // Генерируем заголовок документа
        val suggestedTitle = generateTitle(documentText)
        binding.titleEditField.setText(suggestedTitle)

        // Загружаем категории и настраиваем спиннер
        loadCategories()

        // Настраиваем обработчики событий
        setupListeners()
    }

    private fun setupListeners() {
        // Слушатель для спиннера категорий
        binding.categorySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedCategoryId = categories[position].id
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                // Ничего не делаем
            }
        }

        // Кнопка автоклассификации
        binding.autoClassifyButton.setOnClickListener {
            val text = binding.textEditField.text.toString()
            val category = Classifier.classifyDocument(text)
            val categoryPosition = categories.indexOfFirst { it.name == category }
            if (categoryPosition != -1) {
                binding.categorySpinner.setSelection(categoryPosition)
            }
        }

        // Кнопка извлечения ключевых слов
        binding.extractKeywordsButton.setOnClickListener {
            val text = binding.textEditField.text.toString()
            val keywords = Classifier.extractKeywords(text)
            binding.keywordsEditField.setText(keywords)
        }
    }

    private fun loadCategories() {
        lifecycleScope.launch(Dispatchers.IO) {
            categories = dbHelper.getAllCategories()

            // Определяем наиболее подходящую категорию
            val suggestedCategory = Classifier.classifyDocument(documentText)
            val suggestedCategoryIndex = categories.indexOfFirst { it.name == suggestedCategory }

            withContext(Dispatchers.Main) {
                // Настраиваем спиннер с категориями
                val adapter = ArrayAdapter(
                    this@DocumentEditActivity,
                    android.R.layout.simple_spinner_item,
                    categories.map { it.name }
                )
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                binding.categorySpinner.adapter = adapter

                // Выбираем предложенную категорию
                if (suggestedCategoryIndex != -1) {
                    binding.categorySpinner.setSelection(suggestedCategoryIndex)
                    selectedCategoryId = categories[suggestedCategoryIndex].id
                }
            }
        }
    }

    private fun saveDocument() {
        val title = binding.titleEditField.text.toString()
        if (title.isBlank()) {
            Toast.makeText(this, "Введите название документа", Toast.LENGTH_SHORT).show()
            return
        }

        val text = binding.textEditField.text.toString()
        val keywords = binding.keywordsEditField.text.toString()

        lifecycleScope.launch {
            // Показываем прогресс
            binding.progressBar.visibility = View.VISIBLE

            try {
                // Копируем файл в постоянное хранилище
                val permanentFilePath = saveToPermanentStorage()

                if (permanentFilePath != null) {
                    // Сохраняем в базу данных
                    withContext(Dispatchers.IO) {
                        dbHelper.addDocument(
                            title = title,
                            categoryId = selectedCategoryId,
                            textContent = text,
                            imagePath = permanentFilePath,
                            keywords = keywords
                        )
                    }

                    Toast.makeText(this@DocumentEditActivity, "Документ сохранен", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@DocumentEditActivity, "Не удалось сохранить изображение", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Ошибка при сохранении документа: ${e.message}", e)
                Toast.makeText(this@DocumentEditActivity, "Ошибка при сохранении документа", Toast.LENGTH_SHORT).show()
            } finally {
                // Скрываем прогресс
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun generateTitle(text: String): String {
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
            val category = Classifier.classifyDocument(text)
            "$category ${System.currentTimeMillis()}"
        }
    }

    private suspend fun saveToPermanentStorage(): String? = withContext(Dispatchers.IO) {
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

            return@withContext destinationFile.absolutePath
        } catch (e: IOException) {
            Log.e(TAG, "Ошибка при сохранении файла: ${e.message}", e)
            return@withContext null
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_document_edit, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressed()
                true
            }
            R.id.action_save -> {
                saveDocument()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    companion object {
        const val EXTRA_IMAGE_URI = "extra_image_uri"
        const val EXTRA_TEXT = "extra_text"
        private const val TAG = "DocumentEditActivity"
    }
}
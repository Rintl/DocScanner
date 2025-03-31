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
import com.example.docscanner.delete.converter.DatabaseHelper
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

        // Initialize database
        dbHelper = DatabaseHelper(this)

        // Setup toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.edit_document)

        // Get data from intent
        imageUri = Uri.parse(intent.getStringExtra(EXTRA_IMAGE_URI) ?: "")
        documentText = intent.getStringExtra(EXTRA_TEXT) ?: ""

        // Load image
        try {
            val inputStream = contentResolver.openInputStream(imageUri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            binding.imageView.setImageBitmap(bitmap)
            inputStream?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error loading image: ${e.message}", e)
        }

        // Fill text edit field
        binding.textEditField.setText(documentText)

        // Generate document title
        val suggestedTitle = generateTitle(documentText)
        binding.titleEditField.setText(suggestedTitle)

        // Load categories and setup spinner
        loadCategories()

        // Setup event listeners
        setupListeners()
    }

    private fun setupListeners() {
        // Category spinner listener
        binding.categorySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedCategoryId = categories[position].id
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                // Do nothing
            }
        }

        // Auto-classify button
        binding.autoClassifyButton.setOnClickListener {
            val text = binding.textEditField.text.toString()
            val category = Classifier.classifyDocument(text)
            val categoryPosition = categories.indexOfFirst { it.name == category }
            if (categoryPosition != -1) {
                binding.categorySpinner.setSelection(categoryPosition)
            }
        }

        // Extract keywords button
        binding.extractKeywordsButton.setOnClickListener {
            val text = binding.textEditField.text.toString()
            val keywords = Classifier.extractKeywords(text)
            binding.keywordsEditField.setText(keywords)
        }
    }

    private fun loadCategories() {
        lifecycleScope.launch(Dispatchers.IO) {
            categories = dbHelper.getAllCategories()

            // Determine best category
            val suggestedCategory = Classifier.classifyDocument(documentText)
            val suggestedCategoryIndex = categories.indexOfFirst { it.name == suggestedCategory }

            withContext(Dispatchers.Main) {
                // Setup spinner with categories
                val adapter = ArrayAdapter(
                    this@DocumentEditActivity,
                    android.R.layout.simple_spinner_item,
                    categories.map { it.name }
                )
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                binding.categorySpinner.adapter = adapter

                // Select suggested category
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
            Toast.makeText(this, "Enter document title", Toast.LENGTH_SHORT).show()
            return
        }

        val text = binding.textEditField.text.toString()
        val keywords = binding.keywordsEditField.text.toString()

        lifecycleScope.launch {
            // Show progress
            binding.progressBar.visibility = View.VISIBLE

            try {
                // Copy file to permanent storage
                val permanentFilePath = saveToPermanentStorage()

                if (permanentFilePath != null) {
                    // Save to database
                    withContext(Dispatchers.IO) {
                        dbHelper.addDocument(
                            title = title,
                            categoryId = selectedCategoryId,
                            textContent = text,
                            imagePath = permanentFilePath,
                            keywords = keywords
                        )
                    }

                    Toast.makeText(this@DocumentEditActivity, "Document saved", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@DocumentEditActivity, "Could not save image", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving document: ${e.message}", e)
                Toast.makeText(this@DocumentEditActivity, "Error saving document", Toast.LENGTH_SHORT).show()
            } finally {
                // Hide progress
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun generateTitle(text: String): String {
        // Use first line or first few words
        val firstLine = text.split("\n").firstOrNull()?.trim() ?: ""

        return if (firstLine.length > 5) {
            // Truncate if too long
            if (firstLine.length > 30) {
                firstLine.take(30) + "..."
            } else {
                firstLine
            }
        } else {
            // If first line too short/empty, use category and timestamp
            val category = Classifier.classifyDocument(text)
            "$category ${System.currentTimeMillis()}"
        }
    }

    private suspend fun saveToPermanentStorage(): String? = withContext(Dispatchers.IO) {
        try {
            // Create directory for permanent storage if not exists
            val storageDir = File(getExternalFilesDir(null), "Documents")
            if (!storageDir.exists()) {
                storageDir.mkdirs()
            }

            // Create new file
            val sourceFile = File(imageUri.path ?: "")
            val fileName = "DOC_${System.currentTimeMillis()}.jpg"
            val destinationFile = File(storageDir, fileName)

            // Copy file
            sourceFile.inputStream().use { input ->
                destinationFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            return@withContext destinationFile.absolutePath
        } catch (e: IOException) {
            Log.e(TAG, "File save error: ${e.message}", e)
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
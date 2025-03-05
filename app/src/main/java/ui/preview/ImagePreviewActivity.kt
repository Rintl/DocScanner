package ui.preview

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.docscanner.R
import com.example.docscanner.data.DatabaseHelper
import com.example.docscanner.databinding.ActivityImagePreviewBinding
import com.example.docscanner.edit.DocumentEditActivity
import com.example.docscanner.utils.Classifier
import com.example.docscanner.utils.OcrProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

class ImagePreviewActivity : AppCompatActivity() {
    private lateinit var binding: ActivityImagePreviewBinding
    private var imageUri: Uri? = null
    private var recognizedText: String = ""
    private var isProcessing: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityImagePreviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get image URI
        val uriString = intent.getStringExtra(EXTRA_IMAGE_URI)
        if (uriString.isNullOrEmpty()) {
            Toast.makeText(this, "Error: No image provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        try {
            imageUri = Uri.parse(uriString)
            Log.d(TAG, "Image URI: $imageUri")

            // Validate the URI by trying to open an input stream
            val isValid = try {
                contentResolver.openInputStream(imageUri!!)?.use {
                    it.available() > 0
                } ?: false
            } catch (e: Exception) {
                Log.e(TAG, "Error validating image URI: ${e.message}", e)
                false
            }

            if (!isValid) {
                Log.e(TAG, "Image URI is invalid or cannot be opened: $imageUri")
                Toast.makeText(this, "Error: Cannot access image file", Toast.LENGTH_SHORT).show()
                finish()
                return
            }

            // Load image
            val bitmap = loadImageSafely(imageUri!!)
            if (bitmap != null) {
                binding.imageView.setImageBitmap(bitmap)
            } else {
                Log.e(TAG, "Failed to load bitmap from URI")
                Toast.makeText(this, "Could not load image", Toast.LENGTH_SHORT).show()
                finish()
                return
            }

            // Setup UI
            setupUI()

            // Automatically start text recognition
            processImage()
        } catch (e: Exception) {
            Log.e(TAG, "Error in onCreate: ${e.message}", e)
            Toast.makeText(this, "Error initializing preview: ${e.message}", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun loadImageSafely(uri: Uri): Bitmap? {
        return try {
            // Try to load through content resolver
            contentResolver.openInputStream(uri)?.use { inputStream ->
                BitmapFactory.decodeStream(inputStream)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading image: ${e.message}", e)
            null
        }
    }

    private fun setupUI() {
        // Back button
        binding.backButton.setOnClickListener {
            finish()
        }

        // Rescan button
        binding.rescanButton.setOnClickListener {
            if (!isProcessing) {
                processImage()
            }
        }

        // Edit button
        binding.editButton.setOnClickListener {
            if (recognizedText.isNotBlank()) {
                navigateToEdit()
            } else {
                Toast.makeText(this, "Wait for text recognition to complete", Toast.LENGTH_SHORT).show()
            }
        }

        // Save button
        binding.saveButton.setOnClickListener {
            if (recognizedText.isNotBlank()) {
                saveDocument()
            } else {
                Toast.makeText(this, "Wait for text recognition to complete", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun processImage() {
        binding.progressBar.visibility = View.VISIBLE
        binding.textPreview.text = "Recognizing text..."
        isProcessing = true

        lifecycleScope.launch {
            try {
                val uri = imageUri ?: throw IllegalStateException("Image URI is null")

                // Recognize text
                recognizedText = OcrProcessor.processImage(this@ImagePreviewActivity, uri)

                // Show text preview
                if (recognizedText.isBlank() || recognizedText == "Text not recognized") {
                    binding.textPreview.text = "Could not recognize text. Try taking a clearer photo."
                } else {
                    // Truncate text for preview if too long
                    val previewText = if (recognizedText.length > 300) {
                        recognizedText.take(300) + "..."
                    } else {
                        recognizedText
                    }
                    binding.textPreview.text = previewText
                }
            } catch (e: Exception) {
                Log.e(TAG, "Image processing error: ${e.message}", e)
                binding.textPreview.text = "Text recognition error: ${e.message}"
            } finally {
                binding.progressBar.visibility = View.GONE
                isProcessing = false
            }
        }
    }

    private fun navigateToEdit() {
        val uri = imageUri ?: return

        try {
            val intent = Intent(this, DocumentEditActivity::class.java).apply {
                putExtra(DocumentEditActivity.EXTRA_IMAGE_URI, uri.toString())
                putExtra(DocumentEditActivity.EXTRA_TEXT, recognizedText)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error navigating to edit: ${e.message}", e)
            Toast.makeText(this, "Error opening editor: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveDocument() {
        val uri = imageUri ?: return

        try {
            val category = Classifier.classifyDocument(recognizedText)
            val keywords = Classifier.extractKeywords(recognizedText)
            val title = generateTitle(recognizedText, category)

            // Copy file to permanent storage
            val permanentFilePath = saveToPermanentStorage(uri)

            if (permanentFilePath != null) {
                // Save to database
                lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        val dbHelper = DatabaseHelper(this@ImagePreviewActivity)

                        // Get category ID
                        val categories = dbHelper.getAllCategories()
                        val categoryId = categories.find { it.name == category }?.id ?: 1L

                        val documentId = dbHelper.addDocument(
                            title = title,
                            categoryId = categoryId,
                            textContent = recognizedText,
                            imagePath = permanentFilePath,
                            keywords = keywords
                        )

                        Log.d(TAG, "Document saved with ID: $documentId")

                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                this@ImagePreviewActivity,
                                "Document saved",
                                Toast.LENGTH_SHORT
                            ).show()
                            finish()
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error saving document: ${e.message}", e)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                this@ImagePreviewActivity,
                                "Error saving document: ${e.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            } else {
                Toast.makeText(this, "Could not save image", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in saveDocument: ${e.message}", e)
            Toast.makeText(this, "Error saving document: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun generateTitle(text: String, category: String): String {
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
            "$category ${System.currentTimeMillis()}"
        }
    }

    private fun saveToPermanentStorage(sourceUri: Uri): String? {
        try {
            // Create directory for permanent storage if not exists
            val storageDir = File(getExternalFilesDir(null), "Documents")
            if (!storageDir.exists()) {
                storageDir.mkdirs()
            }

            // Create new file
            val fileName = "DOC_${System.currentTimeMillis()}.jpg"
            val destinationFile = File(storageDir, fileName)

            Log.d(TAG, "Saving to permanent storage: ${destinationFile.absolutePath}")

            // Copy file using streams
            contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destinationFile).use { output ->
                    val buffer = ByteArray(4 * 1024) // 4k buffer
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: run {
                Log.e(TAG, "Could not open input stream for source URI")
                return null
            }

            return destinationFile.absolutePath
        } catch (e: IOException) {
            Log.e(TAG, "File save error: ${e.message}", e)
            return null
        }
    }

    companion object {
        const val EXTRA_IMAGE_URI = "extra_image_uri"
        private const val TAG = "ImagePreviewActivity"
    }
}
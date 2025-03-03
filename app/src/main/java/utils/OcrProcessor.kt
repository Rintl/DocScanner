package com.example.docscanner.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.example.docscanner.data.AppPreferences
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import java.util.regex.Pattern

object OcrProcessor {
    private const val TAG = "OcrProcessor"

    /**
     * Process image for text recognition
     */
    suspend fun processImage(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        try {
            val preferences = AppPreferences(context)
            val enhanceImage = preferences.getAutoEnhance()

            Log.d(TAG, "Starting image processing: $uri")

            // Load and prepare the image
            var bitmap = loadBitmapFromUri(context, uri)
            Log.d(TAG, "Image loaded: ${bitmap.width}x${bitmap.height}")

            // Use ML Kit for text recognition
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)

            try {
                val result = recognizer.process(image).await()
                val rawText = result.text

                Log.d(TAG, "Raw recognized text: '$rawText'")

                // Process recognized text blocks for better structure
                val processedText = processTextBlocks(result)

                // Clean and process the recognized text
                val cleanedText = cleanText(processedText)
                Log.d(TAG, "Cleaned text: '$cleanedText'")

                // Free resources
                bitmap.recycle()
                recognizer.close()

                return@withContext if (cleanedText.isBlank()) "Text not recognized" else cleanedText
            } catch (e: Exception) {
                Log.e(TAG, "Text recognition error: ${e.message}", e)
                recognizer.close()
                bitmap.recycle()
                return@withContext "Error recognizing text: ${e.message}"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Image processing error: ${e.message}", e)
            return@withContext "Error processing image: ${e.message}"
        }
    }

    /**
     * Process text blocks to maintain document structure
     */
    private fun processTextBlocks(result: Text): String {
        val blockBuilder = StringBuilder()

        for (block in result.textBlocks) {
            for (line in block.lines) {
                blockBuilder.append(line.text).append("\n")
            }
            // Add extra line break between blocks for better formatting
            blockBuilder.append("\n")
        }

        return blockBuilder.toString().trim()
    }

    /**
     * Load Bitmap from Uri with orientation correction
     */
    private fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap {
        val inputStream = context.contentResolver.openInputStream(uri)

        // Get image orientation information
        val exif = inputStream?.let {
            try {
                ExifInterface(it)
            } catch (e: IOException) {
                Log.w(TAG, "Could not get EXIF data: ${e.message}")
                null
            } finally {
                it.close()
            }
        }

        // Load image
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }

        // Determine appropriate size for OCR processing
        val targetWidth = 2048
        val targetHeight = 2048
        val scale = calculateInSampleSize(options, targetWidth, targetHeight)

        options.apply {
            inJustDecodeBounds = false
            inSampleSize = scale
            inPreferredConfig = Bitmap.Config.ARGB_8888 // Better quality for OCR
        }

        var bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IOException("Could not load image from Uri: $uri")

        // Apply correct orientation
        exif?.let {
            val orientation = it.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.preScale(-1f, 1f)
                    matrix.postRotate(270f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.preScale(-1f, 1f)
                    matrix.postRotate(90f)
                }
            }

            if (!matrix.isIdentity) {
                try {
                    val rotatedBitmap = Bitmap.createBitmap(
                        bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
                    )
                    // Free the original bitmap if a new one was created
                    if (rotatedBitmap != bitmap) {
                        bitmap.recycle()
                        bitmap = rotatedBitmap
                    }
                } catch (e: OutOfMemoryError) {
                    Log.e(TAG, "Out of memory error rotating image", e)
                }
            }
        }

        return bitmap
    }

    /**
     * Calculate sampling size for optimized loading of large images
     */
    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2

            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }

        return inSampleSize
    }

    /**
     * Clean the recognized text from noise
     */
    private fun cleanText(rawText: String): String {
        if (rawText.isBlank()) return ""

        return rawText
            .split("\n")
            .asSequence()
            .map { it.trim() }
            .filter { line ->
                line.length > 2 && // filter very short lines
                        line.contains(Regex("[а-яА-ЯёЁa-zA-Z0-9]")) && // check for presence of letters or digits
                        !line.matches(Regex("^[0-9%\\s/-]+$")) && // filter lines with only numbers and symbols
                        !hasUnwantedPatterns(line) // filter unwanted patterns
            }
            .joinToString("\n")
            .replace(Regex("\\s{3,}"), " ") // replace multiple spaces with a single space
            .trim()
    }

    /**
     * Check for unwanted patterns in text
     */
    private fun hasUnwantedPatterns(text: String): Boolean {
        val lowerText = text.lowercase(Locale.getDefault())

        // List of unwanted phrases and patterns
        val unwantedPatterns = listOf(
            "сканировано", "отсканировано", "scan", "scanned with",
            "камер", "camera", "сохранить", "сохранено", "save", "saved",
            "принтер", "printer", "печать", "printed",
            "www\\.", "http[s]?://", "email", "@gmail", "@mail", "@yandex",
            "doc scanner", "docscanner", "scanner app"
        )

        for (pattern in unwantedPatterns) {
            if (Pattern.compile(pattern, Pattern.CASE_INSENSITIVE).matcher(lowerText).find()) {
                return true
            }
        }

        return false
    }
}
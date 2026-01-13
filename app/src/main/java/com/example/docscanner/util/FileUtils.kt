package com.example.docscanner.util

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Утилиты для работы с файлами
 */
object FileUtils {

    /**
     * Создает временный файл для хранения изображения
     */
    fun createTempImageFile(context: Context): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            ?: context.filesDir

        return File.createTempFile(
            "JPEG_${timeStamp}_",
            ".jpg",
            storageDir
        ).apply {
            // Помечаем файл как временный для автоматической очистки
            // при низком уровне свободного места
            deleteOnExit()
        }
    }

    /**
     * Копирует файл из одного места в другое
     */
    suspend fun copyFile(sourceFile: File, destinationFile: File): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!destinationFile.parentFile?.exists()!!) {
                destinationFile.parentFile?.mkdirs()
            }

            FileInputStream(sourceFile).use { inputStream ->
                FileOutputStream(destinationFile).use { outputStream ->
                    val buffer = ByteArray(4 * 1024) // 4KB buffer
                    var bytesRead: Int
                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                    }
                    outputStream.flush()
                }
            }
            Timber.d("Файл скопирован: ${sourceFile.path} -> ${destinationFile.path}")
            return@withContext true
        } catch (e: IOException) {
            Timber.e(e, "Ошибка при копировании файла")
            return@withContext false
        }
    }

    /**
     * Удаляет файл
     */
    suspend fun deleteFile(file: File): Boolean = withContext(Dispatchers.IO) {
        try {
            if (file.exists()) {
                val deleted = file.delete()
                Timber.d("Файл удален (${deleted}): ${file.path}")
                return@withContext deleted
            }
            return@withContext false
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при удалении файла")
            return@withContext false
        }
    }

    /**
     * Получает размер файла в читаемом формате
     */
    fun getReadableFileSize(size: Long): String {
        if (size <= 0) return "0"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
            .coerceAtMost(units.size - 1)
        return String.format("%.1f %s", size / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
    }

    /**
     * Получает MIME тип файла
     */
    fun getMimeType(context: Context, uri: Uri): String? {
        return if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            context.contentResolver.getType(uri)
        } else {
            val fileExtension = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(fileExtension.lowercase(Locale.getDefault()))
        }
    }

    /**
     * Сохраняет bitmap в файл
     */
    suspend fun saveBitmapToFile(bitmap: Bitmap, file: File, quality: Int = 90): Boolean = withContext(Dispatchers.IO) {
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            return@withContext true
        } catch (e: IOException) {
            Timber.e(e, "Ошибка при сохранении bitmap")
            return@withContext false
        }
    }

    /**
     * Загружает bitmap из файла
     */
    suspend fun loadBitmapFromFile(file: File): Bitmap? = withContext(Dispatchers.IO) {
        try {
            return@withContext BitmapFactory.decodeFile(file.path)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при загрузке bitmap")
            return@withContext null
        }
    }

    /**
     * Копирует файл из Uri в постоянное хранилище
     */
    suspend fun copyUriToStorage(context: Context, uri: Uri, subfolder: String = "Documents"): File? = withContext(Dispatchers.IO) {
        try {
            // Создаем директорию для хранения
            val storageDir = File(context.getExternalFilesDir(null), subfolder)
            if (!storageDir.exists()) {
                storageDir.mkdirs()
            }

            // Создаем уникальное имя файла
            val fileName = "DOC_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}_${UUID.randomUUID().toString().substring(0, 8)}.jpg"
            val destinationFile = File(storageDir, fileName)

            // Копируем содержимое
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destinationFile).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IOException("Не удалось открыть поток для Uri")

            return@withContext destinationFile
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при копировании Uri в хранилище")
            return@withContext null
        }
    }

    /**
     * Создает Uri для шаринга файла
     */
    fun getShareableUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Очищает временные файлы
     */
    suspend fun cleanupTempFiles(context: Context): Int = withContext(Dispatchers.IO) {
        var count = 0
        try {
            val tempDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                ?: context.filesDir

            val currentTime = System.currentTimeMillis()
            val oneDay = 24 * 60 * 60 * 1000L // 24 часа в миллисекундах

            tempDir.listFiles()?.forEach { file ->
                // Удаляем файлы старше 1 дня
                if (file.name.startsWith("JPEG_") && file.name.endsWith(".jpg") &&
                    (currentTime - file.lastModified() > oneDay)) {
                    if (file.delete()) {
                        count++
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при очистке временных файлов")
        }
        return@withContext count
    }
}
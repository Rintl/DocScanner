package com.example.docscanner.ui.camera

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.example.docscanner.R
import com.example.docscanner.data.AppPreferences
import com.example.docscanner.databinding.ActivityCameraBinding
import com.example.docscanner.ui.preview.ImagePreviewActivity
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class CameraActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCameraBinding
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var outputDirectory: File
    private lateinit var preferences: AppPreferences

    private var imageCapture: ImageCapture? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var flashMode = ImageCapture.FLASH_MODE_OFF
    private var cameraProvider: ProcessCameraProvider? = null

    // Запуск галереи для выбора изображения
    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { processUri(it) }
    }

    // Запуск разрешения камеры
    private val requestCameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                startCamera()
            } else {
                Toast.makeText(
                    this,
                    getString(R.string.camera_permission_required),
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraBinding.inflate(layoutInflater)
        setContentView(binding.root)

        preferences = AppPreferences(this)
        outputDirectory = getOutputDirectory()
        cameraExecutor = Executors.newSingleThreadExecutor()

        // Запрос разрешения на использование камеры
        requestCameraPermission.launch(android.Manifest.permission.CAMERA)

        // Настраиваем кнопки
        setupUI()
    }

    private fun setupUI() {
        // Кнопка съемки
        binding.captureButton.setOnClickListener {
            takePicture()
        }

        // Кнопка переключения камеры
        binding.switchCameraButton.setOnClickListener {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
            // Перезапуск камеры с новой камерой
            bindCameraUseCases()
        }

        // Кнопка вспышки
        binding.flashButton.setOnClickListener {
            when (flashMode) {
                ImageCapture.FLASH_MODE_OFF -> {
                    flashMode = ImageCapture.FLASH_MODE_ON
                    binding.flashButton.setImageResource(R.drawable.ic_flash_on)
                }
                ImageCapture.FLASH_MODE_ON -> {
                    flashMode = ImageCapture.FLASH_MODE_AUTO
                    binding.flashButton.setImageResource(R.drawable.ic_flash_auto)
                }
                else -> {
                    flashMode = ImageCapture.FLASH_MODE_OFF
                    binding.flashButton.setImageResource(R.drawable.ic_flash_off)
                }
            }
            // Обновляем настройки вспышки
            imageCapture?.flashMode = flashMode
        }

        // Кнопка галереи
        binding.galleryButton.setOnClickListener {
            pickImage.launch("image/*")
        }

        // Кнопка возврата
        binding.backButton.setOnClickListener {
            finish()
        }

        // Включение/выключение сетки
        updateGridVisibility()
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            // Получаем провайдер камеры
            cameraProvider = cameraProviderFuture.get()

            // Настраиваем параметры камеры
            lensFacing = CameraSelector.LENS_FACING_BACK

            // Инициализируем режим вспышки
            flashMode = if (preferences.getUseFlash()) {
                binding.flashButton.setImageResource(R.drawable.ic_flash_on)
                ImageCapture.FLASH_MODE_ON
            } else {
                binding.flashButton.setImageResource(R.drawable.ic_flash_off)
                ImageCapture.FLASH_MODE_OFF
            }

            // Привязываем use cases камеры
            bindCameraUseCases()

        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCameraUseCases() {
        val cameraProvider = cameraProvider ?: return

        try {
            // Отвязываем предыдущие use cases
            cameraProvider.unbindAll()

            // Выбираем камеру (фронтальная или задняя)
            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            // Настраиваем предварительный просмотр
            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
                }

            // Настраиваем захват изображения
            imageCapture = ImageCapture.Builder()
                .setTargetRotation(binding.viewFinder.display.rotation)
                .setFlashMode(flashMode)
                .build()

            // Если включено автообнаружение документов, добавляем анализ изображения
            val imageAnalyzer = if (preferences.getAutoDetectDocument()) {
                ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(cameraExecutor, DocumentBoundsAnalyzer { bounds ->
                            binding.documentOverlay.setBounds(bounds)
                        })
                    }
            } else null

            // Привязываем use cases к жизненному циклу активности
            if (imageAnalyzer != null) {
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture, imageAnalyzer
                )
            } else {
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка привязки use cases: ${e.message}", e)
            Toast.makeText(this, "Не удалось инициализировать камеру", Toast.LENGTH_SHORT).show()
        }
    }

    private fun takePicture() {
        val imageCapture = imageCapture ?: return

        // Создаем временный файл для сохранения фото
        val photoFile = createTempImageFile()

        // Настраиваем параметры вывода
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        // Включаем индикатор загрузки
        binding.progressBar.visibility = View.VISIBLE

        // Делаем снимок
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    binding.progressBar.visibility = View.GONE

                    val savedUri = output.savedUri ?: Uri.fromFile(photoFile)

                    // Запускаем активность предпросмотра
                    val intent = Intent(this@CameraActivity, ImagePreviewActivity::class.java).apply {
                        putExtra(ImagePreviewActivity.EXTRA_IMAGE_URI, savedUri.toString())
                    }
                    startActivity(intent)
                }

                override fun onError(exception: ImageCaptureException) {
                    binding.progressBar.visibility = View.GONE
                    Log.e(TAG, "Ошибка при сохранении фото: ${exception.message}", exception)
                    Toast.makeText(
                        this@CameraActivity,
                        "Ошибка при сохранении фото: ${exception.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    private fun processUri(uri: Uri) {
        // Копируем выбранное изображение во временный файл
        val photoFile = createTempImageFile()
        val outputStream = contentResolver.openOutputStream(Uri.fromFile(photoFile))
        val inputStream = contentResolver.openInputStream(uri)

        if (inputStream != null && outputStream != null) {
            inputStream.copyTo(outputStream)
            inputStream.close()
            outputStream.close()

            // Запускаем активность предпросмотра
            val savedUri = Uri.fromFile(photoFile)
            val intent = Intent(this, ImagePreviewActivity::class.java).apply {
                putExtra(ImagePreviewActivity.EXTRA_IMAGE_URI, savedUri.toString())
            }
            startActivity(intent)
        } else {
            Toast.makeText(this, "Не удалось обработать изображение", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createTempImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "SCAN_${timeStamp}.jpg"
        return File(outputDirectory, fileName)
    }

    private fun getOutputDirectory(): File {
        val mediaDir = externalMediaDirs.firstOrNull()?.let {
            File(it, "DocScanner").apply { mkdirs() }
        }
        return if (mediaDir != null && mediaDir.exists()) mediaDir else filesDir
    }

    private fun updateGridVisibility() {
        binding.gridOverlay.visibility = if (preferences.getUseGrid()) View.VISIBLE else View.GONE
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    companion object {
        private const val TAG = "CameraActivity"
    }
}
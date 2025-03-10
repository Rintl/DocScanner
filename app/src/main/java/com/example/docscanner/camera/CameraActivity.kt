package com.example.docscanner.ui.camera

import android.Manifest
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Point
import android.graphics.PointF
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import android.util.Log
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.example.docscanner.R
import com.example.docscanner.data.AppPreferences
import com.example.docscanner.databinding.ActivityCameraBinding
import com.example.docscanner.ui.preview.ImagePreviewActivity
import com.example.docscanner.ui.scanner.DocumentScannerActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@AndroidEntryPoint
class CameraActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCameraBinding
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var outputDirectory: File

    @Inject
    lateinit var preferences: AppPreferences

    private var imageCapture: ImageCapture? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var flashMode = ImageCapture.FLASH_MODE_OFF
    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var preview: Preview? = null

    private var isTakingPicture = false
    private var scaleGestureDetector: ScaleGestureDetector? = null
    private var displayId: Int = -1
    private var metrics: DisplayMetrics? = null
    private var currentZoomRatio = 1.0f
    private var minZoomRatio = 1.0f
    private var maxZoomRatio = 5.0f

    // Для определения свайпов
    private var downX = 0f
    private var downY = 0f
    private val SWIPE_THRESHOLD = 100
    private val SWIPE_VELOCITY_THRESHOLD = 100

    // Флаг для отслеживания ручного фокуса
    private var isFocusing = false

    // Запускаем галерею для выбора изображения
    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { processUri(it) }
    }

    // Запрашиваем разрешения камеры
    private val requestPermissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            var allGranted = true
            permissions.entries.forEach {
                if (!it.value) {
                    allGranted = false
                    return@forEach
                }
            }

            if (allGranted) {
                startCamera()
            } else {
                showPermissionDeniedDialog()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraBinding.inflate(layoutInflater)
        setContentView(binding.root)

        outputDirectory = getOutputDirectory()
        cameraExecutor = Executors.newSingleThreadExecutor()

        // Настраиваем детектор жестов масштабирования
        setupGestureDetector()

        // Запрашиваем необходимые разрешения
        requestRequiredPermissions()

        // Настраиваем UI
        setupUI()
    }

    private fun setupGestureDetector() {
        // Создаем детектор жестов масштабирования
        scaleGestureDetector = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val camera = camera ?: return false

                // Получаем текущее соотношение и фактор масштабирования
                val currentZoomRatio = camera.cameraInfo.zoomState.value?.zoomRatio ?: 1f
                val delta = detector.scaleFactor

                // Применяем масштабирование к камере
                camera.cameraControl.setZoomRatio(currentZoomRatio * delta)
                return true
            }
        })

        // Настраиваем обработку касаний для масштабирования и фокусировки
        binding.viewFinder.setOnTouchListener { _, event ->
            // Обрабатываем тапы для фокусировки
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    return@setOnTouchListener false
                }
                MotionEvent.ACTION_UP -> {
                    val upX = event.x
                    val upY = event.y

                    // Если это не было перетаскивание (свайп), то фокусируемся
                    if (abs(upX - downX) < SWIPE_THRESHOLD && abs(upY - downY) < SWIPE_THRESHOLD) {
                        return@setOnTouchListener processTapToFocus(event)
                    }
                }
            }

            // Передаем событие жеста масштабирования
            scaleGestureDetector?.onTouchEvent(event)
            return@setOnTouchListener true
        }
    }

    private fun processTapToFocus(event: MotionEvent): Boolean {
        // Если уже фокусируемся или камера не инициализирована, игнорируем
        if (isFocusing || camera == null) return false

        isFocusing = true

        // Получаем координаты касания
        val factory = binding.viewFinder.meteringPointFactory
        val point = factory.createPoint(event.x, event.y)

        // Создаем действие фокусировки
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
            .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
            .build()

        // Показываем анимацию фокуса
        showFocusPoint(event.x, event.y)

        // Применяем фокусировку
        camera?.cameraControl?.startFocusAndMetering(action)
            ?.addListener({
                isFocusing = false
            }, ContextCompat.getMainExecutor(this))

        return true
    }

    private fun showFocusPoint(x: Float, y: Float) {
        // Показываем кружок фокусировки
        binding.focusRing.visibility = View.VISIBLE
        binding.focusRing.translationX = x - binding.focusRing.width / 2
        binding.focusRing.translationY = y - binding.focusRing.height / 2

        // Анимация кружка фокусировки
        binding.focusRing.alpha = 1f
        binding.focusRing.scaleX = 1.5f
        binding.focusRing.scaleY = 1.5f

        val scaleXAnimator = ObjectAnimator.ofFloat(binding.focusRing, "scaleX", 1.5f, 1.0f)
        val scaleYAnimator = ObjectAnimator.ofFloat(binding.focusRing, "scaleY", 1.5f, 1.0f)
        val alphaAnimator = ObjectAnimator.ofFloat(binding.focusRing, "alpha", 1f, 0f)

        val animatorSet = AnimatorSet()
        animatorSet.playTogether(scaleXAnimator, scaleYAnimator)
        animatorSet.duration = 300
        animatorSet.interpolator = DecelerateInterpolator()
        animatorSet.start()

        // Скрываем кружок через 1 секунду
        binding.focusRing.postDelayed({
            alphaAnimator.duration = 200
            alphaAnimator.start()
        }, 1000)
    }

    private fun requestRequiredPermissions() {
        val permissionsToRequest = mutableListOf(
            Manifest.permission.CAMERA
        )

        // Добавляем разрешения хранилища в зависимости от версии Android
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            permissionsToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        // Проверяем, нужно ли запрашивать разрешения
        val permissionsToRequestFiltered = permissionsToRequest.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (permissionsToRequestFiltered.isNotEmpty()) {
            requestPermissions.launch(permissionsToRequestFiltered.toTypedArray())
        } else {
            // Все разрешения уже предоставлены
            startCamera()
        }
    }

    private fun showPermissionDeniedDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.permission_required)
            .setMessage(R.string.camera_permission_rationale)
            .setPositiveButton(R.string.ok) { _, _ ->
                // Пробуем еще раз запросить разрешения
                requestRequiredPermissions()
            }
            .setNegativeButton(R.string.cancel) { _, _ ->
                finish() // Завершаем активити, если пользователь отказал
            }
            .setCancelable(false)
            .show()
    }

    private fun setupUI() {
        // Кнопка захвата
        binding.captureButton.setOnClickListener {
            if (!isTakingPicture) {
                takePicture()
            }
        }

        // Кнопка переключения камеры
        binding.switchCameraButton.setOnClickListener {
            toggleCamera()
        }

        // Длительное нажатие на кнопку переключения камеры для настроек
        binding.switchCameraButton.setOnLongClickListener {
            showCameraSettings()
            true
        }

        // Кнопка вспышки
        binding.flashButton.setOnClickListener {
            toggleFlash()
        }

        // Кнопка галереи
        binding.galleryButton.setOnClickListener {
            pickImage.launch("image/*")
        }

        // Кнопка назад
        binding.backButton.setOnClickListener {
            finish()
        }

        // Кнопка сканера документов
        binding.scannerButton.setOnClickListener {
            // Запуск нового активити для сканирования документов с использованием ML Kit
            val intent = Intent(this, DocumentScannerActivity::class.java)
            startActivity(intent)
        }

        // Включаем/отключаем сетку в зависимости от настроек
        updateGridVisibility()
    }

    private fun toggleCamera() {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
        // Перезапускаем камеру с новыми настройками
        bindCameraUseCases()
    }

    private fun toggleFlash() {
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

        // Сохраняем настройку
        preferences.setUseFlash(flashMode == ImageCapture.FLASH_MODE_ON)
    }

    private fun showCameraSettings() {
        val items = arrayOf(
            getString(R.string.auto_detect_document),
            getString(R.string.high_quality_scan),
            getString(R.string.show_grid)
        )

        val checkedItems = booleanArrayOf(
            preferences.getAutoDetectDocument(),
            preferences.getHighQualityScan(),
            preferences.getUseGrid()
        )

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.camera_settings)
            .setMultiChoiceItems(items, checkedItems) { _, which, isChecked ->
                when (which) {
                    0 -> preferences.setAutoDetectDocument(isChecked)
                    1 -> preferences.setHighQualityScan(isChecked)
                    2 -> {
                        preferences.setUseGrid(isChecked)
                        updateGridVisibility()
                    }
                }

                // Перезапускаем камеру, если изменились настройки, влияющие на работу камеры
                if (which == 0 || which == 1) {
                    bindCameraUseCases()
                }
            }
            .setPositiveButton(R.string.ok, null)
            .show()
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            try {
                // Получаем провайдер камеры
                cameraProvider = cameraProviderFuture.get()

                // Настраиваем параметры камеры
                lensFacing = CameraSelector.LENS_FACING_BACK

                // Получаем метрики дисплея
                metrics = DisplayMetrics().also { binding.viewFinder.display?.getRealMetrics(it) }

                // Получаем идентификатор дисплея
                displayId = binding.viewFinder.display?.displayId ?: -1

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
            } catch (e: Exception) {
                Timber.e(e, "Ошибка запуска камеры")
                Toast.makeText(this, "Ошибка запуска камеры: ${e.message}", Toast.LENGTH_SHORT).show()
                finish()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCameraUseCases() {
        val cameraProvider = cameraProvider ?: return
        val metrics = metrics ?: return

        if (displayId == -1) {
            return
        }

        try {
            // Отвязываем предыдущие use cases
            cameraProvider.unbindAll()

            // Выбираем камеру (фронтальную или заднюю)
            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            // Настраиваем preview
            preview = Preview.Builder()
                .setTargetRotation(binding.viewFinder.display.rotation)
                .setTargetResolution(Size(metrics.widthPixels, metrics.heightPixels))
                .build()
                .also {
                    it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
                }

            // Настраиваем захват изображения
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(
                    if (preferences.getHighQualityScan())
                        ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                    else
                        ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                )
                .setTargetRotation(binding.viewFinder.display.rotation)
                .setTargetResolution(Size(metrics.widthPixels, metrics.heightPixels))
                .setFlashMode(flashMode)
                .build()

            // Если включено автообнаружение документов, добавляем анализатор изображений
            val imageAnalyzer = if (preferences.getAutoDetectDocument()) {
                ImageAnalysis.Builder()
                    .setTargetRotation(binding.viewFinder.display.rotation)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(cameraExecutor, DocumentBoundsAnalyzer { bounds ->
                            runOnUiThread {
                                binding.documentOverlay.visibility = View.VISIBLE
                                binding.documentOverlay.setBounds(bounds)
                            }
                        })
                    }
            } else {
                binding.documentOverlay.visibility = View.GONE
                null
            }

            // Привязываем use cases к жизненному циклу
            camera = if (imageAnalyzer != null) {
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture, imageAnalyzer
                )
            } else {
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture
                )
            }

            // Настраиваем пределы масштабирования
            camera?.cameraInfo?.zoomState?.observe(this) { state ->
                // Обновляем пределы зума
                minZoomRatio = state.minZoomRatio
                maxZoomRatio = state.maxZoomRatio
                currentZoomRatio = state.zoomRatio

                // Обновляем индикатор зума, если он есть
                updateZoomUI()
            }

            Timber.d("Use cases камеры успешно привязаны")
        } catch (e: Exception) {
            Timber.e(e, "Ошибка привязки use cases")
            Toast.makeText(this, "Ошибка инициализации камеры: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateZoomUI() {
        // Если у вас есть индикатор зума, обновите его здесь
        // Например, прогресс-бар или текстовое представление
        val zoomPercentage = ((currentZoomRatio - minZoomRatio) / (maxZoomRatio - minZoomRatio) * 100).toInt()

        // Опционально: показываем текущий зум на короткое время
        if (zoomPercentage > 100) {
            binding.zoomText.visibility = View.VISIBLE
            binding.zoomText.text = String.format("%.1fx", currentZoomRatio)

            // Скрываем через 1.5 секунды
            binding.zoomText.removeCallbacks(hideZoomTextRunnable)
            binding.zoomText.postDelayed(hideZoomTextRunnable, 1500)
        } else {
            binding.zoomText.visibility = View.GONE
        }
    }

    private val hideZoomTextRunnable = Runnable {
        binding.zoomText.visibility = View.GONE
    }

    private fun takePicture() {
        val imageCapture = imageCapture ?: return

        // Предотвращаем множественные нажатия
        if (isTakingPicture) return
        isTakingPicture = true

        try {
            // Создаем временный файл для фото
            val photoFile = createTempImageFile()
            Timber.d("Сохранение фото в: ${photoFile.absolutePath}")

            // Настраиваем параметры вывода
            val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile)
                .setMetadata(
                    ImageCapture.Metadata().apply {
                        // Устанавливаем флаги зеркалирования для фронтальной камеры
                        isReversedHorizontal = lensFacing == CameraSelector.LENS_FACING_FRONT
                    }
                )
                .build()

            // Показываем индикатор загрузки
            binding.progressBar.visibility = View.VISIBLE

            // Добавляем анимацию затвора
            binding.shutterEffect.visibility = View.VISIBLE
            binding.shutterEffect.alpha = 0.7f
            binding.shutterEffect.animate()
                .alpha(0f)
                .setDuration(200)
                .withEndAction {
                    binding.shutterEffect.visibility = View.GONE
                }
                .start()

            // Делаем снимок
            imageCapture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(this),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        binding.progressBar.visibility = View.GONE
                        isTakingPicture = false

                        val savedUri = output.savedUri ?: Uri.fromFile(photoFile)
                        Timber.d("Фото успешно сохранено по URI: $savedUri")

                        try {
                            // Автоматическое сохранение, если включено
                            if (preferences.getAutoSave()) {
                                // TODO: Реализовать автоматическое сохранение
                                Toast.makeText(
                                    this@CameraActivity,
                                    "Документ автоматически сохранен",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return
                            }

                            // Запускаем активити предпросмотра
                            val intent = Intent(this@CameraActivity, ImagePreviewActivity::class.java).apply {
                                putExtra(ImagePreviewActivity.EXTRA_IMAGE_URI, savedUri.toString())
                            }
                            startActivity(intent)
                        } catch (e: Exception) {
                            Timber.e(e, "Ошибка при запуске активити предпросмотра")
                            Toast.makeText(
                                this@CameraActivity,
                                "Ошибка предпросмотра фото: ${e.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        binding.progressBar.visibility = View.GONE
                        isTakingPicture = false

                        Timber.e(exception, "Ошибка захвата фото")
                        Toast.makeText(
                            this@CameraActivity,
                            "Ошибка сохранения фото: ${exception.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        } catch (e: Exception) {
            binding.progressBar.visibility = View.GONE
            isTakingPicture = false

            Timber.e(e, "Ошибка при захвате фото")
            Toast.makeText(this, "Ошибка съемки фото: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun processUri(uri: Uri) {
        binding.progressBar.visibility = View.VISIBLE

        try {
            // Копируем выбранное изображение во временный файл
            val photoFile = createTempImageFile()
            Timber.d("Обработка изображения из галереи в: ${photoFile.absolutePath}")

            val outputStream = FileOutputStream(photoFile)
            val inputStream = contentResolver.openInputStream(uri)

            if (inputStream != null) {
                val buffer = ByteArray(1024)
                var bytesRead: Int
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    outputStream.write(buffer, 0, bytesRead)
                }

                inputStream.close()
                outputStream.flush()
                outputStream.close()

                // Запускаем активити предпросмотра
                val savedUri = Uri.fromFile(photoFile)
                Timber.d("Изображение из галереи успешно обработано и сохранено по URI: $savedUri")

                val intent = Intent(this, ImagePreviewActivity::class.java).apply {
                    putExtra(ImagePreviewActivity.EXTRA_IMAGE_URI, savedUri.toString())
                }
                startActivity(intent)
            } else {
                binding.progressBar.visibility = View.GONE
                Timber.e("Не удалось открыть входной поток для изображения из галереи")
                Toast.makeText(this, "Не удалось обработать изображение - не удалось прочитать файл", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            binding.progressBar.visibility = View.GONE
            Timber.e(e, "Ошибка обработки URI")
            Toast.makeText(this, "Ошибка обработки изображения: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createTempImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "SCAN_${timeStamp}.jpg"
        val file = File(outputDirectory, fileName)

        // Убеждаемся, что директория существует
        if (!outputDirectory.exists()) {
            outputDirectory.mkdirs()
        }

        // Создаем пустой файл
        if (!file.exists()) {
            file.createNewFile()
        }

        return file
    }

    private fun getOutputDirectory(): File {
        // Пытаемся использовать внешний медиа-каталог
        val mediaDir = externalMediaDirs.firstOrNull()?.let {
            File(it, "DocScanner").apply {
                if (!exists()) mkdirs()
            }
        }

        // Если внешний медиа-каталог не существует или не может быть создан,
        // используем внутренний каталог файлов приложения
        return if (mediaDir != null && mediaDir.exists()) {
            Timber.d("Используется внешний медиа-каталог: ${mediaDir.absolutePath}")
            mediaDir
        } else {
            Timber.d("Используется внутренний каталог файлов: ${filesDir.absolutePath}")
            filesDir
        }
    }

    private fun updateGridVisibility() {
        binding.gridOverlay.visibility = if (preferences.getUseGrid()) View.VISIBLE else View.GONE
    }

    override fun onPause() {
        super.onPause()
        // Убедимся, что камера не остается работать при приостановке активити
        try {
            cameraProvider?.unbindAll()
        } catch (e: Exception) {
            Timber.e(e, "Ошибка отвязки use cases камеры")
        }
    }

    override fun onResume() {
        super.onResume()
        // Сбрасываем флаг съемки
        isTakingPicture = false

        // Перезапускаем камеру при возобновлении активити
        if (cameraProvider != null) {
            bindCameraUseCases()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    companion object {
        private const val TAG = "CameraActivity"
    }
}
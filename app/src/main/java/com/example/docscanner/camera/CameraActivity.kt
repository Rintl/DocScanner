package com.example.docscanner.camera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.example.docscanner.R
import data.AppPreferences
import com.example.docscanner.databinding.ActivityCameraBinding
import ui.preview.ImagePreviewActivity
import com.example.docscanner.ui.camera.DocumentBoundsAnalyzer
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCameraBinding
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var outputDirectory: File
    private lateinit var preferences: AppPreferences

    private var imageCapture: ImageCapture? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var flashMode = ImageCapture.FLASH_MODE_OFF
    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null

    private var isTakingPicture = false

    // Launch gallery to pick image
    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { processUri(it) }
    }

    // Request camera permission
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

        // Request necessary permissions
        requestRequiredPermissions()

        // Setup UI buttons
        setupUI()
    }

    private fun requestRequiredPermissions() {
        val permissionsToRequest = mutableListOf(
            Manifest.permission.CAMERA
        )

        // Add storage permissions based on Android version
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            permissionsToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        // Check if any permissions need to be requested
        val permissionsToRequestFiltered = permissionsToRequest.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (permissionsToRequestFiltered.isNotEmpty()) {
            requestPermissions.launch(permissionsToRequestFiltered.toTypedArray())
        } else {
            // All permissions already granted
            startCamera()
        }
    }

    private fun setupUI() {
        // Capture button
        binding.captureButton.setOnClickListener {
            if (!isTakingPicture) {
                takePicture()
            }
        }

        // Camera switch button
        binding.switchCameraButton.setOnClickListener {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
            // Restart camera with new camera
            bindCameraUseCases()
        }

        // Flash button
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
            // Update flash settings
            imageCapture?.flashMode = flashMode
        }

        // Gallery button
        binding.galleryButton.setOnClickListener {
            pickImage.launch("image/*")
        }

        // Back button
        binding.backButton.setOnClickListener {
            finish()
        }

        // Enable/disable grid
        updateGridVisibility()
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            try {
                // Get camera provider
                cameraProvider = cameraProviderFuture.get()

                // Setup camera parameters
                lensFacing = CameraSelector.LENS_FACING_BACK

                // Initialize flash mode
                flashMode = if (preferences.getUseFlash()) {
                    binding.flashButton.setImageResource(R.drawable.ic_flash_on)
                    ImageCapture.FLASH_MODE_ON
                } else {
                    binding.flashButton.setImageResource(R.drawable.ic_flash_off)
                    ImageCapture.FLASH_MODE_OFF
                }

                // Bind camera use cases
                bindCameraUseCases()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start camera: ${e.message}", e)
                Toast.makeText(this, "Failed to start camera: ${e.message}", Toast.LENGTH_SHORT).show()
                finish()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCameraUseCases() {
        val cameraProvider = cameraProvider ?: return

        try {
            // Unbind previous use cases
            cameraProvider.unbindAll()

            // Select camera (front or back)
            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            // Setup preview
            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
                }

            // Setup image capture
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(
                    if (preferences.getHighQualityScan())
                        ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                    else
                        ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                )
                .setTargetRotation(binding.viewFinder.display.rotation)
                .setFlashMode(flashMode)
                .build()

            // If auto document detection enabled, add image analyzer
            val imageAnalyzer = if (preferences.getAutoDetectDocument()) {
                ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(cameraExecutor, DocumentBoundsAnalyzer { bounds ->
                            runOnUiThread {
                                binding.documentOverlay.setBounds(bounds)
                            }
                        })
                    }
            } else null

            // Bind use cases to lifecycle
            camera = if (imageAnalyzer != null) {
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture, imageAnalyzer
                )
            } else {
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture
                )
            }

            Log.d(TAG, "Camera use cases bound successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Use case binding failed: ${e.message}", e)
            Toast.makeText(this, "Failed to initialize camera: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun takePicture() {
        val imageCapture = imageCapture ?: return

        // Prevent multiple taps
        if (isTakingPicture) return
        isTakingPicture = true

        try {
            // Create temp file for photo
            val photoFile = createTempImageFile()
            Log.d(TAG, "Saving photo to: ${photoFile.absolutePath}")

            // Setup output options
            val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

            // Show loading indicator
            binding.progressBar.visibility = View.VISIBLE

            // Take picture
            imageCapture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(this),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        binding.progressBar.visibility = View.GONE
                        isTakingPicture = false

                        val savedUri = output.savedUri ?: Uri.fromFile(photoFile)
                        Log.d(TAG, "Photo saved successfully at URI: $savedUri")

                        try {
                            // Launch preview activity
                            val intent = Intent(this@CameraActivity, ImagePreviewActivity::class.java).apply {
                                putExtra(ImagePreviewActivity.EXTRA_IMAGE_URI, savedUri.toString())
                            }
                            startActivity(intent)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error starting preview activity: ${e.message}", e)
                            Toast.makeText(
                                this@CameraActivity,
                                "Error previewing photo: ${e.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        binding.progressBar.visibility = View.GONE
                        isTakingPicture = false

                        Log.e(TAG, "Photo capture failed: ${exception.message}", exception)
                        Toast.makeText(
                            this@CameraActivity,
                            "Error saving photo: ${exception.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        } catch (e: Exception) {
            binding.progressBar.visibility = View.GONE
            isTakingPicture = false

            Log.e(TAG, "Error during photo capture: ${e.message}", e)
            Toast.makeText(this, "Error taking photo: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun processUri(uri: Uri) {
        binding.progressBar.visibility = View.VISIBLE

        try {
            // Copy selected image to temp file
            val photoFile = createTempImageFile()
            Log.d(TAG, "Processing image from gallery to: ${photoFile.absolutePath}")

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

                // Launch preview activity
                val savedUri = Uri.fromFile(photoFile)
                Log.d(TAG, "Gallery image processed successfully to URI: $savedUri")

                val intent = Intent(this, ImagePreviewActivity::class.java).apply {
                    putExtra(ImagePreviewActivity.EXTRA_IMAGE_URI, savedUri.toString())
                }
                startActivity(intent)
            } else {
                binding.progressBar.visibility = View.GONE
                Log.e(TAG, "Failed to open input stream for gallery image")
                Toast.makeText(this, "Failed to process image - couldn't read file", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            binding.progressBar.visibility = View.GONE
            Log.e(TAG, "Error processing URI: ${e.message}", e)
            Toast.makeText(this, "Error processing image: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createTempImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "SCAN_${timeStamp}.jpg"
        val file = File(outputDirectory, fileName)

        // Ensure directory exists
        if (!outputDirectory.exists()) {
            outputDirectory.mkdirs()
        }

        // Create empty file
        if (!file.exists()) {
            file.createNewFile()
        }

        return file
    }

    private fun getOutputDirectory(): File {
        // Try to use the external media directory first
        val mediaDir = externalMediaDirs.firstOrNull()?.let {
            File(it, "DocScanner").apply {
                if (!exists()) mkdirs()
            }
        }

        // If external media directory doesn't exist or can't be created,
        // fall back to app's internal files directory
        return if (mediaDir != null && mediaDir.exists()) {
            Log.d(TAG, "Using external media directory: ${mediaDir.absolutePath}")
            mediaDir
        } else {
            Log.d(TAG, "Using internal files directory: ${filesDir.absolutePath}")
            filesDir
        }
    }

    private fun updateGridVisibility() {
        binding.gridOverlay.visibility = if (preferences.getUseGrid()) View.VISIBLE else View.GONE
    }

    override fun onPause() {
        super.onPause()
        // Make sure we don't leave the camera running when paused
        try {
            cameraProvider?.unbindAll()
        } catch (e: Exception) {
            Log.e(TAG, "Error unbinding camera use cases: ${e.message}")
        }
    }

    override fun onResume() {
        super.onResume()
        // Reset taking picture flag
        isTakingPicture = false

        // Restart camera when activity resumes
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
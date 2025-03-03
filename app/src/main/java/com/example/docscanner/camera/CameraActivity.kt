package com.example.docscanner.camera

import android.content.Intent
import android.net.Uri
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
import com.example.docscanner.data.AppPreferences
import com.example.docscanner.databinding.ActivityCameraBinding
import com.example.docscanner.preview.ImagePreviewActivity
import com.example.docscanner.ui.camera.DocumentBoundsAnalyzer
import java.io.File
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

    // Launch gallery to pick image
    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { processUri(it) }
    }

    // Request camera permission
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

        // Request camera permission
        requestCameraPermission.launch(android.Manifest.permission.CAMERA)

        // Setup UI buttons
        setupUI()
    }

    private fun setupUI() {
        // Capture button
        binding.captureButton.setOnClickListener {
            takePicture()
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
                Toast.makeText(this, "Failed to start camera", Toast.LENGTH_SHORT).show()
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
        } catch (e: Exception) {
            Log.e(TAG, "Use case binding failed: ${e.message}", e)
            Toast.makeText(this, "Failed to initialize camera", Toast.LENGTH_SHORT).show()
        }
    }

    private fun takePicture() {
        val imageCapture = imageCapture ?: return

        // Create temp file for photo
        val photoFile = createTempImageFile()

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

                    val savedUri = output.savedUri ?: Uri.fromFile(photoFile)

                    // Launch preview activity
                    val intent = Intent(this@CameraActivity, ImagePreviewActivity::class.java).apply {
                        putExtra(ImagePreviewActivity.EXTRA_IMAGE_URI, savedUri.toString())
                    }
                    startActivity(intent)
                }

                override fun onError(exception: ImageCaptureException) {
                    binding.progressBar.visibility = View.GONE
                    Log.e(TAG, "Photo capture failed: ${exception.message}", exception)
                    Toast.makeText(
                        this@CameraActivity,
                        "Error saving photo: ${exception.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    private fun processUri(uri: Uri) {
        try {
            // Copy selected image to temp file
            val photoFile = createTempImageFile()
            val outputStream = contentResolver.openOutputStream(Uri.fromFile(photoFile))
            val inputStream = contentResolver.openInputStream(uri)

            if (inputStream != null && outputStream != null) {
                inputStream.copyTo(outputStream)
                inputStream.close()
                outputStream.close()

                // Launch preview activity
                val savedUri = Uri.fromFile(photoFile)
                val intent = Intent(this, ImagePreviewActivity::class.java).apply {
                    putExtra(ImagePreviewActivity.EXTRA_IMAGE_URI, savedUri.toString())
                }
                startActivity(intent)
            } else {
                Toast.makeText(this, "Failed to process image", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing URI: ${e.message}", e)
            Toast.makeText(this, "Error processing image", Toast.LENGTH_SHORT).show()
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
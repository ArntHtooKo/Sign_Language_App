package com.example.signlanguageapp.ui.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.signlanguageapp.R
import com.example.signlanguageapp.databinding.ActivityMainBinding
import com.example.signlanguageapp.ui.viewmodel.MainViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.IOException

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private var currentMode: String = "LIVE_CAMERA"
    private var cameraProvider: ProcessCameraProvider? = null
    private var vibrator: Vibrator? = null

    companion object {
        private const val CAMERA_PERMISSION_REQUEST_CODE = 100
        private const val STORAGE_PERMISSION_REQUEST_CODE = 101
    }

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { processUploadedImage(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Keep screen on during recognition
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
        currentMode = intent.getStringExtra("MODE") ?: "LIVE_CAMERA"

        setupUI()
        setupObservers()

        when (currentMode) {
            "LIVE_CAMERA" -> requestCameraPermission()
            "UPLOAD_IMAGE" -> {
                binding.cameraPreview.visibility = View.GONE
                binding.overlayView.visibility = View.GONE
                checkStoragePermissionAndPickImage()
            }
        }
    }

    private fun setupUI() {
        // Toggle continuous mode
        binding.btnContinuousMode.setOnClickListener {
            viewModel.toggleContinuousMode()
        }

        // Capture button for single prediction
        binding.btnCapture.setOnClickListener {
            captureAndPredict()
            vibrateShort()
        }

        // Upload image button
        binding.btnUploadImage.setOnClickListener {
            checkStoragePermissionAndPickImage()
        }

        // Sentence builder actions
        binding.btnAddToSentence.setOnClickListener {
            viewModel.currentPrediction.value?.let { prediction ->
                if (prediction.confidence >= 50f && prediction.label != "UNKNOWN") {
                    viewModel.addToSentence(prediction.label)
                    vibrateShort()
                }
            }
        }

        binding.btnClearSentence.setOnClickListener {
            viewModel.clearSentence()
        }

        binding.btnSaveSentence.setOnClickListener {
            viewModel.saveSentence()
            Toast.makeText(this, "Sentence saved!", Toast.LENGTH_SHORT).show()
            vibrateShort()
        }

        binding.btnBackspace.setOnClickListener {
            viewModel.removeLastFromSentence()
        }

        // History button
        binding.btnHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        // Learning mode button
        binding.btnLearning.setOnClickListener {
            startActivity(Intent(this, LearningActivity::class.java))
        }
    }

    private fun setupObservers() {
        // Observe predictions
        viewModel.currentPrediction.observe(this) { prediction ->
            updatePredictionUI(prediction)
        }

        // Observe continuous mode state
        lifecycleScope.launch {
            viewModel.continuousMode.collectLatest { isEnabled ->
                updateContinuousModeUI(isEnabled)
                if (isEnabled) {
                    startContinuousRecognition()
                } else {
                    viewModel.stopContinuousRecognition()
                }
            }
        }

        // Observe processing state
        lifecycleScope.launch {
            viewModel.isProcessing.collectLatest { isProcessing ->
                binding.progressBar.visibility = if (isProcessing) View.VISIBLE else View.GONE
            }
        }

        // Observe sentence builder
        lifecycleScope.launch {
            viewModel.sentenceBuilder.collectLatest { letters ->
                binding.tvSentence.text = if (letters.isEmpty()) {
                    "Build a sentence..."
                } else {
                    letters.joinToString("")
                }
                binding.sentenceBuilderCard.visibility =
                    if (letters.isNotEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun updatePredictionUI(prediction: com.example.signlanguageapp.data.model.Prediction) {
        binding.tvPrediction.text = prediction.label
        binding.tvConfidence.text = String.format("%.1f%% confidence", prediction.confidence)

        // Update confidence indicator
        binding.confidenceIndicator.progress = prediction.confidence.toInt()

        // Color based on confidence
        val color = when {
            prediction.confidence >= 80 -> ContextCompat.getColor(this, R.color.confidence_high)
            prediction.confidence >= 50 -> ContextCompat.getColor(this, R.color.confidence_medium)
            else -> ContextCompat.getColor(this, R.color.confidence_low)
        }
        binding.confidenceIndicator.setIndicatorColor(color)

        // Show/hide prediction card
        binding.predictionCard.visibility = View.VISIBLE

        // Vibrate on high confidence
        if (prediction.confidence >= 70f) {
            vibrateShort()
        }
    }

    private fun updateContinuousModeUI(isEnabled: Boolean) {
        binding.btnContinuousMode.text = if (isEnabled) "Stop Continuous" else "Start Continuous"
        binding.btnContinuousMode.icon = ContextCompat.getDrawable(
            this,
            if (isEnabled) R.drawable.ic_stop else R.drawable.ic_play
        )

        binding.btnCapture.isEnabled = !isEnabled
        binding.btnAddToSentence.isEnabled = !isEnabled
    }

    private fun startContinuousRecognition() {
        viewModel.startContinuousRecognition {
            try {
                val bitmap = binding.cameraPreview.bitmap ?: return@startContinuousRecognition null
                val roi = Bitmap.createBitmap(
                    bitmap,
                    binding.overlayView.roiX,
                    binding.overlayView.roiY,
                    binding.overlayView.roiSize,
                    binding.overlayView.roiSize
                )
                roi
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun captureAndPredict() {
        try {
            val bitmap = binding.cameraPreview.bitmap ?: return
            val roiBitmap = Bitmap.createBitmap(
                bitmap,
                binding.overlayView.roiX,
                binding.overlayView.roiY,
                binding.overlayView.roiSize,
                binding.overlayView.roiSize
            )
            viewModel.processBitmap(roiBitmap, "LIVE_CAMERA", saveToDatabase = true)
        } catch (e: Exception) {
            Toast.makeText(this, "Error capturing image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkStoragePermissionAndPickImage() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(this, permission)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(permission), STORAGE_PERMISSION_REQUEST_CODE)
        } else {
            imagePickerLauncher.launch("image/*")
        }
    }

    private fun processUploadedImage(uri: Uri) {
        try {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(contentResolver, uri)
                ImageDecoder.decodeBitmap(source).copy(Bitmap.Config.ARGB_8888, true)
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(contentResolver, uri)
            }

            viewModel.processBitmap(bitmap, "UPLOAD_IMAGE", saveToDatabase = true)

        } catch (e: IOException) {
            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_PERMISSION_REQUEST_CODE
            )
        } else {
            startCamera()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            CAMERA_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    startCamera()
                } else {
                    Toast.makeText(this, "Camera permission is required", Toast.LENGTH_LONG).show()
                    finish()
                }
            }
            STORAGE_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    imagePickerLauncher.launch("image/*")
                } else {
                    Toast.makeText(this, "Storage permission required", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            cameraProvider = cameraProviderFuture.get()

            binding.cameraPreview.scaleType = PreviewView.ScaleType.FILL_CENTER
            binding.cameraPreview.implementationMode = PreviewView.ImplementationMode.COMPATIBLE

            val preview = Preview.Builder()
                .setTargetRotation(binding.cameraPreview.display.rotation)
                .build()

            preview.setSurfaceProvider(binding.cameraPreview.surfaceProvider)

            try {
                cameraProvider?.unbindAll()
                cameraProvider?.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    preview
                )
            } catch (e: Exception) {
                Toast.makeText(this, "Failed to start camera", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun vibrateShort() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(50)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        cameraProvider?.unbindAll()
    }
}
package com.example.signlanguageapp.ml

import android.content.Context
import android.graphics.Bitmap
import com.example.signlanguageapp.data.model.Prediction
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

class SignLanguageClassifier(context: Context) {

    private val interpreter: Interpreter

    private val labels = listOf(
        "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M",
        "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z", "UNKNOWN"
    )

    companion object {
        private const val MODEL_FILE = "sign_language_model.tflite"
        private const val INPUT_SIZE = 224
    }

    init {
        val options = Interpreter.Options().apply {
            setNumThreads(4)
        }

        interpreter = try {
            Interpreter(loadModelFile(context), options)
        } catch (e: Exception) {
            throw IllegalStateException("Failed to load TensorFlow Lite model", e)
        }

        // Log model information
        logModelInfo()
    }

    private fun loadModelFile(context: Context): ByteBuffer {
        val assetFileDescriptor = context.assets.openFd(MODEL_FILE)
        val fileInputStream = FileInputStream(assetFileDescriptor.fileDescriptor)
        val fileChannel = fileInputStream.channel
        return fileChannel.map(
            FileChannel.MapMode.READ_ONLY,
            assetFileDescriptor.startOffset,
            assetFileDescriptor.declaredLength
        )
    }

    private fun logModelInfo() {
        try {
            val inputShape = interpreter.getInputTensor(0).shape()
            val outputShape = interpreter.getOutputTensor(0).shape()
            println("SignLanguageClassifier - Input: ${inputShape.contentToString()}, Output: ${outputShape.contentToString()}")
        } catch (e: Exception) {
            println("SignLanguageClassifier - Error getting model info: ${e.message}")
        }
    }

    fun classify(bitmap: Bitmap): Prediction {
        // Resize bitmap to model input size
        val resized = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true)

        // Prepare input array [1, 224, 224, 3]
        val input = Array(1) { Array(INPUT_SIZE) { Array(INPUT_SIZE) { FloatArray(3) } } }

        // Normalize pixel values to 0-1
        for (y in 0 until INPUT_SIZE) {
            for (x in 0 until INPUT_SIZE) {
                val pixel = resized.getPixel(x, y)
                input[0][y][x][0] = ((pixel shr 16) and 0xFF) / 255.0f
                input[0][y][x][1] = ((pixel shr 8) and 0xFF) / 255.0f
                input[0][y][x][2] = (pixel and 0xFF) / 255.0f
            }
        }

        // Run inference
        val output = Array(1) { FloatArray(labels.size) }
        interpreter.run(input, output)

        // Process results
        val predictions = output[0].mapIndexed { index, confidence ->
            Pair(labels[index], confidence)
        }.sortedByDescending { it.second }

        val topIndex = output[0].indices.maxByOrNull { output[0][it] } ?: 0
        val topLabel = labels[topIndex]
        val topConfidence = output[0][topIndex] * 100

        return Prediction(
            label = topLabel,
            confidence = topConfidence,
            topPredictions = predictions.take(5),
            timestamp = System.currentTimeMillis()
        )
    }

    fun close() {
        interpreter.close()
    }
}
package com.example.signlanguageapp.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.signlanguageapp.data.local.AppDatabase
import com.example.signlanguageapp.data.local.PredictionEntity
import com.example.signlanguageapp.data.model.Prediction
import com.example.signlanguageapp.data.repository.SignLanguageRepository
import com.example.signlanguageapp.ml.SignLanguageClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SignLanguageRepository
    private val classifier: SignLanguageClassifier

    private val _currentPrediction = MutableLiveData<Prediction>()
    val currentPrediction: LiveData<Prediction> = _currentPrediction

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _continuousMode = MutableStateFlow(false)
    val continuousMode: StateFlow<Boolean> = _continuousMode.asStateFlow()

    private val _sentenceBuilder = MutableStateFlow<List<String>>(emptyList())
    val sentenceBuilder: StateFlow<List<String>> = _sentenceBuilder.asStateFlow()

    private var continuousJob: Job? = null

    init {
        val database = AppDatabase.getDatabase(application)
        repository = SignLanguageRepository(database)
        classifier = SignLanguageClassifier(application)
    }

    fun toggleContinuousMode() {
        _continuousMode.value = !_continuousMode.value
    }

    fun startContinuousRecognition(getBitmap: () -> Bitmap?) {
        if (continuousJob?.isActive == true) return

        continuousJob = viewModelScope.launch(Dispatchers.Default) {
            while (_continuousMode.value) {
                val bitmap = getBitmap()
                if (bitmap != null) {
                    processBitmap(bitmap, "LIVE_CAMERA", saveToDatabase = false)
                }
                delay(500) // Process every 500ms
            }
        }
    }

    fun stopContinuousRecognition() {
        continuousJob?.cancel()
        continuousJob = null
    }

    fun processBitmap(
        bitmap: Bitmap,
        mode: String = "LIVE_CAMERA",
        saveToDatabase: Boolean = true
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            _isProcessing.value = true

            try {
                val prediction = classifier.classify(bitmap)
                _currentPrediction.postValue(prediction)

                if (saveToDatabase && prediction.confidence >= 0.5f) {
                    repository.savePrediction(
                        PredictionEntity(
                            label = prediction.label,
                            confidence = prediction.confidence,
                            timestamp = System.currentTimeMillis(),
                            mode = mode
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun addToSentence(letter: String) {
        val current = _sentenceBuilder.value.toMutableList()
        current.add(letter)
        _sentenceBuilder.value = current
    }

    fun removeLastFromSentence() {
        val current = _sentenceBuilder.value.toMutableList()
        if (current.isNotEmpty()) {
            current.removeAt(current.size - 1)
            _sentenceBuilder.value = current
        }
    }

    fun clearSentence() {
        _sentenceBuilder.value = emptyList()
    }

    fun saveSentence() {
        viewModelScope.launch {
            val sentence = _sentenceBuilder.value.joinToString("")
            if (sentence.isNotEmpty()) {
                repository.saveSentence(sentence)
                clearSentence()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopContinuousRecognition()
        classifier.close()
    }
}

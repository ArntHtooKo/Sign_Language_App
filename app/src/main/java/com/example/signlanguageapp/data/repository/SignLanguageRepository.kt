package com.example.signlanguageapp.data.repository

import com.example.signlanguageapp.data.local.AppDatabase
import com.example.signlanguageapp.data.local.PredictionEntity
import com.example.signlanguageapp.data.local.SentenceEntity
import com.example.signlanguageapp.data.model.UserStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class SignLanguageRepository(private val database: AppDatabase) {

    private val predictionDao = database.predictionDao()
    private val sentenceDao = database.sentenceDao()

    // Prediction History
    fun getAllPredictions(): Flow<List<PredictionEntity>> =
        predictionDao.getAllPredictions()

    fun getRecentPredictions(limit: Int = 50): Flow<List<PredictionEntity>> =
        predictionDao.getRecentPredictions(limit)

    suspend fun savePrediction(prediction: PredictionEntity) {
        predictionDao.insertPrediction(prediction)
    }

    suspend fun clearHistory() {
        predictionDao.clearHistory()
    }

    // Sentence Builder
    fun getAllSentences(): Flow<List<SentenceEntity>> =
        sentenceDao.getAllSentences()

    suspend fun saveSentence(sentence: String) {
        sentenceDao.insertSentence(SentenceEntity(sentence = sentence))
    }

    suspend fun deleteSentence(sentence: SentenceEntity) {
        sentenceDao.deleteSentence(sentence)
    }

    suspend fun clearSentences() {
        sentenceDao.clearAll()
    }

    // User Statistics
    suspend fun getUserStats(): UserStats {
        val totalCount = predictionDao.getTotalCount()
        val avgConfidence = predictionDao.getAverageConfidence() ?: 0f
        val mostCommon = predictionDao.getMostCommonSign() ?: ""

        val predictions = predictionDao.getAllPredictions().first()
        val signsLearned = predictions
            .filter { it.confidence >= 0.7f }
            .map { it.label }
            .toSet()

        return UserStats(
            totalPredictions = totalCount,
            averageConfidence = avgConfidence,
            mostCommonSign = mostCommon,
            signsLearned = signsLearned
        )
    }
}
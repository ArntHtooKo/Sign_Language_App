package com.example.signlanguageapp.data.model

data class Prediction(
    val label: String,
    val confidence: Float,
    val topPredictions: List<Pair<String, Float>> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

data class SignReference(
    val letter: String,
    val description: String,
    val imageName: String,
    val tips: String
)

data class UserStats(
    val totalPredictions: Int = 0,
    val averageConfidence: Float = 0f,
    val mostCommonSign: String = "",
    val learningStreak: Int = 0,
    val signsLearned: Set<String> = emptySet()
)
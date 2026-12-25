package com.example.signlanguageapp.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "prediction_history")
data class PredictionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val label: String,
    val confidence: Float,
    val timestamp: Long = System.currentTimeMillis(),
    val mode: String // "LIVE_CAMERA" or "UPLOAD_IMAGE"
)

@Entity(tableName = "sentence_builder")
data class SentenceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sentence: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface PredictionDao {
    @Query("SELECT * FROM prediction_history ORDER BY timestamp DESC")
    fun getAllPredictions(): Flow<List<PredictionEntity>>

    @Query("SELECT * FROM prediction_history ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentPredictions(limit: Int = 50): Flow<List<PredictionEntity>>

    @Insert
    suspend fun insertPrediction(prediction: PredictionEntity)

    @Query("DELETE FROM prediction_history")
    suspend fun clearHistory()

    @Query("SELECT COUNT(*) FROM prediction_history")
    suspend fun getTotalCount(): Int

    @Query("SELECT AVG(confidence) FROM prediction_history")
    suspend fun getAverageConfidence(): Float?

    @Query("SELECT label FROM prediction_history GROUP BY label ORDER BY COUNT(*) DESC LIMIT 1")
    suspend fun getMostCommonSign(): String?
}

@Dao
interface SentenceDao {
    @Query("SELECT * FROM sentence_builder ORDER BY timestamp DESC")
    fun getAllSentences(): Flow<List<SentenceEntity>>

    @Insert
    suspend fun insertSentence(sentence: SentenceEntity)

    @Delete
    suspend fun deleteSentence(sentence: SentenceEntity)

    @Query("DELETE FROM sentence_builder")
    suspend fun clearAll()
}

@Database(
    entities = [PredictionEntity::class, SentenceEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun predictionDao(): PredictionDao
    abstract fun sentenceDao(): SentenceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: android.content.Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sign_language_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

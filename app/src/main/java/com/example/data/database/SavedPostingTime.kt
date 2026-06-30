package com.example.data.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_posting_times")
data class SavedPostingTime(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int, // 0 to 23
    val title: String, // e.g., "Post Recette", "Tuto Beauté"
    val daysOfWeek: String, // e.g., "Lun, Mer, Ven" or "Tous les jours"
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface SavedPostingTimeDao {
    @Query("SELECT * FROM saved_posting_times ORDER BY hour ASC")
    fun getAllSavedTimes(): Flow<List<SavedPostingTime>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedTime(savedTime: SavedPostingTime): Long

    @Query("DELETE FROM saved_posting_times WHERE id = :id")
    suspend fun deleteSavedTimeById(id: Int)

    @Query("DELETE FROM saved_posting_times")
    suspend fun clearAllSavedTimes()
}

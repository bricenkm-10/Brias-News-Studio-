package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BoostDraftDao {
    @Query("SELECT * FROM boost_drafts ORDER BY timestamp DESC")
    fun getAllDrafts(): Flow<List<BoostDraft>>

    @Query("SELECT * FROM boost_drafts WHERE isBookmarked = 1 ORDER BY timestamp DESC")
    fun getBookmarkedDrafts(): Flow<List<BoostDraft>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDraft(draft: BoostDraft): Long

    @Update
    suspend fun updateDraft(draft: BoostDraft)

    @Query("DELETE FROM boost_drafts WHERE id = :id")
    suspend fun deleteDraftById(id: Int)

    @Query("DELETE FROM boost_drafts")
    suspend fun clearAllDrafts()
}

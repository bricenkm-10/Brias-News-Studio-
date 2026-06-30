package com.example.data.database

import kotlinx.coroutines.flow.Flow

class BoostDraftRepository(
    private val boostDraftDao: BoostDraftDao,
    private val savedPostingTimeDao: SavedPostingTimeDao
) {
    val allDrafts: Flow<List<BoostDraft>> = boostDraftDao.getAllDrafts()
    val bookmarkedDrafts: Flow<List<BoostDraft>> = boostDraftDao.getBookmarkedDrafts()

    val allSavedTimes: Flow<List<SavedPostingTime>> = savedPostingTimeDao.getAllSavedTimes()

    suspend fun insert(draft: BoostDraft): Long {
        return boostDraftDao.insertDraft(draft)
    }

    suspend fun update(draft: BoostDraft) {
        boostDraftDao.updateDraft(draft)
    }

    suspend fun deleteById(id: Int) {
        boostDraftDao.deleteDraftById(id)
    }

    suspend fun clearAll() {
        boostDraftDao.clearAllDrafts()
    }

    suspend fun insertSavedTime(savedTime: SavedPostingTime): Long {
        return savedPostingTimeDao.insertSavedTime(savedTime)
    }

    suspend fun deleteSavedTimeById(id: Int) {
        savedPostingTimeDao.deleteSavedTimeById(id)
    }

    suspend fun clearAllSavedTimes() {
        savedPostingTimeDao.clearAllSavedTimes()
    }
}

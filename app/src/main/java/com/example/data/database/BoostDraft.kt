package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "boost_drafts")
data class BoostDraft(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val niche: String,
    val mood: String,
    val caption: String, // Stored as caption1|||caption2|||caption3
    val hashtags: String, // comma-separated or space-separated
    val bestTimes: String, // comma-separated posting hours
    val explanation: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isBookmarked: Boolean = false
) {
    fun getCaptionList(): List<String> {
        if (caption.isBlank()) return emptyList()
        return caption.split("|||").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun getHashtagList(): List<String> {
        if (hashtags.isBlank()) return emptyList()
        return hashtags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun getBestTimesList(): List<String> {
        if (bestTimes.isBlank()) return emptyList()
        return bestTimes.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }
}

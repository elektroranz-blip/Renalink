package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaType
import com.example.domain.model.Platform

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceUrl: String,
    val platform: Platform,
    val mediaTitle: String,
    val creator: String? = null,
    val mediaType: MediaType? = null,
    val status: DownloadStatus,
    val detailNote: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

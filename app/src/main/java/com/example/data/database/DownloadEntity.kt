package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaCategory
import com.example.domain.model.MediaType
import com.example.domain.model.Platform

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val sourceUrl: String,
    val downloadUrl: String,
    val fileName: String,
    val displayTitle: String,
    val creator: String?,
    val platform: Platform,
    val mediaType: MediaType,
    val category: MediaCategory,
    val status: DownloadStatus,
    val progress: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val fileSizeBytes: Long = 0L,
    val durationSeconds: Long? = null,
    val qualityLabel: String = "",
    val mimeType: String = "",
    val thumbnailUrl: String? = null,
    val localUri: String? = null,
    val localPath: String? = null,
    val partialFilePath: String? = null,
    val supportsRangeResume: Boolean = false,
    val extractAudioFromVideo: Boolean = false,
    val galleryUrlsJson: String? = null,
    val errorMessage: String? = null,
    val workRequestId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.TypeConverter
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaCategory
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import kotlinx.coroutines.flow.Flow

class RenalinkTypeConverters {
    @TypeConverter
    fun fromPlatform(value: Platform?): String? = value?.name

    @TypeConverter
    fun toPlatform(value: String?): Platform? = value?.let { Platform.fromNameOrDefault(it) }

    @TypeConverter
    fun fromMediaType(value: MediaType?): String? = value?.name

    @TypeConverter
    fun toMediaType(value: String?): MediaType? = value?.let { MediaType.fromNameOrDefault(it) }

    @TypeConverter
    fun fromMediaCategory(value: MediaCategory): String = value.name

    @TypeConverter
    fun toMediaCategory(value: String): MediaCategory =
        MediaCategory.entries.firstOrNull { it.name == value } ?: MediaCategory.DIRECT_VIDEO

    @TypeConverter
    fun fromDownloadStatus(value: DownloadStatus): String = value.name

    @TypeConverter
    fun toDownloadStatus(value: String): DownloadStatus = DownloadStatus.fromNameOrDefault(value)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAllDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status = 'COMPLETED' ORDER BY completedAt DESC, createdAt DESC")
    fun observeCompletedDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status IN ('QUEUED', 'DOWNLOADING', 'PAUSED', 'CONVERTING', 'FAILED') ORDER BY createdAt DESC")
    fun observeQueueDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status = 'COMPLETED' ORDER BY completedAt DESC LIMIT :limit")
    fun observeRecentCompleted(limit: Int = 5): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadEntity)

    @Query(
        """
        UPDATE downloads 
        SET status = :status, 
            progress = :progress, 
            downloadedBytes = :downloadedBytes, 
            totalBytes = :totalBytes,
            supportsRangeResume = :supportsRangeResume,
            errorMessage = :errorMessage
        WHERE id = :id
        """
    )
    suspend fun updateProgress(
        id: String,
        status: DownloadStatus,
        progress: Int,
        downloadedBytes: Long,
        totalBytes: Long,
        supportsRangeResume: Boolean,
        errorMessage: String?
    )

    @Query("UPDATE downloads SET status = :status, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateStatus(id: String, status: DownloadStatus, errorMessage: String? = null)

    @Query("UPDATE downloads SET workRequestId = :workId WHERE id = :id")
    suspend fun updateWorkRequestId(id: String, workId: String?)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COALESCE(SUM(fileSizeBytes), 0) FROM downloads WHERE status = 'COMPLETED'")
    fun observeTotalCompletedBytes(): Flow<Long>
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY timestamp DESC")
    fun observeAllHistory(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: HistoryEntity): Long

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

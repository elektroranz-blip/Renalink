package com.example.downloader

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.database.DownloadDao
import com.example.data.database.DownloadEntity
import com.example.data.database.HistoryDao
import com.example.data.database.HistoryEntity
import com.example.domain.model.DownloadOption
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaCategory
import com.example.domain.model.MediaPreview
import com.example.utils.FormatUtils
import com.example.worker.MediaDownloadWorker
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.File
import java.util.UUID

class DownloadOrchestrator(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val historyDao: HistoryDao,
    private val moshi: Moshi
) {
    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    suspend fun enqueueDownload(
        preview: MediaPreview,
        option: DownloadOption,
        wifiOnly: Boolean
    ): String {
        val id = UUID.randomUUID().toString()
        val safeBase = FormatUtils.sanitizeFilename(preview.title)
        val fileName = "${safeBase}.${option.formatExt}"

        val galleryJson = if (option.galleryUrls.size > 1) {
            val type = Types.newParameterizedType(List::class.java, String::class.java)
            moshi.adapter<List<String>>(type).toJson(option.galleryUrls)
        } else null

        val entity = DownloadEntity(
            id = id,
            sourceUrl = preview.sourceUrl,
            downloadUrl = option.downloadUrl,
            fileName = fileName,
            displayTitle = preview.title,
            creator = preview.creator,
            platform = preview.platform,
            mediaType = option.mediaType,
            category = MediaCategory.resolve(preview.platform, option.mediaType),
            status = DownloadStatus.QUEUED,
            progress = 0,
            downloadedBytes = 0L,
            totalBytes = option.estimatedSizeBytes ?: -1L,
            durationSeconds = preview.durationSeconds,
            qualityLabel = option.qualityLabel,
            thumbnailUrl = preview.thumbnailUrl,
            extractAudioFromVideo = option.extractAudioFromVideo,
            galleryUrlsJson = galleryJson
        )

        downloadDao.upsert(entity)
        enqueueWorker(id, wifiOnly)
        return id
    }

    suspend fun pauseDownload(id: String) {
        downloadDao.updateStatus(id, DownloadStatus.PAUSED, null)
        workManager.cancelUniqueWork(uniqueWorkName(id))
    }

    suspend fun resumeDownload(id: String, wifiOnly: Boolean) {
        val entity = downloadDao.getById(id) ?: return
        if (entity.status == DownloadStatus.PAUSED || entity.status == DownloadStatus.FAILED) {
            downloadDao.updateStatus(id, DownloadStatus.QUEUED, null)
            enqueueWorker(id, wifiOnly)
        }
    }

    suspend fun retryDownload(id: String, wifiOnly: Boolean) {
        val entity = downloadDao.getById(id) ?: return
        downloadDao.upsert(
            entity.copy(
                status = DownloadStatus.QUEUED,
                errorMessage = null
            )
        )
        enqueueWorker(id, wifiOnly)
    }

    suspend fun cancelDownload(id: String) {
        val entity = downloadDao.getById(id)
        downloadDao.updateStatus(id, DownloadStatus.CANCELLED, null)
        workManager.cancelUniqueWork(uniqueWorkName(id))
        entity?.partialFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        if (entity != null) {
            historyDao.insert(
                HistoryEntity(
                    sourceUrl = entity.sourceUrl,
                    platform = entity.platform,
                    mediaTitle = entity.displayTitle,
                    creator = entity.creator,
                    mediaType = entity.mediaType,
                    status = DownloadStatus.CANCELLED,
                    detailNote = "Cancelled by user",
                    timestamp = System.currentTimeMillis()
                )
            )
            downloadDao.deleteById(id)
        }
    }

    private suspend fun enqueueWorker(downloadId: String, wifiOnly: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<MediaDownloadWorker>()
            .setInputData(workDataOf(MediaDownloadWorker.KEY_DOWNLOAD_ID to downloadId))
            .setConstraints(constraints)
            .addTag(uniqueWorkName(downloadId))
            .build()

        downloadDao.updateWorkRequestId(downloadId, request.id.toString())
        workManager.enqueueUniqueWork(
            uniqueWorkName(downloadId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    private fun uniqueWorkName(downloadId: String): String = "renalink_dl_$downloadId"
}

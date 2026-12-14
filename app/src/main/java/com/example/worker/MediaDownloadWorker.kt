package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.RenalinkApp
import com.example.data.database.DownloadEntity
import com.example.data.database.HistoryEntity
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaCategory
import com.example.domain.model.MediaType
import com.example.downloader.AudioExtractor
import com.example.utils.FormatUtils
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class MediaDownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val KEY_DOWNLOAD_ID = "download_id"
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val downloadId = inputData.getString(KEY_DOWNLOAD_ID) ?: return@withContext Result.failure()
        val container = (applicationContext as RenalinkApp).container
        val downloadDao = container.database.downloadDao()
        val historyDao = container.database.historyDao()
        val storageManager = container.storageManager
        val notifications = container.notificationHelper
        val settings = container.settingsRepository.settingsFlow.first()

        val item = downloadDao.getById(downloadId) ?: return@withContext Result.failure()
        if (item.status == DownloadStatus.CANCELLED || item.status == DownloadStatus.PAUSED) {
            return@withContext Result.success()
        }

        val notifId = downloadId.hashCode()
        val galleryUrls: List<String> = parseGalleryUrls(container, item.galleryUrlsJson)

        try {
            if (galleryUrls.size > 1) {
                return@withContext handleGalleryDownload(
                    item = item,
                    urls = galleryUrls,
                    notifId = notifId,
                    notificationsEnabled = settings.notificationsEnabled,
                    locationMode = settings.downloadLocation
                )
            }

            val partFile = item.partialFilePath?.let { File(it) }
                ?: File(storageManager.partsDirectory(), "${item.id}.part")

            var existingBytes = if (partFile.exists() && item.supportsRangeResume) {
                partFile.length()
            } else {
                if (partFile.exists()) partFile.delete()
                0L
            }

            downloadDao.upsert(
                item.copy(
                    status = DownloadStatus.DOWNLOADING,
                    partialFilePath = partFile.absolutePath,
                    errorMessage = null
                )
            )

            val requestBuilder = Request.Builder().url(item.downloadUrl).get()
            if (existingBytes > 0L) {
                requestBuilder.header("Range", "bytes=$existingBytes-")
            }

            container.okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful && response.code != 206) {
                    throw IllegalStateException("Server returned HTTP ${response.code}")
                }

                val isPartial = response.code == 206
                if (!isPartial && existingBytes > 0L) {
                    // Server ignored Range header; restart cleanly from 0
                    existingBytes = 0L
                    if (partFile.exists()) partFile.delete()
                }

                val acceptsRanges = isPartial ||
                    response.header("Accept-Ranges")?.equals("bytes", ignoreCase = true) == true
                val body = response.body ?: throw IllegalStateException("Empty response body")
                val bodyLength = body.contentLength()
                val totalBytes = if (bodyLength > 0L) existingBytes + bodyLength else -1L
                val resolvedMime = response.header("Content-Type")
                    ?.substringBefore(';')
                    ?.trim()
                    ?.ifBlank { null }
                    ?: defaultMimeType(item.mediaType, item.fileName)

                var downloaded = existingBytes
                val buffer = ByteArray(16 * 1024)
                var lastUpdateMs = 0L

                FileOutputStream(partFile, isPartial && existingBytes > 0L).use { output ->
                    body.byteStream().use { input ->
                        while (true) {
                            val currentRow = downloadDao.getById(downloadId)
                            if (isStopped || currentRow?.status == DownloadStatus.PAUSED ||
                                currentRow?.status == DownloadStatus.CANCELLED
                            ) {
                                if (currentRow?.status == DownloadStatus.CANCELLED) {
                                    partFile.delete()
                                    notifications.cancel(notifId)
                                } else if (currentRow?.status == DownloadStatus.PAUSED) {
                                    val pausedPct = calcProgress(downloaded, totalBytes)
                                    downloadDao.updateProgress(
                                        id = downloadId,
                                        status = DownloadStatus.PAUSED,
                                        progress = pausedPct,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes,
                                        supportsRangeResume = acceptsRanges,
                                        errorMessage = null
                                    )
                                    notifications.cancel(notifId)
                                }
                                return@withContext Result.success()
                            }

                            val bytesRead = input.read(buffer)
                            if (bytesRead == -1) break
                            output.write(buffer, 0, bytesRead)
                            downloaded += bytesRead

                            val now = System.currentTimeMillis()
                            if (now - lastUpdateMs >= 250L) {
                                lastUpdateMs = now
                                val pct = calcProgress(downloaded, totalBytes)
                                downloadDao.updateProgress(
                                    id = downloadId,
                                    status = DownloadStatus.DOWNLOADING,
                                    progress = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes,
                                    supportsRangeResume = acceptsRanges,
                                    errorMessage = null
                                )
                                if (settings.notificationsEnabled) {
                                    val text = if (totalBytes > 0) {
                                        "${FormatUtils.formatBytes(downloaded)} / ${FormatUtils.formatBytes(totalBytes)} ($pct%)"
                                    } else {
                                        FormatUtils.formatBytes(downloaded)
                                    }
                                    notifications.showProgress(notifId, item.displayTitle, pct, text)
                                }
                            }
                        }
                        output.flush()
                    }
                }

                // Finalize: optional Audio Extraction or direct MediaStore commit
                var finalTempFile = partFile
                var finalFileName = item.fileName
                var finalMime = resolvedMime
                var finalMediaType = item.mediaType

                if (item.extractAudioFromVideo) {
                    downloadDao.updateProgress(
                        id = downloadId,
                        status = DownloadStatus.CONVERTING,
                        progress = 0,
                        downloadedBytes = downloaded,
                        totalBytes = downloaded,
                        supportsRangeResume = false,
                        errorMessage = null
                    )
                    if (settings.notificationsEnabled) {
                        notifications.showProgress(notifId, item.displayTitle, 50, "Extracting audio track...")
                    }
                    val extractedFile = File(storageManager.partsDirectory(), "${item.id}_audio.m4a")
                    AudioExtractor.extractAudioTrack(partFile, extractedFile) { pct ->
                        downloadDao.updateProgress(
                            id = downloadId,
                            status = DownloadStatus.CONVERTING,
                            progress = pct,
                            downloadedBytes = downloaded,
                            totalBytes = downloaded,
                            supportsRangeResume = false,
                            errorMessage = null
                        )
                    }.getOrThrow()

                    partFile.delete()
                    finalTempFile = extractedFile
                    finalFileName = finalFileName.substringBeforeLast('.') + ".m4a"
                    finalMime = "audio/mp4"
                    finalMediaType = MediaType.AUDIO
                }

                val stored = storageManager.saveCompletedFile(
                    sourceFile = finalTempFile,
                    fileName = finalFileName,
                    mimeType = finalMime,
                    platform = item.platform,
                    mediaType = finalMediaType,
                    locationMode = settings.downloadLocation
                ).getOrThrow()

                val completedAt = System.currentTimeMillis()
                downloadDao.upsert(
                    item.copy(
                        fileName = finalFileName,
                        mediaType = finalMediaType,
                        category = MediaCategory.resolve(item.platform, finalMediaType),
                        status = DownloadStatus.COMPLETED,
                        progress = 100,
                        downloadedBytes = stored.fileSizeBytes,
                        totalBytes = stored.fileSizeBytes,
                        fileSizeBytes = stored.fileSizeBytes,
                        durationSeconds = stored.durationSeconds,
                        mimeType = finalMime,
                        localUri = stored.contentUri,
                        localPath = stored.localPath,
                        partialFilePath = null,
                        errorMessage = null,
                        completedAt = completedAt
                    )
                )

                historyDao.insert(
                    HistoryEntity(
                        sourceUrl = item.sourceUrl,
                        platform = item.platform,
                        mediaTitle = item.displayTitle,
                        creator = item.creator,
                        mediaType = finalMediaType,
                        status = DownloadStatus.COMPLETED,
                        detailNote = "${FormatUtils.formatBytes(stored.fileSizeBytes)} • ${finalFileName}",
                        timestamp = completedAt
                    )
                )

                if (settings.notificationsEnabled) {
                    notifications.showCompleted(
                        notifId,
                        item.displayTitle,
                        "Saved (${FormatUtils.formatBytes(stored.fileSizeBytes)})"
                    )
                }
            }
            Result.success()
        } catch (t: Throwable) {
            val latest = downloadDao.getById(downloadId)
            if (latest?.status == DownloadStatus.PAUSED || latest?.status == DownloadStatus.CANCELLED) {
                return@withContext Result.success()
            }
            val errMsg = t.message ?: "Download failed"
            downloadDao.updateStatus(downloadId, DownloadStatus.FAILED, errMsg)
            historyDao.insert(
                HistoryEntity(
                    sourceUrl = item.sourceUrl,
                    platform = item.platform,
                    mediaTitle = item.displayTitle,
                    creator = item.creator,
                    mediaType = item.mediaType,
                    status = DownloadStatus.FAILED,
                    detailNote = errMsg,
                    timestamp = System.currentTimeMillis()
                )
            )
            if (settings.notificationsEnabled) {
                notifications.showFailed(notifId, item.displayTitle, errMsg)
            }
            Result.failure()
        }
    }

    private suspend fun handleGalleryDownload(
        item: DownloadEntity,
        urls: List<String>,
        notifId: Int,
        notificationsEnabled: Boolean,
        locationMode: com.example.domain.model.DownloadLocationMode
    ): Result {
        val container = (applicationContext as RenalinkApp).container
        val downloadDao = container.database.downloadDao()
        val historyDao = container.database.historyDao()
        val storageManager = container.storageManager
        val notifications = container.notificationHelper

        downloadDao.updateStatus(item.id, DownloadStatus.DOWNLOADING, null)
        var totalSize = 0L
        var lastUri: String? = null
        var lastPath: String? = null
        var savedCount = 0

        urls.forEachIndexed { index, photoUrl ->
            if (isStopped) return Result.success()
            val req = Request.Builder().url(photoUrl).get().build()
            container.okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Photo ${index + 1} failed (HTTP ${resp.code})")
                }
                val body = resp.body ?: throw IllegalStateException("Empty photo stream")
                val mime = resp.header("Content-Type")?.substringBefore(';')?.trim() ?: "image/jpeg"
                val ext = when {
                    mime.contains("png") -> "png"
                    mime.contains("webp") -> "webp"
                    else -> "jpg"
                }
                val tempFile = File(storageManager.partsDirectory(), "${item.id}_${index + 1}.$ext")
                FileOutputStream(tempFile).use { out ->
                    body.byteStream().use { input -> input.copyTo(out) }
                }

                val baseName = item.fileName.substringBeforeLast('.')
                val partName = "${baseName}_${index + 1}.$ext"
                val stored = storageManager.saveCompletedFile(
                    sourceFile = tempFile,
                    fileName = partName,
                    mimeType = mime,
                    platform = item.platform,
                    mediaType = MediaType.PHOTO,
                    locationMode = locationMode
                ).getOrThrow()

                totalSize += stored.fileSizeBytes
                lastUri = stored.contentUri
                lastPath = stored.localPath
                savedCount++

                val pct = ((index + 1) * 100) / urls.size
                downloadDao.updateProgress(
                    id = item.id,
                    status = DownloadStatus.DOWNLOADING,
                    progress = pct,
                    downloadedBytes = totalSize,
                    totalBytes = totalSize,
                    supportsRangeResume = false,
                    errorMessage = null
                )
                if (notificationsEnabled) {
                    notifications.showProgress(
                        notifId,
                        item.displayTitle,
                        pct,
                        "Saving photo ${index + 1} of ${urls.size}"
                    )
                }
            }
        }

        val completedAt = System.currentTimeMillis()
        downloadDao.upsert(
            item.copy(
                status = DownloadStatus.COMPLETED,
                progress = 100,
                downloadedBytes = totalSize,
                totalBytes = totalSize,
                fileSizeBytes = totalSize,
                mimeType = "image/jpeg",
                localUri = lastUri,
                localPath = lastPath,
                partialFilePath = null,
                completedAt = completedAt
            )
        )
        historyDao.insert(
            HistoryEntity(
                sourceUrl = item.sourceUrl,
                platform = item.platform,
                mediaTitle = "${item.displayTitle} ($savedCount photos)",
                creator = item.creator,
                mediaType = MediaType.PHOTO,
                status = DownloadStatus.COMPLETED,
                detailNote = "$savedCount photos • ${FormatUtils.formatBytes(totalSize)}",
                timestamp = completedAt
            )
        )
        if (notificationsEnabled) {
            notifications.showCompleted(
                notifId,
                item.displayTitle,
                "Saved $savedCount photos (${FormatUtils.formatBytes(totalSize)})"
            )
        }
        return Result.success()
    }

    private fun parseGalleryUrls(container: com.example.RenalinkApp.AppContainer, json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        val type = Types.newParameterizedType(List::class.java, String::class.java)
        val adapter = container.moshi.adapter<List<String>>(type)
        return runCatching { adapter.fromJson(json) }.getOrNull().orEmpty()
    }

    private fun calcProgress(downloaded: Long, total: Long): Int {
        if (total <= 0L) return 0
        return ((downloaded * 100L) / total).toInt().coerceIn(0, 99)
    }

    private fun defaultMimeType(mediaType: MediaType, fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (mediaType) {
            MediaType.VIDEO -> if (ext == "webm") "video/webm" else "video/mp4"
            MediaType.AUDIO -> when (ext) {
                "mp3" -> "audio/mpeg"
                "wav" -> "audio/wav"
                "ogg" -> "audio/ogg"
                else -> "audio/mp4"
            }
            MediaType.PHOTO -> when (ext) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                else -> "image/jpeg"
            }
        }
    }
}

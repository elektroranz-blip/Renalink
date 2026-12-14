package com.example.downloader

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.domain.model.DownloadLocationMode
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

data class StoredMediaResult(
    val contentUri: String,
    val localPath: String?,
    val fileSizeBytes: Long,
    val durationSeconds: Long?
)

class MediaStorageManager(private val context: Context) {

    fun partsDirectory(): File {
        return File(context.cacheDir, "renalink_parts").apply { mkdirs() }
    }

    fun privateMediaRoot(): File {
        return File(context.filesDir, "Renalink").apply { mkdirs() }
    }

    suspend fun saveCompletedFile(
        sourceFile: File,
        fileName: String,
        mimeType: String,
        platform: Platform,
        mediaType: MediaType,
        locationMode: DownloadLocationMode
    ): Result<StoredMediaResult> = withContext(Dispatchers.IO) {
        runCatching {
            val durationSec = if (mediaType == MediaType.VIDEO || mediaType == MediaType.AUDIO) {
                extractDurationSeconds(sourceFile)
            } else null

            val fileSize = sourceFile.length().coerceAtLeast(0L)

            if (locationMode == DownloadLocationMode.PUBLIC_MEDIA_STORE &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
            ) {
                val collectionUri = when (mediaType) {
                    MediaType.VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    MediaType.AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    MediaType.PHOTO -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                }

                val baseFolder = when (mediaType) {
                    MediaType.VIDEO -> Environment.DIRECTORY_MOVIES
                    MediaType.AUDIO -> Environment.DIRECTORY_MUSIC
                    MediaType.PHOTO -> Environment.DIRECTORY_PICTURES
                }
                val relativePath = "$baseFolder/Renalink/${platform.displayName}"

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                val resolver = context.contentResolver
                val insertedUri = resolver.insert(collectionUri, values)
                    ?: throw IllegalStateException("Failed to create MediaStore entry")

                try {
                    resolver.openOutputStream(insertedUri)?.use { out ->
                        FileInputStream(sourceFile).use { input ->
                            input.copyTo(out, bufferSize = 64 * 1024)
                        }
                    } ?: throw IllegalStateException("Unable to open MediaStore output stream")

                    val publishValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    resolver.update(insertedUri, publishValues, null, null)

                    sourceFile.delete()
                    StoredMediaResult(
                        contentUri = insertedUri.toString(),
                        localPath = null,
                        fileSizeBytes = fileSize,
                        durationSeconds = durationSec
                    )
                } catch (t: Throwable) {
                    resolver.delete(insertedUri, null, null)
                    throw t
                }
            } else {
                // App-private folder (or API 26-28 zero-permission external app media dir)
                val destDir = File(
                    privateMediaRoot(),
                    "${platform.displayName}/${mediaType.name.lowercase()}"
                ).apply { mkdirs() }
                val destFile = resolveUniqueFile(destDir, fileName)
                sourceFile.copyTo(destFile, overwrite = true)
                sourceFile.delete()

                val providerUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    destFile
                )
                StoredMediaResult(
                    contentUri = providerUri.toString(),
                    localPath = destFile.absolutePath,
                    fileSizeBytes = destFile.length(),
                    durationSeconds = durationSec
                )
            }
        }
    }

    suspend fun deletePhysicalMedia(localUri: String?, localPath: String?): Boolean =
        withContext(Dispatchers.IO) {
            var deleted = false
            if (!localPath.isNullOrBlank()) {
                val f = File(localPath)
                if (f.exists()) {
                    deleted = f.delete()
                }
            }
            if (!deleted && !localUri.isNullOrBlank()) {
                runCatching {
                    val uri = Uri.parse(localUri)
                    if (uri.scheme == "content") {
                        val rows = context.contentResolver.delete(uri, null, null)
                        deleted = rows > 0
                    }
                }
            }
            deleted
        }

    fun buildOpenIntent(uriString: String, mimeType: String): Intent {
        val uri = Uri.parse(uriString)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildShareIntent(uriString: String, mimeType: String, title: String): Intent {
        val uri = Uri.parse(uriString)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun calculatePrivateStorageBytes(): Long {
        return folderSize(privateMediaRoot())
    }

    fun calculateCacheBytes(): Long {
        return folderSize(context.cacheDir)
    }

    suspend fun clearTemporaryCache(activePartPaths: Set<String> = emptySet()): Long =
        withContext(Dispatchers.IO) {
            var freed = 0L
            context.cacheDir.listFiles()?.forEach { child ->
                if (child.name == "renalink_parts") {
                    child.listFiles()?.forEach { partFile ->
                        if (partFile.absolutePath !in activePartPaths) {
                            freed += partFile.length()
                            partFile.delete()
                        }
                    }
                } else if (child.name != "image_cache") {
                    freed += deleteRecursivelyAndCount(child)
                } else {
                    freed += deleteRecursivelyAndCount(child)
                }
            }
            freed
        }

    private fun extractDurationSeconds(file: File): Long? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: return null
            (ms / 1000L).takeIf { it > 0L }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun resolveUniqueFile(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate
        val base = fileName.substringBeforeLast('.', fileName)
        val ext = fileName.substringAfterLast('.', "")
        var idx = 1
        while (candidate.exists() && idx < 500) {
            val numbered = if (ext.isNotEmpty()) "${base}_$idx.$ext" else "${base}_$idx"
            candidate = File(dir, numbered)
            idx++
        }
        return candidate
    }

    private fun folderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { folderSize(it) } ?: 0L
    }

    private fun deleteRecursivelyAndCount(file: File): Long {
        if (!file.exists()) return 0L
        var bytes = 0L
        if (file.isDirectory) {
            file.listFiles()?.forEach { bytes += deleteRecursivelyAndCount(it) }
            file.delete()
        } else {
            bytes = file.length()
            file.delete()
        }
        return bytes
    }
}

package com.example.platform.direct

import com.example.domain.model.DownloadOption
import com.example.domain.model.MediaPreview
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import com.example.platform.PlatformAnalyzer
import com.example.platform.PlatformDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

class DirectMediaAnalyzer(
    private val okHttpClient: OkHttpClient
) : PlatformAnalyzer {

    override val platform: Platform = Platform.DIRECT_MEDIA

    override suspend fun analyze(normalizedUrl: String): Result<MediaPreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                probeMediaInternal(normalizedUrl, Platform.DIRECT_MEDIA)
                    ?: throw IllegalStateException("URL did not return a supported direct video, audio, or image media stream")
            }
        }

    suspend fun probeIfDirectMedia(
        normalizedUrl: String,
        attributedPlatform: Platform
    ): MediaPreview? = withContext(Dispatchers.IO) {
        val extHint = PlatformDetector.detectDirectMediaTypeByExtension(normalizedUrl)
        if (extHint == null && attributedPlatform != Platform.DIRECT_MEDIA) {
            return@withContext null
        }
        runCatching { probeMediaInternal(normalizedUrl, attributedPlatform) }.getOrNull()
    }

    private fun probeMediaInternal(
        normalizedUrl: String,
        attributedPlatform: Platform
    ): MediaPreview? {
        val headRequest = Request.Builder()
            .url(normalizedUrl)
            .head()
            .build()

        var contentType = ""
        var contentLength = -1L
        var filenameFromHeader: String? = null

        runCatching {
            okHttpClient.newCall(headRequest).execute().use { resp ->
                if (resp.isSuccessful) {
                    contentType = resp.header("Content-Type").orEmpty().lowercase()
                    contentLength = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    filenameFromHeader = parseContentDispositionFilename(resp.header("Content-Disposition"))
                }
            }
        }

        // Some CDNs reject HEAD (405) — fall back to ranged GET 0-0
        if (contentType.isBlank()) {
            val rangeReq = Request.Builder()
                .url(normalizedUrl)
                .header("Range", "bytes=0-0")
                .get()
                .build()
            runCatching {
                okHttpClient.newCall(rangeReq).execute().use { resp ->
                    if (resp.isSuccessful || resp.code == 206) {
                        contentType = resp.header("Content-Type").orEmpty().lowercase()
                        val contentRange = resp.header("Content-Range")
                        contentLength = contentRange?.substringAfterLast('/')?.toLongOrNull()
                            ?: resp.header("Content-Length")?.toLongOrNull()
                            ?: -1L
                        filenameFromHeader = parseContentDispositionFilename(resp.header("Content-Disposition"))
                    }
                }
            }
        }

        val inferredType = when {
            contentType.startsWith("video/") -> MediaType.VIDEO
            contentType.startsWith("audio/") -> MediaType.AUDIO
            contentType.startsWith("image/") -> MediaType.PHOTO
            else -> PlatformDetector.detectDirectMediaTypeByExtension(normalizedUrl)
        } ?: return null

        val urlFilename = normalizedUrl.toHttpUrlOrNull()?.pathSegments?.lastOrNull()?.takeIf { it.isNotBlank() }
        val resolvedTitle = filenameFromHeader ?: urlFilename ?: "HTTPS ${inferredType.name} Media"
        val ext = inferExtension(contentType, resolvedTitle, inferredType)
        val sizeOrNull = contentLength.takeIf { it > 0L }

        val options = when (inferredType) {
            MediaType.VIDEO -> listOf(
                DownloadOption(
                    id = "direct_video_orig",
                    label = "Download Video (${ext.uppercase()})",
                    mediaType = MediaType.VIDEO,
                    qualityLabel = "Original",
                    formatExt = ext,
                    downloadUrl = normalizedUrl,
                    estimatedSizeBytes = sizeOrNull
                ),
                DownloadOption(
                    id = "direct_video_extract_audio",
                    label = "Extract Audio Track (M4A)",
                    mediaType = MediaType.AUDIO,
                    qualityLabel = "Audio Extraction",
                    formatExt = "m4a",
                    downloadUrl = normalizedUrl,
                    estimatedSizeBytes = null,
                    extractAudioFromVideo = true
                )
            )
            MediaType.AUDIO -> listOf(
                DownloadOption(
                    id = "direct_audio_orig",
                    label = "Download Audio (${ext.uppercase()})",
                    mediaType = MediaType.AUDIO,
                    qualityLabel = "Original",
                    formatExt = ext,
                    downloadUrl = normalizedUrl,
                    estimatedSizeBytes = sizeOrNull
                )
            )
            MediaType.PHOTO -> listOf(
                DownloadOption(
                    id = "direct_photo_orig",
                    label = "Download Photo (${ext.uppercase()})",
                    mediaType = MediaType.PHOTO,
                    qualityLabel = "Original",
                    formatExt = ext,
                    downloadUrl = normalizedUrl,
                    estimatedSizeBytes = sizeOrNull
                )
            )
        }

        return MediaPreview(
            sourceUrl = normalizedUrl,
            normalizedUrl = normalizedUrl,
            platform = attributedPlatform,
            title = resolvedTitle,
            creator = normalizedUrl.toHttpUrlOrNull()?.host,
            description = null,
            thumbnailUrl = if (inferredType == MediaType.PHOTO) normalizedUrl else null,
            durationSeconds = null,
            resolutionLabel = contentType.ifBlank { ext.uppercase() },
            availableOptions = options,
            isDownloadable = true,
            statusNotice = null,
            openInAppUrl = normalizedUrl,
            apiSourceLabel = "HTTPS Direct Media Probe"
        )
    }

    private fun parseContentDispositionFilename(header: String?): String? {
        if (header.isNullOrBlank()) return null
        val match = Regex("""filename\*?=(?:UTF-8'')?["']?([^"';]+)["']?""", RegexOption.IGNORE_CASE)
            .find(header)
        return match?.groupValues?.getOrNull(1)?.trim()
    }

    private fun inferExtension(contentType: String, filename: String, mediaType: MediaType): String {
        val fromName = filename.substringAfterLast('.', "").lowercase()
        if (fromName.length in 2..5 && fromName.all { it.isLetterOrDigit() }) {
            return fromName
        }
        return when {
            contentType.contains("webm") -> "webm"
            contentType.contains("mp4") -> "mp4"
            contentType.contains("mpeg") || contentType.contains("mp3") -> "mp3"
            contentType.contains("aac") || contentType.contains("m4a") -> "m4a"
            contentType.contains("wav") -> "wav"
            contentType.contains("png") -> "png"
            contentType.contains("webp") -> "webp"
            mediaType == MediaType.VIDEO -> "mp4"
            mediaType == MediaType.AUDIO -> "mp3"
            else -> "jpg"
        }
    }
}

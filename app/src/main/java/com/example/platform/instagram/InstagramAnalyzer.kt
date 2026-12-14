package com.example.platform.instagram

import com.example.domain.model.DownloadOption
import com.example.domain.model.MediaPreview
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import com.example.platform.HtmlMetadataParser
import com.example.platform.PlatformAnalyzer
import com.example.platform.direct.DirectMediaAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class InstagramAnalyzer(
    private val okHttpClient: OkHttpClient,
    private val directMediaAnalyzer: DirectMediaAnalyzer
) : PlatformAnalyzer {

    override val platform: Platform = Platform.INSTAGRAM

    override suspend fun analyze(normalizedUrl: String): Result<MediaPreview> =
        withContext(Dispatchers.IO) {
            val directCheck = directMediaAnalyzer.probeIfDirectMedia(normalizedUrl, Platform.INSTAGRAM)
            if (directCheck != null) {
                return@withContext Result.success(directCheck)
            }

            runCatching {
                val request = Request.Builder()
                    .url(normalizedUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml")
                    .get()
                    .build()

                val (finalUrl, html) = okHttpClient.newCall(request).execute().use { resp ->
                    val resolved = resp.request.url.toString()
                    val body = resp.body?.string().orEmpty().take(250_000)
                    resolved to body
                }

                if (finalUrl.contains("/accounts/login", ignoreCase = true)) {
                    return@runCatching MediaPreview(
                        sourceUrl = normalizedUrl,
                        normalizedUrl = normalizedUrl,
                        platform = Platform.INSTAGRAM,
                        title = "Instagram Media (Login Required)",
                        creator = null,
                        description = null,
                        thumbnailUrl = null,
                        availableOptions = emptyList(),
                        isDownloadable = false,
                        statusNotice = "Instagram memerlukan autentikasi akun untuk mengakses konten ini. Renalink tidak melewati pembatasan login; silakan buka di aplikasi resmi Instagram.",
                        openInAppUrl = normalizedUrl,
                        apiSourceLabel = "Instagram Web Inspection"
                    )
                }

                val og = HtmlMetadataParser.parseOpenGraph(html)
                val options = mutableListOf<DownloadOption>()

                og.videos.firstOrNull()?.let { videoUrl ->
                    options += DownloadOption(
                        id = "ig_video_orig",
                        label = "Download Video (Original)",
                        mediaType = MediaType.VIDEO,
                        qualityLabel = "Original",
                        formatExt = "mp4",
                        downloadUrl = videoUrl
                    )
                    options += DownloadOption(
                        id = "ig_audio_extract",
                        label = "Extract Audio (M4A)",
                        mediaType = MediaType.AUDIO,
                        qualityLabel = "Audio Track",
                        formatExt = "m4a",
                        downloadUrl = videoUrl,
                        extractAudioFromVideo = true
                    )
                }

                if (og.images.size > 1) {
                    options += DownloadOption(
                        id = "ig_photo_batch",
                        label = "Download ${og.images.size} Photos",
                        mediaType = MediaType.PHOTO,
                        qualityLabel = "Gallery (${og.images.size})",
                        formatExt = "jpg",
                        downloadUrl = og.images.first(),
                        galleryUrls = og.images
                    )
                } else if (og.images.size == 1 && og.videos.isEmpty()) {
                    options += DownloadOption(
                        id = "ig_photo_orig",
                        label = "Download Photo (Original)",
                        mediaType = MediaType.PHOTO,
                        qualityLabel = "Original",
                        formatExt = "jpg",
                        downloadUrl = og.images.first()
                    )
                }

                val isDownloadable = options.isNotEmpty()
                MediaPreview(
                    sourceUrl = normalizedUrl,
                    normalizedUrl = normalizedUrl,
                    platform = Platform.INSTAGRAM,
                    title = og.title ?: "Instagram Post",
                    creator = og.siteName,
                    description = og.description,
                    thumbnailUrl = og.images.firstOrNull(),
                    availableOptions = options,
                    isDownloadable = isDownloadable,
                    statusNotice = if (isDownloadable) {
                        "Media publik terdeteksi dari metadata resmi OpenGraph halaman."
                    } else {
                        "Instagram membatasi akses stream media langsung tanpa token Graph API/login. Anda dapat menyalin deskripsi yang tersedia atau membuka konten di Instagram."
                    },
                    openInAppUrl = normalizedUrl,
                    apiSourceLabel = "Instagram Public OpenGraph"
                )
            }
        }
}

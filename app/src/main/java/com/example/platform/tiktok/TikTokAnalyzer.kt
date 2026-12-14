package com.example.platform.tiktok

import com.example.data.remote.OEmbedResponse
import com.example.domain.model.DownloadOption
import com.example.domain.model.MediaPreview
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import com.example.platform.HtmlMetadataParser
import com.example.platform.PlatformAnalyzer
import com.example.platform.direct.DirectMediaAnalyzer
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

class TikTokAnalyzer(
    private val okHttpClient: OkHttpClient,
    private val moshi: Moshi,
    private val directMediaAnalyzer: DirectMediaAnalyzer
) : PlatformAnalyzer {

    override val platform: Platform = Platform.TIKTOK

    override suspend fun analyze(normalizedUrl: String): Result<MediaPreview> =
        withContext(Dispatchers.IO) {
            val directCheck = directMediaAnalyzer.probeIfDirectMedia(normalizedUrl, Platform.TIKTOK)
            if (directCheck != null) {
                return@withContext Result.success(directCheck)
            }

            runCatching {
                val encodedUrl = URLEncoder.encode(normalizedUrl, "UTF-8")
                val oEmbedUrl = "https://www.tiktok.com/oembed?url=$encodedUrl"
                val oEmbedReq = Request.Builder()
                    .url(oEmbedUrl)
                    .header("Accept", "application/json")
                    .get()
                    .build()

                val oEmbed = runCatching {
                    okHttpClient.newCall(oEmbedReq).execute().use { resp ->
                        if (!resp.isSuccessful) null
                        else moshi.adapter(OEmbedResponse::class.java).fromJson(resp.body?.string().orEmpty())
                    }
                }.getOrNull()

                // Inspect public page OpenGraph metadata for any exposed HTTPS media stream or cover
                val pageReq = Request.Builder()
                    .url(normalizedUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml")
                    .get()
                    .build()

                val og = runCatching {
                    okHttpClient.newCall(pageReq).execute().use { resp ->
                        if (!resp.isSuccessful) null
                        else HtmlMetadataParser.parseOpenGraph(resp.body?.string().orEmpty().take(250_000))
                    }
                }.getOrNull()

                val options = mutableListOf<DownloadOption>()
                val videoStreamUrl = og?.videos?.firstOrNull()
                if (!videoStreamUrl.isNullOrBlank()) {
                    options += DownloadOption(
                        id = "tt_video_orig",
                        label = "Unduh Video (MP4)",
                        mediaType = MediaType.VIDEO,
                        qualityLabel = "Original",
                        formatExt = "mp4",
                        downloadUrl = videoStreamUrl
                    )
                    options += DownloadOption(
                        id = "tt_audio_extract",
                        label = "Ekstrak Audio (M4A)",
                        mediaType = MediaType.AUDIO,
                        qualityLabel = "Audio Track",
                        formatExt = "m4a",
                        downloadUrl = videoStreamUrl,
                        extractAudioFromVideo = true
                    )
                }

                val thumbUrl = oEmbed?.thumbnailUrl ?: og?.images?.firstOrNull()
                if (!thumbUrl.isNullOrBlank()) {
                    options += DownloadOption(
                        id = "tt_cover_photo",
                        label = if (videoStreamUrl == null) "Unduh Cover/Thumbnail (JPG)" else "Unduh Cover (JPG)",
                        mediaType = MediaType.PHOTO,
                        qualityLabel = "Cover",
                        formatExt = "jpg",
                        downloadUrl = thumbUrl
                    )
                }

                val caption = oEmbed?.title?.trim()?.ifBlank { null } ?: og?.description
                val title = caption?.lines()?.firstOrNull()?.take(80)
                    ?: og?.title?.take(80)
                    ?: "TikTok Post"

                if (oEmbed == null && og == null) {
                    throw IllegalStateException("Tidak dapat mengambil metadata publik dari tautan TikTok ini")
                }

                MediaPreview(
                    sourceUrl = normalizedUrl,
                    normalizedUrl = normalizedUrl,
                    platform = Platform.TIKTOK,
                    title = title,
                    creator = oEmbed?.authorName ?: og?.siteName,
                    description = caption,
                    thumbnailUrl = thumbUrl,
                    availableOptions = options,
                    isDownloadable = options.isNotEmpty(),
                    statusNotice = if (videoStreamUrl != null) {
                        "Stream video publik dan cover tersedia untuk diunduh (tanpa mengubah watermark sumber)."
                    } else {
                        "TikTok tidak mengekspos stream video mentah pada endpoint publik tanpa otorisasi. Anda dapat mengunduh cover/thumbnail JPG, menyalin caption, atau membuka di aplikasi resmi TikTok."
                    },
                    openInAppUrl = normalizedUrl,
                    apiSourceLabel = "TikTok Official oEmbed"
                )
            }
        }
}

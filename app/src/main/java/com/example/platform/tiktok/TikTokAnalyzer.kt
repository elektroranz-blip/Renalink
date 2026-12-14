package com.example.platform.tiktok

import com.example.data.remote.OEmbedResponse
import com.example.domain.model.DownloadOption
import com.example.domain.model.MediaPreview
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import com.example.platform.HtmlMetadataParser
import com.example.platform.PlatformAnalyzer
import com.example.platform.RedirectResolver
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
                // Resolve vt.tiktok.com / vm.tiktok.com short links to canonical tiktok.com URL
                val resolvedUrl = if (normalizedUrl.contains("vt.tiktok.com", ignoreCase = true) ||
                    normalizedUrl.contains("vm.tiktok.com", ignoreCase = true)
                ) {
                    RedirectResolver.resolveCanonicalUrl(okHttpClient, normalizedUrl)
                } else {
                    normalizedUrl
                }
                val cleanCanonicalUrl = RedirectResolver.stripTrackingParams(resolvedUrl)

                val encodedUrl = URLEncoder.encode(cleanCanonicalUrl, "UTF-8")
                val oEmbedUrl = "https://www.tiktok.com/oembed?url=$encodedUrl"
                val oEmbedReq = Request.Builder()
                    .url(oEmbedUrl)
                    .header("Accept", "application/json")
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                    .get()
                    .build()

                val oEmbed = runCatching {
                    okHttpClient.newCall(oEmbedReq).execute().use { resp ->
                        if (!resp.isSuccessful) null
                        else moshi.adapter(OEmbedResponse::class.java).fromJson(resp.body?.string().orEmpty())
                    }
                }.getOrNull()

                val pageReq = Request.Builder()
                    .url(cleanCanonicalUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml")
                    .get()
                    .build()

                val og = runCatching {
                    okHttpClient.newCall(pageReq).execute().use { resp ->
                        if (!resp.isSuccessful) null
                        else HtmlMetadataParser.parseOpenGraph(resp.body?.string().orEmpty().take(300_000))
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

                og?.audio?.firstOrNull()?.let { audioUrl ->
                    options += DownloadOption(
                        id = "tt_audio_direct",
                        label = "Unduh Audio (MP3)",
                        mediaType = MediaType.AUDIO,
                        qualityLabel = "Original Audio",
                        formatExt = "mp3",
                        downloadUrl = audioUrl
                    )
                }

                val thumbUrl = oEmbed?.thumbnailUrl ?: og?.images?.firstOrNull()
                if (!thumbUrl.isNullOrBlank()) {
                    options += DownloadOption(
                        id = "tt_cover_photo",
                        label = if (videoStreamUrl == null) "Unduh Cover / Foto (JPG)" else "Unduh Cover (JPG)",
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

                MediaPreview(
                    sourceUrl = normalizedUrl,
                    normalizedUrl = cleanCanonicalUrl,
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
                        "TikTok Official oEmbed hanya menyediakan metadata, caption, dan cover thumbnail tanpa stream video/MP3 mentah. Gunakan opsi Unduh Cover, Salin Deskripsi, atau Buka di TikTok."
                    },
                    openInAppUrl = cleanCanonicalUrl,
                    apiSourceLabel = if (oEmbed != null) "TikTok Official oEmbed" else "TikTok Web Metadata"
                )
            }
        }
}

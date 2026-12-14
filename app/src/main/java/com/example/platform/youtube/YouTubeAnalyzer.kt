package com.example.platform.youtube

import com.example.BuildConfig
import com.example.data.remote.OEmbedResponse
import com.example.data.remote.YouTubeDataApi
import com.example.domain.model.DownloadOption
import com.example.domain.model.MediaPreview
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import com.example.platform.PlatformAnalyzer
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

class YouTubeAnalyzer(
    private val youTubeDataApi: YouTubeDataApi,
    private val okHttpClient: OkHttpClient,
    private val moshi: Moshi
) : PlatformAnalyzer {

    override val platform: Platform = Platform.YOUTUBE

    override suspend fun analyze(normalizedUrl: String): Result<MediaPreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                val videoId = extractVideoId(normalizedUrl)
                val configuredKey = BuildConfig.YOUTUBE_API_KEY.trim()
                val hasUsableKey = configuredKey.isNotEmpty() &&
                    configuredKey != "YOUR_YOUTUBE_API_KEY_HERE"

                if (videoId != null && hasUsableKey) {
                    val apiResponse = runCatching {
                        youTubeDataApi.getVideoDetails(videoId = videoId, apiKey = configuredKey)
                    }.getOrNull()

                    val item = apiResponse?.takeIf { it.isSuccessful }?.body()?.items?.firstOrNull()
                    if (item != null && item.snippet != null) {
                        val snippet = item.snippet
                        val thumbUrl = snippet.thumbnails?.bestUrl()
                        val durationSec = parseIso8601Duration(item.contentDetails?.duration)
                        val resolution = when (item.contentDetails?.definition?.lowercase()) {
                            "hd" -> "HD (720p / 1080p+)"
                            "sd" -> "SD (360p / 480p)"
                            else -> null
                        }
                        val options = buildList {
                            if (!thumbUrl.isNullOrBlank()) {
                                add(
                                    DownloadOption(
                                        id = "yt_thumb_jpg",
                                        label = "Unduh Thumbnail (JPG)",
                                        mediaType = MediaType.PHOTO,
                                        qualityLabel = "Thumbnail",
                                        formatExt = "jpg",
                                        downloadUrl = thumbUrl
                                    )
                                )
                            }
                        }
                        return@runCatching MediaPreview(
                            sourceUrl = normalizedUrl,
                            normalizedUrl = normalizedUrl,
                            platform = Platform.YOUTUBE,
                            title = snippet.title,
                            creator = snippet.channelTitle,
                            description = snippet.description.ifBlank { null },
                            thumbnailUrl = thumbUrl,
                            durationSeconds = durationSec,
                            resolutionLabel = resolution,
                            availableOptions = options,
                            isDownloadable = options.isNotEmpty(),
                            statusNotice = "Metadata diambil melalui YouTube Data API v3 resmi. YouTube melarang ekstraksi stream video/audio langsung tanpa izin; Anda dapat mengunduh thumbnail resmi, menyalin deskripsi lengkap, atau membuka video di YouTube.",
                            openInAppUrl = normalizedUrl,
                            apiSourceLabel = "YouTube Data API v3"
                        )
                    }
                }

                // Official YouTube oEmbed fallback (no API key required)
                val encodedUrl = URLEncoder.encode(normalizedUrl, "UTF-8")
                val oEmbedUrl = "https://www.youtube.com/oembed?format=json&url=$encodedUrl"
                val request = Request.Builder().url(oEmbedUrl).get().build()
                val oEmbed = okHttpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("YouTube metadata unavailable (HTTP ${resp.code})")
                    }
                    val body = resp.body?.string().orEmpty()
                    moshi.adapter(OEmbedResponse::class.java).fromJson(body)
                } ?: throw IllegalStateException("Invalid YouTube oEmbed payload")

                val thumbUrl = oEmbed.thumbnailUrl
                    ?: videoId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }
                val options = buildList {
                    if (!thumbUrl.isNullOrBlank()) {
                        add(
                            DownloadOption(
                                id = "yt_thumb_jpg",
                                label = "Unduh Thumbnail (JPG)",
                                mediaType = MediaType.PHOTO,
                                qualityLabel = "Thumbnail",
                                formatExt = "jpg",
                                downloadUrl = thumbUrl
                            )
                        )
                    }
                }

                MediaPreview(
                    sourceUrl = normalizedUrl,
                    normalizedUrl = normalizedUrl,
                    platform = Platform.YOUTUBE,
                    title = oEmbed.title ?: "YouTube Video",
                    creator = oEmbed.authorName,
                    description = null,
                    thumbnailUrl = thumbUrl,
                    durationSeconds = null,
                    resolutionLabel = null,
                    availableOptions = options,
                    isDownloadable = options.isNotEmpty(),
                    statusNotice = "Metadata diambil melalui YouTube oEmbed resmi. Unduhan stream video/audio YouTube tidak didukung demi kepatuhan ToS YouTube; Anda dapat mengunduh thumbnail JPG atau membuka di aplikasi resmi YouTube.",
                    openInAppUrl = normalizedUrl,
                    apiSourceLabel = "YouTube oEmbed"
                )
            }
        }

    companion object {
        fun extractVideoId(url: String): String? {
            val parsed = url.toHttpUrlOrNull() ?: return null
            val host = parsed.host.lowercase()
            return when {
                host == "youtu.be" || host.endsWith(".youtu.be") ->
                    parsed.pathSegments.firstOrNull { it.isNotBlank() }
                parsed.pathSegments.contains("shorts") -> {
                    val idx = parsed.pathSegments.indexOf("shorts")
                    parsed.pathSegments.getOrNull(idx + 1)?.takeIf { it.isNotBlank() }
                }
                parsed.pathSegments.contains("live") -> {
                    val idx = parsed.pathSegments.indexOf("live")
                    parsed.pathSegments.getOrNull(idx + 1)?.takeIf { it.isNotBlank() }
                }
                else -> parsed.queryParameter("v")?.takeIf { it.isNotBlank() }
            }
        }

        fun parseIso8601Duration(iso: String?): Long? {
            if (iso.isNullOrBlank()) return null
            val regex = Regex("""^PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?$""")
            val match = regex.matchEntire(iso.trim()) ?: return null
            val hours = match.groupValues[1].toLongOrNull() ?: 0L
            val minutes = match.groupValues[2].toLongOrNull() ?: 0L
            val seconds = match.groupValues[3].toLongOrNull() ?: 0L
            return hours * 3600L + minutes * 60L + seconds
        }
    }
}

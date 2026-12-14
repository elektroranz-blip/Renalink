package com.example.platform.twitter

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

class TwitterAnalyzer(
    private val okHttpClient: OkHttpClient,
    private val moshi: Moshi,
    private val directMediaAnalyzer: DirectMediaAnalyzer
) : PlatformAnalyzer {

    override val platform: Platform = Platform.X_TWITTER

    override suspend fun analyze(normalizedUrl: String): Result<MediaPreview> =
        withContext(Dispatchers.IO) {
            val directCheck = directMediaAnalyzer.probeIfDirectMedia(normalizedUrl, Platform.X_TWITTER)
            if (directCheck != null) {
                return@withContext Result.success(directCheck)
            }

            runCatching {
                val resolvedUrl = if (normalizedUrl.contains("t.co/", ignoreCase = true)) {
                    RedirectResolver.resolveCanonicalUrl(okHttpClient, normalizedUrl)
                } else {
                    normalizedUrl
                }
                val cleanUrl = RedirectResolver.stripTrackingParams(resolvedUrl)

                val encoded = URLEncoder.encode(cleanUrl, "UTF-8")
                val oEmbedUrl = "https://publish.twitter.com/oembed?url=$encoded"
                val request = Request.Builder().url(oEmbedUrl).get().build()

                val oEmbed = runCatching {
                    okHttpClient.newCall(request).execute().use { resp ->
                        if (!resp.isSuccessful) null
                        else moshi.adapter(OEmbedResponse::class.java).fromJson(resp.body?.string().orEmpty())
                    }
                }.getOrNull()

                val pageReq = Request.Builder()
                    .url(cleanUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                    .get()
                    .build()

                val og = runCatching {
                    okHttpClient.newCall(pageReq).execute().use { resp ->
                        if (!resp.isSuccessful) null
                        else HtmlMetadataParser.parseOpenGraph(resp.body?.string().orEmpty().take(200_000))
                    }
                }.getOrNull()

                val plainCaption = oEmbed?.html?.let { rawHtml ->
                    val pMatch = Regex("""<p[^>]*>(.*?)</p>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                        .find(rawHtml)?.groupValues?.getOrNull(1)
                    HtmlMetadataParser.decodeHtmlEntities(pMatch ?: rawHtml)
                }?.ifBlank { null } ?: og?.description

                val options = mutableListOf<DownloadOption>()
                og?.videos?.firstOrNull()?.let { videoUrl ->
                    options += DownloadOption(
                        id = "x_video_orig",
                        label = "Unduh Video (MP4)",
                        mediaType = MediaType.VIDEO,
                        qualityLabel = "Original",
                        formatExt = "mp4",
                        downloadUrl = videoUrl
                    )
                    options += DownloadOption(
                        id = "x_audio_extract",
                        label = "Ekstrak Audio (M4A)",
                        mediaType = MediaType.AUDIO,
                        qualityLabel = "Audio Track",
                        formatExt = "m4a",
                        downloadUrl = videoUrl,
                        extractAudioFromVideo = true
                    )
                }
                og?.images?.firstOrNull()?.let { imgUrl ->
                    options += DownloadOption(
                        id = "x_photo_orig",
                        label = "Unduh Foto / Preview (JPG)",
                        mediaType = MediaType.PHOTO,
                        qualityLabel = "Original",
                        formatExt = "jpg",
                        downloadUrl = imgUrl
                    )
                }

                MediaPreview(
                    sourceUrl = normalizedUrl,
                    normalizedUrl = cleanUrl,
                    platform = Platform.X_TWITTER,
                    title = plainCaption?.lines()?.firstOrNull()?.take(80) ?: og?.title ?: "Post on X",
                    creator = oEmbed?.authorName ?: og?.siteName,
                    description = plainCaption,
                    thumbnailUrl = og?.images?.firstOrNull(),
                    availableOptions = options,
                    isDownloadable = options.isNotEmpty(),
                    statusNotice = if (options.isNotEmpty()) {
                        "Media publik dari metadata halaman tersedia untuk diunduh."
                    } else {
                        "X Official oEmbed hanya menyediakan teks postingan & nama kreator tanpa akses stream video/MP3. Gunakan Salin Deskripsi atau Buka di X."
                    },
                    openInAppUrl = cleanUrl,
                    apiSourceLabel = "X Official oEmbed"
                )
            }
        }
}

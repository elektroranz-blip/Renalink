package com.example.platform.terabox

import com.example.domain.model.MediaPreview
import com.example.domain.model.Platform
import com.example.platform.HtmlMetadataParser
import com.example.platform.PlatformAnalyzer
import com.example.platform.direct.DirectMediaAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class TeraboxAnalyzer(
    private val okHttpClient: OkHttpClient,
    private val directMediaAnalyzer: DirectMediaAnalyzer
) : PlatformAnalyzer {

    override val platform: Platform = Platform.TERABOX

    override suspend fun analyze(normalizedUrl: String): Result<MediaPreview> =
        withContext(Dispatchers.IO) {
            val directCheck = directMediaAnalyzer.probeIfDirectMedia(normalizedUrl, Platform.TERABOX)
            if (directCheck != null) {
                return@withContext Result.success(directCheck)
            }

            runCatching {
                val request = Request.Builder()
                    .url(normalizedUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                    .get()
                    .build()

                val og = runCatching {
                    okHttpClient.newCall(request).execute().use { resp ->
                        val html = resp.body?.string().orEmpty().take(150_000)
                        HtmlMetadataParser.parseOpenGraph(html)
                    }
                }.getOrNull()

                MediaPreview(
                    sourceUrl = normalizedUrl,
                    normalizedUrl = normalizedUrl,
                    platform = Platform.TERABOX,
                    title = og?.title?.takeIf { it.isNotBlank() } ?: "Terabox Shared File",
                    creator = "Terabox Cloud",
                    description = og?.description,
                    thumbnailUrl = og?.images?.firstOrNull(),
                    availableOptions = emptyList(),
                    isDownloadable = false,
                    statusNotice = "Terabox melindungi tautan berbagi melalui verifikasi sesi & token autentikasi web resmi. Renalink tidak melewati proteksi akses Terabox; silakan buka tautan di aplikasi atau situs resmi Terabox.",
                    openInAppUrl = normalizedUrl,
                    apiSourceLabel = "Terabox Link Inspection"
                )
            }
        }
}

package com.example.platform

import com.example.domain.model.MediaPreview
import com.example.domain.model.Platform
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

interface PlatformAnalyzer {
    val platform: Platform
    suspend fun analyze(normalizedUrl: String): Result<MediaPreview>
}

object RedirectResolver {
    fun resolveCanonicalUrl(okHttpClient: OkHttpClient, url: String): String {
        val req = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36"
            )
            .get()
            .build()

        val resolved = runCatching {
            okHttpClient.newCall(req).execute().use { resp ->
                resp.request.url.toString()
            }
        }.getOrDefault(url)

        val validated = UrlSecurityValidator.validate(resolved)
        return if (validated is UrlValidationResult.Valid) validated.normalizedUrl else url
    }

    fun stripTrackingParams(url: String, keepParams: Set<String> = emptySet()): String {
        val parsed = url.toHttpUrlOrNull() ?: return url
        val builder = parsed.newBuilder().query(null)
        for (name in parsed.queryParameterNames) {
            if (name in keepParams) {
                parsed.queryParameterValues(name).forEach { value ->
                    builder.addQueryParameter(name, value)
                }
            }
        }
        return builder.build().toString()
    }
}

object HtmlMetadataParser {
    private val metaTagRegex = Regex(
        """<meta\s+[^>]*?(?:property|name)\s*=\s*["']([^"']+)["'][^>]*?content\s*=\s*["']([^"']*)["'][^>]*?>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val metaTagReversedRegex = Regex(
        """<meta\s+[^>]*?content\s*=\s*["']([^"']*)["'][^>]*?(?:property|name)\s*=\s*["']([^"']+)["'][^>]*?>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val titleTagRegex = Regex(
        """<title[^>]*>(.*?)</title>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val videoSrcRegex = Regex(
        """<(?:video|source)\b[^>]*?\bsrc\s*=\s*["'](https://[^"']+)["']""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val audioSrcRegex = Regex(
        """<audio\b[^>]*?\bsrc\s*=\s*["'](https://[^"']+)["']""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val jsonLdContentUrlRegex = Regex(
        """"contentUrl"\s*:\s*"(https://[^"]+)"""",
        setOf(RegexOption.IGNORE_CASE)
    )

    data class OpenGraphData(
        val title: String? = null,
        val description: String? = null,
        val images: List<String> = emptyList(),
        val videos: List<String> = emptyList(),
        val audio: List<String> = emptyList(),
        val siteName: String? = null
    )

    fun parseOpenGraph(html: String): OpenGraphData {
        val props = mutableMapOf<String, MutableList<String>>()

        for (match in metaTagRegex.findAll(html)) {
            val key = match.groupValues[1].lowercase().trim()
            val value = decodeHtmlEntities(match.groupValues[2]).trim()
            if (value.isNotEmpty()) {
                props.getOrPut(key) { mutableListOf() }.add(value)
            }
        }
        for (match in metaTagReversedRegex.findAll(html)) {
            val value = decodeHtmlEntities(match.groupValues[1]).trim()
            val key = match.groupValues[2].lowercase().trim()
            if (value.isNotEmpty()) {
                props.getOrPut(key) { mutableListOf() }.add(value)
            }
        }

        val fallbackTitle = titleTagRegex.find(html)?.groupValues?.getOrNull(1)
            ?.let { decodeHtmlEntities(it).trim() }

        val title = props["og:title"]?.firstOrNull()
            ?: props["twitter:title"]?.firstOrNull()
            ?: fallbackTitle

        val description = props["og:description"]?.firstOrNull()
            ?: props["twitter:description"]?.firstOrNull()
            ?: props["description"]?.firstOrNull()

        val images = (props["og:image"] ?: emptyList()) +
            (props["og:image:secure_url"] ?: emptyList()) +
            (props["twitter:image"] ?: emptyList())

        val htmlVideoTags = videoSrcRegex.findAll(html).map { decodeHtmlEntities(it.groupValues[1]).trim() }.toList()
        val htmlAudioTags = audioSrcRegex.findAll(html).map { decodeHtmlEntities(it.groupValues[1]).trim() }.toList()
        val jsonLdUrls = jsonLdContentUrlRegex.findAll(html)
            .map { it.groupValues[1].replace("\\/", "/") }
            .toList()

        val jsonLdVideos = jsonLdUrls.filter {
            it.contains(".mp4", ignoreCase = true) || it.contains("video", ignoreCase = true)
        }
        val jsonLdAudio = jsonLdUrls.filter {
            it.contains(".mp3", ignoreCase = true) || it.contains(".m4a", ignoreCase = true)
        }

        val videos = (props["og:video:secure_url"] ?: emptyList()) +
            (props["og:video:url"] ?: emptyList()) +
            (props["og:video"] ?: emptyList()) +
            (props["twitter:player:stream"] ?: emptyList()) +
            htmlVideoTags +
            jsonLdVideos

        val audio = (props["og:audio:secure_url"] ?: emptyList()) +
            (props["og:audio"] ?: emptyList()) +
            htmlAudioTags +
            jsonLdAudio

        return OpenGraphData(
            title = title,
            description = description,
            images = images.filter { it.startsWith("https://", ignoreCase = true) }.distinct(),
            videos = videos.filter {
                it.startsWith("https://", ignoreCase = true) && !it.endsWith(".html", ignoreCase = true)
            }.distinct(),
            audio = audio.filter { it.startsWith("https://", ignoreCase = true) }.distinct(),
            siteName = props["og:site_name"]?.firstOrNull()
        )
    }

    fun decodeHtmlEntities(input: String): String {
        return input
            .replace("<br\\s*/?>".toRegex(RegexOption.IGNORE_CASE), "\n")
            .replace("</p>".toRegex(RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .trim()
    }
}

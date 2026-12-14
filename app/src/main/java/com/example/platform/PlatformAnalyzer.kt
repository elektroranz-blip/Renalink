package com.example.platform

import com.example.domain.model.MediaPreview
import com.example.domain.model.Platform

interface PlatformAnalyzer {
    val platform: Platform
    suspend fun analyze(normalizedUrl: String): Result<MediaPreview>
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

        val videos = (props["og:video:secure_url"] ?: emptyList()) +
            (props["og:video:url"] ?: emptyList()) +
            (props["og:video"] ?: emptyList()) +
            (props["twitter:player:stream"] ?: emptyList()) +
            htmlVideoTags

        val audio = (props["og:audio:secure_url"] ?: emptyList()) +
            (props["og:audio"] ?: emptyList()) +
            htmlAudioTags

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

package com.example.platform

import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object PlatformDetector {

    private val videoExtensions = setOf("mp4", "webm", "mov", "m4v", "mkv", "3gp")
    private val audioExtensions = setOf("mp3", "m4a", "aac", "wav", "ogg", "opus", "flac")
    private val photoExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")

    fun detectFromUrl(rawUrl: String): Platform {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return Platform.UNKNOWN

        val candidate = if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) trimmed else "https://$trimmed"

        val host = candidate.toHttpUrlOrNull()?.host?.lowercase() ?: return Platform.UNKNOWN

        return when {
            matchesHost(host, Platform.YOUTUBE.primaryHosts) -> Platform.YOUTUBE
            matchesHost(host, Platform.TIKTOK.primaryHosts) -> Platform.TIKTOK
            matchesHost(host, Platform.INSTAGRAM.primaryHosts) -> Platform.INSTAGRAM
            matchesHost(host, Platform.X_TWITTER.primaryHosts) -> Platform.X_TWITTER
            matchesHost(host, Platform.TERABOX.primaryHosts) -> Platform.TERABOX
            detectDirectMediaTypeByExtension(candidate) != null -> Platform.DIRECT_MEDIA
            else -> Platform.UNKNOWN
        }
    }

    fun detectDirectMediaTypeByExtension(url: String): MediaType? {
        val path = url.toHttpUrlOrNull()?.encodedPath?.lowercase() ?: url.lowercase()
        val ext = path.substringAfterLast('/', "").substringAfterLast('.', "")
        return when {
            ext in videoExtensions -> MediaType.VIDEO
            ext in audioExtensions -> MediaType.AUDIO
            ext in photoExtensions -> MediaType.PHOTO
            else -> null
        }
    }

    private fun matchesHost(host: String, allowedHosts: List<String>): Boolean {
        return allowedHosts.any { target ->
            host == target || host.endsWith(".$target")
        }
    }
}

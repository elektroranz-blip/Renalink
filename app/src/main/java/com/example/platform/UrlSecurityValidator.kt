package com.example.platform

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.InetAddress

sealed class UrlValidationResult {
    data class Valid(val normalizedUrl: String, val httpUrl: HttpUrl) : UrlValidationResult()
    data class Invalid(val reason: String) : UrlValidationResult()
}

object UrlSecurityValidator {

    private val privateOrBlockedHostRegex = Regex(
        pattern = "^(localhost|127\\..*|10\\..*|192\\.168\\..*|169\\.254\\..*|172\\.(1[6-9]|2[0-9]|3[0-1])\\..*|0\\.0\\.0\\.0|::1|\\[::1\\]|.*\\.local|.*\\.internal)$",
        option = RegexOption.IGNORE_CASE
    )

    fun validate(rawInput: String): UrlValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            return UrlValidationResult.Invalid("URL cannot be empty")
        }

        // Block dangerous schemes explicitly
        val lower = trimmed.lowercase()
        if (lower.startsWith("javascript:") ||
            lower.startsWith("data:") ||
            lower.startsWith("file:") ||
            lower.startsWith("content:") ||
            lower.startsWith("ftp:")
        ) {
            return UrlValidationResult.Invalid("Unsupported or unsafe URI scheme")
        }

        if (lower.startsWith("http://")) {
            return UrlValidationResult.Invalid("Only HTTPS URLs are permitted for security")
        }

        val candidate = if (lower.startsWith("https://")) trimmed else "https://$trimmed"
        val parsed = candidate.toHttpUrlOrNull()
            ?: return UrlValidationResult.Invalid("Malformed URL format")

        if (!parsed.isHttps) {
            return UrlValidationResult.Invalid("HTTPS is required")
        }

        if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) {
            return UrlValidationResult.Invalid("Credentials inside URLs are not allowed")
        }

        val host = parsed.host
        if (host.isBlank() || !host.contains('.')) {
            return UrlValidationResult.Invalid("Invalid hostname")
        }

        if (privateOrBlockedHostRegex.matches(host)) {
            return UrlValidationResult.Invalid("Local or private network addresses are blocked")
        }

        // Additional numeric IP check without triggering DNS lookup on main thread
        val bareHost = host.removePrefix("[").removeSuffix("]")
        if (bareHost.all { it.isDigit() || it == '.' || it == ':' || it in 'a'..'f' || it in 'A'..'F' }) {
            val blockedIp = runCatching {
                val addr = InetAddress.getByName(bareHost)
                addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress
            }.getOrDefault(false)
            if (blockedIp) {
                return UrlValidationResult.Invalid("Private IP addresses are blocked")
            }
        }

        return UrlValidationResult.Valid(
            normalizedUrl = parsed.toString(),
            httpUrl = parsed
        )
    }
}

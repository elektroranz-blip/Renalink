package com.example.platform

import com.example.domain.model.DownloadOption
import com.example.domain.model.MediaPreview
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import com.example.platform.direct.DirectMediaAnalyzer
import com.example.platform.instagram.InstagramAnalyzer
import com.example.platform.terabox.TeraboxAnalyzer
import com.example.platform.tiktok.TikTokAnalyzer
import com.example.platform.twitter.TwitterAnalyzer
import com.example.platform.youtube.YouTubeAnalyzer

class PlatformAnalyzerRegistry(
    private val youTubeAnalyzer: YouTubeAnalyzer,
    private val tikTokAnalyzer: TikTokAnalyzer,
    private val instagramAnalyzer: InstagramAnalyzer,
    private val twitterAnalyzer: TwitterAnalyzer,
    private val teraboxAnalyzer: TeraboxAnalyzer,
    private val directMediaAnalyzer: DirectMediaAnalyzer
) {

    suspend fun analyzeInput(rawInput: String): Result<MediaPreview> {
        val lines = rawInput.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) {
            return Result.failure(IllegalArgumentException("Input URL is empty"))
        }

        // Support multi-photo batch when multiple direct HTTPS image links are pasted line-by-line
        if (lines.size > 1) {
            val validatedLines = lines.map { UrlSecurityValidator.validate(it) }
            val firstInvalid = validatedLines.filterIsInstance<UrlValidationResult.Invalid>().firstOrNull()
            if (firstInvalid != null) {
                return Result.failure(IllegalArgumentException(firstInvalid.reason))
            }
            val urls = validatedLines.filterIsInstance<UrlValidationResult.Valid>().map { it.normalizedUrl }
            val allPhotos = urls.all { PlatformDetector.detectDirectMediaTypeByExtension(it) == MediaType.PHOTO }
            if (allPhotos) {
                val firstPlatform = PlatformDetector.detectFromUrl(urls.first())
                val resolvedPlatform = if (firstPlatform == Platform.UNKNOWN) Platform.DIRECT_MEDIA else firstPlatform
                return Result.success(
                    MediaPreview(
                        sourceUrl = urls.first(),
                        normalizedUrl = urls.first(),
                        platform = resolvedPlatform,
                        title = "Multi-Photo Batch (${urls.size} images)",
                        creator = null,
                        description = null,
                        thumbnailUrl = urls.first(),
                        availableOptions = listOf(
                            DownloadOption(
                                id = "batch_photos_${urls.size}",
                                label = "Download ${urls.size} Photos",
                                mediaType = MediaType.PHOTO,
                                qualityLabel = "Batch (${urls.size} files)",
                                formatExt = "jpg",
                                downloadUrl = urls.first(),
                                galleryUrls = urls
                            )
                        ),
                        isDownloadable = true,
                        openInAppUrl = urls.first(),
                        apiSourceLabel = "Multi-URL Photo Batch"
                    )
                )
            }
        }

        val validation = UrlSecurityValidator.validate(lines.first())
        if (validation is UrlValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(validation.reason))
        }

        val normalizedUrl = (validation as UrlValidationResult.Valid).normalizedUrl
        val platform = PlatformDetector.detectFromUrl(normalizedUrl)

        return when (platform) {
            Platform.YOUTUBE -> youTubeAnalyzer.analyze(normalizedUrl)
            Platform.TIKTOK -> tikTokAnalyzer.analyze(normalizedUrl)
            Platform.INSTAGRAM -> instagramAnalyzer.analyze(normalizedUrl)
            Platform.X_TWITTER -> twitterAnalyzer.analyze(normalizedUrl)
            Platform.TERABOX -> teraboxAnalyzer.analyze(normalizedUrl)
            Platform.DIRECT_MEDIA, Platform.UNKNOWN -> directMediaAnalyzer.analyze(normalizedUrl)
        }
    }
}

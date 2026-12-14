package com.example

import com.example.domain.model.MediaCategory
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import com.example.platform.PlatformDetector
import com.example.platform.UrlSecurityValidator
import com.example.platform.UrlValidationResult
import com.example.platform.youtube.YouTubeAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun platformDetector_identifiesAllMajorPlatforms() {
        assertEquals(Platform.TIKTOK, PlatformDetector.detectFromUrl("https://www.tiktok.com/@creator/video/123456"))
        assertEquals(Platform.TIKTOK, PlatformDetector.detectFromUrl("https://vm.tiktok.com/ZM6abc/"))
        assertEquals(Platform.YOUTUBE, PlatformDetector.detectFromUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals(Platform.YOUTUBE, PlatformDetector.detectFromUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(Platform.INSTAGRAM, PlatformDetector.detectFromUrl("https://www.instagram.com/reel/Cx12345/"))
        assertEquals(Platform.X_TWITTER, PlatformDetector.detectFromUrl("https://x.com/user/status/123456789"))
        assertEquals(Platform.TERABOX, PlatformDetector.detectFromUrl("https://1024terabox.com/s/1abcDEF"))
        assertEquals(Platform.DIRECT_MEDIA, PlatformDetector.detectFromUrl("https://cdn.example.com/clip.mp4"))
    }

    @Test
    fun urlSecurityValidator_blocksHttpAndPrivateAddresses() {
        assertTrue(UrlSecurityValidator.validate("http://example.com/video.mp4") is UrlValidationResult.Invalid)
        assertTrue(UrlSecurityValidator.validate("javascript:alert(1)") is UrlValidationResult.Invalid)
        assertTrue(UrlSecurityValidator.validate("https://localhost/test.mp4") is UrlValidationResult.Invalid)
        assertTrue(UrlSecurityValidator.validate("https://127.0.0.1/test.mp4") is UrlValidationResult.Invalid)
        assertTrue(UrlSecurityValidator.validate("https://192.168.1.5/test.mp4") is UrlValidationResult.Invalid)
        assertTrue(UrlSecurityValidator.validate("https://www.youtube.com/watch?v=dQw4w9WgXcQ") is UrlValidationResult.Valid)
    }

    @Test
    fun youtubeHelpers_extractVideoIdAndParseDuration() {
        assertEquals("dQw4w9WgXcQ", YouTubeAnalyzer.extractVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("abc123XYZ", YouTubeAnalyzer.extractVideoId("https://youtu.be/abc123XYZ"))
        assertEquals("short999", YouTubeAnalyzer.extractVideoId("https://www.youtube.com/shorts/short999"))
        assertEquals(3725L, YouTubeAnalyzer.parseIso8601Duration("PT1H2M5S"))
        assertEquals(185L, YouTubeAnalyzer.parseIso8601Duration("PT3M5S"))
    }

    @Test
    fun mediaCategory_resolvesCorrectPlatformAndTypeBucket() {
        assertEquals(MediaCategory.TIKTOK_VIDEO, MediaCategory.resolve(Platform.TIKTOK, MediaType.VIDEO))
        assertEquals(MediaCategory.TIKTOK_PHOTO, MediaCategory.resolve(Platform.TIKTOK, MediaType.PHOTO))
        assertEquals(MediaCategory.YOUTUBE_AUDIO, MediaCategory.resolve(Platform.YOUTUBE, MediaType.AUDIO))
        assertEquals(MediaCategory.INSTAGRAM_PHOTO, MediaCategory.resolve(Platform.INSTAGRAM, MediaType.PHOTO))
        assertEquals(MediaCategory.X_VIDEO, MediaCategory.resolve(Platform.X_TWITTER, MediaType.VIDEO))
        assertEquals(MediaCategory.TERABOX_AUDIO, MediaCategory.resolve(Platform.TERABOX, MediaType.AUDIO))
    }

    @Test
    fun htmlMetadataParser_extractsOpenGraphAndVideoTags() {
        val html = """
            <html><head>
            <meta property="og:title" content="Sample Title" />
            <meta property="og:description" content="Line1&#10;#tag" />
            <meta property="og:image" content="https://cdn.example.com/cover.jpg" />
            <meta property="og:video:secure_url" content="https://cdn.example.com/video.mp4" />
            </head><body>
            <video src="https://cdn.example.com/fallback.mp4"></video>
            </body></html>
        """.trimIndent()
        val parsed = com.example.platform.HtmlMetadataParser.parseOpenGraph(html)
        assertEquals("Sample Title", parsed.title)
        assertEquals(listOf("https://cdn.example.com/cover.jpg"), parsed.images)
        assertEquals(
            listOf("https://cdn.example.com/video.mp4", "https://cdn.example.com/fallback.mp4"),
            parsed.videos
        )
    }

    @Test
    fun redirectResolver_stripsTrackingParamsPreservingRequiredOnes() {
        val cleaned = com.example.platform.RedirectResolver.stripTrackingParams(
            "https://www.tiktok.com/@creator/video/123456?_t=8abc&_r=1&is_from_webapp=1"
        )
        assertEquals("https://www.tiktok.com/@creator/video/123456", cleaned)

        val ytKept = com.example.platform.RedirectResolver.stripTrackingParams(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ&si=tracking123",
            keepParams = setOf("v")
        )
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", ytKept)
    }
}

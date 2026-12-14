package com.example.domain.model

enum class Platform(
    val displayName: String,
    val shortCode: String,
    val primaryHosts: List<String>,
    val supportedCategories: List<MediaCategory>,
    val supportsMetadataLookup: Boolean
) {
    TIKTOK(
        displayName = "TikTok",
        shortCode = "TT",
        primaryHosts = listOf("tiktok.com", "vm.tiktok.com", "vt.tiktok.com", "m.tiktok.com"),
        supportedCategories = listOf(
            MediaCategory.TIKTOK_VIDEO,
            MediaCategory.TIKTOK_PHOTO,
            MediaCategory.TIKTOK_AUDIO
        ),
        supportsMetadataLookup = true
    ),
    YOUTUBE(
        displayName = "YouTube",
        shortCode = "YT",
        primaryHosts = listOf("youtube.com", "youtu.be", "m.youtube.com", "music.youtube.com"),
        supportedCategories = listOf(
            MediaCategory.YOUTUBE_VIDEO,
            MediaCategory.YOUTUBE_AUDIO
        ),
        supportsMetadataLookup = true
    ),
    INSTAGRAM(
        displayName = "Instagram",
        shortCode = "IG",
        primaryHosts = listOf("instagram.com", "instagr.am"),
        supportedCategories = listOf(
            MediaCategory.INSTAGRAM_VIDEO,
            MediaCategory.INSTAGRAM_PHOTO,
            MediaCategory.INSTAGRAM_AUDIO
        ),
        supportsMetadataLookup = true
    ),
    X_TWITTER(
        displayName = "X (Twitter)",
        shortCode = "X",
        primaryHosts = listOf("x.com", "twitter.com", "mobile.twitter.com", "t.co"),
        supportedCategories = listOf(
            MediaCategory.X_VIDEO,
            MediaCategory.X_PHOTO,
            MediaCategory.X_AUDIO
        ),
        supportsMetadataLookup = true
    ),
    TERABOX(
        displayName = "Terabox",
        shortCode = "TB",
        primaryHosts = listOf("terabox.com", "1024terabox.com", "teraboxapp.com", "4funbox.com", "teraboxlink.com"),
        supportedCategories = listOf(
            MediaCategory.TERABOX_VIDEO,
            MediaCategory.TERABOX_PHOTO,
            MediaCategory.TERABOX_AUDIO
        ),
        supportsMetadataLookup = true
    ),
    DIRECT_MEDIA(
        displayName = "Direct HTTPS",
        shortCode = "URL",
        primaryHosts = emptyList(),
        supportedCategories = listOf(
            MediaCategory.DIRECT_VIDEO,
            MediaCategory.DIRECT_PHOTO,
            MediaCategory.DIRECT_AUDIO
        ),
        supportsMetadataLookup = true
    ),
    UNKNOWN(
        displayName = "Unsupported",
        shortCode = "?",
        primaryHosts = emptyList(),
        supportedCategories = emptyList(),
        supportsMetadataLookup = false
    );

    companion object {
        fun fromNameOrDefault(name: String): Platform =
            entries.firstOrNull { it.name == name } ?: UNKNOWN
    }
}

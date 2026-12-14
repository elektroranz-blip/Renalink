package com.example.domain.model

enum class MediaType(val labelEn: String, val labelId: String) {
    VIDEO("Video", "Video"),
    AUDIO("Audio", "Audio"),
    PHOTO("Photo", "Foto");

    fun displayLabel(language: AppLanguage): String =
        if (language == AppLanguage.INDONESIAN) labelId else labelEn

    companion object {
        fun fromNameOrDefault(name: String): MediaType =
            entries.firstOrNull { it.name == name } ?: VIDEO
    }
}

enum class MediaCategory(
    val platform: Platform,
    val mediaType: MediaType,
    val labelEn: String,
    val labelId: String
) {
    TIKTOK_VIDEO(Platform.TIKTOK, MediaType.VIDEO, "TikTok Video", "Video TikTok"),
    TIKTOK_PHOTO(Platform.TIKTOK, MediaType.PHOTO, "TikTok Photo", "Foto TikTok"),
    TIKTOK_AUDIO(Platform.TIKTOK, MediaType.AUDIO, "TikTok Audio", "Audio TikTok"),

    YOUTUBE_VIDEO(Platform.YOUTUBE, MediaType.VIDEO, "YouTube Video", "Video YouTube"),
    YOUTUBE_AUDIO(Platform.YOUTUBE, MediaType.AUDIO, "YouTube Audio", "Audio YouTube"),

    INSTAGRAM_VIDEO(Platform.INSTAGRAM, MediaType.VIDEO, "Instagram Video", "Video Instagram"),
    INSTAGRAM_PHOTO(Platform.INSTAGRAM, MediaType.PHOTO, "Instagram Photo", "Foto Instagram"),
    INSTAGRAM_AUDIO(Platform.INSTAGRAM, MediaType.AUDIO, "Instagram Audio", "Audio Instagram"),

    X_VIDEO(Platform.X_TWITTER, MediaType.VIDEO, "X Video", "Video X"),
    X_PHOTO(Platform.X_TWITTER, MediaType.PHOTO, "X Photo", "Foto X"),
    X_AUDIO(Platform.X_TWITTER, MediaType.AUDIO, "X Audio", "Audio X"),

    TERABOX_VIDEO(Platform.TERABOX, MediaType.VIDEO, "Terabox Video", "Video Terabox"),
    TERABOX_PHOTO(Platform.TERABOX, MediaType.PHOTO, "Terabox Photo", "Foto Terabox"),
    TERABOX_AUDIO(Platform.TERABOX, MediaType.AUDIO, "Terabox Audio", "Audio Terabox"),

    DIRECT_VIDEO(Platform.DIRECT_MEDIA, MediaType.VIDEO, "Direct Video", "Video Langsung"),
    DIRECT_PHOTO(Platform.DIRECT_MEDIA, MediaType.PHOTO, "Direct Photo", "Foto Langsung"),
    DIRECT_AUDIO(Platform.DIRECT_MEDIA, MediaType.AUDIO, "Direct Audio", "Audio Langsung");

    fun displayLabel(language: AppLanguage): String =
        if (language == AppLanguage.INDONESIAN) labelId else labelEn

    companion object {
        fun resolve(platform: Platform, mediaType: MediaType): MediaCategory {
            return entries.firstOrNull { it.platform == platform && it.mediaType == mediaType }
                ?: when (mediaType) {
                    MediaType.VIDEO -> DIRECT_VIDEO
                    MediaType.AUDIO -> DIRECT_AUDIO
                    MediaType.PHOTO -> DIRECT_PHOTO
                }
        }

        fun fromNameOrResolve(name: String?, platform: Platform, mediaType: MediaType): MediaCategory {
            return entries.firstOrNull { it.name == name } ?: resolve(platform, mediaType)
        }
    }
}

package com.example.domain.model

data class DownloadOption(
    val id: String,
    val label: String,
    val mediaType: MediaType,
    val qualityLabel: String,
    val formatExt: String,
    val downloadUrl: String,
    val estimatedSizeBytes: Long? = null,
    val extractAudioFromVideo: Boolean = false,
    val galleryUrls: List<String> = emptyList()
)

data class MediaPreview(
    val sourceUrl: String,
    val normalizedUrl: String,
    val platform: Platform,
    val title: String,
    val creator: String? = null,
    val description: String? = null,
    val thumbnailUrl: String? = null,
    val durationSeconds: Long? = null,
    val resolutionLabel: String? = null,
    val availableOptions: List<DownloadOption> = emptyList(),
    val isDownloadable: Boolean = false,
    val statusNotice: String? = null,
    val openInAppUrl: String = normalizedUrl,
    val apiSourceLabel: String = ""
)

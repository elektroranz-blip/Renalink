package com.example.domain.model

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    CONVERTING,
    COMPLETED,
    FAILED,
    CANCELLED,
    METADATA_ONLY;

    val isActive: Boolean
        get() = this == QUEUED || this == DOWNLOADING || this == PAUSED || this == CONVERTING

    companion object {
        fun fromNameOrDefault(name: String): DownloadStatus =
            entries.firstOrNull { it.name == name } ?: FAILED
    }
}

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM;

    companion object {
        fun fromNameOrDefault(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    INDONESIAN("id", "Bahasa Indonesia");

    companion object {
        fun fromCodeOrDefault(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: INDONESIAN
    }
}

enum class DownloadLocationMode {
    PUBLIC_MEDIA_STORE,
    APP_PRIVATE_FOLDER;

    companion object {
        fun fromNameOrDefault(name: String?): DownloadLocationMode =
            entries.firstOrNull { it.name == name } ?: PUBLIC_MEDIA_STORE
    }
}

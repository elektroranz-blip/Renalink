package com.example.utils

import com.example.domain.model.AppLanguage
import com.example.domain.model.DownloadStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppStrings(
    val navHome: String,
    val navDownloads: String,
    val navHistory: String,
    val navSettings: String,
    val homeGreeting: String,
    val homeSubtitle: String,
    val urlHint: String,
    val paste: String,
    val clear: String,
    val analyzeLink: String,
    val downloadNow: String,
    val analyzing: String,
    val detectedPlatform: String,
    val validHttpsUrl: String,
    val invalidUrlError: String,
    val unsupportedPlatformNote: String,
    val mediaPreviewTitle: String,
    val creatorLabel: String,
    val durationLabel: String,
    val resolutionLabel: String,
    val formatOptionsTitle: String,
    val copyDescription: String,
    val descriptionCopied: String,
    val openInOfficialApp: String,
    val recentDownloads: String,
    val noRecentDownloads: String,
    val clipboardEmpty: String,
    val pastedFromClipboard: String,
    val downloadsTitle: String,
    val activeQueueTitle: String,
    val savedMediaTitle: String,
    val searchDownloadsHint: String,
    val allPlatforms: String,
    val allTypes: String,
    val noSavedMediaTitle: String,
    val noSavedMediaBody: String,
    val pause: String,
    val resume: String,
    val cancel: String,
    val retry: String,
    val play: String,
    val share: String,
    val openFile: String,
    val delete: String,
    val deleteDialogTitle: String,
    val deleteDialogBody: String,
    val removeEntryOnly: String,
    val deleteWithFile: String,
    val historyTitle: String,
    val clearHistory: String,
    val clearHistoryTitle: String,
    val clearHistoryBody: String,
    val confirmClear: String,
    val noHistoryTitle: String,
    val noHistoryBody: String,
    val settingsTitle: String,
    val themeModeTitle: String,
    val themeLight: String,
    val themeDark: String,
    val themeSystem: String,
    val languageTitle: String,
    val downloadLocationTitle: String,
    val locationPublicGallery: String,
    val locationPublicGalleryDesc: String,
    val locationAppPrivate: String,
    val locationAppPrivateDesc: String,
    val clipboardSettingsTitle: String,
    val clearUrlOnDownload: String,
    val showPasteTip: String,
    val clipboardPrivacyNote: String,
    val notificationSettingsTitle: String,
    val enableNotifications: String,
    val wifiOnlyDownloads: String,
    val storageInfoTitle: String,
    val savedMediaUsage: String,
    val cacheUsage: String,
    val clearCache: String,
    val cacheCleared: String,
    val aboutTitle: String,
    val privacyPolicyTitle: String,
    val appVersionTitle: String,
    val close: String,
    val statusQueued: String,
    val statusDownloading: String,
    val statusPaused: String,
    val statusConverting: String,
    val statusCompleted: String,
    val statusFailed: String,
    val statusCancelled: String,
    val statusMetadataOnly: String
) {
    fun statusLabel(status: DownloadStatus): String = when (status) {
        DownloadStatus.QUEUED -> statusQueued
        DownloadStatus.DOWNLOADING -> statusDownloading
        DownloadStatus.PAUSED -> statusPaused
        DownloadStatus.CONVERTING -> statusConverting
        DownloadStatus.COMPLETED -> statusCompleted
        DownloadStatus.FAILED -> statusFailed
        DownloadStatus.CANCELLED -> statusCancelled
        DownloadStatus.METADATA_ONLY -> statusMetadataOnly
    }
}

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.INDONESIAN -> AppStrings(
        navHome = "Beranda",
        navDownloads = "Unduhan",
        navHistory = "Riwayat",
        navSettings = "Pengaturan",
        homeGreeting = "Analisis & Pengelola Media Terpadu",
        homeSubtitle = "Tempel tautan TikTok, YouTube, Instagram, X, Terabox, atau URL media HTTPS langsung.",
        urlHint = "Tempel tautan media HTTPS...",
        paste = "Tempel",
        clear = "Hapus",
        analyzeLink = "Proses Tautan",
        downloadNow = "Unduh Sekarang",
        analyzing = "Memeriksa...",
        detectedPlatform = "Platform Terdeteksi",
        validHttpsUrl = "URL HTTPS valid & siap diperiksa",
        invalidUrlError = "Masukkan URL HTTPS yang valid (contoh: https://...)",
        unsupportedPlatformNote = "Domain tidak dikenali sebagai salah satu dari 5 platform utama atau tautan media langsung.",
        mediaPreviewTitle = "Pratinjau Media",
        creatorLabel = "Kreator",
        durationLabel = "Durasi",
        resolutionLabel = "Resolusi",
        formatOptionsTitle = "Pilihan Format & Tindakan",
        copyDescription = "Salin Deskripsi",
        descriptionCopied = "Deskripsi berhasil disalin ke clipboard",
        openInOfficialApp = "Buka di Platform Resmi",
        recentDownloads = "Unduhan Terbaru",
        noRecentDownloads = "Belum ada media tersimpan. Tautan yang berhasil diunduh akan muncul di sini.",
        clipboardEmpty = "Clipboard kosong atau tidak berisi teks",
        pastedFromClipboard = "Tautan ditempel dari clipboard",
        downloadsTitle = "Pengelola Unduhan",
        activeQueueTitle = "Antrean Aktif",
        savedMediaTitle = "Pustaka Media Tersimpan",
        searchDownloadsHint = "Cari nama file, kreator, atau kategori...",
        allPlatforms = "Semua",
        allTypes = "Semua Jenis",
        noSavedMediaTitle = "Belum Ada Media di Kategori Ini",
        noSavedMediaBody = "Media yang benar-benar berhasil disimpan akan dikelompokkan otomatis berdasarkan platform dan jenisnya.",
        pause = "Jeda",
        resume = "Lanjut",
        cancel = "Batal",
        retry = "Coba Lagi",
        play = "Putar",
        share = "Bagikan",
        openFile = "Buka File",
        delete = "Hapus",
        deleteDialogTitle = "Hapus Item Unduhan",
        deleteDialogBody = "Pilih apakah hanya menghapus catatan dari daftar atau ikut menghapus file fisik dari penyimpanan perangkat.",
        removeEntryOnly = "Hapus Catatan Saja",
        deleteWithFile = "Hapus File & Catatan",
        historyTitle = "Riwayat Aktivitas",
        clearHistory = "Bersihkan Riwayat",
        clearHistoryTitle = "Bersihkan Semua Riwayat?",
        clearHistoryBody = "Tindakan ini hanya menghapus catatan log aktivitas tautan. File media yang sudah diunduh tetap aman.",
        confirmClear = "Bersihkan",
        noHistoryTitle = "Riwayat Masih Kosong",
        noHistoryBody = "Setiap tautan yang Anda analisis atau unduh akan tercatat di sini beserta status hasilnya.",
        settingsTitle = "Pengaturan",
        themeModeTitle = "Mode Tema",
        themeLight = "Terang",
        themeDark = "Gelap",
        themeSystem = "Ikuti Sistem",
        languageTitle = "Bahasa Antarmuka",
        downloadLocationTitle = "Lokasi Penyimpanan",
        locationPublicGallery = "Galeri / MediaStore Publik",
        locationPublicGalleryDesc = "Simpan ke Movies, Music, dan Pictures/Renalink agar terbaca galeri sistem",
        locationAppPrivate = "Folder Privat Aplikasi",
        locationAppPrivateDesc = "Simpan di penyimpanan internal privat Renalink (dapat dibagikan via FileProvider)",
        clipboardSettingsTitle = "Pengaturan Clipboard",
        clearUrlOnDownload = "Bersihkan kolom URL setelah unduhan dimulai",
        showPasteTip = "Tampilkan petunjuk tempel manual di Beranda",
        clipboardPrivacyNote = "Renalink tidak pernah membaca clipboard di latar belakang. Clipboard hanya diakses saat Anda menekan tombol Tempel.",
        notificationSettingsTitle = "Notifikasi & Jaringan",
        enableNotifications = "Notifikasi progres & penyelesaian unduhan",
        wifiOnlyDownloads = "Unduh hanya melalui Wi-Fi",
        storageInfoTitle = "Informasi Penyimpanan",
        savedMediaUsage = "Total Media Tersimpan",
        cacheUsage = "Cache & File Sementara",
        clearCache = "Bersihkan Cache",
        cacheCleared = "Cache sementara berhasil dibersihkan",
        aboutTitle = "Tentang Renalink",
        privacyPolicyTitle = "Kebijakan Privasi",
        appVersionTitle = "Versi Aplikasi",
        close = "Tutup",
        statusQueued = "Antre",
        statusDownloading = "Mengunduh",
        statusPaused = "Dijeda",
        statusConverting = "Ekstrak Audio",
        statusCompleted = "Selesai",
        statusFailed = "Gagal",
        statusCancelled = "Dibatalkan",
        statusMetadataOnly = "Metadata Saja"
    )
    AppLanguage.ENGLISH -> AppStrings(
        navHome = "Home",
        navDownloads = "Downloads",
        navHistory = "History",
        navSettings = "Settings",
        homeGreeting = "Unified Media Link Analyzer & Manager",
        homeSubtitle = "Paste a TikTok, YouTube, Instagram, X, Terabox, or direct HTTPS media link.",
        urlHint = "Paste HTTPS media URL...",
        paste = "Paste",
        clear = "Clear",
        analyzeLink = "Process Link",
        downloadNow = "Download Now",
        analyzing = "Inspecting...",
        detectedPlatform = "Detected Platform",
        validHttpsUrl = "Valid HTTPS URL ready for inspection",
        invalidUrlError = "Enter a valid HTTPS URL (e.g. https://...)",
        unsupportedPlatformNote = "Domain is not one of the 5 major platforms or a direct HTTPS media file.",
        mediaPreviewTitle = "Media Preview",
        creatorLabel = "Creator",
        durationLabel = "Duration",
        resolutionLabel = "Resolution",
        formatOptionsTitle = "Format & Action Options",
        copyDescription = "Copy Description",
        descriptionCopied = "Description copied to clipboard",
        openInOfficialApp = "Open on Official Platform",
        recentDownloads = "Recent Downloads",
        noRecentDownloads = "No saved media yet. Successfully downloaded files will appear here.",
        clipboardEmpty = "Clipboard is empty or contains no text",
        pastedFromClipboard = "Link pasted from clipboard",
        downloadsTitle = "Download Manager",
        activeQueueTitle = "Active Queue",
        savedMediaTitle = "Saved Media Library",
        searchDownloadsHint = "Search filename, creator, or category...",
        allPlatforms = "All",
        allTypes = "All Types",
        noSavedMediaTitle = "No Media in This Category",
        noSavedMediaBody = "Only successfully stored media files appear here, grouped automatically by platform and media type.",
        pause = "Pause",
        resume = "Resume",
        cancel = "Cancel",
        retry = "Retry",
        play = "Play",
        share = "Share",
        openFile = "Open File",
        delete = "Delete",
        deleteDialogTitle = "Delete Download Item",
        deleteDialogBody = "Choose whether to remove only this list entry or permanently delete the physical file from storage.",
        removeEntryOnly = "Remove Entry Only",
        deleteWithFile = "Delete File & Entry",
        historyTitle = "Activity History",
        clearHistory = "Clear History",
        clearHistoryTitle = "Clear All History?",
        clearHistoryBody = "This removes link activity records only. Downloaded media files remain safely on your device.",
        confirmClear = "Clear",
        noHistoryTitle = "No History Yet",
        noHistoryBody = "Every link you analyze or download is logged here with its outcome status.",
        settingsTitle = "Settings",
        themeModeTitle = "Theme Mode",
        themeLight = "Light",
        themeDark = "Dark",
        themeSystem = "System Default",
        languageTitle = "Interface Language",
        downloadLocationTitle = "Download Location",
        locationPublicGallery = "Public MediaStore Gallery",
        locationPublicGalleryDesc = "Save under Movies, Music, and Pictures/Renalink so system gallery indexes files",
        locationAppPrivate = "App Private Folder",
        locationAppPrivateDesc = "Store inside Renalink internal folder (shareable via FileProvider)",
        clipboardSettingsTitle = "Clipboard Settings",
        clearUrlOnDownload = "Clear URL input after queuing a download",
        showPasteTip = "Show manual paste guidance on Home",
        clipboardPrivacyNote = "Renalink never reads your clipboard in the background. Clipboard access occurs only when you tap Paste.",
        notificationSettingsTitle = "Notifications & Network",
        enableNotifications = "Download progress & completion alerts",
        wifiOnlyDownloads = "Download over Wi-Fi only",
        storageInfoTitle = "Storage Information",
        savedMediaUsage = "Total Saved Media",
        cacheUsage = "Cache & Temporary Parts",
        clearCache = "Clear Cache",
        cacheCleared = "Temporary cache cleared",
        aboutTitle = "About Renalink",
        privacyPolicyTitle = "Privacy Policy",
        appVersionTitle = "Application Version",
        close = "Close",
        statusQueued = "Queued",
        statusDownloading = "Downloading",
        statusPaused = "Paused",
        statusConverting = "Extracting Audio",
        statusCompleted = "Completed",
        statusFailed = "Failed",
        statusCancelled = "Cancelled",
        statusMetadataOnly = "Metadata Only"
    )
}

object FormatUtils {
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        var value = bytes.toDouble()
        var unitIdx = 0
        while (value >= 1024.0 && unitIdx < units.lastIndex) {
            value /= 1024.0
            unitIdx++
        }
        return if (unitIdx == 0) "$bytes B" else String.format(Locale.US, "%.1f %s", value, units[unitIdx])
    }

    fun formatDuration(seconds: Long?): String {
        if (seconds == null || seconds <= 0L) return "--:--"
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hrs > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatDate(timestamp: Long): String {
        val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        return formatter.format(Date(timestamp))
    }

    fun sanitizeFilename(raw: String, maxLen: Int = 64): String {
        val cleaned = raw
            .replace(Regex("[^a-zA-Z0-9._\\-\\s]"), "_")
            .replace(Regex("\\s+"), "_")
            .trim('_')
            .ifBlank { "renalink_media_${System.currentTimeMillis()}" }
        return if (cleaned.length > maxLen) cleaned.take(maxLen) else cleaned
    }
}

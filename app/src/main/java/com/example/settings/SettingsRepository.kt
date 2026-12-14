package com.example.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.DownloadLocationMode
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.renalinkDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "renalink_settings"
)

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.INDONESIAN,
    val downloadLocation: DownloadLocationMode = DownloadLocationMode.PUBLIC_MEDIA_STORE,
    val clearUrlAfterDownload: Boolean = false,
    val showQuickPasteHint: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val wifiOnlyDownloads: Boolean = false
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("app_language")
        val DOWNLOAD_LOCATION = stringPreferencesKey("download_location")
        val CLEAR_URL_AFTER_DOWNLOAD = booleanPreferencesKey("clear_url_after_download")
        val SHOW_QUICK_PASTE_HINT = booleanPreferencesKey("show_quick_paste_hint")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
    }

    val settingsFlow: Flow<UserSettings> = context.renalinkDataStore.data.map { prefs ->
        UserSettings(
            themeMode = ThemeMode.fromNameOrDefault(prefs[Keys.THEME_MODE]),
            language = AppLanguage.fromCodeOrDefault(prefs[Keys.LANGUAGE]),
            downloadLocation = DownloadLocationMode.fromNameOrDefault(prefs[Keys.DOWNLOAD_LOCATION]),
            clearUrlAfterDownload = prefs[Keys.CLEAR_URL_AFTER_DOWNLOAD] ?: false,
            showQuickPasteHint = prefs[Keys.SHOW_QUICK_PASTE_HINT] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.renalinkDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.renalinkDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDownloadLocation(location: DownloadLocationMode) {
        context.renalinkDataStore.edit { it[Keys.DOWNLOAD_LOCATION] = location.name }
    }

    suspend fun setClearUrlAfterDownload(enabled: Boolean) {
        context.renalinkDataStore.edit { it[Keys.CLEAR_URL_AFTER_DOWNLOAD] = enabled }
    }

    suspend fun setShowQuickPasteHint(enabled: Boolean) {
        context.renalinkDataStore.edit { it[Keys.SHOW_QUICK_PASTE_HINT] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.renalinkDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        context.renalinkDataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = enabled }
    }
}

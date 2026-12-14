package com.example.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.DownloadDao
import com.example.domain.model.AppLanguage
import com.example.domain.model.DownloadLocationMode
import com.example.domain.model.ThemeMode
import com.example.downloader.MediaStorageManager
import com.example.settings.SettingsRepository
import com.example.settings.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class StorageStats(
    val savedMediaBytes: Long = 0L,
    val cacheBytes: Long = 0L
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val storageManager: MediaStorageManager,
    private val downloadDao: DownloadDao
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        refreshStorageStats()
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val dbBytes = downloadDao.observeTotalCompletedBytes().first()
            val privateBytes = withContext(Dispatchers.IO) {
                storageManager.calculatePrivateStorageBytes()
            }
            val cacheBytes = withContext(Dispatchers.IO) {
                storageManager.calculateCacheBytes()
            }
            _storageStats.update {
                StorageStats(
                    savedMediaBytes = maxOf(dbBytes, privateBytes),
                    cacheBytes = cacheBytes
                )
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepository.setLanguage(language) }
    }

    fun setDownloadLocation(location: DownloadLocationMode) {
        viewModelScope.launch { settingsRepository.setDownloadLocation(location) }
    }

    fun setClearUrlAfterDownload(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setClearUrlAfterDownload(enabled) }
    }

    fun setShowQuickPasteHint(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowQuickPasteHint(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setNotificationsEnabled(enabled) }
    }

    fun setWifiOnlyDownloads(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWifiOnlyDownloads(enabled) }
    }

    fun clearCache(confirmationText: String) {
        viewModelScope.launch {
            val activeParts = downloadDao.observeQueueDownloads().first()
                .mapNotNull { it.partialFilePath }
                .toSet()
            storageManager.clearTemporaryCache(activeParts)
            refreshStorageStats()
            _snackbarMessage.value = confirmationText
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val storageManager: MediaStorageManager,
        private val downloadDao: DownloadDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(settingsRepository, storageManager, downloadDao) as T
        }
    }
}

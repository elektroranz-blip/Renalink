package com.example.ui.screens.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.DownloadDao
import com.example.data.database.DownloadEntity
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import com.example.downloader.DownloadOrchestrator
import com.example.downloader.MediaStorageManager
import com.example.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DownloadsFilterState(
    val selectedPlatform: Platform? = null,
    val selectedMediaType: MediaType? = null,
    val searchQuery: String = "",
    val isGridView: Boolean = false
)

class DownloadsViewModel(
    private val downloadDao: DownloadDao,
    private val orchestrator: DownloadOrchestrator,
    private val storageManager: MediaStorageManager,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _filterState = MutableStateFlow(DownloadsFilterState())
    val filterState: StateFlow<DownloadsFilterState> = _filterState.asStateFlow()

    val queueItems: StateFlow<List<DownloadEntity>> = downloadDao.observeQueueDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allCompleted: StateFlow<List<DownloadEntity>> = downloadDao.observeCompletedDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredCompleted: StateFlow<List<DownloadEntity>> = combine(
        allCompleted,
        _filterState
    ) { items, filter ->
        val q = filter.searchQuery.trim().lowercase()
        items.filter { item ->
            val matchesPlatform = filter.selectedPlatform == null || item.platform == filter.selectedPlatform
            val matchesType = filter.selectedMediaType == null || item.mediaType == filter.selectedMediaType
            val matchesQuery = q.isEmpty() ||
                item.fileName.lowercase().contains(q) ||
                item.displayTitle.lowercase().contains(q) ||
                (item.creator?.lowercase()?.contains(q) == true)
            matchesPlatform && matchesType && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setPlatformFilter(platform: Platform?) {
        _filterState.update { it.copy(selectedPlatform = platform) }
    }

    fun setMediaTypeFilter(mediaType: MediaType?) {
        _filterState.update { it.copy(selectedMediaType = mediaType) }
    }

    fun setSearchQuery(query: String) {
        _filterState.update { it.copy(searchQuery = query) }
    }

    fun toggleViewMode() {
        _filterState.update { it.copy(isGridView = !it.isGridView) }
    }

    fun pause(id: String) {
        viewModelScope.launch { orchestrator.pauseDownload(id) }
    }

    fun resume(id: String) {
        viewModelScope.launch {
            val wifiOnly = settingsRepository.settingsFlow.first().wifiOnlyDownloads
            orchestrator.resumeDownload(id, wifiOnly)
        }
    }

    fun retry(id: String) {
        viewModelScope.launch {
            val wifiOnly = settingsRepository.settingsFlow.first().wifiOnlyDownloads
            orchestrator.retryDownload(id, wifiOnly)
        }
    }

    fun cancel(id: String) {
        viewModelScope.launch { orchestrator.cancelDownload(id) }
    }

    fun deleteEntry(item: DownloadEntity, deletePhysicalFile: Boolean) {
        viewModelScope.launch {
            if (deletePhysicalFile) {
                storageManager.deletePhysicalMedia(item.localUri, item.localPath)
            }
            downloadDao.deleteById(item.id)
        }
    }

    class Factory(
        private val downloadDao: DownloadDao,
        private val orchestrator: DownloadOrchestrator,
        private val storageManager: MediaStorageManager,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DownloadsViewModel(downloadDao, orchestrator, storageManager, settingsRepository) as T
        }
    }
}

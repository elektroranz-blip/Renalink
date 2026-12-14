package com.example.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.DownloadDao
import com.example.data.database.DownloadEntity
import com.example.data.database.HistoryDao
import com.example.data.database.HistoryEntity
import com.example.domain.model.DownloadOption
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaPreview
import com.example.domain.model.Platform
import com.example.downloader.DownloadOrchestrator
import com.example.platform.PlatformAnalyzerRegistry
import com.example.platform.PlatformDetector
import com.example.platform.UrlSecurityValidator
import com.example.platform.UrlValidationResult
import com.example.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data object Loading : AnalysisUiState
    data class Success(val preview: MediaPreview) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}

data class HomeUiState(
    val urlInput: String = "",
    val detectedPlatform: Platform = Platform.UNKNOWN,
    val isUrlValid: Boolean = false,
    val validationMessage: String? = null,
    val analysisState: AnalysisUiState = AnalysisUiState.Idle,
    val selectedOptionId: String? = null,
    val snackbarEvent: String? = null
)

class HomeViewModel(
    private val analyzerRegistry: PlatformAnalyzerRegistry,
    private val orchestrator: DownloadOrchestrator,
    private val downloadDao: DownloadDao,
    private val historyDao: HistoryDao,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val recentDownloads: StateFlow<List<DownloadEntity>> = downloadDao.observeRecentCompleted(5)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onUrlChanged(newUrl: String) {
        val trimmed = newUrl.trim()
        val firstLine = trimmed.lines().firstOrNull { it.isNotBlank() }.orEmpty()
        val detected = if (firstLine.isBlank()) Platform.UNKNOWN else PlatformDetector.detectFromUrl(firstLine)
        val validation = if (firstLine.isBlank()) null else UrlSecurityValidator.validate(firstLine)

        _uiState.update { state ->
            state.copy(
                urlInput = newUrl,
                detectedPlatform = detected,
                isUrlValid = validation is UrlValidationResult.Valid,
                validationMessage = when (validation) {
                    is UrlValidationResult.Invalid -> validation.reason
                    else -> null
                },
                analysisState = if (newUrl.isBlank()) AnalysisUiState.Idle else state.analysisState
            )
        }
    }

    fun clearUrl() {
        _uiState.update { HomeUiState() }
    }

    fun pasteUrl(pastedText: String) {
        onUrlChanged(pastedText.trim())
    }

    fun receiveSharedUrl(sharedText: String) {
        val extracted = extractFirstUrl(sharedText) ?: sharedText.trim()
        onUrlChanged(extracted)
        analyzeCurrentUrl()
    }

    fun selectOption(optionId: String) {
        _uiState.update { it.copy(selectedOptionId = optionId) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarEvent = null) }
    }

    fun analyzeCurrentUrl() {
        analyzeAndMaybeDownload(autoQueueIfDownloadable = false)
    }

    fun quickDownloadCurrentUrl() {
        val current = _uiState.value
        val existingSuccess = current.analysisState as? AnalysisUiState.Success
        if (existingSuccess != null &&
            existingSuccess.preview.sourceUrl == current.urlInput.trim() &&
            existingSuccess.preview.availableOptions.isNotEmpty()
        ) {
            startSelectedDownload()
            return
        }
        analyzeAndMaybeDownload(autoQueueIfDownloadable = true)
    }

    private fun analyzeAndMaybeDownload(autoQueueIfDownloadable: Boolean) {
        val raw = _uiState.value.urlInput.trim()
        if (raw.isBlank()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    analysisState = AnalysisUiState.Loading,
                    selectedOptionId = null
                )
            }

            val result = analyzerRegistry.analyzeInput(raw)
            result.onSuccess { preview ->
                val defaultOption = preview.availableOptions.firstOrNull()
                _uiState.update {
                    it.copy(
                        detectedPlatform = preview.platform,
                        isUrlValid = true,
                        validationMessage = null,
                        analysisState = AnalysisUiState.Success(preview),
                        selectedOptionId = defaultOption?.id
                    )
                }

                historyDao.insert(
                    HistoryEntity(
                        sourceUrl = preview.normalizedUrl,
                        platform = preview.platform,
                        mediaTitle = preview.title,
                        creator = preview.creator,
                        mediaType = defaultOption?.mediaType,
                        status = if (preview.isDownloadable) DownloadStatus.QUEUED else DownloadStatus.METADATA_ONLY,
                        detailNote = preview.apiSourceLabel
                    )
                )

                if (autoQueueIfDownloadable) {
                    if (preview.isDownloadable && defaultOption != null) {
                        val settings = settingsRepository.settingsFlow.first()
                        orchestrator.enqueueDownload(preview, defaultOption, settings.wifiOnlyDownloads)
                        _uiState.update {
                            it.copy(
                                urlInput = if (settings.clearUrlAfterDownload) "" else it.urlInput,
                                snackbarEvent = "Mulai mengunduh: ${preview.title} (${defaultOption.label})"
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                snackbarEvent = preview.statusNotice
                                    ?: "Sumber ini tidak menyediakan stream unduhan langsung."
                            )
                        }
                    }
                }
            }.onFailure { err ->
                val message = err.message ?: "Unable to inspect URL"
                _uiState.update {
                    it.copy(analysisState = AnalysisUiState.Error(message))
                }
                historyDao.insert(
                    HistoryEntity(
                        sourceUrl = raw,
                        platform = _uiState.value.detectedPlatform,
                        mediaTitle = raw.take(64),
                        status = DownloadStatus.FAILED,
                        detailNote = message
                    )
                )
            }
        }
    }

    fun startSelectedDownload() {
        val current = _uiState.value
        val success = current.analysisState as? AnalysisUiState.Success ?: return
        val preview = success.preview
        val option: DownloadOption = preview.availableOptions
            .firstOrNull { it.id == current.selectedOptionId }
            ?: preview.availableOptions.firstOrNull()
            ?: return

        viewModelScope.launch {
            val settings = settingsRepository.settingsFlow.first()
            orchestrator.enqueueDownload(preview, option, settings.wifiOnlyDownloads)
            _uiState.update {
                it.copy(
                    urlInput = if (settings.clearUrlAfterDownload) "" else it.urlInput,
                    snackbarEvent = "Queued: ${preview.title} (${option.label})"
                )
            }
        }
    }

    private fun extractFirstUrl(text: String): String? {
        val regex = Regex("""https://[^\s]+""", RegexOption.IGNORE_CASE)
        return regex.find(text)?.value
    }

    class Factory(
        private val analyzerRegistry: PlatformAnalyzerRegistry,
        private val orchestrator: DownloadOrchestrator,
        private val downloadDao: DownloadDao,
        private val historyDao: HistoryDao,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(
                analyzerRegistry,
                orchestrator,
                downloadDao,
                historyDao,
                settingsRepository
            ) as T
        }
    }
}

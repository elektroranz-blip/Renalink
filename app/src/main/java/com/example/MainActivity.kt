package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.navigation.RenalinkAppShell
import com.example.ui.screens.downloads.DownloadsViewModel
import com.example.ui.screens.history.HistoryViewModel
import com.example.ui.screens.home.HomeViewModel
import com.example.ui.screens.settings.SettingsViewModel
import com.example.ui.theme.RenalinkTheme
import com.example.utils.stringsFor

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { (application as RenalinkApp).container }

    private val homeViewModel: HomeViewModel by viewModels {
        HomeViewModel.Factory(
            analyzerRegistry = appContainer.analyzerRegistry,
            orchestrator = appContainer.downloadOrchestrator,
            downloadDao = appContainer.database.downloadDao(),
            historyDao = appContainer.database.historyDao(),
            settingsRepository = appContainer.settingsRepository
        )
    }

    private val downloadsViewModel: DownloadsViewModel by viewModels {
        DownloadsViewModel.Factory(
            downloadDao = appContainer.database.downloadDao(),
            orchestrator = appContainer.downloadOrchestrator,
            storageManager = appContainer.storageManager,
            settingsRepository = appContainer.settingsRepository
        )
    }

    private val historyViewModel: HistoryViewModel by viewModels {
        HistoryViewModel.Factory(appContainer.database.historyDao())
    }

    private val settingsViewModel: SettingsViewModel by viewModels {
        SettingsViewModel.Factory(
            settingsRepository = appContainer.settingsRepository,
            storageManager = appContainer.storageManager,
            downloadDao = appContainer.database.downloadDao()
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingShareIntent(intent)

        setContent {
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val queue by downloadsViewModel.queueItems.collectAsStateWithLifecycle()
            val strings = stringsFor(settings.language)

            RenalinkTheme(themeMode = settings.themeMode) {
                RenalinkAppShell(
                    homeViewModel = homeViewModel,
                    downloadsViewModel = downloadsViewModel,
                    historyViewModel = historyViewModel,
                    settingsViewModel = settingsViewModel,
                    storageManager = appContainer.storageManager,
                    settings = settings,
                    strings = strings,
                    activeQueueCount = queue.size
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrBlank()) {
                homeViewModel.receiveSharedUrl(sharedText)
            }
        }
    }
}

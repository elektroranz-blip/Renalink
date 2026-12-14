package com.example.ui.screens.home

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.database.DownloadEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.MediaPreview
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import com.example.settings.UserSettings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.RenalinkLogoMark
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.utils.AppStrings
import com.example.utils.FormatUtils
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    strings: AppStrings,
    settings: UserSettings,
    onNavigateToDownloads: () -> Unit,
    onOpenDownloadedItem: (DownloadEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val recentDownloads by viewModel.recentDownloads.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.snackbarEvent) {
        val msg = state.snackbarEvent
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header with Geometric R Logo
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RenalinkLogoMark(size = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Renalink",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = strings.homeGreeting,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Supported Platforms Strip
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (settings.showQuickPasteHint) {
                            Text(
                                text = strings.homeSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Platform.TIKTOK,
                                Platform.YOUTUBE,
                                Platform.INSTAGRAM,
                                Platform.X_TWITTER,
                                Platform.TERABOX
                            ).forEach { p ->
                                PlatformBadge(platform = p)
                            }
                        }
                    }
                }

                // URL Input & Action Panel
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = state.urlInput,
                                onValueChange = viewModel::onUrlChanged,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("url_input_field"),
                                placeholder = {
                                    Text(
                                        text = strings.urlHint,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFamily
                                ),
                                singleLine = false,
                                maxLines = 3,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { viewModel.analyzeCurrentUrl() }
                                ),
                                trailingIcon = {
                                    if (state.urlInput.isNotEmpty()) {
                                        IconButton(
                                            onClick = viewModel::clearUrl,
                                            modifier = Modifier.testTag("clear_url_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Clear,
                                                contentDescription = strings.clear
                                            )
                                        }
                                    }
                                }
                            )

                            // Live Platform & Security Validation Indicator
                            if (state.urlInput.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PlatformBadge(platform = state.detectedPlatform)
                                    Icon(
                                        imageVector = if (state.isUrlValid) {
                                            Icons.Outlined.CheckCircle
                                        } else {
                                            Icons.Outlined.ErrorOutline
                                        },
                                        contentDescription = null,
                                        tint = if (state.isUrlValid) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (state.isUrlValid) {
                                            strings.validHttpsUrl
                                        } else {
                                            state.validationMessage ?: strings.invalidUrlError
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (state.isUrlValid) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Paste + Inspect + Direct Download Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        val clip = clipboardManager.getText()?.text
                                        if (clip.isNullOrBlank()) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(strings.clipboardEmpty)
                                            }
                                        } else {
                                            viewModel.pasteUrl(clip)
                                            scope.launch {
                                                snackbarHostState.showSnackbar(strings.pastedFromClipboard)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("paste_url_button"),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentPaste,
                                        contentDescription = strings.paste,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = strings.paste, maxLines = 1)
                                }

                                OutlinedButton(
                                    onClick = viewModel::analyzeCurrentUrl,
                                    enabled = state.urlInput.isNotBlank() &&
                                        state.analysisState !is AnalysisUiState.Loading,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("analyze_url_button"),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = strings.analyzeLink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = strings.analyzeLink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Button(
                                onClick = viewModel::quickDownloadCurrentUrl,
                                enabled = state.urlInput.isNotBlank() &&
                                    state.analysisState !is AnalysisUiState.Loading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("quick_download_button")
                            ) {
                                if (state.analysisState is AnalysisUiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = strings.analyzing)
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Download,
                                        contentDescription = strings.downloadNow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = strings.downloadNow)
                                }
                            }
                        }
                    }
                }

                // Media Preview / Result Card
                item {
                    AnimatedVisibility(visible = state.analysisState !is AnalysisUiState.Idle) {
                        when (val analysis = state.analysisState) {
                            is AnalysisUiState.Loading -> {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                        Text(
                                            text = strings.analyzing,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }

                            is AnalysisUiState.Error -> {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = analysis.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            is AnalysisUiState.Success -> {
                                MediaPreviewCard(
                                    preview = analysis.preview,
                                    selectedOptionId = state.selectedOptionId,
                                    strings = strings,
                                    onSelectOption = viewModel::selectOption,
                                    onDownloadClick = viewModel::startSelectedDownload,
                                    onCopyDescription = { desc ->
                                        clipboardManager.setText(AnnotatedString(desc))
                                        scope.launch {
                                            snackbarHostState.showSnackbar(strings.descriptionCopied)
                                        }
                                    },
                                    onOpenOfficial = { url ->
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    }
                                )
                            }

                            AnalysisUiState.Idle -> Unit
                        }
                    }
                }

                // Recent Downloads Section
                item {
                    SectionHeader(
                        title = strings.recentDownloads,
                        trailing = {
                            if (recentDownloads.isNotEmpty()) {
                                TextButton(onClick = onNavigateToDownloads) {
                                    Text(text = strings.navDownloads)
                                }
                            }
                        }
                    )
                }

                if (recentDownloads.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Download,
                            title = strings.recentDownloads,
                            subtitle = strings.noRecentDownloads
                        )
                    }
                } else {
                    items(recentDownloads, key = { it.id }) { item ->
                        RecentDownloadRow(
                            item = item,
                            language = settings.language,
                            onClick = { onOpenDownloadedItem(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaPreviewCard(
    preview: MediaPreview,
    selectedOptionId: String?,
    strings: AppStrings,
    onSelectOption: (String) -> Unit,
    onDownloadClick: () -> Unit,
    onCopyDescription: (String) -> Unit,
    onOpenOfficial: (String) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlatformBadge(platform = preview.platform)
                if (preview.apiSourceLabel.isNotBlank()) {
                    Text(
                        text = preview.apiSourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!preview.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = preview.thumbnailUrl,
                    contentDescription = preview.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(MaterialTheme.shapes.medium),
                    contentScale = ContentScale.Crop
                )
            }

            Text(
                text = preview.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Creator, Duration, Resolution chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                preview.creator?.takeIf { it.isNotBlank() }?.let { creator ->
                    Text(
                        text = "${strings.creatorLabel}: $creator",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                preview.durationSeconds?.let { sec ->
                    Text(
                        text = "${strings.durationLabel}: ${FormatUtils.formatDuration(sec)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                preview.resolutionLabel?.takeIf { it.isNotBlank() }?.let { res ->
                    Text(
                        text = res,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Description / Caption + Copy Description Button (falls back to title if caption is unavailable)
            val copyableText = preview.description?.takeIf { it.isNotBlank() } ?: preview.title.takeIf { it.isNotBlank() }
            if (!copyableText.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = copyableText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis
                        )
                        OutlinedButton(
                            onClick = { onCopyDescription(copyableText) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("copy_description_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = strings.copyDescription,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = strings.copyDescription)
                        }
                    }
                }
            }

            // Honest Platform Capability Summary (Video / Audio / Photo / Description)
            val hasVideo = preview.availableOptions.any { it.mediaType == MediaType.VIDEO }
            val hasAudio = preview.availableOptions.any { it.mediaType == MediaType.AUDIO }
            val hasPhoto = preview.availableOptions.any { it.mediaType == MediaType.PHOTO }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CapabilityStatusTag("Video", hasVideo)
                CapabilityStatusTag("MP3 / Audio", hasAudio)
                CapabilityStatusTag("Foto / Cover", hasPhoto)
                CapabilityStatusTag("Deskripsi", !copyableText.isNullOrBlank())
            }

            // Download Format Options (only when genuinely downloadable)
            if (preview.isDownloadable && preview.availableOptions.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = strings.formatOptionsTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    preview.availableOptions.forEach { option ->
                        val selected = option.id == selectedOptionId
                        val sizeText = option.estimatedSizeBytes?.let { " • ${FormatUtils.formatBytes(it)}" }.orEmpty()
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectOption(option.id) },
                            label = { Text("${option.label}$sizeText") },
                            leadingIcon = {
                                Icon(
                                    imageVector = when (option.mediaType) {
                                        MediaType.VIDEO -> Icons.Outlined.VideoFile
                                        MediaType.AUDIO -> Icons.Outlined.AudioFile
                                        MediaType.PHOTO -> Icons.Outlined.Image
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                Button(
                    onClick = onDownloadClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("start_download_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = strings.downloadNow,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = strings.downloadNow)
                }
            }

            // Honest platform restriction notice + Open in Official App
            preview.statusNotice?.takeIf { it.isNotBlank() }?.let { notice ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (preview.platform != Platform.DIRECT_MEDIA) {
                OutlinedButton(
                    onClick = { onOpenOfficial(preview.openInAppUrl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_official_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = strings.openInOfficialApp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = strings.openInOfficialApp)
                }
            }
        }
    }
}

@Composable
private fun CapabilityStatusTag(label: String, supported: Boolean) {
    val tint = if (supported) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = if (supported) 0.12f else 0.06f),
        border = BorderStroke(1.dp, tint.copy(alpha = if (supported) 0.35f else 0.2f))
    ) {
        Text(
            text = if (supported) "$label: Tersedia" else "$label: Terbatas",
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun RecentDownloadRow(
    item: DownloadEntity,
    language: AppLanguage,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (item.mediaType) {
                                MediaType.VIDEO -> Icons.Outlined.VideoFile
                                MediaType.AUDIO -> Icons.Outlined.AudioFile
                                MediaType.PHOTO -> Icons.Outlined.Image
                            },
                            contentDescription = item.mediaType.name,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.category.displayLabel(language)} • ${FormatUtils.formatBytes(item.fileSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

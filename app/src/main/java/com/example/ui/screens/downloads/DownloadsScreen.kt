package com.example.ui.screens.downloads

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.database.DownloadEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaType
import com.example.domain.model.Platform
import com.example.downloader.MediaStorageManager
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.utils.AppStrings
import com.example.utils.FormatUtils

@Composable
fun DownloadsScreen(
    viewModel: DownloadsViewModel,
    storageManager: MediaStorageManager,
    strings: AppStrings,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val filter by viewModel.filterState.collectAsStateWithLifecycle()
    val queue by viewModel.queueItems.collectAsStateWithLifecycle()
    val completed by viewModel.filteredCompleted.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var previewItem by remember { mutableStateOf<DownloadEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<DownloadEntity?>(null) }

    val platformTabs: List<Platform?> = listOf(
        null,
        Platform.TIKTOK,
        Platform.YOUTUBE,
        Platform.INSTAGRAM,
        Platform.X_TWITTER,
        Platform.TERABOX,
        Platform.DIRECT_MEDIA
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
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
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.downloadsTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        IconButton(
                            onClick = viewModel::toggleViewMode,
                            modifier = Modifier.testTag("toggle_view_mode")
                        ) {
                            Icon(
                                imageVector = if (filter.isGridView) {
                                    Icons.AutoMirrored.Outlined.ViewList
                                } else {
                                    Icons.Outlined.GridView
                                },
                                contentDescription = "Toggle Grid/List"
                            )
                        }
                    }
                }

                // Active Queue Section
                if (queue.isNotEmpty()) {
                    item {
                        SectionHeader(title = "${strings.activeQueueTitle} (${queue.size})")
                    }
                    items(queue, key = { "q_${it.id}" }) { item ->
                        QueueItemCard(
                            item = item,
                            strings = strings,
                            onPause = { viewModel.pause(item.id) },
                            onResume = { viewModel.resume(item.id) },
                            onRetry = { viewModel.retry(item.id) },
                            onCancel = { viewModel.cancel(item.id) }
                        )
                    }
                }

                // Saved Media Library Header & Search
                item {
                    SectionHeader(title = strings.savedMediaTitle)
                }

                item {
                    OutlinedTextField(
                        value = filter.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("downloads_search_input"),
                        placeholder = { Text(strings.searchDownloadsHint) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Search, contentDescription = null)
                        },
                        singleLine = true
                    )
                }

                // Platform Tabs
                item {
                    val selectedIndex = platformTabs.indexOf(filter.selectedPlatform).coerceAtLeast(0)
                    ScrollableTabRow(
                        selectedTabIndex = selectedIndex,
                        containerColor = MaterialTheme.colorScheme.background,
                        edgePadding = 0.dp
                    ) {
                        platformTabs.forEachIndexed { idx, platform ->
                            Tab(
                                selected = idx == selectedIndex,
                                onClick = { viewModel.setPlatformFilter(platform) },
                                text = {
                                    Text(
                                        text = platform?.displayName ?: strings.allPlatforms,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            )
                        }
                    }
                }

                // Media Type Filter Chips (Video / Audio / Photo)
                item {
                    val allowedTypes = filter.selectedPlatform?.supportedCategories
                        ?.map { it.mediaType }?.distinct()
                        ?: MediaType.entries

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filter.selectedMediaType == null,
                            onClick = { viewModel.setMediaTypeFilter(null) },
                            label = { Text(strings.allTypes) }
                        )
                        allowedTypes.forEach { type ->
                            FilterChip(
                                selected = filter.selectedMediaType == type,
                                onClick = {
                                    viewModel.setMediaTypeFilter(
                                        if (filter.selectedMediaType == type) null else type
                                    )
                                },
                                label = { Text(type.displayLabel(language)) }
                            )
                        }
                    }
                }

                // Completed Media List or 2-Column Grid
                if (completed.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.FolderOpen,
                            title = strings.noSavedMediaTitle,
                            subtitle = strings.noSavedMediaBody
                        )
                    }
                } else if (filter.isGridView) {
                    val rows = completed.chunked(2)
                    items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { item ->
                                Box(modifier = Modifier.weight(1f)) {
                                    SavedMediaGridCard(
                                        item = item,
                                        strings = strings,
                                        language = language,
                                        onPlay = { previewItem = item },
                                        onShare = {
                                            item.localUri?.let { uri ->
                                                runCatching {
                                                    context.startActivity(
                                                        storageManager.buildShareIntent(uri, item.mimeType, item.displayTitle)
                                                    )
                                                }
                                            }
                                        },
                                        onDelete = { deleteTarget = item }
                                    )
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(completed, key = { it.id }) { item ->
                        SavedMediaListCard(
                            item = item,
                            strings = strings,
                            language = language,
                            onPlay = { previewItem = item },
                            onShare = {
                                item.localUri?.let { uri ->
                                    runCatching {
                                        context.startActivity(
                                            storageManager.buildShareIntent(uri, item.mimeType, item.displayTitle)
                                        )
                                    }
                                }
                            },
                            onOpenFile = {
                                item.localUri?.let { uri ->
                                    runCatching {
                                        context.startActivity(
                                            storageManager.buildOpenIntent(uri, item.mimeType)
                                        )
                                    }
                                }
                            },
                            onDelete = { deleteTarget = item }
                        )
                    }
                }
            }
        }
    }

    previewItem?.let { item ->
        MediaPreviewDialog(
            item = item,
            strings = strings,
            onDismiss = { previewItem = null },
            onOpenExternal = {
                item.localUri?.let { uri ->
                    runCatching {
                        context.startActivity(storageManager.buildOpenIntent(uri, item.mimeType))
                    }
                }
            }
        )
    }

    deleteTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(strings.deleteDialogTitle) },
            text = { Text(strings.deleteDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteEntry(item, deletePhysicalFile = true)
                        deleteTarget = null
                    }
                ) {
                    Text(strings.deleteWithFile, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            viewModel.deleteEntry(item, deletePhysicalFile = false)
                            deleteTarget = null
                        }
                    ) {
                        Text(strings.removeEntryOnly)
                    }
                    TextButton(onClick = { deleteTarget = null }) {
                        Text(strings.cancel)
                    }
                }
            }
        )
    }
}

@Composable
private fun QueueItemCard(
    item: DownloadEntity,
    strings: AppStrings,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlatformBadge(platform = item.platform)
                StatusBadge(status = item.status, strings = strings)
            }
            Text(
                text = item.displayTitle,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.totalBytes > 0L) {
                LinearProgressIndicator(
                    progress = { (item.progress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.CONVERTING) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val bytesLabel = if (item.totalBytes > 0L) {
                    "${FormatUtils.formatBytes(item.downloadedBytes)} / ${FormatUtils.formatBytes(item.totalBytes)} (${item.progress}%)"
                } else {
                    FormatUtils.formatBytes(item.downloadedBytes)
                }
                Text(
                    text = item.errorMessage ?: bytesLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.status == DownloadStatus.FAILED) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.QUEUED) {
                        IconButton(onClick = onPause, modifier = Modifier.testTag("pause_btn")) {
                            Icon(Icons.Outlined.Pause, contentDescription = strings.pause)
                        }
                    }
                    if (item.status == DownloadStatus.PAUSED) {
                        IconButton(onClick = onResume, modifier = Modifier.testTag("resume_btn")) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = strings.resume)
                        }
                    }
                    if (item.status == DownloadStatus.FAILED) {
                        IconButton(onClick = onRetry, modifier = Modifier.testTag("retry_btn")) {
                            Icon(Icons.Outlined.Refresh, contentDescription = strings.retry)
                        }
                    }
                    IconButton(onClick = onCancel, modifier = Modifier.testTag("cancel_btn")) {
                        Icon(Icons.Outlined.Cancel, contentDescription = strings.cancel)
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedMediaListCard(
    item: DownloadEntity,
    strings: AppStrings,
    language: AppLanguage,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onOpenFile: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaThumbnailBox(item = item, modifier = Modifier.size(64.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlatformBadge(platform = item.platform)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = item.category.displayLabel(language),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val durationPart = item.durationSeconds?.let { " • ${FormatUtils.formatDuration(it)}" }.orEmpty()
                    Text(
                        text = "${FormatUtils.formatBytes(item.fileSizeBytes)}$durationPart • ${FormatUtils.formatDate(item.completedAt ?: item.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPlay,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = strings.play, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.play, maxLines = 1)
                }
                IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Share, contentDescription = strings.share)
                }
                IconButton(onClick = onOpenFile, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = strings.openFile)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = strings.delete,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedMediaGridCard(
    item: DownloadEntity,
    strings: AppStrings,
    language: AppLanguage,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MediaThumbnailBox(
                item = item,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            )
            Text(
                text = item.category.displayLabel(language),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = item.fileName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = FormatUtils.formatBytes(item.fileSizeBytes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onPlay, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = strings.play)
                }
                IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Share, contentDescription = strings.share)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = strings.delete,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaThumbnailBox(item: DownloadEntity, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        val model = item.thumbnailUrl ?: item.localUri?.takeIf { item.mediaType == MediaType.PHOTO }
        if (!model.isNullOrBlank()) {
            AsyncImage(
                model = model,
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
}

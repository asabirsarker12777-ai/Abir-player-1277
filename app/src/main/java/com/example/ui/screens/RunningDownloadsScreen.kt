package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadItemEntity
import com.example.model.DownloadStatus
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.DownloadStatusMorphBadge
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatSpeed

@Composable
fun RunningDownloadsScreen(
    downloads: List<DownloadItemEntity>,
    downloadSpeeds: Map<Long, Long> = emptyMap(),
    onBack: () -> Unit,
    onPauseDownload: (Long) -> Unit,
    onResumeDownload: (Long) -> Unit,
    onCancelDownload: (Long) -> Unit
) {
    val palette = LocalAbirPalette.current
    BackHandler(onBack = onBack)

    val activeDownloads = remember(downloads) {
        downloads.filter {
            it.status == DownloadStatus.DOWNLOADING.name ||
                it.status == DownloadStatus.QUEUED.name ||
                it.status == DownloadStatus.PAUSED.name
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("running_downloads_back_button")
            ) {
                Icon(
                    imageVector = AbirIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.accent
                )
            }
            Text(
                text = "Running Downloads",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (activeDownloads.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accentGlow,
                    modifier = Modifier.padding(end = 10.dp)
                ) {
                    Text(
                        text = "${activeDownloads.size} active",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(boundaryNestedScroll)
                .testTag("running_downloads_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeDownloads.isEmpty()) {
                item {
                    EmptyStateGlassCard(
                        icon = AbirIcons.Download,
                        title = "No Running Downloads"
                    )
                }
            } else {
                items(
                    items = activeDownloads,
                    key = { it.id },
                    contentType = { "running_download_row" }
                ) { item ->
                    val reduceMotion = com.example.ui.components.rememberReduceMotionEnabled()
                    androidx.compose.foundation.layout.Box(
                        modifier = if (reduceMotion) Modifier else Modifier.animateItem()
                    ) {
                        RunningDownloadRowCard(
                            item = item,
                            speedBytesPerSec = downloadSpeeds[item.id] ?: 0L,
                            onPause = onPauseDownload,
                            onResume = onResumeDownload,
                            onCancel = onCancelDownload
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RunningDownloadRowCard(
    item: DownloadItemEntity,
    speedBytesPerSec: Long,
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onCancel: (Long) -> Unit
) {
    val palette = LocalAbirPalette.current
    val status = remember(item.status) {
        runCatching { DownloadStatus.valueOf(item.status) }.getOrDefault(DownloadStatus.DOWNLOADING)
    }
    val progressFraction = remember(item.downloadedBytes, item.totalBytes) {
        if (item.totalBytes > 0L) {
            (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f
    }
    val pct = remember(progressFraction, item.totalBytes) {
        if (item.totalBytes > 0L) (progressFraction * 100f).toInt() else null
    }
    val sizeLabel = remember(item.downloadedBytes, item.totalBytes, status) {
        when {
            item.totalBytes > 0L -> "${formatFileSize(item.downloadedBytes)} / ${formatFileSize(item.totalBytes)}"
            item.downloadedBytes > 0L -> formatFileSize(item.downloadedBytes)
            else -> status.label
        }
    }

    LiquidGlassCard(
        cornerRadius = 18.dp,
        modifier = Modifier.testTag("running_download_item_${item.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkThumbnail(
                    artworkUri = item.thumbnailUrl,
                    contentDescription = item.title,
                    modifier = Modifier.size(48.dp),
                    cornerRadius = 12.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.accentGlow
                        ) {
                            Text(
                                text = item.qualityLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textSecondary,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                DownloadStatusMorphBadge(
                    status = status,
                    progressFraction = progressFraction,
                    accentColor = palette.accent,
                    mutedColor = palette.textSecondary,
                    size = 24.dp
                )
                if (status == DownloadStatus.PAUSED) {
                    IconButton(
                        onClick = { onResume(item.id) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("running_download_resume_${item.id}")
                    ) {
                        Icon(
                            imageVector = AbirIcons.PlayArrow,
                            contentDescription = "Resume",
                            tint = palette.accent
                        )
                    }
                } else {
                    IconButton(
                        onClick = { onPause(item.id) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("running_download_pause_${item.id}")
                    ) {
                        Icon(
                            imageVector = AbirIcons.Pause,
                            contentDescription = "Pause",
                            tint = palette.accent
                        )
                    }
                }
                IconButton(
                    onClick = { onCancel(item.id) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("running_download_cancel_${item.id}")
                ) {
                    Icon(
                        imageVector = AbirIcons.Close,
                        contentDescription = "Cancel",
                        tint = palette.textSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (item.totalBytes > 0L) {
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = palette.accent,
                    trackColor = palette.textSecondary.copy(alpha = 0.16f)
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = palette.accent,
                    trackColor = palette.textSecondary.copy(alpha = 0.16f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val speedLabel = if (status == DownloadStatus.DOWNLOADING && speedBytesPerSec > 0L) {
                    formatSpeed(speedBytesPerSec)
                } else ""
                Text(
                    text = if (speedLabel.isNotBlank()) "$sizeLabel • $speedLabel" else sizeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (pct != null) "$pct%" else status.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

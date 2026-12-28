package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DownloadItemEntity
import com.example.model.DownloadStatus
import com.example.ui.components.AbirGlassStrength
import com.example.ui.components.AbirGlassSurface
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.DownloadStatusMorphBadge
import com.example.ui.components.abirGlass
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.components.rememberReduceMotionEnabled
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
    val totalSpeedBytesPerSec = remember(activeDownloads, downloadSpeeds) {
        activeDownloads
            .filter { it.status == DownloadStatus.DOWNLOADING.name }
            .sumOf { (downloadSpeeds[it.id] ?: 0L).coerceAtLeast(0L) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Glass Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassCircleIconButton(
                icon = AbirIcons.ArrowBack,
                contentDescription = "Back",
                tint = palette.accent,
                onClick = onBack,
                testTag = "running_downloads_back_button",
                strength = AbirGlassStrength.Normal
            )
            Text(
                text = "Running Downloads",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            )
        }

        val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(boundaryNestedScroll)
                .testTag("running_downloads_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeDownloads.isEmpty()) {
                item(key = "running_empty_state") {
                    CompactDownloadEmptyCard(
                        icon = AbirIcons.Download,
                        title = "No running downloads",
                        subtitle = "Active downloads will appear here"
                    )
                }
            } else {
                // Top Summary Glass Card
                item(key = "running_summary_card") {
                    RunningDownloadsSummaryCard(
                        activeCount = activeDownloads.size,
                        totalSpeedBytesPerSec = totalSpeedBytesPerSec
                    )
                }

                items(
                    items = activeDownloads,
                    key = { it.id },
                    contentType = { "running_download_row" }
                ) { item ->
                    val reduceMotion = rememberReduceMotionEnabled()
                    Box(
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
private fun RunningDownloadsSummaryCard(
    activeCount: Int,
    totalSpeedBytesPerSec: Long
) {
    val palette = LocalAbirPalette.current
    AbirGlassSurface(
        shape = RoundedCornerShape(22.dp),
        strength = AbirGlassStrength.Normal,
        elevated = true,
        accentTint = palette.accent,
        accentFillAlpha = if (palette.isDark) 0.12f else 0.08f,
        borderTint = palette.accent.copy(alpha = 0.48f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .abirGlass(
                            shape = CircleShape,
                            strength = AbirGlassStrength.Soft,
                            isDark = palette.isDark,
                            accentTint = palette.accent,
                            accentFillAlpha = if (palette.isDark) 0.20f else 0.14f,
                            borderTint = palette.accent.copy(alpha = 0.55f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AbirIcons.Download,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "$activeCount active",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = if (activeCount == 1) "Transfer in progress" else "Transfers in progress",
                        fontSize = 13.sp,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }
            }
            if (totalSpeedBytesPerSec > 0L) {
                GlassMetaChip(
                    text = formatSpeed(totalSpeedBytesPerSec),
                    textColor = palette.accent,
                    accentTint = palette.accent,
                    bold = true
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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

    AbirGlassSurface(
        shape = RoundedCornerShape(22.dp),
        strength = AbirGlassStrength.Normal,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("running_download_item_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkThumbnail(
                    artworkUri = item.thumbnailUrl,
                    contentDescription = item.title,
                    modifier = Modifier.size(64.dp),
                    cornerRadius = 14.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (item.qualityLabel.isNotBlank()) {
                            GlassMetaChip(
                                text = item.qualityLabel,
                                textColor = palette.accent,
                                accentTint = palette.accent,
                                bold = true
                            )
                        }
                        when (status) {
                            DownloadStatus.PAUSED -> {
                                GlassMetaChip(
                                    text = "Paused",
                                    textColor = palette.textSecondary,
                                    bold = true
                                )
                            }
                            DownloadStatus.QUEUED -> {
                                GlassMetaChip(
                                    text = "Queued",
                                    textColor = palette.accent,
                                    accentTint = palette.accent,
                                    bold = true
                                )
                            }
                            else -> {
                                GlassMetaChip(
                                    text = status.label,
                                    textColor = palette.accent,
                                    accentTint = palette.accent,
                                    bold = true
                                )
                            }
                        }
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
            }

            Spacer(modifier = Modifier.height(12.dp))

            RunningDownloadProgressBlock(
                downloadedBytes = item.downloadedBytes,
                totalBytes = item.totalBytes,
                status = status,
                speedBytesPerSec = speedBytesPerSec
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (status == DownloadStatus.PAUSED) {
                    GlassCircleIconButton(
                        icon = AbirIcons.PlayArrow,
                        contentDescription = "Resume",
                        tint = palette.accent,
                        onClick = { onResume(item.id) },
                        testTag = "running_download_resume_${item.id}",
                        visualSize = 38.dp,
                        iconSize = 20.dp,
                        accentTint = palette.accent,
                        accentFillAlpha = if (palette.isDark) 0.20f else 0.14f,
                        borderTint = palette.accent,
                        borderBrighter = true
                    )
                } else {
                    GlassCircleIconButton(
                        icon = AbirIcons.Pause,
                        contentDescription = "Pause",
                        tint = palette.accent,
                        onClick = { onPause(item.id) },
                        testTag = "running_download_pause_${item.id}",
                        visualSize = 38.dp,
                        iconSize = 19.dp,
                        accentTint = palette.accent,
                        accentFillAlpha = if (palette.isDark) 0.18f else 0.12f,
                        borderTint = palette.accent.copy(alpha = 0.65f)
                    )
                }
                GlassCircleIconButton(
                    icon = AbirIcons.Close,
                    contentDescription = "Cancel",
                    tint = palette.textSecondary,
                    onClick = { onCancel(item.id) },
                    testTag = "running_download_cancel_${item.id}",
                    visualSize = 38.dp,
                    iconSize = 18.dp,
                    strength = AbirGlassStrength.Soft
                )
            }
        }
    }
}

@Composable
private fun RunningDownloadProgressBlock(
    downloadedBytes: Long,
    totalBytes: Long,
    status: DownloadStatus,
    speedBytesPerSec: Long
) {
    val hasTotalBytes = totalBytes > 0L
    val progressFraction = if (hasTotalBytes) {
        (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sizeSummary = when {
        hasTotalBytes -> "${formatFileSize(downloadedBytes)} / ${formatFileSize(totalBytes)}"
        downloadedBytes > 0L -> formatFileSize(downloadedBytes)
        else -> status.label
    }

    DownloadItemProgressSection(
        progressFraction = progressFraction,
        hasTotalBytes = hasTotalBytes,
        isPaused = status == DownloadStatus.PAUSED,
        isDownloading = status == DownloadStatus.DOWNLOADING,
        sizeSummary = sizeSummary,
        statusLabel = status.label,
        speedBytesPerSec = speedBytesPerSec,
        barHeight = 8.dp
    )
}

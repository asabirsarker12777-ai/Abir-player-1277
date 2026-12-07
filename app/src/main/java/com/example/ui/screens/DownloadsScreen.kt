package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.download.MediaDownloadManager
import com.example.data.local.DownloadItemEntity
import com.example.model.DownloadMediaType
import com.example.model.DownloadOption
import com.example.model.DownloadStatus
import com.example.model.InspectedMediaInfo
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.theme.AbirOptionColors
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatFileSize

private val YOUTUBE_HOSTS = setOf(
    "youtube.com",
    "www.youtube.com",
    "m.youtube.com",
    "youtu.be",
    "youtube-nocookie.com"
)

fun isYouTubeVideoUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"
    val uri = runCatching { Uri.parse(candidate) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase()
    if (scheme != "http" && scheme != "https") return false
    val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
    return host in YOUTUBE_HOSTS ||
        host.endsWith(".youtube.com") ||
        host.endsWith(".youtube-nocookie.com")
}

@Composable
fun DownloadsScreen(
    downloads: List<DownloadItemEntity>,
    inspectedMedia: InspectedMediaInfo?,
    isInspecting: Boolean,
    isStartingDownload: Boolean,
    inspectError: String?,
    serverBaseUrl: String,
    onBack: () -> Unit,
    onFetchMedia: (String) -> Unit,
    onClearInspected: () -> Unit,
    onSaveServerUrl: (String) -> Boolean,
    onStartDownload: (InspectedMediaInfo, DownloadOption) -> Unit,
    onPauseDownload: (Long) -> Unit,
    onResumeDownload: (Long) -> Unit,
    onCancelDownload: (Long) -> Unit,
    onDeleteDownload: (Long) -> Unit,
    onClearFinishedHistory: () -> Unit,
    onPlayDownloadedItem: (DownloadItemEntity) -> Unit
) {
    val palette = LocalAbirPalette.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    BackHandler(onBack = onBack)

    var linkInput by remember { mutableStateOf("") }
    val isYouTubeUrl = remember(linkInput) { isYouTubeVideoUrl(linkInput) }
    var showServerSettingsDialog by remember { mutableStateOf(false) }
    var selectedOptionId by remember(inspectedMedia?.originalUrl) {
        mutableStateOf(inspectedMedia?.options?.firstOrNull()?.id)
    }

    val hasFinishedHistory = remember(downloads) {
        downloads.any {
            it.status == DownloadStatus.COMPLETED.name ||
                it.status == DownloadStatus.CANCELED.name ||
                it.status == DownloadStatus.FAILED.name
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Header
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
                    .testTag("downloads_back_button")
            ) {
                Icon(
                    imageVector = AbirIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.accent
                )
            }
            Text(
                text = "Media Downloader",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (hasFinishedHistory) {
                TextButton(
                    onClick = onClearFinishedHistory,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("downloads_clear_history_button")
                ) {
                    Text(
                        text = "Clear",
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                }
            }
            IconButton(
                onClick = { showServerSettingsDialog = true },
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("downloads_server_settings_button")
            ) {
                Icon(
                    imageVector = AbirIcons.Settings,
                    contentDescription = "Server Settings",
                    tint = palette.accent
                )
            }
        }

        val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(boundaryNestedScroll),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Link input card
            item {
                LiquidGlassCard(
                    cornerRadius = 24.dp,
                    highlighted = true
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Personal Media Archiving",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Enter a direct stream or media URL to fetch available formats.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            onClick = { showServerSettingsDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.glassSurface,
                            border = BorderStroke(1.dp, palette.glassBorder),
                            modifier = Modifier.testTag("downloads_server_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Settings,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Server: $serverBaseUrl",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = linkInput,
                            onValueChange = { linkInput = it },
                            label = { Text("Media / Stream URL", fontWeight = FontWeight.Bold) },
                            placeholder = { Text("https://example.com/media.mp4 or stream URL") },
                            leadingIcon = {
                                Icon(AbirIcons.Link, contentDescription = null, tint = palette.accent)
                            },
                            trailingIcon = {
                                if (linkInput.isNotEmpty()) {
                                    IconButton(
                                        onClick = { linkInput = "" },
                                        modifier = Modifier.testTag("downloads_clear_input_button")
                                    ) {
                                        Icon(
                                            imageVector = AbirIcons.Close,
                                            contentDescription = "Clear URL",
                                            tint = palette.textSecondary
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary,
                                cursorColor = palette.accent,
                                focusedLabelColor = palette.accent,
                                unfocusedLabelColor = palette.textSecondary,
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.glassBorder,
                                focusedContainerColor = palette.glassSurface,
                                unfocusedContainerColor = palette.glassSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("downloads_url_input")
                        )

                        if (!isYouTubeUrl) {
                            inspectError?.let { err ->
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ErrorCoral.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("downloads_error_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = AbirIcons.ErrorOutline,
                                            contentDescription = "Error",
                                            tint = ErrorCoral,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = err,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = ErrorCoral
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clip = clipboard.getText()?.text?.trim().orEmpty()
                                    if (clip.isNotEmpty()) {
                                        linkInput = clip
                                    }
                                },
                                border = BorderStroke(1.dp, palette.glassBorder),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("downloads_paste_button")
                            ) {
                                Icon(
                                    imageVector = AbirIcons.ContentPaste,
                                    contentDescription = "Paste",
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Paste",
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }

                            Button(
                                onClick = { onFetchMedia(linkInput) },
                                enabled = !isInspecting && linkInput.isNotBlank() && !isYouTubeUrl,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("downloads_fetch_media_button")
                            ) {
                                if (isInspecting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = palette.onAccent,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Fetching...", fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(
                                        imageVector = AbirIcons.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Fetch Media", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "YouTube content is subject to YouTube's Terms of Service and copyright rules. ABIR PLAYER does not support unauthorized downloading or copying of YouTube videos.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            modifier = Modifier.testTag("downloads_youtube_policy_notice")
                        )
                    }
                }
            }

            if (isYouTubeUrl) {
                item {
                    val emeraldAccent = AbirOptionColors.AudioFileEmerald
                    val greenTint = palette.optionTint(
                        primary = emeraldAccent,
                        secondary = AbirOptionColors.AudioFileTeal
                    )
                    LiquidGlassCard(
                        cornerRadius = 24.dp,
                        highlighted = true,
                        gradientColors = greenTint.gradientColors,
                        borderAccentColor = emeraldAccent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("downloads_youtube_card")
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = emeraldAccent.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.45f))
                                ) {
                                    Icon(
                                        imageVector = AbirIcons.PlayArrow,
                                        contentDescription = "YouTube",
                                        tint = emeraldAccent,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp)
                                    )
                                }
                                Text(
                                    text = "YouTube link detected",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Play this video through YouTube. ABIR PLAYER does not download YouTube videos unless the content owner provides an explicitly authorized download source.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.glassSurface,
                                border = BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.30f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = AbirIcons.Info,
                                        contentDescription = null,
                                        tint = emeraldAccent,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "YouTube content is subject to YouTube's Terms of Service and copyright rules. ABIR PLAYER does not support unauthorized downloading or copying of YouTube videos.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    val trimmedUrl = linkInput.trim()
                                    val normalizedUrl = if (trimmedUrl.contains("://")) {
                                        trimmedUrl
                                    } else {
                                        "https://$trimmedUrl"
                                    }
                                    val youtubeUri = Uri.parse(normalizedUrl)
                                    val youtubeAppIntent = Intent(Intent.ACTION_VIEW, youtubeUri).apply {
                                        setPackage("com.google.android.youtube")
                                        if (context !is Activity) {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    }
                                    val browserIntent = Intent(Intent.ACTION_VIEW, youtubeUri).apply {
                                        if (context !is Activity) {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    }
                                    try {
                                        context.startActivity(youtubeAppIntent)
                                    } catch (_: ActivityNotFoundException) {
                                        runCatching { context.startActivity(browserIntent) }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = emeraldAccent,
                                    contentColor = Color(0xFF041C14)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("downloads_open_youtube_button")
                            ) {
                                Icon(
                                    imageVector = AbirIcons.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Play on YouTube",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Fetched Media Preview & Quality Selector
            inspectedMedia?.let { info ->
                item {
                    val selectedOption = info.options.firstOrNull { it.id == selectedOptionId }
                        ?: info.options.firstOrNull()

                    LiquidGlassCard(
                        cornerRadius = 24.dp,
                        highlighted = true
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtworkThumbnail(
                                    artworkUri = info.thumbnailUrl,
                                    contentDescription = info.title,
                                    modifier = Modifier.size(64.dp),
                                    cornerRadius = 14.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = info.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = info.author,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        info.durationLabel?.takeIf { it.isNotBlank() }?.let { duration ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = palette.accentGlow
                                            ) {
                                                Text(
                                                    text = duration,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.accent,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = onClearInspected,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("downloads_clear_inspected_button")
                                ) {
                                    Icon(
                                        imageVector = AbirIcons.Close,
                                        contentDescription = "Dismiss",
                                        tint = palette.textSecondary
                                    )
                                }
                            }

                            if (info.options.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Format & Quality",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(info.options, key = { it.id }) { opt ->
                                        val sizeStr = if (opt.sizeBytes > 0L) " (${formatFileSize(opt.sizeBytes)})" else ""
                                        LiquidGlassChip(
                                            label = "${opt.label}$sizeStr",
                                            selected = opt.id == selectedOption?.id,
                                            icon = if (opt.mediaType == DownloadMediaType.AUDIO) AbirIcons.MusicNote else AbirIcons.VideoFile,
                                            onClick = { selectedOptionId = opt.id },
                                            modifier = Modifier.testTag("download_option_${opt.id}")
                                        )
                                    }
                                }
                            }

                            if (selectedOption != null) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { onStartDownload(info, selectedOption) },
                                    enabled = !isStartingDownload,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("downloads_start_button")
                                ) {
                                    if (isStartingDownload) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = palette.onAccent,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Starting Download...", fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(AbirIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Download ${selectedOption.label}", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Download Queue & History Section
            item {
                Text(
                    text = "Download History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
            }

            if (downloads.isEmpty()) {
                item {
                    EmptyStateGlassCard(
                        icon = AbirIcons.Download,
                        title = "No Downloads Yet"
                    )
                }
            } else {
                items(downloads, key = { it.id }) { item ->
                    DownloadHistoryCard(
                        item = item,
                        onPause = { onPauseDownload(item.id) },
                        onResume = { onResumeDownload(item.id) },
                        onCancel = { onCancelDownload(item.id) },
                        onDelete = { onDeleteDownload(item.id) },
                        onPlay = { onPlayDownloadedItem(item) }
                    )
                }
            }
        }
    }

    if (showServerSettingsDialog) {
        ServerUrlSettingsDialog(
            currentServerUrl = serverBaseUrl,
            onDismiss = { showServerSettingsDialog = false },
            onSave = onSaveServerUrl
        )
    }
}

@Composable
private fun DownloadHistoryCard(
    item: DownloadItemEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onPlay: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val status = runCatching { DownloadStatus.valueOf(item.status) }
        .getOrDefault(DownloadStatus.FAILED)

    val progressFraction = if (item.totalBytes > 0L) {
        (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LiquidGlassCard(
        cornerRadius = 20.dp,
        onClick = if (status == DownloadStatus.COMPLETED && !item.localUri.isNullOrBlank()) onPlay else null,
        modifier = Modifier.testTag("download_item_${item.id}")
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
                    Spacer(modifier = Modifier.height(4.dp))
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
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (status == DownloadStatus.FAILED) ErrorCoral else palette.textSecondary
                        )
                    }
                }

                // Controls based on status
                when (status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        IconButton(
                            onClick = onPause,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("download_pause_${item.id}")
                        ) {
                            Icon(
                                imageVector = AbirIcons.Pause,
                                contentDescription = "Pause",
                                tint = palette.accent
                            )
                        }
                        IconButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("download_cancel_${item.id}")
                        ) {
                            Icon(
                                imageVector = AbirIcons.Close,
                                contentDescription = "Cancel",
                                tint = palette.textSecondary
                            )
                        }
                    }

                    DownloadStatus.PAUSED -> {
                        IconButton(
                            onClick = onResume,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("download_resume_${item.id}")
                        ) {
                            Icon(
                                imageVector = AbirIcons.PlayArrow,
                                contentDescription = "Resume",
                                tint = palette.accent
                            )
                        }
                        IconButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("download_cancel_${item.id}")
                        ) {
                            Icon(
                                imageVector = AbirIcons.Close,
                                contentDescription = "Cancel",
                                tint = palette.textSecondary
                            )
                        }
                    }

                    DownloadStatus.COMPLETED -> {
                        IconButton(
                            onClick = onPlay,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.accentGlow)
                                .testTag("download_play_${item.id}")
                        ) {
                            Icon(
                                imageVector = AbirIcons.PlayArrow,
                                contentDescription = "Play",
                                tint = palette.accent
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("download_delete_${item.id}")
                        ) {
                            Icon(
                                imageVector = AbirIcons.DeleteOutline,
                                contentDescription = "Delete",
                                tint = palette.textSecondary
                            )
                        }
                    }

                    DownloadStatus.FAILED, DownloadStatus.CANCELED -> {
                        IconButton(
                            onClick = onResume,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("download_retry_${item.id}")
                        ) {
                            Icon(
                                imageVector = AbirIcons.Refresh,
                                contentDescription = "Retry",
                                tint = palette.accent
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("download_delete_${item.id}")
                        ) {
                            Icon(
                                imageVector = AbirIcons.DeleteOutline,
                                contentDescription = "Delete",
                                tint = palette.textSecondary
                            )
                        }
                    }
                }
            }

            if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED || status == DownloadStatus.PAUSED) {
                Spacer(modifier = Modifier.height(10.dp))
                if (item.totalBytes > 0L) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = palette.accent,
                        trackColor = palette.textSecondary.copy(alpha = 0.16f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val pct = (progressFraction * 100f).toInt()
                    val dlStr = formatFileSize(item.downloadedBytes).ifEmpty { "0 KB" }
                    val totStr = formatFileSize(item.totalBytes)
                    Text(
                        text = "$dlStr / $totStr • $pct%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    )
                } else {
                    if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = palette.accent,
                            trackColor = palette.textSecondary.copy(alpha = 0.16f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    val dlStr = formatFileSize(item.downloadedBytes).ifEmpty { "Starting..." }
                    Text(
                        text = dlStr,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    )
                }
            } else if (status == DownloadStatus.COMPLETED && item.totalBytes > 0L) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatFileSize(item.totalBytes),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary
                )
            } else if (status == DownloadStatus.FAILED && !item.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = ErrorCoral,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ServerUrlSettingsDialog(
    currentServerUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Boolean
) {
    val palette = LocalAbirPalette.current
    val clipboard = LocalClipboardManager.current
    var urlInput by remember(currentServerUrl) { mutableStateOf(currentServerUrl) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.glassSurfaceElevated,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Text(
                text = "Backend Server URL",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary
            )
        },
        text = {
            Column {
                Text(
                    text = "Pre-configured to ${MediaDownloadManager.API_BASE_URL}. You can switch to a local or custom server URL anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = {
                        urlInput = it
                        validationError = null
                    },
                    label = { Text("Server URL", fontWeight = FontWeight.Bold) },
                    placeholder = { Text(MediaDownloadManager.API_BASE_URL) },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val clip = clipboard.getText()?.text?.trim().orEmpty()
                                if (clip.isNotEmpty()) {
                                    urlInput = clip
                                    validationError = null
                                }
                            },
                            modifier = Modifier.testTag("downloads_server_paste_button")
                        ) {
                            Icon(
                                imageVector = AbirIcons.ContentPaste,
                                contentDescription = "Paste Server URL",
                                tint = palette.accent
                            )
                        }
                    },
                    singleLine = true,
                    isError = validationError != null,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.accent,
                        focusedLabelColor = palette.accent,
                        unfocusedLabelColor = palette.textSecondary,
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.glassBorder,
                        focusedContainerColor = palette.glassSurface,
                        unfocusedContainerColor = palette.glassSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("downloads_server_url_input")
                )
                validationError?.let { err ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = ErrorCoral
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        urlInput = MediaDownloadManager.API_BASE_URL
                        validationError = null
                    },
                    modifier = Modifier.testTag("downloads_server_reset_button")
                ) {
                    Text(
                        text = "Reset to Default Server",
                        color = palette.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved = onSave(urlInput)
                    if (saved) {
                        onDismiss()
                    } else {
                        validationError = "Enter a valid http:// or https:// server URL."
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier.testTag("downloads_server_save_button")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary, fontWeight = FontWeight.Bold)
            }
        },
        modifier = Modifier.testTag("downloads_server_settings_dialog")
    )
}

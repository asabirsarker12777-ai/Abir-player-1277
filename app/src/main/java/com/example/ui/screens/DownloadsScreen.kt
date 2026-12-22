package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.download.YoutubeExtractor
import com.example.data.local.DownloadItemEntity
import com.example.model.DownloadMediaType
import com.example.model.DownloadOption
import com.example.model.DownloadStatus
import com.example.model.InspectedMediaInfo
import com.example.ui.components.AbirIcons
import com.example.ui.components.AbirMotionTokens
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.DownloadStatusMorphBadge
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.components.rememberReduceMotionEnabled
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatSpeed
import kotlinx.coroutines.delay
import java.io.File

private val YOUTUBE_HOSTS = setOf(
    "youtube.com",
    "www.youtube.com",
    "m.youtube.com",
    "youtu.be",
    "youtube-nocookie.com"
)

private enum class DownloadCategoryTab(val label: String) {
    AUDIO("Audio"),
    VIDEO("Video")
}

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
    downloadSpeeds: Map<Long, Long> = emptyMap(),
    pendingSharedUrl: String? = null,
    onConsumePendingSharedUrl: () -> Unit = {},
    onBack: () -> Unit,
    onOpenRunningDownloads: () -> Unit,
    onFetchMedia: (String) -> Unit,
    onClearInspected: () -> Unit,
    onSaveServerUrl: (String) -> Boolean,
    onStartDownload: (InspectedMediaInfo, DownloadOption) -> Unit,
    onPauseDownload: (Long) -> Unit,
    onResumeDownload: (Long) -> Unit,
    onCancelDownload: (Long) -> Unit,
    onDeleteDownload: (Long) -> Unit,
    onClearFinishedHistory: () -> Unit,
    onPlayDownloadedItem: (DownloadItemEntity) -> Unit,
    onShareDownload: (DownloadItemEntity) -> Unit = {}
) {
    val palette = LocalAbirPalette.current
    val clipboard = LocalClipboardManager.current

    BackHandler(onBack = onBack)

    var linkInput by remember { mutableStateOf("") }
    var showSlowServerHint by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(DownloadCategoryTab.AUDIO) }
    var selectedAudioFormat by remember(inspectedMedia?.originalUrl) {
        mutableStateOf(inspectedMedia?.options?.let(::extractAudioFormats)?.firstOrNull())
    }
    var selectedVideoFormat by remember(inspectedMedia?.originalUrl) {
        mutableStateOf(inspectedMedia?.options?.let(::extractVideoFormats)?.firstOrNull())
    }
    var selectedAudioOptionId by remember(inspectedMedia?.originalUrl) {
        val firstAudioFmt = inspectedMedia?.options?.let(::extractAudioFormats)?.firstOrNull()
        mutableStateOf(
            inspectedMedia?.options?.let { filterAudioOptions(it, firstAudioFmt).firstOrNull()?.id }
        )
    }
    var selectedVideoOptionId by remember(inspectedMedia?.originalUrl) {
        val firstVideoFmt = inspectedMedia?.options?.let(::extractVideoFormats)?.firstOrNull()
        mutableStateOf(
            inspectedMedia?.options?.let { filterVideoOptions(it, firstVideoFmt).firstOrNull()?.id }
        )
    }
    var selectedAudioTrackId by remember(inspectedMedia?.originalUrl) {
        mutableStateOf(
            inspectedMedia?.audioTracks?.firstOrNull { it.isOriginal }?.id
                ?: inspectedMedia?.audioTracks?.firstOrNull()?.id
        )
    }

    // If fetched media only has video (or only audio), switch to the available workflow automatically
    LaunchedEffect(inspectedMedia?.originalUrl) {
        val info = inspectedMedia ?: return@LaunchedEffect
        val hasAudio = info.options.any { it.mediaType == DownloadMediaType.AUDIO }
        val hasVideo = info.options.any { it.mediaType != DownloadMediaType.AUDIO }
        if (selectedCategory == DownloadCategoryTab.AUDIO && !hasAudio && hasVideo) {
            selectedCategory = DownloadCategoryTab.VIDEO
        } else if (selectedCategory == DownloadCategoryTab.VIDEO && !hasVideo && hasAudio) {
            selectedCategory = DownloadCategoryTab.AUDIO
        }
    }

    LaunchedEffect(isInspecting) {
        showSlowServerHint = false
        if (isInspecting) {
            delay(8_000L)
            showSlowServerHint = true
        }
    }

    LaunchedEffect(pendingSharedUrl) {
        val url = pendingSharedUrl ?: return@LaunchedEffect
        linkInput = url
        onConsumePendingSharedUrl()
        onFetchMedia(url)
    }

    val isActiveStatus: (String) -> Boolean = remember {
        { status ->
            status == DownloadStatus.DOWNLOADING.name ||
                status == DownloadStatus.QUEUED.name ||
                status == DownloadStatus.PAUSED.name
        }
    }
    val isFailedStatus: (String) -> Boolean = remember {
        { status ->
            status == DownloadStatus.FAILED.name ||
                status == DownloadStatus.CANCELED.name
        }
    }

    val audioDownloads = remember(downloads) {
        downloads.filter { it.mediaType == DownloadMediaType.AUDIO.name }
    }
    val videoDownloads = remember(downloads) {
        downloads.filter { it.mediaType != DownloadMediaType.AUDIO.name }
    }

    val activeDownloadCount = remember(downloads) {
        downloads.count { isActiveStatus(it.status) }
    }
    val hasFinishedHistory = remember(downloads) {
        downloads.any {
            it.status == DownloadStatus.COMPLETED.name || isFailedStatus(it.status)
        }
    }

    val currentCategoryList = if (selectedCategory == DownloadCategoryTab.AUDIO) {
        audioDownloads
    } else {
        videoDownloads
    }
    val runningList = remember(currentCategoryList) {
        currentCategoryList.filter { isActiveStatus(it.status) }
    }
    val completedList = remember(currentCategoryList) {
        currentCategoryList.filter { it.status == DownloadStatus.COMPLETED.name }
    }
    val failedList = remember(currentCategoryList) {
        currentCategoryList.filter { isFailedStatus(it.status) }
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
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
                        color = palette.accent,
                        maxLines = 1
                    )
                }
            }
            Box(contentAlignment = Alignment.TopEnd) {
                IconButton(
                    onClick = onOpenRunningDownloads,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("downloads_running_button")
                ) {
                    Icon(
                        imageVector = AbirIcons.Download,
                        contentDescription = "Running downloads",
                        tint = palette.accent
                    )
                }
                if (activeDownloadCount > 0) {
                    Box(
                        modifier = Modifier
                            .offset(x = (-4).dp, y = 4.dp)
                            .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                            .padding(horizontal = 4.dp)
                            .testTag("downloads_running_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (activeDownloadCount > 9) "9+" else activeDownloadCount.toString(),
                            fontSize = 10.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.onAccent,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(boundaryNestedScroll),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Link input card (preserved functionality)
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    highlighted = false
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Personal Media Archiving",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Paste a direct stream or media URL to fetch available audio and video formats.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = linkInput,
                            onValueChange = { linkInput = it },
                            label = { Text("Media / Stream URL", fontWeight = FontWeight.SemiBold) },
                            placeholder = { Text("https://example.com/media.mp4", maxLines = 1) },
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
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary,
                                cursorColor = palette.accent,
                                focusedLabelColor = palette.accent,
                                unfocusedLabelColor = palette.textSecondary,
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.glassBorder,
                                focusedContainerColor = if (palette.isDark) palette.background else palette.secondaryBackground.copy(alpha = 0.55f),
                                unfocusedContainerColor = if (palette.isDark) palette.background else palette.secondaryBackground.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("downloads_url_input")
                        )

                        inspectError?.let { err ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ErrorCoral.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.42f)),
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
                                shape = RoundedCornerShape(14.dp),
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
                                    color = palette.textPrimary,
                                    maxLines = 1
                                )
                            }

                            Button(
                                onClick = { onFetchMedia(linkInput) },
                                enabled = !isInspecting && linkInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                shape = RoundedCornerShape(14.dp),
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
                                    Text("Fetching...", fontWeight = FontWeight.Bold, maxLines = 1)
                                } else {
                                    Icon(
                                        imageVector = AbirIcons.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Fetch Media", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }

                        if (isInspecting && showSlowServerHint) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.accentContainer,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.30f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("downloads_slow_server_hint")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = palette.accent,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Contacting server… first request can take up to a minute",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Segmented Audio / Video Download Workflow Switcher
            item(key = "downloads_category_tabs") {
                Spacer(modifier = Modifier.height(2.dp))
                DownloadCategorySegmentedBar(
                    selected = selectedCategory,
                    audioCount = audioDownloads.size,
                    videoCount = videoDownloads.size,
                    onSelect = { selectedCategory = it }
                )
            }

            // Fetched Media Preview with Independent Audio / Video Format & Quality Workflows
            inspectedMedia?.let { info ->
                item(key = "downloads_inspected_card") {
                    val reduceMotion = rememberReduceMotionEnabled()
                    val audioFormats = remember(info.options) { extractAudioFormats(info.options) }
                    val videoFormats = remember(info.options) { extractVideoFormats(info.options) }
                    val activeAudioFormat = selectedAudioFormat?.takeIf { it in audioFormats } ?: audioFormats.firstOrNull()
                    val activeVideoFormat = selectedVideoFormat?.takeIf { it in videoFormats } ?: videoFormats.firstOrNull()
                    val filteredAudioOptions = remember(info.options, activeAudioFormat) {
                        filterAudioOptions(info.options, activeAudioFormat)
                    }
                    val filteredVideoOptions = remember(info.options, activeVideoFormat) {
                        filterVideoOptions(info.options, activeVideoFormat)
                    }
                    val activeAudioOption = filteredAudioOptions.firstOrNull { it.id == selectedAudioOptionId }
                        ?: filteredAudioOptions.firstOrNull()
                    val activeVideoOption = filteredVideoOptions.firstOrNull { it.id == selectedVideoOptionId }
                        ?: filteredVideoOptions.firstOrNull()
                    val selectedAudioTrack = remember(info.audioTracks, selectedAudioTrackId) {
                        if (info.audioTracks.size > 1) {
                            info.audioTracks.firstOrNull { it.id == selectedAudioTrackId }
                                ?: info.audioTracks.firstOrNull { it.isOriginal }
                                ?: info.audioTracks.firstOrNull()
                        } else null
                    }
                    val baseSelectedOption = if (selectedCategory == DownloadCategoryTab.AUDIO) {
                        activeAudioOption
                    } else {
                        activeVideoOption
                    }
                    val resolvedDownloadOption = remember(baseSelectedOption, selectedAudioTrack, info.audioTracks.size, selectedCategory) {
                        when {
                            baseSelectedOption == null -> null
                            selectedCategory == DownloadCategoryTab.VIDEO && info.audioTracks.size > 1 && selectedAudioTrack != null ->
                                YoutubeExtractor.applySelectedAudioTrack(baseSelectedOption, selectedAudioTrack)
                            else -> baseSelectedOption
                        }
                    }

                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        highlighted = true
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtworkThumbnail(
                                    artworkUri = info.thumbnailUrl,
                                    contentDescription = info.title,
                                    modifier = Modifier.size(60.dp),
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = info.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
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
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        info.durationLabel?.takeIf { it.isNotBlank() }?.let { duration ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = palette.accentContainer
                                            ) {
                                                Text(
                                                    text = duration,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.accent,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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

                            Spacer(modifier = Modifier.height(14.dp))
                            AnimatedContent(
                                targetState = selectedCategory,
                                transitionSpec = {
                                    if (reduceMotion) {
                                        fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                                    } else {
                                        fadeIn(AbirMotionTokens.standardTween()) togetherWith
                                            fadeOut(AbirMotionTokens.fastTween())
                                    }
                                },
                                label = "downloadWorkflowContent"
                            ) { category ->
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (category == DownloadCategoryTab.AUDIO) {
                                        if (audioFormats.isEmpty()) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = palette.secondaryBackground,
                                                border = BorderStroke(1.dp, palette.divider),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("downloads_no_audio_formats")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "No audio-only formats found for this link.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textSecondary,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (videoFormats.isNotEmpty()) {
                                                        TextButton(onClick = { selectedCategory = DownloadCategoryTab.VIDEO }) {
                                                            Text("View Video", color = palette.accent, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = "Audio Format",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary
                                            )
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                contentPadding = PaddingValues(end = 4.dp)
                                            ) {
                                                items(audioFormats, key = { "afmt_$it" }) { fmt ->
                                                    LiquidGlassChip(
                                                        label = fmt,
                                                        selected = fmt == activeAudioFormat,
                                                        icon = AbirIcons.AudioFile,
                                                        onClick = {
                                                            selectedAudioFormat = fmt
                                                            selectedAudioOptionId = filterAudioOptions(info.options, fmt).firstOrNull()?.id
                                                        },
                                                        modifier = Modifier.testTag("download_audio_format_${fmt.lowercase()}")
                                                    )
                                                }
                                            }

                                            Text(
                                                text = "Audio Quality / Bitrate",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary
                                            )
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                contentPadding = PaddingValues(end = 4.dp)
                                            ) {
                                                items(filteredAudioOptions, key = { it.id }) { opt ->
                                                    val qLabel = audioQualityLabel(opt)
                                                    val sizeStr = if (opt.sizeBytes > 0L) " • ${formatFileSize(opt.sizeBytes)}" else ""
                                                    LiquidGlassChip(
                                                        label = "$qLabel$sizeStr",
                                                        selected = opt.id == activeAudioOption?.id,
                                                        icon = AbirIcons.GraphicEq,
                                                        onClick = { selectedAudioOptionId = opt.id },
                                                        modifier = Modifier.testTag("download_option_${opt.id}")
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        if (videoFormats.isEmpty()) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = palette.secondaryBackground,
                                                border = BorderStroke(1.dp, palette.divider),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("downloads_no_video_formats")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "No video formats found for this link.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textSecondary,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (audioFormats.isNotEmpty()) {
                                                        TextButton(onClick = { selectedCategory = DownloadCategoryTab.AUDIO }) {
                                                            Text("View Audio", color = palette.accent, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = "Video Format",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary
                                            )
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                contentPadding = PaddingValues(end = 4.dp)
                                            ) {
                                                items(videoFormats, key = { "vfmt_$it" }) { fmt ->
                                                    LiquidGlassChip(
                                                        label = fmt,
                                                        selected = fmt == activeVideoFormat,
                                                        icon = AbirIcons.VideoFile,
                                                        onClick = {
                                                            selectedVideoFormat = fmt
                                                            selectedVideoOptionId = filterVideoOptions(info.options, fmt).firstOrNull()?.id
                                                        },
                                                        modifier = Modifier.testTag("download_video_format_${fmt.lowercase()}")
                                                    )
                                                }
                                            }

                                            Text(
                                                text = "Video Resolution",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary
                                            )
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                contentPadding = PaddingValues(end = 4.dp)
                                            ) {
                                                items(filteredVideoOptions, key = { it.id }) { opt ->
                                                    val rLabel = videoResolutionLabel(opt)
                                                    val sizeStr = if (opt.sizeBytes > 0L) " • ${formatFileSize(opt.sizeBytes)}" else ""
                                                    LiquidGlassChip(
                                                        label = "$rLabel$sizeStr",
                                                        selected = opt.id == activeVideoOption?.id,
                                                        icon = AbirIcons.VideoLibrary,
                                                        onClick = { selectedVideoOptionId = opt.id },
                                                        modifier = Modifier.testTag("download_option_${opt.id}")
                                                    )
                                                }
                                            }

                                            if (info.audioTracks.size > 1) {
                                                Text(
                                                    text = "Audio Language",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textPrimary
                                                )
                                                LazyRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    contentPadding = PaddingValues(end = 4.dp)
                                                ) {
                                                    items(info.audioTracks, key = { it.id }) { track ->
                                                        LiquidGlassChip(
                                                            label = track.label,
                                                            selected = track.id == selectedAudioTrack?.id,
                                                            icon = AbirIcons.Headphones,
                                                            onClick = { selectedAudioTrackId = track.id },
                                                            modifier = Modifier.testTag("download_audio_track_${track.id}")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (resolvedDownloadOption != null) {
                                Spacer(modifier = Modifier.height(14.dp))
                                val buttonSummary = if (selectedCategory == DownloadCategoryTab.AUDIO) {
                                    "Download Audio (${normalizeFormatLabel(resolvedDownloadOption.ext)} • ${audioQualityLabel(resolvedDownloadOption)})"
                                } else {
                                    "Download Video (${normalizeFormatLabel(resolvedDownloadOption.ext)} • ${videoResolutionLabel(resolvedDownloadOption)})"
                                }
                                Button(
                                    onClick = { onStartDownload(info, resolvedDownloadOption) },
                                    enabled = !isStartingDownload,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent
                                    ),
                                    shape = RoundedCornerShape(14.dp),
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
                                        Text("Starting Download...", fontWeight = FontWeight.Bold, maxLines = 1)
                                    } else {
                                        Icon(AbirIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = buttonSummary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (currentCategoryList.isEmpty()) {
                item {
                    val isAudio = selectedCategory == DownloadCategoryTab.AUDIO
                    EmptyStateGlassCard(
                        icon = if (isAudio) AbirIcons.AudioFile else AbirIcons.VideoFile,
                        title = if (isAudio) "No Audio Downloads Yet" else "No Video Downloads Yet"
                    )
                }
            } else {
                // Running section
                if (runningList.isNotEmpty()) {
                    item(key = "section_running_${selectedCategory.name}") {
                        DownloadSectionHeader(
                            title = if (selectedCategory == DownloadCategoryTab.AUDIO) {
                                "Running Audio Downloads"
                            } else {
                                "Running Video Downloads"
                            },
                            count = runningList.size,
                            accentColor = palette.accent
                        )
                    }
                    items(
                        items = runningList,
                        key = { "running_${it.id}" },
                        contentType = { "download_running_card" }
                    ) { item ->
                        val reduceMotion = com.example.ui.components.rememberReduceMotionEnabled()
                        Box(
                            modifier = if (reduceMotion) Modifier else Modifier.animateItem()
                        ) {
                            DownloadMediaItemCard(
                                item = item,
                                speedBytesPerSec = downloadSpeeds[item.id] ?: 0L,
                                onPause = onPauseDownload,
                                onResume = onResumeDownload,
                                onCancel = onCancelDownload,
                                onDelete = onDeleteDownload,
                                onPlay = onPlayDownloadedItem,
                                onShare = onShareDownload
                            )
                        }
                    }
                }

                // Completed section
                if (completedList.isNotEmpty()) {
                    item(key = "section_completed_${selectedCategory.name}") {
                        DownloadSectionHeader(
                            title = if (selectedCategory == DownloadCategoryTab.AUDIO) {
                                "Completed Audio Downloads"
                            } else {
                                "Completed Video Downloads"
                            },
                            count = completedList.size,
                            accentColor = palette.accent
                        )
                    }
                    items(
                        items = completedList,
                        key = { "completed_${it.id}" },
                        contentType = { "download_completed_card" }
                    ) { item ->
                        val reduceMotion = com.example.ui.components.rememberReduceMotionEnabled()
                        Box(
                            modifier = if (reduceMotion) Modifier else Modifier.animateItem()
                        ) {
                            DownloadMediaItemCard(
                                item = item,
                                speedBytesPerSec = 0L,
                                onPause = onPauseDownload,
                                onResume = onResumeDownload,
                                onCancel = onCancelDownload,
                                onDelete = onDeleteDownload,
                                onPlay = onPlayDownloadedItem,
                                onShare = onShareDownload
                            )
                        }
                    }
                }

                // Failed section
                if (failedList.isNotEmpty()) {
                    item(key = "section_failed_${selectedCategory.name}") {
                        DownloadSectionHeader(
                            title = if (selectedCategory == DownloadCategoryTab.AUDIO) {
                                "Failed Audio Downloads"
                            } else {
                                "Failed Video Downloads"
                            },
                            count = failedList.size,
                            accentColor = ErrorCoral
                        )
                    }
                    items(
                        items = failedList,
                        key = { "failed_${it.id}" },
                        contentType = { "download_failed_card" }
                    ) { item ->
                        val reduceMotion = com.example.ui.components.rememberReduceMotionEnabled()
                        Box(
                            modifier = if (reduceMotion) Modifier else Modifier.animateItem()
                        ) {
                            DownloadMediaItemCard(
                                item = item,
                                speedBytesPerSec = 0L,
                                onPause = onPauseDownload,
                                onResume = onResumeDownload,
                                onCancel = onCancelDownload,
                                onDelete = onDeleteDownload,
                                onPlay = onPlayDownloadedItem,
                                onShare = onShareDownload
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadCategorySegmentedBar(
    selected: DownloadCategoryTab,
    audioCount: Int,
    videoCount: Int,
    onSelect: (DownloadCategoryTab) -> Unit
) {
    val palette = LocalAbirPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.glassSurface)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DownloadCategoryTabButton(
            label = "Audio",
            count = audioCount,
            icon = AbirIcons.MusicNote,
            selected = selected == DownloadCategoryTab.AUDIO,
            testTag = "downloads_tab_audio",
            onClick = { onSelect(DownloadCategoryTab.AUDIO) },
            modifier = Modifier.weight(1f)
        )
        DownloadCategoryTabButton(
            label = "Video",
            count = videoCount,
            icon = AbirIcons.VideoFile,
            selected = selected == DownloadCategoryTab.VIDEO,
            testTag = "downloads_tab_video",
            onClick = { onSelect(DownloadCategoryTab.VIDEO) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DownloadCategoryTabButton(
    label: String,
    count: Int,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val bgColor = if (selected) palette.accent else Color.Transparent
    val contentColor = if (selected) palette.onAccent else palette.textSecondary
    val badgeBg = if (selected) {
        palette.onAccent.copy(alpha = 0.20f)
    } else {
        palette.accentContainer
    }
    val badgeTextColor = if (selected) palette.onAccent else palette.accent

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBg)
                .padding(horizontal = 7.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = badgeTextColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun DownloadSectionHeader(
    title: String,
    count: Int,
    accentColor: Color
) {
    val palette = LocalAbirPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(accentColor.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun DownloadMediaItemCard(
    item: DownloadItemEntity,
    speedBytesPerSec: Long,
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onCancel: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onPlay: (DownloadItemEntity) -> Unit,
    onShare: (DownloadItemEntity) -> Unit
) {
    val palette = LocalAbirPalette.current
    val isAudio = item.mediaType == DownloadMediaType.AUDIO.name
    val status = remember(item.status) {
        runCatching { DownloadStatus.valueOf(item.status) }
            .getOrDefault(DownloadStatus.FAILED)
    }

    val progressFraction = remember(item.downloadedBytes, item.totalBytes) {
        if (item.totalBytes > 0L) {
            (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f
    }

    val artUri = remember(item.localArtworkPath, item.thumbnailUrl) {
        item.localArtworkPath
            ?.takeIf { it.isNotBlank() }
            ?.let { File(it) }
            ?.takeIf { it.exists() && it.length() > 0L }
            ?.let { Uri.fromFile(it).toString() }
            ?: item.thumbnailUrl
    }

    val formatLabel = remember(item.qualityLabel, item.mimeType, isAudio) {
        item.qualityLabel.ifBlank {
            when {
                isAudio && item.mimeType.contains("mpeg", ignoreCase = true) -> "MP3"
                isAudio -> "M4A"
                else -> "MP4"
            }
        }
    }

    val statusColor = when (status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> palette.accent
        DownloadStatus.COMPLETED -> palette.accent
        DownloadStatus.FAILED, DownloadStatus.CANCELED -> ErrorCoral
        DownloadStatus.PAUSED -> palette.textSecondary
    }

    val sizeSummary = remember(item.downloadedBytes, item.totalBytes, status) {
        when (status) {
            DownloadStatus.COMPLETED -> formatFileSize(item.totalBytes).ifBlank {
                formatFileSize(item.downloadedBytes)
            }
            DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.PAUSED -> when {
                item.totalBytes > 0L -> {
                    val dl = formatFileSize(item.downloadedBytes).ifEmpty { "0 KB" }
                    val tot = formatFileSize(item.totalBytes)
                    "$dl / $tot"
                }
                item.downloadedBytes > 0L -> formatFileSize(item.downloadedBytes)
                else -> "Starting..."
            }
            DownloadStatus.FAILED, DownloadStatus.CANCELED -> formatFileSize(item.totalBytes)
        }
    }

    val speedLabel = remember(speedBytesPerSec, status) {
        if (status == DownloadStatus.DOWNLOADING && speedBytesPerSec > 0L) {
            formatSpeed(speedBytesPerSec)
        } else {
            ""
        }
    }

    LiquidGlassCard(
        cornerRadius = 18.dp,
        onClick = if (status == DownloadStatus.COMPLETED && !item.localUri.isNullOrBlank()) {
            { onPlay(item) }
        } else null,
        modifier = Modifier.testTag("download_item_${item.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkThumbnail(
                    artworkUri = artUri,
                    contentDescription = item.title,
                    modifier = Modifier.size(if (isAudio) 52.dp else 64.dp, 52.dp),
                    cornerRadius = 12.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.accentContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = formatLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (sizeSummary.isNotBlank() && status == DownloadStatus.COMPLETED) {
                            Text(
                                text = sizeSummary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = status.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                DownloadStatusMorphBadge(
                    status = status,
                    progressFraction = progressFraction,
                    accentColor = palette.accent,
                    mutedColor = palette.textSecondary
                )
            }

            if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED || status == DownloadStatus.PAUSED) {
                Spacer(modifier = Modifier.height(10.dp))
                if (item.totalBytes > 0L) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = palette.accent,
                        trackColor = palette.divider
                    )
                } else if (status != DownloadStatus.PAUSED) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = palette.accent,
                        trackColor = palette.divider
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append(sizeSummary)
                            if (item.totalBytes > 0L) {
                                append(" • ")
                                append("${(progressFraction * 100f).toInt()}%")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (speedLabel.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = speedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else if (status == DownloadStatus.FAILED && !item.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorCoral,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.65.dp, color = palette.divider)
            Spacer(modifier = Modifier.height(6.dp))

            // Dedicated full-width action row prevents squeezing or vertical text wrapping
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        DownloadActionButton(
                            label = "Pause",
                            icon = AbirIcons.Pause,
                            tint = palette.accent,
                            onClick = { onPause(item.id) },
                            testTag = "download_pause_${item.id}",
                            modifier = Modifier.weight(1f)
                        )
                        DownloadActionButton(
                            label = "Cancel",
                            icon = AbirIcons.Close,
                            tint = palette.textSecondary,
                            onClick = { onCancel(item.id) },
                            testTag = "download_cancel_${item.id}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    DownloadStatus.PAUSED -> {
                        DownloadActionButton(
                            label = "Resume",
                            icon = AbirIcons.PlayArrow,
                            tint = palette.accent,
                            onClick = { onResume(item.id) },
                            testTag = "download_resume_${item.id}",
                            modifier = Modifier.weight(1f)
                        )
                        DownloadActionButton(
                            label = "Cancel",
                            icon = AbirIcons.Close,
                            tint = palette.textSecondary,
                            onClick = { onCancel(item.id) },
                            testTag = "download_cancel_${item.id}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    DownloadStatus.COMPLETED -> {
                        DownloadActionButton(
                            label = "Play",
                            icon = AbirIcons.PlayArrow,
                            tint = palette.accent,
                            highlighted = true,
                            onClick = { onPlay(item) },
                            testTag = "download_play_${item.id}",
                            modifier = Modifier.weight(1f)
                        )
                        DownloadActionButton(
                            label = "Share",
                            icon = AbirIcons.Share,
                            tint = palette.textPrimary,
                            onClick = { onShare(item) },
                            testTag = "download_share_${item.id}",
                            modifier = Modifier.weight(1f)
                        )
                        DownloadActionButton(
                            label = "Delete",
                            icon = AbirIcons.DeleteOutline,
                            tint = ErrorCoral,
                            onClick = { onDelete(item.id) },
                            testTag = "download_delete_${item.id}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    DownloadStatus.FAILED, DownloadStatus.CANCELED -> {
                        DownloadActionButton(
                            label = "Retry",
                            icon = AbirIcons.Refresh,
                            tint = palette.accent,
                            highlighted = true,
                            onClick = { onResume(item.id) },
                            testTag = "download_retry_${item.id}",
                            modifier = Modifier.weight(1f)
                        )
                        DownloadActionButton(
                            label = "Delete",
                            icon = AbirIcons.DeleteOutline,
                            tint = ErrorCoral,
                            onClick = { onDelete(item.id) },
                            testTag = "download_delete_${item.id}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadActionButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val palette = LocalAbirPalette.current
    val bgColor = if (highlighted) {
        palette.accentContainer
    } else {
        if (palette.isDark) palette.glassSurfaceElevated else palette.secondaryBackground.copy(alpha = 0.72f)
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

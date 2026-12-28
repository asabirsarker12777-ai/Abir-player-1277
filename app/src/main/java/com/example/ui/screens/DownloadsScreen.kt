package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DownloadItemEntity
import com.example.model.DownloadMediaType
import com.example.model.DownloadOption
import com.example.model.DownloadStatus
import com.example.model.InspectedMediaInfo
import com.example.ui.components.AbirGlassDefaults
import com.example.ui.components.AbirGlassStrength
import com.example.ui.components.AbirGlassSurface
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.DownloadStatusMorphBadge
import com.example.ui.components.abirGlass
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

internal val DownloadSuccessGreen = Color(0xFF22C55E)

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
                testTag = "downloads_back_button",
                strength = AbirGlassStrength.Normal
            )
            Text(
                text = "Media Downloader",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            )
            if (hasFinishedHistory) {
                AbirGlassSurface(
                    onClick = onClearFinishedHistory,
                    shape = CircleShape,
                    strength = AbirGlassStrength.Normal,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("downloads_clear_history_button")
                ) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }
            Box(contentAlignment = Alignment.TopEnd) {
                GlassCircleIconButton(
                    icon = AbirIcons.Download,
                    contentDescription = "Running downloads",
                    tint = palette.accent,
                    onClick = onOpenRunningDownloads,
                    testTag = "downloads_running_button",
                    strength = AbirGlassStrength.Normal,
                    accentTint = if (activeDownloadCount > 0) palette.accent else null,
                    accentFillAlpha = if (activeDownloadCount > 0) 0.14f else 0f,
                    borderTint = if (activeDownloadCount > 0) palette.accent else null
                )
                if (activeDownloadCount > 0) {
                    val badgeTextColor = contrastOnAccent(palette.accent)
                    Box(
                        modifier = Modifier
                            .offset(x = (-1).dp, y = 1.dp)
                            .defaultMinSize(minWidth = 19.dp, minHeight = 19.dp)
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
                            color = badgeTextColor,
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Link input glass card (28 dp radius)
            item(key = "downloads_link_card") {
                AbirGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    strength = AbirGlassStrength.Normal,
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Personal Media Archiving",
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Paste a direct stream or media URL to fetch available audio and video formats.",
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // Rounded glass URL field with leading Link icon and trailing Paste (+ Clear) inside
                        AbirGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            strength = AbirGlassStrength.Soft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 54.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Link,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (linkInput.isEmpty()) {
                                        Text(
                                            text = "https://example.com/media.mp4",
                                            fontSize = 14.sp,
                                            color = palette.textSecondary.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = linkInput,
                                        onValueChange = { linkInput = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textPrimary
                                        ),
                                        cursorBrush = SolidColor(palette.accent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("downloads_url_input")
                                    )
                                }
                                if (linkInput.isNotEmpty()) {
                                    IconButton(
                                        onClick = { linkInput = "" },
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("downloads_clear_input_button")
                                    ) {
                                        Icon(
                                            imageVector = AbirIcons.Close,
                                            contentDescription = "Clear URL",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val clip = clipboard.getText()?.text?.trim().orEmpty()
                                        if (clip.isNotEmpty()) {
                                            linkInput = clip
                                        }
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("downloads_paste_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .abirGlass(
                                                shape = CircleShape,
                                                strength = AbirGlassStrength.Normal,
                                                isDark = palette.isDark,
                                                accentTint = palette.accent,
                                                accentFillAlpha = if (palette.isDark) 0.16f else 0.12f,
                                                borderTint = palette.accent.copy(alpha = 0.65f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = AbirIcons.ContentPaste,
                                            contentDescription = "Paste URL",
                                            tint = palette.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        GradientAccentCapsuleButton(
                            label = if (isInspecting) "Fetching..." else "Fetch Media",
                            icon = if (isInspecting) null else AbirIcons.Search,
                            loading = isInspecting,
                            enabled = !isInspecting && linkInput.isNotBlank(),
                            onClick = { onFetchMedia(linkInput) },
                            testTag = "downloads_fetch_media_button",
                            modifier = Modifier.fillMaxWidth()
                        )

                        inspectError?.let { err ->
                            Spacer(modifier = Modifier.height(10.dp))
                            AbirGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                strength = AbirGlassStrength.Soft,
                                accentTint = ErrorCoral,
                                accentFillAlpha = if (palette.isDark) 0.16f else 0.11f,
                                borderTint = ErrorCoral.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("downloads_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = ErrorCoral
                                    )
                                }
                            }
                        }

                        if (isInspecting && showSlowServerHint) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AbirGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                strength = AbirGlassStrength.Soft,
                                accentTint = palette.accent,
                                accentFillAlpha = if (palette.isDark) 0.14f else 0.09f,
                                borderTint = palette.accent.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("downloads_slow_server_hint")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Segmented Audio / Video glass capsule switcher
            item(key = "downloads_category_tabs") {
                DownloadCategorySegmentedBar(
                    selected = selectedCategory,
                    audioCount = audioDownloads.size,
                    videoCount = videoDownloads.size,
                    onSelect = { selectedCategory = it }
                )
            }

            if (currentCategoryList.isEmpty()) {
                item(key = "downloads_empty_${selectedCategory.name}") {
                    val isAudio = selectedCategory == DownloadCategoryTab.AUDIO
                    CompactDownloadEmptyCard(
                        icon = if (isAudio) AbirIcons.AudioFile else AbirIcons.VideoFile,
                        title = if (isAudio) "No audio downloads yet" else "No video downloads yet",
                        subtitle = "Paste a link above to start"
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
                        val reduceMotion = rememberReduceMotionEnabled()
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
                            accentColor = DownloadSuccessGreen
                        )
                    }
                    items(
                        items = completedList,
                        key = { "completed_${it.id}" },
                        contentType = { "download_completed_card" }
                    ) { item ->
                        val reduceMotion = rememberReduceMotionEnabled()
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
                        val reduceMotion = rememberReduceMotionEnabled()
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

        // Bottom-sheet popup shown automatically once media fetching completes
        inspectedMedia?.let { info ->
            DownloadFormatBottomSheet(
                info = info,
                initialPreferVideo = selectedCategory == DownloadCategoryTab.VIDEO,
                isStartingDownload = isStartingDownload,
                inspectError = inspectError,
                onStartDownload = onStartDownload,
                onDismiss = onClearInspected
            )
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
    AbirGlassSurface(
        shape = CircleShape,
        strength = AbirGlassStrength.Soft,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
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
    val contentColor = if (selected) palette.accent else palette.textSecondary
    val badgeBg = if (selected) {
        palette.accent.copy(alpha = if (palette.isDark) 0.24f else 0.16f)
    } else {
        if (palette.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
    }

    val containerModifier = if (selected) {
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .abirGlass(
                shape = CircleShape,
                strength = AbirGlassStrength.Normal,
                isDark = palette.isDark,
                accentTint = palette.accent,
                accentFillAlpha = if (palette.isDark) 0.20f else 0.14f,
                borderTint = palette.accent,
                borderBrighter = true
            )
    } else {
        modifier.defaultMinSize(minHeight = 48.dp)
    }

    Row(
        modifier = containerModifier
            .clip(CircleShape)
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
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                .clip(CircleShape)
                .background(badgeBg)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = count.toString(),
                fontSize = 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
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
            .padding(top = 6.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 24.dp, minHeight = 22.dp)
                .abirGlass(
                    shape = CircleShape,
                    strength = AbirGlassStrength.Soft,
                    isDark = palette.isDark,
                    accentTint = accentColor,
                    accentFillAlpha = if (palette.isDark) 0.18f else 0.12f,
                    borderTint = accentColor.copy(alpha = 0.55f)
                )
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = count.toString(),
                fontSize = 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    var errorExpanded by remember(item.id) { mutableStateOf(false) }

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

    val canOpenCard = status == DownloadStatus.COMPLETED && !item.localUri.isNullOrBlank()
    val cardShape = RoundedCornerShape(22.dp)
    val content: @Composable () -> Unit = {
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
                    artworkUri = artUri,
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
                        GlassMetaChip(
                            text = formatLabel,
                            textColor = palette.accent,
                            accentTint = palette.accent,
                            bold = true
                        )
                        if (sizeSummary.isNotBlank() && status == DownloadStatus.COMPLETED) {
                            GlassMetaChip(
                                text = sizeSummary,
                                textColor = palette.textSecondary
                            )
                        }
                        when (status) {
                            DownloadStatus.COMPLETED -> {
                                GlassMetaChip(
                                    text = "Done",
                                    textColor = DownloadSuccessGreen,
                                    accentTint = DownloadSuccessGreen,
                                    leadingDotColor = DownloadSuccessGreen,
                                    bold = true
                                )
                            }
                            DownloadStatus.FAILED, DownloadStatus.CANCELED -> {
                                GlassMetaChip(
                                    text = if (status == DownloadStatus.FAILED) "Failed" else "Canceled",
                                    textColor = ErrorCoral,
                                    accentTint = ErrorCoral,
                                    bold = true
                                )
                            }
                            DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                GlassMetaChip(
                                    text = status.label,
                                    textColor = palette.accent,
                                    accentTint = palette.accent,
                                    bold = true
                                )
                            }
                            DownloadStatus.PAUSED -> {
                                GlassMetaChip(
                                    text = status.label,
                                    textColor = palette.textSecondary,
                                    bold = true
                                )
                            }
                        }
                    }
                }
                if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED || status == DownloadStatus.PAUSED) {
                    Spacer(modifier = Modifier.width(6.dp))
                    DownloadStatusMorphBadge(
                        status = status,
                        progressFraction = progressFraction,
                        accentColor = palette.accent,
                        mutedColor = palette.textSecondary
                    )
                }
            }

            if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED || status == DownloadStatus.PAUSED) {
                Spacer(modifier = Modifier.height(10.dp))
                DownloadItemProgressSection(
                    progressFraction = progressFraction,
                    hasTotalBytes = item.totalBytes > 0L,
                    isPaused = status == DownloadStatus.PAUSED,
                    isDownloading = status == DownloadStatus.DOWNLOADING,
                    sizeSummary = sizeSummary,
                    statusLabel = status.label,
                    speedBytesPerSec = speedBytesPerSec
                )
            } else if ((status == DownloadStatus.FAILED || status == DownloadStatus.CANCELED) && !item.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                AbirGlassSurface(
                    onClick = { errorExpanded = !errorExpanded },
                    shape = RoundedCornerShape(12.dp),
                    strength = AbirGlassStrength.Soft,
                    accentTint = ErrorCoral,
                    accentFillAlpha = if (palette.isDark) 0.12f else 0.08f,
                    borderTint = ErrorCoral.copy(alpha = 0.35f),
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = item.errorMessage,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = ErrorCoral,
                        maxLines = if (errorExpanded) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Right-aligned round glass action buttons (all >= 48dp touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        GlassCircleIconButton(
                            icon = AbirIcons.Pause,
                            contentDescription = "Pause",
                            tint = palette.accent,
                            onClick = { onPause(item.id) },
                            testTag = "download_pause_${item.id}",
                            visualSize = 38.dp,
                            iconSize = 19.dp,
                            accentTint = palette.accent,
                            accentFillAlpha = if (palette.isDark) 0.18f else 0.12f,
                            borderTint = palette.accent.copy(alpha = 0.65f)
                        )
                        GlassCircleIconButton(
                            icon = AbirIcons.Close,
                            contentDescription = "Cancel",
                            tint = palette.textSecondary,
                            onClick = { onCancel(item.id) },
                            testTag = "download_cancel_${item.id}",
                            visualSize = 38.dp,
                            iconSize = 18.dp,
                            strength = AbirGlassStrength.Soft
                        )
                    }

                    DownloadStatus.PAUSED -> {
                        GlassCircleIconButton(
                            icon = AbirIcons.PlayArrow,
                            contentDescription = "Resume",
                            tint = palette.accent,
                            onClick = { onResume(item.id) },
                            testTag = "download_resume_${item.id}",
                            visualSize = 38.dp,
                            iconSize = 20.dp,
                            accentTint = palette.accent,
                            accentFillAlpha = if (palette.isDark) 0.18f else 0.12f,
                            borderTint = palette.accent.copy(alpha = 0.65f)
                        )
                        GlassCircleIconButton(
                            icon = AbirIcons.Close,
                            contentDescription = "Cancel",
                            tint = palette.textSecondary,
                            onClick = { onCancel(item.id) },
                            testTag = "download_cancel_${item.id}",
                            visualSize = 38.dp,
                            iconSize = 18.dp,
                            strength = AbirGlassStrength.Soft
                        )
                    }

                    DownloadStatus.COMPLETED -> {
                        GlassCircleIconButton(
                            icon = AbirIcons.Share,
                            contentDescription = "Share",
                            tint = palette.textPrimary,
                            onClick = { onShare(item) },
                            testTag = "download_share_${item.id}",
                            visualSize = 38.dp,
                            iconSize = 18.dp,
                            strength = AbirGlassStrength.Soft
                        )
                        GlassCircleIconButton(
                            icon = AbirIcons.DeleteOutline,
                            contentDescription = "Delete",
                            tint = ErrorCoral,
                            onClick = { onDelete(item.id) },
                            testTag = "download_delete_${item.id}",
                            visualSize = 38.dp,
                            iconSize = 19.dp,
                            accentTint = ErrorCoral,
                            accentFillAlpha = if (palette.isDark) 0.12f else 0.08f,
                            borderTint = ErrorCoral.copy(alpha = 0.45f)
                        )
                        GlassCircleIconButton(
                            icon = AbirIcons.PlayArrow,
                            contentDescription = "Play",
                            tint = palette.accent,
                            onClick = { onPlay(item) },
                            testTag = "download_play_${item.id}",
                            visualSize = 38.dp,
                            iconSize = 21.dp,
                            accentTint = palette.accent,
                            accentFillAlpha = if (palette.isDark) 0.22f else 0.15f,
                            borderTint = palette.accent,
                            borderBrighter = true
                        )
                    }

                    DownloadStatus.FAILED, DownloadStatus.CANCELED -> {
                        GlassCircleIconButton(
                            icon = AbirIcons.DeleteOutline,
                            contentDescription = "Delete",
                            tint = ErrorCoral,
                            onClick = { onDelete(item.id) },
                            testTag = "download_delete_${item.id}",
                            visualSize = 38.dp,
                            iconSize = 19.dp,
                            accentTint = ErrorCoral,
                            accentFillAlpha = if (palette.isDark) 0.12f else 0.08f,
                            borderTint = ErrorCoral.copy(alpha = 0.45f)
                        )
                        GlassCircleIconButton(
                            icon = AbirIcons.Refresh,
                            contentDescription = "Retry",
                            tint = palette.accent,
                            onClick = { onResume(item.id) },
                            testTag = "download_retry_${item.id}",
                            visualSize = 38.dp,
                            iconSize = 19.dp,
                            accentTint = palette.accent,
                            accentFillAlpha = if (palette.isDark) 0.20f else 0.14f,
                            borderTint = palette.accent,
                            borderBrighter = true
                        )
                    }
                }
            }
        }
    }

    if (canOpenCard) {
        AbirGlassSurface(
            onClick = { onPlay(item) },
            shape = cardShape,
            strength = AbirGlassStrength.Normal,
            contentAlignment = Alignment.TopStart,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("download_item_${item.id}")
        ) {
            content()
        }
    } else {
        AbirGlassSurface(
            shape = cardShape,
            strength = AbirGlassStrength.Normal,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("download_item_${item.id}")
        ) {
            content()
        }
    }
}

@Composable
internal fun DownloadItemProgressSection(
    progressFraction: Float,
    hasTotalBytes: Boolean,
    isPaused: Boolean,
    isDownloading: Boolean,
    sizeSummary: String,
    statusLabel: String,
    speedBytesPerSec: Long,
    barHeight: Dp = 7.dp
) {
    val palette = LocalAbirPalette.current
    val pctText = if (hasTotalBytes) "${(progressFraction * 100f).toInt()}%" else statusLabel
    val speedLabel = if (isDownloading && speedBytesPerSec > 0L) formatSpeed(speedBytesPerSec) else ""

    Column(modifier = Modifier.fillMaxWidth()) {
        if (hasTotalBytes) {
            GradientDownloadProgressBar(
                progress = progressFraction,
                accentColor = palette.accent,
                height = barHeight
            )
        } else if (!isPaused) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .clip(CircleShape),
                color = palette.accent,
                trackColor = if (palette.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
            )
        } else {
            GradientDownloadProgressBar(
                progress = 0f,
                accentColor = palette.textSecondary,
                height = barHeight
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (speedLabel.isNotBlank()) "$sizeSummary • $speedLabel" else sizeSummary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = pctText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isPaused) palette.textSecondary else palette.accent,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
internal fun GradientDownloadProgressBar(
    progress: Float,
    accentColor: Color,
    height: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val clamped = progress.coerceIn(0f, 1f)
    val trackColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.09f)
    }
    val gradient = remember(accentColor) {
        Brush.horizontalGradient(
            colors = listOf(accentColor, lighterAccent(accentColor, 0.24f))
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(gradient)
            )
        }
    }
}

@Composable
internal fun GradientAccentCapsuleButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val palette = LocalAbirPalette.current
    val contentColor = remember(palette.accent) { contrastOnAccent(palette.accent) }
    val gradient = remember(palette.accent) {
        Brush.horizontalGradient(
            colors = listOf(palette.accent, lighterAccent(palette.accent, 0.20f))
        )
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .alpha(if (enabled || loading) 1f else 0.44f)
            .clip(CircleShape)
            .background(gradient)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = contentColor),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = contentColor,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun GlassCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    visualSize: Dp = 44.dp,
    iconSize: Dp = 21.dp,
    strength: AbirGlassStrength = AbirGlassStrength.Normal,
    accentTint: Color? = null,
    accentFillAlpha: Float = 0f,
    borderTint: Color? = null,
    borderBrighter: Boolean = false
) {
    val isDark = LocalAbirPalette.current.isDark
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (isDark) Color.White else Color.Black),
                role = Role.Button,
                onClick = onClick
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .abirGlass(
                    shape = CircleShape,
                    strength = strength,
                    isDark = isDark,
                    accentTint = accentTint,
                    accentFillAlpha = accentFillAlpha,
                    borderTint = borderTint,
                    borderBrighter = borderBrighter
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
internal fun GlassMetaChip(
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier,
    accentTint: Color? = null,
    leadingDotColor: Color? = null,
    bold: Boolean = false
) {
    val isDark = LocalAbirPalette.current.isDark
    Row(
        modifier = modifier
            .abirGlass(
                shape = CircleShape,
                strength = AbirGlassStrength.Soft,
                isDark = isDark,
                accentTint = accentTint,
                accentFillAlpha = if (accentTint != null) (if (isDark) 0.16f else 0.11f) else 0f,
                borderTint = accentTint?.copy(alpha = 0.45f)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingDotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(leadingDotColor)
            )
        }
        Text(
            text = text,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun CompactDownloadEmptyCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    AbirGlassSurface(
        shape = RoundedCornerShape(24.dp),
        strength = AbirGlassStrength.Normal,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .abirGlass(
                        shape = CircleShape,
                        strength = AbirGlassStrength.Soft,
                        isDark = palette.isDark,
                        accentTint = palette.accent,
                        accentFillAlpha = if (palette.isDark) 0.14f else 0.09f,
                        borderTint = palette.accent.copy(alpha = 0.45f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

internal fun contrastOnAccent(accent: Color): Color {
    val luminance = 0.299f * accent.red + 0.587f * accent.green + 0.114f * accent.blue
    return if (luminance > 0.62f) Color(0xFF0E1016) else Color.White
}

internal fun lighterAccent(accent: Color, amount: Float = 0.20f): Color = Color(
    red = (accent.red + (1f - accent.red) * amount).coerceIn(0f, 1f),
    green = (accent.green + (1f - accent.green) * amount).coerceIn(0f, 1f),
    blue = (accent.blue + (1f - accent.blue) * amount).coerceIn(0f, 1f),
    alpha = accent.alpha
)

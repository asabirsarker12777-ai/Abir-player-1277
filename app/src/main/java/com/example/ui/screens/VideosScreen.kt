package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.local.PlaybackProgressEntity
import com.example.data.mediastore.VideoThumbnailKey
import com.example.model.SortField
import com.example.model.VideoFolderSummary
import com.example.model.VideoItem
import com.example.ui.components.AbirIcons
import com.example.ui.components.ConfirmDeleteGlassDialog
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.FrostedCircleIconButton
import com.example.ui.components.GlassMenuOption
import com.example.ui.components.LiquidGlassActionDialog
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSegmentedBar
import com.example.ui.components.MediaPermissionCard
import com.example.ui.components.MultiSelectGlassBar
import com.example.ui.components.SortSelectorBar
import com.example.ui.components.performTapVibration
import com.example.ui.components.rememberBoundaryGridVibrationState
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration
import com.example.ui.util.formatResolutionBadge

private enum class VideoSubTab(val label: String) {
    ALL("All Videos"),
    FOLDERS("Folders")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideosScreen(
    videos: List<VideoItem>,
    folders: List<VideoFolderSummary>,
    recentVideos: List<PlaybackProgressEntity> = emptyList(),
    hasVideoPermission: Boolean,
    isScanning: Boolean,
    sortField: SortField,
    sortAscending: Boolean,
    onChangeSort: (SortField, Boolean) -> Unit,
    onRequestVideoPermission: () -> Unit,
    onRefreshVideos: () -> Unit,
    onPickSafVideo: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    onResumeRecentVideo: (PlaybackProgressEntity) -> Unit = {},
    onShareVideo: (VideoItem) -> Unit,
    onHideVideoToPrivate: (VideoItem) -> Unit,
    onHideVideosToPrivate: (List<VideoItem>) -> Unit,
    onDeleteVideos: (List<VideoItem>) -> Unit,
    onExtractAudio: (VideoItem) -> Unit,
    contentBottomPadding: Dp
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var selectedTab by remember { mutableStateOf(VideoSubTab.ALL) }
    var selectedFolder by remember { mutableStateOf<VideoFolderSummary?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var isGridView by remember { mutableStateOf(true) }

    var menuVideo by remember { mutableStateOf<VideoItem?>(null) }
    var pendingDeleteVideos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isMultiSelectMode by remember { mutableStateOf(false) }
    var selectedVideoUris by remember { mutableStateOf<Set<String>>(emptySet()) }

    val visibleVideos = remember(videos, selectedFolder, searchQuery) {
        val base = if (selectedFolder != null) {
            videos.filter { it.bucketId == selectedFolder!!.bucketId }
        } else videos
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base else base.filter {
            it.title.lowercase().contains(q) || it.folderName.lowercase().contains(q)
        }
    }

    fun exitMultiSelect() {
        isMultiSelectMode = false
        selectedVideoUris = emptySet()
    }

    fun toggleVideoSelection(uri: String) {
        performTapVibration(context, haptics)
        selectedVideoUris = if (selectedVideoUris.contains(uri)) {
            selectedVideoUris - uri
        } else {
            selectedVideoUris + uri
        }
    }

    BackHandler(enabled = isMultiSelectMode || selectedFolder != null) {
        when {
            isMultiSelectMode -> exitMultiSelect()
            else -> selectedFolder = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Lyrically Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (selectedFolder != null) {
                    FrostedCircleIconButton(
                        icon = AbirIcons.ArrowBack,
                        contentDescription = "Back",
                        onClick = {
                            exitMultiSelect()
                            selectedFolder = null
                        }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column {
                    Text(
                        text = selectedFolder?.name ?: "Videos",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${visibleVideos.size} videos • ${folders.size} folders",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedTab == VideoSubTab.ALL || selectedFolder != null) {
                    FrostedCircleIconButton(
                        icon = if (isGridView) AbirIcons.ListView else AbirIcons.GridView,
                        contentDescription = if (isGridView) "List View" else "Grid View",
                        onClick = { isGridView = !isGridView },
                        modifier = Modifier.testTag("video_grid_toggle")
                    )
                }
                if ((selectedTab == VideoSubTab.ALL || selectedFolder != null) && visibleVideos.isNotEmpty()) {
                    FrostedCircleIconButton(
                        icon = if (isMultiSelectMode) AbirIcons.Close else AbirIcons.SelectAll,
                        contentDescription = if (isMultiSelectMode) "Exit Multi-Select" else "Select Multiple",
                        tint = if (isMultiSelectMode) palette.accent else palette.textPrimary,
                        onClick = {
                            if (isMultiSelectMode) exitMultiSelect() else isMultiSelectMode = true
                        },
                        modifier = Modifier.testTag("video_multi_select_toggle")
                    )
                }
                FrostedCircleIconButton(
                    icon = AbirIcons.FolderOpen,
                    contentDescription = "Open Video File",
                    onClick = onPickSafVideo,
                    modifier = Modifier.testTag("video_pick_saf_button")
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (palette.isDark) Color(0x9914141C) else Color(0xE0FFFFFF))
                        .border(0.9.dp, if (palette.isDark) palette.glassHighlight else palette.glassBorder, CircleShape)
                        .clickable {
                            performTapVibration(context, haptics)
                            if (hasVideoPermission) onRefreshVideos() else onRequestVideoPermission()
                        }
                        .testTag("video_rescan_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = palette.accent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = AbirIcons.Refresh,
                            contentDescription = "Scan Videos",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }

        if (isMultiSelectMode) {
            val allVisibleUris = remember(visibleVideos) { visibleVideos.map { it.uri } }
            val selectedVideos = remember(selectedVideoUris, visibleVideos) {
                visibleVideos.filter { selectedVideoUris.contains(it.uri) }
            }
            MultiSelectGlassBar(
                selectedCount = selectedVideoUris.size,
                allSelected = allVisibleUris.isNotEmpty() && selectedVideoUris.containsAll(allVisibleUris),
                onToggleSelectAll = {
                    selectedVideoUris = if (selectedVideoUris.containsAll(allVisibleUris)) {
                        emptySet()
                    } else {
                        allVisibleUris.toSet()
                    }
                },
                onClose = ::exitMultiSelect,
                secondaryActionLabel = "Private",
                secondaryActionIcon = AbirIcons.Lock,
                onSecondaryAction = {
                    onHideVideosToPrivate(selectedVideos)
                    exitMultiSelect()
                },
                onDeleteSelected = {
                    pendingDeleteVideos = selectedVideos
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (selectedFolder == null) {
            LiquidGlassSegmentedBar(
                options = VideoSubTab.entries,
                selectedOption = selectedTab,
                labelFor = { it.label },
                onSelectOption = { tab ->
                    exitMultiSelect()
                    selectedTab = tab
                },
                testTagFor = { "video_tab_${it.name.lowercase()}" },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (selectedTab == VideoSubTab.ALL || selectedFolder != null) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        "Search videos...",
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary
                    )
                },
                leadingIcon = { Icon(AbirIcons.Search, contentDescription = null, tint = palette.textSecondary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(48.dp)) {
                            Icon(AbirIcons.Close, contentDescription = "Clear", tint = palette.textSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = palette.accent,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.glassBorder,
                    focusedContainerColor = palette.glassSurface,
                    unfocusedContainerColor = palette.glassSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            SortSelectorBar(
                selectedField = sortField,
                ascending = sortAscending,
                onSelectSort = onChangeSort
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        val pullState = rememberPullToRefreshState()

        PullToRefreshBox(
            isRefreshing = isScanning,
            onRefresh = { if (hasVideoPermission) onRefreshVideos() else onRequestVideoPermission() },
            state = pullState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = isScanning,
                    containerColor = palette.glassSurfaceElevated,
                    color = palette.accent,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            },
            modifier = Modifier.fillMaxSize()
        ) {
            val viewModeKey = when {
                selectedFolder != null -> "folder_${selectedFolder!!.bucketId}"
                selectedTab == VideoSubTab.FOLDERS -> "folders"
                else -> "all_videos"
            }

            AnimatedContent(
                targetState = viewModeKey,
                transitionSpec = {
                    fadeIn(tween(110)) togetherWith fadeOut(tween(80))
                },
                label = "videoContentFade"
            ) { mode ->
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWide = maxWidth >= 600.dp

                    if (mode == "folders") {
                        val (gridState, boundaryNestedScroll) = rememberBoundaryGridVibrationState()
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(if (isWide) 3 else 2),
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(boundaryNestedScroll),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 6.dp,
                                bottom = contentBottomPadding
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!hasVideoPermission && videos.isEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    MediaPermissionCard(
                                        title = "Local Videos",
                                        onGrantPermission = onRequestVideoPermission,
                                        onPickWithSaf = onPickSafVideo
                                    )
                                }
                            }
                            if (folders.isEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    EmptyStateGlassCard(
                                        icon = AbirIcons.Folder,
                                        title = "No Folders",
                                        actionLabel = "Pick Video",
                                        onAction = onPickSafVideo
                                    )
                                }
                            } else {
                                items(folders, key = { it.bucketId }, contentType = { "video_folder" }) { folder ->
                                    LiquidGlassCard(
                                        cornerRadius = 18.dp,
                                        onClick = { selectedFolder = folder }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(palette.accentContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = AbirIcons.Folder,
                                                    contentDescription = folder.name,
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = folder.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${folder.videoCount} videos",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val (gridState, boundaryNestedScroll) = rememberBoundaryGridVibrationState()
                        val colCount = if (!isGridView) 1 else if (isWide) 3 else 2
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(colCount),
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(boundaryNestedScroll),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 6.dp,
                                bottom = contentBottomPadding
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!hasVideoPermission && videos.isEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    MediaPermissionCard(
                                        title = "Local Videos",
                                        onGrantPermission = onRequestVideoPermission,
                                        onPickWithSaf = onPickSafVideo
                                    )
                                }
                            }

                            if (recentVideos.isNotEmpty() && selectedFolder == null && searchQuery.isBlank() && !isMultiSelectMode) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "videos_recent_strip") {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Recently Played",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.textPrimary
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            items(recentVideos.take(8), key = { "vid_rec_${it.mediaUri}" }) { progress ->
                                                val ratio = if (progress.durationMs > 0L) {
                                                    (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
                                                } else 0f
                                                LiquidGlassCard(
                                                    modifier = Modifier.width(190.dp),
                                                    cornerRadius = 16.dp,
                                                    onClick = { onResumeRecentVideo(progress) }
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp)) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(
                                                                imageVector = AbirIcons.PlayArrow,
                                                                contentDescription = null,
                                                                tint = palette.secondaryAccent,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text(
                                                                text = progress.title,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontWeight = FontWeight.Bold,
                                                                color = palette.textPrimary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                        LinearProgressIndicator(
                                                            progress = { ratio },
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(2.5.dp)
                                                                .clip(RoundedCornerShape(2.dp)),
                                                            color = palette.accent,
                                                            trackColor = palette.divider
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (visibleVideos.isEmpty() && hasVideoPermission) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    EmptyStateGlassCard(
                                        icon = AbirIcons.VideoLibrary,
                                        title = "No Videos Found",
                                        actionLabel = "Open Video",
                                        onAction = onPickSafVideo
                                    )
                                }
                            } else {
                                items(visibleVideos, key = { it.uri }, contentType = { "video_card" }) { video ->
                                    if (isGridView) {
                                        VideoItemCard(
                                            video = video,
                                            isMultiSelectMode = isMultiSelectMode,
                                            isSelected = selectedVideoUris.contains(video.uri),
                                            onClick = {
                                                if (isMultiSelectMode) toggleVideoSelection(video.uri)
                                                else onOpenVideo(video)
                                            },
                                            onOpenMenu = {
                                                if (isMultiSelectMode) toggleVideoSelection(video.uri)
                                                else menuVideo = video
                                            }
                                        )
                                    } else {
                                        VideoListRow(
                                            video = video,
                                            isMultiSelectMode = isMultiSelectMode,
                                            isSelected = selectedVideoUris.contains(video.uri),
                                            onClick = {
                                                if (isMultiSelectMode) toggleVideoSelection(video.uri)
                                                else onOpenVideo(video)
                                            },
                                            onOpenMenu = {
                                                if (isMultiSelectMode) toggleVideoSelection(video.uri)
                                                else menuVideo = video
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    menuVideo?.let { video ->
        LiquidGlassActionDialog(
            title = video.title,
            subtitle = "${video.folderName} • ${formatDuration(video.durationMs)}",
            headerIcon = AbirIcons.VideoLibrary,
            options = listOf(
                GlassMenuOption(
                    label = "Play Video",
                    icon = AbirIcons.PlayArrow,
                    onClick = { onOpenVideo(video) }
                ),
                GlassMenuOption(
                    label = "Extract Audio (M4A/WAV)",
                    icon = AbirIcons.GraphicEq,
                    onClick = { onExtractAudio(video) }
                ),
                GlassMenuOption(
                    label = "Select Multiple",
                    subtitle = "Batch hide or delete multiple videos",
                    icon = AbirIcons.SelectAll,
                    onClick = {
                        isMultiSelectMode = true
                        selectedVideoUris = setOf(video.uri)
                    }
                ),
                GlassMenuOption(
                    label = "Share",
                    icon = AbirIcons.Share,
                    onClick = { onShareVideo(video) }
                ),
                GlassMenuOption(
                    label = "Hide to Private Folder",
                    icon = AbirIcons.Lock,
                    onClick = { onHideVideoToPrivate(video) }
                ),
                GlassMenuOption(
                    label = "Delete from Device",
                    icon = AbirIcons.DeleteOutline,
                    isDestructive = true,
                    onClick = { pendingDeleteVideos = listOf(video) }
                )
            ),
            onDismiss = { menuVideo = null }
        )
    }

    if (pendingDeleteVideos.isNotEmpty()) {
        val count = pendingDeleteVideos.size
        ConfirmDeleteGlassDialog(
            title = if (count == 1) "Delete Video" else "Delete $count Videos",
            message = if (count == 1) {
                "Delete \"${pendingDeleteVideos.first().title}\" from your device?"
            } else {
                "Delete $count selected videos from your device?"
            },
            onConfirm = {
                onDeleteVideos(pendingDeleteVideos)
                pendingDeleteVideos = emptyList()
                exitMultiSelect()
            },
            onDismiss = { pendingDeleteVideos = emptyList() }
        )
    }
}

@Composable
private fun VideoItemCard(
    video: VideoItem,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val resumeRatio = remember(video.durationMs, video.resumePositionMs) {
        if (video.durationMs > 0L && video.resumePositionMs > 0L) {
            (video.resumePositionMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
    }
    val durationLabel = remember(video.durationMs) {
        if (video.durationMs > 0L) formatDuration(video.durationMs) else ""
    }

    LiquidGlassCard(
        cornerRadius = 22.dp,
        highlighted = isSelected,
        onClick = onClick,
        onLongClick = onOpenMenu
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color(0xFF0A0A0C))
            ) {
                val thumbRequest = remember(video.uri, video.id) {
                    ImageRequest.Builder(context)
                        .data(VideoThumbnailKey(video.uri, video.id))
                        .size(480, 270)
                        .allowRgb565(true)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = thumbRequest,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Lyrically soft bottom scrim
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )

                // Frosted circular play badge
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.56f))
                        .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AbirIcons.PlayArrow,
                        contentDescription = "Play Video",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                if (isMultiSelectMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.68f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) AbirIcons.CheckCircle else AbirIcons.RadioButtonUnchecked,
                            contentDescription = if (isSelected) "Selected" else "Not selected",
                            tint = if (isSelected) palette.accent else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                val resolutionBadge = remember(video.width, video.height) {
                    formatResolutionBadge(video.width, video.height)
                }
                if (resolutionBadge != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = resolutionBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (durationLabel.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.74f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = durationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (resumeRatio > 0f) {
                    LinearProgressIndicator(
                        progress = { resumeRatio },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp),
                        color = palette.accent,
                        trackColor = Color.White.copy(alpha = 0.16f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = video.folderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isMultiSelectMode) {
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = AbirIcons.MoreVert,
                            contentDescription = "More Options",
                            tint = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoListRow(
    video: VideoItem,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val resumeRatio = remember(video.durationMs, video.resumePositionMs) {
        if (video.durationMs > 0L && video.resumePositionMs > 0L) {
            (video.resumePositionMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
    }
    val durationLabel = remember(video.durationMs) {
        if (video.durationMs > 0L) formatDuration(video.durationMs) else ""
    }
    val resolutionBadge = remember(video.width, video.height) {
        formatResolutionBadge(video.width, video.height)
    }

    LiquidGlassCard(
        cornerRadius = 18.dp,
        highlighted = isSelected,
        onClick = onClick,
        onLongClick = onOpenMenu
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelectMode) {
                Icon(
                    imageVector = if (isSelected) AbirIcons.CheckCircle else AbirIcons.RadioButtonUnchecked,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Box(
                modifier = Modifier
                    .width(114.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.secondaryBackground)
            ) {
                val thumbRequest = remember(video.uri, video.id) {
                    ImageRequest.Builder(context)
                        .data(VideoThumbnailKey(video.uri, video.id))
                        .size(240, 140)
                        .allowRgb565(true)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = thumbRequest,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (durationLabel.isNotEmpty()) {
                    Text(
                        text = durationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
                if (resumeRatio > 0f) {
                    LinearProgressIndicator(
                        progress = { resumeRatio },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = palette.accent,
                        trackColor = Color.White.copy(alpha = 0.16f)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = video.folderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (resolutionBadge != null) {
                        Text(
                            text = resolutionBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.secondaryAccent
                        )
                    }
                }
            }
            if (!isMultiSelectMode) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = AbirIcons.MoreVert,
                        contentDescription = "More Options",
                        tint = palette.textSecondary
                    )
                }
            }
        }
    }
}


package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.mediastore.VideoThumbnailKey
import com.example.model.SortField
import com.example.model.VideoFolderSummary
import com.example.model.VideoItem
import com.example.ui.components.AbirIcons
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.MediaPermissionCard
import com.example.ui.components.SortSelectorBar
import com.example.ui.components.rememberBoundaryGridVibrationState
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.theme.AbirOptionColors
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration

private enum class VideoSubTab(val label: String) {
    ALL("All Videos"),
    FOLDERS("Folders")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideosScreen(
    videos: List<VideoItem>,
    folders: List<VideoFolderSummary>,
    hasVideoPermission: Boolean,
    isScanning: Boolean,
    sortField: SortField,
    sortAscending: Boolean,
    onChangeSort: (SortField, Boolean) -> Unit,
    onRequestVideoPermission: () -> Unit,
    onRefreshVideos: () -> Unit,
    onPickSafVideo: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    onShareVideo: (VideoItem) -> Unit,
    onHideVideoToPrivate: (VideoItem) -> Unit,
    onExtractAudio: (VideoItem) -> Unit,
    contentBottomPadding: Dp
) {
    val palette = LocalAbirPalette.current
    var selectedTab by remember { mutableStateOf(VideoSubTab.ALL) }
    var selectedFolder by remember { mutableStateOf<VideoFolderSummary?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = selectedFolder != null) {
        selectedFolder = null
    }

    val visibleVideos = remember(videos, selectedFolder, searchQuery) {
        val base = if (selectedFolder != null) {
            videos.filter { it.bucketId == selectedFolder!!.bucketId }
        } else videos
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base else base.filter {
            it.title.lowercase().contains(q) || it.folderName.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Header (bold title only)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (selectedFolder != null) {
                    IconButton(onClick = { selectedFolder = null }) {
                        Icon(
                            imageVector = AbirIcons.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.accent
                        )
                    }
                }
                Text(
                    text = selectedFolder?.name ?: "Videos",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onPickSafVideo,
                    modifier = Modifier.testTag("video_pick_saf_button")
                ) {
                    Icon(
                        imageVector = AbirIcons.FolderOpen,
                        contentDescription = "Open Video File",
                        tint = palette.accent
                    )
                }
                IconButton(
                    onClick = { if (hasVideoPermission) onRefreshVideos() else onRequestVideoPermission() },
                    modifier = Modifier.testTag("video_rescan_button")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = palette.accent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = AbirIcons.Refresh,
                            contentDescription = "Scan Videos",
                            tint = palette.accent
                        )
                    }
                }
            }
        }

        if (selectedFolder == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VideoSubTab.entries.forEach { tab ->
                    LiquidGlassChip(
                        label = tab.label,
                        selected = tab == selectedTab,
                        onClick = { selectedTab = tab },
                        modifier = Modifier.testTag("video_tab_${tab.name.lowercase()}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (selectedTab == VideoSubTab.ALL || selectedFolder != null) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search videos", fontWeight = FontWeight.Bold) },
                leadingIcon = { Icon(AbirIcons.Search, contentDescription = null, tint = palette.accent) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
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
        val folderTint = palette.optionTint(AbirOptionColors.VideoFileAmber, AbirOptionColors.VideoFileCoral)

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
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 600.dp

                if (selectedTab == VideoSubTab.FOLDERS && selectedFolder == null) {
                    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(boundaryNestedScroll),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = contentBottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!hasVideoPermission && videos.isEmpty()) {
                            item {
                                MediaPermissionCard(
                                    title = "Local Videos",
                                    onGrantPermission = onRequestVideoPermission,
                                    onPickWithSaf = onPickSafVideo
                                )
                            }
                        }
                        if (folders.isEmpty()) {
                            item {
                                EmptyStateGlassCard(
                                    icon = AbirIcons.Folder,
                                    title = "No Folders",
                                    actionLabel = "Pick Video",
                                    onAction = onPickSafVideo
                                )
                            }
                        } else {
                            items(folders, key = { it.bucketId }) { folder ->
                                LiquidGlassCard(
                                    cornerRadius = 20.dp,
                                    gradientColors = folderTint.gradientColors,
                                    borderAccentColor = folderTint.accent,
                                    onClick = { selectedFolder = folder }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(AbirOptionColors.VideoFileAmber, AbirOptionColors.VideoFileCoral)
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = AbirIcons.Folder,
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${folder.videoCount}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = folderTint.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val (gridState, boundaryNestedScroll) = rememberBoundaryGridVibrationState()
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(if (isWide) 2 else 1),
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
                            items(visibleVideos, key = { it.uri }) { video ->
                                VideoItemCard(
                                    video = video,
                                    onClick = { onOpenVideo(video) },
                                    onShare = { onShareVideo(video) },
                                    onHideToPrivate = { onHideVideoToPrivate(video) },
                                    onExtractAudio = { onExtractAudio(video) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoItemCard(
    video: VideoItem,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onHideToPrivate: () -> Unit,
    onExtractAudio: () -> Unit
) {
    val palette = LocalAbirPalette.current
    var menuExpanded by remember { mutableStateOf(false) }
    val resumeRatio = if (video.durationMs > 0L && video.resumePositionMs > 0L) {
        (video.resumePositionMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val videoTint = palette.optionTint(AbirOptionColors.VideoBlue, AbirOptionColors.VideoCyan)
    LiquidGlassCard(
        cornerRadius = 22.dp,
        gradientColors = videoTint.gradientColors,
        borderAccentColor = videoTint.accent,
        onClick = onClick
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color(0xFF0A0A0C))
            ) {
                AsyncImage(
                    model = VideoThumbnailKey(video.uri, video.id),
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AbirIcons.PlayArrow,
                        contentDescription = "Play Video",
                        tint = palette.accent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                if (video.height > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${video.height}p",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (video.durationMs > 0L) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.76f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = formatDuration(video.durationMs),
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
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = AbirIcons.MoreVert,
                            contentDescription = "More Options",
                            tint = palette.textSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Extract Audio (M4A/WAV)", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(AbirIcons.GraphicEq, contentDescription = null, tint = palette.accent) },
                            onClick = {
                                menuExpanded = false
                                onExtractAudio()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(AbirIcons.Share, contentDescription = null, tint = palette.accent) },
                            onClick = {
                                menuExpanded = false
                                onShare()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Hide to Private", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(AbirIcons.Lock, contentDescription = null, tint = palette.accent) },
                            onClick = {
                                menuExpanded = false
                                onHideToPrivate()
                            }
                        )
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.data.local.NetworkStreamEntity
import com.example.data.local.PlaybackProgressEntity
import com.example.data.local.StreamPlaylistItemEntity
import com.example.data.local.StreamPlaylistWithItems
import com.example.data.mediastore.VideoThumbnailKey
import com.example.model.AudioTrack
import com.example.model.PlaybackEngine
import com.example.model.StreamProtocol
import com.example.model.VideoItem
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.CompactGlassSearchBar
import com.example.ui.components.ConfirmDeleteGlassDialog
import com.example.ui.components.EditNetworkStreamDialog
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.EnableNativeDialogBlur
import com.example.ui.components.FrostedCircleIconButton
import com.example.ui.components.GlassMenuOption
import com.example.ui.components.LiquidGlassActionDialog
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MainTab
import com.example.ui.components.performMenuVibration
import com.example.ui.components.performTapVibration
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.components.rememberReduceMotionEnabled
import com.example.ui.components.springPressScale
import com.example.ui.components.tvFocusOutline
import com.example.ui.motion.aumsSpringPress
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration
import com.example.ui.util.formatResolutionBadge
import java.util.Calendar
import kotlinx.coroutines.launch

private sealed interface HomeMenuTarget {
    data class RecentVideo(val progress: PlaybackProgressEntity) : HomeMenuTarget
    data class FavoriteTrack(val track: AudioTrack, val index: Int) : HomeMenuTarget
    data class RecentStream(val stream: NetworkStreamEntity) : HomeMenuTarget
}

private sealed interface RecentlyAddedEntry {
    val key: String
    val title: String
    val subtitle: String
    val durationMs: Long
    val dateAddedSec: Long
    val badge: String

    data class Audio(val track: AudioTrack) : RecentlyAddedEntry {
        override val key: String = "aud_${track.uri}"
        override val title: String = track.title
        override val subtitle: String = track.artist
        override val durationMs: Long = track.durationMs
        override val dateAddedSec: Long = track.dateAddedSec
        override val badge: String = track.formatBadge.ifBlank { "AUDIO" }
    }

    data class Video(val video: VideoItem) : RecentlyAddedEntry {
        override val key: String = "vid_${video.uri}"
        override val title: String = video.title
        override val subtitle: String = video.folderName
        override val durationMs: Long = video.durationMs
        override val dateAddedSec: Long = video.dateAddedSec
        override val badge: String = formatResolutionBadge(video.width, video.height)?.takeIf { it.isNotBlank() } ?: "VIDEO"
    }
}

private data class HomeShortcutItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val useSecondaryAccent: Boolean,
    val testTag: String? = null,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    musicCount: Int,
    videoCount: Int,
    streamCount: Int,
    activeDownloadCount: Int = 0,
    recentAudioArtworkUri: String? = null,
    recentAudioTitle: String? = null,
    isTabVisible: Boolean = true,
    isRefreshing: Boolean,
    recentVideos: List<PlaybackProgressEntity>,
    favoriteTracks: List<AudioTrack>,
    recentStreams: List<NetworkStreamEntity>,
    allTracks: List<AudioTrack> = emptyList(),
    allVideos: List<VideoItem> = emptyList(),
    recentAudioTracks: List<AudioTrack> = emptyList(),
    savedStreams: List<NetworkStreamEntity> = emptyList(),
    streamPlaylists: List<StreamPlaylistWithItems> = emptyList(),
    xtreamServerCount: Int = 0,
    onNavigateNetworkSection: (Int) -> Unit = {},
    onPlayTrack: (AudioTrack) -> Unit = {},
    onPlayVideo: (VideoItem) -> Unit = {},
    onPlayPlaylistChannel: (StreamPlaylistItemEntity) -> Unit = {},
    onToggleDarkWhite: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenRunningDownloads: () -> Unit = {},
    onOpenVideoToAudio: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    onRefresh: () -> Unit,
    onPickAudioSaf: () -> Unit,
    onPickVideoSaf: () -> Unit,
    onResumeVideo: (PlaybackProgressEntity) -> Unit,
    onPlayFavorite: (List<AudioTrack>, Int) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onShareTrack: (AudioTrack) -> Unit,
    onPlayStream: (NetworkStreamEntity) -> Unit,
    onShareStream: (NetworkStreamEntity) -> Unit,
    onEditStream: (id: Long, name: String, url: String, engine: PlaybackEngine) -> String?,
    onDeleteStream: (Long) -> Unit,
    contentBottomPadding: Dp
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotionEnabled()
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
    val pullState = rememberPullToRefreshState()

    var showSearchDialog by remember { mutableStateOf(false) }
    var activeMenuTarget by remember { mutableStateOf<HomeMenuTarget?>(null) }
    var editingStream by remember { mutableStateOf<NetworkStreamEntity?>(null) }
    var deletingStream by remember { mutableStateOf<NetworkStreamEntity?>(null) }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Late Night Session"
        }
    }

    val recentlyAddedMedia = remember(allTracks, allVideos) {
        val audioEntries = allTracks.map { RecentlyAddedEntry.Audio(it) }
        val videoEntries = allVideos.map { RecentlyAddedEntry.Video(it) }
        (audioEntries + videoEntries)
            .sortedByDescending { it.dateAddedSec }
            .take(12)
    }

    val videoUriMap = remember(allVideos) { allVideos.associateBy { it.uri } }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                containerColor = palette.glassSurfaceElevated,
                color = palette.accent,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize()
                .background(Color.Transparent)
                .nestedScroll(boundaryNestedScroll),
            contentPadding = PaddingValues(bottom = contentBottomPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Dashboard Header & Personalized Greeting + Unified Search Bar
            item(key = "home_dashboard_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .tvFocusOutline(cornerRadius = 20.dp)
                                    .clip(CircleShape)
                                    .background(palette.glassSurface)
                                    .border(1.dp, palette.divider, CircleShape)
                                    .clickable {
                                        performTapVibration(context, haptics)
                                        onNavigateTab(MainTab.MUSIC)
                                    }
                                    .testTag("home_app_logo"),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_abir_app_logo),
                                    contentDescription = "ABIR PLAYER",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = greeting,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.secondaryAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "ABIR PLAYER",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
                                    fontWeight = FontWeight.Black,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box {
                                FrostedCircleIconButton(
                                    icon = AbirIcons.Download,
                                    contentDescription = "Downloads",
                                    onClick = onOpenDownloads,
                                    modifier = Modifier.testTag("home_open_downloads")
                                )
                                if (activeDownloadCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-1).dp, y = 1.dp)
                                            .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent)
                                            .clickable {
                                                performTapVibration(context, haptics)
                                                onOpenRunningDownloads()
                                            }
                                            .padding(horizontal = 4.dp)
                                            .testTag("home_downloads_badge"),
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
                            FrostedCircleIconButton(
                                icon = if (palette.isDark) AbirIcons.LightMode else AbirIcons.DarkMode,
                                contentDescription = "Switch Theme",
                                onClick = onToggleDarkWhite,
                                modifier = Modifier.testTag("home_theme_toggle")
                            )
                            FrostedCircleIconButton(
                                icon = AbirIcons.Settings,
                                contentDescription = "Settings",
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("home_settings_button")
                            )
                        }
                    }

                    // Unified Search Trigger Bar (compact 48.dp pill)
                    val searchShape = remember { RoundedCornerShape(16.dp) }
                    val searchInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            performTapVibration(context, haptics)
                            showSearchDialog = true
                        },
                        interactionSource = searchInteraction,
                        shape = searchShape,
                        color = palette.glassSurface,
                        border = BorderStroke(1.dp, palette.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusOutline(cornerRadius = 16.dp)
                            .testTag("home_search_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AbirIcons.Search,
                                contentDescription = "Search media",
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Search songs, videos & streams...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${musicCount + videoCount + streamCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textSecondary
                            )
                        }
                    }

                    // Now Playing / Resume Spotlight Banner (subtle UI 2.0 dark slate card)
                    if (!recentAudioTitle.isNullOrBlank()) {
                        LiquidGlassCard(
                            cornerRadius = 20.dp,
                            highlighted = true,
                            onClick = {
                                val topRecent = recentAudioTracks.firstOrNull()
                                if (topRecent != null) {
                                    onPlayAudioSafely(recentAudioTracks, topRecent, onPlayFavorite, onPlayTrack)
                                } else {
                                    onNavigateTab(MainTab.MUSIC)
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtworkThumbnail(
                                    artworkUri = recentAudioArtworkUri,
                                    contentDescription = recentAudioTitle,
                                    modifier = Modifier.size(56.dp),
                                    cornerRadius = 14.dp
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "RECENTLY PLAYED AUDIO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.secondaryAccent
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = recentAudioTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$musicCount tracks • $videoCount videos ready",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AbirIcons.PlayArrow,
                                        contentDescription = "Play",
                                        tint = palette.onAccent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Quick Access Grid (Music, Video, Network, IPTV/M3U, Xtreme Server, Open File)
            item(key = "home_quick_access_grid") {
                val shortcuts = remember(
                    musicCount,
                    videoCount,
                    streamCount,
                    streamPlaylists.size,
                    xtreamServerCount
                ) {
                    listOf(
                        HomeShortcutItem(
                            title = "Music Library",
                            subtitle = "$musicCount songs",
                            icon = AbirIcons.MusicNote,
                            useSecondaryAccent = false,
                            testTag = "home_shortcut_music",
                            onClick = { onNavigateTab(MainTab.MUSIC) }
                        ),
                        HomeShortcutItem(
                            title = "Video Library",
                            subtitle = "$videoCount videos",
                            icon = AbirIcons.VideoLibrary,
                            useSecondaryAccent = true,
                            testTag = "home_shortcut_videos",
                            onClick = { onNavigateTab(MainTab.VIDEOS) }
                        ),
                        HomeShortcutItem(
                            title = "Network Stream",
                            subtitle = "$streamCount saved",
                            icon = AbirIcons.Language,
                            useSecondaryAccent = false,
                            testTag = "home_shortcut_network",
                            onClick = { onNavigateNetworkSection(0) }
                        ),
                        HomeShortcutItem(
                            title = "IPTV & M3U",
                            subtitle = "${streamPlaylists.size} playlists",
                            icon = AbirIcons.Tv,
                            useSecondaryAccent = true,
                            testTag = "home_shortcut_iptv",
                            onClick = { onNavigateNetworkSection(1) }
                        ),
                        HomeShortcutItem(
                            title = "Xtreme Server",
                            subtitle = "$xtreamServerCount servers",
                            icon = AbirIcons.Radio,
                            useSecondaryAccent = false,
                            testTag = "home_shortcut_xtreme",
                            onClick = { onNavigateNetworkSection(2) }
                        ),
                        HomeShortcutItem(
                            title = "Open File",
                            subtitle = "Audio & Video",
                            icon = AbirIcons.FolderOpen,
                            useSecondaryAccent = true,
                            testTag = "home_open_video_saf",
                            onClick = onPickVideoSaf
                        )
                    )
                }

                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    HomeSectionHeader(
                        title = "Quick Access",
                        subtitle = "Libraries & streaming hubs"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = when {
                            maxWidth >= 780.dp -> 3
                            else -> 2
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            shortcuts.chunked(columns).forEach { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        QuickAccessShortcutCard(
                                            item = item,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                    repeat(columns - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Quick Tools Strip
            item(key = "home_quick_tools") {
                Column {
                    HomeSectionHeader(
                        title = "Quick Tools",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "quick_audio") {
                            QuickPillChip(
                                icon = AbirIcons.AudioFile,
                                label = "Open Audio",
                                onClick = onPickAudioSaf,
                                modifier = Modifier.testTag("home_open_audio_saf")
                            )
                        }
                        item(key = "quick_v2a") {
                            QuickPillChip(
                                icon = AbirIcons.GraphicEq,
                                label = "Video to Audio",
                                onClick = onOpenVideoToAudio,
                                modifier = Modifier.testTag("home_open_video_to_audio")
                            )
                        }
                        item(key = "quick_output") {
                            QuickPillChip(
                                icon = AbirIcons.Headphones,
                                label = "Audio Output",
                                onClick = onOpenAudioOutput,
                                modifier = Modifier.testTag("home_open_audio_output")
                            )
                        }
                        item(key = "quick_timer") {
                            QuickPillChip(
                                icon = AbirIcons.Timer,
                                label = "Sleep Timer",
                                onClick = onOpenSleepTimer,
                                modifier = Modifier.testTag("home_open_sleep_timer")
                            )
                        }
                    }
                }
            }

            // 4. Continue Watching (Videos with progress)
            if (recentVideos.isNotEmpty()) {
                item(key = "continue_watching_section") {
                    Column {
                        HomeSectionHeader(
                            title = "Continue Watching",
                            actionLabel = "Videos",
                            onAction = { onNavigateTab(MainTab.VIDEOS) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(recentVideos, key = { it.mediaUri }, contentType = { "recent_video" }) { progress ->
                                val ratio = remember(progress.positionMs, progress.durationMs) {
                                    if (progress.durationMs > 0L) {
                                        (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
                                    } else 0f
                                }
                                val matchedVideo = videoUriMap[progress.mediaUri]
                                val cardInteraction = remember { MutableInteractionSource() }
                                LiquidGlassCard(
                                    modifier = Modifier
                                        .width(236.dp)
                                        .aumsSpringPress(cardInteraction, reduceMotion, pressedScale = 0.97f),
                                    cornerRadius = 18.dp,
                                    onClick = { onResumeVideo(progress) },
                                    onLongClick = { activeMenuTarget = HomeMenuTarget.RecentVideo(progress) },
                                    interactionSource = cardInteraction
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(122.dp)
                                                .background(palette.secondaryBackground)
                                        ) {
                                            HomeVideoThumb(
                                                uri = matchedVideo?.uri ?: progress.mediaUri,
                                                title = progress.title,
                                                videoId = matchedVideo?.id
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(
                                                                Color.Transparent,
                                                                Color.Black.copy(alpha = 0.55f)
                                                            )
                                                        )
                                                    )
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.62f))
                                                    .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = AbirIcons.PlayArrow,
                                                    contentDescription = "Resume",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            if (progress.durationMs > 0L) {
                                                Text(
                                                    text = "${formatDuration(progress.positionMs)} / ${formatDuration(progress.durationMs)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(8.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color.Black.copy(alpha = 0.65f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp),
                                            color = palette.accent,
                                            trackColor = palette.divider
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = progress.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { activeMenuTarget = HomeMenuTarget.RecentVideo(progress) },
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
                    }
                }
            }

            // 5. Continue Listening / Recently Played Audio
            item(key = "continue_listening_section") {
                Column {
                    HomeSectionHeader(
                        title = "Continue Listening",
                        actionLabel = if (recentAudioTracks.isNotEmpty()) "Music" else null,
                        onAction = { onNavigateTab(MainTab.MUSIC) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (recentAudioTracks.isEmpty()) {
                        EmptyStateGlassCard(
                            icon = AbirIcons.MusicNote,
                            title = "No recently played audio yet",
                            actionLabel = "Explore Music",
                            onAction = { onNavigateTab(MainTab.MUSIC) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(
                                recentAudioTracks.take(10),
                                key = { _, t -> "recent_aud_${t.uri}" }
                            ) { index, track ->
                                val cardInteraction = remember { MutableInteractionSource() }
                                LiquidGlassCard(
                                    modifier = Modifier
                                        .width(152.dp)
                                        .aumsSpringPress(cardInteraction, reduceMotion, pressedScale = 0.97f),
                                    cornerRadius = 18.dp,
                                    onClick = { onPlayFavorite(recentAudioTracks, index) },
                                    interactionSource = cardInteraction
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            ArtworkThumbnail(
                                                artworkUri = track.artworkUri,
                                                contentDescription = track.title,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(126.dp),
                                                cornerRadius = 12.dp,
                                                decodeSizeDp = 140.dp
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(6.dp)
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.accent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = AbirIcons.PlayArrow,
                                                    contentDescription = "Play",
                                                    tint = palette.onAccent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Recently Added Media
            item(key = "recently_added_section") {
                Column {
                    HomeSectionHeader(
                        title = "Recently Added",
                        subtitle = if (recentlyAddedMedia.isNotEmpty()) "${recentlyAddedMedia.size} latest files" else null,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (recentlyAddedMedia.isEmpty()) {
                        EmptyStateGlassCard(
                            icon = AbirIcons.FolderOpen,
                            title = "No media scanned yet",
                            actionLabel = "Open File",
                            onAction = onPickVideoSaf,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(recentlyAddedMedia, key = { it.key }) { entry ->
                                val cardInteraction = remember { MutableInteractionSource() }
                                LiquidGlassCard(
                                    modifier = Modifier
                                        .width(164.dp)
                                        .aumsSpringPress(cardInteraction, reduceMotion, pressedScale = 0.97f),
                                    cornerRadius = 18.dp,
                                    onClick = {
                                        when (entry) {
                                            is RecentlyAddedEntry.Audio -> onPlayTrack(entry.track)
                                            is RecentlyAddedEntry.Video -> onPlayVideo(entry.video)
                                        }
                                    },
                                    interactionSource = cardInteraction
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(102.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.secondaryBackground)
                                        ) {
                                            when (entry) {
                                                is RecentlyAddedEntry.Audio -> ArtworkThumbnail(
                                                    artworkUri = entry.track.artworkUri,
                                                    contentDescription = entry.title,
                                                    modifier = Modifier.fillMaxSize(),
                                                    cornerRadius = 12.dp,
                                                    decodeSizeDp = 130.dp
                                                )
                                                is RecentlyAddedEntry.Video -> HomeVideoThumb(
                                                    uri = entry.video.uri,
                                                    title = entry.title,
                                                    videoId = entry.video.id
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color.Black.copy(alpha = 0.68f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = entry.badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.secondaryAccent,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                            if (entry.durationMs > 0L) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(6.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color.Black.copy(alpha = 0.68f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = formatDuration(entry.durationMs),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Quick Picks / Favorites
            item(key = "home_favorites_section") {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    HomeSectionHeader(
                        title = "Favorite Tracks",
                        actionLabel = if (favoriteTracks.isNotEmpty()) "See all" else null,
                        onAction = { onNavigateTab(MainTab.MUSIC) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (favoriteTracks.isEmpty()) {
                        EmptyStateGlassCard(
                            icon = AbirIcons.Favorite,
                            title = "No Favorites Yet",
                            actionLabel = "Browse Music",
                            onAction = { onNavigateTab(MainTab.MUSIC) }
                        )
                    } else {
                        val quickPicks = remember(favoriteTracks) { favoriteTracks.take(6) }
                        LiquidGlassCard(cornerRadius = 18.dp) {
                            Column {
                                quickPicks.forEachIndexed { idx, track ->
                                    key(track.uri) {
                                        val interactionSource = remember { MutableInteractionSource() }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .combinedClickable(
                                                    interactionSource = interactionSource,
                                                    indication = androidx.compose.material3.ripple(),
                                                    onClick = { onPlayFavorite(favoriteTracks, idx) },
                                                    onLongClick = {
                                                        performMenuVibration(context, haptics)
                                                        activeMenuTarget = HomeMenuTarget.FavoriteTrack(track, idx)
                                                    }
                                                )
                                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ArtworkThumbnail(
                                                artworkUri = track.artworkUri,
                                                contentDescription = track.title,
                                                modifier = Modifier.size(48.dp),
                                                cornerRadius = 10.dp
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = track.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${track.artist} • ${formatDuration(track.durationMs)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = { activeMenuTarget = HomeMenuTarget.FavoriteTrack(track, idx) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = AbirIcons.MoreVert,
                                                    contentDescription = "More Options",
                                                    tint = palette.textSecondary
                                                )
                                            }
                                        }
                                        if (idx < quickPicks.lastIndex) {
                                            HorizontalDivider(
                                                color = palette.divider,
                                                thickness = 0.7.dp,
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. Recent Streams
            if (recentStreams.isNotEmpty()) {
                item(key = "recent_streams_section") {
                    val topRecentStreams = remember(recentStreams) { recentStreams.take(4) }
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        HomeSectionHeader(
                            title = "Recent Streams",
                            actionLabel = "Network",
                            onAction = { onNavigateTab(MainTab.NETWORK) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            topRecentStreams.forEach { stream ->
                                key(stream.id) {
                                    val proto = remember(stream.protocol, stream.url) {
                                        runCatching { StreamProtocol.valueOf(stream.protocol) }
                                            .getOrDefault(StreamProtocol.detect(stream.url))
                                    }
                                    LiquidGlassCard(
                                        cornerRadius = 18.dp,
                                        onClick = { onPlayStream(stream) },
                                        onLongClick = { activeMenuTarget = HomeMenuTarget.RecentStream(stream) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(palette.accentContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = AbirIcons.Language,
                                                    contentDescription = null,
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stream.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = proto.badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.secondaryAccent
                                                )
                                            }
                                            IconButton(
                                                onClick = { activeMenuTarget = HomeMenuTarget.RecentStream(stream) },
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
                    }
                }
            }
        }
        }
    }

    if (showSearchDialog) {
        HomeUnifiedSearchDialog(
            tracks = allTracks,
            videos = allVideos,
            streams = (savedStreams + recentStreams).distinctBy { it.url },
            playlists = streamPlaylists,
            onPlayTrack = {
                showSearchDialog = false
                onPlayTrack(it)
            },
            onPlayVideo = {
                showSearchDialog = false
                onPlayVideo(it)
            },
            onPlayStream = {
                showSearchDialog = false
                onPlayStream(it)
            },
            onPlayChannel = {
                showSearchDialog = false
                onPlayPlaylistChannel(it)
            },
            onDismiss = { showSearchDialog = false }
        )
    }

    when (val target = activeMenuTarget) {
        is HomeMenuTarget.RecentVideo -> {
            LiquidGlassActionDialog(
                title = target.progress.title,
                subtitle = "Continue Watching",
                headerIcon = AbirIcons.VideoLibrary,
                options = listOf(
                    GlassMenuOption(
                        label = "Resume Playback",
                        icon = AbirIcons.PlayArrow,
                        onClick = { onResumeVideo(target.progress) }
                    ),
                    GlassMenuOption(
                        label = "Open Videos Library",
                        icon = AbirIcons.Folder,
                        onClick = { onNavigateTab(MainTab.VIDEOS) }
                    )
                ),
                onDismiss = { activeMenuTarget = null }
            )
        }
        is HomeMenuTarget.FavoriteTrack -> {
            LiquidGlassActionDialog(
                title = target.track.title,
                subtitle = target.track.artist,
                artworkUri = target.track.artworkUri,
                options = listOf(
                    GlassMenuOption(
                        label = "Play Track",
                        icon = AbirIcons.PlayArrow,
                        onClick = { onPlayFavorite(favoriteTracks, target.index) }
                    ),
                    GlassMenuOption(
                        label = "Remove from Favorites",
                        icon = AbirIcons.FavoriteBorder,
                        onClick = { onToggleFavorite(target.track) }
                    ),
                    GlassMenuOption(
                        label = "Share",
                        icon = AbirIcons.Share,
                        onClick = { onShareTrack(target.track) }
                    )
                ),
                onDismiss = { activeMenuTarget = null }
            )
        }
        is HomeMenuTarget.RecentStream -> {
            LiquidGlassActionDialog(
                title = target.stream.name,
                subtitle = target.stream.url,
                headerIcon = AbirIcons.Language,
                options = listOf(
                    GlassMenuOption(
                        label = "Play Stream",
                        icon = AbirIcons.PlayArrow,
                        onClick = { onPlayStream(target.stream) }
                    ),
                    GlassMenuOption(
                        label = "Edit Stream Details",
                        icon = AbirIcons.Edit,
                        onClick = { editingStream = target.stream }
                    ),
                    GlassMenuOption(
                        label = "Share Link",
                        icon = AbirIcons.Share,
                        onClick = { onShareStream(target.stream) }
                    ),
                    GlassMenuOption(
                        label = "Delete Stream",
                        icon = AbirIcons.DeleteOutline,
                        isDestructive = true,
                        onClick = { deletingStream = target.stream }
                    )
                ),
                onDismiss = { activeMenuTarget = null }
            )
        }
        null -> {}
    }

    editingStream?.let { stream ->
        EditNetworkStreamDialog(
            stream = stream,
            onSave = { name, url, engine -> onEditStream(stream.id, name, url, engine) },
            onDismiss = { editingStream = null }
        )
    }

    deletingStream?.let { stream ->
        ConfirmDeleteGlassDialog(
            title = "Delete Stream",
            message = "Remove \"${stream.name}\" from saved/recent streams?",
            onConfirm = {
                onDeleteStream(stream.id)
                deletingStream = null
            },
            onDismiss = { deletingStream = null }
        )
    }
}

private fun onPlayAudioSafely(
    recentAudioTracks: List<AudioTrack>,
    topRecent: AudioTrack,
    onPlayFavorite: (List<AudioTrack>, Int) -> Unit,
    onPlayTrack: (AudioTrack) -> Unit
) {
    val idx = recentAudioTracks.indexOfFirst { it.uri == topRecent.uri }
    if (idx >= 0) onPlayFavorite(recentAudioTracks, idx) else onPlayTrack(topRecent)
}

@Composable
private fun HomeSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = LocalAbirPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = palette.secondaryAccent,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun QuickAccessShortcutCard(
    item: HomeShortcutItem,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotionEnabled()
    val interaction = remember { MutableInteractionSource() }
    val shape = remember { RoundedCornerShape(18.dp) }

    val resolvedTint = if (item.useSecondaryAccent) palette.secondaryAccent else palette.accent
    Surface(
        onClick = {
            performTapVibration(context, haptics)
            item.onClick()
        },
        interactionSource = interaction,
        shape = shape,
        color = palette.glassSurface,
        border = BorderStroke(1.dp, palette.divider),
        modifier = modifier
            .aumsSpringPress(interaction, reduceMotion, pressedScale = 0.97f)
            .tvFocusOutline(cornerRadius = 18.dp)
            .defaultMinSize(minHeight = 92.dp)
            .let { if (item.testTag != null) it.testTag(item.testTag) else it }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(resolvedTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = resolvedTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Icon(
                    imageVector = AbirIcons.ChevronRight,
                    contentDescription = null,
                    tint = palette.textSecondary.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeVideoThumb(
    uri: String,
    title: String,
    videoId: Long? = null
) {
    val context = LocalContext.current
    val palette = LocalAbirPalette.current
    val modelData: Any? = remember(uri, videoId) {
        if (videoId != null) {
            VideoThumbnailKey(uri = uri, mediaId = videoId)
        } else {
            runCatching { Uri.parse(uri) }.getOrNull()
        }
    }
    val request = remember(modelData) {
        modelData?.let {
            ImageRequest.Builder(context)
                .data(it)
                .size(Size(360, 220))
                .allowRgb565(true)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .crossfade(false)
                .build()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.secondaryBackground),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AbirIcons.VideoLibrary,
            contentDescription = if (request == null) title else null,
            tint = palette.textSecondary.copy(alpha = 0.35f),
            modifier = Modifier.size(24.dp)
        )
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun HomeUnifiedSearchDialog(
    tracks: List<AudioTrack>,
    videos: List<VideoItem>,
    streams: List<NetworkStreamEntity>,
    playlists: List<StreamPlaylistWithItems>,
    onPlayTrack: (AudioTrack) -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onPlayStream: (NetworkStreamEntity) -> Unit,
    onPlayChannel: (StreamPlaylistItemEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()

    val matchedTracks = remember(tracks, q) {
        if (q.isEmpty()) tracks.take(5)
        else tracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }.take(10)
    }
    val matchedVideos = remember(videos, q) {
        if (q.isEmpty()) videos.take(4)
        else videos.filter {
            it.title.lowercase().contains(q) ||
                it.folderName.lowercase().contains(q)
        }.take(10)
    }
    val matchedStreams = remember(streams, q) {
        if (q.isEmpty()) streams.take(3)
        else streams.filter {
            it.name.lowercase().contains(q) || it.url.lowercase().contains(q)
        }.take(8)
    }
    val matchedChannels = remember(playlists, q) {
        val allChannels = playlists.flatMap { it.items }
        if (q.isEmpty()) emptyList()
        else allChannels.filter {
            it.name.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }.take(10)
    }

    val reduceMotion = rememberReduceMotionEnabled()
    val alphaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val scaleAnim = remember { Animatable(if (reduceMotion) 1f else 0.92f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            alphaAnim.snapTo(1f)
            scaleAnim.snapTo(1f)
        } else {
            launch { alphaAnim.animateTo(1f, tween(170, easing = FastOutSlowInEasing)) }
            launch {
                scaleAnim.animateTo(
                    1f,
                    spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium)
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableNativeDialogBlur(blurRadiusDp = 14.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (palette.isDark) 0.40f else 0.24f) * alphaAnim.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
        LiquidGlassCard(
            cornerRadius = 28.dp,
            highlighted = false,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                    alpha = alphaAnim.value
                }
                .shadow(
                    elevation = if (palette.isDark) 22.dp else 16.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.18f),
                    spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.14f)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AbirIcons.Search,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Search Library",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Close", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    }
                }

                CompactGlassSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Songs, videos, channels...",
                    inputTestTag = "home_search_input"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (matchedTracks.isNotEmpty()) {
                        Text(
                            text = "Songs (${matchedTracks.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent
                        )
                        matchedTracks.forEach { track ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPlayTrack(track) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtworkThumbnail(
                                    artworkUri = track.artworkUri,
                                    contentDescription = track.title,
                                    modifier = Modifier.size(36.dp),
                                    cornerRadius = 8.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (matchedVideos.isNotEmpty()) {
                        Text(
                            text = "Videos (${matchedVideos.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.secondaryAccent
                        )
                        matchedVideos.forEach { video ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPlayVideo(video) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AbirIcons.VideoFile,
                                    contentDescription = null,
                                    tint = palette.secondaryAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = video.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${video.folderName} • ${formatDuration(video.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (matchedStreams.isNotEmpty()) {
                        Text(
                            text = "Streams (${matchedStreams.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent
                        )
                        matchedStreams.forEach { stream ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPlayStream(stream) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Language,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stream.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (matchedChannels.isNotEmpty()) {
                        Text(
                            text = "IPTV Channels (${matchedChannels.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.secondaryAccent
                        )
                        matchedChannels.forEach { channel ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPlayChannel(channel) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Tv,
                                    contentDescription = null,
                                    tint = palette.secondaryAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = channel.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (channel.category.isNotBlank()) {
                                        Text(
                                            text = channel.category,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (matchedTracks.isEmpty() && matchedVideos.isEmpty() && matchedStreams.isEmpty() && matchedChannels.isEmpty()) {
                        Text(
                            text = "No matching media found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun QuickPillChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .tvFocusOutline(cornerRadius = 16.dp)
            .springPressScale(interactionSource, pressedScale = 0.94f)
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(palette.glassSurface)
            .border(width = 1.dp, color = palette.divider, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    performTapVibration(context, haptics)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1
            )
        }
    }
}

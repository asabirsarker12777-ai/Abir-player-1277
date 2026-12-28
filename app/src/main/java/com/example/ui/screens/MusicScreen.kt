package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.PlaylistWithTracks
import com.example.data.mediastore.upgradeLegacyArtworkUri
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.AudioTrack
import com.example.model.MusicFolderSummary
import com.example.model.SortField
import com.example.ui.components.AbirGlassDefaults
import com.example.ui.components.AbirGlassStrength
import com.example.ui.components.AbirIcons
import com.example.ui.components.abirGlass
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.CompactGlassSearchBar
import com.example.ui.components.ConfirmDeleteGlassDialog
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.FrostedCircleIconButton
import com.example.ui.components.GlassMenuOption
import com.example.ui.components.LiquidGlassActionDialog
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.MediaPermissionCard
import com.example.ui.components.MultiSelectGlassBar
import com.example.ui.components.PlaylistEditorGlassDialog
import com.example.ui.components.SortSelectorBar
import com.example.ui.components.accentGlowHalo
import com.example.ui.components.firstVisitListEntrance
import com.example.ui.components.performMenuVibration
import com.example.ui.components.performTapVibration
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.components.rememberReduceMotionEnabled
import com.example.ui.motion.aumsSpringPress
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatCount
import com.example.ui.util.formatDuration

private val TrackRowShape = RoundedCornerShape(14.dp)

private enum class MusicSubTab(val label: String) {
    TRACKS("All Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    PLAYLISTS("Playlists"),
    RECENT("Recent"),
    FAVORITES("Favorites")
}

private sealed interface MusicMenuTarget {
    data class Track(val track: AudioTrack, val queue: List<AudioTrack>, val index: Int) : MusicMenuTarget
    data class Playlist(val playlist: PlaylistWithTracks) : MusicMenuTarget
    data class PlaylistTrack(val playlist: PlaylistWithTracks, val item: PlaylistTrackEntity, val index: Int) : MusicMenuTarget
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MusicScreen(
    tracks: List<AudioTrack>,
    albums: List<AlbumSummary>,
    artists: List<ArtistSummary>,
    folders: List<MusicFolderSummary> = emptyList(),
    recentTracks: List<AudioTrack> = emptyList(),
    playlists: List<PlaylistWithTracks>,
    favorites: List<AudioTrack>,
    favoriteUris: Set<String>,
    activeTrackUri: String?,
    hasAudioPermission: Boolean,
    isScanning: Boolean,
    sortField: SortField,
    sortAscending: Boolean,
    draftPlaylistCoverUri: String?,
    onPickPlaylistCover: () -> Unit,
    onSetDraftPlaylistCover: (String?) -> Unit,
    onChangeSort: (SortField, Boolean) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onRefreshAudio: () -> Unit,
    onPickSafAudio: () -> Unit,
    onPlayQueue: (List<AudioTrack>, Int) -> Unit,
    onPlayPlaylist: (PlaylistWithTracks, Int) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onShareTrack: (AudioTrack) -> Unit,
    onHideTrackToPrivate: (AudioTrack) -> Unit,
    onHideTracksToPrivate: (List<AudioTrack>) -> Unit,
    onDeleteTracks: (List<AudioTrack>) -> Unit,
    onCreatePlaylist: (name: String, coverUri: String?) -> Unit,
    onEditPlaylist: (playlistId: Long, name: String, coverUri: String?) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddTrackToPlaylist: (Long, AudioTrack) -> Unit,
    onAddTracksToPlaylist: (Long, List<AudioTrack>) -> Unit,
    onRemoveTrackFromPlaylist: (Long, String) -> Unit,
    onRemoveTracksFromPlaylist: (Long, List<String>) -> Unit,
    contentBottomPadding: Dp,
    isGridView: Boolean? = null,
    onToggleGridView: (() -> Unit)? = null
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotionEnabled()
    val animatedSongKeys = remember { mutableSetOf<String>() }

    var selectedSubTab by remember { mutableStateOf(MusicSubTab.TRACKS) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFormatFilter by remember { mutableStateOf<String?>(null) }
    var localGridView by remember { mutableStateOf(false) }
    val resolvedGridView = isGridView ?: localGridView

    var selectedAlbum by remember { mutableStateOf<AlbumSummary?>(null) }
    var selectedArtist by remember { mutableStateOf<ArtistSummary?>(null) }
    var selectedFolder by remember { mutableStateOf<MusicFolderSummary?>(null) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }

    var showPlaylistEditor by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var tracksPendingPlaylist by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }

    var activeMenuTarget by remember { mutableStateOf<MusicMenuTarget?>(null) }
    var pendingDeleteTracks by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
    var pendingDeletePlaylist by remember { mutableStateOf<PlaylistWithTracks?>(null) }
    var pendingBatchPlaylistRemove by remember { mutableStateOf<Pair<Long, List<String>>?>(null) }

    var isMultiSelectMode by remember { mutableStateOf(false) }
    var selectedTrackUris by remember { mutableStateOf<Set<String>>(emptySet()) }

    val selectedPlaylist = remember(playlists, selectedPlaylistId) {
        playlists.firstOrNull { it.playlist.id == selectedPlaylistId }
    }

    val albumTracks = remember(tracks, selectedAlbum) {
        val alb = selectedAlbum ?: return@remember emptyList()
        tracks.filter { it.albumId == alb.albumId && it.album == alb.name }
    }

    val artistTracks = remember(tracks, selectedArtist) {
        val art = selectedArtist ?: return@remember emptyList()
        tracks.filter { it.artist == art.name }
    }

    val folderTracks = remember(tracks, selectedFolder) {
        val fld = selectedFolder ?: return@remember emptyList()
        tracks.filter { it.folderName.ifBlank { "Music" } == fld.name }
    }

    val availableFormats = remember(tracks) {
        tracks.map { it.formatBadge.trim().uppercase() }
            .filter { it.isNotBlank() && it != "AUDIO" }
            .distinct()
            .sorted()
    }

    val filteredTracks = remember(tracks, searchQuery, selectedFormatFilter) {
        val q = searchQuery.trim().lowercase()
        tracks.filter { track ->
            val formatMatch = selectedFormatFilter == null ||
                track.formatBadge.equals(selectedFormatFilter, ignoreCase = true)
            val queryMatch = q.isEmpty() ||
                track.title.lowercase().contains(q) ||
                track.artist.lowercase().contains(q) ||
                track.album.lowercase().contains(q) ||
                track.folderName.lowercase().contains(q)
            formatMatch && queryMatch
        }
    }

    val currentSelectableUris = remember(
        selectedAlbum,
        selectedArtist,
        selectedFolder,
        selectedPlaylist,
        selectedSubTab,
        tracks,
        filteredTracks,
        recentTracks,
        favorites
    ) {
        when {
            selectedAlbum != null -> albumTracks.map { it.uri }
            selectedArtist != null -> artistTracks.map { it.uri }
            selectedFolder != null -> folderTracks.map { it.uri }
            selectedPlaylist != null -> selectedPlaylist.tracks.map { it.trackUri }
            selectedSubTab == MusicSubTab.TRACKS -> filteredTracks.map { it.uri }
            selectedSubTab == MusicSubTab.RECENT -> recentTracks.map { it.uri }
            selectedSubTab == MusicSubTab.FAVORITES -> favorites.map { it.uri }
            else -> emptyList()
        }
    }

    fun exitMultiSelect() {
        isMultiSelectMode = false
        selectedTrackUris = emptySet()
    }

    fun toggleTrackSelection(uri: String) {
        performTapVibration(context, haptics)
        selectedTrackUris = if (selectedTrackUris.contains(uri)) {
            selectedTrackUris - uri
        } else {
            selectedTrackUris + uri
        }
    }

    BackHandler(enabled = isMultiSelectMode || selectedAlbum != null || selectedArtist != null || selectedFolder != null || selectedPlaylist != null) {
        when {
            isMultiSelectMode -> exitMultiSelect()
            else -> {
                selectedAlbum = null
                selectedArtist = null
                selectedFolder = null
                selectedPlaylistId = null
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
        ) {
            // Compact Top Header (max 2 trailing action buttons so title never crushes)
            if (selectedPlaylist == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (selectedAlbum != null || selectedArtist != null || selectedFolder != null) {
                            FrostedCircleIconButton(
                                icon = AbirIcons.ArrowBack,
                                contentDescription = "Back",
                                onClick = {
                                    exitMultiSelect()
                                    selectedAlbum = null
                                    selectedArtist = null
                                    selectedFolder = null
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = when {
                                selectedAlbum != null -> selectedAlbum!!.name
                                selectedArtist != null -> selectedArtist!!.name
                                selectedFolder != null -> selectedFolder!!.name
                                else -> "Music Library"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FrostedCircleIconButton(
                            icon = AbirIcons.FolderOpen,
                            contentDescription = "Open Audio File",
                            onClick = onPickSafAudio,
                            modifier = Modifier.testTag("music_pick_saf_button")
                        )
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                if (hasAudioPermission) onRefreshAudio() else onRequestAudioPermission()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("music_rescan_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.glassSurfaceElevated)
                                    .border(1.dp, if (palette.isDark) palette.glassHighlight else palette.divider, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = palette.textPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = AbirIcons.Refresh,
                                        contentDescription = "Scan Music",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isMultiSelectMode) {
                val trackLookup = remember(tracks, favorites, selectedPlaylist) {
                    val trackMap = (tracks + favorites).associateBy { it.uri }
                    val plMap = selectedPlaylist?.tracks?.associateBy { it.trackUri }.orEmpty()
                    trackMap to plMap
                }
                val selectedTracksResolved = remember(selectedTrackUris, trackLookup, selectedPlaylist) {
                    val (trackMap, plMap) = trackLookup
                    val fallbackPlaylistName = selectedPlaylist?.playlist?.name ?: "Playlist"
                    selectedTrackUris.mapNotNull { uri ->
                        trackMap[uri] ?: plMap[uri]?.toAudioTrack(fallbackPlaylistName)
                    }
                }
                MultiSelectGlassBar(
                    selectedCount = selectedTrackUris.size,
                    allSelected = currentSelectableUris.isNotEmpty() && selectedTrackUris.containsAll(currentSelectableUris),
                    onToggleSelectAll = {
                        selectedTrackUris = if (selectedTrackUris.containsAll(currentSelectableUris)) {
                            emptySet()
                        } else {
                            currentSelectableUris.toSet()
                        }
                    },
                    onClose = ::exitMultiSelect,
                    secondaryActionLabel = if (selectedPlaylist != null) "Remove" else "Playlist",
                    secondaryActionIcon = if (selectedPlaylist != null) AbirIcons.Close else AbirIcons.PlaylistAdd,
                    onSecondaryAction = {
                        if (selectedPlaylist != null) {
                            pendingBatchPlaylistRemove = selectedPlaylist.playlist.id to selectedTrackUris.toList()
                        } else {
                            tracksPendingPlaylist = selectedTracksResolved
                        }
                    },
                    tertiaryActionLabel = if (selectedPlaylist == null) "Private" else null,
                    tertiaryActionIcon = if (selectedPlaylist == null) AbirIcons.Lock else null,
                    onTertiaryAction = if (selectedPlaylist == null) {
                        {
                            onHideTracksToPrivate(selectedTracksResolved)
                            exitMultiSelect()
                        }
                    } else null,
                    onDeleteSelected = {
                        pendingDeleteTracks = selectedTracksResolved
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            val viewKey = when {
                selectedPlaylist != null -> "playlist_${selectedPlaylist.playlist.id}"
                selectedAlbum != null -> "album_${selectedAlbum!!.albumId}"
                selectedArtist != null -> "artist_${selectedArtist!!.name}"
                selectedFolder != null -> "folder_${selectedFolder!!.name}"
                else -> "tab_${selectedSubTab.name}"
            }

            val pullState = rememberPullToRefreshState()

            PullToRefreshBox(
                isRefreshing = isScanning,
                onRefresh = { if (hasAudioPermission) onRefreshAudio() else onRequestAudioPermission() },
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
                AnimatedContent(
                    targetState = viewKey,
                    transitionSpec = {
                        fadeIn(androidx.compose.animation.core.tween(90)) togetherWith
                            fadeOut(androidx.compose.animation.core.tween(60))
                    },
                    label = "musicSubViewFade"
                ) { _ ->
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val gridCols = if (maxWidth >= 600.dp) 3 else 2
                        val gridRows = remember(filteredTracks, gridCols) {
                            filteredTracks.withIndex().toList().chunked(gridCols)
                        }
                        val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()

                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(boundaryNestedScroll),
                            contentPadding = PaddingValues(
                                bottom = contentBottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                    if (!hasAudioPermission && tracks.isEmpty()) {
                        item {
                            MediaPermissionCard(
                                title = "Local Audio",
                                onGrantPermission = onRequestAudioPermission,
                                onPickWithSaf = onPickSafAudio,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    when {
                        selectedAlbum != null -> {
                            item(key = "album_play_all") {
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    PlayAllHeaderRow(
                                        countLabel = "${albumTracks.size} Tracks",
                                        onPlayAll = { if (albumTracks.isNotEmpty()) onPlayQueue(albumTracks, 0) }
                                    )
                                }
                            }
                            itemsIndexed(albumTracks, key = { _, t -> t.uri }, contentType = { _, _ -> "audio_track" }) { index, track ->
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    AudioTrackRow(
                                        track = track,
                                        isActive = track.uri == activeTrackUri,
                                        isFavorite = favoriteUris.contains(track.uri),
                                        isMultiSelectMode = isMultiSelectMode,
                                        isSelected = selectedTrackUris.contains(track.uri),
                                        onClick = {
                                            if (isMultiSelectMode) toggleTrackSelection(track.uri)
                                            else onPlayQueue(albumTracks, index)
                                        },
                                        onToggleFavorite = { onToggleFavorite(track) },
                                        onOpenMenu = {
                                            activeMenuTarget = MusicMenuTarget.Track(track, albumTracks, index)
                                        }
                                    )
                                }
                            }
                        }

                        selectedArtist != null -> {
                            item(key = "artist_play_all") {
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    PlayAllHeaderRow(
                                        countLabel = "${artistTracks.size} Tracks",
                                        onPlayAll = { if (artistTracks.isNotEmpty()) onPlayQueue(artistTracks, 0) }
                                    )
                                }
                            }
                            itemsIndexed(artistTracks, key = { _, t -> t.uri }, contentType = { _, _ -> "audio_track" }) { index, track ->
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    AudioTrackRow(
                                        track = track,
                                        isActive = track.uri == activeTrackUri,
                                        isFavorite = favoriteUris.contains(track.uri),
                                        isMultiSelectMode = isMultiSelectMode,
                                        isSelected = selectedTrackUris.contains(track.uri),
                                        onClick = {
                                            if (isMultiSelectMode) toggleTrackSelection(track.uri)
                                            else onPlayQueue(artistTracks, index)
                                        },
                                        onToggleFavorite = { onToggleFavorite(track) },
                                        onOpenMenu = {
                                            activeMenuTarget = MusicMenuTarget.Track(track, artistTracks, index)
                                        }
                                    )
                                }
                            }
                        }

                        selectedFolder != null -> {
                            item(key = "folder_play_all") {
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    PlayAllHeaderRow(
                                        countLabel = "${folderTracks.size} Tracks",
                                        onPlayAll = { if (folderTracks.isNotEmpty()) onPlayQueue(folderTracks, 0) }
                                    )
                                }
                            }
                            itemsIndexed(folderTracks, key = { _, t -> t.uri }, contentType = { _, _ -> "audio_track" }) { index, track ->
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    AudioTrackRow(
                                        track = track,
                                        isActive = track.uri == activeTrackUri,
                                        isFavorite = favoriteUris.contains(track.uri),
                                        isMultiSelectMode = isMultiSelectMode,
                                        isSelected = selectedTrackUris.contains(track.uri),
                                        onClick = {
                                            if (isMultiSelectMode) toggleTrackSelection(track.uri)
                                            else onPlayQueue(folderTracks, index)
                                        },
                                        onToggleFavorite = { onToggleFavorite(track) },
                                        onOpenMenu = {
                                            activeMenuTarget = MusicMenuTarget.Track(track, folderTracks, index)
                                        }
                                    )
                                }
                            }
                        }

                        selectedPlaylist != null -> {
                            val coverUri = selectedPlaylist.playlist.coverUri
                                ?: selectedPlaylist.tracks.firstOrNull()?.artworkUri
                            item(key = "playlist_detail_header") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(250.dp)
                                ) {
                                    if (!coverUri.isNullOrBlank()) {
                                        val coverRequest = remember(coverUri) {
                                            ImageRequest.Builder(context)
                                                .data(coverUri)
                                                .size(960, 640)
                                                .memoryCachePolicy(CachePolicy.ENABLED)
                                                .diskCachePolicy(CachePolicy.ENABLED)
                                                .crossfade(true)
                                                .build()
                                        }
                                        AsyncImage(
                                            model = coverRequest,
                                            contentDescription = selectedPlaylist.playlist.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(palette.accentContainer, palette.secondaryBackground)
                                                    )
                                                )
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colorStops = if (palette.isDark) {
                                                        arrayOf(
                                                            0.0f to Color.Black.copy(alpha = 0.25f),
                                                            0.55f to palette.background.copy(alpha = 0.72f),
                                                            1.0f to palette.background
                                                        )
                                                    } else {
                                                        arrayOf(
                                                            0.0f to palette.background.copy(alpha = 0.34f),
                                                            0.55f to palette.background.copy(alpha = 0.80f),
                                                            1.0f to palette.background
                                                        )
                                                    }
                                                )
                                            )
                                    )

                                    val heroBtnBg = palette.glassSurfaceElevated.copy(alpha = 0.88f)
                                    val heroBtnTint = palette.textPrimary
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .statusBarsPadding()
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                            .align(Alignment.TopCenter),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FrostedCircleIconButton(
                                            icon = AbirIcons.ArrowBack,
                                            contentDescription = "Back",
                                            tint = heroBtnTint,
                                            containerColor = heroBtnBg,
                                            onClick = {
                                                exitMultiSelect()
                                                selectedPlaylistId = null
                                            }
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (selectedPlaylist.tracks.isNotEmpty()) {
                                                FrostedCircleIconButton(
                                                    icon = AbirIcons.SelectAll,
                                                    contentDescription = "Select Multiple",
                                                    tint = if (isMultiSelectMode) palette.accent else heroBtnTint,
                                                    containerColor = heroBtnBg,
                                                    onClick = {
                                                        if (isMultiSelectMode) exitMultiSelect()
                                                        else isMultiSelectMode = true
                                                    },
                                                    modifier = Modifier.testTag("music_multi_select_toggle")
                                                )
                                            }
                                            FrostedCircleIconButton(
                                                icon = AbirIcons.MoreVert,
                                                contentDescription = "Playlist Options",
                                                tint = heroBtnTint,
                                                containerColor = heroBtnBg,
                                                onClick = { activeMenuTarget = MusicMenuTarget.Playlist(selectedPlaylist) }
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = selectedPlaylist.playlist.name,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${selectedPlaylist.tracks.size} songs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Button(
                                                onClick = { onPlayPlaylist(selectedPlaylist, 0) },
                                                enabled = selectedPlaylist.tracks.isNotEmpty(),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = palette.accent,
                                                    contentColor = palette.onAccent
                                                ),
                                                shape = RoundedCornerShape(24.dp),
                                                contentPadding = PaddingValues(horizontal = 26.dp, vertical = 12.dp),
                                                modifier = Modifier
                                                    .accentGlowHalo(palette.accentGlow, cornerRadius = 24.dp, spread = 4.dp)
                                                    .defaultMinSize(minHeight = 48.dp)
                                            ) {
                                                Icon(AbirIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Play", fontWeight = FontWeight.ExtraBold)
                                            }
                                            FrostedCircleIconButton(
                                                icon = AbirIcons.Edit,
                                                contentDescription = "Edit Playlist",
                                                onClick = {
                                                    editingPlaylist = selectedPlaylist.playlist
                                                    onSetDraftPlaylistCover(selectedPlaylist.playlist.coverUri)
                                                    showPlaylistEditor = true
                                                },
                                                modifier = Modifier.testTag("playlist_edit_details_button")
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedPlaylist.tracks.isEmpty()) {
                                item {
                                    EmptyStateGlassCard(
                                        icon = AbirIcons.QueueMusic,
                                        title = "Empty Playlist",
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            } else {
                                itemsIndexed(selectedPlaylist.tracks, key = { _, t -> t.trackUri }) { index, item ->
                                    val isSel = selectedTrackUris.contains(item.trackUri)
                                    val rowInteraction = remember { MutableInteractionSource() }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isSel) palette.accentContainer else Color.Transparent)
                                            .combinedClickable(
                                                interactionSource = rowInteraction,
                                                indication = androidx.compose.material3.ripple(),
                                                onClick = {
                                                    if (isMultiSelectMode) toggleTrackSelection(item.trackUri)
                                                    else onPlayPlaylist(selectedPlaylist, index)
                                                },
                                                onLongClick = {
                                                    performMenuVibration(context, haptics)
                                                    if (isMultiSelectMode) toggleTrackSelection(item.trackUri)
                                                    else activeMenuTarget = MusicMenuTarget.PlaylistTrack(selectedPlaylist, item, index)
                                                }
                                            )
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isMultiSelectMode) {
                                            Icon(
                                                imageVector = if (isSel) AbirIcons.CheckCircle else AbirIcons.RadioButtonUnchecked,
                                                contentDescription = if (isSel) "Selected" else "Not selected",
                                                tint = if (isSel) palette.accent else palette.textSecondary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                        }
                                        ArtworkThumbnail(
                                            artworkUri = item.artworkUri,
                                            contentDescription = item.title,
                                            modifier = Modifier.size(48.dp),
                                            cornerRadius = 10.dp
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
                                            Text(
                                                text = "${item.artist} • ${formatDuration(item.durationMs)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!isMultiSelectMode) {
                                            IconButton(
                                                onClick = {
                                                    activeMenuTarget = MusicMenuTarget.PlaylistTrack(selectedPlaylist, item, index)
                                                },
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

                        else -> {
                            // Compact Stats Hero Card + 2-Column Summary Bento Grid + Sub-Tab Chips
                            item {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val statsPagerState = rememberPagerState(pageCount = { 3 })
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        HorizontalPager(
                                            state = statsPagerState,
                                            pageSpacing = 12.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) { statsPage ->
                                            val pageHeadline = when (statsPage) {
                                                0 -> "YOUR MUSIC LIBRARY"
                                                1 -> "PLAYLISTS & LIKED"
                                                else -> "ALBUMS & ARTISTS"
                                            }
                                            val pageCountText = when (statsPage) {
                                                0 -> "${tracks.size}"
                                                1 -> "${playlists.size + favorites.size}"
                                                else -> "${albums.size}"
                                            }
                                            val pageSubText = when (statsPage) {
                                                0 -> "${formatCount(playlists.size, "playlist")} • ${favorites.size} liked • ${formatCount(albums.size, "album")}"
                                                1 -> "${favorites.size} liked • ${formatCount(playlists.size, "playlist")}"
                                                else -> "${formatCount(albums.size, "album")} • ${formatCount(artists.size, "artist")} on device"
                                            }
                                            LiquidGlassCard(
                                                cornerRadius = 20.dp,
                                                gradientColors = null,
                                                glassStrength = AbirGlassStrength.Normal,
                                                drawShadow = true,
                                                onClick = {
                                                    when (statsPage) {
                                                        0 -> if (tracks.isNotEmpty()) onPlayQueue(tracks, 0)
                                                        1 -> selectedSubTab = MusicSubTab.PLAYLISTS
                                                        else -> selectedSubTab = MusicSubTab.ALBUMS
                                                    }
                                                }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = pageHeadline,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.textSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = pageCountText,
                                                            style = MaterialTheme.typography.headlineMedium,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = palette.textPrimary
                                                        )
                                                        Text(
                                                            text = pageSubText,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = palette.textSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .size(54.dp)
                                                            .clip(CircleShape)
                                                            .border(1.5.dp, palette.glassHighlight, CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        ArtworkThumbnail(
                                                            artworkUri = tracks.getOrNull(statsPage)?.artworkUri
                                                                ?: tracks.firstOrNull()?.artworkUri,
                                                            contentDescription = "Library Spotlight",
                                                            modifier = Modifier.fillMaxSize(),
                                                            cornerRadius = 27.dp
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            repeat(3) { idx ->
                                                val isActive = statsPagerState.currentPage == idx
                                                val dotW by animateDpAsState(
                                                    targetValue = if (isActive) 18.dp else 6.dp,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                        stiffness = Spring.StiffnessMedium
                                                    ),
                                                    label = "statsDot_$idx"
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .width(dotW)
                                                        .height(6.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isActive) palette.textPrimary
                                                            else palette.textSecondary.copy(alpha = 0.4f)
                                                        )
                                                )
                                            }
                                        }
                                    }

                                    // 2-Column Compact Summary Cards (equal row heights)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MusicSummaryCard(
                                            title = "Favorites",
                                            subtitle = formatCount(favorites.size, "song"),
                                            icon = AbirIcons.Favorite,
                                            accentTint = palette.accent,
                                            selected = selectedSubTab == MusicSubTab.FAVORITES,
                                            onClick = {
                                                exitMultiSelect()
                                                selectedSubTab = MusicSubTab.FAVORITES
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                        MusicSummaryCard(
                                            title = "Playlists",
                                            subtitle = formatCount(playlists.size, "list"),
                                            icon = AbirIcons.QueueMusic,
                                            accentTint = palette.secondaryAccent,
                                            selected = selectedSubTab == MusicSubTab.PLAYLISTS,
                                            onClick = {
                                                exitMultiSelect()
                                                selectedSubTab = MusicSubTab.PLAYLISTS
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MusicSummaryCard(
                                            title = "Folders",
                                            subtitle = formatCount(folders.size, "folder"),
                                            icon = AbirIcons.Folder,
                                            accentTint = palette.accent,
                                            selected = selectedSubTab == MusicSubTab.FOLDERS,
                                            onClick = {
                                                exitMultiSelect()
                                                selectedSubTab = MusicSubTab.FOLDERS
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                        MusicSummaryCard(
                                            title = "Albums",
                                            subtitle = formatCount(albums.size, "album"),
                                            icon = AbirIcons.Album,
                                            accentTint = palette.secondaryAccent,
                                            selected = selectedSubTab == MusicSubTab.ALBUMS,
                                            onClick = {
                                                exitMultiSelect()
                                                selectedSubTab = MusicSubTab.ALBUMS
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }

                                    // Sub-tab pill bar
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .abirGlass(
                                                shape = RoundedCornerShape(16.dp),
                                                strength = AbirGlassStrength.Soft,
                                                isDark = palette.isDark,
                                                drawShadow = false
                                            )
                                            .clip(RoundedCornerShape(16.dp))
                                            .padding(4.dp)
                                    ) {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            items(MusicSubTab.entries, key = { it.name }) { tab ->
                                                LiquidGlassChip(
                                                    label = tab.label,
                                                    selected = tab == selectedSubTab,
                                                    onClick = {
                                                        exitMultiSelect()
                                                        selectedSubTab = tab
                                                    },
                                                    modifier = Modifier.testTag("music_tab_${tab.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            when (selectedSubTab) {
                                MusicSubTab.TRACKS -> {
                                    item {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                CompactGlassSearchBar(
                                                    query = searchQuery,
                                                    onQueryChange = { searchQuery = it },
                                                    placeholder = "Search songs...",
                                                    inputTestTag = "music_search_input",
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (currentSelectableUris.isNotEmpty()) {
                                                    FrostedCircleIconButton(
                                                        icon = if (resolvedGridView) AbirIcons.ListView else AbirIcons.GridView,
                                                        contentDescription = if (resolvedGridView) "List View" else "Grid View",
                                                        onClick = {
                                                            if (onToggleGridView != null) {
                                                                onToggleGridView()
                                                            } else {
                                                                localGridView = !localGridView
                                                            }
                                                        },
                                                        modifier = Modifier.testTag("music_grid_toggle")
                                                    )
                                                    FrostedCircleIconButton(
                                                        icon = AbirIcons.SelectAll,
                                                        contentDescription = if (isMultiSelectMode) "Exit Multi-Select" else "Select Multiple",
                                                        tint = if (isMultiSelectMode) palette.accent else palette.textPrimary,
                                                        onClick = {
                                                            if (isMultiSelectMode) exitMultiSelect() else isMultiSelectMode = true
                                                        },
                                                        modifier = Modifier.testTag("music_multi_select_toggle")
                                                    )
                                                }
                                                FrostedCircleIconButton(
                                                    icon = AbirIcons.Add,
                                                    contentDescription = "Create Playlist",
                                                    onClick = {
                                                        editingPlaylist = null
                                                        onSetDraftPlaylistCover(null)
                                                        showPlaylistEditor = true
                                                    },
                                                    modifier = Modifier.testTag("music_header_create_playlist")
                                                )
                                            }
                                            SortSelectorBar(
                                                selectedField = sortField,
                                                ascending = sortAscending,
                                                onSelectSort = onChangeSort
                                            )
                                            if (availableFormats.size > 1) {
                                                LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    item {
                                                        LiquidGlassChip(
                                                            label = "All",
                                                            selected = selectedFormatFilter == null,
                                                            onClick = { selectedFormatFilter = null }
                                                        )
                                                    }
                                                    items(availableFormats, key = { "fmt_$it" }) { fmt ->
                                                        LiquidGlassChip(
                                                            label = fmt,
                                                            selected = selectedFormatFilter == fmt,
                                                            onClick = {
                                                                selectedFormatFilter = if (selectedFormatFilter == fmt) null else fmt
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (filteredTracks.isEmpty() && hasAudioPermission) {
                                        item {
                                            EmptyStateGlassCard(
                                                icon = AbirIcons.MusicNote,
                                                title = "No Audio Found",
                                                actionLabel = "Open File",
                                                onAction = onPickSafAudio,
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    } else if (resolvedGridView) {
                                        itemsIndexed(
                                            items = gridRows,
                                            key = { _, row -> "mrow_${row.first().value.uri}" },
                                            contentType = { _, _ -> "music_grid_row" }
                                        ) { _, rowItems ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp)
                                                    .height(IntrinsicSize.Max),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                rowItems.forEach { indexed ->
                                                    val track = indexed.value
                                                    AudioTrackGridCard(
                                                        track = track,
                                                        isActive = track.uri == activeTrackUri,
                                                        isFavorite = favoriteUris.contains(track.uri),
                                                        isMultiSelectMode = isMultiSelectMode,
                                                        isSelected = selectedTrackUris.contains(track.uri),
                                                        onClick = {
                                                            if (isMultiSelectMode) toggleTrackSelection(track.uri)
                                                            else onPlayQueue(filteredTracks, indexed.index)
                                                        },
                                                        onOpenMenu = {
                                                            activeMenuTarget = MusicMenuTarget.Track(track, filteredTracks, indexed.index)
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight()
                                                            .firstVisitListEntrance(
                                                                index = indexed.index,
                                                                itemKey = track.uri,
                                                                animatedKeys = animatedSongKeys,
                                                                reduceMotion = reduceMotion
                                                            )
                                                    )
                                                }
                                                repeat(gridCols - rowItems.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    } else {
                                        itemsIndexed(filteredTracks, key = { _, t -> t.uri }, contentType = { _, _ -> "audio_track" }) { index, track ->
                                            Box(
                                                modifier = Modifier
                                                    .padding(horizontal = 16.dp)
                                                    .firstVisitListEntrance(
                                                        index = index,
                                                        itemKey = track.uri,
                                                        animatedKeys = animatedSongKeys,
                                                        reduceMotion = reduceMotion
                                                    )
                                            ) {
                                                AudioTrackRow(
                                                    track = track,
                                                    isActive = track.uri == activeTrackUri,
                                                    isFavorite = favoriteUris.contains(track.uri),
                                                    isMultiSelectMode = isMultiSelectMode,
                                                    isSelected = selectedTrackUris.contains(track.uri),
                                                    onClick = {
                                                        if (isMultiSelectMode) toggleTrackSelection(track.uri)
                                                        else onPlayQueue(filteredTracks, index)
                                                    },
                                                    onToggleFavorite = { onToggleFavorite(track) },
                                                    onOpenMenu = {
                                                        activeMenuTarget = MusicMenuTarget.Track(track, filteredTracks, index)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                MusicSubTab.ALBUMS -> {
                                    if (albums.isEmpty()) {
                                        item {
                                            EmptyStateGlassCard(
                                                icon = AbirIcons.Album,
                                                title = "No Albums",
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    } else {
                                        items(albums, key = { "${it.albumId}_${it.name}" }) { album ->
                                            LiquidGlassCard(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                cornerRadius = 20.dp,
                                                glassStrength = AbirGlassStrength.Soft,
                                                drawShadow = false,
                                                selectedBrightGlass = true,
                                                onClick = { selectedAlbum = album }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    ArtworkThumbnail(
                                                        artworkUri = album.artworkUri,
                                                        contentDescription = album.name,
                                                        modifier = Modifier.size(54.dp),
                                                        cornerRadius = 12.dp
                                                    )
                                                    Spacer(modifier = Modifier.width(14.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = album.name,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.textPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${album.artist} • ${album.trackCount} tracks",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = palette.textSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = AbirIcons.PlayArrow,
                                                        contentDescription = "Open Album",
                                                        tint = palette.textSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                MusicSubTab.ARTISTS -> {
                                    if (artists.isEmpty()) {
                                        item {
                                            EmptyStateGlassCard(
                                                icon = AbirIcons.Person,
                                                title = "No Artists",
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    } else {
                                        items(artists, key = { it.name }) { artist ->
                                            LiquidGlassCard(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                cornerRadius = 20.dp,
                                                glassStrength = AbirGlassStrength.Soft,
                                                drawShadow = false,
                                                selectedBrightGlass = true,
                                                onClick = { selectedArtist = artist }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(50.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                Brush.linearGradient(
                                                                    listOf(palette.accentContainer, palette.glassSurfaceElevated)
                                                                )
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = AbirIcons.Person,
                                                            contentDescription = null,
                                                            tint = palette.accent
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(14.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = artist.name,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.textPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${formatCount(artist.trackCount, "track")} • ${formatCount(artist.albumCount, "album")}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = palette.textSecondary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                MusicSubTab.FOLDERS -> {
                                    if (folders.isEmpty()) {
                                        item {
                                            EmptyStateGlassCard(
                                                icon = AbirIcons.Folder,
                                                title = "No Audio Folders",
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    } else {
                                        items(folders, key = { "mf_${it.name}" }) { folder ->
                                            LiquidGlassCard(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                cornerRadius = 18.dp,
                                                glassStrength = AbirGlassStrength.Soft,
                                                drawShadow = false,
                                                selectedBrightGlass = true,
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
                                                            .size(46.dp)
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
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.textPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${folder.trackCount} songs",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = palette.textSecondary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                MusicSubTab.PLAYLISTS -> {
                                    item {
                                        Button(
                                            onClick = {
                                                editingPlaylist = null
                                                onSetDraftPlaylistCover(null)
                                                showPlaylistEditor = true
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.accent,
                                                contentColor = palette.onAccent
                                            ),
                                            shape = RoundedCornerShape(24.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                                .accentGlowHalo(palette.accentGlow, cornerRadius = 24.dp, spread = 4.dp)
                                                .defaultMinSize(minHeight = 50.dp)
                                                .testTag("create_playlist_button")
                                        ) {
                                            Icon(AbirIcons.Add, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Create playlist", fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                    if (playlists.isEmpty()) {
                                        item {
                                            EmptyStateGlassCard(
                                                icon = AbirIcons.QueueMusic,
                                                title = "No Playlists",
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    } else {
                                        items(playlists, key = { it.playlist.id }) { pl ->
                                            val cover = pl.playlist.coverUri ?: pl.tracks.firstOrNull()?.artworkUri
                                            LiquidGlassCard(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                cornerRadius = 20.dp,
                                                glassStrength = AbirGlassStrength.Soft,
                                                drawShadow = false,
                                                selectedBrightGlass = true,
                                                onClick = { selectedPlaylistId = pl.playlist.id },
                                                onLongClick = { activeMenuTarget = MusicMenuTarget.Playlist(pl) }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (!cover.isNullOrBlank()) {
                                                        ArtworkThumbnail(
                                                            artworkUri = cover,
                                                            contentDescription = pl.playlist.name,
                                                            modifier = Modifier.size(52.dp),
                                                            cornerRadius = 12.dp
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(52.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .background(
                                                                    Brush.linearGradient(
                                                                        listOf(palette.accentContainer, palette.glassSurfaceElevated)
                                                                    )
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = AbirIcons.QueueMusic,
                                                                contentDescription = null,
                                                                tint = palette.accent
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = pl.playlist.name,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.textPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${pl.tracks.size} songs",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = palette.textSecondary
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { activeMenuTarget = MusicMenuTarget.Playlist(pl) },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .testTag("playlist_more_${pl.playlist.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = AbirIcons.MoreVert,
                                                            contentDescription = "Playlist Options",
                                                            tint = palette.textSecondary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                MusicSubTab.RECENT -> {
                                    if (recentTracks.isEmpty()) {
                                        item {
                                            EmptyStateGlassCard(
                                                icon = AbirIcons.History,
                                                title = "No Recently Played Tracks",
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    } else {
                                        item {
                                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                                PlayAllHeaderRow(
                                                    countLabel = "${recentTracks.size} Recent",
                                                    onPlayAll = { onPlayQueue(recentTracks, 0) }
                                                )
                                            }
                                        }
                                        itemsIndexed(recentTracks, key = { _, t -> "mrec_${t.uri}" }, contentType = { _, _ -> "audio_track" }) { index, track ->
                                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                                AudioTrackRow(
                                                    track = track,
                                                    isActive = track.uri == activeTrackUri,
                                                    isFavorite = favoriteUris.contains(track.uri),
                                                    isMultiSelectMode = isMultiSelectMode,
                                                    isSelected = selectedTrackUris.contains(track.uri),
                                                    onClick = {
                                                        if (isMultiSelectMode) toggleTrackSelection(track.uri)
                                                        else onPlayQueue(recentTracks, index)
                                                    },
                                                    onToggleFavorite = { onToggleFavorite(track) },
                                                    onOpenMenu = {
                                                        activeMenuTarget = MusicMenuTarget.Track(track, recentTracks, index)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                MusicSubTab.FAVORITES -> {
                                    if (favorites.isEmpty()) {
                                        item {
                                            EmptyStateGlassCard(
                                                icon = AbirIcons.Favorite,
                                                title = "No Favorites",
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    } else {
                                        item {
                                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                                PlayAllHeaderRow(
                                                    countLabel = "${favorites.size} Favorites",
                                                    onPlayAll = { onPlayQueue(favorites, 0) }
                                                )
                                            }
                                        }
                                        itemsIndexed(favorites, key = { _, t -> t.uri }, contentType = { _, _ -> "audio_track" }) { index, track ->
                                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                                AudioTrackRow(
                                                    track = track,
                                                    isActive = track.uri == activeTrackUri,
                                                    isFavorite = true,
                                                    isMultiSelectMode = isMultiSelectMode,
                                                    isSelected = selectedTrackUris.contains(track.uri),
                                                    onClick = {
                                                        if (isMultiSelectMode) toggleTrackSelection(track.uri)
                                                        else onPlayQueue(favorites, index)
                                                    },
                                                    onToggleFavorite = { onToggleFavorite(track) },
                                                    onOpenMenu = {
                                                        activeMenuTarget = MusicMenuTarget.Track(track, favorites, index)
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
        }
        }
    }
    }

    // Translucent Rounded Liquid Glass 3-Dot / Long-Press Context Menu
    when (val target = activeMenuTarget) {
        is MusicMenuTarget.Track -> {
            val isFav = favoriteUris.contains(target.track.uri)
            LiquidGlassActionDialog(
                title = target.track.title,
                subtitle = "${target.track.artist} • ${formatDuration(target.track.durationMs)}",
                artworkUri = target.track.artworkUri,
                options = listOf(
                    GlassMenuOption(
                        label = "Play Now",
                        icon = AbirIcons.PlayArrow,
                        onClick = { onPlayQueue(target.queue, target.index) }
                    ),
                    GlassMenuOption(
                        label = if (isFav) "Remove from Favorites" else "Add to Favorites",
                        icon = if (isFav) AbirIcons.FavoriteBorder else AbirIcons.Favorite,
                        onClick = { onToggleFavorite(target.track) }
                    ),
                    GlassMenuOption(
                        label = "Add to Playlist",
                        icon = AbirIcons.PlaylistAdd,
                        onClick = { tracksPendingPlaylist = listOf(target.track) }
                    ),
                    GlassMenuOption(
                        label = "Select Multiple",
                        subtitle = "Select items for batch delete or playlist",
                        icon = AbirIcons.SelectAll,
                        onClick = {
                            isMultiSelectMode = true
                            selectedTrackUris = setOf(target.track.uri)
                        }
                    ),
                    GlassMenuOption(
                        label = "Share",
                        icon = AbirIcons.Share,
                        onClick = { onShareTrack(target.track) }
                    ),
                    GlassMenuOption(
                        label = "Hide to Private Folder",
                        icon = AbirIcons.Lock,
                        onClick = { onHideTrackToPrivate(target.track) }
                    ),
                    GlassMenuOption(
                        label = "Delete from Device",
                        icon = AbirIcons.DeleteOutline,
                        isDestructive = true,
                        onClick = { pendingDeleteTracks = listOf(target.track) }
                    )
                ),
                onDismiss = { activeMenuTarget = null }
            )
        }
        is MusicMenuTarget.Playlist -> {
            val pl = target.playlist
            LiquidGlassActionDialog(
                title = pl.playlist.name,
                subtitle = "${pl.tracks.size} songs",
                artworkUri = pl.playlist.coverUri ?: pl.tracks.firstOrNull()?.artworkUri,
                headerIcon = AbirIcons.QueueMusic,
                options = listOf(
                    GlassMenuOption(
                        label = "Play Playlist",
                        icon = AbirIcons.PlayArrow,
                        onClick = { onPlayPlaylist(pl, 0) }
                    ),
                    GlassMenuOption(
                        label = "Edit Playlist & Cover Photo",
                        icon = AbirIcons.Edit,
                        onClick = {
                            editingPlaylist = pl.playlist
                            onSetDraftPlaylistCover(pl.playlist.coverUri)
                            showPlaylistEditor = true
                        }
                    ),
                    GlassMenuOption(
                        label = "Delete Playlist",
                        icon = AbirIcons.DeleteOutline,
                        isDestructive = true,
                        onClick = { pendingDeletePlaylist = pl }
                    )
                ),
                onDismiss = { activeMenuTarget = null }
            )
        }
        is MusicMenuTarget.PlaylistTrack -> {
            val pl = target.playlist
            val item = target.item
            val track = item.toAudioTrack(pl.playlist.name)
            LiquidGlassActionDialog(
                title = item.title,
                subtitle = item.artist,
                artworkUri = item.artworkUri,
                options = listOf(
                    GlassMenuOption(
                        label = "Play Track",
                        icon = AbirIcons.PlayArrow,
                        onClick = { onPlayPlaylist(pl, target.index) }
                    ),
                    GlassMenuOption(
                        label = "Remove from Playlist",
                        icon = AbirIcons.Close,
                        onClick = { onRemoveTrackFromPlaylist(pl.playlist.id, item.trackUri) }
                    ),
                    GlassMenuOption(
                        label = "Select Multiple",
                        icon = AbirIcons.SelectAll,
                        onClick = {
                            isMultiSelectMode = true
                            selectedTrackUris = setOf(item.trackUri)
                        }
                    ),
                    GlassMenuOption(
                        label = "Share",
                        icon = AbirIcons.Share,
                        onClick = { onShareTrack(track) }
                    ),
                    GlassMenuOption(
                        label = "Delete from Device",
                        icon = AbirIcons.DeleteOutline,
                        isDestructive = true,
                        onClick = { pendingDeleteTracks = listOf(track) }
                    )
                ),
                onDismiss = { activeMenuTarget = null }
            )
        }
        null -> {}
    }

    if (showPlaylistEditor) {
        PlaylistEditorGlassDialog(
            initialPlaylist = editingPlaylist,
            selectedCoverUri = draftPlaylistCoverUri,
            onPickCoverPhoto = onPickPlaylistCover,
            onClearCoverPhoto = { onSetDraftPlaylistCover(null) },
            onSave = { name, cover ->
                val target = editingPlaylist
                if (target == null) {
                    onCreatePlaylist(name, cover)
                } else {
                    onEditPlaylist(target.id, name, cover)
                }
                showPlaylistEditor = false
                editingPlaylist = null
            },
            onDismiss = {
                showPlaylistEditor = false
                editingPlaylist = null
            }
        )
    }

    if (tracksPendingPlaylist.isNotEmpty()) {
        com.example.ui.components.LiquidGlassDialogFrame(
            title = if (tracksPendingPlaylist.size == 1) "Add to Playlist" else "Add ${tracksPendingPlaylist.size} Tracks",
            headerIcon = AbirIcons.QueueMusic,
            onDismiss = { tracksPendingPlaylist = emptyList() },
            bottomButtons = {
                com.example.ui.components.GlassDialogPillButton(
                    text = "Close",
                    onClick = { tracksPendingPlaylist = emptyList() }
                )
                com.example.ui.components.GlassDialogPillButton(
                    text = "New Playlist",
                    primary = true,
                    onClick = {
                        tracksPendingPlaylist = emptyList()
                        editingPlaylist = null
                        onSetDraftPlaylistCover(null)
                        showPlaylistEditor = true
                    }
                )
            }
        ) {
            if (playlists.isEmpty()) {
                Text(
                    text = "No playlists yet",
                    fontWeight = FontWeight.Bold,
                    color = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark)
                )
            } else {
                playlists.forEach { pl ->
                    com.example.ui.components.GlassDialogOptionRow(
                        onClick = {
                            if (tracksPendingPlaylist.size == 1) {
                                onAddTrackToPlaylist(pl.playlist.id, tracksPendingPlaylist.first())
                            } else {
                                onAddTracksToPlaylist(pl.playlist.id, tracksPendingPlaylist)
                                exitMultiSelect()
                            }
                            tracksPendingPlaylist = emptyList()
                        }
                    ) {
                        Icon(
                            imageVector = AbirIcons.QueueMusic,
                            contentDescription = null,
                            tint = palette.accent
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = pl.playlist.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }

    if (pendingDeleteTracks.isNotEmpty()) {
        val count = pendingDeleteTracks.size
        ConfirmDeleteGlassDialog(
            title = if (count == 1) "Delete Audio Track" else "Delete $count Tracks",
            message = if (count == 1) {
                "Delete \"${pendingDeleteTracks.first().title}\" from your device?"
            } else {
                "Delete $count selected audio tracks from your device?"
            },
            onConfirm = {
                onDeleteTracks(pendingDeleteTracks)
                pendingDeleteTracks = emptyList()
                exitMultiSelect()
            },
            onDismiss = { pendingDeleteTracks = emptyList() }
        )
    }

    pendingDeletePlaylist?.let { pl ->
        ConfirmDeleteGlassDialog(
            title = "Delete Playlist",
            message = "Delete playlist \"${pl.playlist.name}\"? Local songs stay on your device.",
            onConfirm = {
                onDeletePlaylist(pl.playlist.id)
                pendingDeletePlaylist = null
            },
            onDismiss = { pendingDeletePlaylist = null }
        )
    }

    pendingBatchPlaylistRemove?.let { (playlistId, uris) ->
        ConfirmDeleteGlassDialog(
            title = "Remove from Playlist",
            message = "Remove ${uris.size} selected song(s) from this playlist?",
            confirmLabel = "Remove",
            onConfirm = {
                onRemoveTracksFromPlaylist(playlistId, uris)
                pendingBatchPlaylistRemove = null
                exitMultiSelect()
            },
            onDismiss = { pendingBatchPlaylistRemove = null }
        )
    }
}

@Composable
private fun PlayAllHeaderRow(
    countLabel: String,
    onPlayAll: () -> Unit
) {
    val palette = LocalAbirPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = countLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.textSecondary
        )
        Button(
            onClick = onPlayAll,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = palette.onAccent
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .accentGlowHalo(palette.accentGlow, cornerRadius = 24.dp, spread = 4.dp)
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(AbirIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Play All", fontWeight = FontWeight.ExtraBold)
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AudioTrackRow(
    track: AudioTrack,
    isActive: Boolean,
    isFavorite: Boolean,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val shape = TrackRowShape

    val highlighted = isSelected || isActive
    val darkAccent = remember(palette.accent) { AbirGlassDefaults.isDarkAccent(palette.accent) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .aumsSpringPress(interactionSource, reduceMotion, pressedScale = 0.97f)
            .abirGlass(
                shape = shape,
                strength = if (highlighted) AbirGlassStrength.Normal else AbirGlassStrength.Soft,
                isDark = palette.isDark,
                drawShadow = false,
                borderWidth = if (highlighted) 1.5.dp else 1.dp,
                accentTint = if (highlighted && !darkAccent) palette.accent else null,
                accentFillAlpha = if (highlighted && !darkAccent) {
                    if (isSelected) (if (palette.isDark) 0.18f else 0.12f)
                    else (if (palette.isDark) 0.12f else 0.08f)
                } else 0f,
                borderTint = if (highlighted) (if (darkAccent) Color.White else palette.accent) else null,
                borderBrighter = highlighted,
                fillTopAlphaOverride = if (!highlighted) {
                    if (palette.isDark) 0.09f else 0.34f
                } else if (darkAccent) {
                    if (palette.isDark) 0.24f else 0.78f
                } else null,
                fillBottomAlphaOverride = if (!highlighted) {
                    if (palette.isDark) 0.03f else 0.18f
                } else if (darkAccent) {
                    if (palette.isDark) 0.12f else 0.54f
                } else null
            )
            .clip(shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = {
                    performMenuVibration(context, haptics)
                    if (isMultiSelectMode) onClick() else onOpenMenu()
                }
            )
            .padding(start = 6.dp, top = 5.dp, bottom = 5.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isMultiSelectMode) {
            Icon(
                imageVector = if (isSelected) AbirIcons.CheckCircle else AbirIcons.RadioButtonUnchecked,
                contentDescription = if (isSelected) "Selected" else "Not selected",
                tint = if (isSelected) palette.accent else palette.textSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
        ) {
            ArtworkThumbnail(
                artworkUri = track.artworkUri,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 10.dp
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.54f))
                        .testTag("music_track_active_indicator"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AbirIcons.GraphicEq,
                        contentDescription = "Now Playing",
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(11.dp))
        val subtitleText = remember(track.artist, track.durationMs, track.formatBadge) {
            "${track.artist} • ${formatDuration(track.durationMs)} • ${track.formatBadge}"
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isActive) palette.accent else palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!isMultiSelectMode) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(48.dp)
            ) {
                com.example.ui.components.MorphingFavoriteIcon(
                    isFavorite = isFavorite,
                    activeTint = palette.accent,
                    inactiveTint = palette.textSecondary,
                    size = 19.dp
                )
            }
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = AbirIcons.MoreVert,
                    contentDescription = "More Options",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AudioTrackGridCard(
    track: AudioTrack,
    isActive: Boolean,
    isFavorite: Boolean,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val reduceMotion = rememberReduceMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    LiquidGlassCard(
        modifier = modifier.aumsSpringPress(interactionSource, reduceMotion, pressedScale = 0.97f),
        cornerRadius = 18.dp,
        highlighted = isSelected || isActive,
        glassStrength = AbirGlassStrength.Soft,
        drawShadow = false,
        selectedBrightGlass = true,
        onClick = onClick,
        onLongClick = onOpenMenu,
        interactionSource = interactionSource
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                ArtworkThumbnail(
                    artworkUri = track.artworkUri,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 12.dp,
                    decodeSizeDp = 150.dp
                )
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AbirIcons.GraphicEq,
                            contentDescription = "Playing",
                            tint = palette.onAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                if (isMultiSelectMode) {
                    Icon(
                        imageVector = if (isSelected) AbirIcons.CheckCircle else AbirIcons.RadioButtonUnchecked,
                        contentDescription = if (isSelected) "Selected" else "Not selected",
                        tint = if (isSelected) palette.accent else Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                    )
                } else if (isFavorite) {
                    Icon(
                        imageVector = AbirIcons.Favorite,
                        contentDescription = "Favorite",
                        tint = palette.accent,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isActive) palette.accent else palette.textPrimary,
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
    }
}

@Composable
private fun MusicSummaryCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentTint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        highlighted = selected,
        glassStrength = AbirGlassStrength.Normal,
        drawShadow = false,
        selectedBrightGlass = true,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun PlaylistTrackEntity.toAudioTrack(folderName: String): AudioTrack = AudioTrack(
    id = mediaId,
    uri = trackUri,
    title = title,
    artist = artist,
    album = album,
    albumId = -1L,
    durationMs = durationMs,
    mimeType = "audio/*",
    sizeBytes = 0L,
    dateAddedSec = 0L,
    artworkUri = upgradeLegacyArtworkUri(
        artworkUri = artworkUri,
        trackUri = trackUri,
        albumId = -1L,
        album = album,
        folder = folderName
    ),
    folderName = folderName,
    formatBadge = "PLAYLIST"
)

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.PlaylistWithTracks
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.AudioTrack
import com.example.model.SortField
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.MediaPermissionCard
import com.example.ui.components.SortSelectorBar
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.theme.AbirOptionColors
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration

private enum class MusicSubTab(val label: String) {
    TRACKS("Tracks"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    FAVORITES("Favorites")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicScreen(
    tracks: List<AudioTrack>,
    albums: List<AlbumSummary>,
    artists: List<ArtistSummary>,
    playlists: List<PlaylistWithTracks>,
    favorites: List<AudioTrack>,
    favoriteUris: Set<String>,
    activeTrackUri: String?,
    hasAudioPermission: Boolean,
    isScanning: Boolean,
    sortField: SortField,
    sortAscending: Boolean,
    onChangeSort: (SortField, Boolean) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onRefreshAudio: () -> Unit,
    onPickSafAudio: () -> Unit,
    onPlayQueue: (List<AudioTrack>, Int) -> Unit,
    onPlayPlaylist: (PlaylistWithTracks, Int) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onShareTrack: (AudioTrack) -> Unit,
    onHideTrackToPrivate: (AudioTrack) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddTrackToPlaylist: (Long, AudioTrack) -> Unit,
    onRemoveTrackFromPlaylist: (Long, String) -> Unit,
    contentBottomPadding: Dp
) {
    val palette = LocalAbirPalette.current
    var selectedSubTab by remember { mutableStateOf(MusicSubTab.TRACKS) }
    var searchQuery by remember { mutableStateOf("") }

    var selectedAlbum by remember { mutableStateOf<AlbumSummary?>(null) }
    var selectedArtist by remember { mutableStateOf<ArtistSummary?>(null) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var trackPendingPlaylist by remember { mutableStateOf<AudioTrack?>(null) }

    val selectedPlaylist = remember(playlists, selectedPlaylistId) {
        playlists.firstOrNull { it.playlist.id == selectedPlaylistId }
    }

    BackHandler(enabled = selectedAlbum != null || selectedArtist != null || selectedPlaylist != null) {
        selectedAlbum = null
        selectedArtist = null
        selectedPlaylistId = null
    }

    val filteredTracks = remember(tracks, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) tracks
        else tracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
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
                if (selectedAlbum != null || selectedArtist != null || selectedPlaylist != null) {
                    IconButton(onClick = {
                        selectedAlbum = null
                        selectedArtist = null
                        selectedPlaylistId = null
                    }) {
                        Icon(
                            imageVector = AbirIcons.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.accent
                        )
                    }
                }
                Text(
                    text = when {
                        selectedAlbum != null -> selectedAlbum!!.name
                        selectedArtist != null -> selectedArtist!!.name
                        selectedPlaylist != null -> selectedPlaylist.playlist.name
                        else -> "Music"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onPickSafAudio,
                    modifier = Modifier.testTag("music_pick_saf_button")
                ) {
                    Icon(
                        imageVector = AbirIcons.FolderOpen,
                        contentDescription = "Open Audio File",
                        tint = palette.accent
                    )
                }
                IconButton(
                    onClick = { if (hasAudioPermission) onRefreshAudio() else onRequestAudioPermission() },
                    modifier = Modifier.testTag("music_rescan_button")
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
                            contentDescription = "Scan Music",
                            tint = palette.accent
                        )
                    }
                }
            }
        }

        if (selectedAlbum == null && selectedArtist == null && selectedPlaylist == null) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MusicSubTab.entries) { tab ->
                    LiquidGlassChip(
                        label = tab.label,
                        selected = tab == selectedSubTab,
                        onClick = { selectedSubTab = tab },
                        modifier = Modifier.testTag("music_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedSubTab == MusicSubTab.TRACKS) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search tracks", fontWeight = FontWeight.Bold) },
                    leadingIcon = {
                        Icon(AbirIcons.Search, contentDescription = null, tint = palette.accent)
                    },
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
                        .testTag("music_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                SortSelectorBar(
                    selectedField = sortField,
                    ascending = sortAscending,
                    onSelectSort = onChangeSort
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
        val pullState = rememberPullToRefreshState()
        val musicTint = palette.optionTint(AbirOptionColors.MusicRose, AbirOptionColors.MusicPlum)
        val artistTint = palette.optionTint(AbirOptionColors.NetworkIndigo, AbirOptionColors.OutputViolet)
        val playlistTint = palette.optionTint(AbirOptionColors.AudioFileEmerald, AbirOptionColors.AudioFileTeal)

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
            if (!hasAudioPermission && tracks.isEmpty()) {
                item {
                    MediaPermissionCard(
                        title = "Local Audio",
                        onGrantPermission = onRequestAudioPermission,
                        onPickWithSaf = onPickSafAudio
                    )
                }
            }

            when {
                selectedAlbum != null -> {
                    val albumTracks = tracks.filter { it.albumId == selectedAlbum!!.albumId && it.album == selectedAlbum!!.name }
                    item {
                        PlayAllHeaderRow(
                            countLabel = "${albumTracks.size} Tracks",
                            onPlayAll = { if (albumTracks.isNotEmpty()) onPlayQueue(albumTracks, 0) }
                        )
                    }
                    itemsIndexed(albumTracks, key = { _, t -> t.uri }) { index, track ->
                        AudioTrackRow(
                            track = track,
                            isActive = track.uri == activeTrackUri,
                            isFavorite = favoriteUris.contains(track.uri),
                            onPlay = { onPlayQueue(albumTracks, index) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onAddToPlaylist = { trackPendingPlaylist = track },
                            onShare = { onShareTrack(track) },
                            onHideToPrivate = { onHideTrackToPrivate(track) }
                        )
                    }
                }

                selectedArtist != null -> {
                    val artistTracks = tracks.filter { it.artist == selectedArtist!!.name }
                    item {
                        PlayAllHeaderRow(
                            countLabel = "${artistTracks.size} Tracks",
                            onPlayAll = { if (artistTracks.isNotEmpty()) onPlayQueue(artistTracks, 0) }
                        )
                    }
                    itemsIndexed(artistTracks, key = { _, t -> t.uri }) { index, track ->
                        AudioTrackRow(
                            track = track,
                            isActive = track.uri == activeTrackUri,
                            isFavorite = favoriteUris.contains(track.uri),
                            onPlay = { onPlayQueue(artistTracks, index) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onAddToPlaylist = { trackPendingPlaylist = track },
                            onShare = { onShareTrack(track) },
                            onHideToPrivate = { onHideTrackToPrivate(track) }
                        )
                    }
                }

                selectedPlaylist != null -> {
                    item {
                        PlayAllHeaderRow(
                            countLabel = "${selectedPlaylist.tracks.size} Songs",
                            onPlayAll = { onPlayPlaylist(selectedPlaylist, 0) }
                        )
                    }
                    if (selectedPlaylist.tracks.isEmpty()) {
                        item {
                            EmptyStateGlassCard(
                                icon = AbirIcons.QueueMusic,
                                title = "Empty Playlist"
                            )
                        }
                    } else {
                        itemsIndexed(selectedPlaylist.tracks, key = { _, t -> t.trackUri }) { index, item ->
                            LiquidGlassCard(
                                cornerRadius = 18.dp,
                                onClick = { onPlayPlaylist(selectedPlaylist, index) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ArtworkThumbnail(
                                        artworkUri = item.artworkUri,
                                        contentDescription = item.title,
                                        modifier = Modifier.size(46.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        onRemoveTrackFromPlaylist(selectedPlaylist.playlist.id, item.trackUri)
                                    }) {
                                        Icon(
                                            imageVector = AbirIcons.DeleteOutline,
                                            contentDescription = "Remove from playlist",
                                            tint = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                selectedSubTab == MusicSubTab.TRACKS -> {
                    if (filteredTracks.isEmpty() && hasAudioPermission) {
                        item {
                            EmptyStateGlassCard(
                                icon = AbirIcons.MusicNote,
                                title = "No Audio Found",
                                actionLabel = "Open File",
                                onAction = onPickSafAudio
                            )
                        }
                    } else {
                        itemsIndexed(filteredTracks, key = { _, t -> t.uri }) { index, track ->
                            AudioTrackRow(
                                track = track,
                                isActive = track.uri == activeTrackUri,
                                isFavorite = favoriteUris.contains(track.uri),
                                onPlay = { onPlayQueue(filteredTracks, index) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onAddToPlaylist = { trackPendingPlaylist = track },
                                onShare = { onShareTrack(track) },
                                onHideToPrivate = { onHideTrackToPrivate(track) }
                            )
                        }
                    }
                }

                selectedSubTab == MusicSubTab.ALBUMS -> {
                    if (albums.isEmpty()) {
                        item {
                            EmptyStateGlassCard(
                                icon = AbirIcons.Album,
                                title = "No Albums"
                            )
                        }
                    } else {
                        items(albums, key = { "${it.albumId}_${it.name}" }) { album ->
                            LiquidGlassCard(
                                cornerRadius = 20.dp,
                                gradientColors = musicTint.gradientColors,
                                borderAccentColor = musicTint.accent,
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
                                        cornerRadius = 14.dp
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(
                                        text = album.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = AbirIcons.PlayArrow,
                                        contentDescription = "Open Album",
                                        tint = musicTint.accent
                                    )
                                }
                            }
                        }
                    }
                }

                selectedSubTab == MusicSubTab.ARTISTS -> {
                    if (artists.isEmpty()) {
                        item {
                            EmptyStateGlassCard(
                                icon = AbirIcons.Person,
                                title = "No Artists"
                            )
                        }
                    } else {
                        items(artists, key = { it.name }) { artist ->
                            LiquidGlassCard(
                                cornerRadius = 20.dp,
                                gradientColors = artistTint.gradientColors,
                                borderAccentColor = artistTint.accent,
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
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(AbirOptionColors.NetworkIndigo, AbirOptionColors.OutputViolet)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = AbirIcons.Person,
                                            contentDescription = null,
                                            tint = Color.White
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                selectedSubTab == MusicSubTab.PLAYLISTS -> {
                    item {
                        Button(
                            onClick = { showCreatePlaylistDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_playlist_button")
                        ) {
                            Icon(AbirIcons.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Create Playlist", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    if (playlists.isEmpty()) {
                        item {
                            EmptyStateGlassCard(
                                icon = AbirIcons.QueueMusic,
                                title = "No Playlists"
                            )
                        }
                    } else {
                        items(playlists, key = { it.playlist.id }) { pl ->
                            LiquidGlassCard(
                                cornerRadius = 20.dp,
                                gradientColors = playlistTint.gradientColors,
                                borderAccentColor = playlistTint.accent,
                                onClick = { selectedPlaylistId = pl.playlist.id }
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
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(AbirOptionColors.AudioFileEmerald, AbirOptionColors.AudioFileTeal)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = AbirIcons.QueueMusic,
                                            contentDescription = null,
                                            tint = Color.White
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = pl.playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${pl.tracks.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = playlistTint.accent
                                    )
                                    IconButton(onClick = { onDeletePlaylist(pl.playlist.id) }) {
                                        Icon(
                                            imageVector = AbirIcons.DeleteOutline,
                                            contentDescription = "Delete Playlist",
                                            tint = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                selectedSubTab == MusicSubTab.FAVORITES -> {
                    if (favorites.isEmpty()) {
                        item {
                            EmptyStateGlassCard(
                                icon = AbirIcons.Favorite,
                                title = "No Favorites"
                            )
                        }
                    } else {
                        item {
                            PlayAllHeaderRow(
                                countLabel = "${favorites.size} Favorites",
                                onPlayAll = { onPlayQueue(favorites, 0) }
                            )
                        }
                        itemsIndexed(favorites, key = { _, t -> t.uri }) { index, track ->
                            AudioTrackRow(
                                track = track,
                                isActive = track.uri == activeTrackUri,
                                isFavorite = true,
                                onPlay = { onPlayQueue(favorites, index) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onAddToPlaylist = { trackPendingPlaylist = track },
                                onShare = { onShareTrack(track) },
                                onHideToPrivate = { onHideTrackToPrivate(track) }
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = palette.glassSurfaceElevated,
            title = { Text("New Playlist", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreatePlaylist(newPlaylistName.trim())
                            newPlaylistName = ""
                            showCreatePlaylistDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                ) {
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    trackPendingPlaylist?.let { pendingTrack ->
        AlertDialog(
            onDismissRequest = { trackPendingPlaylist = null },
            containerColor = palette.glassSurfaceElevated,
            title = { Text("Add to Playlist", fontWeight = FontWeight.Bold) },
            text = {
                if (playlists.isEmpty()) {
                    Text("No playlists yet", fontWeight = FontWeight.Bold)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        playlists.forEach { pl ->
                            Surface(
                                onClick = {
                                    onAddTrackToPlaylist(pl.playlist.id, pendingTrack)
                                    trackPendingPlaylist = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = palette.glassSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AbirIcons.QueueMusic,
                                        contentDescription = null,
                                        tint = palette.accent
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(pl.playlist.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    trackPendingPlaylist = null
                    showCreatePlaylistDialog = true
                }) {
                    Text("New Playlist", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { trackPendingPlaylist = null }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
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
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(AbirIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Play All", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AudioTrackRow(
    track: AudioTrack,
    isActive: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
    onHideToPrivate: () -> Unit
) {
    val palette = LocalAbirPalette.current
    var menuExpanded by remember { mutableStateOf(false) }

    val trackTint = palette.optionTint(AbirOptionColors.MusicRose, AbirOptionColors.MusicPlum)
    LiquidGlassCard(
        cornerRadius = 18.dp,
        highlighted = isActive,
        gradientColors = if (isActive) trackTint.gradientColors else null,
        borderAccentColor = if (isActive) trackTint.accent else null,
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkThumbnail(
                artworkUri = track.artworkUri,
                contentDescription = track.title,
                modifier = Modifier.size(46.dp),
                cornerRadius = 12.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isActive) trackTint.accent else palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.accentGlow
                    ) {
                        Text(
                            text = track.formatBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatDuration(track.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) AbirIcons.Favorite else AbirIcons.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) palette.accent else palette.textSecondary
                )
            }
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
                        text = { Text("Add to Playlist", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(AbirIcons.PlaylistAdd, contentDescription = null, tint = palette.accent) },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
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

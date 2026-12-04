package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material3.OutlinedButton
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
import com.example.data.local.NetworkStreamEntity
import com.example.data.local.StreamPlaylistWithItems
import com.example.data.local.XtreamServerEntity
import com.example.model.PlaybackEngine
import com.example.model.StreamProtocol
import com.example.model.XtreamBrowserState
import com.example.model.XtreamContentType
import com.example.model.XtreamStreamItem
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.theme.AbirOptionColors
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette

private enum class NetworkSubTab(val label: String) {
    STREAMS("Streams"),
    PLAYLISTS("Playlists"),
    XTREME("Xtreme")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkScreen(
    savedStreams: List<NetworkStreamEntity>,
    recentStreams: List<NetworkStreamEntity>,
    streamPlaylists: List<StreamPlaylistWithItems>,
    xtreamServers: List<XtreamServerEntity>,
    xtreamState: XtreamBrowserState,
    defaultEngine: PlaybackEngine,
    isImportingM3u: Boolean,
    isRefreshing: Boolean,
    onRefreshAll: () -> Unit,
    onPlayStreamUrl: (url: String, name: String, engine: PlaybackEngine, save: Boolean, userAgent: String?, referrer: String?) -> String?,
    onSaveStreamOnly: (url: String, name: String, engine: PlaybackEngine) -> String?,
    onDeleteStream: (Long) -> Unit,
    onCreateStreamPlaylist: (String) -> Unit,
    onDeleteStreamPlaylist: (Long) -> Unit,
    onRefreshStreamPlaylist: (Long) -> Unit,
    onAddStreamToPlaylist: (Long, String, String, PlaybackEngine) -> Unit,
    onDeleteStreamPlaylistItem: (Long) -> Unit,
    onImportM3uUrl: (name: String, url: String, engine: PlaybackEngine) -> Unit,
    onPickM3uFile: () -> Unit,
    onConnectXtreamServer: (name: String, url: String, user: String, pass: String) -> Unit,
    onConnectSavedXtream: (XtreamServerEntity) -> Unit,
    onDeleteXtreamServer: (Long) -> Unit,
    onSwitchXtreamContentType: (XtreamContentType) -> Unit,
    onRefreshXtreamSection: () -> Unit,
    onSelectXtreamCategory: (String?) -> Unit,
    onSearchXtreamQuery: (String) -> Unit,
    onToggleXtreamLiveFormat: () -> Unit,
    onOpenXtreamSeries: (XtreamStreamItem) -> Unit,
    onCloseXtreamSeries: () -> Unit,
    onDisconnectXtreamServer: () -> Unit,
    onPlayXtreamStream: (name: String, url: String) -> Unit,
    onOpenDownloads: () -> Unit,
    onShareStream: (name: String, url: String) -> Unit,
    contentBottomPadding: Dp
) {
    val palette = LocalAbirPalette.current
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
    var selectedTab by remember { mutableStateOf(NetworkSubTab.STREAMS) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }

    var streamName by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var selectedEngine by remember(defaultEngine) { mutableStateOf(defaultEngine) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var xtreamServerName by remember { mutableStateOf("") }
    var xtreamServerUrl by remember { mutableStateOf("") }
    var xtreamUsername by remember { mutableStateOf("") }
    var xtreamPassword by remember { mutableStateOf("") }
    var showXtreamPassword by remember { mutableStateOf(false) }

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showImportM3uDialog by remember { mutableStateOf(false) }
    var m3uPlaylistName by remember { mutableStateOf("") }
    var m3uPlaylistUrl by remember { mutableStateOf("") }
    var streamPendingPlaylist by remember { mutableStateOf<NetworkStreamEntity?>(null) }
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    var playlistItemNameInput by remember { mutableStateOf("") }
    var playlistItemUrlInput by remember { mutableStateOf("") }
    var playlistSearchQuery by remember(selectedPlaylistId) { mutableStateOf("") }
    var selectedPlaylistCategory by remember(selectedPlaylistId) { mutableStateOf<String?>(null) }

    val selectedPlaylist = remember(streamPlaylists, selectedPlaylistId) {
        streamPlaylists.firstOrNull { it.playlist.id == selectedPlaylistId }
    }

    BackHandler(
        enabled = selectedPlaylist != null ||
            (selectedTab == NetworkSubTab.XTREME &&
                (xtreamState.selectedSeries != null || xtreamState.activeServer != null))
    ) {
        when {
            selectedPlaylist != null -> selectedPlaylistId = null
            xtreamState.selectedSeries != null -> onCloseXtreamSeries()
            xtreamState.activeServer != null -> onDisconnectXtreamServer()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedPlaylist != null) {
                IconButton(onClick = { selectedPlaylistId = null }) {
                    Icon(
                        imageVector = AbirIcons.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.accent
                    )
                }
            }
            Text(
                text = selectedPlaylist?.playlist?.name ?: "Network",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selectedPlaylist != null) {
                IconButton(
                    onClick = { showAddToPlaylistDialog = true },
                    modifier = Modifier.testTag("playlist_add_url_button")
                ) {
                    Icon(
                        imageVector = AbirIcons.Add,
                        contentDescription = "Add URL to Playlist",
                        tint = palette.accent
                    )
                }
            }
            if (selectedPlaylist != null && !selectedPlaylist.playlist.sourceUrl.isNullOrBlank()) {
                IconButton(
                    onClick = { onRefreshStreamPlaylist(selectedPlaylist.playlist.id) },
                    enabled = !isImportingM3u,
                    modifier = Modifier.testTag("playlist_detail_refresh_button")
                ) {
                    if (isImportingM3u) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = palette.accent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = AbirIcons.Refresh,
                            contentDescription = "Update Playlist",
                            tint = palette.accent
                        )
                    }
                }
            }
            if (selectedTab == NetworkSubTab.PLAYLISTS && selectedPlaylist == null) {
                IconButton(onClick = onPickM3uFile) {
                    Icon(
                        imageVector = AbirIcons.FolderOpen,
                        contentDescription = "Import M3U File",
                        tint = palette.accent
                    )
                }
            }
            IconButton(
                onClick = onOpenDownloads,
                modifier = Modifier.testTag("network_open_downloads_button")
            ) {
                Icon(
                    imageVector = AbirIcons.Download,
                    contentDescription = "Downloads",
                    tint = palette.accent
                )
            }
        }

        if (selectedPlaylist == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NetworkSubTab.entries.forEach { tab ->
                    LiquidGlassChip(
                        label = tab.label,
                        selected = tab == selectedTab,
                        onClick = { selectedTab = tab },
                        modifier = Modifier.testTag("network_tab_${tab.name.lowercase()}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        val pullState = rememberPullToRefreshState()
        val channelTint = palette.optionTint(AbirOptionColors.AudioFileEmerald, AbirOptionColors.VideoBlue)
        val playlistTint = palette.optionTint(AbirOptionColors.DownloadCyan, AbirOptionColors.DownloadIndigo)
        val streamFormTint = palette.optionTint(AbirOptionColors.NetworkIndigo, AbirOptionColors.NetworkSky)

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefreshAll,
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
                    top = 4.dp,
                    bottom = contentBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            when {
                selectedPlaylist != null -> {
                    val playlistCategories = selectedPlaylist.items
                        .map { it.category.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                    val q = playlistSearchQuery.trim().lowercase()
                    val filteredChannels = selectedPlaylist.items.filter { ch ->
                        (selectedPlaylistCategory == null || ch.category.trim() == selectedPlaylistCategory) &&
                            (q.isEmpty() || ch.name.lowercase().contains(q) || ch.category.lowercase().contains(q))
                    }

                    if (selectedPlaylist.items.isNotEmpty()) {
                        item(key = "playlist_search_cats") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = playlistSearchQuery,
                                    onValueChange = { playlistSearchQuery = it },
                                    label = { Text("Search channels", fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(AbirIcons.Search, contentDescription = null, tint = palette.accent) },
                                    trailingIcon = {
                                        if (playlistSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { playlistSearchQuery = "" }) {
                                                Icon(AbirIcons.Close, contentDescription = "Clear", tint = palette.textSecondary)
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.glassBorder,
                                        focusedContainerColor = palette.glassSurface,
                                        unfocusedContainerColor = palette.glassSurface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("playlist_search_input")
                                )

                                if (playlistCategories.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item {
                                            LiquidGlassChip(
                                                label = "All",
                                                selected = selectedPlaylistCategory == null,
                                                onClick = { selectedPlaylistCategory = null }
                                            )
                                        }
                                        items(playlistCategories, key = { "plcat_$it" }) { cat ->
                                            LiquidGlassChip(
                                                label = cat,
                                                selected = selectedPlaylistCategory == cat,
                                                onClick = { selectedPlaylistCategory = cat }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (filteredChannels.isEmpty()) {
                        item {
                            EmptyStateGlassCard(
                                icon = AbirIcons.QueueMusic,
                                title = if (selectedPlaylist.items.isEmpty()) "Empty Playlist" else "No Channels Found"
                            )
                        }
                    } else {
                        items(filteredChannels, key = { it.id }) { channel ->
                            val proto = runCatching { StreamProtocol.valueOf(channel.protocol) }
                                .getOrDefault(StreamProtocol.detect(channel.url))
                            LiquidGlassCard(
                                cornerRadius = 20.dp,
                                gradientColors = channelTint.gradientColors,
                                borderAccentColor = channelTint.accent,
                                onClick = {
                                    val engine = runCatching { PlaybackEngine.valueOf(channel.preferredEngine) }
                                        .getOrDefault(defaultEngine)
                                    onPlayStreamUrl(
                                        channel.url,
                                        channel.name,
                                        engine,
                                        false,
                                        channel.userAgent,
                                        channel.referrer
                                    )
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ArtworkThumbnail(
                                        artworkUri = channel.logoUrl,
                                        contentDescription = channel.name,
                                        modifier = Modifier.size(46.dp),
                                        cornerRadius = 12.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = channel.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (channel.category.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = channel.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.accentGlow
                                    ) {
                                        Text(
                                            text = proto.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    IconButton(onClick = { onShareStream(channel.name, channel.url) }) {
                                        Icon(
                                            imageVector = AbirIcons.Share,
                                            contentDescription = "Share Stream",
                                            tint = palette.textSecondary
                                        )
                                    }
                                    IconButton(onClick = { onDeleteStreamPlaylistItem(channel.id) }) {
                                        Icon(
                                            imageVector = AbirIcons.DeleteOutline,
                                            contentDescription = "Remove",
                                            tint = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                selectedTab == NetworkSubTab.PLAYLISTS -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showCreatePlaylistDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("network_create_playlist_button")
                            ) {
                                Icon(AbirIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Playlist", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showImportM3uDialog = true },
                                border = BorderStroke(1.dp, palette.glassBorder),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("network_import_m3u_button")
                            ) {
                                if (isImportingM3u) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = palette.accent,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(AbirIcons.Link, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Import M3U", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                }
                            }
                        }
                    }

                    if (streamPlaylists.isEmpty()) {
                        item {
                            EmptyStateGlassCard(
                                icon = AbirIcons.QueueMusic,
                                title = "No Stream Playlists",
                                actionLabel = "Import M3U",
                                onAction = { showImportM3uDialog = true }
                            )
                        }
                    } else {
                        items(streamPlaylists, key = { it.playlist.id }) { pl ->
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
                                                    listOf(AbirOptionColors.DownloadCyan, AbirOptionColors.DownloadIndigo)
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
                                        text = "${pl.items.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = playlistTint.accent
                                    )
                                    if (!pl.playlist.sourceUrl.isNullOrBlank()) {
                                        IconButton(
                                            onClick = { onRefreshStreamPlaylist(pl.playlist.id) },
                                            enabled = !isImportingM3u,
                                            modifier = Modifier.testTag("playlist_refresh_${pl.playlist.id}")
                                        ) {
                                            Icon(
                                                imageVector = AbirIcons.Refresh,
                                                contentDescription = "Update Playlist",
                                                tint = palette.accent
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteStreamPlaylist(pl.playlist.id) }) {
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

                selectedTab == NetworkSubTab.XTREME -> {
                    xtreamServerItems(
                        xtreamServers = xtreamServers,
                        xtreamState = xtreamState,
                        serverNameInput = xtreamServerName,
                        onServerNameChange = { xtreamServerName = it },
                        serverUrlInput = xtreamServerUrl,
                        onServerUrlChange = { xtreamServerUrl = it },
                        usernameInput = xtreamUsername,
                        onUsernameChange = { xtreamUsername = it },
                        passwordInput = xtreamPassword,
                        onPasswordChange = { xtreamPassword = it },
                        showPassword = showXtreamPassword,
                        onToggleShowPassword = { showXtreamPassword = !showXtreamPassword },
                        onConnectAndSave = {
                            onConnectXtreamServer(
                                xtreamServerName,
                                xtreamServerUrl,
                                xtreamUsername,
                                xtreamPassword
                            )
                        },
                        onConnectSaved = onConnectSavedXtream,
                        onDeleteServer = onDeleteXtreamServer,
                        onSwitchContentType = onSwitchXtreamContentType,
                        onRefreshSection = onRefreshXtreamSection,
                        onSelectCategory = onSelectXtreamCategory,
                        onSearchQueryChange = onSearchXtreamQuery,
                        onToggleLiveFormat = onToggleXtreamLiveFormat,
                        onPlayStream = onPlayXtreamStream,
                        onOpenSeries = onOpenXtreamSeries,
                        onDisconnect = onDisconnectXtreamServer,
                        onShareStream = onShareStream
                    )
                }

                else -> {
                    // Add Stream Card
                    item {
                        LiquidGlassCard(
                            cornerRadius = 24.dp,
                            gradientColors = streamFormTint.gradientColors,
                            borderAccentColor = streamFormTint.accent
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                AbirOptionColors.NetworkIndigo,
                                                AbirOptionColors.NetworkSky,
                                                AbirOptionColors.OutputMagenta.copy(alpha = 0.85f)
                                            )
                                        )
                                    )
                            ) {
                                Text(
                                    text = "Open Stream URL",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(horizontal = 18.dp, vertical = 14.dp)
                                )
                            }

                            Column(modifier = Modifier.padding(18.dp)) {
                                OutlinedTextField(
                                    value = streamName,
                                    onValueChange = { streamName = it },
                                    label = { Text("Stream Name", fontWeight = FontWeight.Bold) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.glassBorder,
                                        focusedContainerColor = palette.glassSurface,
                                        unfocusedContainerColor = palette.glassSurface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("network_stream_name_input")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = streamUrl,
                                    onValueChange = {
                                        streamUrl = it
                                        if (validationError != null) validationError = null
                                    },
                                    label = { Text("Stream URL", fontWeight = FontWeight.Bold) },
                                    placeholder = { Text("http / https / m3u8 / mpd / rtsp / rtmp") },
                                    leadingIcon = {
                                        Icon(AbirIcons.Link, contentDescription = null, tint = palette.accent)
                                    },
                                    singleLine = true,
                                    isError = validationError != null,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.glassBorder,
                                        focusedContainerColor = palette.glassSurface,
                                        unfocusedContainerColor = palette.glassSurface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("network_stream_url_input")
                                )

                                validationError?.let { err ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = AbirIcons.ErrorOutline,
                                            contentDescription = null,
                                            tint = ErrorCoral,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = err,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ErrorCoral
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(PlaybackEngine.entries) { engine ->
                                        LiquidGlassChip(
                                            label = engine.label,
                                            selected = engine == selectedEngine,
                                            onClick = { selectedEngine = engine }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val err = onPlayStreamUrl(streamUrl, streamName, selectedEngine, true, null, null)
                                            if (err != null) validationError = err
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accent,
                                            contentColor = palette.onAccent
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("network_play_save_button")
                                    ) {
                                        Icon(AbirIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Save & Play", fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val err = onSaveStreamOnly(streamUrl, streamName, selectedEngine)
                                            if (err != null) {
                                                validationError = err
                                            } else {
                                                streamUrl = ""
                                                streamName = ""
                                            }
                                        },
                                        border = BorderStroke(1.dp, palette.glassBorder),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.testTag("network_save_only_button")
                                    ) {
                                        Icon(
                                            imageVector = AbirIcons.BookmarkAdd,
                                            contentDescription = "Save Stream",
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Save", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                    }
                                }
                            }
                        }
                    }

                    // Saved Streams
                    item {
                        Text(
                            text = "Saved Streams",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                    }
                    if (savedStreams.isEmpty()) {
                        item {
                            EmptyStateGlassCard(
                                icon = AbirIcons.Language,
                                title = "No Saved Streams"
                            )
                        }
                    } else {
                        items(savedStreams, key = { "saved_${it.id}" }) { stream ->
                            StreamRowCard(
                                stream = stream,
                                onPlay = {
                                    val engine = runCatching { PlaybackEngine.valueOf(stream.preferredEngine) }
                                        .getOrDefault(PlaybackEngine.AUTO)
                                    onPlayStreamUrl(stream.url, stream.name, engine, false, null, null)
                                },
                                onShare = { onShareStream(stream.name, stream.url) },
                                onAddToPlaylist = { streamPendingPlaylist = stream },
                                onDelete = { onDeleteStream(stream.id) }
                            )
                        }
                    }

                    // Recent Streams
                    if (recentStreams.isNotEmpty()) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AbirIcons.History,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Recent Streams",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                        }
                        items(recentStreams, key = { "recent_${it.id}" }) { stream ->
                            StreamRowCard(
                                stream = stream,
                                onPlay = {
                                    val engine = runCatching { PlaybackEngine.valueOf(stream.preferredEngine) }
                                        .getOrDefault(PlaybackEngine.AUTO)
                                    onPlayStreamUrl(stream.url, stream.name, engine, false, null, null)
                                },
                                onShare = { onShareStream(stream.name, stream.url) },
                                onAddToPlaylist = { streamPendingPlaylist = stream },
                                onDelete = { onDeleteStream(stream.id) }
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
            title = { Text("New Stream Playlist", fontWeight = FontWeight.Bold) },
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
                            onCreateStreamPlaylist(newPlaylistName.trim())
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

    if (showImportM3uDialog) {
        AlertDialog(
            onDismissRequest = { showImportM3uDialog = false },
            containerColor = palette.glassSurfaceElevated,
            title = { Text("Import M3U Playlist", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = m3uPlaylistName,
                        onValueChange = { m3uPlaylistName = it },
                        label = { Text("Playlist Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = m3uPlaylistUrl,
                        onValueChange = { m3uPlaylistUrl = it },
                        label = { Text("M3U / M3U8 URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportM3uUrl(m3uPlaylistName, m3uPlaylistUrl, selectedEngine)
                        m3uPlaylistName = ""
                        m3uPlaylistUrl = ""
                        showImportM3uDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                ) {
                    Text("Import", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportM3uDialog = false }) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    streamPendingPlaylist?.let { stream ->
        AlertDialog(
            onDismissRequest = { streamPendingPlaylist = null },
            containerColor = palette.glassSurfaceElevated,
            title = { Text("Add to Playlist", fontWeight = FontWeight.Bold) },
            text = {
                if (streamPlaylists.isEmpty()) {
                    Text("No stream playlists yet", fontWeight = FontWeight.Bold)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        streamPlaylists.forEach { pl ->
                            Surface(
                                onClick = {
                                    val engine = runCatching { PlaybackEngine.valueOf(stream.preferredEngine) }
                                        .getOrDefault(defaultEngine)
                                    onAddStreamToPlaylist(pl.playlist.id, stream.name, stream.url, engine)
                                    streamPendingPlaylist = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = palette.glassSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(AbirIcons.QueueMusic, contentDescription = null, tint = palette.accent)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(pl.playlist.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    streamPendingPlaylist = null
                    showCreatePlaylistDialog = true
                }) {
                    Text("New Playlist", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { streamPendingPlaylist = null }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showAddToPlaylistDialog && selectedPlaylist != null) {
        AlertDialog(
            onDismissRequest = { showAddToPlaylistDialog = false },
            containerColor = palette.glassSurfaceElevated,
            title = { Text("Add Stream to Playlist", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = playlistItemNameInput,
                        onValueChange = { playlistItemNameInput = it },
                        label = { Text("Title (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = playlistItemUrlInput,
                        onValueChange = { playlistItemUrlInput = it },
                        label = { Text("Video / Stream URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = playlistItemUrlInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddStreamToPlaylist(
                                selectedPlaylist.playlist.id,
                                playlistItemNameInput.trim(),
                                trimmed,
                                defaultEngine
                            )
                            playlistItemNameInput = ""
                            playlistItemUrlInput = ""
                            showAddToPlaylistDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    )
                ) {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddToPlaylistDialog = false }) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    xtreamState.selectedSeries?.let { seriesDetail ->
        XtreamSeriesEpisodesDialog(
            series = seriesDetail,
            onPlayEpisode = onPlayXtreamStream,
            onDismiss = onCloseXtreamSeries
        )
    }
}

@Composable
private fun StreamRowCard(
    stream: NetworkStreamEntity,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val protocol = runCatching { StreamProtocol.valueOf(stream.protocol) }
        .getOrDefault(StreamProtocol.detect(stream.url))
    val streamTint = palette.optionTint(AbirOptionColors.NetworkIndigo, AbirOptionColors.NetworkSky)

    LiquidGlassCard(
        cornerRadius = 20.dp,
        gradientColors = streamTint.gradientColors,
        borderAccentColor = streamTint.accent,
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(AbirOptionColors.NetworkIndigo, AbirOptionColors.NetworkSky)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AbirIcons.PlayArrow,
                    contentDescription = "Play Stream",
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stream.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.accentGlow
                    ) {
                        Text(
                            text = protocol.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                stream.lastError?.let { err ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = ErrorCoral,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onShare) {
                Icon(
                    imageVector = AbirIcons.Share,
                    contentDescription = "Share Stream",
                    tint = palette.textSecondary
                )
            }
            IconButton(onClick = onAddToPlaylist) {
                Icon(
                    imageVector = AbirIcons.PlaylistAdd,
                    contentDescription = "Add to Playlist",
                    tint = palette.textSecondary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = AbirIcons.DeleteOutline,
                    contentDescription = "Delete Stream",
                    tint = palette.textSecondary
                )
            }
        }
    }
}

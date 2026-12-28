package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.NetworkStreamEntity
import com.example.data.local.StreamPlaylistEntity
import com.example.data.local.StreamPlaylistItemEntity
import com.example.data.local.StreamPlaylistWithItems
import com.example.data.local.XtreamServerEntity
import com.example.model.PlaybackEngine
import com.example.model.StreamProtocol
import com.example.model.XtreamBrowserState
import com.example.model.XtreamContentType
import com.example.model.XtreamStreamItem
import com.example.ui.components.AbirGlassDefaults
import com.example.ui.components.AbirGlassStrength
import com.example.ui.components.AbirIcons
import com.example.ui.components.abirGlass
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.CompactGlassSearchBar
import com.example.ui.components.ConfirmDeleteGlassDialog
import com.example.ui.components.EditNetworkStreamDialog
import com.example.ui.components.EditStreamPlaylistDialog
import com.example.ui.components.EditXtreamServerDialog
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.FrostedCircleIconButton
import com.example.ui.components.GlassMenuOption
import com.example.ui.components.LiquidGlassActionDialog
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassSegmentedBar
import com.example.ui.components.MultiSelectGlassBar
import com.example.ui.components.accentGlowHalo
import com.example.ui.components.performTapVibration
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette

private enum class NetworkSubTab(val label: String) {
    STREAMS("Streams"),
    PLAYLISTS("Playlists"),
    XTREME("Xtreme")
}

private sealed interface NetworkMenuTarget {
    data class Stream(val stream: NetworkStreamEntity) : NetworkMenuTarget
    data class StreamPlaylist(val pl: StreamPlaylistWithItems) : NetworkMenuTarget
    data class StreamChannel(val channel: StreamPlaylistItemEntity) : NetworkMenuTarget
    data class XtreamServer(val server: XtreamServerEntity) : NetworkMenuTarget
    data class XtreamItem(val item: XtreamStreamItem) : NetworkMenuTarget
}

private sealed interface NetworkPendingDelete {
    data class Streams(val ids: List<Long>, val label: String) : NetworkPendingDelete
    data class Playlists(val ids: List<Long>, val label: String) : NetworkPendingDelete
    data class Channels(val ids: List<Long>, val label: String) : NetworkPendingDelete
    data class XtreamServers(val ids: List<Long>, val label: String) : NetworkPendingDelete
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
    onEditStream: (id: Long, name: String, url: String, engine: PlaybackEngine) -> String?,
    onDeleteStream: (Long) -> Unit,
    onDeleteStreams: (List<Long>) -> Unit,
    onCreateStreamPlaylist: (String) -> Unit,
    onEditStreamPlaylist: (playlistId: Long, name: String, sourceUrl: String?, refreshAfterSave: Boolean) -> Unit,
    onDeleteStreamPlaylist: (Long) -> Unit,
    onDeleteStreamPlaylists: (List<Long>) -> Unit,
    onRefreshStreamPlaylist: (Long) -> Unit,
    onAddStreamToPlaylist: (Long, String, String, PlaybackEngine) -> Unit,
    onDeleteStreamPlaylistItem: (Long) -> Unit,
    onDeleteStreamPlaylistItems: (List<Long>) -> Unit,
    onImportM3uUrl: (name: String, url: String, engine: PlaybackEngine) -> Unit,
    onPickM3uFile: () -> Unit,
    onConnectXtreamServer: (name: String, url: String, user: String, pass: String) -> Unit,
    onConnectSavedXtream: (XtreamServerEntity) -> Unit,
    onEditXtreamServer: (id: Long, name: String, serverUrl: String, username: String, password: String, reconnectAfterSave: Boolean) -> String?,
    onDeleteXtreamServer: (Long) -> Unit,
    onDeleteXtreamServers: (List<Long>) -> Unit,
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
    requestedTabIndex: Int? = null,
    onConsumeRequestedTab: () -> Unit = {},
    contentBottomPadding: Dp
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var selectedTab by remember { mutableStateOf(NetworkSubTab.STREAMS) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(requestedTabIndex) {
        val req = requestedTabIndex ?: return@LaunchedEffect
        val target = NetworkSubTab.entries.getOrNull(req)
        if (target != null) {
            selectedPlaylistId = null
            selectedTab = target
        }
        onConsumeRequestedTab()
    }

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

    // Context Menu, Edit Dialogs, Multi-Select & Delete Confirmations
    var activeMenuTarget by remember { mutableStateOf<NetworkMenuTarget?>(null) }
    var editingStream by remember { mutableStateOf<NetworkStreamEntity?>(null) }
    var editingStreamPlaylist by remember { mutableStateOf<StreamPlaylistEntity?>(null) }
    var editingXtreamServer by remember { mutableStateOf<XtreamServerEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<NetworkPendingDelete?>(null) }

    var isMultiSelectMode by remember { mutableStateOf(false) }
    var selectedStreamIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedPlaylistIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedChannelIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedServerIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    fun exitMultiSelect() {
        isMultiSelectMode = false
        selectedStreamIds = emptySet()
        selectedPlaylistIds = emptySet()
        selectedChannelIds = emptySet()
        selectedServerIds = emptySet()
    }

    val selectedPlaylist = remember(streamPlaylists, selectedPlaylistId) {
        streamPlaylists.firstOrNull { it.playlist.id == selectedPlaylistId }
    }

    val allVisibleStreams = remember(savedStreams, recentStreams) {
        (savedStreams + recentStreams).distinctBy { it.id }
    }

    val filteredPlaylistChannels = remember(selectedPlaylist, playlistSearchQuery, selectedPlaylistCategory) {
        if (selectedPlaylist == null) {
            emptyList()
        } else {
            val q = playlistSearchQuery.trim().lowercase()
            selectedPlaylist.items.filter { ch ->
                (selectedPlaylistCategory == null || ch.category.trim() == selectedPlaylistCategory) &&
                    (q.isEmpty() || ch.name.lowercase().contains(q) || ch.category.lowercase().contains(q))
            }
        }
    }

    val playlistCategories = remember(selectedPlaylist) {
        selectedPlaylist?.items
            ?.map { it.category.trim() }
            ?.filter { it.isNotBlank() }
            ?.distinct()
            .orEmpty()
    }

    val filteredXtreamItems = remember(xtreamState.items, xtreamState.searchQuery, xtreamState.selectedCategoryId) {
        val q = xtreamState.searchQuery.trim().lowercase()
        val catId = xtreamState.selectedCategoryId
        xtreamState.items.filter { item ->
            (catId == null || item.categoryId == catId) &&
                (q.isEmpty() || item.name.lowercase().contains(q))
        }
    }

    val canMultiSelectCurrent = when {
        selectedPlaylist != null -> filteredPlaylistChannels.isNotEmpty()
        selectedTab == NetworkSubTab.STREAMS -> allVisibleStreams.isNotEmpty()
        selectedTab == NetworkSubTab.PLAYLISTS -> streamPlaylists.isNotEmpty()
        selectedTab == NetworkSubTab.XTREME && xtreamState.activeServer == null -> xtreamServers.isNotEmpty()
        else -> false
    }

    BackHandler(
        enabled = isMultiSelectMode ||
            selectedPlaylist != null ||
            (selectedTab == NetworkSubTab.XTREME &&
                (xtreamState.selectedSeries != null || xtreamState.activeServer != null))
    ) {
        when {
            isMultiSelectMode -> exitMultiSelect()
            selectedPlaylist != null -> {
                exitMultiSelect()
                selectedPlaylistId = null
            }
            xtreamState.selectedSeries != null -> onCloseXtreamSeries()
            xtreamState.activeServer != null -> onDisconnectXtreamServer()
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
            // Compact Header (max 2 trailing action buttons so titles never clip)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedPlaylist != null) {
                    FrostedCircleIconButton(
                        icon = AbirIcons.ArrowBack,
                        contentDescription = "Back",
                        onClick = {
                            exitMultiSelect()
                            selectedPlaylistId = null
                        }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedPlaylist?.playlist?.name ?: "Network",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedPlaylist != null) {
                            "${selectedPlaylist.items.size} channels · Hold for options"
                        } else {
                            "Streams, M3U & Xtreme IPTV"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedPlaylist != null && !isMultiSelectMode) {
                        FrostedCircleIconButton(
                            icon = AbirIcons.Add,
                            contentDescription = "Add URL to Playlist",
                            onClick = { showAddToPlaylistDialog = true },
                            modifier = Modifier.testTag("playlist_add_url_button")
                        )
                    } else if (selectedPlaylist == null && canMultiSelectCurrent) {
                        FrostedCircleIconButton(
                            icon = if (isMultiSelectMode) AbirIcons.Close else AbirIcons.SelectAll,
                            contentDescription = if (isMultiSelectMode) "Exit multi-select" else "Select multiple",
                            tint = if (isMultiSelectMode) palette.accent else palette.textPrimary,
                            onClick = {
                                if (isMultiSelectMode) exitMultiSelect() else isMultiSelectMode = true
                            },
                            modifier = Modifier.testTag("network_select_mode_button")
                        )
                    }
                    FrostedCircleIconButton(
                        icon = AbirIcons.Download,
                        contentDescription = "Downloads",
                        onClick = onOpenDownloads,
                        modifier = Modifier.testTag("network_open_downloads_button")
                    )
                }
            }

        if (isMultiSelectMode) {
            val activeIdsCount: Int
            val allSelected: Boolean
            val toggleAllAction: () -> Unit
            val deleteAction: () -> Unit
            when {
                selectedPlaylist != null -> {
                    val visibleIds = filteredPlaylistChannels.map { it.id }.toSet()
                    activeIdsCount = selectedChannelIds.size
                    allSelected = visibleIds.isNotEmpty() && selectedChannelIds.containsAll(visibleIds)
                    toggleAllAction = {
                        selectedChannelIds = if (allSelected) emptySet() else visibleIds
                    }
                    deleteAction = {
                        val ids = selectedChannelIds.toList()
                        if (ids.isNotEmpty()) {
                            pendingDelete = NetworkPendingDelete.Channels(ids, "${ids.size} channel(s)")
                        }
                    }
                }
                selectedTab == NetworkSubTab.PLAYLISTS -> {
                    val visibleIds = streamPlaylists.map { it.playlist.id }.toSet()
                    activeIdsCount = selectedPlaylistIds.size
                    allSelected = visibleIds.isNotEmpty() && selectedPlaylistIds.containsAll(visibleIds)
                    toggleAllAction = {
                        selectedPlaylistIds = if (allSelected) emptySet() else visibleIds
                    }
                    deleteAction = {
                        val ids = selectedPlaylistIds.toList()
                        if (ids.isNotEmpty()) {
                            pendingDelete = NetworkPendingDelete.Playlists(ids, "${ids.size} playlist(s)")
                        }
                    }
                }
                selectedTab == NetworkSubTab.XTREME && xtreamState.activeServer == null -> {
                    val visibleIds = xtreamServers.map { it.id }.toSet()
                    activeIdsCount = selectedServerIds.size
                    allSelected = visibleIds.isNotEmpty() && selectedServerIds.containsAll(visibleIds)
                    toggleAllAction = {
                        selectedServerIds = if (allSelected) emptySet() else visibleIds
                    }
                    deleteAction = {
                        val ids = selectedServerIds.toList()
                        if (ids.isNotEmpty()) {
                            pendingDelete = NetworkPendingDelete.XtreamServers(ids, "${ids.size} Xtreme server(s)")
                        }
                    }
                }
                else -> {
                    val visibleIds = allVisibleStreams.map { it.id }.toSet()
                    activeIdsCount = selectedStreamIds.size
                    allSelected = visibleIds.isNotEmpty() && selectedStreamIds.containsAll(visibleIds)
                    toggleAllAction = {
                        selectedStreamIds = if (allSelected) emptySet() else visibleIds
                    }
                    deleteAction = {
                        val ids = selectedStreamIds.toList()
                        if (ids.isNotEmpty()) {
                            pendingDelete = NetworkPendingDelete.Streams(ids, "${ids.size} stream(s)")
                        }
                    }
                }
            }

            MultiSelectGlassBar(
                selectedCount = activeIdsCount,
                allSelected = allSelected,
                onToggleSelectAll = toggleAllAction,
                onClose = { exitMultiSelect() },
                onDeleteSelected = deleteAction,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
        } else if (selectedPlaylist == null) {
            // UI 2.0 Dark Glass Mode Selector Row (equal height)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NetworkModeGlassCard(
                    title = NetworkSubTab.STREAMS.label,
                    countLabel = "${allVisibleStreams.size} saved",
                    icon = AbirIcons.Link,
                    selected = selectedTab == NetworkSubTab.STREAMS,
                    onClick = {
                        exitMultiSelect()
                        selectedTab = NetworkSubTab.STREAMS
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("network_tab_streams")
                )
                NetworkModeGlassCard(
                    title = "IPTV / M3U",
                    countLabel = "${streamPlaylists.size} lists",
                    icon = AbirIcons.Tv,
                    selected = selectedTab == NetworkSubTab.PLAYLISTS,
                    onClick = {
                        exitMultiSelect()
                        selectedTab = NetworkSubTab.PLAYLISTS
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("network_tab_playlists")
                )
                NetworkModeGlassCard(
                    title = NetworkSubTab.XTREME.label,
                    countLabel = "${xtreamServers.size} servers",
                    icon = AbirIcons.Radio,
                    selected = selectedTab == NetworkSubTab.XTREME,
                    onClick = {
                        exitMultiSelect()
                        selectedTab = NetworkSubTab.XTREME
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("network_tab_xtreme")
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        val pullState = rememberPullToRefreshState()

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
            val viewKey = if (selectedPlaylist != null) {
                "playlist_${selectedPlaylist.playlist.id}"
            } else {
                selectedTab.name
            }

            AnimatedContent(
                targetState = viewKey,
                transitionSpec = {
                    androidx.compose.animation.core.tween<Float>(110).let { spec ->
                        fadeIn(spec) togetherWith fadeOut(androidx.compose.animation.core.tween(80))
                    }
                },
                label = "networkContentFade"
            ) { currentKey ->
                val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when {
                        currentKey.startsWith("playlist_") && selectedPlaylist != null -> {
                            item(key = "playlist_search_cats") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (selectedPlaylist.items.isNotEmpty()) {
                                            CompactGlassSearchBar(
                                                query = playlistSearchQuery,
                                                onQueryChange = { playlistSearchQuery = it },
                                                placeholder = "Search channels...",
                                                inputTestTag = "playlist_search_input",
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                        if (!selectedPlaylist.playlist.sourceUrl.isNullOrBlank() && !isMultiSelectMode) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .abirGlass(
                                                        shape = CircleShape,
                                                        strength = AbirGlassStrength.Normal,
                                                        isDark = palette.isDark
                                                    )
                                                    .clip(CircleShape)
                                                    .clickable(enabled = !isImportingM3u) {
                                                        performTapVibration(context, haptics)
                                                        onRefreshStreamPlaylist(selectedPlaylist.playlist.id)
                                                    }
                                                    .testTag("playlist_detail_refresh_button"),
                                                contentAlignment = Alignment.Center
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
                                                        tint = palette.textPrimary,
                                                        modifier = Modifier.size(21.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (canMultiSelectCurrent) {
                                            FrostedCircleIconButton(
                                                icon = if (isMultiSelectMode) AbirIcons.Close else AbirIcons.SelectAll,
                                                contentDescription = if (isMultiSelectMode) "Exit multi-select" else "Select multiple",
                                                tint = if (isMultiSelectMode) palette.accent else palette.textPrimary,
                                                onClick = {
                                                    if (isMultiSelectMode) exitMultiSelect() else isMultiSelectMode = true
                                                },
                                                modifier = Modifier.testTag("network_select_mode_button")
                                            )
                                        }
                                    }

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

                            if (filteredPlaylistChannels.isEmpty()) {
                                item {
                                    EmptyStateGlassCard(
                                        icon = AbirIcons.QueueMusic,
                                        title = if (selectedPlaylist.items.isEmpty()) "Empty Playlist" else "No Channels Found"
                                    )
                                }
                            } else {
                                items(filteredPlaylistChannels, key = { it.id }, contentType = { "stream_channel" }) { channel ->
                                    val proto = remember(channel.protocol, channel.url) {
                                        runCatching { StreamProtocol.valueOf(channel.protocol) }
                                            .getOrDefault(StreamProtocol.detect(channel.url))
                                    }
                                    val isSelected = selectedChannelIds.contains(channel.id)
                                    LiquidGlassCard(
                                        cornerRadius = 20.dp,
                                        highlighted = isSelected,
                                        glassStrength = AbirGlassStrength.Soft,
                                        drawShadow = false,
                                        selectedBrightGlass = true,
                                        onClick = {
                                            if (isMultiSelectMode) {
                                                performTapVibration(context, haptics)
                                                selectedChannelIds = if (isSelected) {
                                                    selectedChannelIds - channel.id
                                                } else {
                                                    selectedChannelIds + channel.id
                                                }
                                            } else {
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
                                        },
                                        onLongClick = {
                                            if (isMultiSelectMode) {
                                                selectedChannelIds = if (isSelected) {
                                                    selectedChannelIds - channel.id
                                                } else {
                                                    selectedChannelIds + channel.id
                                                }
                                            } else {
                                                activeMenuTarget = NetworkMenuTarget.StreamChannel(channel)
                                            }
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (isMultiSelectMode) {
                                                Icon(
                                                    imageVector = if (isSelected) AbirIcons.CheckCircle else AbirIcons.RadioButtonUnchecked,
                                                    contentDescription = if (isSelected) "Selected" else "Not selected",
                                                    tint = if (isSelected) palette.accent else palette.textSecondary,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                            }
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
                                            Box(
                                                modifier = Modifier.abirGlass(
                                                    shape = RoundedCornerShape(10.dp),
                                                    strength = AbirGlassStrength.Soft,
                                                    isDark = palette.isDark,
                                                    drawShadow = false
                                                )
                                            ) {
                                                Text(
                                                    text = proto.badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            if (!isMultiSelectMode) {
                                                IconButton(
                                                    onClick = { activeMenuTarget = NetworkMenuTarget.StreamChannel(channel) },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("stream_channel_menu_${channel.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = AbirIcons.MoreVert,
                                                        contentDescription = "Channel options",
                                                        tint = palette.textSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        currentKey == NetworkSubTab.PLAYLISTS.name -> {
                            if (!isMultiSelectMode) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { showCreatePlaylistDialog = true },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.accent,
                                                contentColor = palette.onAccent
                                            ),
                                            shape = RoundedCornerShape(24.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("network_create_playlist_button")
                                        ) {
                                            Icon(AbirIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "New List",
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { showImportM3uDialog = true },
                                            border = BorderStroke(1.dp, palette.divider),
                                            shape = RoundedCornerShape(24.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("network_import_m3u_button")
                                        ) {
                                            if (isImportingM3u) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    color = palette.accent,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(AbirIcons.Link, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Import M3U",
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        FrostedCircleIconButton(
                                            icon = AbirIcons.FolderOpen,
                                            contentDescription = "Import M3U File",
                                            onClick = onPickM3uFile,
                                            modifier = Modifier.testTag("network_pick_m3u_file_button")
                                        )
                                    }
                                }
                            }

                            if (recentStreams.isNotEmpty() && !isMultiSelectMode) {
                                item(key = "iptv_recently_watched") {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Recently Watched",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.textPrimary
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            items(recentStreams.take(8), key = { "iptv_rec_${it.id}" }) { stream ->
                                                LiquidGlassCard(
                                                    modifier = Modifier.width(176.dp),
                                                    cornerRadius = 16.dp,
                                                    glassStrength = AbirGlassStrength.Soft,
                                                    drawShadow = false,
                                                    onClick = {
                                                        val engine = runCatching { PlaybackEngine.valueOf(stream.preferredEngine) }
                                                            .getOrDefault(defaultEngine)
                                                        onPlayStreamUrl(stream.url, stream.name, engine, false, null, null)
                                                    }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = AbirIcons.Tv,
                                                            contentDescription = null,
                                                            tint = palette.secondaryAccent,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = stream.name,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.textPrimary,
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
                                    val isSelected = selectedPlaylistIds.contains(pl.playlist.id)
                                    LiquidGlassCard(
                                        cornerRadius = 22.dp,
                                        highlighted = isSelected,
                                        glassStrength = AbirGlassStrength.Soft,
                                        drawShadow = false,
                                        selectedBrightGlass = true,
                                        onClick = {
                                            if (isMultiSelectMode) {
                                                performTapVibration(context, haptics)
                                                selectedPlaylistIds = if (isSelected) {
                                                    selectedPlaylistIds - pl.playlist.id
                                                } else {
                                                    selectedPlaylistIds + pl.playlist.id
                                                }
                                            } else {
                                                selectedPlaylistId = pl.playlist.id
                                            }
                                        },
                                        onLongClick = {
                                            if (isMultiSelectMode) {
                                                selectedPlaylistIds = if (isSelected) {
                                                    selectedPlaylistIds - pl.playlist.id
                                                } else {
                                                    selectedPlaylistIds + pl.playlist.id
                                                }
                                            } else {
                                                activeMenuTarget = NetworkMenuTarget.StreamPlaylist(pl)
                                            }
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (isMultiSelectMode) {
                                                Icon(
                                                    imageVector = if (isSelected) AbirIcons.CheckCircle else AbirIcons.RadioButtonUnchecked,
                                                    contentDescription = if (isSelected) "Selected" else "Not selected",
                                                    tint = if (isSelected) palette.accent else palette.textSecondary,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(46.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(palette.secondaryAccent.copy(alpha = 0.14f))
                                                        .border(1.dp, palette.secondaryAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = AbirIcons.QueueMusic,
                                                        contentDescription = null,
                                                        tint = palette.secondaryAccent
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pl.playlist.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = buildString {
                                                        append("${pl.items.size} channels")
                                                        if (!pl.playlist.sourceUrl.isNullOrBlank()) {
                                                            append(" · M3U link")
                                                        }
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (!isMultiSelectMode) {
                                                if (!pl.playlist.sourceUrl.isNullOrBlank()) {
                                                    IconButton(
                                                        onClick = { onRefreshStreamPlaylist(pl.playlist.id) },
                                                        enabled = !isImportingM3u,
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .testTag("playlist_refresh_${pl.playlist.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = AbirIcons.Refresh,
                                                            contentDescription = "Update Playlist",
                                                            tint = palette.textPrimary
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { activeMenuTarget = NetworkMenuTarget.StreamPlaylist(pl) },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("stream_playlist_menu_${pl.playlist.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = AbirIcons.MoreVert,
                                                        contentDescription = "Playlist options",
                                                        tint = palette.textSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        currentKey == NetworkSubTab.XTREME.name -> {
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
                                onOpenServerMenu = { server ->
                                    activeMenuTarget = NetworkMenuTarget.XtreamServer(server)
                                },
                                onEditActiveServer = { server ->
                                    editingXtreamServer = server
                                },
                                isMultiSelectMode = isMultiSelectMode,
                                selectedServerIds = selectedServerIds,
                                onToggleSelectServer = { id ->
                                    selectedServerIds = if (selectedServerIds.contains(id)) {
                                        selectedServerIds - id
                                    } else {
                                        selectedServerIds + id
                                    }
                                },
                                onSwitchContentType = onSwitchXtreamContentType,
                                onRefreshSection = onRefreshXtreamSection,
                                onSelectCategory = onSelectXtreamCategory,
                                onSearchQueryChange = onSearchXtreamQuery,
                                onToggleLiveFormat = onToggleXtreamLiveFormat,
                                onPlayStream = onPlayXtreamStream,
                                onOpenSeries = onOpenXtreamSeries,
                                onDisconnect = onDisconnectXtreamServer,
                                onOpenItemMenu = { item ->
                                    activeMenuTarget = NetworkMenuTarget.XtreamItem(item)
                                },
                                filteredXtreamItems = filteredXtreamItems
                            )
                        }

                        else -> {
                            if (!isMultiSelectMode) {
                                item {
                                    LiquidGlassCard(
                                        cornerRadius = 24.dp,
                                        glassStrength = AbirGlassStrength.Normal,
                                        drawShadow = true
                                    ) {
                                        Column(modifier = Modifier.padding(18.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(palette.accentContainer)
                                                        .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = AbirIcons.Link,
                                                        contentDescription = null,
                                                        tint = palette.accent,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(
                                                        text = "Open Stream URL",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = palette.textPrimary
                                                    )
                                                    Text(
                                                        text = "HLS, DASH, RTSP, RTMP & Direct Video",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = palette.textSecondary
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(10.dp))
                                            val detectedProto = remember(streamUrl) {
                                                if (streamUrl.isBlank()) null else StreamProtocol.detect(streamUrl)
                                            }
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                contentPadding = PaddingValues(end = 4.dp)
                                            ) {
                                                items(StreamProtocol.entries, key = { it.name }) { proto ->
                                                    val isMatched = detectedProto == proto
                                                    val darkAccent = AbirGlassDefaults.isDarkAccent(palette.accent)
                                                    Box(
                                                        modifier = Modifier.abirGlass(
                                                            shape = RoundedCornerShape(10.dp),
                                                            strength = if (isMatched) AbirGlassStrength.Normal else AbirGlassStrength.Soft,
                                                            isDark = palette.isDark,
                                                            drawShadow = false,
                                                            borderWidth = if (isMatched) 1.5.dp else 1.dp,
                                                            accentTint = if (isMatched && !darkAccent) palette.accent else null,
                                                            accentFillAlpha = if (isMatched && !darkAccent) (if (palette.isDark) 0.16f else 0.11f) else 0f,
                                                            borderTint = if (isMatched) (if (darkAccent) Color.White else palette.accent) else null,
                                                            borderBrighter = isMatched
                                                        )
                                                    ) {
                                                        Text(
                                                            text = proto.badge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (isMatched) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                            color = if (isMatched) palette.textPrimary else palette.textSecondary,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(12.dp))

                                            val streamFieldColors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = palette.textPrimary,
                                                unfocusedTextColor = palette.textPrimary,
                                                cursorColor = palette.accent,
                                                focusedLabelColor = palette.accent,
                                                unfocusedLabelColor = palette.textSecondary,
                                                focusedBorderColor = palette.accent,
                                                unfocusedBorderColor = Color.White.copy(alpha = if (palette.isDark) 0.38f else 0.80f),
                                                focusedContainerColor = Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.54f),
                                                unfocusedContainerColor = Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.42f)
                                            )

                                            OutlinedTextField(
                                                value = streamName,
                                                onValueChange = { streamName = it },
                                                label = { Text("Stream Name", fontWeight = FontWeight.SemiBold) },
                                                singleLine = true,
                                                shape = RoundedCornerShape(16.dp),
                                                colors = streamFieldColors,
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
                                                label = { Text("Stream URL", fontWeight = FontWeight.SemiBold) },
                                                placeholder = { Text("http / https / m3u8 / mpd / rtsp / rtmp") },
                                                leadingIcon = {
                                                    Icon(AbirIcons.Link, contentDescription = null, tint = palette.textSecondary)
                                                },
                                                singleLine = true,
                                                isError = validationError != null,
                                                shape = RoundedCornerShape(16.dp),
                                                colors = streamFieldColors,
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

                                            LiquidGlassSegmentedBar(
                                                options = PlaybackEngine.entries,
                                                selectedOption = selectedEngine,
                                                labelFor = { it.label },
                                                onSelectOption = { selectedEngine = it }
                                            )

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
                                                    shape = RoundedCornerShape(24.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .accentGlowHalo(palette.accentGlow, cornerRadius = 24.dp, spread = 4.dp)
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .testTag("network_play_save_button")
                                                ) {
                                                    Icon(AbirIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Save & Play", fontWeight = FontWeight.ExtraBold)
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .abirGlass(
                                                            shape = RoundedCornerShape(24.dp),
                                                            strength = AbirGlassStrength.Soft,
                                                            isDark = palette.isDark,
                                                            drawShadow = false,
                                                            borderBrighter = true
                                                        )
                                                        .clip(RoundedCornerShape(24.dp))
                                                        .clickable(
                                                            onClick = {
                                                                val err = onSaveStreamOnly(streamUrl, streamName, selectedEngine)
                                                                if (err != null) {
                                                                    validationError = err
                                                                } else {
                                                                    streamUrl = ""
                                                                    streamName = ""
                                                                }
                                                            }
                                                        )
                                                        .padding(horizontal = 20.dp)
                                                        .testTag("network_save_only_button"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = AbirIcons.BookmarkAdd,
                                                            contentDescription = "Save Stream",
                                                            tint = palette.textPrimary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Save", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "Saved Streams",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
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
                                    val isSelected = selectedStreamIds.contains(stream.id)
                                    StreamRowCard(
                                        stream = stream,
                                        isMultiSelectMode = isMultiSelectMode,
                                        isSelected = isSelected,
                                        onPlay = {
                                            val engine = runCatching { PlaybackEngine.valueOf(stream.preferredEngine) }
                                                .getOrDefault(PlaybackEngine.AUTO)
                                            onPlayStreamUrl(stream.url, stream.name, engine, false, null, null)
                                        },
                                        onToggleSelect = {
                                            selectedStreamIds = if (isSelected) {
                                                selectedStreamIds - stream.id
                                            } else {
                                                selectedStreamIds + stream.id
                                            }
                                        },
                                        onOpenMenu = { activeMenuTarget = NetworkMenuTarget.Stream(stream) }
                                    )
                                }
                            }

                            if (recentStreams.isNotEmpty()) {
                                item {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = AbirIcons.History,
                                            contentDescription = null,
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Recent Streams",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.textPrimary
                                        )
                                    }
                                }
                                items(recentStreams, key = { "recent_${it.id}" }) { stream ->
                                    val isSelected = selectedStreamIds.contains(stream.id)
                                    StreamRowCard(
                                        stream = stream,
                                        isMultiSelectMode = isMultiSelectMode,
                                        isSelected = isSelected,
                                        onPlay = {
                                            val engine = runCatching { PlaybackEngine.valueOf(stream.preferredEngine) }
                                                .getOrDefault(PlaybackEngine.AUTO)
                                            onPlayStreamUrl(stream.url, stream.name, engine, false, null, null)
                                        },
                                        onToggleSelect = {
                                            selectedStreamIds = if (isSelected) {
                                                selectedStreamIds - stream.id
                                            } else {
                                                selectedStreamIds + stream.id
                                            }
                                        },
                                        onOpenMenu = { activeMenuTarget = NetworkMenuTarget.Stream(stream) }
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

    // Translucent Liquid Glass 3-Dot / Long-Press Action Menu
    when (val target = activeMenuTarget) {
        is NetworkMenuTarget.Stream -> {
            val stream = target.stream
            LiquidGlassActionDialog(
                title = stream.name,
                subtitle = stream.url,
                headerIcon = AbirIcons.Language,
                options = listOf(
                    GlassMenuOption(
                        label = "Play Stream",
                        icon = AbirIcons.PlayArrow,
                        testTag = "glass_menu_stream_play"
                    ) {
                        val engine = runCatching { PlaybackEngine.valueOf(stream.preferredEngine) }
                            .getOrDefault(PlaybackEngine.AUTO)
                        onPlayStreamUrl(stream.url, stream.name, engine, false, null, null)
                    },
                    GlassMenuOption(
                        label = "Edit Stream Details",
                        subtitle = "Change name, link & engine",
                        icon = AbirIcons.Edit,
                        testTag = "glass_menu_stream_edit"
                    ) {
                        editingStream = stream
                    },
                    GlassMenuOption(
                        label = "Add to Stream Playlist",
                        icon = AbirIcons.PlaylistAdd
                    ) {
                        streamPendingPlaylist = stream
                    },
                    GlassMenuOption(
                        label = "Share Stream Link",
                        icon = AbirIcons.Share
                    ) {
                        onShareStream(stream.name, stream.url)
                    },
                    GlassMenuOption(
                        label = "Select Multiple",
                        icon = AbirIcons.SelectAll
                    ) {
                        isMultiSelectMode = true
                        selectedStreamIds = setOf(stream.id)
                    },
                    GlassMenuOption(
                        label = "Delete Stream",
                        icon = AbirIcons.DeleteOutline,
                        isDestructive = true,
                        testTag = "glass_menu_stream_delete"
                    ) {
                        pendingDelete = NetworkPendingDelete.Streams(listOf(stream.id), "\"${stream.name}\"")
                    }
                ),
                onDismiss = { activeMenuTarget = null }
            )
        }

        is NetworkMenuTarget.StreamPlaylist -> {
            val pl = target.pl
            val opts = buildList {
                add(
                    GlassMenuOption(
                        label = "Open Playlist",
                        subtitle = "${pl.items.size} channels",
                        icon = AbirIcons.PlayArrow
                    ) {
                        selectedPlaylistId = pl.playlist.id
                    }
                )
                add(
                    GlassMenuOption(
                        label = "Edit Playlist Details",
                        subtitle = "Edit name & M3U link",
                        icon = AbirIcons.Edit,
                        testTag = "glass_menu_stream_playlist_edit"
                    ) {
                        editingStreamPlaylist = pl.playlist
                    }
                )
                if (!pl.playlist.sourceUrl.isNullOrBlank()) {
                    add(
                        GlassMenuOption(
                            label = "Update Channels Now",
                            icon = AbirIcons.Refresh
                        ) {
                            onRefreshStreamPlaylist(pl.playlist.id)
                        }
                    )
                }
                add(
                    GlassMenuOption(
                        label = "Select Multiple",
                        icon = AbirIcons.SelectAll
                    ) {
                        isMultiSelectMode = true
                        selectedPlaylistIds = setOf(pl.playlist.id)
                    }
                )
                add(
                    GlassMenuOption(
                        label = "Delete Playlist",
                        icon = AbirIcons.DeleteOutline,
                        isDestructive = true,
                        testTag = "glass_menu_stream_playlist_delete"
                    ) {
                        pendingDelete = NetworkPendingDelete.Playlists(listOf(pl.playlist.id), "\"${pl.playlist.name}\"")
                    }
                )
            }
            LiquidGlassActionDialog(
                title = pl.playlist.name,
                subtitle = pl.playlist.sourceUrl ?: "${pl.items.size} channels",
                headerIcon = AbirIcons.QueueMusic,
                options = opts,
                onDismiss = { activeMenuTarget = null }
            )
        }

        is NetworkMenuTarget.StreamChannel -> {
            val ch = target.channel
            LiquidGlassActionDialog(
                title = ch.name,
                subtitle = ch.category.ifBlank { ch.url },
                artworkUri = ch.logoUrl,
                headerIcon = AbirIcons.PlayArrow,
                options = listOf(
                    GlassMenuOption(
                        label = "Play Channel",
                        icon = AbirIcons.PlayArrow
                    ) {
                        val engine = runCatching { PlaybackEngine.valueOf(ch.preferredEngine) }
                            .getOrDefault(defaultEngine)
                        onPlayStreamUrl(ch.url, ch.name, engine, false, ch.userAgent, ch.referrer)
                    },
                    GlassMenuOption(
                        label = "Share Channel Link",
                        icon = AbirIcons.Share
                    ) {
                        onShareStream(ch.name, ch.url)
                    },
                    GlassMenuOption(
                        label = "Select Multiple",
                        icon = AbirIcons.SelectAll
                    ) {
                        isMultiSelectMode = true
                        selectedChannelIds = setOf(ch.id)
                    },
                    GlassMenuOption(
                        label = "Remove Channel",
                        icon = AbirIcons.DeleteOutline,
                        isDestructive = true
                    ) {
                        pendingDelete = NetworkPendingDelete.Channels(listOf(ch.id), "\"${ch.name}\"")
                    }
                ),
                onDismiss = { activeMenuTarget = null }
            )
        }

        is NetworkMenuTarget.XtreamServer -> {
            val server = target.server
            LiquidGlassActionDialog(
                title = server.name,
                subtitle = "${server.serverUrl} · ${server.username}",
                headerIcon = AbirIcons.Language,
                options = listOf(
                    GlassMenuOption(
                        label = "Connect & Play",
                        icon = AbirIcons.PlayArrow,
                        testTag = "glass_menu_xtream_connect"
                    ) {
                        onConnectSavedXtream(server)
                    },
                    GlassMenuOption(
                        label = "Edit Server Details",
                        subtitle = "Name, URL, username & password",
                        icon = AbirIcons.Edit,
                        testTag = "glass_menu_xtream_edit"
                    ) {
                        editingXtreamServer = server
                    },
                    GlassMenuOption(
                        label = "Select Multiple",
                        icon = AbirIcons.SelectAll
                    ) {
                        isMultiSelectMode = true
                        selectedServerIds = setOf(server.id)
                    },
                    GlassMenuOption(
                        label = "Delete Server",
                        icon = AbirIcons.DeleteOutline,
                        isDestructive = true,
                        testTag = "glass_menu_xtream_delete"
                    ) {
                        pendingDelete = NetworkPendingDelete.XtreamServers(listOf(server.id), "\"${server.name}\"")
                    }
                ),
                onDismiss = { activeMenuTarget = null }
            )
        }

        is NetworkMenuTarget.XtreamItem -> {
            val item = target.item
            val opts = buildList {
                add(
                    GlassMenuOption(
                        label = if (item.contentType == XtreamContentType.SERIES) "Browse Episodes" else "Play Now",
                        icon = AbirIcons.PlayArrow
                    ) {
                        if (item.contentType == XtreamContentType.SERIES) {
                            onOpenXtreamSeries(item)
                        } else {
                            onPlayXtreamStream(item.name, item.streamUrl)
                        }
                    }
                )
                if (item.contentType != XtreamContentType.SERIES) {
                    add(
                        GlassMenuOption(
                            label = "Share Stream Link",
                            icon = AbirIcons.Share
                        ) {
                            onShareStream(item.name, item.streamUrl)
                        }
                    )
                }
            }
            LiquidGlassActionDialog(
                title = item.name,
                subtitle = item.contentType.label,
                artworkUri = item.streamIcon,
                headerIcon = AbirIcons.Language,
                options = opts,
                onDismiss = { activeMenuTarget = null }
            )
        }

        null -> Unit
    }

    // Edit Dialogs
    editingStream?.let { stream ->
        EditNetworkStreamDialog(
            stream = stream,
            onSave = { name, url, engine -> onEditStream(stream.id, name, url, engine) },
            onDismiss = { editingStream = null }
        )
    }

    editingStreamPlaylist?.let { pl ->
        EditStreamPlaylistDialog(
            playlist = pl,
            onSave = { name, sourceUrl, refresh ->
                onEditStreamPlaylist(pl.id, name, sourceUrl, refresh)
            },
            onDismiss = { editingStreamPlaylist = null }
        )
    }

    editingXtreamServer?.let { server ->
        EditXtreamServerDialog(
            server = server,
            onSave = { name, url, user, pass, reconnect ->
                onEditXtreamServer(server.id, name, url, user, pass, reconnect)
            },
            onDismiss = { editingXtreamServer = null }
        )
    }

    // Delete Confirmation Dialog
    when (val del = pendingDelete) {
        is NetworkPendingDelete.Streams -> {
            ConfirmDeleteGlassDialog(
                title = "Delete Stream?",
                message = "Remove ${del.label} from your Network list?",
                onConfirm = {
                    if (del.ids.size == 1) onDeleteStream(del.ids.first()) else onDeleteStreams(del.ids)
                    pendingDelete = null
                    exitMultiSelect()
                },
                onDismiss = { pendingDelete = null }
            )
        }

        is NetworkPendingDelete.Playlists -> {
            ConfirmDeleteGlassDialog(
                title = "Delete Playlist?",
                message = "Delete ${del.label} and all its saved channels?",
                onConfirm = {
                    if (del.ids.size == 1) onDeleteStreamPlaylist(del.ids.first()) else onDeleteStreamPlaylists(del.ids)
                    pendingDelete = null
                    exitMultiSelect()
                },
                onDismiss = { pendingDelete = null }
            )
        }

        is NetworkPendingDelete.Channels -> {
            ConfirmDeleteGlassDialog(
                title = "Remove Channel?",
                message = "Remove ${del.label} from this playlist?",
                confirmLabel = "Remove",
                onConfirm = {
                    if (del.ids.size == 1) onDeleteStreamPlaylistItem(del.ids.first()) else onDeleteStreamPlaylistItems(del.ids)
                    pendingDelete = null
                    exitMultiSelect()
                },
                onDismiss = { pendingDelete = null }
            )
        }

        is NetworkPendingDelete.XtreamServers -> {
            ConfirmDeleteGlassDialog(
                title = "Delete Server?",
                message = "Delete saved Xtreme server ${del.label}?",
                onConfirm = {
                    if (del.ids.size == 1) onDeleteXtreamServer(del.ids.first()) else onDeleteXtreamServers(del.ids)
                    pendingDelete = null
                    exitMultiSelect()
                },
                onDismiss = { pendingDelete = null }
            )
        }

        null -> Unit
    }

    if (showCreatePlaylistDialog) {
        com.example.ui.components.LiquidGlassDialogFrame(
            title = "New Stream Playlist",
            onDismiss = { showCreatePlaylistDialog = false },
            bottomButtons = {
                com.example.ui.components.GlassDialogPillButton(
                    text = "Cancel",
                    onClick = { showCreatePlaylistDialog = false }
                )
                com.example.ui.components.GlassDialogPillButton(
                    text = "Create",
                    primary = true,
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreateStreamPlaylist(newPlaylistName.trim())
                            newPlaylistName = ""
                            showCreatePlaylistDialog = false
                        }
                    }
                )
            }
        ) {
            OutlinedTextField(
                value = newPlaylistName,
                onValueChange = { newPlaylistName = it },
                label = { Text("Playlist name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = palette.accent,
                    focusedLabelColor = palette.accent,
                    unfocusedLabelColor = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark),
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.glassBorder,
                    focusedContainerColor = palette.glassSurface,
                    unfocusedContainerColor = palette.glassSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showImportM3uDialog) {
        val dlgFieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.accent,
            focusedLabelColor = palette.accent,
            unfocusedLabelColor = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark),
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.glassBorder,
            focusedContainerColor = palette.glassSurface,
            unfocusedContainerColor = palette.glassSurface
        )
        com.example.ui.components.LiquidGlassDialogFrame(
            title = "Import M3U Playlist",
            onDismiss = { showImportM3uDialog = false },
            bottomButtons = {
                com.example.ui.components.GlassDialogPillButton(
                    text = "Cancel",
                    onClick = { showImportM3uDialog = false }
                )
                com.example.ui.components.GlassDialogPillButton(
                    text = "Import",
                    primary = true,
                    onClick = {
                        onImportM3uUrl(m3uPlaylistName, m3uPlaylistUrl, selectedEngine)
                        m3uPlaylistName = ""
                        m3uPlaylistUrl = ""
                        showImportM3uDialog = false
                    }
                )
            }
        ) {
            OutlinedTextField(
                value = m3uPlaylistName,
                onValueChange = { m3uPlaylistName = it },
                label = { Text("Playlist Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = dlgFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = m3uPlaylistUrl,
                onValueChange = { m3uPlaylistUrl = it },
                label = { Text("M3U / M3U8 URL") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = dlgFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    streamPendingPlaylist?.let { stream ->
        com.example.ui.components.LiquidGlassDialogFrame(
            title = "Add to Playlist",
            headerIcon = AbirIcons.QueueMusic,
            onDismiss = { streamPendingPlaylist = null },
            bottomButtons = {
                com.example.ui.components.GlassDialogPillButton(
                    text = "Close",
                    onClick = { streamPendingPlaylist = null }
                )
                com.example.ui.components.GlassDialogPillButton(
                    text = "New Playlist",
                    primary = true,
                    onClick = {
                        streamPendingPlaylist = null
                        showCreatePlaylistDialog = true
                    }
                )
            }
        ) {
            if (streamPlaylists.isEmpty()) {
                Text(
                    text = "No stream playlists yet",
                    fontWeight = FontWeight.Bold,
                    color = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark)
                )
            } else {
                streamPlaylists.forEach { pl ->
                    com.example.ui.components.GlassDialogOptionRow(
                        onClick = {
                            val engine = runCatching { PlaybackEngine.valueOf(stream.preferredEngine) }
                                .getOrDefault(defaultEngine)
                            onAddStreamToPlaylist(pl.playlist.id, stream.name, stream.url, engine)
                            streamPendingPlaylist = null
                        }
                    ) {
                        Icon(AbirIcons.QueueMusic, contentDescription = null, tint = palette.accent)
                        Spacer(modifier = Modifier.width(10.dp))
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

    if (showAddToPlaylistDialog && selectedPlaylist != null) {
        val addFieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.accent,
            focusedLabelColor = palette.accent,
            unfocusedLabelColor = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark),
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.glassBorder,
            focusedContainerColor = palette.glassSurface,
            unfocusedContainerColor = palette.glassSurface
        )
        com.example.ui.components.LiquidGlassDialogFrame(
            title = "Add Stream to Playlist",
            onDismiss = { showAddToPlaylistDialog = false },
            bottomButtons = {
                com.example.ui.components.GlassDialogPillButton(
                    text = "Cancel",
                    onClick = { showAddToPlaylistDialog = false }
                )
                com.example.ui.components.GlassDialogPillButton(
                    text = "Add",
                    primary = true,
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
                    }
                )
            }
        ) {
            OutlinedTextField(
                value = playlistItemNameInput,
                onValueChange = { playlistItemNameInput = it },
                label = { Text("Title (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = addFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = playlistItemUrlInput,
                onValueChange = { playlistItemUrlInput = it },
                label = { Text("Video / Stream URL") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = addFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
        }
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
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    onPlay: () -> Unit,
    onToggleSelect: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val protocol = remember(stream.protocol, stream.url) {
        runCatching { StreamProtocol.valueOf(stream.protocol) }
            .getOrDefault(StreamProtocol.detect(stream.url))
    }

    LiquidGlassCard(
        cornerRadius = 22.dp,
        highlighted = isSelected,
        glassStrength = AbirGlassStrength.Soft,
        drawShadow = false,
        selectedBrightGlass = true,
        onClick = {
            if (isMultiSelectMode) {
                performTapVibration(context, haptics)
                onToggleSelect()
            } else {
                onPlay()
            }
        },
        onLongClick = {
            if (isMultiSelectMode) {
                onToggleSelect()
            } else {
                onOpenMenu()
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelectMode) {
                Icon(
                    imageVector = if (isSelected) AbirIcons.CheckCircle else AbirIcons.RadioButtonUnchecked,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(26.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.accentContainer)
                        .border(1.dp, palette.accent.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AbirIcons.PlayArrow,
                        contentDescription = "Play Stream",
                        tint = palette.accent
                    )
                }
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
                    Box(
                        modifier = Modifier.abirGlass(
                            shape = RoundedCornerShape(10.dp),
                            strength = AbirGlassStrength.Soft,
                            isDark = palette.isDark,
                            drawShadow = false
                        )
                    ) {
                        Text(
                            text = protocol.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = stream.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                stream.lastError?.let { err ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = ErrorCoral,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!isMultiSelectMode) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("stream_row_menu_${stream.id}")
                ) {
                    Icon(
                        imageVector = AbirIcons.MoreVert,
                        contentDescription = "Stream options",
                        tint = palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun NetworkModeGlassCard(
    title: String,
    countLabel: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val cardShape = remember { RoundedCornerShape(18.dp) }
    val darkAccent = remember(palette.accent) { AbirGlassDefaults.isDarkAccent(palette.accent) }

    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        highlighted = selected,
        glassStrength = if (selected) AbirGlassStrength.Normal else AbirGlassStrength.Soft,
        drawShadow = selected,
        borderWidth = if (selected) 1.5.dp else 1.dp,
        selectedBrightGlass = true,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        when {
                            selected && !darkAccent -> palette.accent
                            selected -> Color.White.copy(alpha = if (palette.isDark) 0.28f else 0.78f)
                            else -> palette.accentContainer
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = when {
                        selected && !darkAccent -> palette.onAccent
                        selected -> palette.textPrimary
                        else -> palette.accent
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) palette.secondaryAccent else palette.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

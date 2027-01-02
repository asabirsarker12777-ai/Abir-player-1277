package com.example.ui

import android.app.Application
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AbirPlayerApp
import com.example.data.converter.AudioExtractFormat
import com.example.data.converter.ConvertedAudioResult
import com.example.data.converter.VideoToAudioConverter
import com.example.data.converter.VideoToAudioUiState
import com.example.data.download.MediaDownloadManager
import com.example.data.download.YoutubeExtractor
import com.example.data.local.DownloadItemEntity
import com.example.data.local.FavoriteTrackEntity
import com.example.data.local.NetworkStreamEntity
import com.example.data.local.PlaybackProgressEntity
import com.example.data.local.PlaylistWithTracks
import com.example.data.local.PrivateMediaEntity
import com.example.data.local.XtreamServerEntity
import com.example.data.mediastore.MediaDeleteHelper
import com.example.data.mediastore.MediaDeleteOutcome
import com.example.data.mediastore.upgradeLegacyArtworkUri
import com.example.data.network.XtreamApiClient
import com.example.data.preferences.PlayerSettings
import com.example.data.update.AppUpdateInfo
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateUiState
import com.example.data.update.UpdateCheckOutcome
import com.example.data.update.UpdateCheckScheduler
import com.example.data.update.UpdateNotificationHelper
import com.example.BuildConfig
import com.example.model.ActiveVideoRequest
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.AudioOutputDevice
import com.example.model.AudioPlaybackState
import com.example.model.AudioTrack
import com.example.model.BackgroundPreset
import com.example.model.DownloadMediaType
import com.example.model.DownloadOption
import com.example.model.DownloadStatus
import com.example.model.EqualizerUiState
import com.example.model.InspectedMediaInfo
import com.example.model.MusicFolderSummary
import com.example.model.PlaybackEngine
import com.example.model.PrivateLockType
import com.example.model.SleepTimerState
import com.example.model.SortField
import com.example.model.VideoFolderSummary
import com.example.model.VideoItem
import com.example.model.XtreamBrowserState
import com.example.model.XtreamContentType
import com.example.model.XtreamStreamItem
import com.example.player.AudioControllerManager
import com.example.player.AudioOutputHelper
import com.example.player.PlaybackService
import com.example.ui.util.ExternalIntentHelper
import com.example.ui.util.PendingM3uImport
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

data class PendingDeleteRequest(
    val intentSender: IntentSender,
    val pendingUris: List<String>
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AbirPlayerApp
    private val repository = app.repository
    val audioController = AudioControllerManager(application)
    val audioOutputHelper = AudioOutputHelper(application)

    val settings: StateFlow<PlayerSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerSettings())

    private val _islandSettingsLoaded = MutableStateFlow(false)
    val islandSettingsLoaded: StateFlow<Boolean> = _islandSettingsLoaded.asStateFlow()

    private val _islandPlaybackPromptSeq = MutableStateFlow(0)
    val islandPlaybackPromptSeq: StateFlow<Int> = _islandPlaybackPromptSeq.asStateFlow()

    private val musicSortSpec = settings
        .map { it.musicSortField to it.musicSortAscending }
        .distinctUntilChanged()

    private val videoSortSpec = settings
        .map { it.videoSortField to it.videoSortAscending }
        .distinctUntilChanged()

    val audioTracks: StateFlow<List<AudioTrack>> = combine(
        repository.audioTracks,
        musicSortSpec
    ) { tracks, (field, ascending) ->
        sortAudioTracks(tracks, field, ascending)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioPlaybackState: StateFlow<AudioPlaybackState> = audioController.state

    val activeTrackUri: StateFlow<String?> = audioPlaybackState
        .map { it.currentTrack?.uri }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val hasMiniPlayerTrack: StateFlow<Boolean> = activeTrackUri
        .map { it != null }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val albums: StateFlow<List<AlbumSummary>> = audioTracks.map { tracks ->
        tracks.groupBy { it.albumId to it.album }
            .map { (key, items) ->
                val first = items.first()
                AlbumSummary(
                    albumId = key.first,
                    name = key.second,
                    artist = first.artist,
                    artworkUri = items.firstNotNullOfOrNull { it.artworkUri },
                    trackCount = items.size
                )
            }
            .sortedBy { it.name.lowercase() }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<ArtistSummary>> = audioTracks.map { tracks ->
        tracks.groupBy { it.artist }
            .map { (artist, items) ->
                ArtistSummary(
                    name = artist,
                    trackCount = items.size,
                    albumCount = items.asSequence().map { it.album }.distinct().count()
                )
            }
            .sortedBy { it.name.lowercase() }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val musicFolders: StateFlow<List<MusicFolderSummary>> = audioTracks.map { tracks ->
        tracks.groupBy { it.folderName.ifBlank { "Music" } }
            .map { (folder, items) ->
                MusicFolderSummary(
                    name = folder,
                    trackCount = items.size,
                    artworkUri = items.firstNotNullOfOrNull { it.artworkUri }
                )
            }
            .sortedByDescending { it.trackCount }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val videos: StateFlow<List<VideoItem>> = combine(
        repository.videos,
        videoSortSpec
    ) { list, (field, ascending) ->
        sortVideos(list, field, ascending)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val videoFolders: StateFlow<List<VideoFolderSummary>> = videos.map { list ->
        list.groupBy { it.bucketId to it.folderName }
            .map { (key, items) ->
                VideoFolderSummary(
                    bucketId = key.first,
                    name = key.second,
                    videoCount = items.size
                )
            }
            .sortedByDescending { it.videoCount }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteUris: StateFlow<Set<String>> = repository.favoriteUris
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val favoriteTracks: StateFlow<List<AudioTrack>> = combine(
        audioTracks,
        repository.favorites
    ) { localTracks, favEntities ->
        val localByUri = localTracks.associateBy { it.uri }
        favEntities.map { fav ->
            localByUri[fav.uri] ?: fav.toAudioTrack()
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistWithTracks>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedStreams: StateFlow<List<NetworkStreamEntity>> = repository.savedStreams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentStreams: StateFlow<List<NetworkStreamEntity>> = repository.recentStreams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val streamPlaylists: StateFlow<List<com.example.data.local.StreamPlaylistWithItems>> = repository.streamPlaylists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val xtreamServers: StateFlow<List<XtreamServerEntity>> = repository.xtreamServers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _xtreamState = MutableStateFlow(XtreamBrowserState())
    val xtreamState: StateFlow<XtreamBrowserState> = _xtreamState.asStateFlow()

    val recentVideoProgress: StateFlow<List<PlaybackProgressEntity>> = repository.recentVideoProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadItemEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadSpeeds: StateFlow<Map<Long, Long>> = repository.downloadSpeeds

    val recentAudioTracks: StateFlow<List<AudioTrack>> = combine(
        repository.recentAudioProgress,
        audioTracks,
        favoriteTracks,
        downloads
    ) { recentList, tracks, favs, dlItems ->
        val localByUri = tracks.associateBy { it.uri }
        val favByUri = favs.associateBy { it.uri }
        val dlByUri = dlItems.mapNotNull { item -> item.localUri?.let { it to item } }.toMap()
        recentList.mapNotNull { entry ->
            localByUri[entry.mediaUri]
                ?: favByUri[entry.mediaUri]
                ?: dlByUri[entry.mediaUri]?.let { dl ->
                    val art = dl.localArtworkPath
                        ?.takeIf { File(it).exists() }
                        ?.let { Uri.fromFile(File(it)).toString() }
                        ?: dl.thumbnailUrl
                    AudioTrack(
                        id = dl.id,
                        uri = dl.localUri ?: entry.mediaUri,
                        title = dl.title.ifBlank { entry.title },
                        artist = dl.author.ifBlank { "Downloaded Audio" },
                        album = "Downloads",
                        albumId = -1L,
                        durationMs = entry.durationMs,
                        mimeType = dl.mimeType.ifBlank { "audio/*" },
                        sizeBytes = dl.totalBytes,
                        dateAddedSec = entry.updatedAt / 1000L,
                        artworkUri = art,
                        folderName = "Downloads",
                        formatBadge = dl.qualityLabel.ifBlank { "AUDIO" }
                    )
                }
        }.distinctBy { it.uri }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val equalizerState: StateFlow<EqualizerUiState> = PlaybackService.equalizerState

    val audioProgressMap: StateFlow<Map<String, Long>> = repository.audioProgressMap
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val recentAudioInfo: StateFlow<Pair<String?, String?>> = combine(
        audioPlaybackState.map { st -> if (st.isBackgroundVideo) null else st.currentTrack }.distinctUntilChanged(),
        settings.map { it.lastAudioUri to it.lastAudioArtworkUri }.distinctUntilChanged(),
        audioTracks,
        favoriteTracks,
        downloads,
        repository.recentAudioProgress
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val activeTrack = values[0] as AudioTrack?
        @Suppress("UNCHECKED_CAST")
        val lastPrefs = values[1] as Pair<String?, String?>
        @Suppress("UNCHECKED_CAST")
        val tracks = values[2] as List<AudioTrack>
        @Suppress("UNCHECKED_CAST")
        val favs = values[3] as List<AudioTrack>
        @Suppress("UNCHECKED_CAST")
        val dlItems = values[4] as List<DownloadItemEntity>
        @Suppress("UNCHECKED_CAST")
        val recentProgress = values[5] as List<PlaybackProgressEntity>

        fun resolveArtForUri(uri: String?): Pair<String?, String?>? {
            if (uri.isNullOrBlank()) return null
            tracks.firstOrNull { it.uri == uri }?.let { return it.artworkUri to it.title }
            favs.firstOrNull { it.uri == uri }?.let { return it.artworkUri to it.title }
            dlItems.firstOrNull { it.localUri == uri }?.let { item ->
                val art = item.localArtworkPath
                    ?.takeIf { File(it).exists() }
                    ?.let { Uri.fromFile(File(it)).toString() }
                    ?: item.thumbnailUrl
                return art to item.title
            }
            return null
        }

        val fallbackArtPair = resolveArtForUri(lastPrefs.first)?.takeIf { !it.first.isNullOrBlank() }
            ?: lastPrefs.second?.takeIf { it.isNotBlank() }?.let { it to "Recently Played" }
            ?: recentProgress.firstNotNullOfOrNull { entry ->
                resolveArtForUri(entry.mediaUri)?.takeIf { !it.first.isNullOrBlank() }
            }

        if (activeTrack != null) {
            val resolved = activeTrack.artworkUri?.takeIf { it.isNotBlank() }
                ?: resolveArtForUri(activeTrack.uri)?.first?.takeIf { it.isNotBlank() }
                ?: fallbackArtPair?.first
            resolved to activeTrack.title
        } else {
            val fromPrefs = resolveArtForUri(lastPrefs.first)
            if (fromPrefs != null && !fromPrefs.first.isNullOrBlank()) {
                fromPrefs
            } else if (!lastPrefs.second.isNullOrBlank()) {
                lastPrefs.second to (fromPrefs?.second ?: "Recently Played")
            } else {
                fallbackArtPair ?: (fromPrefs ?: (null to null))
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null to null)

    val activeDownloadCount: StateFlow<Int> = repository.downloads
        .map { list ->
            list.count {
                it.status == DownloadStatus.DOWNLOADING.name ||
                    it.status == DownloadStatus.QUEUED.name ||
                    it.status == DownloadStatus.PAUSED.name
            }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val privateMedia: StateFlow<List<PrivateMediaEntity>> = repository.privateMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioOutputDevices: StateFlow<List<AudioOutputDevice>> = audioOutputHelper.devices
    val selectedAudioDeviceId: StateFlow<Int?> = audioOutputHelper.selectedDeviceId

    private val _sleepTimerState = MutableStateFlow(SleepTimerState())
    val sleepTimerState: StateFlow<SleepTimerState> = _sleepTimerState.asStateFlow()

    private val _sleepStopEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sleepStopEvents: SharedFlow<Unit> = _sleepStopEvents.asSharedFlow()

    private val _isPrivateUnlocked = MutableStateFlow(false)
    val isPrivateUnlocked: StateFlow<Boolean> = _isPrivateUnlocked.asStateFlow()

    private val _inspectedMedia = MutableStateFlow<InspectedMediaInfo?>(null)
    val inspectedMedia: StateFlow<InspectedMediaInfo?> = _inspectedMedia.asStateFlow()

    private val _isInspectingDownload = MutableStateFlow(false)
    val isInspectingDownload: StateFlow<Boolean> = _isInspectingDownload.asStateFlow()

    private val _inspectError = MutableStateFlow<String?>(null)
    val inspectError: StateFlow<String?> = _inspectError.asStateFlow()

    private val _isStartingDownload = MutableStateFlow(false)
    val isStartingDownload: StateFlow<Boolean> = _isStartingDownload.asStateFlow()

    private val _pendingSharedUrl = MutableStateFlow<String?>(null)
    val pendingSharedUrl: StateFlow<String?> = _pendingSharedUrl.asStateFlow()

    private val _pendingM3uImport = MutableStateFlow<PendingM3uImport?>(null)
    val pendingM3uImport: StateFlow<PendingM3uImport?> = _pendingM3uImport.asStateFlow()

    private val _pendingStreamChooserUrl = MutableStateFlow<String?>(null)
    val pendingStreamChooserUrl: StateFlow<String?> = _pendingStreamChooserUrl.asStateFlow()

    private val _launchedExternallyForPlayback = MutableStateFlow(false)
    val launchedExternallyForPlayback: StateFlow<Boolean> = _launchedExternallyForPlayback.asStateFlow()

    private val _activeVideoRequest = MutableStateFlow<ActiveVideoRequest?>(null)
    val activeVideoRequest: StateFlow<ActiveVideoRequest?> = _activeVideoRequest.asStateFlow()

    private val _isScanningAudio = MutableStateFlow(false)
    val isScanningAudio: StateFlow<Boolean> = _isScanningAudio.asStateFlow()

    private val _isScanningVideos = MutableStateFlow(false)
    val isScanningVideos: StateFlow<Boolean> = _isScanningVideos.asStateFlow()

    private val _isRefreshingHome = MutableStateFlow(false)
    val isRefreshingHome: StateFlow<Boolean> = _isRefreshingHome.asStateFlow()

    private val _isRefreshingNetwork = MutableStateFlow(false)
    val isRefreshingNetwork: StateFlow<Boolean> = _isRefreshingNetwork.asStateFlow()

    private val _isImportingM3u = MutableStateFlow(false)
    val isImportingM3u: StateFlow<Boolean> = _isImportingM3u.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    private val _appUpdateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()

    private val _snowfallTriggerId = MutableStateFlow(0)
    val snowfallTriggerId: StateFlow<Int> = _snowfallTriggerId.asStateFlow()

    private val _videoToAudioState = MutableStateFlow<VideoToAudioUiState>(VideoToAudioUiState.Idle)
    val videoToAudioState: StateFlow<VideoToAudioUiState> = _videoToAudioState.asStateFlow()

    private val _pendingDeleteRequest = MutableStateFlow<PendingDeleteRequest?>(null)
    val pendingDeleteRequest: StateFlow<PendingDeleteRequest?> = _pendingDeleteRequest.asStateFlow()

    private val _pendingManageMediaUris = MutableStateFlow<List<String>?>(null)
    val pendingManageMediaUris: StateFlow<List<String>?> = _pendingManageMediaUris.asStateFlow()

    private var sleepTimerJob: Job? = null
    private var updateJob: Job? = null
    private var videoToAudioJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching { repository.settings.first() }
            _islandSettingsLoaded.value = true
        }
        audioController.onTrackFinishedListener = { finishedUri, finishedTitle ->
            if (!finishedUri.isNullOrBlank()) {
                viewModelScope.launch {
                    repository.savePlaybackProgress(
                        uri = finishedUri,
                        title = finishedTitle.orEmpty(),
                        mediaType = "AUDIO",
                        positionMs = 0L,
                        durationMs = 0L
                    )
                }
            }
            if (_sleepTimerState.value.stopAtEndOfTrack) {
                triggerSleepTimerStop()
            }
        }

        audioController.onSaveAudioPositionListener = { uri, title, posMs, durMs ->
            if (settings.value.resumeAudioPlayback) {
                viewModelScope.launch {
                    repository.savePlaybackProgress(
                        uri = uri,
                        title = title,
                        mediaType = "AUDIO",
                        positionMs = posMs,
                        durationMs = durMs
                    )
                }
            }
        }

        // Persist the most recently played music track & artwork across restarts
        viewModelScope.launch {
            audioPlaybackState
                .map { st -> if (st.isBackgroundVideo) null else st.currentTrack }
                .distinctUntilChanged { a, b -> a?.uri == b?.uri && a?.artworkUri == b?.artworkUri }
                .collect { track ->
                    if (track != null) {
                        val pos = audioPlaybackState.value.positionMs
                        repository.saveLastAudioPlayback(track.uri, pos, track.artworkUri)
                    }
                }
        }

        // Periodically persist per-track audio position (never auto-opens on app launch)
        viewModelScope.launch {
            while (isActive) {
                delay(3500L)
                val st = audioController.state.value
                val track = st.currentTrack
                if (track != null && st.isPlaying && !st.isBackgroundVideo && settings.value.resumeAudioPlayback) {
                    repository.savePlaybackProgress(
                        uri = track.uri,
                        title = track.title,
                        mediaType = "AUDIO",
                        positionMs = st.positionMs,
                        durationMs = st.durationMs
                    )
                }
            }
        }

        viewModelScope.launch {
            val initial = repository.settings.first()
            if (initial.autoCheckUpdates && initial.updateManifestUrl.isNotBlank()) {
                checkForUpdates(manual = false)
            }
        }

        // Automatically sync remote playlists whenever the app opens
        viewModelScope.launch {
            runCatching { repository.refreshAllRemoteStreamPlaylists() }
        }
    }

    fun clearUiMessage() {
        _uiMessage.value = null
    }

    fun triggerSnowfall() {
        if (settings.value.snowfallOnRefresh) {
            _snowfallTriggerId.value += 1
        }
    }

    fun refreshHomeAndLibraries(hasAudioPermission: Boolean, hasVideoPermission: Boolean) {
        if (_isRefreshingHome.value) return
        triggerSnowfall()
        viewModelScope.launch {
            _isRefreshingHome.value = true
            val start = System.currentTimeMillis()
            if (hasAudioPermission) {
                runCatching { repository.refreshAudioLibrary() }
            }
            if (hasVideoPermission) {
                runCatching { repository.refreshVideoLibrary() }
            }
            val updatedPlaylists = runCatching { repository.refreshAllRemoteStreamPlaylists() }.getOrDefault(0)
            val elapsed = System.currentTimeMillis() - start
            if (elapsed < 420L) {
                delay(420L - elapsed)
            }
            _isRefreshingHome.value = false
            _uiMessage.value = if (updatedPlaylists > 0) {
                "Library & $updatedPlaylists playlist(s) refreshed"
            } else {
                "Media library refreshed"
            }
        }
    }

    fun refreshNetworkPlaylistsAndStreams() {
        if (_isRefreshingNetwork.value) return
        triggerSnowfall()
        viewModelScope.launch {
            _isRefreshingNetwork.value = true
            val start = System.currentTimeMillis()
            val updatedPlaylists = runCatching { repository.refreshAllRemoteStreamPlaylists() }.getOrDefault(0)
            if (_xtreamState.value.activeServer != null) {
                refreshXtreamSection()
            }
            val elapsed = System.currentTimeMillis() - start
            if (elapsed < 420L) {
                delay(420L - elapsed)
            }
            _isRefreshingNetwork.value = false
            _uiMessage.value = if (updatedPlaylists > 0) {
                "Updated $updatedPlaylists remote playlist(s)"
            } else {
                "Playlists up to date"
            }
        }
    }

    fun scanAudio(notifyCompletion: Boolean = false) {
        if (_isScanningAudio.value) return
        if (notifyCompletion) triggerSnowfall()
        viewModelScope.launch {
            _isScanningAudio.value = true
            runCatching { repository.refreshAudioLibrary() }
                .onSuccess {
                    if (notifyCompletion) {
                        _uiMessage.value = "Music library updated"
                    }
                }
                .onFailure { _uiMessage.value = "Could not scan audio files: ${it.localizedMessage}" }
            _isScanningAudio.value = false
        }
    }

    fun scanVideos(notifyCompletion: Boolean = false) {
        if (_isScanningVideos.value) return
        if (notifyCompletion) triggerSnowfall()
        viewModelScope.launch {
            _isScanningVideos.value = true
            runCatching { repository.refreshVideoLibrary() }
                .onSuccess {
                    if (notifyCompletion) {
                        _uiMessage.value = "Video library updated"
                    }
                }
                .onFailure { _uiMessage.value = "Could not scan video files: ${it.localizedMessage}" }
            _isScanningVideos.value = false
        }
    }

    fun importAndPlaySafAudio(uri: Uri) {
        viewModelScope.launch {
            val track = repository.importSafAudio(uri)
            if (track != null) {
                playAudioQueue(listOf(track), 0)
            } else {
                _uiMessage.value = "Unable to open selected audio file."
            }
        }
    }

    fun importAndPlaySafVideo(uri: Uri) {
        viewModelScope.launch {
            val video = repository.importSafVideo(uri)
            openVideo(video)
        }
    }

    fun playAudioQueue(tracks: List<AudioTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        val selected = tracks[safeIdx]
        val savedPos = if (settings.value.resumeAudioPlayback) {
            val cached = audioProgressMap.value[selected.uri] ?: 0L
            if (cached > 1500L && (selected.durationMs <= 0L || cached < selected.durationMs - 3000L)) {
                cached
            } else 0L
        } else 0L
        audioController.playQueue(tracks, safeIdx, startPositionMs = savedPos, autoPlay = true)
        _islandPlaybackPromptSeq.value += 1
    }

    fun playPlaylist(playlist: PlaylistWithTracks, startIndex: Int = 0) {
        if (playlist.tracks.isEmpty()) return
        val localByUri = audioTracks.value.associateBy { it.uri }
        val tracks = playlist.tracks.map { entry ->
            localByUri[entry.trackUri] ?: AudioTrack(
                id = entry.mediaId,
                uri = entry.trackUri,
                title = entry.title,
                artist = entry.artist,
                album = entry.album,
                albumId = -1L,
                durationMs = entry.durationMs,
                mimeType = "audio/*",
                sizeBytes = 0L,
                dateAddedSec = 0L,
                artworkUri = upgradeLegacyArtworkUri(
                    artworkUri = entry.artworkUri,
                    trackUri = entry.trackUri,
                    albumId = -1L,
                    album = entry.album,
                    folder = playlist.playlist.name
                ),
                folderName = playlist.playlist.name,
                formatBadge = "PLAYLIST"
            )
        }
        playAudioQueue(tracks, startIndex)
    }

    fun toggleFavorite(track: AudioTrack) {
        viewModelScope.launch {
            val currentlyFav = favoriteUris.value.contains(track.uri)
            repository.toggleFavorite(track, currentlyFav)
        }
    }

    suspend fun importPlaylistCover(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(app.filesDir, "playlist_covers").apply { mkdirs() }
            val dest = File(dir, "cover_${System.currentTimeMillis()}.jpg")
            app.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Cannot read cover photo")
            Uri.fromFile(dest).toString()
        }.getOrNull()
    }

    fun createPlaylist(name: String, coverUri: String? = null) {
        viewModelScope.launch {
            val id = repository.createPlaylist(name, coverUri)
            if (id > 0L) {
                _uiMessage.value = "Playlist \"$name\" created"
            }
        }
    }

    fun editPlaylist(playlistId: Long, name: String, coverUri: String?) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            _uiMessage.value = "Enter a playlist name"
            return
        }
        viewModelScope.launch {
            repository.updatePlaylistDetails(playlistId, cleanName, coverUri)
            _uiMessage.value = "Playlist \"$cleanName\" updated"
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _uiMessage.value = "Playlist deleted"
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: AudioTrack) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, track)
            _uiMessage.value = "Added \"${track.title}\" to playlist"
        }
    }

    fun addTracksToPlaylist(playlistId: Long, tracks: List<AudioTrack>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            repository.addTracksToPlaylist(playlistId, tracks)
            _uiMessage.value = "Added ${tracks.size} track(s) to playlist"
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackUri: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackUri)
            _uiMessage.value = "Removed from playlist"
        }
    }

    fun removeTracksFromPlaylist(playlistId: Long, trackUris: List<String>) {
        if (trackUris.isEmpty()) return
        viewModelScope.launch {
            repository.removeTracksFromPlaylist(playlistId, trackUris)
            _uiMessage.value = "Removed ${trackUris.size} track(s) from playlist"
        }
    }

    fun requestDeleteAudioTracks(tracks: List<AudioTrack>) {
        val uris = tracks.map { it.uri }.distinct()
        if (uris.isEmpty()) return
        requestDeleteMediaUris(uris)
    }

    fun requestDeleteVideos(videos: List<VideoItem>) {
        val uris = videos.map { it.uri }.distinct()
        if (uris.isEmpty()) return
        requestDeleteMediaUris(uris)
    }

    private fun requestDeleteMediaUris(uris: List<String>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !MediaStore.canManageMedia(app) &&
            !settings.value.manageMediaPromptShown
        ) {
            val hasMediaStoreUri = uris.any { raw ->
                runCatching {
                    val parsed = Uri.parse(raw)
                    parsed.scheme.equals("content", ignoreCase = true) &&
                        parsed.authority == MediaStore.AUTHORITY
                }.getOrDefault(false)
            }
            if (hasMediaStoreUri) {
                _pendingManageMediaUris.value = uris
                return
            }
        }
        executeDeleteMediaUris(uris)
    }

    fun markManageMediaPromptShown() {
        viewModelScope.launch {
            repository.updateManageMediaPromptShown(true)
        }
    }

    fun continuePendingDeleteAfterManageMediaPrompt() {
        val uris = _pendingManageMediaUris.value ?: return
        _pendingManageMediaUris.value = null
        markManageMediaPromptShown()
        executeDeleteMediaUris(uris)
    }

    fun dismissManageMediaPrompt(proceedWithDelete: Boolean) {
        val uris = _pendingManageMediaUris.value
        _pendingManageMediaUris.value = null
        markManageMediaPromptShown()
        if (proceedWithDelete && !uris.isNullOrEmpty()) {
            executeDeleteMediaUris(uris)
        }
    }

    private fun executeDeleteMediaUris(uris: List<String>) {
        viewModelScope.launch {
            when (val outcome = MediaDeleteHelper.deleteMediaUris(app, uris)) {
                is MediaDeleteOutcome.Deleted -> {
                    val deletedSet = outcome.deletedUris.toSet()
                    stopPlaybackIfDeleted(deletedSet)
                    repository.removeMediaFromCatalogAndDb(outcome.deletedUris)
                    _uiMessage.value = "Deleted ${outcome.deletedUris.size} item(s)"
                }
                is MediaDeleteOutcome.NeedsUserConsent -> {
                    if (outcome.alreadyDeletedUris.isNotEmpty()) {
                        stopPlaybackIfDeleted(outcome.alreadyDeletedUris.toSet())
                        repository.removeMediaFromCatalogAndDb(outcome.alreadyDeletedUris)
                    }
                    _pendingDeleteRequest.value = PendingDeleteRequest(
                        intentSender = outcome.intentSender,
                        pendingUris = outcome.pendingUris
                    )
                }
                is MediaDeleteOutcome.Failed -> {
                    _uiMessage.value = outcome.message
                }
            }
        }
    }

    fun onMediaDeleteConsentResult(granted: Boolean) {
        val pending = _pendingDeleteRequest.value ?: return
        _pendingDeleteRequest.value = null
        if (!granted) {
            _uiMessage.value = "Delete cancelled"
            return
        }
        viewModelScope.launch {
            val deletedSet = pending.pendingUris.toSet()
            stopPlaybackIfDeleted(deletedSet)
            repository.removeMediaFromCatalogAndDb(pending.pendingUris)
            _uiMessage.value = "Deleted ${pending.pendingUris.size} item(s)"
        }
    }

    private fun stopPlaybackIfDeleted(deletedUris: Set<String>) {
        val activeAudio = audioController.state.value.currentTrack?.uri
        if (activeAudio != null && deletedUris.contains(activeAudio)) {
            audioController.stopAndRelease()
        }
        val activeVideo = _activeVideoRequest.value?.uri
        if (activeVideo != null && deletedUris.contains(activeVideo)) {
            _activeVideoRequest.value = null
        }
    }

    fun openVideo(video: VideoItem) {
        audioController.pauseIfPlaying()
        viewModelScope.launch {
            val resumePos = if (settings.value.resumeVideoPlayback) {
                repository.getSavedPosition(video.uri)
            } else 0L
            repository.saveLastVideoPlayback(video.uri, video.title, resumePos, isStream = false)
            _activeVideoRequest.value = ActiveVideoRequest(
                uri = video.uri,
                title = video.title,
                isNetworkStream = false,
                preferredEngine = PlaybackEngine.EXOPLAYER,
                startPositionMs = resumePos
            )
        }
    }

    fun openVideoByUri(uri: String, title: String, startPosMs: Long, isStream: Boolean = false) {
        audioController.pauseIfPlaying()
        viewModelScope.launch {
            repository.saveLastVideoPlayback(uri, title, startPosMs, isStream = isStream)
        }
        _activeVideoRequest.value = ActiveVideoRequest(
            uri = uri,
            title = title,
            isNetworkStream = isStream,
            preferredEngine = if (isStream) settings.value.defaultNetworkEngine else PlaybackEngine.EXOPLAYER,
            startPositionMs = startPosMs
        )
    }

    fun switchVideoToBackgroundAudio(
        request: ActiveVideoRequest,
        positionMs: Long,
        speed: Float
    ) {
        _activeVideoRequest.value = null
        audioController.playBackgroundVideo(
            uri = request.uri,
            title = request.title,
            startPositionMs = positionMs,
            speed = speed,
            isStream = request.isNetworkStream
        )
        _uiMessage.value = "Playing video in background"
    }

    fun returnBackgroundVideoToPlayer() {
        val state = audioController.state.value
        val track = state.currentTrack ?: return
        if (!state.isBackgroundVideo) return
        val resumeMs = state.positionMs
        val isStream = state.isBackgroundVideoStream
        audioController.stopAndRelease()
        openVideoByUri(
            uri = track.uri,
            title = track.title,
            startPosMs = resumeMs,
            isStream = isStream
        )
    }

    fun playNetworkStream(
        rawUrl: String,
        rawName: String,
        engine: PlaybackEngine,
        saveToLibrary: Boolean,
        userAgent: String? = null,
        referrer: String? = null
    ): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return "Please enter a stream URL."
        }
        val schemeMatch = Regex("^([a-zA-Z][a-zA-Z0-9+.-]*)://(.*)$").find(trimmed)
            ?: return "Stream URL must start with http://, https://, rtsp://, rtmp://, or mms://"
        val scheme = schemeMatch.groupValues[1].lowercase()
        if (!ExternalIntentHelper.isSupportedStreamScheme(scheme)) {
            return "Unsupported protocol \"$scheme://\". Use http://, https://, rtsp://, rtmp://, or mms://"
        }
        val url = "$scheme://${schemeMatch.groupValues[2]}"

        val resolvedName = rawName.trim().ifEmpty {
            Uri.parse(url.substringBefore('|')).lastPathSegment?.takeIf { it.isNotBlank() } ?: "Live Stream"
        }

        audioController.pauseIfPlaying()
        viewModelScope.launch {
            if (saveToLibrary) {
                repository.saveNetworkStream(resolvedName, url, engine, isSaved = true)
            } else {
                repository.recordStreamPlayback(url, resolvedName, engine, null)
            }
        }

        _activeVideoRequest.value = ActiveVideoRequest(
            uri = url,
            title = resolvedName,
            isNetworkStream = true,
            preferredEngine = engine,
            startPositionMs = 0L,
            userAgent = userAgent,
            referrer = referrer
        )
        return null
    }

    fun saveStreamOnly(rawUrl: String, rawName: String, engine: PlaybackEngine): String? {
        val url = rawUrl.trim()
        if (url.isEmpty()) return "Please enter a stream URL."
        val lower = url.lowercase()
        val scheme = lower.substringBefore("://", missingDelimiterValue = "")
        if (!ExternalIntentHelper.isSupportedStreamScheme(scheme)) {
            return "Stream URL must start with http://, https://, rtsp://, rtmp://, or mms://"
        }
        viewModelScope.launch {
            repository.saveNetworkStream(rawName, url, engine, isSaved = true)
            _uiMessage.value = "Stream saved"
        }
        return null
    }

    fun editNetworkStream(id: Long, name: String, url: String, engine: PlaybackEngine): String? {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return "Please enter a stream URL."
        val schemeMatch = Regex("^([a-zA-Z][a-zA-Z0-9+.-]*)://(.*)$").find(trimmed)
            ?: return "Stream URL must start with http://, https://, rtsp://, rtmp://, or mms://"
        val scheme = schemeMatch.groupValues[1].lowercase()
        if (!ExternalIntentHelper.isSupportedStreamScheme(scheme)) {
            return "Unsupported protocol \"$scheme://\"."
        }
        val normalizedUrl = "$scheme://${schemeMatch.groupValues[2]}"
        viewModelScope.launch {
            repository.updateNetworkStreamDetails(id, name, normalizedUrl, engine)
            _uiMessage.value = "Stream updated"
        }
        return null
    }

    fun deleteNetworkStream(id: Long) {
        viewModelScope.launch {
            repository.deleteNetworkStream(id)
            _uiMessage.value = "Stream deleted"
        }
    }

    fun deleteNetworkStreams(ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.deleteNetworkStreams(ids)
            _uiMessage.value = "Deleted ${ids.size} stream(s)"
        }
    }

    fun createStreamPlaylist(name: String) {
        viewModelScope.launch {
            val id = repository.createStreamPlaylist(name)
            if (id > 0L) _uiMessage.value = "Stream playlist \"$name\" created"
        }
    }

    fun editStreamPlaylist(
        playlistId: Long,
        name: String,
        sourceUrl: String?,
        refreshAfterSave: Boolean = false
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            _uiMessage.value = "Enter a playlist name"
            return
        }
        viewModelScope.launch {
            repository.updateStreamPlaylistDetails(playlistId, cleanName, sourceUrl)
            _uiMessage.value = "Playlist updated"
            if (refreshAfterSave && !sourceUrl.isNullOrBlank()) {
                refreshStreamPlaylist(playlistId)
            }
        }
    }

    fun deleteStreamPlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deleteStreamPlaylist(playlistId)
            _uiMessage.value = "Playlist deleted"
        }
    }

    fun deleteStreamPlaylists(playlistIds: List<Long>) {
        if (playlistIds.isEmpty()) return
        viewModelScope.launch {
            repository.deleteStreamPlaylists(playlistIds)
            _uiMessage.value = "Deleted ${playlistIds.size} playlist(s)"
        }
    }

    fun addStreamToPlaylist(playlistId: Long, name: String, url: String, engine: PlaybackEngine) {
        viewModelScope.launch {
            repository.addStreamToPlaylist(playlistId, name, url, engine)
            _uiMessage.value = "Added to playlist"
        }
    }

    fun deleteStreamPlaylistItem(itemId: Long) {
        viewModelScope.launch {
            repository.deleteStreamPlaylistItem(itemId)
            _uiMessage.value = "Channel deleted"
        }
    }

    fun deleteStreamPlaylistItems(itemIds: List<Long>) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            repository.deleteStreamPlaylistItems(itemIds)
            _uiMessage.value = "Deleted ${itemIds.size} channel(s)"
        }
    }

    fun refreshStreamPlaylist(playlistId: Long) {
        if (_isImportingM3u.value) return
        triggerSnowfall()
        viewModelScope.launch {
            _isImportingM3u.value = true
            repository.refreshStreamPlaylist(playlistId)
                .onSuccess { count -> _uiMessage.value = "Playlist updated ($count channels)" }
                .onFailure { err -> _uiMessage.value = err.localizedMessage ?: "Failed to update playlist" }
            _isImportingM3u.value = false
        }
    }

    fun importM3uPlaylistFromUrl(name: String, url: String, engine: PlaybackEngine) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            _uiMessage.value = "Enter an M3U / M3U8 playlist URL"
            return
        }
        viewModelScope.launch {
            _isImportingM3u.value = true
            repository.importM3uPlaylistFromUrl(name, trimmed, engine)
                .onSuccess { count -> _uiMessage.value = "Imported $count channels" }
                .onFailure { err -> _uiMessage.value = err.localizedMessage ?: "Import failed" }
            _isImportingM3u.value = false
        }
    }

    fun importM3uFileUri(uri: Uri) {
        viewModelScope.launch {
            _isImportingM3u.value = true
            runCatching {
                val text = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to read file")
                val name = Uri.decode(uri.lastPathSegment ?: "M3U Playlist").substringAfterLast('/').substringBeforeLast('.')
                repository.importM3uFromText(name, text, settings.value.defaultNetworkEngine).getOrThrow()
            }.onSuccess { count ->
                _uiMessage.value = "Imported $count channels"
            }.onFailure { err ->
                _uiMessage.value = err.localizedMessage ?: "Failed to import M3U file"
            }
            _isImportingM3u.value = false
        }
    }

    // Xtream Codes Server
    fun connectAndSaveXtreamServer(
        name: String,
        serverUrl: String,
        username: String,
        password: String
    ) {
        if (_xtreamState.value.isConnecting) return
        val normalized = XtreamApiClient.normalizeServerUrl(serverUrl)
        if (normalized.isBlank() || username.isBlank() || password.isBlank()) {
            _xtreamState.value = _xtreamState.value.copy(
                errorMessage = "Enter server URL, username, and password."
            )
            return
        }
        viewModelScope.launch {
            _xtreamState.value = _xtreamState.value.copy(
                isConnecting = true,
                errorMessage = null
            )
            val authResult = XtreamApiClient.authenticate(normalized, username, password)
            authResult.onSuccess { account ->
                val saved = repository.saveXtreamServer(name, normalized, username, password)
                val contentType = XtreamContentType.LIVE
                val useHls = _xtreamState.value.useHlsForLive
                _xtreamState.value = _xtreamState.value.copy(
                    activeServer = saved,
                    accountInfo = account,
                    isConnecting = false,
                    isLoadingSection = true,
                    contentType = contentType,
                    selectedCategoryId = null,
                    searchQuery = "",
                    selectedSeries = null,
                    errorMessage = null
                )
                loadXtreamSectionInternal(saved, contentType, useHls)
            }.onFailure { err ->
                _xtreamState.value = _xtreamState.value.copy(
                    isConnecting = false,
                    errorMessage = err.localizedMessage ?: "Unable to connect to Xtream server."
                )
            }
        }
    }

    fun connectSavedXtreamServer(server: XtreamServerEntity) {
        connectAndSaveXtreamServer(
            name = server.name,
            serverUrl = server.serverUrl,
            username = server.username,
            password = server.password
        )
    }

    fun switchXtreamContentType(type: XtreamContentType) {
        val server = _xtreamState.value.activeServer ?: return
        if (_xtreamState.value.contentType == type && _xtreamState.value.items.isNotEmpty()) return
        viewModelScope.launch {
            _xtreamState.value = _xtreamState.value.copy(
                contentType = type,
                isLoadingSection = true,
                selectedCategoryId = null,
                selectedSeries = null,
                errorMessage = null
            )
            loadXtreamSectionInternal(server, type, _xtreamState.value.useHlsForLive)
        }
    }

    fun refreshXtreamSection() {
        val server = _xtreamState.value.activeServer ?: return
        val type = _xtreamState.value.contentType
        triggerSnowfall()
        viewModelScope.launch {
            _xtreamState.value = _xtreamState.value.copy(isLoadingSection = true, errorMessage = null)
            XtreamApiClient.authenticate(server.serverUrl, server.username, server.password)
                .onSuccess { account ->
                    _xtreamState.value = _xtreamState.value.copy(accountInfo = account)
                }
            loadXtreamSectionInternal(server, type, _xtreamState.value.useHlsForLive)
            _uiMessage.value = "Xtream ${type.label} updated"
        }
    }

    private suspend fun loadXtreamSectionInternal(
        server: XtreamServerEntity,
        type: XtreamContentType,
        useHls: Boolean
    ) {
        XtreamApiClient.fetchSection(
            rawServerUrl = server.serverUrl,
            username = server.username,
            password = server.password,
            contentType = type,
            useHlsForLive = useHls
        ).onSuccess { payload ->
            _xtreamState.value = _xtreamState.value.copy(
                isLoadingSection = false,
                categories = payload.categories,
                items = payload.items,
                errorMessage = null
            )
        }.onFailure { err ->
            _xtreamState.value = _xtreamState.value.copy(
                isLoadingSection = false,
                errorMessage = err.localizedMessage ?: "Failed to load ${type.label}"
            )
        }
    }

    fun selectXtreamCategory(categoryId: String?) {
        _xtreamState.value = _xtreamState.value.copy(selectedCategoryId = categoryId)
    }

    fun updateXtreamSearchQuery(query: String) {
        _xtreamState.value = _xtreamState.value.copy(searchQuery = query)
    }

    fun toggleXtreamLiveFormat() {
        val server = _xtreamState.value.activeServer ?: return
        val nextHls = !_xtreamState.value.useHlsForLive
        val updatedItems = if (_xtreamState.value.contentType == XtreamContentType.LIVE) {
            _xtreamState.value.items.map { item ->
                item.copy(
                    containerExtension = if (nextHls) "m3u8" else "ts",
                    streamUrl = XtreamApiClient.buildLiveStreamUrl(
                        rawServerUrl = server.serverUrl,
                        username = server.username,
                        password = server.password,
                        streamId = item.id,
                        useHls = nextHls
                    )
                )
            }
        } else {
            _xtreamState.value.items
        }
        _xtreamState.value = _xtreamState.value.copy(
            useHlsForLive = nextHls,
            items = updatedItems
        )
    }

    fun openXtreamSeries(item: XtreamStreamItem) {
        val server = _xtreamState.value.activeServer ?: return
        viewModelScope.launch {
            _xtreamState.value = _xtreamState.value.copy(isLoadingSeries = true, errorMessage = null)
            XtreamApiClient.fetchSeriesDetail(
                rawServerUrl = server.serverUrl,
                username = server.username,
                password = server.password,
                seriesId = item.id,
                title = item.name,
                coverUrl = item.streamIcon
            ).onSuccess { detail ->
                _xtreamState.value = _xtreamState.value.copy(
                    isLoadingSeries = false,
                    selectedSeries = detail
                )
            }.onFailure { err ->
                _xtreamState.value = _xtreamState.value.copy(
                    isLoadingSeries = false,
                    errorMessage = err.localizedMessage ?: "Failed to load series episodes"
                )
            }
        }
    }

    fun closeXtreamSeries() {
        _xtreamState.value = _xtreamState.value.copy(selectedSeries = null)
    }

    fun disconnectXtreamServer() {
        _xtreamState.value = XtreamBrowserState()
    }

    fun editXtreamServer(
        id: Long,
        name: String,
        serverUrl: String,
        username: String,
        password: String,
        reconnectAfterSave: Boolean = false
    ): String? {
        val normalized = XtreamApiClient.normalizeServerUrl(serverUrl)
        val cleanUser = username.trim()
        val cleanPass = password.trim()
        if (normalized.isBlank() || cleanUser.isBlank() || cleanPass.isBlank()) {
            return "Enter server URL, username, and password."
        }
        viewModelScope.launch {
            val updated = repository.updateXtreamServerDetails(
                id = id,
                name = name,
                rawServerUrl = normalized,
                username = cleanUser,
                password = cleanPass
            )
            if (updated != null) {
                if (_xtreamState.value.activeServer?.id == id) {
                    _xtreamState.value = _xtreamState.value.copy(activeServer = updated)
                }
                _uiMessage.value = "Server \"${updated.name}\" updated"
                if (reconnectAfterSave) {
                    connectAndSaveXtreamServer(
                        name = updated.name,
                        serverUrl = updated.serverUrl,
                        username = updated.username,
                        password = updated.password
                    )
                }
            }
        }
        return null
    }

    fun deleteXtreamServer(id: Long) {
        viewModelScope.launch {
            repository.deleteXtreamServer(id)
            if (_xtreamState.value.activeServer?.id == id) {
                _xtreamState.value = XtreamBrowserState()
            }
            _uiMessage.value = "Server deleted"
        }
    }

    fun deleteXtreamServers(ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.deleteXtreamServers(ids)
            if (_xtreamState.value.activeServer?.id in ids) {
                _xtreamState.value = XtreamBrowserState()
            }
            _uiMessage.value = "Deleted ${ids.size} server(s)"
        }
    }

    fun clearXtreamError() {
        _xtreamState.value = _xtreamState.value.copy(errorMessage = null)
    }

    fun playXtreamStream(name: String, url: String) {
        playNetworkStream(
            rawUrl = url,
            rawName = name,
            engine = PlaybackEngine.EXOPLAYER,
            saveToLibrary = false
        )
    }

    fun saveVideoProgress(uri: String, title: String, isStream: Boolean, posMs: Long, durationMs: Long) {
        viewModelScope.launch {
            repository.saveLastVideoPlayback(uri, title, posMs, isStream = isStream)
            if (!isStream) {
                repository.savePlaybackProgress(
                    uri = uri,
                    title = title,
                    mediaType = "VIDEO",
                    positionMs = posMs,
                    durationMs = durationMs
                )
            }
        }
    }

    fun recordStreamStatus(url: String, name: String, engine: PlaybackEngine, error: String?) {
        viewModelScope.launch {
            repository.recordStreamPlayback(url, name, engine, error)
        }
    }

    fun closeVideoPlayer() {
        _activeVideoRequest.value = null
    }

    // Audio Output Routing
    fun refreshAudioDevices() {
        audioOutputHelper.refreshDevices()
    }

    fun selectAudioOutputDevice(device: AudioOutputDevice) {
        audioOutputHelper.selectDevice(device)
        audioController.setPreferredAudioDevice(audioOutputHelper.selectedDeviceId.value)
        _uiMessage.value = "Audio output: ${device.name}"
    }

    fun setAudioPlaybackSpeed(speed: Float) {
        audioController.setPlaybackSpeed(speed)
    }

    fun skipAudioQueueIndex(index: Int) {
        audioController.skipToIndex(index)
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        audioController.setEqualizerEnabled(enabled)
    }

    fun setEqualizerBandLevel(bandIndex: Int, levelMb: Int) {
        audioController.setEqualizerBandLevel(bandIndex, levelMb)
    }

    fun selectEqualizerPreset(presetIndex: Int) {
        audioController.selectEqualizerPreset(presetIndex)
    }

    // Sleep Timer
    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }
        val totalMs = minutes * 60_000L
        _sleepTimerState.value = SleepTimerState(
            isActive = true,
            remainingMs = totalMs,
            stopAtEndOfTrack = false
        )
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalMs
            while (remaining > 0L && isActive) {
                delay(1000L)
                remaining = (remaining - 1000L).coerceAtLeast(0L)
                _sleepTimerState.value = SleepTimerState(
                    isActive = true,
                    remainingMs = remaining,
                    stopAtEndOfTrack = false
                )
            }
            if (isActive) {
                triggerSleepTimerStop()
            }
        }
        _uiMessage.value = "Sleep timer set for $minutes min"
    }

    fun setSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        _sleepTimerState.value = SleepTimerState(
            isActive = true,
            remainingMs = 0L,
            stopAtEndOfTrack = true
        )
        _uiMessage.value = "Playback will stop after current track"
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerState.value = SleepTimerState()
    }

    private fun triggerSleepTimerStop() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerState.value = SleepTimerState()
        audioController.pauseIfPlaying()
        _sleepStopEvents.tryEmit(Unit)
        _uiMessage.value = "Sleep timer finished"
    }

    // Private Folder (PIN / Pattern / Alphanumeric + Touch Lock + Security Question)
    fun setupPrivatePin(
        pin: String,
        securityQuestion: String = "",
        securityAnswer: String = ""
    ): Boolean = setupPrivateLock(
        lockType = PrivateLockType.PIN,
        secret = pin,
        securityQuestion = securityQuestion,
        securityAnswer = securityAnswer
    )

    fun setupPrivateLock(
        lockType: PrivateLockType,
        secret: String,
        securityQuestion: String = "",
        securityAnswer: String = ""
    ): Boolean {
        val validationError = validateVaultSecret(lockType, secret)
        if (validationError != null) {
            _uiMessage.value = validationError
            return false
        }
        val normalizedSecret = normalizeVaultSecret(lockType, secret)
        val hash = hashVaultSecret(lockType, normalizedSecret)
        val cleanQuestion = securityQuestion.trim()
        val cleanAnswer = securityAnswer.trim()
        viewModelScope.launch {
            repository.updatePrivateLockType(lockType)
            repository.updatePrivatePinHash(hash)
            if (cleanQuestion.isNotEmpty() && cleanAnswer.isNotEmpty()) {
                repository.updatePrivateSecurityRecovery(cleanQuestion, hashSecurityAnswer(cleanAnswer))
            }
            _isPrivateUnlocked.value = true
            _uiMessage.value = "Private Folder ${lockType.label} saved"
        }
        return true
    }

    fun unlockPrivateFolder(secret: String): Boolean {
        val currentSettings = settings.value
        val stored = currentSettings.privatePinHash
        if (stored == null) {
            return setupPrivateLock(currentSettings.privateLockType, secret)
        }
        val normalized = normalizeVaultSecret(currentSettings.privateLockType, secret)
        val ok = stored == hashVaultSecret(currentSettings.privateLockType, normalized)
        if (ok) {
            _isPrivateUnlocked.value = true
        }
        return ok
    }

    fun unlockPrivateFolderWithBiometric() {
        _isPrivateUnlocked.value = true
    }

    fun setPrivateTouchLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePrivateTouchLockEnabled(enabled)
            _uiMessage.value = if (enabled) "Touch Lock enabled for Private Folder" else "Touch Lock disabled"
        }
    }

    fun resetPrivatePinWithSecurityAnswer(
        answer: String,
        newSecret: String,
        newLockType: PrivateLockType = settings.value.privateLockType
    ): String? {
        val storedAnswerHash = settings.value.privateSecurityAnswerHash
            ?: return "No security question configured for this vault."
        if (answer.trim().isEmpty()) {
            return "Enter your security answer."
        }
        if (hashSecurityAnswer(answer) != storedAnswerHash) {
            return "Incorrect security answer."
        }
        val validationError = validateVaultSecret(newLockType, newSecret)
        if (validationError != null) {
            return validationError
        }
        val normalized = normalizeVaultSecret(newLockType, newSecret)
        val newHash = hashVaultSecret(newLockType, normalized)
        viewModelScope.launch {
            repository.updatePrivateLockType(newLockType)
            repository.updatePrivatePinHash(newHash)
            _isPrivateUnlocked.value = true
            _uiMessage.value = "${newLockType.label} reset and Private Folder unlocked"
        }
        return null
    }

    fun lockPrivateFolder() {
        _isPrivateUnlocked.value = false
    }

    private fun privateFolderHideMessage(defaultMessage: String): String {
        val prefs = getApplication<Application>()
            .getSharedPreferences("abir_player_hints", android.content.Context.MODE_PRIVATE)
        val shown = prefs.getBoolean("private_folder_hint_shown", false)
        return if (!shown) {
            prefs.edit().putBoolean("private_folder_hint_shown", true).apply()
            "Hidden. Long-press the Home tab to open Private Folder."
        } else {
            defaultMessage
        }
    }

    fun hideAudioToPrivate(track: AudioTrack) {
        viewModelScope.launch {
            repository.hideAudioToPrivate(track)
            _uiMessage.value = privateFolderHideMessage("Moved \"${track.title}\" to Private Folder")
        }
    }

    fun hideAudioTracksToPrivate(tracks: List<AudioTrack>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            tracks.forEach { repository.hideAudioToPrivate(it) }
            _uiMessage.value = privateFolderHideMessage("Moved ${tracks.size} track(s) to Private Folder")
        }
    }

    fun hideVideoToPrivate(video: VideoItem) {
        viewModelScope.launch {
            repository.hideVideoToPrivate(video)
            _uiMessage.value = privateFolderHideMessage("Moved \"${video.title}\" to Private Folder")
        }
    }

    fun hideVideosToPrivate(videos: List<VideoItem>) {
        if (videos.isEmpty()) return
        viewModelScope.launch {
            videos.forEach { repository.hideVideoToPrivate(it) }
            _uiMessage.value = privateFolderHideMessage("Moved ${videos.size} video(s) to Private Folder")
        }
    }

    fun importSafToPrivate(uri: Uri, isVideo: Boolean) {
        viewModelScope.launch {
            repository.importSafToPrivate(uri, isVideo)
            _uiMessage.value = "Added to Private Folder"
        }
    }

    fun unhidePrivateMedia(uri: String) {
        viewModelScope.launch {
            repository.unhidePrivateMedia(uri)
            _uiMessage.value = "Removed from Private Folder"
        }
    }

    fun playPrivateItem(item: PrivateMediaEntity) {
        if (item.mediaType == "AUDIO") {
            val track = AudioTrack(
                id = item.uri.hashCode().toLong(),
                uri = item.uri,
                title = item.title,
                artist = item.subtitle,
                album = "Private",
                albumId = -1L,
                durationMs = item.durationMs,
                mimeType = item.mimeType,
                sizeBytes = item.sizeBytes,
                dateAddedSec = item.addedAt / 1000L,
                artworkUri = upgradeLegacyArtworkUri(
                    artworkUri = item.artworkUri,
                    trackUri = item.uri,
                    albumId = -1L,
                    album = "Private",
                    folder = "Private"
                ),
                folderName = "Private",
                formatBadge = "PRIVATE"
            )
            playAudioQueue(listOf(track), 0)
        } else {
            openVideoByUri(uri = item.uri, title = item.title, startPosMs = 0L, isStream = false)
        }
    }

    // Sorting & Layout Preferences
    fun setMusicSort(field: SortField, ascending: Boolean) {
        viewModelScope.launch { repository.updateMusicSort(field, ascending) }
    }

    fun setMusicGridView(enabled: Boolean) {
        viewModelScope.launch { repository.updateMusicGridView(enabled) }
    }

    fun setVideoSort(field: SortField, ascending: Boolean) {
        viewModelScope.launch { repository.updateVideoSort(field, ascending) }
    }

    // Downloads
    fun fetchMediaInfo(rawUrl: String) {
        if (_isInspectingDownload.value) return
        _inspectError.value = null
        val isYoutube = YoutubeExtractor.isYoutubeUrl(rawUrl)
        val serverUrl = settings.value.downloaderServerUrl
        viewModelScope.launch {
            _isInspectingDownload.value = true
            val result = if (isYoutube) {
                YoutubeExtractor.fetchInfo(rawUrl)
            } else {
                repository.fetchDownloadMediaInfo(rawUrl, serverUrl)
            }
            result
                .onSuccess { info ->
                    _inspectedMedia.value = info
                }
                .onFailure { err ->
                    _inspectedMedia.value = null
                    _inspectError.value = err.localizedMessage
                        ?: if (isYoutube) {
                            "Could not load YouTube video formats."
                        } else {
                            "Could not reach backend server at $serverUrl."
                        }
                }
            _isInspectingDownload.value = false
        }
    }

    fun clearInspectedMedia() {
        _inspectedMedia.value = null
        _inspectError.value = null
    }

    fun handleIncomingSharedText(rawText: String?, isColdStart: Boolean = false) {
        val extracted = extractValidHttpUrl(rawText) ?: run {
            if (!rawText.isNullOrBlank()) {
                _uiMessage.value = "No valid media link found in shared text."
            }
            return
        }
        if (ExternalIntentHelper.isDirectMediaUrl(extracted)) {
            _pendingStreamChooserUrl.value = extracted
            _launchedExternallyForPlayback.value = false
        } else {
            _launchedExternallyForPlayback.value = false
            _pendingSharedUrl.value = extracted
        }
    }

    fun handleIncomingSharedMedia(uri: Uri?, mimeType: String?, isColdStart: Boolean = false) {
        if (uri == null) return
        handleIncomingSharedMediaUris(listOf(uri), mimeType, isColdStart)
    }

    fun handleIncomingSharedMediaUris(
        uris: List<Uri>,
        mimeType: String? = null,
        isColdStart: Boolean = false
    ) {
        if (uris.isEmpty()) return
        if (uris.size == 1) {
            handleIncomingViewUri(uris.first(), mimeType, isColdStart)
            return
        }
        val resolvedMime = mimeType?.lowercase().orEmpty()
        val firstRaw = uris.first().toString()
        val treatAsAudio = ExternalIntentHelper.isAudioMimeOrExt(firstRaw, resolvedMime)
        if (treatAsAudio) {
            _launchedExternallyForPlayback.value = isColdStart
            playExternalAudioUris(uris)
        } else {
            _launchedExternallyForPlayback.value = isColdStart
            openExternalVideoUri(uris.first())
        }
    }

    fun handleIncomingViewUri(uri: Uri?, mimeType: String? = null, isColdStart: Boolean = false) {
        if (uri == null) return
        val raw = uri.toString()
        val scheme = uri.scheme?.lowercase().orEmpty()
        val resolvedMime = mimeType?.lowercase().orEmpty()

        when {
            ExternalIntentHelper.isLiveStreamScheme(scheme) -> {
                _launchedExternallyForPlayback.value = isColdStart
                val err = playNetworkStream(raw, "", settings.value.defaultNetworkEngine, false)
                if (err != null) _uiMessage.value = err
            }
            scheme == "content" || scheme == "file" -> {
                if (ExternalIntentHelper.isM3uMimeOrExt(raw, resolvedMime)) {
                    inspectLocalM3uUri(uri, isColdStart)
                } else if (ExternalIntentHelper.isAudioMimeOrExt(raw, resolvedMime)) {
                    _launchedExternallyForPlayback.value = isColdStart
                    playExternalAudioUris(listOf(uri))
                } else {
                    _launchedExternallyForPlayback.value = isColdStart
                    openExternalVideoUri(uri)
                }
            }
            scheme == "http" || scheme == "https" -> {
                if (YoutubeExtractor.isYoutubeUrl(raw)) {
                    val validated = extractValidHttpUrl(raw) ?: return
                    _launchedExternallyForPlayback.value = false
                    _pendingSharedUrl.value = validated
                } else if (ExternalIntentHelper.isM3uMimeOrExt(raw, resolvedMime)) {
                    inspectRemoteM3uUrl(raw, isColdStart)
                } else if (ExternalIntentHelper.isDirectMediaUrl(raw, resolvedMime)) {
                    _launchedExternallyForPlayback.value = isColdStart
                    val err = playNetworkStream(raw, "", settings.value.defaultNetworkEngine, false)
                    if (err != null) _uiMessage.value = err
                } else {
                    val validated = extractValidHttpUrl(raw) ?: return
                    _launchedExternallyForPlayback.value = false
                    _pendingSharedUrl.value = validated
                }
            }
            else -> {
                _uiMessage.value = "Unsupported link format."
            }
        }
    }

    private fun openExternalVideoUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                verifyUriReadable(uri)
                repository.resolveExternalVideo(uri)
            }.onSuccess { video ->
                audioController.pauseIfPlaying()
                _activeVideoRequest.value = ActiveVideoRequest(
                    uri = video.uri,
                    title = video.title.ifBlank { "External Video" },
                    isNetworkStream = false,
                    preferredEngine = settings.value.defaultNetworkEngine,
                    startPositionMs = 0L
                )
            }.onFailure { err ->
                _launchedExternallyForPlayback.value = false
                _uiMessage.value = when (err) {
                    is SecurityException -> "Permission denied to open this video."
                    else -> err.localizedMessage?.take(80) ?: "Unable to play selected video."
                }
            }
        }
    }

    private fun playExternalAudioUris(uris: List<Uri>) {
        viewModelScope.launch {
            val resolvedTracks = mutableListOf<AudioTrack>()
            var deniedCount = 0
            var failedCount = 0
            for (uri in uris) {
                runCatching {
                    verifyUriReadable(uri)
                    repository.resolveExternalAudio(uri)
                }.onSuccess { track ->
                    if (track != null) resolvedTracks.add(track) else failedCount++
                }.onFailure { err ->
                    if (err is SecurityException) deniedCount++ else failedCount++
                }
            }
            if (resolvedTracks.isNotEmpty()) {
                playAudioQueue(resolvedTracks, 0)
            } else {
                _launchedExternallyForPlayback.value = false
                _uiMessage.value = when {
                    deniedCount > 0 -> "Permission denied to open audio file."
                    failedCount > 0 -> "Unsupported or unreadable audio file."
                    else -> "Unable to open selected audio file."
                }
            }
        }
    }

    private suspend fun verifyUriReadable(uri: Uri) = withContext(Dispatchers.IO) {
        val scheme = uri.scheme?.lowercase()
        if (scheme == "content" || scheme == "file") {
            app.contentResolver.openAssetFileDescriptor(uri, "r")?.use { }
                ?: throw SecurityException("Cannot read URI")
        }
    }

    private fun inspectLocalM3uUri(uri: Uri, isColdStart: Boolean) {
        viewModelScope.launch {
            val sample = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(uri)?.use { stream ->
                        val buffer = ByteArray(16 * 1024)
                        val read = stream.read(buffer)
                        if (read > 0) String(buffer, 0, read, Charsets.UTF_8) else ""
                    }.orEmpty()
                }
            }
            sample.onSuccess { text ->
                val rawName = ExternalIntentHelper.deriveFriendlyName(
                    runCatching { Uri.decode(uri.lastPathSegment.orEmpty()) }.getOrDefault(uri.lastPathSegment.orEmpty()),
                    fallback = "M3U Playlist"
                )
                if (ExternalIntentHelper.isIptvPlaylistText(text)) {
                    _launchedExternallyForPlayback.value = false
                    _pendingM3uImport.value = PendingM3uImport(uri = uri, suggestedName = rawName)
                } else if (ExternalIntentHelper.isPureM3uExtension(uri.toString(), app.contentResolver.getType(uri))) {
                    // Pure .m3u with no #EXTINF marker -> still offer import safely
                    _launchedExternallyForPlayback.value = false
                    _pendingM3uImport.value = PendingM3uImport(uri = uri, suggestedName = rawName)
                } else {
                    _launchedExternallyForPlayback.value = isColdStart
                    openExternalVideoUri(uri)
                }
            }.onFailure { err ->
                _launchedExternallyForPlayback.value = false
                _uiMessage.value = when (err) {
                    is SecurityException -> "Permission denied to read playlist file."
                    else -> "Unable to read playlist file."
                }
            }
        }
    }

    private fun inspectRemoteM3uUrl(rawUrl: String, isColdStart: Boolean) {
        viewModelScope.launch {
            val sample = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 3500
                        readTimeout = 3500
                        requestMethod = "GET"
                        setRequestProperty("Range", "bytes=0-16383")
                    }
                    try {
                        conn.inputStream.use { stream ->
                            val buf = ByteArray(16 * 1024)
                            val read = stream.read(buf)
                            if (read > 0) String(buf, 0, read, Charsets.UTF_8) else ""
                        }
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull().orEmpty()
            }
            if (ExternalIntentHelper.isIptvPlaylistText(sample)) {
                _launchedExternallyForPlayback.value = false
                _pendingM3uImport.value = PendingM3uImport(
                    url = rawUrl,
                    suggestedName = ExternalIntentHelper.deriveFriendlyName(rawUrl, fallback = "M3U Playlist")
                )
            } else {
                _launchedExternallyForPlayback.value = isColdStart
                val err = playNetworkStream(rawUrl, "", settings.value.defaultNetworkEngine, false)
                if (err != null) _uiMessage.value = err
            }
        }
    }

    fun confirmPendingM3uImport() {
        val pending = _pendingM3uImport.value ?: return
        _pendingM3uImport.value = null
        when {
            pending.uri != null -> importM3uFileUri(pending.uri)
            pending.url != null -> importM3uPlaylistFromUrl(
                name = pending.suggestedName,
                url = pending.url,
                engine = settings.value.defaultNetworkEngine
            )
        }
    }

    fun dismissPendingM3uImport() {
        _pendingM3uImport.value = null
    }

    fun choosePlayPendingStream() {
        val url = _pendingStreamChooserUrl.value ?: return
        _pendingStreamChooserUrl.value = null
        val err = playNetworkStream(url, "", settings.value.defaultNetworkEngine, false)
        if (err != null) _uiMessage.value = err
    }

    fun chooseDownloadPendingStream() {
        val url = _pendingStreamChooserUrl.value ?: return
        _pendingStreamChooserUrl.value = null
        _pendingSharedUrl.value = url
    }

    fun dismissStreamChooser() {
        _pendingStreamChooserUrl.value = null
    }

    fun clearExternalLaunchFlag() {
        _launchedExternallyForPlayback.value = false
    }

    fun consumePendingSharedUrl() {
        _pendingSharedUrl.value = null
    }

    fun saveDownloaderServerUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        val resolved = if (trimmed.isEmpty()) {
            MediaDownloadManager.API_BASE_URL
        } else {
            MediaDownloadManager.normalizeServerBaseUrl(trimmed) ?: return false
        }
        viewModelScope.launch {
            repository.updateDownloaderServerUrl(
                if (trimmed.isEmpty()) "" else resolved
            )
        }
        _inspectError.value = null
        _uiMessage.value = "Server URL saved: $resolved"
        return true
    }

    fun startDownload(
        info: InspectedMediaInfo,
        option: DownloadOption
    ) {
        if (_isStartingDownload.value) return
        _inspectError.value = null
        val isYoutube = YoutubeExtractor.isYoutubeUrl(info.originalUrl)
        val serverUrl = settings.value.downloaderServerUrl
        viewModelScope.launch {
            _isStartingDownload.value = true
            val result = if (isYoutube || !option.audioUrl.isNullOrBlank()) {
                repository.startDirectDownload(info, option)
            } else {
                repository.startBackendDownload(info, option, serverUrl)
            }
            result
                .onSuccess {
                    _uiMessage.value = "Download started (${option.label})"
                }
                .onFailure { err ->
                    val msg = err.localizedMessage
                        ?: if (isYoutube) {
                            "Failed to start direct YouTube download."
                        } else {
                            "Failed to start download from $serverUrl."
                        }
                    _inspectError.value = msg
                    _uiMessage.value = msg
                }
            _isStartingDownload.value = false
        }
    }

    fun pauseDownload(id: Long) = repository.pauseDownload(id)
    fun resumeDownload(id: Long) = repository.resumeDownload(id)
    fun cancelDownload(id: Long) = repository.cancelDownload(id)
    fun deleteDownload(id: Long) = repository.deleteDownload(id)
    fun clearFinishedDownloads() = repository.clearFinishedDownloads()

    fun playDownloadedItem(item: DownloadItemEntity) {
        val uri = item.localUri ?: return
        if (item.mediaType == DownloadMediaType.AUDIO.name) {
            val resolvedAlbum = item.author.ifBlank { "Downloads" }
            val resolvedArtUri = item.localArtworkPath
                ?.takeIf { it.isNotBlank() }
                ?.let { java.io.File(it) }
                ?.takeIf { it.exists() && it.length() > 0L }
                ?.let { android.net.Uri.fromFile(it).toString() }
                ?: com.example.data.mediastore.buildAudioArtworkUri(
                    trackUri = uri,
                    albumId = -1L,
                    album = resolvedAlbum,
                    folder = "Downloads"
                )
            val track = AudioTrack(
                id = item.id,
                uri = uri,
                title = item.title,
                artist = item.author,
                album = resolvedAlbum,
                albumId = -1L,
                durationMs = 0L,
                mimeType = item.mimeType,
                sizeBytes = item.totalBytes.coerceAtLeast(0L),
                dateAddedSec = item.createdAt / 1000L,
                artworkUri = resolvedArtUri,
                folderName = "Downloads",
                formatBadge = item.qualityLabel
            )
            playAudioQueue(listOf(track), 0)
        } else {
            openVideoByUri(uri = uri, title = item.title, startPosMs = 0L, isStream = false)
        }
    }

    fun setThemeMode(mode: com.example.model.AppThemeMode) {
        viewModelScope.launch { repository.updateThemeMode(mode) }
    }

    fun setAccentPreset(preset: com.example.model.AccentPreset) {
        viewModelScope.launch { repository.updateAccentPreset(preset) }
    }

    fun setBackgroundPreset(preset: BackgroundPreset) {
        viewModelScope.launch { repository.updateBackgroundPreset(preset) }
    }

    fun setCustomAccentHex(colorHex: Long?) {
        viewModelScope.launch { repository.updateCustomAccentHex(colorHex) }
    }

    fun setCustomBackgroundPhoto(uri: Uri?) {
        viewModelScope.launch {
            if (uri == null) {
                val oldPath = settings.value.customBackgroundPath
                if (!oldPath.isNullOrBlank()) {
                    withContext(Dispatchers.IO) { runCatching { File(oldPath).delete() } }
                }
                repository.updateCustomBackgroundPath(null)
                _uiMessage.value = "Player background cleared"
                return@launch
            }
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dest = File(app.filesDir, "abir_custom_bg_${System.currentTimeMillis()}.jpg")
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("Cannot read selected image")
                    app.filesDir.listFiles()?.forEach { file ->
                        if (file.name.startsWith("abir_custom_bg_") && file.absolutePath != dest.absolutePath) {
                            file.delete()
                        }
                    }
                    dest.absolutePath
                }.getOrNull()
            }
            if (savedPath != null) {
                repository.updateCustomBackgroundPath(savedPath)
                _uiMessage.value = "Player background updated"
            } else {
                _uiMessage.value = "Could not load selected image"
            }
        }
    }

    fun setDefaultNetworkEngine(engine: PlaybackEngine) {
        viewModelScope.launch { repository.updateDefaultNetworkEngine(engine) }
    }

    fun setDefaultVideoSpeed(speed: Float) {
        viewModelScope.launch { repository.updateDefaultVideoSpeed(speed) }
    }

    fun setResumeVideoPlayback(enabled: Boolean) {
        viewModelScope.launch { repository.updateResumeVideoPlayback(enabled) }
    }

    fun setResumeAudioPlayback(enabled: Boolean) {
        viewModelScope.launch { repository.updateResumeAudioPlayback(enabled) }
    }

    fun setAutoPlayNextAudio(enabled: Boolean) {
        viewModelScope.launch { repository.updateAutoPlayNextAudio(enabled) }
    }

    fun setVlcHardwareAcceleration(enabled: Boolean) {
        viewModelScope.launch { repository.updateVlcHardwareAcceleration(enabled) }
    }

    fun setGestureControlsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateGestureControlsEnabled(enabled) }
    }

    fun setAutoResumeOnLaunch(enabled: Boolean) {
        viewModelScope.launch { repository.updateAutoResumeOnLaunch(enabled) }
    }

    fun setVideoBackgroundPlay(enabled: Boolean) {
        viewModelScope.launch { repository.updateVideoBackgroundPlay(enabled) }
    }

    fun setUpdateManifestUrl(url: String) {
        viewModelScope.launch {
            val trimmed = url.trim()
            if (trimmed.isNotEmpty() && AppUpdateManager.normalizeUpdateUrl(trimmed) == null) {
                _uiMessage.value = "Enter a valid https:// GitHub repo or version.json URL"
                return@launch
            }
            repository.updateManifestUrl(trimmed)
            _uiMessage.value = if (trimmed.isEmpty()) "Update URL cleared" else "Update URL saved"
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAutoCheckUpdates(enabled)
            UpdateCheckScheduler.syncSchedule(app, enabled)
            if (enabled && _appUpdateState.value is AppUpdateUiState.Idle) {
                checkForUpdates(manual = false)
            }
        }
    }

    fun markUpdateNotificationPrompted() {
        viewModelScope.launch { repository.updateNotificationPrompted(true) }
    }

    fun handleNotificationUpdateLaunch(autoDownload: Boolean) {
        UpdateNotificationHelper.cancelUpdateNotification(app)
        val current = _appUpdateState.value
        if (current is AppUpdateUiState.UpdateAvailable && autoDownload) {
            downloadAndInstallUpdate()
        } else {
            checkForUpdates(manual = true, autoDownloadOnFound = autoDownload)
        }
    }

    fun setSnowfallOnRefresh(enabled: Boolean) {
        viewModelScope.launch { repository.updateSnowfallOnRefresh(enabled) }
    }

    fun markIslandSettingsLoaded() {
        _islandSettingsLoaded.value = true
    }

    fun setDynamicIslandEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateDynamicIslandEnabled(enabled, userInitiated = true)
            if (enabled) {
                if (com.example.player.AbirIslandAccessibilityService.canHostDynamicIsland(app)) {
                    com.example.player.DynamicIslandService.startOrSync(app)
                    if (settings.value.dynamicIslandKeepAliveEnabled) {
                        com.example.player.IslandKeepAliveService.start(app)
                    }
                } else {
                    com.example.player.IslandKeepAliveService.stop(app)
                }
            } else {
                com.example.player.DynamicIslandService.stop(app)
                com.example.player.IslandKeepAliveService.stop(app)
                com.example.player.IslandSetupPrompter.cancelNotification(app)
            }
        }
    }

    fun setDynamicIslandKeepAliveEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateDynamicIslandKeepAliveEnabled(enabled)
            if (enabled &&
                settings.value.dynamicIslandEnabled &&
                (android.provider.Settings.canDrawOverlays(app) ||
                    com.example.player.AbirIslandAccessibilityService.isConnectedFlow.value)
            ) {
                com.example.player.IslandKeepAliveService.start(app)
            } else {
                com.example.player.IslandKeepAliveService.stop(app)
            }
        }
    }

    fun setDynamicIslandAboveStatusBar(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateDynamicIslandAboveStatusBar(enabled)
            if (settings.value.dynamicIslandEnabled &&
                com.example.player.AbirIslandAccessibilityService.canHostDynamicIsland(app)
            ) {
                com.example.player.DynamicIslandService.startOrSync(app)
            }
            com.example.player.IslandKeepAliveService.sync(
                app,
                settings.value.copy(dynamicIslandAboveStatusBar = enabled)
            )
        }
    }

    fun snoozeDynamicIslandPrompt() {
        val untilMs = System.currentTimeMillis() + com.example.player.IslandSetupPrompter.SNOOZE_DURATION_MS
        com.example.player.IslandSetupPrompter.cancelNotification(app)
        viewModelScope.launch { repository.updateDynamicIslandSnoozeUntilMs(untilMs) }
    }

    fun setDynamicIslandDontAskAgain() {
        com.example.player.IslandSetupPrompter.cancelNotification(app)
        viewModelScope.launch { repository.updateDynamicIslandDontAskAgain(true) }
    }

    fun resetDynamicIslandPrompts() {
        com.example.player.IslandSetupPrompter.resetSessionFlag()
        viewModelScope.launch {
            repository.resetDynamicIslandPrompts()
            showMessage("Dynamic Island setup reminder reset")
        }
    }

    fun setDynamicIslandMode(mode: com.example.model.DynamicIslandMode) {
        viewModelScope.launch { repository.updateDynamicIslandMode(mode) }
    }

    fun setDynamicIslandSizePercent(percent: Int) {
        viewModelScope.launch { repository.updateDynamicIslandSizePercent(percent) }
    }

    fun setDynamicIslandTopOffsetDp(offsetDp: Int) {
        viewModelScope.launch { repository.updateDynamicIslandTopOffsetDp(offsetDp) }
    }

    fun setDynamicIslandHideInLandscape(hide: Boolean) {
        viewModelScope.launch { repository.updateDynamicIslandHideInLandscape(hide) }
    }

    fun refreshOverlayPermissionOnResume() {
        val hasOverlay = runCatching { android.provider.Settings.canDrawOverlays(app) }.getOrDefault(false)
        val a11yReady = settings.value.dynamicIslandAboveStatusBar &&
            com.example.player.AbirIslandAccessibilityService.isConnectedOrEnabled(app)
        if (!hasOverlay && !a11yReady) {
            com.example.player.DynamicIslandService.stop(app)
            com.example.player.IslandKeepAliveService.stop(app)
        } else if (settings.value.dynamicIslandEnabled) {
            com.example.player.DynamicIslandService.startOrSync(app)
            com.example.player.IslandKeepAliveService.sync(app, settings.value)
        } else {
            com.example.player.IslandKeepAliveService.stop(app)
        }
        if (hasOverlay) {
            com.example.player.IslandSetupPrompter.cancelNotification(app)
        }
    }

    fun showMessage(msg: String) {
        _uiMessage.value = msg
    }

    fun checkForUpdates(
        manual: Boolean = true,
        overrideUrl: String? = null,
        autoDownloadOnFound: Boolean = false
    ) {
        val rawUrl = (overrideUrl ?: settings.value.updateManifestUrl).trim()
        if (rawUrl.isEmpty()) {
            if (manual) {
                _appUpdateState.value = AppUpdateUiState.Error(
                    "Set your GitHub repository URL or version.json link first."
                )
            }
            return
        }
        if (overrideUrl != null && AppUpdateManager.normalizeUpdateUrl(rawUrl) != null) {
            viewModelScope.launch { repository.updateManifestUrl(rawUrl) }
        }
        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            _appUpdateState.value = AppUpdateUiState.Checking
            AppUpdateManager.checkForUpdate(
                rawManifestUrl = rawUrl,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME
            ).onSuccess { outcome ->
                when (outcome) {
                    is UpdateCheckOutcome.UpdateFound -> {
                        UpdateNotificationHelper.cancelUpdateNotification(app)
                        repository.updateLastNotifiedUpdateKey(
                            UpdateNotificationHelper.buildVersionKey(outcome.info)
                        )
                        _appUpdateState.value = AppUpdateUiState.UpdateAvailable(
                            info = outcome.info,
                            currentVersionName = BuildConfig.VERSION_NAME,
                            currentVersionCode = BuildConfig.VERSION_CODE
                        )
                        if (autoDownloadOnFound) {
                            downloadAndInstallUpdate()
                        }
                    }
                    is UpdateCheckOutcome.AlreadyLatest -> {
                        UpdateNotificationHelper.cancelUpdateNotification(app)
                        repository.updateLastNotifiedUpdateKey(null)
                        if (manual) {
                            _appUpdateState.value = AppUpdateUiState.UpToDate(
                                outcome.currentVersionName,
                                outcome.currentVersionCode
                            )
                            _uiMessage.value = "You have the latest version (${outcome.currentVersionName})"
                        } else {
                            _appUpdateState.value = AppUpdateUiState.Idle
                        }
                    }
                }
            }.onFailure { err ->
                if (manual) {
                    _appUpdateState.value = AppUpdateUiState.Error(
                        err.localizedMessage ?: "Failed to check for updates."
                    )
                } else {
                    _appUpdateState.value = AppUpdateUiState.Idle
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val current = _appUpdateState.value
        val info: AppUpdateInfo = when (current) {
            is AppUpdateUiState.UpdateAvailable -> current.info
            else -> return
        }
        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            _appUpdateState.value = AppUpdateUiState.Downloading(
                info = info,
                downloadedBytes = 0L,
                totalBytes = info.sizeBytes,
                progressFraction = if (info.sizeBytes > 0L) 0f else null
            )
            AppUpdateManager.downloadApk(
                context = app,
                info = info,
                onProgress = { dl, total, frac ->
                    _appUpdateState.value = AppUpdateUiState.Downloading(
                        info = info,
                        downloadedBytes = dl,
                        totalBytes = total,
                        progressFraction = frac
                    )
                }
            ).onSuccess { apkFile ->
                _appUpdateState.value = AppUpdateUiState.ReadyToInstall(
                    info = info,
                    apkFilePath = apkFile.absolutePath,
                    needsInstallPermission = !AppUpdateManager.canInstallPackages(app)
                )
            }.onFailure { err ->
                _appUpdateState.value = AppUpdateUiState.Error(
                    err.localizedMessage ?: "Could not download APK update."
                )
            }
        }
    }

    fun refreshInstallPermissionOnResume() {
        val current = _appUpdateState.value
        if (current is AppUpdateUiState.ReadyToInstall) {
            val needsPerm = !AppUpdateManager.canInstallPackages(app)
            if (needsPerm != current.needsInstallPermission) {
                _appUpdateState.value = current.copy(needsInstallPermission = needsPerm)
            }
        }
    }

    fun cancelUpdateDownload() {
        updateJob?.cancel()
        updateJob = null
        _appUpdateState.value = AppUpdateUiState.Idle
    }

    fun dismissUpdateDialog() {
        if (_appUpdateState.value !is AppUpdateUiState.Downloading) {
            _appUpdateState.value = AppUpdateUiState.Idle
        }
    }

    // Video to Audio Converter
    fun prepareVideoToAudioFromVideo(video: VideoItem) {
        videoToAudioJob?.cancel()
        val cleanTitle = VideoToAudioConverter.stripExtension(video.title).ifBlank { "Extracted Audio" }
        _videoToAudioState.value = VideoToAudioUiState.Ready(
            sourceUri = video.uri,
            sourceTitle = cleanTitle,
            durationMs = video.durationMs,
            selectedFormat = AudioExtractFormat.M4A_AAC,
            outputName = cleanTitle
        )
    }

    fun prepareVideoToAudioFromUri(uri: Uri) {
        videoToAudioJob?.cancel()
        viewModelScope.launch {
            val (title, durationMs) = VideoToAudioConverter.inspectSourceTitleAndDuration(app, uri)
            _videoToAudioState.value = VideoToAudioUiState.Ready(
                sourceUri = uri.toString(),
                sourceTitle = title,
                durationMs = durationMs,
                selectedFormat = AudioExtractFormat.M4A_AAC,
                outputName = title
            )
        }
    }

    fun updateVideoToAudioOutputName(name: String) {
        val current = _videoToAudioState.value
        if (current is VideoToAudioUiState.Ready) {
            _videoToAudioState.value = current.copy(outputName = name)
        }
    }

    fun selectVideoToAudioFormat(format: AudioExtractFormat) {
        val current = _videoToAudioState.value
        if (current is VideoToAudioUiState.Ready) {
            _videoToAudioState.value = current.copy(selectedFormat = format)
        }
    }

    fun startVideoToAudioConversion(hasAudioPermission: Boolean) {
        val current = _videoToAudioState.value as? VideoToAudioUiState.Ready ?: return
        val sourceUri = runCatching { Uri.parse(current.sourceUri) }.getOrNull() ?: return
        val outputTitle = current.outputName.trim().ifEmpty { current.sourceTitle }

        videoToAudioJob?.cancel()
        videoToAudioJob = viewModelScope.launch {
            _videoToAudioState.value = VideoToAudioUiState.Converting(
                sourceTitle = outputTitle,
                format = current.selectedFormat,
                progress = 0.02f,
                stageLabel = "Preparing audio extractor..."
            )
            VideoToAudioConverter.extractAudio(
                context = app,
                sourceUri = sourceUri,
                outputTitle = outputTitle,
                format = current.selectedFormat,
                knownDurationMs = current.durationMs,
                onProgress = { progress, stage ->
                    _videoToAudioState.value = VideoToAudioUiState.Converting(
                        sourceTitle = outputTitle,
                        format = current.selectedFormat,
                        progress = progress,
                        stageLabel = stage
                    )
                }
            ).onSuccess { result ->
                repository.addExtractedAudioTrack(result.track)
                if (hasAudioPermission) {
                    runCatching { repository.refreshAudioLibrary() }
                }
                _videoToAudioState.value = VideoToAudioUiState.Completed(result)
                _uiMessage.value = "Audio saved: ${result.displayName}"
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) return@onFailure
                _videoToAudioState.value = VideoToAudioUiState.Error(
                    sourceUri = current.sourceUri,
                    sourceTitle = current.sourceTitle,
                    durationMs = current.durationMs,
                    message = err.localizedMessage ?: "Unable to extract audio from this video."
                )
            }
        }
    }

    fun cancelVideoToAudioConversion() {
        videoToAudioJob?.cancel()
        videoToAudioJob = null
        _videoToAudioState.value = VideoToAudioUiState.Idle
    }

    fun resetVideoToAudio() {
        if (_videoToAudioState.value !is VideoToAudioUiState.Converting) {
            _videoToAudioState.value = VideoToAudioUiState.Idle
        }
    }

    fun playConvertedAudio(result: ConvertedAudioResult) {
        playAudioQueue(listOf(result.track), 0)
    }

    override fun onCleared() {
        audioController.disconnectUiOnly()
        audioOutputHelper.release()
        super.onCleared()
    }

    private fun FavoriteTrackEntity.toAudioTrack(): AudioTrack = AudioTrack(
        id = mediaId,
        uri = uri,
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
            trackUri = uri,
            albumId = -1L,
            album = album,
            folder = "Favorites"
        ),
        folderName = "Favorites",
        formatBadge = "FAV"
    )

    companion object {
        fun formatPatternNodes(nodes: List<Int>): String =
            nodes.distinct().filter { it in 0..8 }.joinToString("-")

        fun normalizeVaultSecret(lockType: PrivateLockType, secret: String): String = when (lockType) {
            PrivateLockType.PIN -> secret.trim()
            PrivateLockType.PATTERN -> formatPatternNodes(
                secret.split("-").mapNotNull { it.trim().toIntOrNull() }
            )
            PrivateLockType.ALPHANUMERIC -> secret.trim()
        }

        fun validateVaultSecret(lockType: PrivateLockType, secret: String): String? = when (lockType) {
            PrivateLockType.PIN -> {
                val clean = secret.trim()
                if (clean.length !in 4..6 || !clean.all { it.isDigit() }) {
                    "Enter a 4 to 6 digit PIN"
                } else null
            }
            PrivateLockType.PATTERN -> {
                val nodes = secret.split("-").mapNotNull { it.trim().toIntOrNull() }.distinct().filter { it in 0..8 }
                if (nodes.size < 4) {
                    "Connect at least 4 dots for your pattern"
                } else null
            }
            PrivateLockType.ALPHANUMERIC -> {
                val clean = secret.trim()
                if (clean.length < 4) {
                    "Password must be at least 4 characters"
                } else if (!clean.any { it.isLetterOrDigit() }) {
                    "Password must contain letters or numbers"
                } else null
            }
        }

        fun hashVaultSecret(lockType: PrivateLockType, secret: String): String {
            if (lockType == PrivateLockType.PIN) {
                return hashPin(secret)
            }
            val normalized = normalizeVaultSecret(lockType, secret)
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("abir_vault:${lockType.name}:$normalized".toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }

        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("abir_vault:$pin".toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }

        private val HTTP_URL_REGEX = Regex("https?://[^\\s<>\"'`]+", RegexOption.IGNORE_CASE)

        fun extractValidHttpUrl(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val match = HTTP_URL_REGEX.find(raw) ?: return null
            val cleaned = match.value.trimEnd('.', ',', ';', ')', ']', '"', '\'', '>')
            val parsed = runCatching { Uri.parse(cleaned) }.getOrNull() ?: return null
            val scheme = parsed.scheme?.lowercase() ?: return null
            if (scheme != "http" && scheme != "https") return null
            val host = parsed.host?.trim() ?: return null
            if (host.isEmpty() || !host.contains('.')) return null
            return cleaned
        }

        fun hashSecurityAnswer(answer: String): String {
            val normalized = answer.trim().lowercase()
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("abir_recovery:$normalized".toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }

        fun sortAudioTracks(
            list: List<AudioTrack>,
            field: SortField,
            ascending: Boolean
        ): List<AudioTrack> {
            val comparator: Comparator<AudioTrack> = when (field) {
                SortField.NAME -> compareBy { it.title.lowercase() }
                SortField.DATE -> compareBy { it.dateAddedSec }
                SortField.SIZE -> compareBy { it.sizeBytes }
                SortField.DURATION -> compareBy { it.durationMs }
            }
            return if (ascending) list.sortedWith(comparator) else list.sortedWith(comparator.reversed())
        }

        fun sortVideos(
            list: List<VideoItem>,
            field: SortField,
            ascending: Boolean
        ): List<VideoItem> {
            val comparator: Comparator<VideoItem> = when (field) {
                SortField.NAME -> compareBy { it.title.lowercase() }
                SortField.DATE -> compareBy { it.dateAddedSec }
                SortField.SIZE -> compareBy { it.sizeBytes }
                SortField.DURATION -> compareBy { it.durationMs }
            }
            return if (ascending) list.sortedWith(comparator) else list.sortedWith(comparator.reversed())
        }
    }
}

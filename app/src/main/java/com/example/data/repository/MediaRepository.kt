package com.example.data.repository

import android.net.Uri
import com.example.data.download.MediaDownloadManager
import com.example.data.local.AbirDao
import com.example.data.local.DownloadItemEntity
import com.example.data.local.FavoriteTrackEntity
import com.example.data.local.NetworkStreamEntity
import com.example.data.local.PlaybackProgressEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.PlaylistWithTracks
import com.example.data.local.PrivateMediaEntity
import com.example.data.local.StreamPlaylistEntity
import com.example.data.local.StreamPlaylistItemEntity
import com.example.data.local.StreamPlaylistWithItems
import com.example.data.local.XtreamServerEntity
import com.example.data.mediastore.MediaStoreScanner
import com.example.data.network.NetworkHttpClient
import com.example.data.network.XtreamApiClient
import com.example.data.preferences.PlayerSettings
import com.example.data.preferences.UserPreferencesRepository
import com.example.model.AccentPreset
import com.example.model.AppThemeMode
import com.example.model.AudioTrack
import com.example.model.BackgroundPreset
import com.example.model.DownloadMediaType
import com.example.model.DownloadOption
import com.example.model.InspectedMediaInfo
import com.example.model.PlaybackEngine
import com.example.model.PrivateLockType
import com.example.model.SortField
import com.example.model.StreamProtocol
import com.example.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class M3uParsedChannel(
    val name: String,
    val url: String,
    val category: String = "",
    val logoUrl: String? = null,
    val userAgent: String? = null,
    val referrer: String? = null
)

class MediaRepository(
    private val dao: AbirDao,
    private val scanner: MediaStoreScanner,
    private val prefs: UserPreferencesRepository,
    private val downloadManager: MediaDownloadManager
) {
    private val _rawAudioTracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    val privateUris: Flow<Set<String>> = dao.observePrivateUris()
        .map { it.toSet() }
        .distinctUntilChanged()
    val privateMedia: Flow<List<PrivateMediaEntity>> = dao.observePrivateMedia()

    val audioTracks: Flow<List<AudioTrack>> = combine(_rawAudioTracks, privateUris) { tracks, hidden ->
        if (hidden.isEmpty()) tracks else tracks.filterNot { hidden.contains(it.uri) }
    }.flowOn(Dispatchers.Default)

    private val _rawVideos = MutableStateFlow<List<VideoItem>>(emptyList())

    private val videoProgressMap: Flow<Map<String, Long>> = dao.observeVideoProgress()
        .map { progressList -> progressList.associate { it.mediaUri to it.positionMs } }
        .distinctUntilChanged()

    val videos: Flow<List<VideoItem>> = combine(_rawVideos, videoProgressMap, privateUris) { vids, progressMap, hidden ->
        vids.asSequence()
            .filterNot { hidden.contains(it.uri) }
            .map { video ->
                val saved = progressMap[video.uri] ?: 0L
                if (video.resumePositionMs == saved) video else video.copy(resumePositionMs = saved)
            }
            .toList()
    }.flowOn(Dispatchers.Default)

    val favoriteUris: Flow<Set<String>> = dao.observeFavoriteUris()
        .map { it.toSet() }
        .distinctUntilChanged()
    val favorites: Flow<List<FavoriteTrackEntity>> = dao.observeFavorites()
    val playlists: Flow<List<PlaylistWithTracks>> = dao.observePlaylistsWithTracks()
    val savedStreams: Flow<List<NetworkStreamEntity>> = dao.observeSavedStreams()
    val recentStreams: Flow<List<NetworkStreamEntity>> = dao.observeRecentStreams()
    val streamPlaylists: Flow<List<StreamPlaylistWithItems>> = dao.observeStreamPlaylists()
    val xtreamServers: Flow<List<XtreamServerEntity>> = dao.observeXtreamServers()
    val recentVideoProgress: Flow<List<PlaybackProgressEntity>> = dao.observeRecentVideos()
    val recentAudioProgress: Flow<List<PlaybackProgressEntity>> = dao.observeAudioProgress()
    val audioProgressMap: Flow<Map<String, Long>> = dao.observeAudioProgress()
        .map { list -> list.associate { it.mediaUri to it.positionMs } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
    val downloads: Flow<List<DownloadItemEntity>> = dao.observeDownloads()
    val downloadSpeeds: StateFlow<Map<Long, Long>> = downloadManager.downloadSpeeds
    val completedAudioEvents: SharedFlow<Unit> = downloadManager.completedAudioEvents
    val settings: Flow<PlayerSettings> = prefs.settingsFlow

    suspend fun refreshAudioLibrary() {
        _rawAudioTracks.value = scanner.scanAudioTracks()
    }

    suspend fun refreshVideoLibrary() {
        _rawVideos.value = scanner.scanVideos()
    }

    suspend fun importSafAudio(uri: Uri): AudioTrack? {
        val track = scanner.resolveAudioFromSafUri(uri) ?: return null
        val current = _rawAudioTracks.value
        if (current.none { it.uri == track.uri }) {
            _rawAudioTracks.value = listOf(track) + current
        }
        return track
    }

    fun addExtractedAudioTrack(track: AudioTrack) {
        val current = _rawAudioTracks.value
        if (current.none { it.uri == track.uri }) {
            _rawAudioTracks.value = listOf(track) + current
        }
    }

    suspend fun importSafVideo(uri: Uri): VideoItem {
        val video = scanner.resolveVideoFromSafUri(uri)
        val current = _rawVideos.value
        if (current.none { it.uri == video.uri }) {
            _rawVideos.value = listOf(video) + current
        }
        return video
    }

    suspend fun resolveExternalAudio(uri: Uri): AudioTrack? = scanner.resolveAudioFromSafUri(uri)

    suspend fun resolveExternalVideo(uri: Uri): VideoItem = scanner.resolveVideoFromSafUri(uri)

    suspend fun toggleFavorite(track: AudioTrack, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.deleteFavorite(track.uri)
        } else {
            dao.insertFavorite(
                FavoriteTrackEntity(
                    uri = track.uri,
                    mediaId = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    artworkUri = track.artworkUri,
                    durationMs = track.durationMs
                )
            )
        }
    }

    suspend fun createPlaylist(name: String, coverUri: String? = null): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return dao.createPlaylist(PlaylistEntity(name = trimmed, coverUri = coverUri?.takeIf { it.isNotBlank() }))
    }

    suspend fun updatePlaylistDetails(playlistId: Long, name: String, coverUri: String?) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        dao.updatePlaylistDetails(playlistId, trimmed, coverUri?.takeIf { it.isNotBlank() })
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.clearPlaylistTracks(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, track: AudioTrack) {
        dao.addTrackToPlaylist(
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackUri = track.uri,
                mediaId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                artworkUri = track.artworkUri,
                durationMs = track.durationMs
            )
        )
    }

    suspend fun addTracksToPlaylist(playlistId: Long, tracks: List<AudioTrack>) {
        tracks.forEach { addTrackToPlaylist(playlistId, it) }
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackUri: String) {
        dao.removeTrackFromPlaylist(playlistId, trackUri)
    }

    suspend fun removeTracksFromPlaylist(playlistId: Long, trackUris: List<String>) {
        if (trackUris.isEmpty()) return
        trackUris.chunked(200).forEach { chunk ->
            dao.removeTracksFromPlaylist(playlistId, chunk)
        }
    }

    suspend fun removeMediaFromCatalogAndDb(uris: List<String>) {
        if (uris.isEmpty()) return
        val uriSet = uris.toSet()
        _rawAudioTracks.value = _rawAudioTracks.value.filterNot { uriSet.contains(it.uri) }
        _rawVideos.value = _rawVideos.value.filterNot { uriSet.contains(it.uri) }
        uris.chunked(200).forEach { chunk ->
            dao.deleteFavoritesByUris(chunk)
            dao.deletePlaylistTracksByUris(chunk)
            dao.deleteProgressByUris(chunk)
            dao.deletePrivateMediaByUris(chunk)
        }
    }

    suspend fun saveNetworkStream(
        name: String,
        url: String,
        preferredEngine: PlaybackEngine,
        isSaved: Boolean = true
    ): NetworkStreamEntity {
        val cleanUrl = url.trim()
        val protocol = StreamProtocol.detect(cleanUrl)
        val cleanName = name.trim().ifEmpty {
            Uri.parse(cleanUrl).lastPathSegment?.takeIf { it.isNotBlank() }
                ?: "${protocol.badge} Stream"
        }
        val existing = dao.findStreamByUrl(cleanUrl)
        val entity = if (existing != null) {
            existing.copy(
                name = cleanName,
                protocol = protocol.name,
                preferredEngine = preferredEngine.name,
                isSaved = isSaved || existing.isSaved
            )
        } else {
            NetworkStreamEntity(
                name = cleanName,
                url = cleanUrl,
                protocol = protocol.name,
                preferredEngine = preferredEngine.name,
                isSaved = isSaved
            )
        }
        val rowId = dao.upsertStream(entity)
        return if (entity.id > 0L) entity else entity.copy(id = rowId)
    }

    suspend fun recordStreamPlayback(url: String, name: String, engine: PlaybackEngine, error: String?) {
        val existing = dao.findStreamByUrl(url.trim())
        val now = System.currentTimeMillis()
        if (existing != null) {
            dao.updateStreamPlaybackStatus(existing.id, now, error)
        } else {
            val protocol = StreamProtocol.detect(url)
            dao.upsertStream(
                NetworkStreamEntity(
                    name = name.ifBlank { "${protocol.badge} Stream" },
                    url = url.trim(),
                    protocol = protocol.name,
                    preferredEngine = engine.name,
                    isSaved = false,
                    lastPlayedAt = now,
                    lastError = error
                )
            )
        }
    }

    suspend fun updateNetworkStreamDetails(
        id: Long,
        name: String,
        url: String,
        preferredEngine: PlaybackEngine
    ) {
        val cleanUrl = url.trim()
        val protocol = StreamProtocol.detect(cleanUrl)
        val cleanName = name.trim().ifEmpty {
            Uri.parse(cleanUrl).lastPathSegment?.takeIf { it.isNotBlank() }
                ?: "${protocol.badge} Stream"
        }
        dao.updateStreamDetails(
            id = id,
            name = cleanName,
            url = cleanUrl,
            protocol = protocol.name,
            preferredEngine = preferredEngine.name
        )
    }

    suspend fun deleteNetworkStream(id: Long) {
        dao.deleteStream(id)
    }

    suspend fun deleteNetworkStreams(ids: List<Long>) {
        if (ids.isEmpty()) return
        ids.chunked(200).forEach { dao.deleteStreamsByIds(it) }
    }

    // Stream Playlists
    suspend fun createStreamPlaylist(name: String): Long {
        val clean = name.trim()
        if (clean.isEmpty()) return -1L
        return dao.createStreamPlaylist(StreamPlaylistEntity(name = clean))
    }

    suspend fun updateStreamPlaylistDetails(playlistId: Long, name: String, sourceUrl: String?) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val cleanSource = sourceUrl?.trim()?.takeIf { it.isNotEmpty() }
        dao.updateStreamPlaylistDetails(playlistId, cleanName, cleanSource)
    }

    suspend fun deleteStreamPlaylist(playlistId: Long) {
        dao.clearStreamPlaylistItems(playlistId)
        dao.deleteStreamPlaylist(playlistId)
    }

    suspend fun deleteStreamPlaylists(playlistIds: List<Long>) {
        if (playlistIds.isEmpty()) return
        playlistIds.chunked(200).forEach { chunk ->
            dao.clearStreamPlaylistItemsForPlaylists(chunk)
            dao.deleteStreamPlaylistsByIds(chunk)
        }
    }

    suspend fun addStreamToPlaylist(
        playlistId: Long,
        name: String,
        url: String,
        engine: PlaybackEngine
    ) {
        val cleanUrl = url.trim()
        val protocol = StreamProtocol.detect(cleanUrl)
        val cleanName = name.trim().ifEmpty {
            Uri.parse(cleanUrl).lastPathSegment?.takeIf { it.isNotBlank() } ?: "Channel"
        }
        dao.insertStreamPlaylistItem(
            StreamPlaylistItemEntity(
                playlistId = playlistId,
                name = cleanName,
                url = cleanUrl,
                protocol = protocol.name,
                preferredEngine = engine.name
            )
        )
    }

    suspend fun deleteStreamPlaylistItem(itemId: Long) {
        dao.deleteStreamPlaylistItem(itemId)
    }

    suspend fun deleteStreamPlaylistItems(itemIds: List<Long>) {
        if (itemIds.isEmpty()) return
        itemIds.chunked(200).forEach { dao.deleteStreamPlaylistItemsByIds(it) }
    }

    suspend fun importM3uPlaylistFromUrl(
        playlistName: String,
        m3uUrl: String,
        engine: PlaybackEngine
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = m3uUrl.trim()
            val text = NetworkHttpClient.fetchText(cleanUrl)
            val parsed = parseM3uContent(text)
            if (parsed.isEmpty()) {
                error("No valid stream URLs found in playlist")
            }

            val resolvedName = playlistName.trim().ifEmpty {
                Uri.parse(cleanUrl).lastPathSegment?.substringBeforeLast('.')
                    ?.takeIf { it.isNotBlank() } ?: "Stream Playlist"
            }
            val now = System.currentTimeMillis()
            val playlistId = dao.createStreamPlaylist(
                StreamPlaylistEntity(
                    name = resolvedName,
                    sourceUrl = cleanUrl,
                    createdAt = now,
                    lastUpdatedAt = now
                )
            )
            val entities = parsed.map { ch ->
                StreamPlaylistItemEntity(
                    playlistId = playlistId,
                    name = ch.name,
                    url = ch.url,
                    protocol = StreamProtocol.detect(ch.url).name,
                    preferredEngine = engine.name,
                    category = ch.category,
                    logoUrl = ch.logoUrl,
                    userAgent = ch.userAgent,
                    referrer = ch.referrer
                )
            }
            dao.insertStreamPlaylistItems(entities)
            entities.size
        }
    }

    suspend fun refreshStreamPlaylist(playlistId: Long): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val playlist = dao.getStreamPlaylistById(playlistId)
                ?: error("Playlist not found")
            val sourceUrl = playlist.sourceUrl?.trim()?.takeIf { it.isNotEmpty() }
                ?: error("This playlist has no remote source URL to update.")
            val text = NetworkHttpClient.fetchText(sourceUrl)
            val parsed = parseM3uContent(text)
            if (parsed.isEmpty()) {
                error("No valid stream URLs returned by provider")
            }
            val defaultEngine = PlaybackEngine.AUTO.name
            dao.clearStreamPlaylistItems(playlistId)
            val entities = parsed.map { ch ->
                StreamPlaylistItemEntity(
                    playlistId = playlistId,
                    name = ch.name,
                    url = ch.url,
                    protocol = StreamProtocol.detect(ch.url).name,
                    preferredEngine = defaultEngine,
                    category = ch.category,
                    logoUrl = ch.logoUrl,
                    userAgent = ch.userAgent,
                    referrer = ch.referrer
                )
            }
            dao.insertStreamPlaylistItems(entities)
            dao.updateStreamPlaylistTimestamp(playlistId, System.currentTimeMillis())
            entities.size
        }
    }

    suspend fun refreshAllRemoteStreamPlaylists(): Int = withContext(Dispatchers.IO) {
        val playlists = runCatching { dao.getAllStreamPlaylists() }.getOrDefault(emptyList())
        var updatedCount = 0
        playlists.forEach { playlist ->
            if (!playlist.sourceUrl.isNullOrBlank()) {
                val res = refreshStreamPlaylist(playlist.id)
                if (res.isSuccess) {
                    updatedCount += 1
                }
            }
        }
        updatedCount
    }

    suspend fun importM3uFromText(
        playlistName: String,
        rawText: String,
        engine: PlaybackEngine
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = parseM3uContent(rawText)
            if (parsed.isEmpty()) {
                error("No valid stream URLs found in file")
            }
            val resolvedName = playlistName.trim().ifEmpty { "Imported Streams" }
            val now = System.currentTimeMillis()
            val playlistId = dao.createStreamPlaylist(
                StreamPlaylistEntity(name = resolvedName, createdAt = now, lastUpdatedAt = now)
            )
            val entities = parsed.map { ch ->
                StreamPlaylistItemEntity(
                    playlistId = playlistId,
                    name = ch.name,
                    url = ch.url,
                    protocol = StreamProtocol.detect(ch.url).name,
                    preferredEngine = engine.name,
                    category = ch.category,
                    logoUrl = ch.logoUrl,
                    userAgent = ch.userAgent,
                    referrer = ch.referrer
                )
            }
            dao.insertStreamPlaylistItems(entities)
            entities.size
        }
    }

    suspend fun saveXtreamServer(
        name: String,
        rawServerUrl: String,
        username: String,
        password: String
    ): XtreamServerEntity {
        val normalizedUrl = XtreamApiClient.normalizeServerUrl(rawServerUrl)
        val cleanUser = username.trim()
        val cleanPass = password.trim()
        val hostLabel = Uri.parse(normalizedUrl).host?.takeIf { it.isNotBlank() } ?: "Xtreme Server"
        val cleanName = name.trim().ifEmpty { hostLabel }
        val existing = dao.findXtreamServer(normalizedUrl, cleanUser)
        val now = System.currentTimeMillis()
        val entity = if (existing != null) {
            existing.copy(
                name = cleanName,
                password = cleanPass,
                lastConnectedAt = now
            )
        } else {
            XtreamServerEntity(
                name = cleanName,
                serverUrl = normalizedUrl,
                username = cleanUser,
                password = cleanPass,
                lastConnectedAt = now,
                createdAt = now
            )
        }
        val rowId = dao.upsertXtreamServer(entity)
        return if (entity.id > 0L) entity else entity.copy(id = rowId)
    }

    suspend fun updateXtreamServerDetails(
        id: Long,
        name: String,
        rawServerUrl: String,
        username: String,
        password: String
    ): XtreamServerEntity? {
        val normalizedUrl = XtreamApiClient.normalizeServerUrl(rawServerUrl)
        val cleanUser = username.trim()
        val cleanPass = password.trim()
        if (normalizedUrl.isBlank() || cleanUser.isBlank() || cleanPass.isBlank()) return null
        val hostLabel = Uri.parse(normalizedUrl).host?.takeIf { it.isNotBlank() } ?: "Xtreme Server"
        val cleanName = name.trim().ifEmpty { hostLabel }
        dao.updateXtreamServerDetails(id, cleanName, normalizedUrl, cleanUser, cleanPass)
        return XtreamServerEntity(
            id = id,
            name = cleanName,
            serverUrl = normalizedUrl,
            username = cleanUser,
            password = cleanPass
        )
    }

    suspend fun deleteXtreamServer(id: Long) {
        dao.deleteXtreamServer(id)
    }

    suspend fun deleteXtreamServers(ids: List<Long>) {
        if (ids.isEmpty()) return
        ids.chunked(200).forEach { dao.deleteXtreamServersByIds(it) }
    }

    suspend fun savePlaybackProgress(
        uri: String,
        title: String,
        mediaType: String,
        positionMs: Long,
        durationMs: Long
    ) {
        if (uri.isBlank()) return
        val safePos = if (durationMs > 0 && positionMs >= durationMs - 3000L) 0L else positionMs.coerceAtLeast(0L)
        dao.upsertProgress(
            PlaybackProgressEntity(
                mediaUri = uri,
                title = title,
                mediaType = mediaType,
                positionMs = safePos,
                durationMs = durationMs.coerceAtLeast(0L),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getSavedPosition(uri: String): Long = dao.getProgress(uri)?.positionMs ?: 0L

    suspend fun fetchDownloadMediaInfo(rawUrl: String, serverBaseUrl: String): Result<InspectedMediaInfo> =
        downloadManager.fetchMediaInfo(rawUrl, serverBaseUrl)

    suspend fun startBackendDownload(
        info: InspectedMediaInfo,
        option: DownloadOption,
        serverBaseUrl: String
    ): Result<Long> = if (!option.audioUrl.isNullOrBlank()) {
        downloadManager.startDirectDownload(info, option)
    } else {
        downloadManager.startBackendDownload(info, option, serverBaseUrl)
    }

    suspend fun startDirectDownload(
        info: InspectedMediaInfo,
        option: DownloadOption
    ): Result<Long> = downloadManager.startDirectDownload(info, option)

    fun pauseDownload(id: Long) = downloadManager.pauseDownload(id)
    fun resumeDownload(id: Long) = downloadManager.resumeDownload(id)
    fun cancelDownload(id: Long) = downloadManager.cancelDownload(id)
    fun deleteDownload(id: Long) = downloadManager.deleteDownload(id)
    fun clearFinishedDownloads() = downloadManager.clearFinishedHistory()

    suspend fun hideAudioToPrivate(track: AudioTrack) {
        dao.insertPrivateMedia(
            PrivateMediaEntity(
                uri = track.uri,
                mediaType = "AUDIO",
                title = track.title,
                subtitle = track.artist,
                durationMs = track.durationMs,
                sizeBytes = track.sizeBytes,
                mimeType = track.mimeType,
                artworkUri = track.artworkUri
            )
        )
    }

    suspend fun hideVideoToPrivate(video: VideoItem) {
        dao.insertPrivateMedia(
            PrivateMediaEntity(
                uri = video.uri,
                mediaType = "VIDEO",
                title = video.title,
                subtitle = video.folderName,
                durationMs = video.durationMs,
                sizeBytes = video.sizeBytes,
                mimeType = video.mimeType
            )
        )
    }

    suspend fun importSafToPrivate(uri: Uri, isVideo: Boolean) {
        if (isVideo) {
            val video = scanner.resolveVideoFromSafUri(uri)
            hideVideoToPrivate(video)
        } else {
            val track = scanner.resolveAudioFromSafUri(uri)
            if (track != null) hideAudioToPrivate(track)
        }
    }

    suspend fun unhidePrivateMedia(uri: String) {
        dao.deletePrivateMedia(uri)
    }

    suspend fun updateThemeMode(mode: AppThemeMode) = prefs.setThemeMode(mode)
    suspend fun updateAccentPreset(preset: AccentPreset) = prefs.setAccentPreset(preset)
    suspend fun updateBackgroundPreset(preset: BackgroundPreset) = prefs.setBackgroundPreset(preset)
    suspend fun updateCustomAccentHex(colorHex: Long?) = prefs.setCustomAccentHex(colorHex)
    suspend fun updateCustomBackgroundPath(path: String?) = prefs.setCustomBackgroundPath(path)
    suspend fun updateDefaultNetworkEngine(engine: PlaybackEngine) = prefs.setDefaultNetworkEngine(engine)
    suspend fun updateDefaultVideoSpeed(speed: Float) = prefs.setDefaultVideoSpeed(speed)
    suspend fun updateResumeVideoPlayback(enabled: Boolean) = prefs.setResumeVideoPlayback(enabled)
    suspend fun updateResumeAudioPlayback(enabled: Boolean) = prefs.setResumeAudioPlayback(enabled)
    suspend fun updateAutoPlayNextAudio(enabled: Boolean) = prefs.setAutoPlayNextAudio(enabled)
    suspend fun updateVlcHardwareAcceleration(enabled: Boolean) = prefs.setVlcHardwareAcceleration(enabled)
    suspend fun updateGestureControlsEnabled(enabled: Boolean) = prefs.setGestureControlsEnabled(enabled)
    suspend fun updateAutoResumeOnLaunch(enabled: Boolean) = prefs.setAutoResumeOnLaunch(enabled)
    suspend fun updateVideoBackgroundPlay(enabled: Boolean) = prefs.setVideoBackgroundPlay(enabled)
    suspend fun updatePrivatePinHash(hash: String?) = prefs.setPrivatePinHash(hash)
    suspend fun updatePrivateLockType(lockType: PrivateLockType) = prefs.setPrivateLockType(lockType)
    suspend fun updatePrivateTouchLockEnabled(enabled: Boolean) = prefs.setPrivateTouchLockEnabled(enabled)
    suspend fun updatePrivateSecurityRecovery(question: String?, answerHash: String?) =
        prefs.setPrivateSecurityRecovery(question, answerHash)
    suspend fun updateMusicSort(field: SortField, ascending: Boolean) = prefs.setMusicSort(field, ascending)
    suspend fun updateMusicGridView(enabled: Boolean) = prefs.setMusicGridView(enabled)
    suspend fun updateVideoSort(field: SortField, ascending: Boolean) = prefs.setVideoSort(field, ascending)
    suspend fun saveLastAudioPlayback(uri: String, positionMs: Long, artworkUri: String? = null) =
        prefs.saveLastAudioPlayback(uri, positionMs, artworkUri)
    suspend fun saveLastVideoPlayback(uri: String, title: String, positionMs: Long, isStream: Boolean) =
        prefs.saveLastVideoPlayback(uri, title, positionMs, isStream)
    suspend fun updateManifestUrl(url: String) = prefs.setUpdateManifestUrl(url)
    suspend fun updateAutoCheckUpdates(enabled: Boolean) = prefs.setAutoCheckUpdates(enabled)
    suspend fun updateSnowfallOnRefresh(enabled: Boolean) = prefs.setSnowfallOnRefresh(enabled)
    suspend fun updateDownloaderServerUrl(url: String) = prefs.setDownloaderServerUrl(url)
    suspend fun updateManageMediaPromptShown(shown: Boolean) = prefs.setManageMediaPromptShown(shown)
    suspend fun updateLastNotifiedUpdateKey(key: String?) = prefs.setLastNotifiedUpdateKey(key)
    suspend fun updateNotificationPrompted(prompted: Boolean) = prefs.setUpdateNotificationPrompted(prompted)
    suspend fun updateDynamicIslandEnabled(enabled: Boolean, userInitiated: Boolean = true) =
        prefs.setDynamicIslandEnabled(enabled, userInitiated)
    suspend fun updateDynamicIslandDontAskAgain(dontAsk: Boolean) = prefs.setDynamicIslandDontAskAgain(dontAsk)
    suspend fun updateDynamicIslandSnoozeUntilMs(untilMs: Long) = prefs.setDynamicIslandSnoozeUntilMs(untilMs)
    suspend fun updateDynamicIslandLastNotifMs(atMs: Long) = prefs.setDynamicIslandLastNotifMs(atMs)
    suspend fun resetDynamicIslandPrompts() = prefs.resetDynamicIslandPrompts()
    suspend fun updateDynamicIslandMode(mode: com.example.model.DynamicIslandMode) = prefs.setDynamicIslandMode(mode)
    suspend fun updateDynamicIslandSizePercent(percent: Int) = prefs.setDynamicIslandSizePercent(percent)
    suspend fun updateDynamicIslandTopOffsetDp(offsetDp: Int) = prefs.setDynamicIslandTopOffsetDp(offsetDp)
    suspend fun updateDynamicIslandHideInLandscape(hide: Boolean) = prefs.setDynamicIslandHideInLandscape(hide)
    suspend fun updateDynamicIslandKeepAliveEnabled(enabled: Boolean) = prefs.setDynamicIslandKeepAliveEnabled(enabled)
    suspend fun updateDynamicIslandAboveStatusBar(enabled: Boolean) = prefs.setDynamicIslandAboveStatusBar(enabled)

    companion object {
        private val ATTR_LOGO_REGEX = Regex("""tvg-logo\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE)
        private val ATTR_GROUP_REGEX = Regex("""group-title\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE)
        private val ATTR_TVG_NAME_REGEX = Regex("""tvg-name\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE)

        fun parseM3uContent(raw: String): List<M3uParsedChannel> {
            val results = mutableListOf<M3uParsedChannel>()
            var pendingTitle: String? = null
            var pendingCategory = ""
            var pendingLogo: String? = null
            var pendingUa: String? = null
            var pendingReferer: String? = null

            raw.lineSequence().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@forEach
                when {
                    trimmed.startsWith("#EXTINF", ignoreCase = true) -> {
                        val headerPart = trimmed.substringBeforeLast(',', trimmed)
                        val titlePart = trimmed.substringAfterLast(',', "").trim()
                        val tvgName = ATTR_TVG_NAME_REGEX.find(headerPart)?.groupValues?.getOrNull(1)?.trim()
                        pendingTitle = titlePart.takeIf { it.isNotBlank() } ?: tvgName?.takeIf { it.isNotBlank() }
                        pendingLogo = ATTR_LOGO_REGEX.find(headerPart)?.groupValues?.getOrNull(1)?.trim()
                            ?.takeIf { it.startsWith("http", ignoreCase = true) }
                        val grp = ATTR_GROUP_REGEX.find(headerPart)?.groupValues?.getOrNull(1)?.trim()
                        if (!grp.isNullOrBlank()) {
                            pendingCategory = grp
                        }
                    }

                    trimmed.startsWith("#EXTGRP:", ignoreCase = true) -> {
                        val grp = trimmed.substringAfter(':', "").trim()
                        if (grp.isNotBlank()) {
                            pendingCategory = grp
                        }
                    }

                    trimmed.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                        val opt = trimmed.substringAfter(':', "").trim()
                        val eqIdx = opt.indexOf('=')
                        if (eqIdx > 0) {
                            val k = opt.substring(0, eqIdx).trim().lowercase()
                            val v = opt.substring(eqIdx + 1).trim()
                            if (v.isNotBlank()) {
                                when (k) {
                                    "http-user-agent" -> pendingUa = v
                                    "http-referrer", "http-referer" -> pendingReferer = v
                                }
                            }
                        }
                    }

                    !trimmed.startsWith("#") -> {
                        val cleanUrlLine = trimmed.replace("&amp;", "&")
                        val lower = cleanUrlLine.lowercase()
                        val supported = lower.startsWith("http://") ||
                            lower.startsWith("https://") ||
                            lower.startsWith("rtsp://") ||
                            lower.startsWith("rtsps://") ||
                            lower.startsWith("rtmp://") ||
                            lower.startsWith("rtmps://")
                        if (supported) {
                            val cleanForName = cleanUrlLine.substringBefore('|')
                            val fallbackName = cleanForName.substringAfterLast('/', "")
                                .substringBefore('?')
                                .takeIf { it.isNotBlank() }
                                ?: "Channel ${results.size + 1}"
                            results.add(
                                M3uParsedChannel(
                                    name = pendingTitle ?: fallbackName,
                                    url = cleanUrlLine,
                                    category = pendingCategory,
                                    logoUrl = pendingLogo,
                                    userAgent = pendingUa,
                                    referrer = pendingReferer
                                )
                            )
                        }
                        pendingTitle = null
                        pendingCategory = ""
                        pendingLogo = null
                        pendingUa = null
                        pendingReferer = null
                    }
                }
            }
            return results
        }
    }
}

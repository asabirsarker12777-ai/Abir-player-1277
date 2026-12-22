package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.model.AudioPlaybackState
import com.example.model.AudioTrack
import com.example.model.RepeatModeOption
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AudioControllerManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var positionPollJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private var trackLookup: Map<String, AudioTrack> = emptyMap()
    private var pendingAction: ((MediaController) -> Unit)? = null
    private var pendingDeviceId: Int? = null

    var onTrackFinishedListener: ((finishedUri: String?, finishedTitle: String?) -> Unit)? = null
    var onSaveAudioPositionListener: ((uri: String, title: String, posMs: Long, durationMs: Long) -> Unit)? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncStateFromPlayer()
            if (isPlaying) {
                startPositionPolling()
            } else {
                stopPositionPolling()
                val cur = _state.value
                val track = cur.currentTrack
                if (track != null && !cur.isBackgroundVideo) {
                    onSaveAudioPositionListener?.invoke(track.uri, track.title, cur.positionMs, cur.durationMs)
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val prevTrack = _state.value.currentTrack
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && prevTrack != null) {
                onTrackFinishedListener?.invoke(prevTrack.uri, prevTrack.title)
            }
            syncStateFromPlayer()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                val track = _state.value.currentTrack
                onTrackFinishedListener?.invoke(track?.uri, track?.title)
            }
            syncStateFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncStateFromPlayer()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncStateFromPlayer()
        }

        override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
            syncStateFromPlayer()
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    playbackError = error.localizedMessage ?: "Audio playback failed (${error.errorCodeName})"
                )
            }
            stopPositionPolling()
        }
    }

    fun ensureConnected(onConnected: ((MediaController) -> Unit)? = null) {
        val existing = controller
        if (existing != null && existing.isConnected) {
            onConnected?.invoke(existing)
            return
        }
        if (onConnected != null) {
            pendingAction = onConnected
        }
        if (controllerFuture != null) return

        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val mediaController = future.get()
                controller = mediaController
                mediaController.addListener(playerListener)
                pendingDeviceId?.let { devId ->
                    sendAudioDeviceCommand(mediaController, devId)
                }
                syncStateFromPlayer()
                if (mediaController.isPlaying) {
                    startPositionPolling()
                }
                pendingAction?.invoke(mediaController)
                pendingAction = null
            }.onFailure {
                controllerFuture = null
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun playQueue(
        tracks: List<AudioTrack>,
        startIndex: Int,
        startPositionMs: Long = 0L,
        autoPlay: Boolean = true
    ) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        trackLookup = tracks.associateBy { it.uri }
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = safeIndex,
                currentTrack = tracks[safeIndex],
                positionMs = startPositionMs.coerceAtLeast(0L),
                durationMs = tracks[safeIndex].durationMs,
                isBackgroundVideo = false,
                isBackgroundVideoStream = false,
                playbackError = null
            )
        }

        ensureConnected { player ->
            val mediaItems = tracks.map { track ->
                val extras = Bundle().apply {
                    putString("formatBadge", track.formatBadge)
                    putString("folderName", track.folderName)
                    putBoolean("isBackgroundVideo", false)
                    putBoolean("isStream", false)
                }
                val metadata = MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    .setArtworkUri(track.artworkUri?.let(Uri::parse))
                    .setExtras(extras)
                    .build()

                MediaItem.Builder()
                    .setMediaId(track.uri)
                    .setUri(track.uri)
                    .setMediaMetadata(metadata)
                    .build()
            }
            player.setPlaybackSpeed(1.0f)
            player.setMediaItems(mediaItems, safeIndex, startPositionMs.coerceAtLeast(0L))
            player.prepare()
            if (autoPlay) {
                player.play()
            } else {
                player.pause()
            }
        }
    }

    fun playBackgroundVideo(
        uri: String,
        title: String,
        startPositionMs: Long,
        speed: Float,
        isStream: Boolean
    ) {
        val bgTrack = AudioTrack(
            id = uri.hashCode().toLong(),
            uri = uri,
            title = title,
            artist = if (isStream) "Background Stream" else "Background Video",
            album = "Video Audio",
            albumId = -1L,
            durationMs = 0L,
            mimeType = "video/*",
            sizeBytes = 0L,
            dateAddedSec = System.currentTimeMillis() / 1000L,
            artworkUri = null,
            folderName = if (isStream) "Stream" else "Videos",
            formatBadge = "BG VIDEO"
        )
        trackLookup = mapOf(uri to bgTrack)
        _state.update {
            it.copy(
                queue = listOf(bgTrack),
                currentIndex = 0,
                currentTrack = bgTrack,
                positionMs = startPositionMs.coerceAtLeast(0L),
                isBackgroundVideo = true,
                isBackgroundVideoStream = isStream,
                playbackError = null
            )
        }

        ensureConnected { player ->
            val extras = Bundle().apply {
                putString("formatBadge", "BG VIDEO")
                putString("folderName", bgTrack.folderName)
                putBoolean("isBackgroundVideo", true)
                putBoolean("isStream", isStream)
            }
            val metadata = MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(bgTrack.artist)
                .setAlbumTitle(bgTrack.album)
                .setExtras(extras)
                .build()

            val item = MediaItem.Builder()
                .setMediaId(uri)
                .setUri(uri)
                .setMediaMetadata(metadata)
                .build()

            player.setMediaItems(listOf(item), 0, startPositionMs.coerceAtLeast(0L))
            player.setPlaybackSpeed(speed.coerceIn(0.5f, 2.0f))
            player.prepare()
            player.play()
        }
    }

    fun setPreferredAudioDevice(deviceId: Int?) {
        pendingDeviceId = deviceId
        val player = controller ?: return
        if (player.isConnected) {
            sendAudioDeviceCommand(player, deviceId ?: -1)
        }
    }

    private fun sendAudioDeviceCommand(player: MediaController, deviceId: Int) {
        val args = Bundle().apply { putInt(PlaybackService.EXTRA_DEVICE_ID, deviceId) }
        player.sendCustomCommand(SessionCommand(PlaybackService.ACTION_SET_AUDIO_DEVICE, Bundle.EMPTY), args)
    }

    fun togglePlayPause() {
        ensureConnected { player ->
            if (player.isPlaying) {
                player.pause()
            } else {
                if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) {
                    player.prepare()
                }
                player.play()
            }
        }
    }

    fun pauseIfPlaying() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        }
    }

    fun next() {
        ensureConnected { player ->
            if (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
            } else if (player.mediaItemCount > 0) {
                player.seekTo(0, 0L)
            }
        }
    }

    fun previous() {
        ensureConnected { player ->
            if (player.currentPosition > 3500L) {
                player.seekTo(0L)
            } else if (player.hasPreviousMediaItem()) {
                player.seekToPreviousMediaItem()
            } else if (player.mediaItemCount > 0) {
                player.seekTo(0L)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        ensureConnected { player ->
            val clamped = positionMs.coerceIn(0L, player.duration.coerceAtLeast(0L))
            player.seekTo(clamped)
            _state.update { it.copy(positionMs = clamped) }
        }
    }

    fun toggleShuffle() {
        ensureConnected { player ->
            player.shuffleModeEnabled = !player.shuffleModeEnabled
        }
    }

    fun cycleRepeatMode() {
        ensureConnected { player ->
            player.repeatMode = when (player.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun skipToIndex(index: Int) {
        ensureConnected { player ->
            if (index in 0 until player.mediaItemCount) {
                player.seekTo(index, 0L)
                if (!player.isPlaying) {
                    player.play()
                }
                syncStateFromPlayer()
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _state.update { it.copy(playbackSpeed = clamped) }
        ensureConnected { player ->
            player.setPlaybackSpeed(clamped)
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        ensureConnected { player ->
            val args = Bundle().apply { putBoolean(PlaybackService.EXTRA_EQ_ENABLED, enabled) }
            player.sendCustomCommand(SessionCommand(PlaybackService.ACTION_SET_EQ_ENABLED, Bundle.EMPTY), args)
        }
    }

    fun setEqualizerBandLevel(bandIndex: Int, levelMb: Int) {
        ensureConnected { player ->
            val args = Bundle().apply {
                putInt(PlaybackService.EXTRA_EQ_BAND_INDEX, bandIndex)
                putInt(PlaybackService.EXTRA_EQ_BAND_LEVEL, levelMb)
            }
            player.sendCustomCommand(SessionCommand(PlaybackService.ACTION_SET_EQ_BAND, Bundle.EMPTY), args)
        }
    }

    fun selectEqualizerPreset(presetIndex: Int) {
        ensureConnected { player ->
            val args = Bundle().apply { putInt(PlaybackService.EXTRA_EQ_PRESET_INDEX, presetIndex) }
            player.sendCustomCommand(SessionCommand(PlaybackService.ACTION_SET_EQ_PRESET, Bundle.EMPTY), args)
        }
    }

    fun clearError() {
        _state.update { it.copy(playbackError = null) }
    }

    fun stopAndRelease() {
        stopPositionPolling()
        controller?.let { player ->
            player.stop()
            player.clearMediaItems()
            player.removeListener(playerListener)
        }
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        _state.value = AudioPlaybackState()
    }

    fun disconnectUiOnly() {
        stopPositionPolling()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }

    private fun syncStateFromPlayer() {
        val player = controller ?: return
        val currentItem = player.currentMediaItem
        val currentUri = currentItem?.mediaId ?: currentItem?.localConfiguration?.uri?.toString()
        val extras = currentItem?.mediaMetadata?.extras
        val isBgVideo = extras?.getBoolean("isBackgroundVideo", false) == true
        val isBgStream = extras?.getBoolean("isStream", false) == true

        val resolvedTrack = currentUri?.let { uri ->
            trackLookup[uri] ?: currentItem?.mediaMetadata?.let { meta ->
                AudioTrack(
                    id = uri.hashCode().toLong(),
                    uri = uri,
                    title = meta.title?.toString() ?: "Unknown Track",
                    artist = meta.artist?.toString() ?: "Unknown Artist",
                    album = meta.albumTitle?.toString() ?: "Single",
                    albumId = -1L,
                    durationMs = player.duration.coerceAtLeast(0L),
                    mimeType = if (isBgVideo) "video/*" else "audio/*",
                    sizeBytes = 0L,
                    dateAddedSec = 0L,
                    artworkUri = meta.artworkUri?.toString(),
                    folderName = meta.extras?.getString("folderName") ?: "Music",
                    formatBadge = meta.extras?.getString("formatBadge") ?: "AUDIO"
                )
            }
        }

        val repeat = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }

        val duration = player.duration.takeIf { it > 0 } ?: resolvedTrack?.durationMs ?: 0L

        _state.update { prev ->
            prev.copy(
                currentTrack = resolvedTrack,
                currentIndex = player.currentMediaItemIndex,
                isPlaying = player.isPlaying,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = repeat,
                playbackSpeed = player.playbackParameters.speed,
                isBackgroundVideo = isBgVideo,
                isBackgroundVideoStream = isBgStream
            )
        }
    }

    private fun startPositionPolling() {
        if (positionPollJob?.isActive == true) return
        positionPollJob = scope.launch {
            while (isActive) {
                val player = controller
                if (player != null && player.isPlaying) {
                    _state.update {
                        it.copy(
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                            bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L),
                            durationMs = player.duration.takeIf { d -> d > 0 } ?: it.durationMs
                        )
                    }
                }
                delay(400L)
            }
        }
    }

    private fun stopPositionPolling() {
        positionPollJob?.cancel()
        positionPollJob = null
    }
}

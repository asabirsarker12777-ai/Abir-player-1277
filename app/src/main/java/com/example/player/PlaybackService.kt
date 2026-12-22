package com.example.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.example.data.mediastore.ABIR_AUDIO_ART_SCHEME
import com.example.data.mediastore.loadAudioArtworkBitmap
import com.example.data.network.NetworkHttpClient
import com.example.model.EqualizerBandUi
import com.example.model.EqualizerUiState
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var equalizer: Equalizer? = null
    private var attachedAudioSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var eqEnabledPref: Boolean = false
    private var eqPendingBandLevels: MutableMap<Int, Short> = mutableMapOf()
    private var eqPendingPreset: Int? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val httpDataSourceFactory = NetworkHttpClient.buildOkHttpDataSourceFactory()
        val dataSourceFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)

        val player = ExoPlayer.Builder(this, AbirRenderersFactory(this))
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory, buildAbirExtractorsFactory()))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        exoPlayer = player

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                initEqualizerForSession(audioSessionId)
            }
        })
        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET && player.audioSessionId != 0) {
            initEqualizerForSession(player.audioSessionId)
        }

        val sessionIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    .add(SessionCommand(ACTION_SET_AUDIO_DEVICE, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_EQ_ENABLED, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_EQ_BAND, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_EQ_PRESET, Bundle.EMPTY))
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(sessionCommands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle
            ): ListenableFuture<SessionResult> {
                when (customCommand.customAction) {
                    ACTION_SET_AUDIO_DEVICE -> {
                        val deviceId = args.getInt(EXTRA_DEVICE_ID, -1)
                        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                        val targetInfo = if (deviceId > 0) {
                            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.id == deviceId }
                        } else null
                        exoPlayer?.setPreferredAudioDevice(targetInfo)
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    ACTION_SET_EQ_ENABLED -> {
                        eqEnabledPref = args.getBoolean(EXTRA_EQ_ENABLED, false)
                        runCatching { equalizer?.enabled = eqEnabledPref }
                        publishEqualizerState()
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    ACTION_SET_EQ_BAND -> {
                        val bandIndex = args.getInt(EXTRA_EQ_BAND_INDEX, -1)
                        val levelMb = args.getInt(EXTRA_EQ_BAND_LEVEL, 0).toShort()
                        if (bandIndex >= 0) {
                            eqPendingPreset = null
                            eqPendingBandLevels[bandIndex] = levelMb
                            runCatching {
                                equalizer?.let { eq ->
                                    val clamped = levelMb.coerceIn(eq.bandLevelRange[0], eq.bandLevelRange[1])
                                    eq.setBandLevel(bandIndex.toShort(), clamped)
                                }
                            }
                            publishEqualizerState()
                        }
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    ACTION_SET_EQ_PRESET -> {
                        val presetIdx = args.getInt(EXTRA_EQ_PRESET_INDEX, -1)
                        if (presetIdx >= 0) {
                            eqPendingPreset = presetIdx
                            eqPendingBandLevels.clear()
                            runCatching {
                                equalizer?.let { eq ->
                                    eq.usePreset(presetIdx.toShort())
                                    eq.enabled = true
                                    eqEnabledPref = true
                                }
                            }
                            publishEqualizerState()
                        }
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                }
                return super.onCustomCommand(session, controller, customCommand, args)
            }
        }

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setBitmapLoader(CacheBitmapLoader(AbirMediaBitmapLoader(this)))
            .setCallback(callback)
            .build()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelName(R.string.playback_channel_name)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_notification_play)
        setMediaNotificationProvider(notificationProvider)
    }

    private fun initEqualizerForSession(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        if (audioSessionId == attachedAudioSessionId && equalizer != null) {
            publishEqualizerState()
            return
        }
        runCatching { equalizer?.release() }
        equalizer = null
        attachedAudioSessionId = audioSessionId
        _audioSessionIdFlow.value = audioSessionId

        val created = runCatching {
            Equalizer(0, audioSessionId).apply {
                val preset = eqPendingPreset
                if (preset != null && preset in 0 until numberOfPresets.toInt()) {
                    usePreset(preset.toShort())
                }
                val range = bandLevelRange
                eqPendingBandLevels.forEach { (idx, lvl) ->
                    if (idx in 0 until numberOfBands.toInt()) {
                        setBandLevel(idx.toShort(), lvl.coerceIn(range[0], range[1]))
                    }
                }
                enabled = eqEnabledPref
            }
        }.getOrNull()

        equalizer = created
        publishEqualizerState()
    }

    private fun publishEqualizerState() {
        val eq = equalizer
        if (eq == null) {
            _equalizerState.value = EqualizerUiState(isSupported = false)
            return
        }
        val state = runCatching {
            val numBands = eq.numberOfBands.toInt()
            if (numBands <= 0) {
                EqualizerUiState(isSupported = false)
            } else {
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                val bands = (0 until numBands).map { i ->
                    EqualizerBandUi(
                        bandIndex = i,
                        centerFreqHz = eq.getCenterFreq(i.toShort()) / 1000,
                        levelMb = eq.getBandLevel(i.toShort()).toInt()
                    )
                }
                val presets = (0 until eq.numberOfPresets.toInt()).map { p ->
                    eq.getPresetName(p.toShort())
                }
                val activePreset = eqPendingPreset ?: runCatching { eq.currentPreset.toInt() }.getOrNull()
                    ?.takeIf { it in presets.indices } ?: -1
                EqualizerUiState(
                    isSupported = true,
                    isEnabled = eq.enabled,
                    minLevelMb = minLevel,
                    maxLevelMb = maxLevel,
                    bands = bands,
                    presetNames = presets,
                    currentPreset = activePreset
                )
            }
        }.getOrDefault(EqualizerUiState(isSupported = false))
        _equalizerState.value = state
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        runCatching { equalizer?.release() }
        equalizer = null
        _equalizerState.value = EqualizerUiState(isSupported = false)
        _audioSessionIdFlow.value = 0
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
            exoPlayer = null
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_SET_AUDIO_DEVICE = "com.abir.player.SET_AUDIO_DEVICE"
        const val EXTRA_DEVICE_ID = "device_id"
        const val ACTION_SET_EQ_ENABLED = "com.abir.player.SET_EQ_ENABLED"
        const val EXTRA_EQ_ENABLED = "eq_enabled"
        const val ACTION_SET_EQ_BAND = "com.abir.player.SET_EQ_BAND"
        const val EXTRA_EQ_BAND_INDEX = "eq_band_index"
        const val EXTRA_EQ_BAND_LEVEL = "eq_band_level"
        const val ACTION_SET_EQ_PRESET = "com.abir.player.SET_EQ_PRESET"
        const val EXTRA_EQ_PRESET_INDEX = "eq_preset_index"

        private val _equalizerState = MutableStateFlow(EqualizerUiState())
        val equalizerState: StateFlow<EqualizerUiState> = _equalizerState.asStateFlow()

        private val _audioSessionIdFlow = MutableStateFlow(0)
        val audioSessionIdFlow: StateFlow<Int> = _audioSessionIdFlow.asStateFlow()
    }

    @OptIn(UnstableApi::class)
    private class AbirMediaBitmapLoader(private val context: Context) : BitmapLoader {
        private val delegate = DataSourceBitmapLoader.Builder(context).build()
        private val executor = MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor())

        override fun supportsMimeType(mimeType: String): Boolean = delegate.supportsMimeType(mimeType)

        override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = delegate.decodeBitmap(data)

        override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
            if (uri.scheme == ABIR_AUDIO_ART_SCHEME) {
                return executor.submit<Bitmap> {
                    loadAudioArtworkBitmap(context, uri, maxSize = 512)
                        ?: throw IllegalStateException("No embedded artwork")
                }
            }
            return delegate.loadBitmap(uri)
        }
    }
}

package com.example.player

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.rtmp.RtmpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import com.example.ui.components.glassDropdownMenuStyle
import androidx.media3.exoplayer.hls.DefaultHlsExtractorFactory
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.network.NetworkHttpClient
import com.example.model.ActiveVideoRequest
import com.example.model.MediaTrackOption
import com.example.model.PlaybackEngine
import com.example.model.SleepTimerState
import com.example.model.StreamProtocol
import com.example.model.VideoTechnicalInfo
import com.example.ui.components.AbirIcons
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    request: ActiveVideoRequest,
    defaultSpeed: Float,
    vlcHwAccel: Boolean,
    gestureControlsEnabled: Boolean,
    resumePlaybackEnabled: Boolean,
    backgroundPlayEnabled: Boolean,
    selectedAudioDeviceId: Int?,
    sleepTimerState: SleepTimerState,
    sleepStopEvents: SharedFlow<Unit>,
    onSaveProgress: (uri: String, title: String, isStream: Boolean, posMs: Long, durationMs: Long) -> Unit,
    onStreamStatus: (url: String, name: String, engine: PlaybackEngine, error: String?) -> Unit,
    onSwitchToBackground: (posMs: Long, speed: Float) -> Unit,
    onShareVideo: (uri: String, title: String) -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onSaveStream: (() -> Unit)? = null,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val palette = LocalAbirPalette.current
    val accentLuminance = 0.299f * palette.accent.red + 0.587f * palette.accent.green + 0.114f * palette.accent.blue
    val hudAccent = if (accentLuminance < 0.35f) Color.White else palette.accent

    val initialRtspTcp = remember(request) {
        when (request.preferredEngine) {
            PlaybackEngine.LIBVLC -> true
            PlaybackEngine.EXOPLAYER -> false
            PlaybackEngine.AUTO -> StreamProtocol.detect(request.uri) == StreamProtocol.RTSP
        }
    }

    var forceRtspTcp by remember(request) { mutableStateOf(initialRtspTcp) }
    var autoFallbackAttempted by remember(request) { mutableStateOf(false) }
    var httpFallbackStage by remember(request) { mutableIntStateOf(0) }
    var preferSoftwareAudio by remember(request) { mutableStateOf(false) }
    var subtitleFiles by remember(request) {
        mutableStateOf(
            if (!request.subtitleUri.isNullOrBlank()) {
                listOf(request.subtitleUri to "External Subtitle")
            } else {
                emptyList()
            }
        )
    }
    var subtitlesEnabled by remember { mutableStateOf(true) }
    var playbackSpeed by remember { mutableFloatStateOf(defaultSpeed.coerceIn(0.5f, 2.0f)) }
    var isFullscreenLandscape by remember { mutableStateOf(false) }
    var resizeModeIndex by remember { mutableIntStateOf(0) }
    var showControls by remember { mutableStateOf(true) }
    var showSpeedMenu by remember { mutableStateOf(false) }

    var showAudioTrackDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var videoInfoToShow by remember { mutableStateOf<VideoTechnicalInfo?>(null) }

    var audioTracks by remember { mutableStateOf<List<MediaTrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<MediaTrackOption>>(emptyList()) }
    var videoQualities by remember { mutableStateOf<List<MediaTrackOption>>(emptyList()) }
    var isAutoQuality by remember { mutableStateOf(true) }

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosMs by remember(request) {
        mutableLongStateOf(
            if (!resumePlaybackEnabled && !request.isNetworkStream) 0L
            else request.startPositionMs
        )
    }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember(request) { mutableStateOf(false) }
    var scrubValue by remember(request) { mutableFloatStateOf(0f) }
    var pendingSeekTargetMs by remember(request) { mutableLongStateOf(-1L) }
    var pendingSeekStartedAtMs by remember(request) { mutableLongStateOf(0L) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var hudIndicator by remember { mutableStateOf<Pair<String, Float>?>(null) }
    var seekFlashLabel by remember { mutableStateOf<String?>(null) }
    var horizontalSeekPreview by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var isLongPress2x by remember { mutableStateOf(false) }
    var zoomScale by remember(request) { mutableFloatStateOf(1f) }
    var panOffset by remember(request) { mutableStateOf(Offset.Zero) }
    var zoomHudLabel by remember { mutableStateOf<String?>(null) }
    var isSystemPickerOpen by remember { mutableStateOf(false) }
    var handoffTriggered by remember(request) { mutableStateOf(false) }
    var isTouchLocked by remember(request) { mutableStateOf(false) }
    var showUnlockPill by remember(request) { mutableStateOf(false) }

    var currentBrightness by remember {
        val initial = activity?.window?.attributes?.screenBrightness?.takeIf { it in 0.05f..1f } ?: 0.5f
        mutableFloatStateOf(initial)
    }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var currentVolumeRatio by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) / maxVolume.toFloat())
    }

    var exoPlayerRef by remember { mutableStateOf<ExoPlayer?>(null) }
    var playerViewHost by remember { mutableStateOf<PlayerView?>(null) }
    var isTopBandBright by remember(request) { mutableStateOf(false) }
    var isBottomBandBright by remember(request) { mutableStateOf(false) }
    val latestDurationMs by rememberUpdatedState(durationMs)
    val latestCurrentPosMs by rememberUpdatedState(currentPosMs)
    val latestExoPlayer by rememberUpdatedState(exoPlayerRef)
    val latestGestureEnabled by rememberUpdatedState(gestureControlsEnabled)
    val effectiveSpeed = if (isLongPress2x) 2.0f else playbackSpeed

    fun refreshTracks(player: ExoPlayer?, tracksOverride: Tracks? = null) {
        val p = player ?: return
        val tracks = tracksOverride ?: p.currentTracks
        audioTracks = extractTrackOptions(tracks, C.TRACK_TYPE_AUDIO)
        subtitleTracks = extractTrackOptions(tracks, C.TRACK_TYPE_TEXT)
        videoQualities = extractTrackOptions(tracks, C.TRACK_TYPE_VIDEO)
        isAutoQuality = p.trackSelectionParameters.overrides.none { (_, ov) -> ov.type == C.TRACK_TYPE_VIDEO }
    }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        isSystemPickerOpen = false
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = resolveSubtitleDisplayName(context, uri, subtitleFiles.size + 1)
            val uriStr = uri.toString()
            if (subtitleFiles.none { it.first == uriStr }) {
                subtitleFiles = subtitleFiles + (uriStr to displayName)
            }
            subtitlesEnabled = true
        }
    }

    DisposableEffect(activity) {
        val window = activity?.window
        val previousBackground = window?.decorView?.background
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val prevLightStatus = controller?.isAppearanceLightStatusBars
        val prevLightNav = controller?.isAppearanceLightNavigationBars
        if (window != null) {
            window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.BLACK))
            controller?.isAppearanceLightStatusBars = false
            controller?.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (window != null) {
                window.setBackgroundDrawable(previousBackground)
                if (prevLightStatus != null) {
                    controller?.isAppearanceLightStatusBars = prevLightStatus
                }
                if (prevLightNav != null) {
                    controller?.isAppearanceLightNavigationBars = prevLightNav
                }
            }
        }
    }

    DisposableEffect(activity, isFullscreenLandscape) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
            controller.hide(WindowInsetsCompat.Type.systemBars())
            activity.requestedOrientation = if (isFullscreenLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose {
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
                val lp = window.attributes
                lp.screenBrightness = -1f
                window.attributes = lp
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val keepScreenOn = isPlaying && errorMessage == null
    DisposableEffect(activity, keepScreenOn) {
        val window = activity?.window
        if (window != null) {
            if (keepScreenOn) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    fun exitPlayer() {
        handoffTriggered = true
        onSaveProgress(request.uri, request.title, request.isNetworkStream, currentPosMs, durationMs)
        onClose()
    }

    fun triggerBackgroundHandoff() {
        if (handoffTriggered) return
        handoffTriggered = true
        val pos = exoPlayerRef?.currentPosition?.coerceAtLeast(0L) ?: currentPosMs
        onSaveProgress(request.uri, request.title, request.isNetworkStream, pos, durationMs)
        onSwitchToBackground(pos, playbackSpeed)
    }

    BackHandler {
        when {
            isTouchLocked -> {
                showUnlockPill = true
            }
            isFullscreenLandscape -> {
                isFullscreenLandscape = false
            }
            else -> {
                exitPlayer()
            }
        }
    }

    LaunchedEffect(sleepStopEvents) {
        sleepStopEvents.collect {
            exoPlayerRef?.pause()
        }
    }

    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            delay(3800L)
            showControls = false
        }
    }

    // Sample top & bottom video band luminance every 1.5s while controls are visible
    LaunchedEffect(showControls, isTouchLocked, errorMessage, playerViewHost) {
        if (!showControls || isTouchLocked || errorMessage != null) return@LaunchedEffect
        val pv = playerViewHost ?: return@LaunchedEffect
        while (true) {
            val sampled = sampleVideoBandLuminance(pv)
            if (sampled != null) {
                val (topLum, bottomLum) = sampled
                isTopBandBright = updateBrightBandState(isTopBandBright, topLum)
                isBottomBandBright = updateBrightBandState(isBottomBandBright, bottomLum)
            }
            delay(VIDEO_LUMINANCE_SAMPLE_INTERVAL_MS)
        }
    }

    LaunchedEffect(isTouchLocked, showUnlockPill) {
        if (isTouchLocked && showUnlockPill) {
            delay(2800L)
            showUnlockPill = false
        }
    }

    LaunchedEffect(hudIndicator) {
        if (hudIndicator != null) {
            delay(1100L)
            hudIndicator = null
        }
    }
    LaunchedEffect(seekFlashLabel) {
        if (seekFlashLabel != null) {
            delay(750L)
            seekFlashLabel = null
        }
    }
    LaunchedEffect(zoomHudLabel) {
        if (zoomHudLabel != null) {
            delay(1100L)
            zoomHudLabel = null
        }
    }

    LaunchedEffect(exoPlayerRef, isPlaying, showControls, lifecycleOwner) {
        var elapsedSinceSaveMs = 0L
        while (true) {
            val pollDelayMs = if (isPlaying && showControls) 100L else 500L
            val isForeground = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            if (isForeground) {
                exoPlayerRef?.let { p ->
                    val d = p.duration
                    if (d > 0) durationMs = d
                    isPlaying = p.isPlaying
                    if (!isScrubbing) {
                        val reportedPos = p.currentPosition.coerceAtLeast(0L)
                        if (pendingSeekTargetMs >= 0L) {
                            val withinTolerance = abs(reportedPos - pendingSeekTargetMs) <= 1000L
                            val timedOut = SystemClock.elapsedRealtime() - pendingSeekStartedAtMs >= 500L
                            if (withinTolerance || timedOut) {
                                pendingSeekTargetMs = -1L
                                currentPosMs = reportedPos
                            }
                        } else {
                            currentPosMs = reportedPos
                        }
                    }
                }
                elapsedSinceSaveMs += pollDelayMs
                if (elapsedSinceSaveMs >= 4000L && currentPosMs > 0L) {
                    elapsedSinceSaveMs = 0L
                    onSaveProgress(request.uri, request.title, request.isNetworkStream, currentPosMs, durationMs)
                }
            }
            delay(pollDelayMs)
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayerRef, backgroundPlayEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                val changingConfig = activity?.isChangingConfigurations == true
                if (!changingConfig && !isSystemPickerOpen && !handoffTriggered) {
                    if (backgroundPlayEnabled && errorMessage == null && isPlaying) {
                        triggerBackgroundHandoff()
                    } else {
                        exoPlayerRef?.pause()
                        onSaveProgress(
                            request.uri,
                            request.title,
                            request.isNetworkStream,
                            currentPosMs,
                            durationMs
                        )
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun seekBy(deltaMs: Long) {
        exoPlayerRef?.let { p ->
            val max = p.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
            val target = (p.currentPosition + deltaMs).coerceIn(0L, max)
            p.seekTo(target)
            currentPosMs = target
        }
        seekFlashLabel = if (deltaMs > 0) "+10s" else "-10s"
    }

    fun seekTo(targetMs: Long) {
        exoPlayerRef?.seekTo(targetMs)
        currentPosMs = targetMs
    }

    fun togglePlayPause() {
        exoPlayerRef?.let { p ->
            if (p.isPlaying) {
                p.pause()
            } else {
                if (p.playbackState == Player.STATE_ENDED) p.seekTo(0L)
                p.play()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                }
        ) {
            ExoVideoSurface(
                request = request,
                subtitleFiles = subtitleFiles,
                subtitlesEnabled = subtitlesEnabled,
                playbackSpeed = effectiveSpeed,
                resizeModeIndex = resizeModeIndex,
                forceRtspTcp = forceRtspTcp,
                httpFallbackStage = httpFallbackStage,
                preferSoftwareAudio = preferSoftwareAudio,
                selectedAudioDeviceId = selectedAudioDeviceId,
                startPositionMs = currentPosMs,
                keepScreenOn = keepScreenOn,
                onPlayerViewReady = { playerViewHost = it },
                onPlayerReady = { player ->
                    exoPlayerRef = player
                    isPlaying = player.isPlaying
                    refreshTracks(player)
                },
                onIsPlayingChanged = { playing ->
                    isPlaying = playing
                },
                onTracksChanged = { player, tracks ->
                    exoPlayerRef = player
                    refreshTracks(player, tracks)
                },
                onBufferingChanged = { isBuffering = it },
                onError = { msg, canHttpRetry ->
                    val protocol = StreamProtocol.detect(request.uri)
                    when {
                        protocol == StreamProtocol.MMS -> {
                            errorMessage = "MMS live streams aren't supported on this device."
                            onStreamStatus(request.uri, request.title, PlaybackEngine.EXOPLAYER, errorMessage)
                        }
                        protocol == StreamProtocol.RTSP && !autoFallbackAttempted -> {
                            autoFallbackAttempted = true
                            isBuffering = true
                            errorMessage = null
                            forceRtspTcp = !forceRtspTcp
                        }
                        request.isNetworkStream && protocol != StreamProtocol.RTSP && protocol != StreamProtocol.RTMP &&
                            canHttpRetry && httpFallbackStage < 2 -> {
                            httpFallbackStage += 1
                            isBuffering = true
                            errorMessage = null
                        }
                        else -> {
                            errorMessage = msg
                            if (request.isNetworkStream) {
                                val usedEngine = if (forceRtspTcp) PlaybackEngine.LIBVLC else PlaybackEngine.EXOPLAYER
                                onStreamStatus(request.uri, request.title, usedEngine, msg)
                            }
                        }
                    }
                },
                onPlayingFirstFrame = { player ->
                    exoPlayerRef = player
                    errorMessage = null
                    refreshTracks(player)
                    if (request.isNetworkStream) {
                        val usedEngine = if (forceRtspTcp) PlaybackEngine.LIBVLC else PlaybackEngine.EXOPLAYER
                        onStreamStatus(request.uri, request.title, usedEngine, null)
                    }
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isTouchLocked) {
                    if (isTouchLocked) return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount >= 2) {
                                isLongPress2x = false
                                horizontalSeekPreview = null
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                if (zoomChange != 1f || panChange != Offset.Zero) {
                                    val nextScale = (zoomScale * zoomChange).coerceIn(1f, 4f)
                                    zoomScale = if (nextScale <= 1.02f) 1f else nextScale
                                    if (zoomScale <= 1.02f) {
                                        panOffset = Offset.Zero
                                    } else {
                                        val maxX = size.width * (zoomScale - 1f) / 2f
                                        val maxY = size.height * (zoomScale - 1f) / 2f
                                        panOffset = Offset(
                                            x = (panOffset.x + panChange.x).coerceIn(-maxX, maxX),
                                            y = (panOffset.y + panChange.y).coerceIn(-maxY, maxY)
                                        )
                                    }
                                    val displayZoom = (zoomScale * 10f).roundToInt() / 10f
                                    zoomHudLabel = "${displayZoom}x"
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .pointerInput(isTouchLocked) {
                    if (isTouchLocked) return@pointerInput
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalDx = 0f
                        var totalDy = 0f
                        var dragMode = 0 // 0 = undecided, 1 = horizontal seek, 2 = vertical brightness/vol
                        var initializedHorizontal = false
                        var startPosMs = latestExoPlayer?.currentPosition?.coerceAtLeast(0L) ?: latestCurrentPosMs
                        var lastTargetMs = startPosMs

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) {
                                if (dragMode == 1) {
                                    seekTo(lastTargetMs)
                                    horizontalSeekPreview = null
                                }
                                break
                            }
                            if (pressed.size >= 2 || event.changes.any { it.isConsumed }) {
                                if (dragMode == 1) {
                                    horizontalSeekPreview = null
                                }
                                break
                            }
                            val change = pressed.firstOrNull { it.id == down.id } ?: pressed.first()
                            val delta = change.positionChange()
                            if (delta == Offset.Zero) continue

                            if (dragMode == 0) {
                                if (isLongPress2x) break
                                totalDx += delta.x
                                totalDy += delta.y
                                if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                                    isLongPress2x = false
                                    if (abs(totalDx) > abs(totalDy)) {
                                        dragMode = 1
                                        startPosMs = latestExoPlayer?.currentPosition?.coerceAtLeast(0L) ?: latestCurrentPosMs
                                        lastTargetMs = startPosMs
                                    } else if (latestGestureEnabled) {
                                        dragMode = 2
                                    } else {
                                        break
                                    }
                                }
                            }

                            if (dragMode == 1) {
                                if (initializedHorizontal) {
                                    totalDx += delta.x
                                }
                                initializedHorizontal = true
                                val dur = latestDurationMs
                                val spanMs = if (dur > 0L) dur.coerceIn(minOf(dur, 15_000L), 120_000L) else 90_000L
                                val deltaMs = ((totalDx / size.width.coerceAtLeast(1).toFloat()) * spanMs).toLong()
                                val maxPos = if (dur > 0L) dur else Long.MAX_VALUE
                                lastTargetMs = (startPosMs + deltaMs).coerceIn(0L, maxPos)
                                horizontalSeekPreview = lastTargetMs to (lastTargetMs - startPosMs)
                                change.consume()
                            } else if (dragMode == 2) {
                                val deltaRatio = -delta.y / (size.height.toFloat().coerceAtLeast(300f)) * 1.4f
                                if (down.position.x < size.width / 2f) {
                                    val next = (currentBrightness + deltaRatio).coerceIn(0.05f, 1.0f)
                                    currentBrightness = next
                                    activity?.window?.let { w ->
                                        val lp = w.attributes
                                        lp.screenBrightness = next
                                        w.attributes = lp
                                    }
                                    hudIndicator = "Brightness" to next
                                } else {
                                    val next = (currentVolumeRatio + deltaRatio).coerceIn(0f, 1f)
                                    currentVolumeRatio = next
                                    val targetVol = (next * maxVolume).roundToInt().coerceIn(0, maxVolume)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                    hudIndicator = "Volume" to next
                                }
                                change.consume()
                            }
                        }
                    }
                }
                .pointerInput(isTouchLocked) {
                    detectTapGestures(
                        onTap = {
                            if (isTouchLocked) {
                                showUnlockPill = !showUnlockPill
                            } else {
                                showControls = !showControls
                            }
                        },
                        onDoubleTap = { offset ->
                            if (isTouchLocked) return@detectTapGestures
                            if (offset.x < size.width / 2f) {
                                seekBy(-10_000L)
                            } else {
                                seekBy(10_000L)
                            }
                        },
                        onLongPress = {
                            if (!isTouchLocked && horizontalSeekPreview == null && hudIndicator == null) {
                                isLongPress2x = true
                            }
                        },
                        onPress = {
                            try {
                                awaitRelease()
                            } finally {
                                isLongPress2x = false
                            }
                        }
                    )
                }
        )

        if (isBuffering && errorMessage == null) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp),
                color = hudAccent,
                strokeWidth = 3.dp
            )
        }

        AnimatedVisibility(
            visible = horizontalSeekPreview != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            horizontalSeekPreview?.let { (targetMs, deltaMs) ->
                val sign = if (deltaMs >= 0L) "+" else "-"
                val deltaSec = abs(deltaMs) / 1000L
                VideoGlassSurface(
                    shape = VideoGlassDefaults.CapsuleShape,
                    elevated = true
                ) {
                    Text(
                        text = "${formatDuration(targetMs)} ($sign${deltaSec}s)",
                        style = VideoGlassDefaults.hudTextStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = seekFlashLabel != null && horizontalSeekPreview == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            VideoGlassSurface(
                shape = VideoGlassDefaults.CapsuleShape,
                elevated = true
            ) {
                Text(
                    text = seekFlashLabel.orEmpty(),
                    style = VideoGlassDefaults.hudTextStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = isLongPress2x,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 64.dp)
        ) {
            VideoGlassSurface(
                shape = VideoGlassDefaults.CapsuleShape,
                borderTint = hudAccent,
                elevated = true
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = AbirIcons.Speed,
                        contentDescription = "2x Speed",
                        tint = hudAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "2.0x >>",
                        style = VideoGlassDefaults.hudTextStyle(MaterialTheme.typography.labelLarge),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = zoomHudLabel != null && !isLongPress2x,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 64.dp)
        ) {
            VideoGlassSurface(
                shape = VideoGlassDefaults.CapsuleShape,
                elevated = true
            ) {
                Text(
                    text = "Zoom ${zoomHudLabel.orEmpty()}",
                    style = VideoGlassDefaults.hudTextStyle(MaterialTheme.typography.labelLarge),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = hudIndicator != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 72.dp)
        ) {
            hudIndicator?.let { (label, value) ->
                VideoGlassSurface(
                    shape = VideoGlassDefaults.CapsuleShape,
                    elevated = true
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (label == "Brightness") AbirIcons.BrightnessHigh else AbirIcons.VolumeUp,
                            contentDescription = label,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        LinearProgressIndicator(
                            progress = { value },
                            modifier = Modifier
                                .width(110.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = hudAccent,
                            trackColor = Color.White.copy(alpha = 0.24f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${(value * 100).roundToInt()}%",
                            style = VideoGlassDefaults.hudTextStyle(MaterialTheme.typography.labelMedium),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                VideoGlassSurface(
                    shape = VideoGlassDefaults.SheetShape,
                    dense = true,
                    tintAlpha = VideoGlassDefaults.SHEET_TINT_ALPHA,
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = AbirIcons.ErrorOutline,
                            contentDescription = "Playback error",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Playback Error",
                            style = VideoGlassDefaults.hudTextStyle(MaterialTheme.typography.titleLarge),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMessage.orEmpty(),
                            style = VideoGlassDefaults.hudTextStyle(MaterialTheme.typography.bodyMedium),
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = {
                                    errorMessage = null
                                    isBuffering = true
                                    if (StreamProtocol.detect(request.uri) == StreamProtocol.RTSP) {
                                        forceRtspTcp = !forceRtspTcp
                                    } else {
                                        httpFallbackStage = (httpFallbackStage + 1) % 3
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                )
                            ) {
                                Text(
                                    text = if (StreamProtocol.detect(request.uri) == StreamProtocol.RTSP) {
                                        if (forceRtspTcp) "Retry UDP" else "Retry TCP"
                                    } else {
                                        "Retry"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(onClick = { exitPlayer() }) {
                                Text(
                                    text = "Close",
                                    style = VideoGlassDefaults.hudTextStyle(MaterialTheme.typography.labelLarge),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isTouchLocked && showUnlockPill && errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 28.dp)
        ) {
            VideoGlassSurface(
                onClick = {
                    isTouchLocked = false
                    showUnlockPill = false
                    showControls = true
                },
                shape = VideoGlassDefaults.CapsuleShape,
                borderTint = hudAccent,
                elevated = true,
                modifier = Modifier.testTag("video_player_touch_unlock_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = AbirIcons.LockOpen,
                        contentDescription = "Unlock Screen",
                        tint = hudAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Touch Locked • Tap to Unlock",
                        style = VideoGlassDefaults.hudTextStyle(MaterialTheme.typography.labelLarge),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showControls && !isTouchLocked && errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.22f),
                            0.24f to Color.Transparent,
                            0.74f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.22f)
                        )
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                VideoGlassSurface(
                    shape = VideoGlassDefaults.CapsuleShape,
                    elevated = true,
                    brightBackdrop = isTopBandBright,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { exitPlayer() },
                            modifier = Modifier.testTag("video_back_button")
                        ) {
                            HudIcon(
                                imageVector = AbirIcons.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                                highContrast = isTopBandBright
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = request.title,
                                style = VideoGlassDefaults.hudTextStyle(
                                    MaterialTheme.typography.titleMedium,
                                    highContrast = isTopBandBright
                                ),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (StreamProtocol.detect(request.uri) == StreamProtocol.RTSP) {
                                        if (forceRtspTcp) "RTSP TCP" else "RTSP UDP"
                                    } else {
                                        "Media3"
                                    },
                                    style = VideoGlassDefaults.hudTextStyle(
                                        MaterialTheme.typography.labelSmall,
                                        highContrast = isTopBandBright
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                if (sleepTimerState.isActive) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (sleepTimerState.stopAtEndOfTrack) "End of Track"
                                        else formatDuration(sleepTimerState.remainingMs),
                                        style = VideoGlassDefaults.hudTextStyle(
                                            MaterialTheme.typography.labelSmall,
                                            highContrast = isTopBandBright
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = hudAccent
                                    )
                                }
                            }
                        }

                        if (StreamProtocol.detect(request.uri) == StreamProtocol.RTSP) {
                            VideoGlassSurface(
                                onClick = {
                                    isBuffering = true
                                    forceRtspTcp = !forceRtspTcp
                                },
                                shape = VideoGlassDefaults.CapsuleShape,
                                borderTint = hudAccent,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = if (forceRtspTcp) "TCP" else "UDP",
                                    style = VideoGlassDefaults.hudTextStyle(
                                        MaterialTheme.typography.labelMedium,
                                        highContrast = isTopBandBright
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        IconButton(
                            onClick = {
                                isTouchLocked = true
                                showControls = false
                                showUnlockPill = true
                            },
                            modifier = Modifier.testTag("video_player_touch_lock_button")
                        ) {
                            HudIcon(
                                imageVector = AbirIcons.TouchLock,
                                contentDescription = "Touch Lock",
                                tint = Color.White,
                                highContrast = isTopBandBright
                            )
                        }

                        IconButton(
                            onClick = { triggerBackgroundHandoff() },
                            modifier = Modifier.testTag("video_bg_play_button")
                        ) {
                            HudIcon(
                                imageVector = AbirIcons.Headphones,
                                contentDescription = "Background Play",
                                tint = Color.White,
                                highContrast = isTopBandBright
                            )
                        }

                        if (request.isNetworkStream && onSaveStream != null) {
                            IconButton(
                                onClick = onSaveStream,
                                modifier = Modifier.testTag("video_save_stream_button")
                            ) {
                                HudIcon(
                                    imageVector = AbirIcons.BookmarkAdd,
                                    contentDescription = "Save stream",
                                    tint = Color.White,
                                    highContrast = isTopBandBright
                                )
                            }
                        }

                        IconButton(
                            onClick = { onShareVideo(request.uri, request.title) },
                            modifier = Modifier.testTag("video_share_button")
                        ) {
                            HudIcon(
                                imageVector = AbirIcons.Share,
                                contentDescription = "Share Video",
                                tint = Color.White,
                                highContrast = isTopBandBright
                            )
                        }

                        IconButton(
                            onClick = {
                                val vFmt = runCatching { exoPlayerRef?.videoFormat }.getOrNull()
                                val aFmt = runCatching { exoPlayerRef?.audioFormat }.getOrNull()
                                val capturedDuration = durationMs
                                scope.launch {
                                    val techInfo = withContext(Dispatchers.IO) {
                                        buildVideoTechnicalInfo(context, vFmt, aFmt, request, capturedDuration)
                                    }
                                    videoInfoToShow = techInfo
                                }
                            },
                            modifier = Modifier.testTag("video_info_button")
                        ) {
                            HudIcon(
                                imageVector = AbirIcons.Info,
                                contentDescription = "Video Information",
                                tint = Color.White,
                                highContrast = isTopBandBright
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { seekBy(-10_000L) },
                        modifier = Modifier
                            .size(56.dp)
                            .videoGlass(shape = CircleShape, elevated = true)
                            .testTag("video_rewind_10")
                    ) {
                        Icon(
                            imageVector = AbirIcons.Replay10,
                            contentDescription = "Rewind 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    IconButton(
                        onClick = { togglePlayPause() },
                        modifier = Modifier
                            .size(72.dp)
                            .videoGlass(
                                shape = CircleShape,
                                fillTopAlpha = VideoGlassDefaults.TRANSPORT_PRIMARY_FILL_TOP_ALPHA,
                                fillBottomAlpha = VideoGlassDefaults.TRANSPORT_PRIMARY_FILL_BOTTOM_ALPHA,
                                elevated = true
                            )
                            .testTag("video_play_pause")
                    ) {
                        com.example.ui.components.MorphingPlayPauseIcon(
                            isPlaying = isPlaying,
                            tint = Color.White,
                            size = 38.dp
                        )
                    }

                    IconButton(
                        onClick = { seekBy(10_000L) },
                        modifier = Modifier
                            .size(56.dp)
                            .videoGlass(shape = CircleShape, elevated = true)
                            .testTag("video_forward_10")
                    ) {
                        Icon(
                            imageVector = AbirIcons.Forward10,
                            contentDescription = "Forward 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                VideoGlassSurface(
                    shape = VideoGlassDefaults.PanelShape,
                    elevated = true,
                    brightBackdrop = isBottomBandBright,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        VideoTimelineRow(
                            durationMs = durationMs,
                            currentPosMs = currentPosMs,
                            isScrubbing = isScrubbing,
                            scrubValue = scrubValue,
                            hudAccent = hudAccent,
                            highContrast = isBottomBandBright,
                            onScrubChange = { next ->
                                isScrubbing = true
                                scrubValue = next
                            },
                            onScrubFinished = { target ->
                                seekTo(target)
                                pendingSeekTargetMs = target
                                pendingSeekStartedAtMs = SystemClock.elapsedRealtime()
                                isScrubbing = false
                            }
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                VideoGlassSurface(
                                    onClick = { showSpeedMenu = true },
                                    shape = VideoGlassDefaults.CapsuleShape,
                                    fillTopAlpha = 0.18f,
                                    fillBottomAlpha = 0.06f,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        HudIcon(
                                            imageVector = AbirIcons.Speed,
                                            contentDescription = "Playback Speed",
                                            tint = Color.White,
                                            highContrast = isBottomBandBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${playbackSpeed}x",
                                            style = VideoGlassDefaults.hudTextStyle(
                                                MaterialTheme.typography.labelMedium,
                                                highContrast = isBottomBandBright
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showSpeedMenu,
                                    onDismissRequest = { showSpeedMenu = false },
                                    shape = RoundedCornerShape(20.dp),
                                    containerColor = Color.Transparent,
                                    tonalElevation = 0.dp,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.glassDropdownMenuStyle(
                                        isDark = true,
                                        accentColor = hudAccent,
                                        cornerRadius = 20.dp
                                    )
                                ) {
                                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                                        val isSelected = speed == playbackSpeed
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "${speed}x",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) hudAccent else Color.White
                                                )
                                            },
                                            onClick = {
                                                playbackSpeed = speed
                                                showSpeedMenu = false
                                            },
                                            modifier = Modifier
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (isSelected) hudAccent.copy(alpha = 0.18f)
                                                    else Color.White.copy(alpha = 0.08f)
                                                )
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    refreshTracks(exoPlayerRef)
                                    showAudioTrackDialog = true
                                },
                                modifier = Modifier.testTag("video_audio_tracks_button")
                            ) {
                                HudIcon(
                                    imageVector = AbirIcons.Audiotrack,
                                    contentDescription = "Audio Track",
                                    tint = if (audioTracks.size > 1) hudAccent else Color.White,
                                    highContrast = isBottomBandBright
                                )
                            }

                            IconButton(
                                onClick = {
                                    refreshTracks(exoPlayerRef)
                                    showSubtitleDialog = true
                                },
                                modifier = Modifier.testTag("video_subtitles_button")
                            ) {
                                HudIcon(
                                    imageVector = if (subtitlesEnabled) AbirIcons.Subtitles else AbirIcons.ClosedCaptionDisabled,
                                    contentDescription = "Subtitles",
                                    tint = if (subtitlesEnabled && (subtitleTracks.isNotEmpty() || subtitleFiles.isNotEmpty())) {
                                        hudAccent
                                    } else {
                                        Color.White
                                    },
                                    highContrast = isBottomBandBright
                                )
                            }

                            IconButton(
                                onClick = {
                                    refreshTracks(exoPlayerRef)
                                    showQualityDialog = true
                                },
                                modifier = Modifier.testTag("video_quality_button")
                            ) {
                                HudIcon(
                                    imageVector = AbirIcons.Tune,
                                    contentDescription = "Stream Quality",
                                    tint = if (!isAutoQuality) hudAccent else Color.White,
                                    highContrast = isBottomBandBright
                                )
                            }

                            IconButton(
                                onClick = onOpenAudioOutput,
                                modifier = Modifier.testTag("video_audio_output_button")
                            ) {
                                HudIcon(
                                    imageVector = AbirIcons.Speaker,
                                    contentDescription = "Audio Output",
                                    tint = if (selectedAudioDeviceId != null) hudAccent else Color.White,
                                    highContrast = isBottomBandBright
                                )
                            }

                            IconButton(
                                onClick = onOpenSleepTimer,
                                modifier = Modifier.testTag("video_sleep_timer_button")
                            ) {
                                HudIcon(
                                    imageVector = AbirIcons.Timer,
                                    contentDescription = "Sleep Timer",
                                    tint = if (sleepTimerState.isActive) hudAccent else Color.White,
                                    highContrast = isBottomBandBright
                                )
                            }

                            IconButton(
                                onClick = { resizeModeIndex = (resizeModeIndex + 1) % 3 }
                            ) {
                                HudIcon(
                                    imageVector = AbirIcons.AspectRatio,
                                    contentDescription = "Cycle Aspect Ratio",
                                    tint = Color.White,
                                    highContrast = isBottomBandBright
                                )
                            }

                            if (zoomScale > 1.05f) {
                                VideoGlassSurface(
                                    onClick = {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                        zoomHudLabel = "1.0x"
                                    },
                                    shape = VideoGlassDefaults.CapsuleShape,
                                    fillTopAlpha = 0.24f,
                                    fillBottomAlpha = 0.08f,
                                    borderTint = hudAccent,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = "${(zoomScale * 10f).roundToInt() / 10f}x Reset",
                                        style = VideoGlassDefaults.hudTextStyle(
                                            MaterialTheme.typography.labelSmall,
                                            highContrast = isBottomBandBright
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { isFullscreenLandscape = !isFullscreenLandscape },
                                modifier = Modifier.testTag("video_fullscreen_toggle")
                            ) {
                                HudIcon(
                                    imageVector = if (isFullscreenLandscape) AbirIcons.FullscreenExit else AbirIcons.Fullscreen,
                                    contentDescription = "Toggle Fullscreen",
                                    tint = Color.White,
                                    highContrast = isBottomBandBright
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAudioTrackDialog) {
        AudioTrackSelectorDialog(
            tracks = audioTracks,
            preferSoftwareAudio = preferSoftwareAudio,
            onToggleSoftwareAudio = { enabled ->
                currentPosMs = exoPlayerRef?.currentPosition?.coerceAtLeast(0L) ?: currentPosMs
                preferSoftwareAudio = enabled
            },
            onSelect = { opt ->
                audioTracks = audioTracks.map {
                    it.copy(isSelected = it.groupIndex == opt.groupIndex && it.trackIndex == opt.trackIndex)
                }
                exoPlayerRef?.let { p ->
                    applyTrackSelection(p, C.TRACK_TYPE_AUDIO, opt)
                    refreshTracks(p)
                }
            },
            onDismiss = { showAudioTrackDialog = false }
        )
    }

    if (showSubtitleDialog) {
        SubtitleSelectorDialog(
            tracks = subtitleTracks,
            subtitlesEnabled = subtitlesEnabled,
            externalCount = subtitleFiles.size,
            onSelectTrack = { opt ->
                if (opt == null) {
                    subtitlesEnabled = false
                    exoPlayerRef?.let { p ->
                        applyTrackSelection(p, C.TRACK_TYPE_TEXT, null)
                        refreshTracks(p)
                    }
                } else {
                    subtitlesEnabled = true
                    subtitleTracks = subtitleTracks.map {
                        it.copy(isSelected = it.groupIndex == opt.groupIndex && it.trackIndex == opt.trackIndex)
                    }
                    exoPlayerRef?.let { p ->
                        applyTrackSelection(p, C.TRACK_TYPE_TEXT, opt)
                        refreshTracks(p)
                    }
                }
            },
            onAddExternalSubtitle = {
                isSystemPickerOpen = true
                subtitlePicker.launch(arrayOf("application/x-subrip", "text/vtt", "text/plain", "*/*"))
            },
            onDismiss = { showSubtitleDialog = false }
        )
    }

    if (showQualityDialog) {
        StreamQualityDialog(
            qualities = videoQualities,
            isAuto = isAutoQuality,
            onSelectQuality = { opt ->
                isAutoQuality = opt == null
                if (opt != null) {
                    videoQualities = videoQualities.map {
                        it.copy(isSelected = it.groupIndex == opt.groupIndex && it.trackIndex == opt.trackIndex)
                    }
                }
                exoPlayerRef?.let { p ->
                    applyTrackSelection(p, C.TRACK_TYPE_VIDEO, opt)
                    refreshTracks(p)
                }
            },
            onDismiss = { showQualityDialog = false }
        )
    }

    videoInfoToShow?.let { info ->
        VideoInfoDialog(
            info = info,
            onDismiss = { videoInfoToShow = null }
        )
    }
}

private const val VIDEO_LUMINANCE_SAMPLE_INTERVAL_MS = 1500L
private const val BRIGHT_LUMINANCE_THRESHOLD = 0.62f
private const val BRIGHT_LUMINANCE_HYSTERESIS = 0.08f
private const val SAMPLE_BITMAP_SIZE = 32

private fun updateBrightBandState(currentlyBright: Boolean, luminance: Float): Boolean =
    if (currentlyBright) {
        luminance >= (BRIGHT_LUMINANCE_THRESHOLD - BRIGHT_LUMINANCE_HYSTERESIS)
    } else {
        luminance > BRIGHT_LUMINANCE_THRESHOLD
    }

private fun averageLuminanceOfBitmapRegion(
    bitmap: Bitmap,
    startY: Int,
    endY: Int
): Float {
    val w = bitmap.width
    val safeStartY = startY.coerceIn(0, bitmap.height)
    val safeEndY = endY.coerceIn(safeStartY, bitmap.height)
    if (w <= 0 || safeEndY <= safeStartY) return 0f
    var sum = 0.0
    var count = 0
    for (y in safeStartY until safeEndY) {
        for (x in 0 until w) {
            val px = bitmap.getPixel(x, y)
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            sum += (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0
            count++
        }
    }
    return if (count > 0) (sum / count).toFloat() else 0f
}

private suspend fun pixelCopyBandLuminance(
    surfaceView: SurfaceView,
    srcRect: Rect,
    handler: Handler
): Float? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
    val holderSurface = surfaceView.holder?.surface ?: return null
    if (!holderSurface.isValid || srcRect.width() <= 0 || srcRect.height() <= 0) return null
    val bitmap = Bitmap.createBitmap(SAMPLE_BITMAP_SIZE, SAMPLE_BITMAP_SIZE, Bitmap.Config.ARGB_8888)
    val finished = java.util.concurrent.atomic.AtomicBoolean(false)
    val cancelled = java.util.concurrent.atomic.AtomicBoolean(false)
    return try {
        val result = suspendCancellableCoroutine<Int> { cont ->
            cont.invokeOnCancellation {
                cancelled.set(true)
            }
            runCatching {
                PixelCopy.request(
                    surfaceView,
                    srcRect,
                    bitmap,
                    { copyResult ->
                        finished.set(true)
                        if (cont.isActive) {
                            cont.resume(copyResult)
                        } else if (!bitmap.isRecycled) {
                            bitmap.recycle()
                        }
                    },
                    handler
                )
            }.onFailure {
                finished.set(true)
                if (cont.isActive) cont.resume(PixelCopy.ERROR_UNKNOWN)
            }
        }
        if (result == PixelCopy.SUCCESS) {
            averageLuminanceOfBitmapRegion(bitmap, 0, bitmap.height)
        } else {
            null
        }
    } finally {
        if (finished.get() && !bitmap.isRecycled) {
            bitmap.recycle()
        } else if (!cancelled.get() && !bitmap.isRecycled) {
            bitmap.recycle()
        }
    }
}

private suspend fun sampleVideoBandLuminance(playerView: PlayerView): Pair<Float, Float>? {
    val surface = playerView.videoSurfaceView ?: return null
    return when (surface) {
        is TextureView -> {
            if (!surface.isAvailable || surface.width <= 0 || surface.height <= 0) return null
            val bitmap = runCatching {
                surface.getBitmap(SAMPLE_BITMAP_SIZE, SAMPLE_BITMAP_SIZE)
            }.getOrNull() ?: return null
            try {
                val bandRows = (bitmap.height / 4).coerceAtLeast(1)
                val topLum = averageLuminanceOfBitmapRegion(bitmap, 0, bandRows)
                val bottomLum = averageLuminanceOfBitmapRegion(bitmap, bitmap.height - bandRows, bitmap.height)
                topLum to bottomLum
            } finally {
                bitmap.recycle()
            }
        }
        is SurfaceView -> {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
            val w = surface.width
            val h = surface.height
            if (w <= 0 || h <= 0) return null
            val bandHeight = (h * 0.25f).roundToInt().coerceAtLeast(1)
            val topRect = Rect(0, 0, w, bandHeight)
            val bottomRect = Rect(0, (h - bandHeight).coerceAtLeast(0), w, h)
            val handler = Handler(Looper.getMainLooper())
            val topLum = pixelCopyBandLuminance(surface, topRect, handler) ?: return null
            val bottomLum = pixelCopyBandLuminance(surface, bottomRect, handler) ?: return null
            topLum to bottomLum
        }
        else -> null
    }
}

@Composable
private fun HudIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
    highContrast: Boolean,
    modifier: Modifier = Modifier
) {
    if (!highContrast) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
    } else {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                tint = Color.Black.copy(alpha = 0.85f),
                modifier = modifier.offset(y = 1.5.dp)
            )
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                tint = Color.Black.copy(alpha = 0.48f),
                modifier = modifier.offset(y = 0.5.dp)
            )
            Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = tint,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun VideoTimelineRow(
    durationMs: Long,
    currentPosMs: Long,
    isScrubbing: Boolean,
    scrubValue: Float,
    hudAccent: Color,
    highContrast: Boolean,
    onScrubChange: (Float) -> Unit,
    onScrubFinished: (Long) -> Unit
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    val displayedPosMs = if (isScrubbing) {
        scrubValue.toLong().coerceIn(0L, safeDuration)
    } else {
        currentPosMs.coerceIn(0L, safeDuration)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = formatDuration(displayedPosMs),
            style = VideoGlassDefaults.hudTextStyle(
                MaterialTheme.typography.labelMedium,
                highContrast = highContrast
            ),
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        StrokedVideoTimeline(
            value = displayedPosMs.toFloat().coerceIn(0f, safeDuration.toFloat()),
            onValueChange = { next ->
                onScrubChange(next.coerceIn(0f, safeDuration.toFloat()))
            },
            onValueChangeFinished = {
                onScrubFinished(scrubValue.toLong().coerceIn(0L, safeDuration))
            },
            valueRange = 0f..safeDuration.toFloat(),
            enabled = durationMs > 0L,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
        )
        Text(
            text = if (durationMs > 0L) formatDuration(durationMs) else "LIVE",
            style = VideoGlassDefaults.hudTextStyle(
                MaterialTheme.typography.labelMedium,
                highContrast = highContrast
            ),
            fontWeight = FontWeight.Bold,
            color = if (durationMs > 0L) Color.White.copy(alpha = 0.85f) else hudAccent
        )
    }
}

private fun resolveSubtitleDisplayName(context: Context, uri: Uri, index: Int): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = c.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Subtitle $index"
}

@OptIn(UnstableApi::class)
private fun buildPlayerMediaItem(
    resolvedUrl: String,
    protocol: StreamProtocol,
    isNetworkStream: Boolean,
    subtitleFiles: List<Pair<String, String>>
): MediaItem {
    val itemBuilder = MediaItem.Builder().setUri(resolvedUrl)
    if (isNetworkStream) {
        when (protocol) {
            StreamProtocol.HLS -> itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            StreamProtocol.DASH -> itemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
            else -> Unit
        }
    } else if (protocol == StreamProtocol.DASH) {
        itemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
    }
    if (subtitleFiles.isNotEmpty()) {
        val configs = subtitleFiles.mapIndexed { index, (uriStr, label) ->
            val lower = (label + uriStr).lowercase()
            val mime = when {
                lower.endsWith(".vtt") -> MimeTypes.TEXT_VTT
                lower.endsWith(".ass") || lower.endsWith(".ssa") -> MimeTypes.TEXT_SSA
                else -> MimeTypes.APPLICATION_SUBRIP
            }
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(uriStr))
                .setId("ext_sub_$index")
                .setLabel(label)
                .setMimeType(mime)
                .setSelectionFlags(if (index == subtitleFiles.lastIndex) C.SELECTION_FLAG_DEFAULT else 0)
                .build()
        }
        itemBuilder.setSubtitleConfigurations(configs)
    }
    return itemBuilder.build()
}

@OptIn(UnstableApi::class)
@Composable
private fun ExoVideoSurface(
    request: ActiveVideoRequest,
    subtitleFiles: List<Pair<String, String>>,
    subtitlesEnabled: Boolean,
    playbackSpeed: Float,
    resizeModeIndex: Int,
    forceRtspTcp: Boolean,
    httpFallbackStage: Int,
    preferSoftwareAudio: Boolean,
    selectedAudioDeviceId: Int?,
    startPositionMs: Long,
    keepScreenOn: Boolean,
    onPlayerViewReady: (PlayerView?) -> Unit,
    onPlayerReady: (ExoPlayer) -> Unit,
    onIsPlayingChanged: (Boolean) -> Unit,
    onTracksChanged: (ExoPlayer, Tracks) -> Unit,
    onBufferingChanged: (Boolean) -> Unit,
    onError: (message: String, canHttpRetry: Boolean) -> Unit,
    onPlayingFirstFrame: (ExoPlayer) -> Unit
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val resolvedSource = remember(request.uri, request.userAgent, request.referrer) {
        NetworkHttpClient.parseStreamUrlAndHeaders(
            rawUrl = request.uri,
            fallbackUserAgent = request.userAgent,
            fallbackReferrer = request.referrer
        )
    }
    val effectiveUserAgent = remember(resolvedSource, httpFallbackStage) {
        when (httpFallbackStage) {
            0 -> resolvedSource.userAgent
            1 -> if (resolvedSource.userAgent == NetworkHttpClient.BROWSER_USER_AGENT) {
                NetworkHttpClient.DEFAULT_USER_AGENT
            } else {
                NetworkHttpClient.BROWSER_USER_AGENT
            }
            else -> "Lavf/60.16.100"
        }
    }
    val protocol = remember(resolvedSource.url) { StreamProtocol.detect(resolvedSource.url) }
    val subtitleKey = remember(subtitleFiles) { subtitleFiles.joinToString("|") { it.first } }
    var appliedSubtitleKey by remember(request.uri, forceRtspTcp, httpFallbackStage, preferSoftwareAudio) {
        mutableStateOf(subtitleKey)
    }

    val latestOnPlayerViewReady by rememberUpdatedState(onPlayerViewReady)
    val latestOnPlayerReady by rememberUpdatedState(onPlayerReady)
    val latestOnIsPlayingChanged by rememberUpdatedState(onIsPlayingChanged)
    val latestOnTracksChanged by rememberUpdatedState(onTracksChanged)
    val latestOnBufferingChanged by rememberUpdatedState(onBufferingChanged)
    val latestOnError by rememberUpdatedState(onError)
    val latestOnPlayingFirstFrame by rememberUpdatedState(onPlayingFirstFrame)
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    val player = remember(request.uri, forceRtspTcp, httpFallbackStage, preferSoftwareAudio) {
        val dataSourceFactory = NetworkHttpClient.buildMediaDataSourceFactory(
            context = context,
            userAgent = effectiveUserAgent,
            headers = resolvedSource.headers,
            useHttp1Only = httpFallbackStage >= 2
        )
        val extractorsFactory = buildAbirExtractorsFactory()

        val mediaSourceFactory = when (protocol) {
            StreamProtocol.RTMP -> DefaultMediaSourceFactory(
                DefaultDataSource.Factory(context, RtmpDataSource.Factory()),
                extractorsFactory
            )
            StreamProtocol.DASH -> DashMediaSource.Factory(dataSourceFactory)
            StreamProtocol.HLS -> HlsMediaSource.Factory(dataSourceFactory)
                .setExtractorFactory(
                    DefaultHlsExtractorFactory(
                        DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
                            DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS or
                            DefaultTsPayloadReaderFactory.FLAG_ENABLE_HDMV_DTS_AUDIO_STREAMS,
                        true
                    )
                )
                .setAllowChunklessPreparation(false)
            StreamProtocol.RTSP -> RtspMediaSource.Factory().setForceUseRtpTcp(forceRtspTcp)
            else -> DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)
        }

        val renderersFactory = AbirRenderersFactory(
            context = context,
            preferSoftwareAudio = preferSoftwareAudio
        )

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setAllowAudioMixedMimeTypeAdaptiveness(true)
                    .setAllowAudioMixedChannelCountAdaptiveness(true)
                    .setAllowAudioMixedSampleRateAdaptiveness(true)
                    .setAllowAudioMixedDecoderSupportAdaptiveness(true)
                    .setExceedAudioConstraintsIfNecessary(true)
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
                    .setAllowMultipleAdaptiveSelections(true)
            )
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val mediaItem = buildPlayerMediaItem(
            resolvedUrl = resolvedSource.url,
            protocol = protocol,
            isNetworkStream = request.isNetworkStream,
            subtitleFiles = subtitleFiles
        )

        ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                setMediaItem(mediaItem)
                if (startPositionMs > 0L) {
                    seekTo(startPositionMs)
                }
                prepare()
                playWhenReady = true
            }
    }

    LaunchedEffect(player, subtitleKey) {
        if (subtitleKey != appliedSubtitleKey && subtitleFiles.isNotEmpty() && protocol != StreamProtocol.RTSP) {
            appliedSubtitleKey = subtitleKey
            val resumePos = player.currentPosition.coerceAtLeast(0L)
            val keepPlaying = player.playWhenReady
            val updatedItem = buildPlayerMediaItem(
                resolvedUrl = resolvedSource.url,
                protocol = protocol,
                isNetworkStream = request.isNetworkStream,
                subtitleFiles = subtitleFiles
            )
            player.setMediaItem(updatedItem, resumePos)
            player.prepare()
            player.playWhenReady = keepPlaying
        }
    }

    LaunchedEffect(player, playbackSpeed) {
        player.setPlaybackSpeed(playbackSpeed)
    }

    LaunchedEffect(player, subtitlesEnabled) {
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
            .build()
    }

    LaunchedEffect(player, selectedAudioDeviceId) {
        val deviceInfo = selectedAudioDeviceId?.let { id ->
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.id == id }
        }
        runCatching { player.setPreferredAudioDevice(deviceInfo) }
    }

    DisposableEffect(player) {
        latestOnPlayerReady(player)
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                latestOnIsPlayingChanged(isPlaying)
                playerViewRef?.keepScreenOn = isPlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                latestOnBufferingChanged(playbackState == Player.STATE_BUFFERING)
                if (playbackState == Player.STATE_READY) {
                    latestOnPlayingFirstFrame(player)
                    latestOnTracksChanged(player, player.currentTracks)
                }
                if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                    latestOnIsPlayingChanged(false)
                    playerViewRef?.keepScreenOn = false
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                latestOnTracksChanged(player, tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                latestOnBufferingChanged(false)
                latestOnIsPlayingChanged(false)
                playerViewRef?.keepScreenOn = false
                val recoverableHttp = isRecoverableHttpPlaybackError(error)
                val causeDetail = error.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                val message = if (causeDetail != null) {
                    "${error.errorCodeName}: $causeDetail"
                } else {
                    error.localizedMessage ?: "Playback failed (${error.errorCodeName})."
                }
                latestOnError(message, recoverableHttp)
            }
        }
        player.addListener(listener)
        onDispose {
            playerViewRef?.keepScreenOn = false
            latestOnIsPlayingChanged(false)
            player.removeListener(listener)
            player.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            val inflated = runCatching {
                LayoutInflater.from(ctx).inflate(R.layout.abir_player_view, null) as PlayerView
            }.getOrElse {
                PlayerView(ctx).apply { useController = false }
            }
            inflated.apply {
                useController = false
                setBackgroundColor(android.graphics.Color.BLACK)
                setShutterBackgroundColor(android.graphics.Color.BLACK)
                setKeepContentOnPlayerReset(true)
                setKeepScreenOn(keepScreenOn)
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                this.player = player
                playerViewRef = this
                latestOnPlayerViewReady(this)
            }
        },
        update = { view ->
            playerViewRef = view
            latestOnPlayerViewReady(view)
            view.setBackgroundColor(android.graphics.Color.BLACK)
            view.setShutterBackgroundColor(android.graphics.Color.BLACK)
            view.setKeepContentOnPlayerReset(true)
            view.player = player
            view.keepScreenOn = keepScreenOn
            view.resizeMode = when (resizeModeIndex) {
                1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
            }
        },
        onRelease = {
            playerViewRef = null
            latestOnPlayerViewReady(null)
        },
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    )
}

@OptIn(UnstableApi::class)
private fun isRecoverableHttpPlaybackError(error: PlaybackException): Boolean {
    var cursor: Throwable? = error.cause
    while (cursor != null) {
        if (cursor is HttpDataSource.InvalidResponseCodeException) {
            return cursor.responseCode in setOf(403, 406, 428, 429, 500, 502, 503, 504)
        }
        if (cursor is HttpDataSource.HttpDataSourceException) {
            return true
        }
        cursor = cursor.cause
    }
    return error.errorCode in setOf(
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE
    )
}

package com.example.player

import android.app.KeyguardManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.data.preferences.PlayerSettings
import com.example.data.preferences.UserPreferencesRepository
import com.example.model.AccentPreset
import com.example.model.AppThemeMode
import com.example.model.BackgroundPreset
import com.example.model.DynamicIslandMode
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.DynamicIslandVisualState
import com.example.ui.components.computeDynamicIslandDimensions
import com.example.ui.theme.AbirPlayerTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Lightweight playback snapshot published by PlaybackService so DynamicIslandService can react
 * without creating a second MediaController or interfering with the media notification.
 */
data class DynamicIslandPlaybackState(
    val trackKey: String = "",
    val title: String = "",
    val artist: String = "",
    val artworkUri: String? = null,
    val isPlaying: Boolean = false,
    val hasActiveMedia: Boolean = false,
    val isBackgroundVideo: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val trackChangeSeq: Int = 0
)

class DynamicIslandService : Service(), LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var windowManager: WindowManager
    private lateinit var keyguardManager: KeyguardManager
    private lateinit var audioManager: AudioManager
    private lateinit var prefs: UserPreferencesRepository

    private var composeView: ComposeView? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var attachedWindowManager: WindowManager? = null
    private var attachedAsAccessibilityOverlay: Boolean = false

    private var currentSettings by mutableStateOf(PlayerSettings())
    private var playbackState by mutableStateOf(PlaybackService.dynamicIslandPlaybackFlow.value)
    private var pillVisible by mutableStateOf(false)
    private var visualState by mutableStateOf(DynamicIslandVisualState.COMPACT)
    private var progressPositionMs by mutableLongStateOf(0L)
    private var appearSlideFraction by mutableFloatStateOf(0f)

    private var settingsLoaded = false
    private var isAppInForeground = false
    private var isScreenLocked = false
    private var isInPhoneCall = false
    private var isLandscape = false
    private var lastObservedTrackSeq = 0

    private var pauseHideJob: Job? = null
    private var trackBannerJob: Job? = null
    private var expandedCollapseJob: Job? = null
    private var progressPollJob: Job? = null
    private var shrinkParamsJob: Job? = null
    private var disconnectMonitorJob: Job? = null
    private var disconnectedPlayingSinceMs: Long? = null
    private var receiversRegistered = false
    private var audioModeListener: Any? = null

    private val processLifecycleObserver = LifecycleEventObserver { _, event ->
        when (event) {
            Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> {
                isAppInForeground = true
                evaluateVisibility(forceImmediateHide = true)
            }
            Lifecycle.Event.ON_STOP -> {
                isAppInForeground = false
                evaluateVisibility()
            }
            else -> Unit
        }
    }

    private val a11yBeforeDisconnectListener: () -> Unit = {
        if (attachedAsAccessibilityOverlay) {
            removeOverlayView()
        }
    }

    private val a11yConnectedListener: (WindowManager) -> Unit = {
        // Idempotent reconnect: only switch above status bar when advanced mode is explicitly enabled
        disconnectedPlayingSinceMs = null
        IslandSetupPrompter.cancelDisconnectNotification(this)
        if (settingsLoaded && currentSettings.dynamicIslandEnabled && currentSettings.dynamicIslandAboveStatusBar) {
            if (composeView != null) {
                removeOverlayView()
            }
            evaluateVisibility()
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            isScreenLocked = runCatching { keyguardManager.isKeyguardLocked }.getOrDefault(false)
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                isScreenLocked = true
            }
            evaluateVisibility(forceImmediateHide = isScreenLocked)
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        prefs = UserPreferencesRepository(this)

        isAppInForeground = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        isScreenLocked = runCatching { keyguardManager.isKeyguardLocked }.getOrDefault(false)
        isInPhoneCall = isCallAudioMode(audioManager.mode)
        isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        lastObservedTrackSeq = PlaybackService.dynamicIslandPlaybackFlow.value.trackChangeSeq

        ProcessLifecycleOwner.get().lifecycle.addObserver(processLifecycleObserver)
        registerSystemMonitors()

        AbirIslandAccessibilityService.onBeforeDisconnectListener = a11yBeforeDisconnectListener
        AbirIslandAccessibilityService.onConnectedListener = a11yConnectedListener

        serviceScope.launch {
            AbirIslandAccessibilityService.isConnectedFlow.collectLatest { connected ->
                if (connected) {
                    disconnectedPlayingSinceMs = null
                    IslandSetupPrompter.cancelDisconnectNotification(this@DynamicIslandService)
                }
                if (!settingsLoaded) return@collectLatest
                val wantA11y = currentSettings.dynamicIslandAboveStatusBar && connected
                if (composeView != null && attachedAsAccessibilityOverlay != wantA11y) {
                    removeOverlayView()
                }
                if (!currentSettings.dynamicIslandEnabled) {
                    removeOverlayAndStop()
                    return@collectLatest
                }
                if (!hasAnyHostPermission()) {
                    revokeAndStop()
                    return@collectLatest
                }
                evaluateVisibility()
                syncDisconnectMonitor()
            }
        }

        serviceScope.launch {
            prefs.settingsFlow.collectLatest { settings ->
                currentSettings = settings
                settingsLoaded = true
                if (!settings.dynamicIslandEnabled) {
                    removeOverlayAndStop()
                    return@collectLatest
                }
                if (!hasAnyHostPermission()) {
                    revokeAndStop()
                    return@collectLatest
                }
                val wantA11y = settings.dynamicIslandAboveStatusBar && AbirIslandAccessibilityService.isConnectedFlow.value
                if (composeView != null && attachedAsAccessibilityOverlay != wantA11y) {
                    removeOverlayView()
                }
                updateWindowLayoutForState(immediateShrink = true)
                evaluateVisibility()
                syncDisconnectMonitor()
            }
        }

        serviceScope.launch {
            PlaybackService.dynamicIslandPlaybackFlow.collectLatest { pb ->
                val prev = playbackState
                playbackState = pb
                if (!pb.hasActiveMedia || pb.isBackgroundVideo) {
                    pauseHideJob?.cancel()
                    trackBannerJob?.cancel()
                    expandedCollapseJob?.cancel()
                    progressPollJob?.cancel()
                    hidePill(immediate = false)
                    return@collectLatest
                }

                if (visualState == DynamicIslandVisualState.EXPANDED) {
                    progressPositionMs = pb.positionMs
                }

                val trackChanged = pb.trackChangeSeq != lastObservedTrackSeq && pb.trackKey.isNotEmpty()
                if (trackChanged) {
                    lastObservedTrackSeq = pb.trackChangeSeq
                    if (pb.isPlaying && canDisplayRightNow()) {
                        triggerTrackChangeBanner()
                    }
                }

                if (prev.isPlaying && !pb.isPlaying) {
                    // Playback paused -> keep visible 5s in paused state (visualizer stopped), then hide
                    stopProgressPolling()
                    if (currentSettings.dynamicIslandMode == DynamicIslandMode.SHOW_WHILE_PLAYING && canDisplayRightNow()) {
                        schedulePauseHide()
                    } else if (visualState != DynamicIslandVisualState.EXPANDED) {
                        hidePill(immediate = false)
                    }
                } else if (!prev.isPlaying && pb.isPlaying) {
                    pauseHideJob?.cancel()
                    evaluateVisibility()
                } else {
                    evaluateVisibility()
                }
                syncDisconnectMonitor()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!hasAnyHostPermission()) {
            revokeAndStop()
            return START_NOT_STICKY
        }
        isAppInForeground = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        isScreenLocked = keyguardManager.isKeyguardLocked
        isInPhoneCall = isCallAudioMode(audioManager.mode)
        isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (settingsLoaded) {
            evaluateVisibility()
        }
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (composeView != null) {
            updateWindowLayoutForState(immediateShrink = true)
        }
        evaluateVisibility(forceImmediateHide = isLandscape && currentSettings.dynamicIslandHideInLandscape)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        IslandDiagnostics.logIslandEvent(this, "Overlay", "onTaskRemoved")
        super.onTaskRemoved(rootIntent)
        // Keep the overlay service alive when swiped from Recents if Dynamic Island is enabled.
        if (settingsLoaded && currentSettings.dynamicIslandEnabled && hasAnyHostPermission()) {
            evaluateVisibility()
        }
    }

    override fun onTrimMemory(level: Int) {
        IslandDiagnostics.logIslandEvent(this, "Overlay", "onTrimMemory", "level=$level")
        super.onTrimMemory(level)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun registerSystemMonitors() {
        if (!receiversRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            receiversRegistered = true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val listener = AudioManager.OnModeChangedListener { mode ->
                isInPhoneCall = isCallAudioMode(mode)
                evaluateVisibility(forceImmediateHide = isInPhoneCall)
            }
            audioModeListener = listener
            runCatching { audioManager.addOnModeChangedListener(mainExecutor, listener) }
        }
    }

    private fun unregisterSystemMonitors() {
        if (receiversRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            receiversRegistered = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val listener = audioModeListener as? AudioManager.OnModeChangedListener
            if (listener != null) {
                runCatching { audioManager.removeOnModeChangedListener(listener) }
                audioModeListener = null
            }
        }
    }

    private fun isCallAudioMode(mode: Int): Boolean =
        mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION

    private fun hasOverlayPermission(): Boolean =
        runCatching { Settings.canDrawOverlays(this) }.getOrDefault(false)

    private fun hasAnyHostPermission(): Boolean =
        hasOverlayPermission() ||
            (currentSettings.dynamicIslandAboveStatusBar && AbirIslandAccessibilityService.isConnectedOrEnabled(this))

    private fun resolveTargetHost(): Pair<WindowManager, Boolean>? {
        if (currentSettings.dynamicIslandAboveStatusBar && AbirIslandAccessibilityService.isConnectedFlow.value) {
            val a11yWm = AbirIslandAccessibilityService.getActiveWindowManager()
            if (a11yWm != null) return a11yWm to true
        }
        if (hasOverlayPermission()) {
            return windowManager to false
        }
        return null
    }

    private fun getStatusBarHeightPx(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val insetsTop = runCatching {
                windowManager.currentWindowMetrics.windowInsets
                    .getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
            }.getOrDefault(0)
            if (insetsTop > 0) return insetsTop
        }
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else 0
    }

    private fun computeTargetTopOffsetPx(useAccessibilityOverlay: Boolean): Int {
        val userOffsetPx = (currentSettings.dynamicIslandTopOffsetDp * resources.displayMetrics.density).roundToInt()
        return if (useAccessibilityOverlay) {
            userOffsetPx
        } else {
            getStatusBarHeightPx() + userOffsetPx
        }
    }

    private fun canDisplayRightNow(): Boolean {
        if (!settingsLoaded) return false
        if (!currentSettings.dynamicIslandEnabled) return false
        if (!hasAnyHostPermission()) {
            revokeAndStop()
            return false
        }
        if (resolveTargetHost() == null) return false
        isAppInForeground = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        isScreenLocked = keyguardManager.isKeyguardLocked
        isInPhoneCall = isCallAudioMode(audioManager.mode)
        if (isAppInForeground) return false
        if (isScreenLocked) return false
        if (isInPhoneCall) return false
        if (currentSettings.dynamicIslandHideInLandscape && isLandscape) return false
        val pb = playbackState
        if (!pb.hasActiveMedia || pb.isBackgroundVideo) return false
        return true
    }

    private fun evaluateVisibility(forceImmediateHide: Boolean = false) {
        if (!settingsLoaded) return
        if (!currentSettings.dynamicIslandEnabled) {
            removeOverlayAndStop()
            return
        }
        if (!hasAnyHostPermission()) {
            revokeAndStop()
            return
        }
        if (!canDisplayRightNow()) {
            hidePill(immediate = forceImmediateHide || !playbackState.hasActiveMedia)
            return
        }

        val pb = playbackState
        when (currentSettings.dynamicIslandMode) {
            DynamicIslandMode.SHOW_WHILE_PLAYING -> {
                if (pb.isPlaying) {
                    pauseHideJob?.cancel()
                    showPill()
                } else if (pauseHideJob?.isActive == true || pillVisible) {
                    // Stay shown in paused state until the 5-second timer fires
                    if (pauseHideJob?.isActive != true) {
                        schedulePauseHide()
                    }
                }
            }
            DynamicIslandMode.TRACK_CHANGE_ONLY -> {
                if (trackBannerJob?.isActive == true || visualState == DynamicIslandVisualState.EXPANDED) {
                    showPill()
                } else {
                    hidePill(immediate = forceImmediateHide)
                }
            }
        }
    }

    private fun triggerTrackChangeBanner() {
        trackBannerJob?.cancel()
        if (visualState == DynamicIslandVisualState.EXPANDED) {
            // Stay expanded while user is using controls; reset auto-collapse timer gently
            resetExpandedAutoCollapse()
            return
        }
        visualState = DynamicIslandVisualState.TRACK_CHANGE
        showPill()
        updateWindowLayoutForState(immediateShrink = false)
        trackBannerJob = serviceScope.launch {
            delay(TRACK_CHANGE_DURATION_MS)
            if (visualState == DynamicIslandVisualState.TRACK_CHANGE) {
                if (currentSettings.dynamicIslandMode == DynamicIslandMode.TRACK_CHANGE_ONLY) {
                    hidePill(immediate = false)
                } else {
                    visualState = DynamicIslandVisualState.COMPACT
                    updateWindowLayoutForState(immediateShrink = false)
                }
            }
        }
    }

    private fun schedulePauseHide() {
        pauseHideJob?.cancel()
        pauseHideJob = serviceScope.launch {
            delay(PAUSE_HIDE_DELAY_MS)
            if (!playbackState.isPlaying && visualState != DynamicIslandVisualState.EXPANDED) {
                hidePill(immediate = false)
            }
        }
    }

    private fun expandToFull() {
        trackBannerJob?.cancel()
        pauseHideJob?.cancel()
        visualState = DynamicIslandVisualState.EXPANDED
        progressPositionMs = PlaybackService.readCurrentPositionMs()
        updateWindowLayoutForState(immediateShrink = false)
        startProgressPolling()
        resetExpandedAutoCollapse()
    }

    private fun collapseFromFullOrBanner() {
        expandedCollapseJob?.cancel()
        trackBannerJob?.cancel()
        stopProgressPolling()
        if (currentSettings.dynamicIslandMode == DynamicIslandMode.TRACK_CHANGE_ONLY) {
            hidePill(immediate = false)
        } else {
            visualState = DynamicIslandVisualState.COMPACT
            updateWindowLayoutForState(immediateShrink = false)
            if (!playbackState.isPlaying) {
                schedulePauseHide()
            }
        }
    }

    private fun resetExpandedAutoCollapse() {
        expandedCollapseJob?.cancel()
        if (visualState != DynamicIslandVisualState.EXPANDED) return
        expandedCollapseJob = serviceScope.launch {
            delay(EXPANDED_IDLE_COLLAPSE_MS)
            if (visualState == DynamicIslandVisualState.EXPANDED) {
                collapseFromFullOrBanner()
            }
        }
    }

    private fun startProgressPolling() {
        progressPollJob?.cancel()
        if (visualState != DynamicIslandVisualState.EXPANDED) return
        progressPollJob = serviceScope.launch {
            while (isActive && pillVisible && visualState == DynamicIslandVisualState.EXPANDED) {
                if (playbackState.isPlaying) {
                    progressPositionMs = PlaybackService.readCurrentPositionMs()
                }
                delay(PROGRESS_POLL_INTERVAL_MS) // ~4 updates/sec ONLY while expanded
            }
        }
    }

    private fun stopProgressPolling() {
        progressPollJob?.cancel()
        progressPollJob = null
    }

    private fun showPill() {
        if (!hasAnyHostPermission()) {
            revokeAndStop()
            return
        }
        val targetHost = resolveTargetHost() ?: return
        val useA11y = targetHost.second
        if (composeView != null && attachedAsAccessibilityOverlay != useA11y) {
            removeOverlayView()
        }
        if (composeView == null) {
            attachOverlayView(targetHost.first, useA11y)
        }
        pillVisible = composeView != null
        if (pillVisible && visualState == DynamicIslandVisualState.EXPANDED) {
            startProgressPolling()
        }
    }

    private fun hidePill(immediate: Boolean) {
        stopProgressPolling()
        expandedCollapseJob?.cancel()
        trackBannerJob?.cancel()
        if (composeView == null) {
            pillVisible = false
            visualState = DynamicIslandVisualState.COMPACT
            if (settingsLoaded && (!currentSettings.dynamicIslandEnabled || !playbackState.hasActiveMedia)) {
                stopSelf()
            }
            return
        }
        pillVisible = false
        if (immediate) {
            removeOverlayView()
            visualState = DynamicIslandVisualState.COMPACT
            if (settingsLoaded && (!currentSettings.dynamicIslandEnabled || !playbackState.hasActiveMedia)) {
                stopSelf()
            }
        }
    }

    private fun attachOverlayView(hostWindowManager: WindowManager, useAccessibilityOverlay: Boolean) {
        if (composeView != null) {
            if (attachedAsAccessibilityOverlay == useAccessibilityOverlay && attachedWindowManager === hostWindowManager) {
                return
            }
            removeOverlayView()
        }
        appearSlideFraction = 0f
        val params = createWindowParams(visualState, useAccessibilityOverlay)
        windowParams = params

        // Use the AccessibilityService context when attaching TYPE_ACCESSIBILITY_OVERLAY so window token and display metrics match.
        val hostContext: Context = if (useAccessibilityOverlay) {
            AbirIslandAccessibilityService.getActiveInstance() ?: this
        } else {
            this
        }

        val view = runCatching {
            ComposeView(hostContext).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setViewTreeLifecycleOwner(this@DynamicIslandService)
                setViewTreeSavedStateRegistryOwner(this@DynamicIslandService)
                setViewTreeViewModelStoreOwner(this@DynamicIslandService)
            setContent {
                val screenW = resources.configuration.screenWidthDp
                AbirPlayerTheme(
                    themeMode = AppThemeMode.DARK,
                    accentPreset = AccentPreset.MONOCHROME_GLOW,
                    backgroundPreset = BackgroundPreset.MIDNIGHT_SLATE
                ) {
                    DynamicIslandPill(
                        visible = pillVisible,
                        visualState = visualState,
                        screenWidthDp = screenW,
                        sizePercent = currentSettings.dynamicIslandSizePercent,
                        trackKey = playbackState.trackKey,
                        title = playbackState.title,
                        artist = playbackState.artist,
                        artworkUri = playbackState.artworkUri,
                        isPlaying = playbackState.isPlaying,
                        positionMs = progressPositionMs,
                        durationMs = playbackState.durationMs,
                        onAppearFractionChanged = { f ->
                            appearSlideFraction = f
                            updateSlideYOnly()
                        },
                        onDisappearAnimationFinished = {
                            if (!pillVisible) {
                                removeOverlayView()
                                visualState = DynamicIslandVisualState.COMPACT
                                if (settingsLoaded && (!currentSettings.dynamicIslandEnabled || !playbackState.hasActiveMedia)) {
                                    stopSelf()
                                }
                            }
                        },
                        onExpand = { expandToFull() },
                        onCollapse = { collapseFromFullOrBanner() },
                        onTogglePlayPause = { PlaybackService.dispatchPlayPause() },
                        onNext = { PlaybackService.dispatchNext() },
                        onPrevious = { PlaybackService.dispatchPrevious() },
                        onSeekTo = { posMs ->
                            progressPositionMs = posMs
                            PlaybackService.dispatchSeekTo(posMs)
                        },
                        onOpenNowPlaying = { openAppNowPlaying() },
                        onUserInteraction = { resetExpandedAutoCollapse() }
                    )
                }
            }
            }
        }.getOrElse { err ->
            Log.e(TAG, "Failed to construct Dynamic Island ComposeView", err)
            windowParams = null
            return
        }

        val added = try {
            if (lifecycleRegistry.currentState != Lifecycle.State.RESUMED) {
                lifecycleRegistry.currentState = Lifecycle.State.RESUMED
            }
            hostWindowManager.addView(view, params)
            IslandDiagnostics.logIslandEvent(this, "Overlay", "overlay_added", "a11y=$useAccessibilityOverlay")
            true
        } catch (err: Exception) {
            Log.e(TAG, "Failed to attach Dynamic Island overlay view (a11y=$useAccessibilityOverlay)", err)
            IslandDiagnostics.logIslandEvent(
                this,
                "Overlay",
                "overlay_add_failed",
                "a11y=$useAccessibilityOverlay ${err.javaClass.simpleName}: ${err.message}"
            )
            false
        }

        if (added) {
            composeView = view
            attachedWindowManager = hostWindowManager
            attachedAsAccessibilityOverlay = useAccessibilityOverlay
        } else {
            try {
                view.disposeComposition()
            } catch (_: Exception) {
            }
            windowParams = null
        }
    }

    private fun removeOverlayView() {
        shrinkParamsJob?.cancel()
        val view = composeView ?: return
        val hostWm = attachedWindowManager ?: windowManager
        val wasA11y = attachedAsAccessibilityOverlay
        composeView = null
        windowParams = null
        attachedWindowManager = null
        attachedAsAccessibilityOverlay = false
        appearSlideFraction = 0f
        try {
            if (view.isAttachedToWindow) {
                hostWm.removeViewImmediate(view)
                IslandDiagnostics.logIslandEvent(this, "Overlay", "overlay_removed", "a11y=$wasA11y")
            } else {
                IslandDiagnostics.logIslandEvent(this, "Overlay", "overlay_removed_detached", "a11y=$wasA11y")
            }
        } catch (err: Exception) {
            Log.w(TAG, "Failed to remove Dynamic Island overlay view", err)
            IslandDiagnostics.logIslandEvent(
                this,
                "Overlay",
                "overlay_remove_failed",
                "a11y=$wasA11y ${err.javaClass.simpleName}: ${err.message}"
            )
        }
        try {
            view.disposeComposition()
        } catch (_: Exception) {
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
    }

    private fun createWindowParams(
        state: DynamicIslandVisualState,
        useAccessibilityOverlay: Boolean
    ): WindowManager.LayoutParams {
        val density = resources.displayMetrics.density
        val dims = computeDynamicIslandDimensions(
            visualState = state,
            screenWidthDp = resources.configuration.screenWidthDp,
            sizePercent = currentSettings.dynamicIslandSizePercent
        )
        val widthPx = (dims.width.value * density).roundToInt().coerceAtLeast(1)
        val heightPx = (dims.height.value * density).roundToInt().coerceAtLeast(1)
        val targetYPx = computeTargetTopOffsetPx(useAccessibilityOverlay)
        val startYPx = (-heightPx) + ((targetYPx + heightPx) * appearSlideFraction).roundToInt()
        val windowType = if (useAccessibilityOverlay) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        }

        return WindowManager.LayoutParams(
            widthPx,
            heightPx,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = startYPx
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun updateSlideYOnly() {
        val view = composeView ?: return
        val params = windowParams ?: return
        val hostWm = attachedWindowManager ?: return
        val targetYPx = computeTargetTopOffsetPx(attachedAsAccessibilityOverlay)
        val hiddenYPx = -params.height
        val newY = hiddenYPx + ((targetYPx - hiddenYPx) * appearSlideFraction.coerceIn(0f, 1f)).roundToInt()
        if (!view.isAttachedToWindow) return
        if (params.y != newY) {
            params.y = newY
            try {
                hostWm.updateViewLayout(view, params)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to update Dynamic Island slide position", err)
            }
        }
    }

    private fun updateWindowLayoutForState(immediateShrink: Boolean) {
        val view = composeView ?: return
        val params = windowParams ?: return
        val hostWm = attachedWindowManager ?: return
        val density = resources.displayMetrics.density
        val dims = computeDynamicIslandDimensions(
            visualState = visualState,
            screenWidthDp = resources.configuration.screenWidthDp,
            sizePercent = currentSettings.dynamicIslandSizePercent
        )
        val newW = (dims.width.value * density).roundToInt().coerceAtLeast(1)
        val newH = (dims.height.value * density).roundToInt().coerceAtLeast(1)
        val targetYPx = computeTargetTopOffsetPx(attachedAsAccessibilityOverlay)
        val newY = if (appearSlideFraction >= 0.99f) {
            targetYPx
        } else {
            (-newH) + ((targetYPx + newH) * appearSlideFraction.coerceIn(0f, 1f)).roundToInt()
        }

        val isShrinking = newW < params.width || newH < params.height
        shrinkParamsJob?.cancel()
        if (isShrinking && !immediateShrink) {
            // Wait for 350ms morph spring to settle before trimming window bounds so edges never clip
            shrinkParamsJob = serviceScope.launch {
                delay(MORPH_SETTLE_MS)
                val v = composeView ?: return@launch
                val p = windowParams ?: return@launch
                val currentWm = attachedWindowManager ?: return@launch
                val currentDims = computeDynamicIslandDimensions(
                    visualState = visualState,
                    screenWidthDp = resources.configuration.screenWidthDp,
                    sizePercent = currentSettings.dynamicIslandSizePercent
                )
                p.width = (currentDims.width.value * density).roundToInt().coerceAtLeast(1)
                p.height = (currentDims.height.value * density).roundToInt().coerceAtLeast(1)
                p.y = computeTargetTopOffsetPx(attachedAsAccessibilityOverlay)
                if (!v.isAttachedToWindow) return@launch
                try {
                    currentWm.updateViewLayout(v, p)
                } catch (err: Exception) {
                    Log.w(TAG, "Failed to shrink Dynamic Island layout", err)
                }
            }
        } else {
            if (!view.isAttachedToWindow) return
            params.width = newW
            params.height = newH
            params.y = newY
            try {
                hostWm.updateViewLayout(view, params)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to update Dynamic Island layout", err)
            }
        }
    }

    private fun syncDisconnectMonitor() {
        val shouldMonitor = settingsLoaded &&
            currentSettings.dynamicIslandEnabled &&
            currentSettings.dynamicIslandAboveStatusBar &&
            !currentSettings.dynamicIslandDontAskAgain &&
            playbackState.isPlaying &&
            !playbackState.isBackgroundVideo
        if (!shouldMonitor) {
            disconnectMonitorJob?.cancel()
            disconnectMonitorJob = null
            disconnectedPlayingSinceMs = null
            return
        }
        if (AbirIslandAccessibilityService.isConnectedFlow.value) {
            disconnectMonitorJob?.cancel()
            disconnectMonitorJob = null
            disconnectedPlayingSinceMs = null
            IslandSetupPrompter.cancelDisconnectNotification(this)
            return
        }
        if (disconnectMonitorJob?.isActive == true) return
        disconnectMonitorJob = serviceScope.launch {
            while (isActive) {
                val enabledInSettings = AbirIslandAccessibilityService.isEnabledInSettings(this@DynamicIslandService)
                val connected = AbirIslandAccessibilityService.isConnectedFlow.value
                if (connected) {
                    disconnectedPlayingSinceMs = null
                    IslandSetupPrompter.cancelDisconnectNotification(this@DynamicIslandService)
                    break
                }
                if (!enabledInSettings || !playbackState.isPlaying || playbackState.isBackgroundVideo || !currentSettings.dynamicIslandEnabled) {
                    disconnectedPlayingSinceMs = null
                    break
                }
                val nowElapsed = SystemClock.elapsedRealtime()
                val since = disconnectedPlayingSinceMs ?: nowElapsed.also { disconnectedPlayingSinceMs = it }
                if (nowElapsed - since >= BASIC_FALLBACK_DELAY_MS && hasOverlayPermission() && composeView == null) {
                    evaluateVisibility()
                }
                if (nowElapsed - since >= DISCONNECT_NOTICE_DELAY_MS) {
                    IslandSetupPrompter.maybePostDisconnectNotification(this@DynamicIslandService, currentSettings)
                    break
                }
                delay(DISCONNECT_POLL_INTERVAL_MS)
            }
        }
    }

    private fun openAppNowPlaying() {
        collapseFromFullOrBanner()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_NOW_PLAYING, true)
        }
        runCatching { startActivity(intent) }
    }

    private fun revokeAndStop() {
        IslandKeepAliveService.stop(this)
        removeOverlayView()
        stopSelf()
    }

    private fun removeOverlayAndStop() {
        IslandKeepAliveService.stop(this)
        removeOverlayView()
        stopSelf()
    }

    override fun onDestroy() {
        IslandDiagnostics.logIslandEvent(this, "Overlay", "onDestroy")
        stopProgressPolling()
        pauseHideJob?.cancel()
        trackBannerJob?.cancel()
        expandedCollapseJob?.cancel()
        shrinkParamsJob?.cancel()
        disconnectMonitorJob?.cancel()
        disconnectMonitorJob = null
        disconnectedPlayingSinceMs = null
        unregisterSystemMonitors()
        if (AbirIslandAccessibilityService.onBeforeDisconnectListener === a11yBeforeDisconnectListener) {
            AbirIslandAccessibilityService.onBeforeDisconnectListener = null
        }
        if (AbirIslandAccessibilityService.onConnectedListener === a11yConnectedListener) {
            AbirIslandAccessibilityService.onConnectedListener = null
        }
        ProcessLifecycleOwner.get().lifecycle.removeObserver(processLifecycleObserver)
        removeOverlayView()
        store.clear()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "DynamicIslandService"
        const val EXTRA_OPEN_NOW_PLAYING = "com.abir.player.OPEN_NOW_PLAYING"

        private const val PAUSE_HIDE_DELAY_MS = 5000L
        private const val TRACK_CHANGE_DURATION_MS = 3000L
        private const val EXPANDED_IDLE_COLLAPSE_MS = 5000L
        private const val PROGRESS_POLL_INTERVAL_MS = 250L
        private const val MORPH_SETTLE_MS = 380L
        private const val BASIC_FALLBACK_DELAY_MS = 10_000L
        private const val DISCONNECT_NOTICE_DELAY_MS = 20_000L
        private const val DISCONNECT_POLL_INTERVAL_MS = 2_000L

        fun startOrSync(context: Context) {
            if (!AbirIslandAccessibilityService.canHostDynamicIsland(context)) return
            val intent = Intent(context, DynamicIslandService::class.java)
            runCatching { context.startService(intent) }
                .onFailure { err -> Log.e(TAG, "Failed to start DynamicIslandService", err) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, DynamicIslandService::class.java)
            runCatching { context.stopService(intent) }
        }
    }
}

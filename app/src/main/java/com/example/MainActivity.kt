package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateUiState
import com.example.data.update.UpdateNotificationHelper
import com.example.model.AppThemeMode
import com.example.model.PlaybackEngine
import com.example.player.VideoPlayerScreen
import com.example.ui.MainViewModel
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.AudioMiniPlayerBar
import com.example.ui.components.AudioOutputDialog
import com.example.ui.components.GlassBottomNavBar
import com.example.ui.components.GlassOverlayTracker
import com.example.ui.components.LiquidGlassTopPopup
import com.example.ui.components.LocalGlassOverlayTracker
import com.example.ui.components.MainTab
import com.example.ui.components.SleepTimerDialog
import com.example.ui.components.SnowfallOverlay
import com.example.ui.components.TopGlassPopupState
import com.example.ui.components.VideoToAudioDialog
import com.example.ui.components.performConfirmVibration
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MusicPlayerSheet
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.NetworkScreen
import com.example.ui.screens.PrivateFolderScreen
import com.example.ui.screens.RunningDownloadsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.theme.AbirPlayerTheme
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.ShareUtils
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable object MainTabsRoute
@Serializable object SettingsRoute
@Serializable object DownloadsRoute
@Serializable object RunningDownloadsRoute
@Serializable object PrivateFolderRoute
@Serializable object IslandGuideRoute

class MainActivity : FragmentActivity() {

    companion object {
        private const val EXTRA_SHARED_INTENT_CONSUMED = "com.example.EXTRA_SHARED_INTENT_CONSUMED"
        private val _pendingOpenNowPlayingFlow = kotlinx.coroutines.flow.MutableStateFlow(false)
        val pendingOpenNowPlayingFlow: kotlinx.coroutines.flow.StateFlow<Boolean> = _pendingOpenNowPlayingFlow

        private val _pendingOpenIslandSetupFlow = kotlinx.coroutines.flow.MutableStateFlow(false)
        val pendingOpenIslandSetupFlow: kotlinx.coroutines.flow.StateFlow<Boolean> = _pendingOpenIslandSetupFlow

        private val _pendingOpenIslandGuideFlow = kotlinx.coroutines.flow.MutableStateFlow(false)
        val pendingOpenIslandGuideFlow: kotlinx.coroutines.flow.StateFlow<Boolean> = _pendingOpenIslandGuideFlow

        fun consumeOpenNowPlayingRequest() {
            _pendingOpenNowPlayingFlow.value = false
        }

        fun consumeOpenIslandSetupRequest() {
            _pendingOpenIslandSetupFlow.value = false
        }

        fun consumeOpenIslandGuideRequest() {
            _pendingOpenIslandGuideFlow.value = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        val viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        if (savedInstanceState == null &&
            (intent?.flags?.and(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) ?: 0) == 0
        ) {
            handleExternalIntent(intent, viewModel, isColdStart = true)
        }
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val activeVideoRequest by viewModel.activeVideoRequest.collectAsStateWithLifecycle()
            val isDark = when (settings.themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.WHITE -> false
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val isVideoPlayerOpen = activeVideoRequest != null

            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark && !isVideoPlayerOpen
                controller.isAppearanceLightNavigationBars = !isDark && !isVideoPlayerOpen
            }

            val hasCustomBg = !settings.customBackgroundPath.isNullOrBlank() &&
                File(settings.customBackgroundPath!!).exists()
            AbirPlayerTheme(
                themeMode = settings.themeMode,
                accentPreset = settings.accentPreset,
                customAccentHex = settings.customAccentHex,
                hasCustomBackground = hasCustomBg,
                backgroundPreset = settings.backgroundPreset
            ) {
                AbirPlayerRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        handleExternalIntent(intent, viewModel, isColdStart = false)
    }

    private fun handleExternalIntent(
        intent: Intent?,
        viewModel: MainViewModel,
        isColdStart: Boolean
    ) {
        if (intent == null) return
        if (intent.getBooleanExtra(com.example.player.DynamicIslandService.EXTRA_OPEN_NOW_PLAYING, false)) {
            intent.removeExtra(com.example.player.DynamicIslandService.EXTRA_OPEN_NOW_PLAYING)
            _pendingOpenNowPlayingFlow.value = true
            return
        }
        if (intent.getBooleanExtra(com.example.player.IslandSetupPrompter.EXTRA_OPEN_ISLAND_SETUP, false)) {
            intent.removeExtra(com.example.player.IslandSetupPrompter.EXTRA_OPEN_ISLAND_SETUP)
            _pendingOpenIslandSetupFlow.value = true
            return
        }
        if (intent.getBooleanExtra(com.example.player.IslandSetupPrompter.EXTRA_OPEN_ISLAND_GUIDE, false)) {
            intent.removeExtra(com.example.player.IslandSetupPrompter.EXTRA_OPEN_ISLAND_GUIDE)
            _pendingOpenIslandGuideFlow.value = true
            return
        }
        if (intent.getBooleanExtra(UpdateNotificationHelper.EXTRA_OPEN_APP_UPDATE, false)) {
            val autoDownload = intent.getBooleanExtra(UpdateNotificationHelper.EXTRA_START_UPDATE_DOWNLOAD, false)
            intent.removeExtra(UpdateNotificationHelper.EXTRA_OPEN_APP_UPDATE)
            intent.removeExtra(UpdateNotificationHelper.EXTRA_START_UPDATE_DOWNLOAD)
            viewModel.handleNotificationUpdateLaunch(autoDownload = autoDownload)
            return
        }
        if (intent.getBooleanExtra(EXTRA_SHARED_INTENT_CONSUMED, false)) return

        fun tryPersistReadPermission(uri: Uri) {
            if (uri.scheme == "content") {
                runCatching {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
        }

        when (intent.action) {
            Intent.ACTION_SEND -> {
                intent.putExtra(EXTRA_SHARED_INTENT_CONSUMED, true)
                val mime = intent.type
                val sharedUris = com.example.ui.util.ExternalIntentHelper.extractSharedStreamUris(intent)
                val isMediaOrPlaylistShare = sharedUris.isNotEmpty() && (
                    mime?.startsWith("audio/") == true ||
                        mime?.startsWith("video/") == true ||
                        com.example.ui.util.ExternalIntentHelper.isM3uMimeOrExt(sharedUris.first().toString(), mime)
                    )
                if (isMediaOrPlaylistShare) {
                    sharedUris.forEach(::tryPersistReadPermission)
                    viewModel.handleIncomingSharedMediaUris(sharedUris, mime, isColdStart = isColdStart)
                } else {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!sharedText.isNullOrBlank()) {
                        viewModel.handleIncomingSharedText(sharedText, isColdStart = isColdStart)
                    } else if (sharedUris.isNotEmpty()) {
                        sharedUris.forEach(::tryPersistReadPermission)
                        viewModel.handleIncomingSharedMediaUris(sharedUris, mime, isColdStart = isColdStart)
                    }
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                intent.putExtra(EXTRA_SHARED_INTENT_CONSUMED, true)
                val sharedUris = com.example.ui.util.ExternalIntentHelper.extractSharedStreamUris(intent)
                if (sharedUris.isNotEmpty()) {
                    sharedUris.forEach(::tryPersistReadPermission)
                    viewModel.handleIncomingSharedMediaUris(sharedUris, intent.type, isColdStart = isColdStart)
                }
            }
            Intent.ACTION_VIEW -> {
                intent.putExtra(EXTRA_SHARED_INTENT_CONSUMED, true)
                val dataUri = intent.data ?: return
                tryPersistReadPermission(dataUri)
                viewModel.handleIncomingViewUri(dataUri, intent.type, isColdStart = isColdStart)
            }
        }
    }
}

@Composable
private fun AbirPlayerRoot(
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val navController = rememberNavController()
    var activeInfoPopup by remember { mutableStateOf<TopGlassPopupState?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val palette = LocalAbirPalette.current
    val overlayTracker = remember { GlassOverlayTracker() }

    val audioTracks by viewModel.audioTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val musicFolders by viewModel.musicFolders.collectAsStateWithLifecycle()
    val recentAudioTracks by viewModel.recentAudioTracks.collectAsStateWithLifecycle()
    val equalizerState by viewModel.equalizerState.collectAsStateWithLifecycle()
    val videos by viewModel.videos.collectAsStateWithLifecycle()
    val videoFolders by viewModel.videoFolders.collectAsStateWithLifecycle()
    val favoriteUris by viewModel.favoriteUris.collectAsStateWithLifecycle()
    val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val savedStreams by viewModel.savedStreams.collectAsStateWithLifecycle()
    val recentStreams by viewModel.recentStreams.collectAsStateWithLifecycle()
    val streamPlaylists by viewModel.streamPlaylists.collectAsStateWithLifecycle()
    val xtreamServers by viewModel.xtreamServers.collectAsStateWithLifecycle()
    val xtreamState by viewModel.xtreamState.collectAsStateWithLifecycle()
    val isImportingM3u by viewModel.isImportingM3u.collectAsStateWithLifecycle()
    val recentVideoProgress by viewModel.recentVideoProgress.collectAsStateWithLifecycle()
    val activeDownloadCount by viewModel.activeDownloadCount.collectAsStateWithLifecycle()
    val inspectedMedia by viewModel.inspectedMedia.collectAsStateWithLifecycle()
    val isInspectingDownload by viewModel.isInspectingDownload.collectAsStateWithLifecycle()
    val inspectError by viewModel.inspectError.collectAsStateWithLifecycle()
    val isStartingDownload by viewModel.isStartingDownload.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeTrackUri by viewModel.activeTrackUri.collectAsStateWithLifecycle()
    val hasMiniPlayerTrack by viewModel.hasMiniPlayerTrack.collectAsStateWithLifecycle()
    val recentAudioInfo by viewModel.recentAudioInfo.collectAsStateWithLifecycle()
    val activeVideoRequest by viewModel.activeVideoRequest.collectAsStateWithLifecycle()
    val isScanningAudio by viewModel.isScanningAudio.collectAsStateWithLifecycle()
    val isScanningVideos by viewModel.isScanningVideos.collectAsStateWithLifecycle()
    val isRefreshingHome by viewModel.isRefreshingHome.collectAsStateWithLifecycle()
    val isRefreshingNetwork by viewModel.isRefreshingNetwork.collectAsStateWithLifecycle()
    val privateMedia by viewModel.privateMedia.collectAsStateWithLifecycle()
    val isPrivateUnlocked by viewModel.isPrivateUnlocked.collectAsStateWithLifecycle()
    val audioOutputDevices by viewModel.audioOutputDevices.collectAsStateWithLifecycle()
    val selectedAudioDeviceId by viewModel.selectedAudioDeviceId.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val snowfallTriggerId by viewModel.snowfallTriggerId.collectAsStateWithLifecycle()
    val videoToAudioState by viewModel.videoToAudioState.collectAsStateWithLifecycle()
    val pendingDeleteRequest by viewModel.pendingDeleteRequest.collectAsStateWithLifecycle()
    val pendingManageMediaUris by viewModel.pendingManageMediaUris.collectAsStateWithLifecycle()
    val pendingSharedUrl by viewModel.pendingSharedUrl.collectAsStateWithLifecycle()
    val pendingM3uImport by viewModel.pendingM3uImport.collectAsStateWithLifecycle()
    val pendingStreamChooserUrl by viewModel.pendingStreamChooserUrl.collectAsStateWithLifecycle()
    val launchedExternallyForPlayback by viewModel.launchedExternallyForPlayback.collectAsStateWithLifecycle()
    var showIslandSetupDialog by remember { mutableStateOf(false) }
    var showIslandBasicModeOverlayDialog by remember { mutableStateOf(false) }
    var awaitingBasicModeOverlayGrant by remember { mutableStateOf(false) }
    val islandSettingsLoaded by viewModel.islandSettingsLoaded.collectAsStateWithLifecycle()
    val islandPlaybackPromptSeq by viewModel.islandPlaybackPromptSeq.collectAsStateWithLifecycle()
    val pendingOpenIslandSetup by MainActivity.pendingOpenIslandSetupFlow.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, islandSettingsLoaded, settings, awaitingBasicModeOverlayGrant) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshInstallPermissionOnResume()
                viewModel.refreshOverlayPermissionOnResume()
                if (awaitingBasicModeOverlayGrant) {
                    awaitingBasicModeOverlayGrant = false
                    if (android.provider.Settings.canDrawOverlays(context)) {
                        showIslandSetupDialog = false
                        com.example.player.IslandSetupPrompter.cancelNotification(context)
                        com.example.player.DynamicIslandService.startOrSync(context)
                        com.example.player.IslandKeepAliveService.sync(context, settings)
                        android.widget.Toast.makeText(
                            context,
                            "Dynamic Island is ready",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                } else if (showIslandSetupDialog && android.provider.Settings.canDrawOverlays(context)) {
                    showIslandSetupDialog = false
                    com.example.player.IslandSetupPrompter.cancelNotification(context)
                    com.example.player.DynamicIslandService.startOrSync(context)
                    com.example.player.IslandKeepAliveService.sync(context, settings)
                    android.widget.Toast.makeText(
                        context,
                        "Dynamic Island is ready",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
                if (islandSettingsLoaded && !showIslandSetupDialog) {
                    if (com.example.player.IslandSetupPrompter.tryConsumeForegroundDialog(context, settings)) {
                        showIslandSetupDialog = true
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showFullAudioSheet by remember { mutableStateOf(false) }
    val pendingOpenFromIsland by MainActivity.pendingOpenNowPlayingFlow.collectAsStateWithLifecycle()
    LaunchedEffect(pendingOpenFromIsland) {
        if (pendingOpenFromIsland) {
            MainActivity.consumeOpenNowPlayingRequest()
            showFullAudioSheet = true
        }
    }
    val pendingOpenIslandGuide by MainActivity.pendingOpenIslandGuideFlow.collectAsStateWithLifecycle()
    LaunchedEffect(pendingOpenIslandGuide) {
        if (pendingOpenIslandGuide) {
            MainActivity.consumeOpenIslandGuideRequest()
            navController.navigate(IslandGuideRoute) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(pendingOpenIslandSetup, islandSettingsLoaded) {
        if (pendingOpenIslandSetup && islandSettingsLoaded) {
            MainActivity.consumeOpenIslandSetupRequest()
            if (com.example.player.IslandSetupPrompter.tryConsumeForegroundDialog(context, settings, force = true)) {
                showIslandSetupDialog = true
            }
        }
    }
    val jointMotionCoordinator = com.example.ui.motion.rememberJointMotionCoordinator()
    val audioSessionId by com.example.player.PlaybackService.audioSessionIdFlow.collectAsStateWithLifecycle()
    val reduceMotion = com.example.ui.components.rememberReduceMotionEnabled()
    LaunchedEffect(showFullAudioSheet) {
        jointMotionCoordinator.updateExpanded(showFullAudioSheet)
    }
    var showLaunchSplash by remember { mutableStateOf(true) }
    LaunchedEffect(showLaunchSplash, islandSettingsLoaded, islandPlaybackPromptSeq) {
        if (!showLaunchSplash && islandSettingsLoaded) {
            if (com.example.player.IslandSetupPrompter.tryConsumeForegroundDialog(context, settings)) {
                showIslandSetupDialog = true
            }
        }
    }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showAudioOutputDialog by remember { mutableStateOf(false) }
    var showVideoToAudioDialog by remember { mutableStateOf(false) }
    var draftPlaylistCoverUri by remember { mutableStateOf<String?>(null) }
    var requestedNetworkTabIndex by remember { mutableStateOf<Int?>(null) }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { MainTab.entries.size }
    )

    val audioPermissionName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val videoPermissionName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermissionName) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasVideoPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, videoPermissionName) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            viewModel.scanAudio(notifyCompletion = true)
        } else {
            viewModel.showMessage("Permission denied. Use Pick File to open audio directly.")
        }
    }

    val videoPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasVideoPermission = granted
        if (granted) {
            viewModel.scanVideos(notifyCompletion = true)
        } else {
            viewModel.showMessage("Permission denied. Use Pick File to open videos directly.")
        }
    }

    val allMediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasAudioPermission = results[audioPermissionName] == true ||
            ContextCompat.checkSelfPermission(context, audioPermissionName) == PackageManager.PERMISSION_GRANTED
        hasVideoPermission = results[videoPermissionName] == true ||
            ContextCompat.checkSelfPermission(context, videoPermissionName) == PackageManager.PERMISSION_GRANTED
        if (hasAudioPermission) viewModel.scanAudio()
        if (hasVideoPermission) viewModel.scanVideos()
    }

    val safAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.importAndPlaySafAudio(uri)
        }
    }

    val safVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.importAndPlaySafVideo(uri)
        }
    }

    val safConvertVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.prepareVideoToAudioFromUri(uri)
            showVideoToAudioDialog = true
        }
    }

    val safM3uPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importM3uFileUri(uri)
        }
    }

    val safPrivateAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.importSafToPrivate(uri, isVideo = false)
        }
    }

    val safPrivateVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.importSafToPrivate(uri, isVideo = true)
        }
    }

    val bgPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomBackgroundPhoto(uri)
        }
    }

    val playlistCoverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val imported = viewModel.importPlaylistCover(uri)
                if (imported != null) {
                    draftPlaylistCoverUri = imported
                } else {
                    viewModel.showMessage("Could not load selected cover image.")
                }
            }
        }
    }

    val deleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onMediaDeleteConsentResult(result.resultCode == Activity.RESULT_OK)
    }

    val manageMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.continuePendingDeleteAfterManageMediaPrompt()
    }

    LaunchedEffect(pendingDeleteRequest) {
        val req = pendingDeleteRequest ?: return@LaunchedEffect
        runCatching {
            deleteConsentLauncher.launch(IntentSenderRequest.Builder(req.intentSender).build())
        }.onFailure {
            viewModel.onMediaDeleteConsentResult(false)
        }
    }

    // Automatically scan libraries on launch if permissions are already granted
    LaunchedEffect(Unit) {
        if (hasAudioPermission) viewModel.scanAudio()
        if (hasVideoPermission) viewModel.scanVideos()
    }

    LaunchedEffect(activeVideoRequest, pendingM3uImport, pendingStreamChooserUrl, launchedExternallyForPlayback) {
        if (activeVideoRequest != null || pendingM3uImport != null || pendingStreamChooserUrl != null || launchedExternallyForPlayback) {
            showLaunchSplash = false
        }
    }

    // When cold-launched externally solely for audio/video playback, Back returns to the caller app
    BackHandler(enabled = launchedExternallyForPlayback && activeVideoRequest == null && !showFullAudioSheet) {
        viewModel.clearExternalLaunchFlag()
        (context as? Activity)?.finish()
    }

    LaunchedEffect(pendingSharedUrl) {
        if (pendingSharedUrl == null) return@LaunchedEffect
        showLaunchSplash = false
        showFullAudioSheet = false
        if (activeVideoRequest != null) {
            viewModel.closeVideoPlayer()
        }
        if (navController.currentBackStackEntry?.destination?.hasRoute<DownloadsRoute>() != true) {
            val hasDownloadsInBackStack = runCatching {
                navController.getBackStackEntry<DownloadsRoute>()
                true
            }.getOrDefault(false)
            if (hasDownloadsInBackStack) {
                navController.popBackStack<DownloadsRoute>(inclusive = false)
            } else {
                navController.navigate(DownloadsRoute) {
                    launchSingleTop = true
                }
            }
        }
    }

    // Surface info messages through the Dynamic Top Liquid Glass Pop-up
    LaunchedEffect(uiMessage) {
        val msg = uiMessage ?: return@LaunchedEffect
        val isErr = msg.contains("fail", ignoreCase = true) ||
            msg.contains("error", ignoreCase = true) ||
            msg.contains("unable", ignoreCase = true) ||
            msg.contains("denied", ignoreCase = true) ||
            msg.contains("could not", ignoreCase = true) ||
            msg.contains("valid https", ignoreCase = true)
        activeInfoPopup = TopGlassPopupState(
            message = msg,
            isLoading = false,
            isError = isErr
        )
        performConfirmVibration(context, haptics)
        viewModel.clearUiMessage()
    }

    LaunchedEffect(activeInfoPopup) {
        val current = activeInfoPopup ?: return@LaunchedEffect
        if (!current.isLoading) {
            delay(2700L)
            if (activeInfoPopup == current) {
                activeInfoPopup = null
            }
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(settings.autoCheckUpdates, settings.updateNotificationPrompted) {
        if (settings.autoCheckUpdates && !settings.updateNotificationPrompted) {
            viewModel.markUpdateNotificationPrompted()
            requestNotificationPermissionIfNeeded()
        }
    }

    fun triggerPrivateBiometricUnlock() {
        val activity = context as? FragmentActivity
        if (activity == null) {
            viewModel.showMessage("Touch Lock is unavailable in this window.")
            return
        }
        val manager = BiometricManager.from(activity)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val canAuth = manager.canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            val reason = when (canAuth) {
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                    "No fingerprint or device screen lock enrolled yet."
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                    "Biometric hardware not available on this device."
                else -> "Touch Lock unavailable on this device."
            }
            viewModel.showMessage(reason)
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    viewModel.unlockPrivateFolderWithBiometric()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_CANCELED
                    ) {
                        viewModel.showMessage(errString.toString())
                    }
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Private Folder")
            .setSubtitle("Use fingerprint or device lock")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(promptInfo)
    }

    fun navigateToTab(tab: MainTab) {
        if (navController.currentBackStackEntry?.destination?.hasRoute<MainTabsRoute>() != true) {
            navController.popBackStack<MainTabsRoute>(inclusive = false)
        }
        coroutineScope.launch {
            pagerState.scrollToPage(tab.ordinal)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isSettingsRoute = currentDestination?.hasRoute<SettingsRoute>() == true
    val isDownloadsRoute = currentDestination?.hasRoute<DownloadsRoute>() == true
    val isRunningDownloadsRoute = currentDestination?.hasRoute<RunningDownloadsRoute>() == true
    val isPrivateFolderRoute = currentDestination?.hasRoute<PrivateFolderRoute>() == true
    val isIslandGuideRoute = currentDestination?.hasRoute<IslandGuideRoute>() == true
    val isSubScreen = isSettingsRoute || isDownloadsRoute || isRunningDownloadsRoute || isPrivateFolderRoute || isIslandGuideRoute
    val selectedTab by remember {
        derivedStateOf { MainTab.entries[pagerState.currentPage.coerceIn(0, MainTab.entries.lastIndex)] }
    }
    val pageOffsetFloat = pagerState.currentPage.toFloat()

    val showMiniPlayer = hasMiniPlayerTrack && !isSubScreen && activeVideoRequest == null
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomPaddingForLists = navBarInset + (if (showMiniPlayer) 176.dp else 108.dp)

    val customBgFile = remember(settings.customBackgroundPath) {
        settings.customBackgroundPath
            ?.let(::File)
            ?.takeIf { it.exists() }
    }
    val rootBgBrush = remember(palette.backgroundGradient) {
        Brush.linearGradient(palette.backgroundGradient)
    }

    val isVideoPlayerOpen = activeVideoRequest != null

    CompositionLocalProvider(LocalGlassOverlayTracker provides overlayTracker) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isVideoPlayerOpen) {
                        Modifier.background(Color.Black)
                    } else {
                        Modifier.background(rootBgBrush)
                    }
                )
        ) {
            val shouldBlurBackdrop = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
                overlayTracker.activeOverlayCount > 0 &&
                !isVideoPlayerOpen &&
                !reduceMotion
            val backdropBlurRadius = when {
                !shouldBlurBackdrop -> 0.dp
                showFullAudioSheet && hasMiniPlayerTrack -> 24.dp
                else -> 16.dp
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .let { base ->
                        if (backdropBlurRadius > 0.dp) {
                            base.blur(backdropBlurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                        } else {
                            base
                        }
                    }
                    .then(
                        if (isVideoPlayerOpen) {
                            Modifier
                                .drawWithContent { /* Suppress underlying screens while player is open */ }
                                .clearAndSetSemantics { }
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach {
                                                it.consume()
                                            }
                                        }
                                    }
                                }
                        } else {
                            Modifier
                        }
                    )
            ) {
                if (customBgFile != null) {
                    val customBgRequest = remember(customBgFile) {
                        ImageRequest.Builder(context)
                            .data(customBgFile)
                            .size(1080, 1920)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = customBgRequest,
                        contentDescription = "Custom Player Background",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.background.copy(alpha = if (palette.isDark) 0.56f else 0.50f))
                    )
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        val navSlideSpec = remember {
                            spring<IntOffset>(
                                dampingRatio = 0.88f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        }
                        NavHost(
                            navController = navController,
                            startDestination = MainTabsRoute,
                            enterTransition = { slideInHorizontally(navSlideSpec) { it } + fadeIn(tween(260)) },
                            exitTransition = { slideOutHorizontally(navSlideSpec) { -it / 4 } + fadeOut(tween(200)) },
                            popEnterTransition = { slideInHorizontally(navSlideSpec) { -it / 4 } + fadeIn(tween(260)) },
                            popExitTransition = { slideOutHorizontally(navSlideSpec) { it } + fadeOut(tween(240)) },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable<MainTabsRoute> {
                                BackHandler(enabled = pagerState.currentPage != 0) {
                                    navigateToTab(MainTab.HOME)
                                }

                                var prevTabOrdinal by remember { mutableIntStateOf(selectedTab.ordinal) }
                                val tabAlpha = remember { Animatable(1f) }
                                val tabSlidePx = remember { Animatable(0f) }
                                val tabSlideDistancePx = with(LocalDensity.current) { 24.dp.toPx() }
                                LaunchedEffect(selectedTab.ordinal, reduceMotion) {
                                    val direction = when {
                                        selectedTab.ordinal > prevTabOrdinal -> 1f
                                        selectedTab.ordinal < prevTabOrdinal -> -1f
                                        else -> 0f
                                    }
                                    prevTabOrdinal = selectedTab.ordinal
                                    if (reduceMotion || direction == 0f) {
                                        tabAlpha.snapTo(1f)
                                        tabSlidePx.snapTo(0f)
                                    } else {
                                        tabAlpha.snapTo(0f)
                                        tabSlidePx.snapTo(direction * tabSlideDistancePx)
                                        launch {
                                            tabAlpha.animateTo(1f, tween(durationMillis = 200, easing = FastOutSlowInEasing))
                                        }
                                        launch {
                                            tabSlidePx.animateTo(0f, tween(durationMillis = 200, easing = FastOutSlowInEasing))
                                        }
                                    }
                                }

                                HorizontalPager(
                                    state = pagerState,
                                    userScrollEnabled = false,
                                    beyondViewportPageCount = 0,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            alpha = tabAlpha.value
                                            translationX = tabSlidePx.value
                                        }
                                ) { pageIndex ->
                                    when (MainTab.entries[pageIndex]) {
                                        MainTab.HOME -> HomeScreen(
                                            musicCount = audioTracks.size,
                                            videoCount = videos.size,
                                            streamCount = savedStreams.size,
                                            activeDownloadCount = activeDownloadCount,
                                            recentAudioArtworkUri = recentAudioInfo.first,
                                            recentAudioTitle = recentAudioInfo.second,
                                            isTabVisible = selectedTab == MainTab.HOME && !isSubScreen && activeVideoRequest == null,
                                            isRefreshing = isRefreshingHome,
                                            recentVideos = recentVideoProgress,
                                            favoriteTracks = favoriteTracks,
                                            recentStreams = recentStreams,
                                            allTracks = audioTracks,
                                            allVideos = videos,
                                            recentAudioTracks = recentAudioTracks,
                                            savedStreams = savedStreams,
                                            streamPlaylists = streamPlaylists,
                                            xtreamServerCount = xtreamServers.size,
                                            onNavigateNetworkSection = { tabIndex ->
                                                requestedNetworkTabIndex = tabIndex
                                                navigateToTab(MainTab.NETWORK)
                                            },
                                            onPlayTrack = { track ->
                                                requestNotificationPermissionIfNeeded()
                                                val idx = audioTracks.indexOfFirst { it.uri == track.uri }
                                                if (idx >= 0) {
                                                    viewModel.playAudioQueue(audioTracks, idx)
                                                } else {
                                                    viewModel.playAudioQueue(listOf(track), 0)
                                                }
                                            },
                                            onPlayVideo = { video -> viewModel.openVideo(video) },
                                            onPlayPlaylistChannel = { ch ->
                                                val eng = runCatching { PlaybackEngine.valueOf(ch.preferredEngine) }
                                                    .getOrDefault(settings.defaultNetworkEngine)
                                                viewModel.playNetworkStream(ch.url, ch.name, eng, false)
                                            },
                                            onToggleDarkWhite = {
                                                val next = if (palette.isDark) AppThemeMode.WHITE else AppThemeMode.DARK
                                                viewModel.setThemeMode(next)
                                            },
                                            onOpenSettings = { navController.navigate(SettingsRoute) },
                                            onOpenDownloads = {
                                                navController.navigate(DownloadsRoute) {
                                                    launchSingleTop = true
                                                }
                                            },
                                            onOpenRunningDownloads = {
                                                navController.navigate(RunningDownloadsRoute) {
                                                    launchSingleTop = true
                                                }
                                            },
                                            onOpenVideoToAudio = {
                                                viewModel.resetVideoToAudio()
                                                showVideoToAudioDialog = true
                                            },
                                            onOpenAudioOutput = {
                                                viewModel.refreshAudioDevices()
                                                showAudioOutputDialog = true
                                            },
                                            onOpenSleepTimer = { showSleepTimerDialog = true },
                                            onNavigateTab = ::navigateToTab,
                                            onRefresh = {
                                                viewModel.refreshHomeAndLibraries(hasAudioPermission, hasVideoPermission)
                                            },
                                            onPickAudioSaf = { safAudioPicker.launch(arrayOf("audio/*")) },
                                            onPickVideoSaf = { safVideoPicker.launch(arrayOf("video/*")) },
                                            onResumeVideo = { progress ->
                                                viewModel.openVideoByUri(
                                                    uri = progress.mediaUri,
                                                    title = progress.title,
                                                    startPosMs = progress.positionMs
                                                )
                                            },
                                            onPlayFavorite = { queue, index ->
                                                requestNotificationPermissionIfNeeded()
                                                viewModel.playAudioQueue(queue, index)
                                            },
                                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                                            onShareTrack = { track ->
                                                ShareUtils.shareMedia(context, track.title, track.uri, track.mimeType)
                                            },
                                            onPlayStream = { stream ->
                                                val engine = runCatching { PlaybackEngine.valueOf(stream.preferredEngine) }
                                                    .getOrDefault(settings.defaultNetworkEngine)
                                                viewModel.playNetworkStream(stream.url, stream.name, engine, false)
                                            },
                                            onShareStream = { stream ->
                                                ShareUtils.shareStream(context, stream.name, stream.url)
                                            },
                                            onEditStream = { id, name, url, engine ->
                                                viewModel.editNetworkStream(id, name, url, engine)
                                            },
                                            onDeleteStream = { viewModel.deleteNetworkStream(it) },
                                            contentBottomPadding = bottomPaddingForLists
                                        )

                                        MainTab.MUSIC -> MusicScreen(
                                            tracks = audioTracks,
                                            albums = albums,
                                            artists = artists,
                                            folders = musicFolders,
                                            recentTracks = recentAudioTracks,
                                            playlists = playlists,
                                            favorites = favoriteTracks,
                                            favoriteUris = favoriteUris,
                                            activeTrackUri = activeTrackUri,
                                            hasAudioPermission = hasAudioPermission,
                                            isScanning = isScanningAudio,
                                            sortField = settings.musicSortField,
                                            sortAscending = settings.musicSortAscending,
                                            draftPlaylistCoverUri = draftPlaylistCoverUri,
                                            onPickPlaylistCover = {
                                                playlistCoverPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            onSetDraftPlaylistCover = { draftPlaylistCoverUri = it },
                                            onChangeSort = { field, asc -> viewModel.setMusicSort(field, asc) },
                                            onRequestAudioPermission = { audioPermissionLauncher.launch(audioPermissionName) },
                                            onRefreshAudio = { viewModel.scanAudio(notifyCompletion = true) },
                                            onPickSafAudio = { safAudioPicker.launch(arrayOf("audio/*")) },
                                            onPlayQueue = { queue, index ->
                                                requestNotificationPermissionIfNeeded()
                                                viewModel.playAudioQueue(queue, index)
                                            },
                                            onPlayPlaylist = { pl, index ->
                                                requestNotificationPermissionIfNeeded()
                                                viewModel.playPlaylist(pl, index)
                                            },
                                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                                            onShareTrack = { track ->
                                                ShareUtils.shareMedia(context, track.title, track.uri, track.mimeType)
                                            },
                                            onHideTrackToPrivate = { viewModel.hideAudioToPrivate(it) },
                                            onHideTracksToPrivate = { viewModel.hideAudioTracksToPrivate(it) },
                                            onDeleteTracks = { viewModel.requestDeleteAudioTracks(it) },
                                            onCreatePlaylist = { name, coverUri -> viewModel.createPlaylist(name, coverUri) },
                                            onEditPlaylist = { id, name, coverUri -> viewModel.editPlaylist(id, name, coverUri) },
                                            onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                            onAddTrackToPlaylist = { plId, track -> viewModel.addTrackToPlaylist(plId, track) },
                                            onAddTracksToPlaylist = { plId, tracksList -> viewModel.addTracksToPlaylist(plId, tracksList) },
                                            onRemoveTrackFromPlaylist = { plId, uri -> viewModel.removeTrackFromPlaylist(plId, uri) },
                                            onRemoveTracksFromPlaylist = { plId, uris -> viewModel.removeTracksFromPlaylist(plId, uris) },
                                            contentBottomPadding = bottomPaddingForLists,
                                            isGridView = settings.musicGridView,
                                            onToggleGridView = { viewModel.setMusicGridView(!settings.musicGridView) }
                                        )

                                        MainTab.VIDEOS -> VideosScreen(
                                            videos = videos,
                                            folders = videoFolders,
                                            recentVideos = recentVideoProgress,
                                            hasVideoPermission = hasVideoPermission,
                                            isScanning = isScanningVideos,
                                            sortField = settings.videoSortField,
                                            sortAscending = settings.videoSortAscending,
                                            onChangeSort = { field, asc -> viewModel.setVideoSort(field, asc) },
                                            onRequestVideoPermission = { videoPermissionLauncher.launch(videoPermissionName) },
                                            onRefreshVideos = { viewModel.scanVideos(notifyCompletion = true) },
                                            onPickSafVideo = { safVideoPicker.launch(arrayOf("video/*")) },
                                            onOpenVideo = { viewModel.openVideo(it) },
                                            onResumeRecentVideo = { progress ->
                                                viewModel.openVideoByUri(
                                                    uri = progress.mediaUri,
                                                    title = progress.title,
                                                    startPosMs = progress.positionMs
                                                )
                                            },
                                            onShareVideo = { video ->
                                                ShareUtils.shareMedia(context, video.title, video.uri, video.mimeType)
                                            },
                                            onHideVideoToPrivate = { viewModel.hideVideoToPrivate(it) },
                                            onHideVideosToPrivate = { viewModel.hideVideosToPrivate(it) },
                                            onDeleteVideos = { viewModel.requestDeleteVideos(it) },
                                            onExtractAudio = { video ->
                                                viewModel.prepareVideoToAudioFromVideo(video)
                                                showVideoToAudioDialog = true
                                            },
                                            contentBottomPadding = bottomPaddingForLists
                                        )

                                        MainTab.NETWORK -> NetworkScreen(
                                            savedStreams = savedStreams,
                                            recentStreams = recentStreams,
                                            streamPlaylists = streamPlaylists,
                                            xtreamServers = xtreamServers,
                                            xtreamState = xtreamState,
                                            defaultEngine = settings.defaultNetworkEngine,
                                            isImportingM3u = isImportingM3u,
                                            isRefreshing = isRefreshingNetwork,
                                            onRefreshAll = { viewModel.refreshNetworkPlaylistsAndStreams() },
                                            onPlayStreamUrl = { url, name, engine, save, ua, ref ->
                                                viewModel.playNetworkStream(url, name, engine, save, ua, ref)
                                            },
                                            onSaveStreamOnly = { url, name, engine ->
                                                viewModel.saveStreamOnly(url, name, engine)
                                            },
                                            onEditStream = { id, name, url, engine ->
                                                viewModel.editNetworkStream(id, name, url, engine)
                                            },
                                            onDeleteStream = { viewModel.deleteNetworkStream(it) },
                                            onDeleteStreams = { viewModel.deleteNetworkStreams(it) },
                                            onCreateStreamPlaylist = { viewModel.createStreamPlaylist(it) },
                                            onEditStreamPlaylist = { id, name, sourceUrl, refresh ->
                                                viewModel.editStreamPlaylist(id, name, sourceUrl, refresh)
                                            },
                                            onDeleteStreamPlaylist = { viewModel.deleteStreamPlaylist(it) },
                                            onDeleteStreamPlaylists = { viewModel.deleteStreamPlaylists(it) },
                                            onRefreshStreamPlaylist = { viewModel.refreshStreamPlaylist(it) },
                                            onAddStreamToPlaylist = { plId, name, url, engine ->
                                                viewModel.addStreamToPlaylist(plId, name, url, engine)
                                            },
                                            onDeleteStreamPlaylistItem = { viewModel.deleteStreamPlaylistItem(it) },
                                            onDeleteStreamPlaylistItems = { viewModel.deleteStreamPlaylistItems(it) },
                                            onImportM3uUrl = { name, url, engine ->
                                                viewModel.importM3uPlaylistFromUrl(name, url, engine)
                                            },
                                            onPickM3uFile = {
                                                safM3uPicker.launch(
                                                    arrayOf(
                                                        "audio/x-mpegurl",
                                                        "application/vnd.apple.mpegurl",
                                                        "text/plain",
                                                        "*/*"
                                                    )
                                                )
                                            },
                                            onConnectXtreamServer = { name, url, user, pass ->
                                                viewModel.connectAndSaveXtreamServer(name, url, user, pass)
                                            },
                                            onConnectSavedXtream = { viewModel.connectSavedXtreamServer(it) },
                                            onEditXtreamServer = { id, name, url, user, pass, reconnect ->
                                                viewModel.editXtreamServer(id, name, url, user, pass, reconnect)
                                            },
                                            onDeleteXtreamServer = { viewModel.deleteXtreamServer(it) },
                                            onDeleteXtreamServers = { viewModel.deleteXtreamServers(it) },
                                            onSwitchXtreamContentType = { viewModel.switchXtreamContentType(it) },
                                            onRefreshXtreamSection = { viewModel.refreshXtreamSection() },
                                            onSelectXtreamCategory = { viewModel.selectXtreamCategory(it) },
                                            onSearchXtreamQuery = { viewModel.updateXtreamSearchQuery(it) },
                                            onToggleXtreamLiveFormat = { viewModel.toggleXtreamLiveFormat() },
                                            onOpenXtreamSeries = { viewModel.openXtreamSeries(it) },
                                            onCloseXtreamSeries = { viewModel.closeXtreamSeries() },
                                            onDisconnectXtreamServer = { viewModel.disconnectXtreamServer() },
                                            onPlayXtreamStream = { name, url ->
                                                viewModel.playXtreamStream(name, url)
                                            },
                                            onOpenDownloads = { navController.navigate(DownloadsRoute) },
                                            onShareStream = { name, url ->
                                                ShareUtils.shareStream(context, name, url)
                                            },
                                            requestedTabIndex = requestedNetworkTabIndex,
                                            onConsumeRequestedTab = { requestedNetworkTabIndex = null },
                                            contentBottomPadding = bottomPaddingForLists
                                        )
                                    }
                                }
                            }

                            composable<DownloadsRoute> {
                                val downloads by viewModel.downloads.collectAsStateWithLifecycle()
                                val downloadSpeeds by viewModel.downloadSpeeds.collectAsStateWithLifecycle()
                                DownloadsScreen(
                                    downloads = downloads,
                                    inspectedMedia = inspectedMedia,
                                    isInspecting = isInspectingDownload,
                                    isStartingDownload = isStartingDownload,
                                    inspectError = inspectError,
                                    serverBaseUrl = settings.downloaderServerUrl,
                                    downloadSpeeds = downloadSpeeds,
                                    pendingSharedUrl = pendingSharedUrl,
                                    onConsumePendingSharedUrl = { viewModel.consumePendingSharedUrl() },
                                    onBack = { navController.popBackStack() },
                                    onOpenRunningDownloads = {
                                        navController.navigate(RunningDownloadsRoute) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onFetchMedia = { viewModel.fetchMediaInfo(it) },
                                    onClearInspected = { viewModel.clearInspectedMedia() },
                                    onSaveServerUrl = { viewModel.saveDownloaderServerUrl(it) },
                                    onStartDownload = { info, opt ->
                                        requestNotificationPermissionIfNeeded()
                                        viewModel.startDownload(info, opt)
                                    },
                                    onPauseDownload = { viewModel.pauseDownload(it) },
                                    onResumeDownload = {
                                        requestNotificationPermissionIfNeeded()
                                        viewModel.resumeDownload(it)
                                    },
                                    onCancelDownload = { viewModel.cancelDownload(it) },
                                    onDeleteDownload = { viewModel.deleteDownload(it) },
                                    onClearFinishedHistory = { viewModel.clearFinishedDownloads() },
                                    onPlayDownloadedItem = { item ->
                                        if (item.mediaType == com.example.model.DownloadMediaType.AUDIO.name) {
                                            requestNotificationPermissionIfNeeded()
                                        }
                                        viewModel.playDownloadedItem(item)
                                    },
                                    onShareDownload = { item ->
                                        val shareUri = item.localUri
                                        if (!shareUri.isNullOrBlank()) {
                                            ShareUtils.shareMedia(
                                                context = context,
                                                title = item.title,
                                                uriString = shareUri,
                                                mimeType = item.mimeType
                                            )
                                        } else {
                                            viewModel.showMessage("Download file is not available to share yet.")
                                        }
                                    }
                                )
                            }

                            composable<RunningDownloadsRoute> {
                                val downloads by viewModel.downloads.collectAsStateWithLifecycle()
                                val downloadSpeeds by viewModel.downloadSpeeds.collectAsStateWithLifecycle()
                                RunningDownloadsScreen(
                                    downloads = downloads,
                                    downloadSpeeds = downloadSpeeds,
                                    onBack = { navController.popBackStack() },
                                    onPauseDownload = { viewModel.pauseDownload(it) },
                                    onResumeDownload = {
                                        requestNotificationPermissionIfNeeded()
                                        viewModel.resumeDownload(it)
                                    },
                                    onCancelDownload = { viewModel.cancelDownload(it) }
                                )
                            }

                            composable<PrivateFolderRoute> {
                                PrivateFolderScreen(
                                    hasLockConfigured = !settings.privatePinHash.isNullOrBlank(),
                                    lockType = settings.privateLockType,
                                    touchLockEnabled = settings.privateTouchLockEnabled,
                                    securityQuestion = settings.privateSecurityQuestion,
                                    isUnlocked = isPrivateUnlocked,
                                    items = privateMedia,
                                    onBack = { navController.popBackStack() },
                                    onSetupLock = { type, secret, q, a ->
                                        viewModel.setupPrivateLock(type, secret, q, a)
                                    },
                                    onUnlockWithSecret = { viewModel.unlockPrivateFolder(it) },
                                    onUnlockWithBiometric = { triggerPrivateBiometricUnlock() },
                                    onToggleTouchLock = { viewModel.setPrivateTouchLockEnabled(it) },
                                    onResetLockWithAnswer = { ans, newType, newSecret ->
                                        viewModel.resetPrivatePinWithSecurityAnswer(ans, newSecret, newType)
                                    },
                                    onLockFolder = { viewModel.lockPrivateFolder() },
                                    onImportAudio = { safPrivateAudioPicker.launch(arrayOf("audio/*")) },
                                    onImportVideo = { safPrivateVideoPicker.launch(arrayOf("video/*")) },
                                    onPlayItem = { item ->
                                        if (item.mediaType == "AUDIO") {
                                            requestNotificationPermissionIfNeeded()
                                        }
                                        viewModel.playPrivateItem(item)
                                    },
                                    onShareItem = { item ->
                                        ShareUtils.shareMedia(context, item.title, item.uri, item.mimeType)
                                    },
                                    onUnhideItem = { viewModel.unhidePrivateMedia(it) }
                                )
                            }

                            composable<SettingsRoute> {
                                SettingsScreen(
                                    settings = settings,
                                    onBack = { navController.popBackStack() },
                                    onChangeThemeMode = { viewModel.setThemeMode(it) },
                                    onChangeBackgroundPreset = { viewModel.setBackgroundPreset(it) },
                                    onChangeAccentPreset = { viewModel.setAccentPreset(it) },
                                    onChangeCustomAccentHex = { viewModel.setCustomAccentHex(it) },
                                    onPickBackgroundPhoto = {
                                        bgPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onClearBackgroundPhoto = { viewModel.setCustomBackgroundPhoto(null) },
                                    onChangeNetworkEngine = { viewModel.setDefaultNetworkEngine(it) },
                                    onChangeDefaultSpeed = { viewModel.setDefaultVideoSpeed(it) },
                                    onToggleResumeVideo = { viewModel.setResumeVideoPlayback(it) },
                                    onToggleResumeAudio = { viewModel.setResumeAudioPlayback(it) },
                                    onToggleVideoBackgroundPlay = { viewModel.setVideoBackgroundPlay(it) },
                                    onToggleAutoPlayNext = { viewModel.setAutoPlayNextAudio(it) },
                                    onToggleGestureControls = { viewModel.setGestureControlsEnabled(it) },
                                    onToggleVlcHwAccel = { viewModel.setVlcHardwareAcceleration(it) },
                                    onOpenAudioOutput = {
                                        viewModel.refreshAudioDevices()
                                        showAudioOutputDialog = true
                                    },
                                    onOpenSleepTimer = { showSleepTimerDialog = true },
                                    onRescanLibraries = {
                                        if (hasAudioPermission) viewModel.scanAudio(notifyCompletion = true)
                                        if (hasVideoPermission) viewModel.scanVideos(notifyCompletion = true)
                                        if (!hasAudioPermission || !hasVideoPermission) {
                                            val perms = arrayOf(audioPermissionName, videoPermissionName).distinct().toTypedArray()
                                            allMediaPermissionLauncher.launch(perms)
                                        }
                                    },
                                    appUpdateState = appUpdateState,
                                    onSaveUpdateUrl = { viewModel.setUpdateManifestUrl(it) },
                                    onToggleAutoCheckUpdates = { enabled ->
                                        if (enabled) {
                                            requestNotificationPermissionIfNeeded()
                                        }
                                        viewModel.setAutoCheckUpdates(enabled)
                                    },
                                    onToggleSnowfallOnRefresh = { viewModel.setSnowfallOnRefresh(it) },
                                    onToggleDynamicIsland = { viewModel.setDynamicIslandEnabled(it) },
                                    onChangeDynamicIslandMode = { viewModel.setDynamicIslandMode(it) },
                                    onChangeDynamicIslandSizePercent = { viewModel.setDynamicIslandSizePercent(it) },
                                    onChangeDynamicIslandTopOffsetDp = { viewModel.setDynamicIslandTopOffsetDp(it) },
                                    onToggleDynamicIslandHideInLandscape = { viewModel.setDynamicIslandHideInLandscape(it) },
                                    onToggleDynamicIslandKeepAlive = { viewModel.setDynamicIslandKeepAliveEnabled(it) },
                                    onOpenIslandGuide = {
                                        navController.navigate(IslandGuideRoute) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onResetIslandPrompts = { viewModel.resetDynamicIslandPrompts() },
                                    onCheckForUpdates = { url ->
                                        requestNotificationPermissionIfNeeded()
                                        viewModel.checkForUpdates(manual = true, overrideUrl = url)
                                    },
                                    onCopiedUpdateTemplate = { viewModel.showMessage("Copied version.json template") }
                                )
                            }

                            composable<IslandGuideRoute> {
                                com.example.ui.screens.IslandSetupGuideScreen(
                                    onBack = { navController.popBackStack() },
                                    aboveStatusBarEnabled = settings.dynamicIslandAboveStatusBar,
                                    onToggleAboveStatusBar = { enabled ->
                                        viewModel.setDynamicIslandAboveStatusBar(enabled)
                                    },
                                    onUseBasicMode = {
                                        if (android.provider.Settings.canDrawOverlays(context)) {
                                            com.example.player.DynamicIslandService.startOrSync(context)
                                            navController.popBackStack()
                                        } else {
                                            showIslandBasicModeOverlayDialog = true
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // AUMS: Genuine SharedTransitionLayout unifying Mini Player <-> Full Music Player
            // Both states share one timeline, one SharedTransitionScope, and deterministic keys.
            // Bottom nav bar and mini player share ONE bottom-anchored Column so they never overlap.
            if (activeVideoRequest == null) {
                val playerExpanded = hasMiniPlayerTrack && showFullAudioSheet
                @OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
                androidx.compose.animation.SharedTransitionLayout(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val sharedScope = this
                    androidx.compose.animation.AnimatedContent(
                        targetState = playerExpanded,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                            } else {
                                fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(tween(200, easing = FastOutSlowInEasing))
                            }
                        },
                        label = "aumsSharedPlayerMorph",
                        modifier = Modifier.fillMaxSize()
                    ) { expanded ->
                        val animVisScope = this
                        CompositionLocalProvider(
                            com.example.ui.motion.LocalAumsSharedScope provides sharedScope,
                            com.example.ui.motion.LocalAumsAnimatedVisibilityScope provides animVisScope
                        ) {
                            if (!expanded) {
                                val navVisibleInCollapsed = !isSubScreen && activeVideoRequest == null
                                val miniVisibleInCollapsed = hasMiniPlayerTrack && !isSubScreen && activeVideoRequest == null
                                if (navVisibleInCollapsed || miniVisibleInCollapsed) {
                                    val bottomFadeBrush = remember(palette.background) {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                palette.background.copy(alpha = 0.92f)
                                            )
                                        )
                                    }
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        // Static non-interactive fade backdrop drawn behind the stack (never pushes the bar up)
                                        if (navVisibleInCollapsed) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .height(navBarInset + if (miniVisibleInCollapsed) 168.dp else 96.dp)
                                                    .background(bottomFadeBrush)
                                            )
                                        }
                                        // Single bottom-anchored Column: mini player + 8dp gap + bottom bar
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .windowInsetsPadding(WindowInsets.navigationBars)
                                                .padding(bottom = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            if (miniVisibleInCollapsed) {
                                                val audioState by viewModel.audioPlaybackState.collectAsStateWithLifecycle()
                                                AudioMiniPlayerBar(
                                                    playbackState = audioState,
                                                    onExpand = { showFullAudioSheet = true },
                                                    onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
                                                    onNext = {
                                                        jointMotionCoordinator.signalTrackAction(
                                                            com.example.ui.motion.AumsTrackDirection.NEXT
                                                        )
                                                        viewModel.audioController.next()
                                                    },
                                                    onReturnToVideo = { viewModel.returnBackgroundVideoToPlayer() }
                                                )
                                                if (navVisibleInCollapsed) {
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                }
                                            }
                                            if (navVisibleInCollapsed) {
                                                GlassBottomNavBar(
                                                    selectedTab = selectedTab,
                                                    onSelectTab = ::navigateToTab,
                                                    onLongPressHome = { navController.navigate(PrivateFolderRoute) },
                                                    pageOffsetFloat = pageOffsetFloat,
                                                    applyBottomPadding = false
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                val audioState by viewModel.audioPlaybackState.collectAsStateWithLifecycle()
                                val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
                                val currentTrack = audioState.currentTrack
                                MusicPlayerSheet(
                                    state = audioState,
                                    isFavorite = currentTrack != null && favoriteUris.contains(currentTrack.uri),
                                    sleepTimerState = sleepTimerState,
                                    hasCustomAudioOutput = selectedAudioDeviceId != null,
                                    equalizerState = equalizerState,
                                    audioSessionId = audioSessionId,
                                    coordinator = jointMotionCoordinator,
                                    onDismiss = { showFullAudioSheet = false },
                                    onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
                                    onNext = {
                                        jointMotionCoordinator.signalTrackAction(
                                            com.example.ui.motion.AumsTrackDirection.NEXT
                                        )
                                        viewModel.audioController.next()
                                    },
                                    onPrevious = {
                                        jointMotionCoordinator.signalTrackAction(
                                            com.example.ui.motion.AumsTrackDirection.PREVIOUS
                                        )
                                        viewModel.audioController.previous()
                                    },
                                    onSeekTo = { viewModel.audioController.seekTo(it) },
                                    onToggleShuffle = { viewModel.audioController.toggleShuffle() },
                                    onCycleRepeat = { viewModel.audioController.cycleRepeatMode() },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onShareTrack = { track ->
                                        ShareUtils.shareMedia(context, track.title, track.uri, track.mimeType)
                                    },
                                    onOpenAudioOutput = {
                                        viewModel.refreshAudioDevices()
                                        showAudioOutputDialog = true
                                    },
                                    onOpenSleepTimer = { showSleepTimerDialog = true },
                                    onReturnToVideo = { viewModel.returnBackgroundVideoToPlayer() },
                                    onChangeSpeed = { viewModel.setAudioPlaybackSpeed(it) },
                                    onSelectQueueIndex = { viewModel.skipAudioQueueIndex(it) },
                                    onSetEqualizerEnabled = { viewModel.setEqualizerEnabled(it) },
                                    onSetEqualizerBand = { bandIdx, levelMb -> viewModel.setEqualizerBandLevel(bandIdx, levelMb) },
                                    onSelectEqualizerPreset = { viewModel.selectEqualizerPreset(it) }
                                )
                            }
                        }
                    }
                }
            }

            if (activeVideoRequest == null) {
                SnowfallOverlay(
                    triggerId = snowfallTriggerId,
                    isRefreshing = isRefreshingHome || isRefreshingNetwork || isScanningAudio || isScanningVideos || isImportingM3u,
                    enabled = settings.snowfallOnRefresh,
                    isDarkTheme = palette.isDark,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Top Floating Liquid Glass Pop-up System matching reference video
            if (!showLaunchSplash && activeVideoRequest == null) {
                val resolvedTopPopup: TopGlassPopupState? = when {
                    appUpdateState is AppUpdateUiState.Checking ->
                        TopGlassPopupState("Checking for updates...", isLoading = true)
                    isRefreshingHome ->
                        TopGlassPopupState("Refreshing library...", isLoading = true)
                    isRefreshingNetwork ->
                        TopGlassPopupState("Refreshing streams & playlists...", isLoading = true)
                    isImportingM3u ->
                        TopGlassPopupState("Importing M3U playlist...", isLoading = true)
                    isScanningAudio ->
                        TopGlassPopupState("Scanning music library...", isLoading = true)
                    isScanningVideos ->
                        TopGlassPopupState("Scanning video library...", isLoading = true)
                    else -> activeInfoPopup
                }
                LiquidGlassTopPopup(
                    popupState = resolvedTopPopup,
                    onDismiss = { activeInfoPopup = null },
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }

            // Fullscreen Video & Network Stream Player
            activeVideoRequest?.let { videoReq ->
                androidx.compose.runtime.key(videoReq.uri) {
                    val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .zIndex(10f)
                    ) {
                        VideoPlayerScreen(
                            request = videoReq,
                            defaultSpeed = settings.defaultVideoSpeed,
                            vlcHwAccel = settings.vlcHardwareAcceleration,
                            gestureControlsEnabled = settings.gestureControlsEnabled,
                            resumePlaybackEnabled = settings.resumeVideoPlayback,
                            backgroundPlayEnabled = settings.videoBackgroundPlay,
                            selectedAudioDeviceId = selectedAudioDeviceId,
                            sleepTimerState = sleepTimerState,
                            sleepStopEvents = viewModel.sleepStopEvents,
                            onSaveProgress = { uri, title, isStream, pos, dur ->
                                viewModel.saveVideoProgress(uri, title, isStream, pos, dur)
                            },
                            onStreamStatus = { url, name, engine, error ->
                                viewModel.recordStreamStatus(url, name, engine, error)
                            },
                            onSwitchToBackground = { posMs, speed ->
                                requestNotificationPermissionIfNeeded()
                                viewModel.switchVideoToBackgroundAudio(videoReq, posMs, speed)
                            },
                            onShareVideo = { uri, title ->
                                ShareUtils.shareMedia(context, title, uri, "video/*")
                            },
                            onOpenAudioOutput = {
                                viewModel.refreshAudioDevices()
                                showAudioOutputDialog = true
                            },
                            onOpenSleepTimer = { showSleepTimerDialog = true },
                            onSaveStream = {
                                val err = viewModel.saveStreamOnly(
                                    rawUrl = videoReq.uri,
                                    rawName = videoReq.title,
                                    engine = videoReq.preferredEngine
                                )
                                if (err != null) viewModel.showMessage(err)
                            },
                            onClose = {
                                val shouldFinish = launchedExternallyForPlayback
                                viewModel.clearExternalLaunchFlag()
                                viewModel.closeVideoPlayer()
                                if (shouldFinish) {
                                    (context as? Activity)?.finish()
                                }
                            }
                        )
                    }
                }
            }

            if (showSleepTimerDialog) {
                val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
                SleepTimerDialog(
                    state = sleepTimerState,
                    onSelectMinutes = { viewModel.startSleepTimer(it) },
                    onSelectEndOfTrack = { viewModel.setSleepTimerEndOfTrack() },
                    onCancelTimer = { viewModel.cancelSleepTimer() },
                    onDismiss = { showSleepTimerDialog = false }
                )
            }

            if (showAudioOutputDialog) {
                AudioOutputDialog(
                    devices = audioOutputDevices,
                    selectedDeviceId = selectedAudioDeviceId,
                    onSelectDevice = { viewModel.selectAudioOutputDevice(it) },
                    onRefresh = { viewModel.refreshAudioDevices() },
                    onDismiss = { showAudioOutputDialog = false }
                )
            }

            if (showVideoToAudioDialog) {
                VideoToAudioDialog(
                    state = videoToAudioState,
                    videos = videos,
                    onPickVideoFile = { safConvertVideoPicker.launch(arrayOf("video/*")) },
                    onSelectVideo = { viewModel.prepareVideoToAudioFromVideo(it) },
                    onUpdateOutputName = { viewModel.updateVideoToAudioOutputName(it) },
                    onSelectFormat = { viewModel.selectVideoToAudioFormat(it) },
                    onStartConvert = { viewModel.startVideoToAudioConversion(hasAudioPermission) },
                    onCancelConvert = { viewModel.cancelVideoToAudioConversion() },
                    onPlayResult = { res ->
                        requestNotificationPermissionIfNeeded()
                        viewModel.playConvertedAudio(res)
                        showVideoToAudioDialog = false
                    },
                    onShareResult = { res ->
                        ShareUtils.shareMedia(
                            context = context,
                            title = res.displayName,
                            uriString = res.outputUri,
                            mimeType = res.format.mimeType
                        )
                    },
                    onConvertAnother = { viewModel.resetVideoToAudio() },
                    onDismiss = { showVideoToAudioDialog = false }
                )
            }

            if (appUpdateState is AppUpdateUiState.UpdateAvailable ||
                appUpdateState is AppUpdateUiState.Downloading ||
                appUpdateState is AppUpdateUiState.ReadyToInstall ||
                appUpdateState is AppUpdateUiState.Error
            ) {
                AppUpdateDialog(
                    state = appUpdateState,
                    onStartDownload = { viewModel.downloadAndInstallUpdate() },
                    onInstallApk = { apkPath ->
                        runCatching {
                            val intent = AppUpdateManager.buildInstallApkIntent(context, File(apkPath))
                            context.startActivity(intent)
                        }.onFailure { err ->
                            viewModel.showMessage(err.localizedMessage ?: "Unable to launch package installer")
                        }
                    },
                    onRequestInstallPermission = {
                        runCatching {
                            context.startActivity(AppUpdateManager.buildUnknownSourcesIntent(context))
                        }.onFailure { err ->
                            viewModel.showMessage(err.localizedMessage ?: "Open Settings to allow APK installs")
                        }
                    },
                    onRetryCheck = { viewModel.checkForUpdates(manual = true) },
                    onCancelDownload = { viewModel.cancelUpdateDownload() },
                    onDismiss = { viewModel.dismissUpdateDialog() }
                )
            }

            if (!pendingManageMediaUris.isNullOrEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                com.example.ui.components.LiquidGlassDialogFrame(
                    title = "Faster File Deletion",
                    headerIcon = com.example.ui.components.AbirIcons.DeleteOutline,
                    onDismiss = { viewModel.dismissManageMediaPrompt(proceedWithDelete = false) },
                    bottomButtons = {
                        com.example.ui.components.GlassDialogPillButton(
                            text = "Not Now",
                            onClick = { viewModel.dismissManageMediaPrompt(proceedWithDelete = true) }
                        )
                        com.example.ui.components.GlassDialogPillButton(
                            text = "Allow",
                            primary = true,
                            onClick = {
                                viewModel.markManageMediaPromptShown()
                                val intent = Intent(
                                    Settings.ACTION_REQUEST_MANAGE_MEDIA,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                runCatching {
                                    manageMediaLauncher.launch(intent)
                                }.onFailure {
                                    viewModel.continuePendingDeleteAfterManageMediaPrompt()
                                }
                            }
                        )
                    }
                ) {
                    Text(
                        text = "Allow media management so deleting files won't ask every time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark)
                    )
                }
            }

            pendingM3uImport?.let { pending ->
                com.example.ui.components.LiquidGlassDialogFrame(
                    title = "Import this playlist to Network?",
                    headerIcon = com.example.ui.components.AbirIcons.QueueMusic,
                    onDismiss = { viewModel.dismissPendingM3uImport() },
                    bottomButtons = {
                        com.example.ui.components.GlassDialogPillButton(
                            text = "Cancel",
                            onClick = { viewModel.dismissPendingM3uImport() },
                            modifier = Modifier.testTag("m3u_import_cancel_button")
                        )
                        com.example.ui.components.GlassDialogPillButton(
                            text = "Import",
                            primary = true,
                            onClick = { viewModel.confirmPendingM3uImport() },
                            modifier = Modifier.testTag("m3u_import_confirm_button")
                        )
                    }
                ) {
                    Text(
                        text = pending.suggestedName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark)
                    )
                }
            }

            pendingStreamChooserUrl?.let { chooserUrl ->
                com.example.ui.components.LiquidGlassDialogFrame(
                    title = "Open media link",
                    headerIcon = com.example.ui.components.AbirIcons.PlayArrow,
                    onDismiss = { viewModel.dismissStreamChooser() },
                    bottomButtons = {
                        com.example.ui.components.GlassDialogPillButton(
                            text = "Download",
                            onClick = { viewModel.chooseDownloadPendingStream() },
                            modifier = Modifier.testTag("stream_chooser_download_button")
                        )
                        com.example.ui.components.GlassDialogPillButton(
                            text = "Play",
                            primary = true,
                            onClick = { viewModel.choosePlayPendingStream() },
                            modifier = Modifier.testTag("stream_chooser_play_button")
                        )
                    }
                ) {
                    Text(
                        text = chooserUrl,
                        maxLines = 3,
                        style = MaterialTheme.typography.bodyMedium,
                        color = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark)
                    )
                }
            }

            if (showIslandSetupDialog) {
                com.example.ui.components.LiquidGlassDialogFrame(
                    title = "Dynamic Island চালু করুন / Turn on Dynamic Island",
                    onDismiss = {
                        showIslandSetupDialog = false
                        viewModel.snoozeDynamicIslandPrompt()
                    },
                    bottomButtons = {
                        com.example.ui.components.GlassDialogPillButton(
                            text = "Don't ask again",
                            onClick = {
                                showIslandSetupDialog = false
                                viewModel.setDynamicIslandDontAskAgain()
                            },
                            modifier = Modifier.testTag("island_setup_dont_ask_button")
                        )
                        com.example.ui.components.GlassDialogPillButton(
                            text = "Not now",
                            onClick = {
                                showIslandSetupDialog = false
                                viewModel.snoozeDynamicIslandPrompt()
                            },
                            modifier = Modifier.testTag("island_setup_not_now_button")
                        )
                        com.example.ui.components.GlassDialogPillButton(
                            text = "Allow",
                            primary = true,
                            onClick = {
                                awaitingBasicModeOverlayGrant = true
                                showIslandSetupDialog = false
                                val intent = android.content.Intent(
                                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    android.net.Uri.parse("package:${context.packageName}")
                                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                val opened = runCatching { context.startActivity(intent) }.isSuccess
                                if (!opened) {
                                    awaitingBasicModeOverlayGrant = false
                                    android.widget.Toast.makeText(
                                        context,
                                        "Could not open overlay settings",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.testTag("island_setup_allow_button")
                        )
                    }
                ) {
                    Text(
                        text = "Abir Player-কে অন্য app-এর উপরে দেখানোর অনুমতি দিন / Allow Abir Player to display over other apps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark)
                    )
                }
            }

            if (showIslandBasicModeOverlayDialog) {
                com.example.ui.components.LiquidGlassDialogFrame(
                    title = "Display over other apps",
                    onDismiss = { showIslandBasicModeOverlayDialog = false },
                    bottomButtons = {
                        com.example.ui.components.GlassDialogPillButton(
                            text = "Cancel",
                            onClick = {
                                showIslandBasicModeOverlayDialog = false
                                awaitingBasicModeOverlayGrant = false
                            }
                        )
                        com.example.ui.components.GlassDialogPillButton(
                            text = "Allow",
                            primary = true,
                            onClick = {
                                showIslandBasicModeOverlayDialog = false
                                awaitingBasicModeOverlayGrant = true
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                val opened = runCatching { context.startActivity(intent) }.isSuccess
                                if (!opened) {
                                    awaitingBasicModeOverlayGrant = false
                                }
                            }
                        )
                    }
                ) {
                    Text(
                        text = "Basic mode places the music pill just below the status bar. Please allow Abir Player to display over other apps.",
                        color = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark)
                    )
                }
            }

            // Theme-adaptive launch splash with clean transparent logo & progress indicator
            AnimatedVisibility(
                visible = showLaunchSplash,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(320))
            ) {
                AbirYouTubeSplashOverlay(
                    onFinished = { showLaunchSplash = false }
                )
            }
        }
    }
}

@Composable
private fun AbirYouTubeSplashOverlay(
    onFinished: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val reduceMotion = com.example.ui.components.rememberReduceMotionEnabled()
    val logoScale = remember { Animatable(if (reduceMotion) 1f else 0.72f) }
    val logoAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val barProgress = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            logoAlpha.snapTo(1f)
            logoScale.snapTo(1f)
            titleAlpha.snapTo(1f)
            barProgress.snapTo(1f)
            delay(180)
            onFinished()
            return@LaunchedEffect
        }
        launch {
            logoAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        delay(140)
        launch {
            titleAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        }
        barProgress.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        delay(120)
        onFinished()
    }

    val splashBg = Brush.linearGradient(palette.backgroundGradient)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(splashBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .testTag("youtube_launch_splash"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_abir_app_logo),
                contentDescription = "ABIR PLAYER",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(116.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
                    .testTag("splash_logo_image")
            )

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "ABIR PLAYER",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary,
                modifier = Modifier.alpha(titleAlpha.value)
            )

            Spacer(modifier = Modifier.height(14.dp))

            val percent = (barProgress.value * 100).toInt().coerceIn(0, 100)
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textSecondary,
                modifier = Modifier.alpha(titleAlpha.value)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .width(164.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.textSecondary.copy(alpha = 0.20f))
                    .alpha(titleAlpha.value)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barProgress.value)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.accent, palette.accent.copy(alpha = 0.65f))
                            )
                        )
                )
            }
        }
    }
}

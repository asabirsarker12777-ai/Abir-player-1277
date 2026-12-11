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
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import com.example.model.AppThemeMode
import com.example.model.PlaybackEngine
import com.example.player.VideoPlayerScreen
import com.example.ui.MainViewModel
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.AudioMiniPlayerBar
import com.example.ui.components.AudioOutputDialog
import com.example.ui.components.GlassBottomNavBar
import com.example.ui.components.GlassOverlayTracker
import com.example.ui.components.LiquidGlassDialogFrame
import com.example.ui.components.LiquidGlassTopPopup
import com.example.ui.components.LocalAppHazeState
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
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable object MainTabsRoute
@Serializable object SettingsRoute
@Serializable object DownloadsRoute
@Serializable object RunningDownloadsRoute
@Serializable object PrivateFolderRoute

class MainActivity : FragmentActivity() {

    private companion object {
        const val EXTRA_SHARED_INTENT_CONSUMED = "com.example.EXTRA_SHARED_INTENT_CONSUMED"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
        }
        requestMaxDisplayRefreshRate()
        val viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        if (savedInstanceState == null &&
            (intent?.flags?.and(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) ?: 0) == 0
        ) {
            handleIncomingIntent(intent, viewModel)
        }
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isDark = when (settings.themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.WHITE -> false
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            LaunchedEffect(isDark) {
                if (isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    )
                }
            }

            val hasCustomBg = !settings.customBackgroundPath.isNullOrBlank() &&
                File(settings.customBackgroundPath!!).exists()
            AbirPlayerTheme(
                themeMode = settings.themeMode,
                accentPreset = settings.accentPreset,
                customAccentHex = settings.customAccentHex,
                hasCustomBackground = hasCustomBg,
                backgroundPreset = settings.backgroundPreset,
                liquidGlassEnabled = settings.liquidGlassEnabled,
                liquidGlassIntensity = settings.liquidGlassIntensity
            ) {
                AbirPlayerRoot(viewModel = viewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            requestMaxDisplayRefreshRate()
        }
    }

    private fun requestMaxDisplayRefreshRate() {
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val currentMode = activeDisplay.mode ?: return
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: return
            if (window.attributes.preferredDisplayModeId != bestMode.modeId) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        handleIncomingIntent(intent, viewModel)
    }

    private fun handleIncomingIntent(intent: Intent?, viewModel: MainViewModel) {
        if (intent == null) return
        if (intent.getBooleanExtra(EXTRA_SHARED_INTENT_CONSUMED, false)) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                intent.putExtra(EXTRA_SHARED_INTENT_CONSUMED, true)
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                viewModel.handleIncomingSharedText(sharedText)
            }
            Intent.ACTION_VIEW -> {
                intent.putExtra(EXTRA_SHARED_INTENT_CONSUMED, true)
                viewModel.handleIncomingViewUri(intent.data)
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
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshInstallPermissionOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showFullAudioSheet by remember { mutableStateOf(false) }
    var showLaunchSplash by remember { mutableStateOf(true) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showAudioOutputDialog by remember { mutableStateOf(false) }
    var showVideoToAudioDialog by remember { mutableStateOf(false) }
    var draftPlaylistCoverUri by remember { mutableStateOf<String?>(null) }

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
    val isSubScreen = isSettingsRoute || isDownloadsRoute || isRunningDownloadsRoute || isPrivateFolderRoute
    val selectedTab = MainTab.entries[pagerState.currentPage.coerceIn(0, MainTab.entries.lastIndex)]
    val pageOffsetFloat = pagerState.currentPage.toFloat()

    val showMiniPlayer = hasMiniPlayerTrack && !isSubScreen && activeVideoRequest == null
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomPaddingForLists = navBarInset + (if (showMiniPlayer) 174.dp else 96.dp)

    val customBgFile = remember(settings.customBackgroundPath) {
        settings.customBackgroundPath
            ?.let(::File)
            ?.takeIf { it.exists() }
    }
    val rootBgBrush = remember(palette.backgroundGradient) {
        Brush.linearGradient(palette.backgroundGradient)
    }

    val backdropBlurRadius by animateDpAsState(
        targetValue = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            settings.liquidGlassEnabled &&
            overlayTracker.activeOverlayCount > 0
        ) {
            (4f + settings.liquidGlassIntensity * 16f).dp
        } else 0.dp,
        animationSpec = tween(220),
        label = "glassBackdropBlur"
    )

    val hazeBlurActive = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && settings.liquidGlassEnabled
    val appHazeState = rememberHazeState(blurEnabled = hazeBlurActive)

    CompositionLocalProvider(
        LocalGlassOverlayTracker provides overlayTracker,
        LocalAppHazeState provides appHazeState
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(rootBgBrush)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdropBlurRadius > 0.dp) Modifier.blur(backdropBlurRadius) else Modifier)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(state = appHazeState)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(rootBgBrush)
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
                                    .background(palette.background.copy(alpha = if (palette.isDark) 0.44f else 0.36f))
                            )
                        } else if (settings.liquidGlassEnabled) {
                            val bloomStrength = (0.35f + settings.liquidGlassIntensity * 0.65f)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            palette.accent.copy(alpha = (if (palette.isDark) 0.24f else 0.20f) * bloomStrength),
                                            Color.Transparent
                                        ),
                                        center = Offset(w * 0.18f, h * 0.14f),
                                        radius = w * 0.72f
                                    ),
                                    radius = w * 0.72f,
                                    center = Offset(w * 0.18f, h * 0.14f)
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFF38BDF8).copy(alpha = (if (palette.isDark) 0.16f else 0.15f) * bloomStrength),
                                            Color.Transparent
                                        ),
                                        center = Offset(w * 0.85f, h * 0.42f),
                                        radius = w * 0.68f
                                    ),
                                    radius = w * 0.68f,
                                    center = Offset(w * 0.85f, h * 0.42f)
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFE879F9).copy(alpha = (if (palette.isDark) 0.14f else 0.13f) * bloomStrength),
                                            Color.Transparent
                                        ),
                                        center = Offset(w * 0.28f, h * 0.82f),
                                        radius = w * 0.64f
                                    ),
                                    radius = w * 0.64f,
                                    center = Offset(w * 0.28f, h * 0.82f)
                                )
                            }
                        }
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

                                HorizontalPager(
                                    state = pagerState,
                                    userScrollEnabled = false,
                                    beyondViewportPageCount = 0,
                                    modifier = Modifier.fillMaxSize()
                                ) { pageIndex ->
                                    when (MainTab.entries[pageIndex]) {
                                        MainTab.HOME -> HomeScreen(
                                            musicCount = audioTracks.size,
                                            videoCount = videos.size,
                                            streamCount = savedStreams.size,
                                            activeDownloadCount = activeDownloadCount,
                                            isTabVisible = selectedTab == MainTab.HOME && !isSubScreen && activeVideoRequest == null,
                                            isRefreshing = isRefreshingHome,
                                            recentVideos = recentVideoProgress,
                                            favoriteTracks = favoriteTracks,
                                            recentStreams = recentStreams,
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
                                            contentBottomPadding = bottomPaddingForLists
                                        )

                                        MainTab.VIDEOS -> VideosScreen(
                                            videos = videos,
                                            folders = videoFolders,
                                            hasVideoPermission = hasVideoPermission,
                                            isScanning = isScanningVideos,
                                            sortField = settings.videoSortField,
                                            sortAscending = settings.videoSortAscending,
                                            onChangeSort = { field, asc -> viewModel.setVideoSort(field, asc) },
                                            onRequestVideoPermission = { videoPermissionLauncher.launch(videoPermissionName) },
                                            onRefreshVideos = { viewModel.scanVideos(notifyCompletion = true) },
                                            onPickSafVideo = { safVideoPicker.launch(arrayOf("video/*")) },
                                            onOpenVideo = { viewModel.openVideo(it) },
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
                                            contentBottomPadding = bottomPaddingForLists
                                        )
                                    }
                                }
                            }

                            composable<DownloadsRoute> {
                                val downloads by viewModel.downloads.collectAsStateWithLifecycle()
                                DownloadsScreen(
                                    downloads = downloads,
                                    inspectedMedia = inspectedMedia,
                                    isInspecting = isInspectingDownload,
                                    isStartingDownload = isStartingDownload,
                                    inspectError = inspectError,
                                    serverBaseUrl = settings.downloaderServerUrl,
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
                                    }
                                )
                            }

                            composable<RunningDownloadsRoute> {
                                val downloads by viewModel.downloads.collectAsStateWithLifecycle()
                                RunningDownloadsScreen(
                                    downloads = downloads,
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
                                    onOpenPrivateFolder = { navController.navigate(PrivateFolderRoute) },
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
                                    onToggleAutoCheckUpdates = { viewModel.setAutoCheckUpdates(it) },
                                    onToggleSnowfallOnRefresh = { viewModel.setSnowfallOnRefresh(it) },
                                    onToggleLiquidGlass = { viewModel.setLiquidGlassEnabled(it) },
                                    onChangeLiquidGlassIntensity = { viewModel.setLiquidGlassIntensity(it) },
                                    onCheckForUpdates = { url -> viewModel.checkForUpdates(manual = true, overrideUrl = url) },
                                    onCopiedUpdateTemplate = { viewModel.showMessage("Copied version.json template") }
                                )
                            }
                        }
                    }
                }
                }

                // Floating Liquid Glass Mini-Player + Bottom Nav sitting ABOVE screenBackdrop
                // so scrolling content blurs live underneath both bars.
                if (!isSubScreen && activeVideoRequest == null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        AnimatedVisibility(
                            visible = showMiniPlayer,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut()
                        ) {
                            val audioState by viewModel.audioPlaybackState.collectAsStateWithLifecycle()
                            Column {
                                AudioMiniPlayerBar(
                                    playbackState = audioState,
                                    onExpand = { showFullAudioSheet = true },
                                    onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
                                    onNext = { viewModel.audioController.next() },
                                    onReturnToVideo = { viewModel.returnBackgroundVideoToPlayer() }
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }

                        GlassBottomNavBar(
                            selectedTab = selectedTab,
                            onSelectTab = ::navigateToTab,
                            onLongPressHome = { navController.navigate(PrivateFolderRoute) },
                            pageOffsetFloat = pageOffsetFloat
                        )
                    }
                }
            }

            // Fullscreen Now Playing Audio Sheet (isolated from root so 400ms ticks don't recompose tabs)
            AnimatedVisibility(
                visible = showFullAudioSheet && hasMiniPlayerTrack && activeVideoRequest == null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                val audioState by viewModel.audioPlaybackState.collectAsStateWithLifecycle()
                val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
                val currentTrack = audioState.currentTrack
                MusicPlayerSheet(
                    state = audioState,
                    isFavorite = currentTrack != null && favoriteUris.contains(currentTrack.uri),
                    sleepTimerState = sleepTimerState,
                    hasCustomAudioOutput = selectedAudioDeviceId != null,
                    onDismiss = { showFullAudioSheet = false },
                    onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
                    onNext = { viewModel.audioController.next() },
                    onPrevious = { viewModel.audioController.previous() },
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
                    onReturnToVideo = { viewModel.returnBackgroundVideoToPlayer() }
                )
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
                val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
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
                    onClose = { viewModel.closeVideoPlayer() }
                )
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
                LiquidGlassDialogFrame(
                    onDismissRequest = { viewModel.dismissManageMediaPrompt(proceedWithDelete = false) },
                    title = {
                        Text(
                            text = "Faster File Deletion",
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                    },
                    text = {
                        Text(
                            text = "Allow media management so deleting files won't ask every time.",
                            color = palette.textSecondary
                        )
                    },
                    confirmButton = {
                        Button(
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
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            )
                        ) {
                            Text("Allow", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { viewModel.dismissManageMediaPrompt(proceedWithDelete = true) }
                        ) {
                            Text("Not Now", fontWeight = FontWeight.Bold, color = palette.textSecondary)
                        }
                    }
                )
            }

            // Lyrically OLED Black Launch Splash with pulsing emblem & 0%->100% progress
            AnimatedVisibility(
                visible = showLaunchSplash,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(340))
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
    val logoScale = remember { Animatable(0.45f) }
    val logoAlpha = remember { Animatable(0f) }
    val barProgress = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "splashPulse")
    val auraPulse by pulseTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraScale"
    )

    LaunchedEffect(Unit) {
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
        delay(180)
        launch {
            titleAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        }
        barProgress.animateTo(1f, tween(820, easing = FastOutSlowInEasing))
        delay(160)
        onFinished()
    }

    val splashBg = if (palette.isDark) {
        Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF050508), Color(0xFF000000)))
    } else {
        Brush.linearGradient(palette.backgroundGradient)
    }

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
            Box(contentAlignment = Alignment.Center) {
                // Soft pulsing ambient glow
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .scale(auraPulse)
                        .alpha(0.32f * logoAlpha.value)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(palette.accent.copy(alpha = 0.55f), Color.Transparent)
                            )
                        )
                )

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFF000000),
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .size(110.dp)
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                        .border(
                            1.1.dp,
                            if (palette.isDark) Color.White.copy(alpha = 0.22f) else palette.glassBorder,
                            RoundedCornerShape(28.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_abir_app_logo),
                        contentDescription = "ABIR PLAYER",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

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

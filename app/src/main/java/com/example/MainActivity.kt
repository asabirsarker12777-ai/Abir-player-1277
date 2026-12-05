package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateUiState
import com.example.model.AppThemeMode
import com.example.model.PlaybackEngine
import com.example.player.VideoPlayerScreen
import com.example.ui.MainViewModel
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.SnowfallOverlay
import com.example.ui.components.AudioMiniPlayerBar
import com.example.ui.components.AudioOutputDialog
import com.example.ui.components.GlassBottomNavBar
import com.example.ui.components.MainTab
import com.example.ui.components.SleepTimerDialog
import com.example.ui.components.VideoToAudioDialog
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MusicPlayerSheet
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.NetworkScreen
import com.example.ui.screens.PrivateFolderScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.theme.AbirPlayerTheme
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.ShareUtils
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable object HomeRoute
@Serializable object MusicRoute
@Serializable object VideosRoute
@Serializable object NetworkRoute
@Serializable object SettingsRoute
@Serializable object DownloadsRoute
@Serializable object PrivateFolderRoute

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val viewModel: MainViewModel = viewModel()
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
                backgroundPreset = settings.backgroundPreset
            ) {
                AbirPlayerRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AbirPlayerRoot(
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val palette = LocalAbirPalette.current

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
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val inspectedMedia by viewModel.inspectedMedia.collectAsStateWithLifecycle()
    val isInspectingDownload by viewModel.isInspectingDownload.collectAsStateWithLifecycle()
    val inspectError by viewModel.inspectError.collectAsStateWithLifecycle()
    val isStartingDownload by viewModel.isStartingDownload.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val audioState by viewModel.audioPlaybackState.collectAsStateWithLifecycle()
    val activeVideoRequest by viewModel.activeVideoRequest.collectAsStateWithLifecycle()
    val isScanningAudio by viewModel.isScanningAudio.collectAsStateWithLifecycle()
    val isScanningVideos by viewModel.isScanningVideos.collectAsStateWithLifecycle()
    val isRefreshingHome by viewModel.isRefreshingHome.collectAsStateWithLifecycle()
    val isRefreshingNetwork by viewModel.isRefreshingNetwork.collectAsStateWithLifecycle()
    val privateMedia by viewModel.privateMedia.collectAsStateWithLifecycle()
    val isPrivateUnlocked by viewModel.isPrivateUnlocked.collectAsStateWithLifecycle()
    val audioOutputDevices by viewModel.audioOutputDevices.collectAsStateWithLifecycle()
    val selectedAudioDeviceId by viewModel.selectedAudioDeviceId.collectAsStateWithLifecycle()
    val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val snowfallTriggerId by viewModel.snowfallTriggerId.collectAsStateWithLifecycle()
    val videoToAudioState by viewModel.videoToAudioState.collectAsStateWithLifecycle()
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
            viewModel.scanAudio()
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Permission denied. Use Pick File to open audio directly.")
            }
        }
    }

    val videoPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasVideoPermission = granted
        if (granted) {
            viewModel.scanVideos()
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Permission denied. Use Pick File to open videos directly.")
            }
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

    // Automatically scan libraries on launch if permissions are already granted
    LaunchedEffect(Unit) {
        if (hasAudioPermission) viewModel.scanAudio()
        if (hasVideoPermission) viewModel.scanVideos()
    }

    // Surface snackbar messages
    LaunchedEffect(uiMessage) {
        val msg = uiMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearUiMessage()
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
        val target: Any = when (tab) {
            MainTab.HOME -> HomeRoute
            MainTab.MUSIC -> MusicRoute
            MainTab.VIDEOS -> VideosRoute
            MainTab.NETWORK -> NetworkRoute
        }
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isSettingsRoute = currentDestination?.hasRoute<SettingsRoute>() == true
    val isDownloadsRoute = currentDestination?.hasRoute<DownloadsRoute>() == true
    val isPrivateFolderRoute = currentDestination?.hasRoute<PrivateFolderRoute>() == true
    val isSubScreen = isSettingsRoute || isDownloadsRoute || isPrivateFolderRoute
    val selectedTab = when {
        currentDestination?.hasRoute<MusicRoute>() == true -> MainTab.MUSIC
        currentDestination?.hasRoute<VideosRoute>() == true -> MainTab.VIDEOS
        currentDestination?.hasRoute<NetworkRoute>() == true -> MainTab.NETWORK
        else -> MainTab.HOME
    }

    val showMiniPlayer = audioState.currentTrack != null && !isSubScreen && activeVideoRequest == null
    val bottomPaddingForLists = if (showMiniPlayer) 182.dp else 108.dp

    val customBgFile = settings.customBackgroundPath
        ?.let(::File)
        ?.takeIf { it.exists() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(palette.backgroundGradient))
    ) {
        if (customBgFile != null) {
            AsyncImage(
                model = customBgFile,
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
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isSubScreen) Modifier else Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            musicCount = audioTracks.size,
                            videoCount = videos.size,
                            streamCount = savedStreams.size,
                            isRefreshing = isRefreshingHome,
                            recentVideos = recentVideoProgress,
                            favoriteTracks = favoriteTracks,
                            recentStreams = recentStreams,
                            onToggleDarkWhite = {
                                val next = if (palette.isDark) AppThemeMode.WHITE else AppThemeMode.DARK
                                viewModel.setThemeMode(next)
                            },
                            onOpenSettings = { navController.navigate(SettingsRoute) },
                            onOpenDownloads = { navController.navigate(DownloadsRoute) },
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
                            onPlayStream = { stream ->
                                val engine = runCatching { PlaybackEngine.valueOf(stream.preferredEngine) }
                                    .getOrDefault(settings.defaultNetworkEngine)
                                viewModel.playNetworkStream(stream.url, stream.name, engine, false)
                            },
                            contentBottomPadding = bottomPaddingForLists
                        )
                    }

                    composable<MusicRoute> {
                        MusicScreen(
                            tracks = audioTracks,
                            albums = albums,
                            artists = artists,
                            playlists = playlists,
                            favorites = favoriteTracks,
                            favoriteUris = favoriteUris,
                            activeTrackUri = audioState.currentTrack?.uri,
                            hasAudioPermission = hasAudioPermission,
                            isScanning = isScanningAudio,
                            sortField = settings.musicSortField,
                            sortAscending = settings.musicSortAscending,
                            onChangeSort = { field, asc -> viewModel.setMusicSort(field, asc) },
                            onRequestAudioPermission = { audioPermissionLauncher.launch(audioPermissionName) },
                            onRefreshAudio = { viewModel.scanAudio() },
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
                            onCreatePlaylist = { viewModel.createPlaylist(it) },
                            onDeletePlaylist = { viewModel.deletePlaylist(it) },
                            onAddTrackToPlaylist = { plId, track -> viewModel.addTrackToPlaylist(plId, track) },
                            onRemoveTrackFromPlaylist = { plId, uri -> viewModel.removeTrackFromPlaylist(plId, uri) },
                            contentBottomPadding = bottomPaddingForLists
                        )
                    }

                    composable<VideosRoute> {
                        VideosScreen(
                            videos = videos,
                            folders = videoFolders,
                            hasVideoPermission = hasVideoPermission,
                            isScanning = isScanningVideos,
                            sortField = settings.videoSortField,
                            sortAscending = settings.videoSortAscending,
                            onChangeSort = { field, asc -> viewModel.setVideoSort(field, asc) },
                            onRequestVideoPermission = { videoPermissionLauncher.launch(videoPermissionName) },
                            onRefreshVideos = { viewModel.scanVideos() },
                            onPickSafVideo = { safVideoPicker.launch(arrayOf("video/*")) },
                            onOpenVideo = { viewModel.openVideo(it) },
                            onShareVideo = { video ->
                                ShareUtils.shareMedia(context, video.title, video.uri, video.mimeType)
                            },
                            onHideVideoToPrivate = { viewModel.hideVideoToPrivate(it) },
                            onExtractAudio = { video ->
                                viewModel.prepareVideoToAudioFromVideo(video)
                                showVideoToAudioDialog = true
                            },
                            contentBottomPadding = bottomPaddingForLists
                        )
                    }

                    composable<NetworkRoute> {
                        NetworkScreen(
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
                            onDeleteStream = { viewModel.deleteNetworkStream(it) },
                            onCreateStreamPlaylist = { viewModel.createStreamPlaylist(it) },
                            onDeleteStreamPlaylist = { viewModel.deleteStreamPlaylist(it) },
                            onRefreshStreamPlaylist = { viewModel.refreshStreamPlaylist(it) },
                            onAddStreamToPlaylist = { plId, name, url, engine ->
                                viewModel.addStreamToPlaylist(plId, name, url, engine)
                            },
                            onDeleteStreamPlaylistItem = { viewModel.deleteStreamPlaylistItem(it) },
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
                            onDeleteXtreamServer = { viewModel.deleteXtreamServer(it) },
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

                    composable<DownloadsRoute> {
                        DownloadsScreen(
                            downloads = downloads,
                            inspectedMedia = inspectedMedia,
                            isInspecting = isInspectingDownload,
                            isStartingDownload = isStartingDownload,
                            inspectError = inspectError,
                            serverBaseUrl = settings.downloaderServerUrl,
                            onBack = { navController.popBackStack() },
                            onFetchMedia = { viewModel.fetchMediaInfo(it) },
                            onClearInspected = { viewModel.clearInspectedMedia() },
                            onSaveServerUrl = { viewModel.saveDownloaderServerUrl(it) },
                            onStartDownload = { info, opt ->
                                viewModel.startDownload(info, opt)
                            },
                            onPauseDownload = { viewModel.pauseDownload(it) },
                            onResumeDownload = { viewModel.resumeDownload(it) },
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
                                if (hasAudioPermission) viewModel.scanAudio()
                                if (hasVideoPermission) viewModel.scanVideos()
                                if (!hasAudioPermission || !hasVideoPermission) {
                                    val perms = arrayOf(audioPermissionName, videoPermissionName).distinct().toTypedArray()
                                    allMediaPermissionLauncher.launch(perms)
                                }
                            },
                            appUpdateState = appUpdateState,
                            onSaveUpdateUrl = { viewModel.setUpdateManifestUrl(it) },
                            onToggleAutoCheckUpdates = { viewModel.setAutoCheckUpdates(it) },
                            onToggleSnowfallOnRefresh = { viewModel.setSnowfallOnRefresh(it) },
                            onCheckForUpdates = { url -> viewModel.checkForUpdates(manual = true, overrideUrl = url) },
                            onCopiedUpdateTemplate = { viewModel.showMessage("Copied version.json template") }
                        )
                    }
                }

                // Floating Liquid Glass Mini-Player + Bottom Nav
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
                            onLongPressHome = { navController.navigate(PrivateFolderRoute) }
                        )
                    }
                }
            }
        }

        // Fullscreen Now Playing Audio Sheet
        AnimatedVisibility(
            visible = showFullAudioSheet && audioState.currentTrack != null && activeVideoRequest == null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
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

        // Fullscreen Video & Network Stream Player
        activeVideoRequest?.let { videoReq ->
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

        // YouTube-inspired app startup animation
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

@Composable
private fun AbirYouTubeSplashOverlay(
    onFinished: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val logoScale = remember { Animatable(0.45f) }
    val logoAlpha = remember { Animatable(0f) }
    val barProgress = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }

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
        delay(200)
        launch {
            titleAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
        }
        barProgress.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
        delay(180)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(palette.backgroundGradient))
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
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF140204),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .size(112.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_abir_red_logo_1796217276226),
                    contentDescription = "ABIR PLAYER",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "ABIR PLAYER",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary,
                modifier = Modifier.alpha(titleAlpha.value)
            )

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.textSecondary.copy(alpha = 0.22f))
                    .alpha(titleAlpha.value)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barProgress.value)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.accent)
                )
            }
        }
    }
}

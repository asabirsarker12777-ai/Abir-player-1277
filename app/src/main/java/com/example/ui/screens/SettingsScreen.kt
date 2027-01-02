package com.example.ui.screens

import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import com.example.ui.components.IslandDiagnosticsDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.BuildConfig
import com.example.R
import com.example.data.preferences.PlayerSettings
import com.example.data.update.AppUpdateUiState
import androidx.compose.material3.AlertDialog
import com.example.ui.components.glassDropdownMenuStyle
import androidx.compose.material3.TextButton
import com.example.model.AccentPreset
import com.example.model.AppThemeMode
import com.example.model.BackgroundPreset
import com.example.model.DynamicIslandMode
import com.example.model.PlaybackEngine
import com.example.player.AbirIslandAccessibilityService
import com.example.ui.components.AbirIcons
import com.example.ui.components.AboutLogoIntro
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassSegmentedBar
import com.example.ui.components.accentGlowHalo
import com.example.ui.components.performTapVibration
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.components.rememberReduceMotionEnabled
import com.example.ui.components.springPressScale
import com.example.ui.components.tvFocusOutline
import com.example.ui.theme.LocalAbirPalette
import java.io.File
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class SettingsPage(val title: String) {
    ROOT("Settings"),
    APPEARANCE("Appearance"),
    MOTION("Blur & motion"),
    CUSTOMIZATION("Customization"),
    PERFORMANCE("Performance"),
    ABOUT("About ABIR PLAYER")
}

@Composable
fun SettingsScreen(
    settings: PlayerSettings,
    onBack: () -> Unit,
    onChangeThemeMode: (AppThemeMode) -> Unit,
    onChangeBackgroundPreset: (BackgroundPreset) -> Unit,
    onChangeAccentPreset: (AccentPreset) -> Unit,
    onChangeCustomAccentHex: (Long?) -> Unit,
    onPickBackgroundPhoto: () -> Unit,
    onClearBackgroundPhoto: () -> Unit,
    onChangeNetworkEngine: (PlaybackEngine) -> Unit,
    onChangeDefaultSpeed: (Float) -> Unit,
    onToggleResumeVideo: (Boolean) -> Unit,
    onToggleResumeAudio: (Boolean) -> Unit,
    onToggleVideoBackgroundPlay: (Boolean) -> Unit,
    onToggleAutoPlayNext: (Boolean) -> Unit,
    onToggleGestureControls: (Boolean) -> Unit,
    onToggleVlcHwAccel: (Boolean) -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onRescanLibraries: () -> Unit,
    appUpdateState: AppUpdateUiState = AppUpdateUiState.Idle,
    onSaveUpdateUrl: (String) -> Unit = {},
    onToggleAutoCheckUpdates: (Boolean) -> Unit = {},
    onToggleSnowfallOnRefresh: (Boolean) -> Unit = {},
    onToggleDynamicIsland: (Boolean) -> Unit = {},
    onChangeDynamicIslandMode: (DynamicIslandMode) -> Unit = {},
    onChangeDynamicIslandSizePercent: (Int) -> Unit = {},
    onChangeDynamicIslandTopOffsetDp: (Int) -> Unit = {},
    onToggleDynamicIslandHideInLandscape: (Boolean) -> Unit = {},
    onToggleDynamicIslandKeepAlive: (Boolean) -> Unit = {},
    onOpenIslandGuide: () -> Unit = {},
    onResetIslandPrompts: () -> Unit = {},
    onCheckForUpdates: (String) -> Unit = {},
    onCopiedUpdateTemplate: () -> Unit = {}
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotionEnabled()
    var currentPage by remember { mutableStateOf(SettingsPage.ROOT) }
    var aboutOverflowExpanded by remember { mutableStateOf(false) }
    var aboutIntroSessionId by remember { mutableIntStateOf(0) }
    var aboutIntroActive by remember { mutableStateOf(false) }
    var aboutContentRevealed by remember { mutableStateOf(false) }
    val isAboutPage = currentPage == SettingsPage.ABOUT
    val screenBg by animateColorAsState(
        targetValue = if (isAboutPage) Color.Black else Color.Transparent,
        animationSpec = tween(180),
        label = "settingsScreenBg"
    )
    val headerTint by animateColorAsState(
        targetValue = if (isAboutPage) Color.White else palette.textPrimary,
        animationSpec = tween(180),
        label = "settingsHeaderTint"
    )

    val handleOpenPage: (SettingsPage) -> Unit = { target ->
        if (target == SettingsPage.ABOUT && currentPage != SettingsPage.ABOUT) {
            if (!reduceMotion) {
                aboutIntroSessionId += 1
                aboutIntroActive = true
                aboutContentRevealed = false
            } else {
                aboutIntroActive = false
                aboutContentRevealed = true
            }
        }
        currentPage = target
    }

    val handleBack: () -> Unit = {
        aboutOverflowExpanded = false
        if (aboutIntroActive) {
            aboutIntroActive = false
            aboutContentRevealed = false
            currentPage = SettingsPage.ROOT
        } else if (currentPage != SettingsPage.ROOT) {
            currentPage = SettingsPage.ROOT
        } else {
            onBack()
        }
    }

    BackHandler(onBack = handleBack)

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Minimal Reference Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    performTapVibration(context, haptics)
                    handleBack()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = AbirIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = headerTint,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = currentPage.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = headerTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isAboutPage) {
                Box {
                    IconButton(
                        onClick = {
                            performTapVibration(context, haptics)
                            aboutOverflowExpanded = true
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("about_overflow_button")
                    ) {
                        Icon(
                            imageVector = AbirIcons.MoreVert,
                            contentDescription = "More options",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = aboutOverflowExpanded,
                        onDismissRequest = { aboutOverflowExpanded = false },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier.glassDropdownMenuStyle(
                            isDark = true,
                            accentColor = Color(0xFF00E5FF),
                            cornerRadius = 20.dp
                        )
                    ) {
                        DropdownMenuItem(
                            text = { Text("Check for updates", color = Color.White, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(
                                    imageVector = AbirIcons.SystemUpdate,
                                    contentDescription = null,
                                    tint = Color(0xFF00E5FF),
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                aboutOverflowExpanded = false
                                onCheckForUpdates(settings.updateManifestUrl)
                            },
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                        )
                        DropdownMenuItem(
                            text = { Text("Developer Profile", color = Color.White, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(
                                    imageVector = AbirIcons.Facebook,
                                    contentDescription = null,
                                    tint = Color(0xFF00E5FF),
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                aboutOverflowExpanded = false
                                openCreatorFacebookProfile(context)
                            },
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                        )
                        DropdownMenuItem(
                            text = { Text("Contact Developer", color = Color.White, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(
                                    imageVector = AbirIcons.Gmail,
                                    contentDescription = null,
                                    tint = Color(0xFF00E5FF),
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                aboutOverflowExpanded = false
                                openCreatorEmailCompose(context)
                            },
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                if (targetState == SettingsPage.ABOUT && aboutIntroActive) {
                    fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
                } else {
                    val forward = targetState != SettingsPage.ROOT
                    if (forward) {
                        (slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(tween(220)) { -it / 4 } + fadeOut(tween(160)))
                    } else {
                        (slideInHorizontally(tween(240)) { -it / 3 } + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(160)))
                    }
                }
            },
            label = "settingsPageTransition",
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                SettingsPage.ROOT -> SettingsRootContent(
                    settings = settings,
                    appUpdateState = appUpdateState,
                    onOpenPage = handleOpenPage,
                    onOpenAudioOutput = onOpenAudioOutput,
                    onOpenSleepTimer = onOpenSleepTimer,
                    onRescanLibraries = onRescanLibraries,
                    onCheckForUpdates = { onCheckForUpdates(settings.updateManifestUrl) },
                    onToggleAutoCheckUpdates = onToggleAutoCheckUpdates,
                    onToggleDynamicIsland = onToggleDynamicIsland,
                    onChangeDynamicIslandMode = onChangeDynamicIslandMode,
                    onChangeDynamicIslandSizePercent = onChangeDynamicIslandSizePercent,
                    onChangeDynamicIslandTopOffsetDp = onChangeDynamicIslandTopOffsetDp,
                    onToggleDynamicIslandHideInLandscape = onToggleDynamicIslandHideInLandscape,
                    onToggleDynamicIslandKeepAlive = onToggleDynamicIslandKeepAlive,
                    onOpenIslandGuide = onOpenIslandGuide,
                    onResetIslandPrompts = onResetIslandPrompts
                )

                SettingsPage.APPEARANCE -> SettingsAppearancePage(
                    settings = settings,
                    onChangeThemeMode = onChangeThemeMode,
                    onChangeBackgroundPreset = onChangeBackgroundPreset,
                    onChangeAccentPreset = onChangeAccentPreset,
                    onChangeCustomAccentHex = onChangeCustomAccentHex,
                    onPickBackgroundPhoto = onPickBackgroundPhoto,
                    onClearBackgroundPhoto = onClearBackgroundPhoto
                )

                SettingsPage.MOTION -> SettingsMotionPage(
                    settings = settings,
                    onToggleSnowfallOnRefresh = onToggleSnowfallOnRefresh
                )

                SettingsPage.CUSTOMIZATION -> SettingsCustomizationPage(
                    settings = settings,
                    onToggleResumeVideo = onToggleResumeVideo,
                    onToggleResumeAudio = onToggleResumeAudio,
                    onToggleAutoPlayNext = onToggleAutoPlayNext,
                    onToggleVideoBackgroundPlay = onToggleVideoBackgroundPlay,
                    onToggleGestureControls = onToggleGestureControls
                )

                SettingsPage.PERFORMANCE -> SettingsPerformancePage(
                    settings = settings,
                    onChangeNetworkEngine = onChangeNetworkEngine,
                    onChangeDefaultSpeed = onChangeDefaultSpeed,
                    onToggleVlcHwAccel = onToggleVlcHwAccel
                )

                SettingsPage.ABOUT -> AboutScreenContent(
                    settings = settings,
                    externalIntroManaged = true,
                    contentRevealedExternal = aboutContentRevealed || !aboutIntroActive || reduceMotion
                )
            }
        }
    }

    if (isAboutPage && aboutIntroActive && !reduceMotion) {
        key(aboutIntroSessionId) {
            AboutLogoIntro(
                onRevealContent = { aboutContentRevealed = true },
                onFinished = {
                    aboutContentRevealed = true
                    aboutIntroActive = false
                }
            )
        }
    }
    }
}

@Composable
private fun SettingsRootContent(
    settings: PlayerSettings,
    appUpdateState: AppUpdateUiState,
    onOpenPage: (SettingsPage) -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onRescanLibraries: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onToggleDynamicIsland: (Boolean) -> Unit,
    onChangeDynamicIslandMode: (DynamicIslandMode) -> Unit,
    onChangeDynamicIslandSizePercent: (Int) -> Unit,
    onChangeDynamicIslandTopOffsetDp: (Int) -> Unit,
    onToggleDynamicIslandHideInLandscape: (Boolean) -> Unit,
    onToggleDynamicIslandKeepAlive: (Boolean) -> Unit,
    onOpenIslandGuide: () -> Unit,
    onResetIslandPrompts: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
    var showOverlayPermissionDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var awaitingOverlayGrant by remember { mutableStateOf(false) }
    val isA11yConnected by AbirIslandAccessibilityService.isConnectedFlow.collectAsStateWithLifecycle()
    var hasOverlayPermission by remember {
        mutableStateOf(runCatching { android.provider.Settings.canDrawOverlays(context) }.getOrDefault(false))
    }
    var isA11yEnabledInSettings by remember {
        mutableStateOf(AbirIslandAccessibilityService.isEnabledInSettings(context))
    }
    val isAboveStatusBarActive = settings.dynamicIslandAboveStatusBar && isA11yConnected
    val islandStatusText = when {
        isAboveStatusBarActive -> "Active (above status bar)"
        hasOverlayPermission -> "Active (below status bar)"
        else -> "Needs permission, tap to fix"
    }
    val needsIslandPermission = !isAboveStatusBarActive && !hasOverlayPermission
    var lastExitReasonHuman by remember { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(isA11yConnected, hasOverlayPermission, settings.dynamicIslandAboveStatusBar) {
        lastExitReasonHuman = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.example.player.IslandDiagnostics.readMostRecentExitReasonHuman(context)
        }
    }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, awaitingOverlayGrant) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = runCatching { android.provider.Settings.canDrawOverlays(context) }.getOrDefault(false)
                isA11yEnabledInSettings = AbirIslandAccessibilityService.isEnabledInSettings(context)
                if (awaitingOverlayGrant) {
                    awaitingOverlayGrant = false
                    if (hasOverlayPermission) {
                        onToggleDynamicIsland(true)
                        android.widget.Toast.makeText(
                            context,
                            "Dynamic Island is ready",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        onToggleDynamicIsland(false)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .nestedScroll(boundaryNestedScroll)
                .testTag("settings_root_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SettingsSectionHeader("APPEARANCE & INTERFACE")
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    SettingsMenuRow(
                        icon = AbirIcons.Contrast,
                        title = "Appearance",
                        subtitle = "${settings.themeMode.label} • ${settings.accentPreset.label}",
                        onClick = { onOpenPage(SettingsPage.APPEARANCE) }
                    )
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = AbirIcons.Sparkles,
                        title = "Blur & motion",
                        subtitle = if (settings.snowfallOnRefresh) "Snowfall effect active" else "Standard motion",
                        onClick = { onOpenPage(SettingsPage.MOTION) }
                    )
                }
            }

            item {
                SettingsSectionHeader("PLAYBACK & ENGINE")
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    SettingsMenuRow(
                        icon = AbirIcons.GridView,
                        title = "Customization",
                        subtitle = "Resume playback, gestures & background play",
                        onClick = { onOpenPage(SettingsPage.CUSTOMIZATION) }
                    )
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = AbirIcons.Speed,
                        title = "Performance",
                        subtitle = "${settings.defaultNetworkEngine.label} • ${settings.defaultVideoSpeed}x speed",
                        onClick = { onOpenPage(SettingsPage.PERFORMANCE) }
                    )
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = AbirIcons.Headphones,
                        title = "Audio output",
                        subtitle = "Select speaker, wired, or Bluetooth route",
                        onClick = onOpenAudioOutput
                    )
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = AbirIcons.Clock,
                        title = "Sleep timer",
                        subtitle = "Schedule automatic playback stop",
                        onClick = onOpenSleepTimer
                    )
                }
            }

            item {
                SettingsSectionHeader("LIBRARY & PRIVACY")
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    SettingsMenuRow(
                        icon = AbirIcons.Folder,
                        title = "Local music & videos",
                        subtitle = "Rescan device media libraries",
                        onClick = onRescanLibraries
                    )
                }
            }

            item {
                SettingsSectionHeader("DYNAMIC ISLAND")
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    SettingsVideoSwitchRow(
                        icon = AbirIcons.GraphicEq,
                        title = "Dynamic Island",
                        subtitle = "Show floating music pill over other apps",
                        checked = settings.dynamicIslandEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                val overlayGranted = runCatching { android.provider.Settings.canDrawOverlays(context) }.getOrDefault(false)
                                if (overlayGranted || isAboveStatusBarActive) {
                                    onToggleDynamicIsland(true)
                                } else {
                                    showOverlayPermissionDialog = true
                                }
                            } else {
                                awaitingOverlayGrant = false
                                onToggleDynamicIsland(false)
                            }
                        }
                    )
                    SettingsRowDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .clickable {
                                performTapVibration(context, haptics)
                                onOpenIslandGuide()
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("dynamic_island_above_status_bar_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Status",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = islandStatusText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isAboveStatusBarActive || hasOverlayPermission || needsIslandPermission) FontWeight.SemiBold else FontWeight.Normal,
                                color = when {
                                    isAboveStatusBarActive || hasOverlayPermission -> palette.accent
                                    needsIslandPermission -> Color(0xFFF59E0B)
                                    else -> palette.textSecondary
                                }
                            )
                            if (!lastExitReasonHuman.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = lastExitReasonHuman.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.testTag("dynamic_island_last_exit_human")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = AbirIcons.ChevronRight,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = AbirIcons.InfoOutline,
                        title = "Setup guide",
                        subtitle = "Step-by-step guide to enable Dynamic Island",
                        onClick = onOpenIslandGuide
                    )
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = AbirIcons.Refresh,
                        title = "Ask me again",
                        subtitle = "Clear snooze and setup reminder preference",
                        onClick = onResetIslandPrompts
                    )
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = AbirIcons.InfoOutline,
                        title = "Diagnostics",
                        subtitle = "Exit reasons, last crash & service log",
                        onClick = { showDiagnosticsDialog = true }
                    )
                    SettingsRowDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Display mode",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        LiquidGlassSegmentedBar(
                            options = DynamicIslandMode.entries,
                            selectedOption = settings.dynamicIslandMode,
                            labelFor = {
                                when (it) {
                                    DynamicIslandMode.SHOW_WHILE_PLAYING -> "While playing"
                                    DynamicIslandMode.TRACK_CHANGE_ONLY -> "Track change"
                                }
                            },
                            onSelectOption = onChangeDynamicIslandMode
                        )
                        Text(
                            text = settings.dynamicIslandMode.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    SettingsRowDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Size",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${settings.dynamicIslandSizePercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent
                            )
                        }
                        Slider(
                            value = settings.dynamicIslandSizePercent.toFloat(),
                            onValueChange = { onChangeDynamicIslandSizePercent(it.roundToInt().coerceIn(80, 140)) },
                            valueRange = 80f..140f,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.accent,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = palette.glassBorder
                            )
                        )
                    }
                    SettingsRowDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Top offset",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${settings.dynamicIslandTopOffsetDp} dp",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent
                            )
                        }
                        Slider(
                            value = settings.dynamicIslandTopOffsetDp.toFloat(),
                            onValueChange = { onChangeDynamicIslandTopOffsetDp(it.roundToInt().coerceIn(-24, 60)) },
                            valueRange = -24f..60f,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.accent,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = palette.glassBorder
                            )
                        )
                    }
                    SettingsRowDivider()
                    SettingsVideoSwitchRow(
                        icon = AbirIcons.VisibilityOff,
                        title = "Hide in landscape",
                        subtitle = "Automatically hide when rotating to landscape",
                        checked = settings.dynamicIslandHideInLandscape,
                        onCheckedChange = onToggleDynamicIslandHideInLandscape
                    )
                    SettingsRowDivider()
                    SettingsVideoSwitchRow(
                        icon = AbirIcons.Security,
                        title = "Keep running in background (recommended on Realme, Oppo, Xiaomi, Vivo)",
                        subtitle = "Shows a small silent notification so the phone won't stop Dynamic Island.",
                        checked = settings.dynamicIslandKeepAliveEnabled,
                        onCheckedChange = onToggleDynamicIslandKeepAlive
                    )
                }
            }

            item {
                SettingsSectionHeader("UPDATES & ABOUT")
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.accentContainer)
                                    .border(0.8.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AbirIcons.SystemUpdate,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Check for updates",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Current: v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))

                        val checkInteraction = remember { MutableInteractionSource() }
                        val isChecking = appUpdateState is AppUpdateUiState.Checking
                        val isDownloading = appUpdateState is AppUpdateUiState.Downloading
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 78.dp, minHeight = 40.dp)
                                .springPressScale(checkInteraction, pressedScale = 0.94f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.accentContainer)
                                .border(
                                    width = 1.dp,
                                    color = palette.accent.copy(alpha = 0.40f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable(
                                    interactionSource = checkInteraction,
                                    indication = androidx.compose.material3.ripple(),
                                    enabled = !isChecking && !isDownloading
                                ) {
                                    performTapVibration(context, haptics)
                                    onCheckForUpdates()
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .testTag("settings_check_updates_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChecking) {
                                CircularProgressIndicator(
                                    color = palette.accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = "Check",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent
                                )
                            }
                        }
                    }
                    SettingsRowDivider()
                    SettingsVideoSwitchRow(
                        icon = AbirIcons.Refresh,
                        title = "Auto-check updates",
                        subtitle = "Check periodically & notify on updates",
                        checked = settings.autoCheckUpdates,
                        onCheckedChange = onToggleAutoCheckUpdates
                    )
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = AbirIcons.InfoOutline,
                        title = "About ABIR PLAYER",
                        subtitle = "v${BuildConfig.VERSION_NAME} • Founder, specs & links",
                        onClick = { onOpenPage(SettingsPage.ABOUT) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }
        }
    }

    if (showDiagnosticsDialog) {
        IslandDiagnosticsDialog(onDismiss = { showDiagnosticsDialog = false })
    }

    if (showOverlayPermissionDialog) {
        com.example.ui.components.LiquidGlassDialogFrame(
            title = "Display over other apps",
            onDismiss = {
                showOverlayPermissionDialog = false
                onToggleDynamicIsland(false)
            },
            bottomButtons = {
                com.example.ui.components.GlassDialogPillButton(
                    text = "Cancel",
                    onClick = {
                        showOverlayPermissionDialog = false
                        awaitingOverlayGrant = false
                        onToggleDynamicIsland(false)
                    }
                )
                com.example.ui.components.GlassDialogPillButton(
                    text = "Allow",
                    primary = true,
                    onClick = {
                        showOverlayPermissionDialog = false
                        awaitingOverlayGrant = true
                        val intent = android.content.Intent(
                            android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:${context.packageName}")
                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        val opened = runCatching { context.startActivity(intent) }.isSuccess
                        if (!opened) {
                            awaitingOverlayGrant = false
                            onToggleDynamicIsland(false)
                        }
                    }
                )
            }
        ) {
            Text(
                text = "To show the Dynamic Island music pill while using other apps, please allow Abir Player to display over other apps.",
                color = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark)
            )
        }
    }
}

@Composable
private fun SettingsAppearancePage(
    settings: PlayerSettings,
    onChangeThemeMode: (AppThemeMode) -> Unit,
    onChangeBackgroundPreset: (BackgroundPreset) -> Unit,
    onChangeAccentPreset: (AccentPreset) -> Unit,
    onChangeCustomAccentHex: (Long?) -> Unit,
    onPickBackgroundPhoto: () -> Unit,
    onClearBackgroundPhoto: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .nestedScroll(boundaryNestedScroll),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        item {
            SettingsSectionHeader("THEME MODE")
            Spacer(modifier = Modifier.height(6.dp))
            LiquidGlassSegmentedBar(
                options = AppThemeMode.entries,
                selectedOption = settings.themeMode,
                labelFor = { it.label },
                onSelectOption = onChangeThemeMode,
                testTagFor = { "settings_theme_${it.name.lowercase()}" }
            )
        }

        item {
            SettingsSectionHeader("SURFACE & ACCENT")
            Spacer(modifier = Modifier.height(6.dp))
            SettingsGroupCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AbirIcons.Wallpaper,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Background Colors",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(BackgroundPreset.entries) { preset ->
                            val selected = preset == settings.backgroundPreset
                            val previewColors = if (palette.isDark) {
                                listOf(
                                    Color(preset.darkStartHex),
                                    Color(preset.darkMidHex),
                                    Color(preset.darkEndHex)
                                )
                            } else {
                                listOf(
                                    Color(preset.lightStartHex),
                                    Color(preset.lightMidHex),
                                    Color(preset.lightEndHex)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
                                    .clickable {
                                        performTapVibration(context, haptics)
                                        onChangeBackgroundPreset(preset)
                                    }
                                    .testTag("settings_bg_preset_${preset.name.lowercase()}")
                            ) {
                                val swatchScale by animateFloatAsState(
                                    targetValue = if (selected) 1.04f else 1f,
                                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                                    label = "bgPresetScale"
                                )
                                Box(
                                    modifier = Modifier
                                        .width(74.dp)
                                        .height(52.dp)
                                        .graphicsLayer {
                                            scaleX = swatchScale
                                            scaleY = swatchScale
                                        }
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Brush.linearGradient(previewColors))
                                        .border(
                                            BorderStroke(
                                                if (selected) 2.dp else 1.dp,
                                                if (selected) palette.accent else palette.glassBorder
                                            ),
                                            RoundedCornerShape(16.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(palette.accent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = AbirIcons.Check,
                                                contentDescription = preset.label,
                                                tint = palette.onAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) palette.accent else palette.textSecondary
                                )
                            }
                        }
                    }
                }

                SettingsRowDivider()

                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = AbirIcons.Palette,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Accent Color",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = settings.accentPreset.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                                .border(1.5.dp, palette.glassBorderAccent, CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(AccentPreset.entries) { preset ->
                            val selected = settings.customAccentHex == null && preset == settings.accentPreset
                            val swatchBrush = if (preset == AccentPreset.MONOCHROME_GLOW) {
                                Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFF0A0B10)))
                            } else {
                                val c = Color(preset.colorHex)
                                Brush.linearGradient(listOf(c, c))
                            }
                            val checkTint = when (preset) {
                                AccentPreset.MONOCHROME_GLOW -> if (palette.isDark) Color.Black else Color.White
                                AccentPreset.EMERALD, AccentPreset.AMBER -> Color.Black
                                else -> Color.White
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(56.dp)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable {
                                        performTapVibration(context, haptics)
                                        onChangeAccentPreset(preset)
                                    }
                                    .testTag("settings_accent_${preset.name.lowercase()}")
                            ) {
                                val accentScale by animateFloatAsState(
                                    targetValue = if (selected) 1.08f else 1f,
                                    animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
                                    label = "accentPresetScale"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .graphicsLayer {
                                            scaleX = accentScale
                                            scaleY = accentScale
                                        }
                                        .clip(CircleShape)
                                        .background(swatchBrush)
                                        .border(
                                            BorderStroke(
                                                if (selected) 2.2.dp else 1.dp,
                                                if (selected) palette.accent else palette.glassBorder
                                            ),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = AbirIcons.Check,
                                            contentDescription = preset.label,
                                            tint = checkTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) palette.accent else palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    CircularAccentColorWheel(
                        currentColor = palette.accent,
                        onSelectColorHex = onChangeCustomAccentHex
                    )
                }

                SettingsRowDivider()

                Column(modifier = Modifier.padding(16.dp)) {
                    val bgFile = settings.customBackgroundPath?.let { File(it) }?.takeIf { it.exists() }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Custom Wallpaper Photo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        if (bgFile != null) {
                            val previewDensity = LocalDensity.current
                            val previewPx = remember(previewDensity) {
                                with(previewDensity) { 36.dp.roundToPx() }.coerceIn(48, 192)
                            }
                            val previewReq = remember(bgFile, previewPx) {
                                ImageRequest.Builder(context)
                                    .data(bgFile)
                                    .size(previewPx, previewPx)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .build()
                            }
                            AsyncImage(
                                model = previewReq,
                                contentDescription = "Background Preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, palette.accent, RoundedCornerShape(10.dp))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPickBackgroundPhoto,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("settings_pick_background_button")
                        ) {
                            Icon(AbirIcons.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Choose Photo", fontWeight = FontWeight.Bold)
                        }
                        if (bgFile != null) {
                            OutlinedButton(
                                onClick = onClearBackgroundPhoto,
                                border = BorderStroke(1.dp, palette.glassBorder),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("settings_clear_background_button")
                            ) {
                                Text("Reset", fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SettingsMotionPage(
    settings: PlayerSettings,
    onToggleSnowfallOnRefresh: (Boolean) -> Unit
) {
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .nestedScroll(boundaryNestedScroll),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SettingsSectionHeader("ANIMATIONS")
                Spacer(modifier = Modifier.height(6.dp))
                SettingsGroupCard {
                    SettingsVideoSwitchRow(
                        icon = AbirIcons.Sparkles,
                        title = "Snowfall on refresh",
                        subtitle = "Play falling snow animation when pulling to refresh libraries",
                        checked = settings.snowfallOnRefresh,
                        onCheckedChange = onToggleSnowfallOnRefresh
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCustomizationPage(
    settings: PlayerSettings,
    onToggleResumeVideo: (Boolean) -> Unit,
    onToggleResumeAudio: (Boolean) -> Unit,
    onToggleAutoPlayNext: (Boolean) -> Unit,
    onToggleVideoBackgroundPlay: (Boolean) -> Unit,
    onToggleGestureControls: (Boolean) -> Unit
) {
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .nestedScroll(boundaryNestedScroll),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        item {
            SettingsSectionHeader("PLAYBACK")
            Spacer(modifier = Modifier.height(6.dp))
            SettingsGroupCard {
                SettingsVideoSwitchRow(
                    icon = AbirIcons.VideoFile,
                    title = "Resume video",
                    subtitle = "Continue videos from your last watched position",
                    checked = settings.resumeVideoPlayback,
                    onCheckedChange = onToggleResumeVideo
                )
                SettingsRowDivider()
                SettingsVideoSwitchRow(
                    icon = AbirIcons.MusicNote,
                    title = "Resume music",
                    subtitle = "Remember playback timestamp on audio tracks",
                    checked = settings.resumeAudioPlayback,
                    onCheckedChange = onToggleResumeAudio
                )
                SettingsRowDivider()
                SettingsVideoSwitchRow(
                    icon = AbirIcons.SkipNext,
                    title = "Auto-play next",
                    subtitle = "Advance automatically to the next track in queue",
                    checked = settings.autoPlayNextAudio,
                    onCheckedChange = onToggleAutoPlayNext
                )
                SettingsRowDivider()
                SettingsVideoSwitchRow(
                    icon = AbirIcons.Headphones,
                    title = "Video background play",
                    subtitle = "Keep playing video audio when leaving the player",
                    checked = settings.videoBackgroundPlay,
                    onCheckedChange = onToggleVideoBackgroundPlay
                )
                SettingsRowDivider()
                SettingsVideoSwitchRow(
                    icon = AbirIcons.Swipe,
                    title = "Swipe gestures",
                    subtitle = "Swipe vertically inside video player for brightness & volume",
                    checked = settings.gestureControlsEnabled,
                    onCheckedChange = onToggleGestureControls
                )
            }
        }
        }
    }
}

@Composable
private fun SettingsPerformancePage(
    settings: PlayerSettings,
    onChangeNetworkEngine: (PlaybackEngine) -> Unit,
    onChangeDefaultSpeed: (Float) -> Unit,
    onToggleVlcHwAccel: (Boolean) -> Unit
) {
    val palette = LocalAbirPalette.current
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .nestedScroll(boundaryNestedScroll),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        item {
            SettingsSectionHeader("STREAMING & SPEED")
            Spacer(modifier = Modifier.height(6.dp))
            SettingsGroupCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Network engine",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LiquidGlassSegmentedBar(
                        options = PlaybackEngine.entries,
                        selectedOption = settings.defaultNetworkEngine,
                        labelFor = { it.label },
                        onSelectOption = onChangeNetworkEngine
                    )
                }

                SettingsRowDivider()

                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Default playback speed",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { speed ->
                            LiquidGlassChip(
                                label = "${speed}x",
                                selected = speed == settings.defaultVideoSpeed,
                                onClick = { onChangeDefaultSpeed(speed) }
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionHeader("DECODING")
            Spacer(modifier = Modifier.height(6.dp))
            SettingsGroupCard {
                SettingsVideoSwitchRow(
                    icon = AbirIcons.Speed,
                    title = "Hardware decoding",
                    subtitle = "Use device MediaCodec hardware acceleration for streams",
                    checked = settings.vlcHardwareAcceleration,
                    onCheckedChange = onToggleVlcHwAccel
                )
            }
        }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val palette = LocalAbirPalette.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = palette.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAbirPalette.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.glassSurface)
            .border(1.dp, palette.divider, shape),
        content = content
    )
}

@Composable
private fun SettingsRowDivider() {
    val palette = LocalAbirPalette.current
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 0.8.dp,
        color = palette.divider.copy(alpha = 0.8f)
    )
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .tvFocusOutline(cornerRadius = 16.dp)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple()
            ) {
                performTapVibration(context, haptics)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.glassSurfaceElevated)
                .border(0.8.dp, palette.divider, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = AbirIcons.ChevronRight,
            contentDescription = null,
            tint = palette.textSecondary.copy(alpha = 0.72f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsVideoSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .tvFocusOutline(cornerRadius = 16.dp)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                role = Role.Switch
            ) {
                performTapVibration(context, haptics)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (checked) palette.accentContainer else palette.glassSurfaceElevated)
                .border(
                    0.8.dp,
                    if (checked) palette.accent.copy(alpha = 0.35f) else palette.divider,
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) palette.accent else palette.textSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        SettingsPillSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsPillSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = com.example.ui.components.rememberReduceMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (reduceMotion) {
            androidx.compose.animation.core.snap()
        } else {
            spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "settingsPillSwitch"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            palette.accent
        } else {
            palette.divider
        },
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else tween(180),
        label = "settingsPillTrack"
    )

    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 50.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch
            ) {
                performTapVibration(context, haptics)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(28.dp)
                .clip(CircleShape)
                .background(trackColor)
                .padding(horizontal = 3.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset((progress * 22.dp.toPx()).roundToInt(), 0) }
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
private fun CircularAccentColorWheel(
    currentColor: Color,
    onSelectColorHex: (Long) -> Unit
) {
    val palette = LocalAbirPalette.current
    val initialHsv = remember(currentColor.toArgb()) {
        FloatArray(3).also { AndroidColor.colorToHSV(currentColor.toArgb(), it) }
    }
    var hue by remember(currentColor.toArgb()) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(currentColor.toArgb()) { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember(currentColor.toArgb()) { mutableFloatStateOf(initialHsv[2].coerceIn(0.3f, 1f)) }

    val latestHue by rememberUpdatedState(hue)
    val latestSat by rememberUpdatedState(saturation)
    val latestBrightness by rememberUpdatedState(brightness)
    val latestOnSelect by rememberUpdatedState(onSelectColorHex)

    fun updateAt(offset: Offset, size: IntSize) {
        val radius = size.width.coerceAtMost(size.height) / 2f
        if (radius <= 0f) return
        val dx = offset.x - radius
        val dy = offset.y - radius
        val dist = hypot(dx, dy).coerceAtMost(radius)
        val angleDeg = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
        val sat = (dist / radius).coerceIn(0f, 1f)
        hue = angleDeg
        saturation = sat
        val argb = AndroidColor.HSVToColor(floatArrayOf(angleDeg, sat, latestBrightness))
        latestOnSelect(argb.toLong() and 0xFFFFFFFFL)
    }

    val hueSpectrum = remember {
        listOf(
            Color.Red,
            Color.Yellow,
            Color.Green,
            Color.Cyan,
            Color.Blue,
            Color.Magenta,
            Color.Red
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(184.dp)
                .clip(CircleShape)
                .border(1.5.dp, palette.glassBorder, CircleShape)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        updateAt(down.position, size)
                        drag(down.id) { change ->
                            change.consume()
                            updateAt(change.position, size)
                        }
                    }
                }
                .testTag("settings_color_wheel")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val center = Offset(r, r)
                drawCircle(
                    brush = Brush.sweepGradient(hueSpectrum, center = center),
                    radius = r,
                    center = center
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color.Transparent),
                        center = center,
                        radius = r
                    ),
                    radius = r,
                    center = center
                )
                if (latestBrightness < 1f) {
                    drawCircle(
                        color = Color.Black.copy(alpha = (1f - latestBrightness).coerceIn(0f, 0.75f)),
                        radius = r,
                        center = center
                    )
                }
                val rad = latestHue * (PI.toFloat() / 180f)
                val thumbX = center.x + cos(rad) * (latestSat * r)
                val thumbY = center.y + sin(rad) * (latestSat * r)
                val thumbCenter = Offset(thumbX, thumbY)
                drawCircle(
                    color = Color(AndroidColor.HSVToColor(floatArrayOf(latestHue, latestSat, latestBrightness))),
                    radius = 12.dp.toPx(),
                    center = thumbCenter
                )
                drawCircle(
                    color = Color.White,
                    radius = 12.dp.toPx(),
                    center = thumbCenter,
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.55f),
                    radius = 13.5.dp.toPx(),
                    center = thumbCenter,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Slider(
            value = brightness,
            onValueChange = { v ->
                brightness = v
                val argb = AndroidColor.HSVToColor(floatArrayOf(latestHue, latestSat, v))
                onSelectColorHex(argb.toLong() and 0xFFFFFFFFL)
            },
            valueRange = 0.30f..1.0f,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.textSecondary.copy(alpha = 0.25f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_color_brightness_slider")
        )
    }
}

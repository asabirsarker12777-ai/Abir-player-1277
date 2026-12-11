package com.example.ui.screens

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.BuildConfig
import com.example.R
import com.example.data.preferences.PlayerSettings
import com.example.data.update.AppUpdateUiState
import com.example.model.AccentPreset
import com.example.model.AppThemeMode
import com.example.model.BackgroundPreset
import com.example.model.PlaybackEngine
import com.example.ui.components.AbirIcons
import com.example.ui.components.FrostedCircleIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassSegmentedBar
import com.example.ui.components.LiquidGlassToggle
import com.example.ui.components.accentGlowHalo
import com.example.ui.components.performTapVibration
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.components.springPressScale
import com.example.ui.theme.AbirOptionColors
import com.example.ui.theme.LocalAbirPalette
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class SettingsSection(val title: String) {
    HOME("Settings"),
    APPEARANCE("Appearance"),
    LIQUID_GLASS("Blur & Liquid Glass"),
    PLAYBACK("Playback"),
    PRIVACY("Privacy"),
    UPDATES_LIBRARY("Updates & Library")
}

private data class GlassPresetLevel(
    val label: String,
    val value: Float
)

private val GLASS_PRESET_LEVELS = listOf(
    GlassPresetLevel("Subtle", 0.20f),
    GlassPresetLevel("Balanced", 0.45f),
    GlassPresetLevel("Frosted", 0.72f),
    GlassPresetLevel("Strong", 0.95f)
)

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
    onOpenPrivateFolder: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onRescanLibraries: () -> Unit,
    appUpdateState: AppUpdateUiState = AppUpdateUiState.Idle,
    @Suppress("UNUSED_PARAMETER") onSaveUpdateUrl: (String) -> Unit = {},
    onToggleAutoCheckUpdates: (Boolean) -> Unit = {},
    onToggleSnowfallOnRefresh: (Boolean) -> Unit = {},
    onToggleLiquidGlass: (Boolean) -> Unit = {},
    onChangeLiquidGlassIntensity: (Float) -> Unit = {},
    onCheckForUpdates: (String) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onCopiedUpdateTemplate: () -> Unit = {}
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    var currentSection by remember { mutableStateOf(SettingsSection.HOME) }

    val handleBack: () -> Unit = {
        when {
            currentSection != SettingsSection.HOME -> currentSection = SettingsSection.HOME
            searchQuery.isNotEmpty() -> searchQuery = ""
            else -> onBack()
        }
    }

    BackHandler(onBack = handleBack)

    val q = searchQuery.trim().lowercase()
    fun matches(vararg keywords: String): Boolean =
        q.isEmpty() || keywords.any { it.lowercase().contains(q) }

    val settingsHazeState = rememberHazeState(
        blurEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && palette.liquidGlassEnabled
    )
    val topBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val headerFadeBrush = remember(palette.background) {
        Brush.verticalGradient(
            listOf(
                palette.background.copy(alpha = 0.86f),
                palette.background.copy(alpha = 0.56f),
                Color.Transparent
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        AnimatedContent(
            targetState = currentSection,
            transitionSpec = {
                val forward = targetState != SettingsSection.HOME
                val slideSpec = spring<androidx.compose.ui.unit.IntOffset>(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
                if (forward) {
                    (slideInHorizontally(slideSpec) { it / 4 } + fadeIn(tween(180)))
                        .togetherWith(slideOutHorizontally(slideSpec) { -it / 6 } + fadeOut(tween(140)))
                } else {
                    (slideInHorizontally(slideSpec) { -it / 4 } + fadeIn(tween(180)))
                        .togetherWith(slideOutHorizontally(slideSpec) { it / 6 } + fadeOut(tween(140)))
                }
            },
            label = "settingsSectionTransition",
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = settingsHazeState)
        ) { section ->
            val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(boundaryNestedScroll),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = topBarPadding + 78.dp,
                    bottom = bottomBarPadding + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (section) {
                    SettingsSection.HOME -> {
                        // Pill Search Bar matching reference UI
                        item(key = "home_search") {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        "Search settings",
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textSecondary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        AbirIcons.Search,
                                        contentDescription = null,
                                        tint = palette.textSecondary
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                AbirIcons.Close,
                                                contentDescription = "Clear search",
                                                tint = palette.textSecondary
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(26.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = palette.textPrimary,
                                    unfocusedTextColor = palette.textPrimary,
                                    cursorColor = palette.accent,
                                    focusedBorderColor = palette.accent,
                                    unfocusedBorderColor = palette.glassBorder,
                                    focusedContainerColor = palette.glassSurface,
                                    unfocusedContainerColor = palette.glassSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_search_input")
                            )
                        }

                        if (q.isEmpty()) {
                            // Identity Card matching reference "Hello, ..." card
                            item(key = "home_identity") {
                                LiquidGlassCard(
                                    cornerRadius = 24.dp,
                                    highlighted = true
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_abir_app_logo),
                                            contentDescription = "ABIR PLAYER",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .accentGlowHalo(
                                                    palette.accentGlow,
                                                    cornerRadius = 18.dp,
                                                    spread = 4.dp
                                                )
                                                .clip(RoundedCornerShape(18.dp))
                                                .border(
                                                    1.dp,
                                                    palette.glassHighlight,
                                                    RoundedCornerShape(18.dp)
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Hello, ABIR PLAYER",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = palette.textPrimary
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${settings.themeMode.label} • ${settings.backgroundPreset.label} • v${BuildConfig.VERSION_NAME}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = palette.accentContainer
                                        ) {
                                            Text(
                                                text = "STUDIO",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = palette.accent,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Categorized Menu Card matching reference navigation rows
                            item(key = "home_categories") {
                                val glassPercent = (settings.liquidGlassIntensity * 100).roundToInt()
                                val glassSummary = if (settings.liquidGlassEnabled) {
                                    "White Frost $glassPercent% • Snowfall ${if (settings.snowfallOnRefresh) "On" else "Off"}"
                                } else {
                                    "Disabled • Snowfall ${if (settings.snowfallOnRefresh) "On" else "Off"}"
                                }
                                val vaultSummary = if (!settings.privatePinHash.isNullOrBlank()) {
                                    "Private Folder • ${settings.privateLockType.label} lock"
                                } else {
                                    "Private Folder • Set up lock"
                                }
                                LiquidGlassCard(cornerRadius = 24.dp) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    ) {
                                        SettingsCategoryNavRow(
                                            icon = AbirIcons.Palette,
                                            title = "Appearance",
                                            subtitle = "${settings.themeMode.label} • ${settings.backgroundPreset.label} • ${settings.accentPreset.label}",
                                            badgeGradient = listOf(Color(0xFF4F46E5), Color(0xFF06B6D4)),
                                            testTag = "settings_cat_appearance",
                                            onClick = { currentSection = SettingsSection.APPEARANCE }
                                        )
                                        SettingsCategoryDivider()
                                        SettingsCategoryNavRow(
                                            icon = AbirIcons.BrightnessHigh,
                                            title = "Blur & Liquid Glass",
                                            subtitle = glassSummary,
                                            badgeGradient = listOf(Color(0xFF38BDF8), Color(0xFF6366F1)),
                                            testTag = "settings_cat_liquid_glass",
                                            onClick = { currentSection = SettingsSection.LIQUID_GLASS }
                                        )
                                        SettingsCategoryDivider()
                                        SettingsCategoryNavRow(
                                            icon = AbirIcons.PlayArrow,
                                            title = "Playback",
                                            subtitle = "${settings.defaultNetworkEngine.label} • ${settings.defaultVideoSpeed}x • Audio & Sleep Timer",
                                            badgeGradient = listOf(AbirOptionColors.MusicRose, AbirOptionColors.MusicPlum),
                                            testTag = "settings_cat_playback",
                                            onClick = { currentSection = SettingsSection.PLAYBACK }
                                        )
                                        SettingsCategoryDivider()
                                        SettingsCategoryNavRow(
                                            icon = AbirIcons.Lock,
                                            title = "Privacy",
                                            subtitle = vaultSummary,
                                            badgeGradient = listOf(AbirOptionColors.VaultTeal, AbirOptionColors.VaultBlue),
                                            testTag = "settings_cat_privacy",
                                            onClick = { currentSection = SettingsSection.PRIVACY }
                                        )
                                        SettingsCategoryDivider()
                                        SettingsCategoryNavRow(
                                            icon = AbirIcons.Download,
                                            title = "Updates & Library",
                                            subtitle = "v${BuildConfig.VERSION_NAME} • ${if (settings.autoCheckUpdates) "Auto-check on" else "Manual check"}",
                                            badgeGradient = listOf(AbirOptionColors.DownloadCyan, AbirOptionColors.DownloadIndigo),
                                            testTag = "settings_cat_updates",
                                            onClick = { currentSection = SettingsSection.UPDATES_LIBRARY }
                                        )
                                    }
                                }
                            }

                            item(key = "home_rescan") {
                                RescanLibrariesButton(
                                    onClick = {
                                        performTapVibration(context, haptics)
                                        onRescanLibraries()
                                    }
                                )
                            }
                        } else {
                            // Inline live search results across all real settings
                            val showAppearanceSearch =
                                matches("appearance", "theme", "dark", "white", "light", "system", "mode") ||
                                    matches("background", "gradient", "obsidian", "blue", "color", "wallpaper", "photo") ||
                                    matches("accent", "wheel", "palette", "tint")
                            val showGlassSearch =
                                matches("liquid", "glass", "blur", "frost", "frosted", "transparent", "opacity", "intensity", "snowfall", "refresh")
                            val showPlaybackSearch =
                                matches("network", "engine", "vlc", "exo", "auto", "speed", "playback", "rate") ||
                                    matches("resume", "background", "auto-play", "gesture", "swipe", "hardware", "decoding") ||
                                    matches("audio", "output", "sleep", "timer", "headphones")
                            val showPrivacySearch =
                                matches("privacy", "private", "folder", "vault", "lock", "pin", "pattern")
                            val showUpdatesSearch =
                                matches("update", "version", "apk", "release", "check", "auto-check")
                            val showRescanSearch =
                                matches("rescan", "media", "library", "scan", "storage")

                            if (showAppearanceSearch) {
                                item(key = "search_appearance") {
                                    AppearanceSettingsContent(
                                        settings = settings,
                                        onChangeThemeMode = onChangeThemeMode,
                                        onChangeBackgroundPreset = onChangeBackgroundPreset,
                                        onChangeAccentPreset = onChangeAccentPreset,
                                        onChangeCustomAccentHex = onChangeCustomAccentHex,
                                        onPickBackgroundPhoto = onPickBackgroundPhoto,
                                        onClearBackgroundPhoto = onClearBackgroundPhoto
                                    )
                                }
                            }

                            if (showGlassSearch) {
                                item(key = "search_glass") {
                                    LiquidGlassSettingsContent(
                                        settings = settings,
                                        onToggleLiquidGlass = onToggleLiquidGlass,
                                        onChangeLiquidGlassIntensity = onChangeLiquidGlassIntensity,
                                        onToggleSnowfallOnRefresh = onToggleSnowfallOnRefresh
                                    )
                                }
                            }

                            if (showPlaybackSearch) {
                                item(key = "search_playback") {
                                    PlaybackSettingsContent(
                                        settings = settings,
                                        onChangeNetworkEngine = onChangeNetworkEngine,
                                        onChangeDefaultSpeed = onChangeDefaultSpeed,
                                        onToggleResumeVideo = onToggleResumeVideo,
                                        onToggleResumeAudio = onToggleResumeAudio,
                                        onToggleVideoBackgroundPlay = onToggleVideoBackgroundPlay,
                                        onToggleAutoPlayNext = onToggleAutoPlayNext,
                                        onToggleGestureControls = onToggleGestureControls,
                                        onToggleVlcHwAccel = onToggleVlcHwAccel,
                                        onOpenAudioOutput = onOpenAudioOutput,
                                        onOpenSleepTimer = onOpenSleepTimer
                                    )
                                }
                            }

                            if (showPrivacySearch) {
                                item(key = "search_privacy") {
                                    PrivacySettingsContent(
                                        settings = settings,
                                        onOpenPrivateFolder = onOpenPrivateFolder
                                    )
                                }
                            }

                            if (showUpdatesSearch) {
                                item(key = "search_updates") {
                                    UpdatesSettingsContent(
                                        settings = settings,
                                        appUpdateState = appUpdateState,
                                        onToggleAutoCheckUpdates = onToggleAutoCheckUpdates,
                                        onCheckForUpdates = onCheckForUpdates
                                    )
                                }
                            }

                            if (showRescanSearch) {
                                item(key = "search_rescan") {
                                    RescanLibrariesButton(
                                        onClick = {
                                            performTapVibration(context, haptics)
                                            onRescanLibraries()
                                        }
                                    )
                                }
                            }

                            if (!showAppearanceSearch && !showGlassSearch && !showPlaybackSearch &&
                                !showPrivacySearch && !showUpdatesSearch && !showRescanSearch
                            ) {
                                item(key = "search_empty") {
                                    LiquidGlassCard(cornerRadius = 22.dp) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                imageVector = AbirIcons.Search,
                                                contentDescription = null,
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "No matching settings",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = "Try Theme, Liquid Glass, Speed, Private Folder, or Updates.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSection.APPEARANCE -> {
                        item(key = "section_appearance") {
                            AppearanceSettingsContent(
                                settings = settings,
                                onChangeThemeMode = onChangeThemeMode,
                                onChangeBackgroundPreset = onChangeBackgroundPreset,
                                onChangeAccentPreset = onChangeAccentPreset,
                                onChangeCustomAccentHex = onChangeCustomAccentHex,
                                onPickBackgroundPhoto = onPickBackgroundPhoto,
                                onClearBackgroundPhoto = onClearBackgroundPhoto
                            )
                        }
                    }

                    SettingsSection.LIQUID_GLASS -> {
                        item(key = "section_liquid_glass") {
                            LiquidGlassSettingsContent(
                                settings = settings,
                                onToggleLiquidGlass = onToggleLiquidGlass,
                                onChangeLiquidGlassIntensity = onChangeLiquidGlassIntensity,
                                onToggleSnowfallOnRefresh = onToggleSnowfallOnRefresh
                            )
                        }
                    }

                    SettingsSection.PLAYBACK -> {
                        item(key = "section_playback") {
                            PlaybackSettingsContent(
                                settings = settings,
                                onChangeNetworkEngine = onChangeNetworkEngine,
                                onChangeDefaultSpeed = onChangeDefaultSpeed,
                                onToggleResumeVideo = onToggleResumeVideo,
                                onToggleResumeAudio = onToggleResumeAudio,
                                onToggleVideoBackgroundPlay = onToggleVideoBackgroundPlay,
                                onToggleAutoPlayNext = onToggleAutoPlayNext,
                                onToggleGestureControls = onToggleGestureControls,
                                onToggleVlcHwAccel = onToggleVlcHwAccel,
                                onOpenAudioOutput = onOpenAudioOutput,
                                onOpenSleepTimer = onOpenSleepTimer
                            )
                        }
                    }

                    SettingsSection.PRIVACY -> {
                        item(key = "section_privacy") {
                            PrivacySettingsContent(
                                settings = settings,
                                onOpenPrivateFolder = onOpenPrivateFolder
                            )
                        }
                    }

                    SettingsSection.UPDATES_LIBRARY -> {
                        item(key = "section_updates") {
                            UpdatesSettingsContent(
                                settings = settings,
                                appUpdateState = appUpdateState,
                                onToggleAutoCheckUpdates = onToggleAutoCheckUpdates,
                                onCheckForUpdates = onCheckForUpdates
                            )
                        }
                        item(key = "section_updates_rescan") {
                            RescanLibrariesButton(
                                onClick = {
                                    performTapVibration(context, haptics)
                                    onRescanLibraries()
                                }
                            )
                        }
                    }
                }
            }
        }

        // Floating header with live-blurred circular back button (scrolling items glide & blur underneath)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(headerFadeBrush)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FrostedCircleIconButton(
                    icon = AbirIcons.ArrowBack,
                    contentDescription = "Back",
                    onClick = handleBack,
                    hazeState = settingsHazeState,
                    modifier = Modifier.testTag("settings_back_button")
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = currentSection.title,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AppearanceSettingsContent(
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

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Theme & Background Presets
        LiquidGlassCard(cornerRadius = 22.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Select app appearance",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                LiquidGlassSegmentedBar(
                    options = AppThemeMode.entries,
                    selectedOption = settings.themeMode,
                    labelFor = { it.label },
                    onSelectOption = onChangeThemeMode,
                    testTagFor = { "settings_theme_${it.name.lowercase()}" }
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Background Colors",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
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
                            Box(
                                modifier = Modifier
                                    .width(74.dp)
                                    .height(52.dp)
                                    .accentGlowHalo(
                                        glowColor = palette.accentGlow,
                                        enabled = selected,
                                        cornerRadius = 16.dp,
                                        spread = 4.dp
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.linearGradient(previewColors))
                                    .border(
                                        BorderStroke(
                                            if (selected) 2.2.dp else 1.dp,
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
                                fontWeight = FontWeight.Bold,
                                color = if (selected) palette.accent else palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Custom Wallpaper Card
        LiquidGlassCard(cornerRadius = 22.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                val bgFile = settings.customBackgroundPath?.let { File(it) }?.takeIf { it.exists() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Custom Wallpaper Photo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (bgFile != null) "Custom photo active behind glass" else "Use a personal photo behind frosted glass",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    if (bgFile != null) {
                        val previewDensity = LocalDensity.current
                        val previewPx = remember(previewDensity) {
                            with(previewDensity) { 42.dp.roundToPx() }.coerceIn(48, 192)
                        }
                        val previewReq = remember(bgFile, previewPx) {
                            ImageRequest.Builder(context)
                                .data(bgFile)
                                .size(previewPx, previewPx)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .build()
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        AsyncImage(
                            model = previewReq,
                            contentDescription = "Background Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.2.dp, palette.accent, RoundedCornerShape(12.dp))
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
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
                            .accentGlowHalo(palette.accentGlow, cornerRadius = 22.dp, spread = 4.dp)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("settings_pick_background_button")
                    ) {
                        Icon(AbirIcons.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Choose Photo", fontWeight = FontWeight.ExtraBold)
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
                            Text("Reset", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        }
                    }
                }
            }
        }

        // Accent Swatches & Color Wheel Card
        LiquidGlassCard(cornerRadius = 22.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsBadgeIcon(
                        icon = AbirIcons.Palette,
                        gradient = listOf(Color(0xFFD91E41), Color(0xFF9333EA))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Accent Color",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (settings.customAccentHex != null) "Custom Tint" else settings.accentPreset.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .accentGlowHalo(palette.accentGlow, cornerRadius = 12.dp, spread = 3.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                            .border(1.5.dp, palette.glassBorderAccent, CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(AccentPreset.entries) { preset ->
                        val selected = settings.customAccentHex == null && preset == settings.accentPreset
                        val swatchBrush = if (preset == AccentPreset.MONOCHROME_GLOW) {
                            Brush.linearGradient(
                                listOf(Color(0xFFFFFFFF), Color(0xFF0A0B10))
                            )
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
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .accentGlowHalo(
                                        glowColor = palette.accentGlow,
                                        enabled = selected,
                                        cornerRadius = 21.dp,
                                        spread = 4.dp
                                    )
                                    .clip(CircleShape)
                                    .background(swatchBrush)
                                    .border(
                                        BorderStroke(
                                            if (selected) 2.5.dp else 1.dp,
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
                                fontWeight = FontWeight.Bold,
                                color = if (selected) palette.accent else palette.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                CircularAccentColorWheel(
                    currentColor = palette.accent,
                    onSelectColorHex = { hex -> onChangeCustomAccentHex(hex) }
                )
            }
        }
    }
}

@Composable
private fun LiquidGlassSettingsContent(
    settings: PlayerSettings,
    onToggleLiquidGlass: (Boolean) -> Unit,
    onChangeLiquidGlassIntensity: (Float) -> Unit,
    onToggleSnowfallOnRefresh: (Boolean) -> Unit
) {
    val palette = LocalAbirPalette.current
    val intensityPercent = (settings.liquidGlassIntensity * 100).roundToInt()
    val previewHazeState = rememberHazeState(
        blurEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && settings.liquidGlassEnabled
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Live translucent white frosted glass preview blurring crisp glowing orbs behind the glass lens
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, palette.glassBorder, RoundedCornerShape(24.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = previewHazeState)
                    .background(Brush.linearGradient(palette.backgroundGradient))
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .offset(x = 18.dp, y = 12.dp)
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = 0.85f))
                )
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = (-22).dp, y = (-10).dp)
                        .clip(CircleShape)
                        .background(Color(0xFF38BDF8).copy(alpha = 0.82f))
                )
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .align(Alignment.Center)
                        .offset(x = 24.dp, y = (-14).dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE879F9).copy(alpha = 0.72f))
                )
            }

            LiquidGlassCard(
                cornerRadius = 20.dp,
                enableLiveBlur = true,
                hazeStateOverride = previewHazeState,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsBadgeIcon(
                        icon = AbirIcons.BrightnessHigh,
                        gradient = listOf(Color(0xFF38BDF8), Color(0xFF818CF8))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "White Frost Preview",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (settings.liquidGlassEnabled) {
                                "Translucent white glass • $intensityPercent% frost"
                            } else {
                                "Solid surface mode active"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        // Liquid Glass Toggle + Intensity Slider + Presets
        LiquidGlassCard(cornerRadius = 22.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Liquid Glass",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Translucent white frost, specular edge light, and backdrop blur across cards, sheets, mini player, and navigation bar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    LiquidGlassToggle(
                        checked = settings.liquidGlassEnabled,
                        onCheckedChange = onToggleLiquidGlass,
                        modifier = Modifier.testTag("settings_liquid_glass_toggle")
                    )
                }

                HorizontalDivider(color = palette.glassBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Glass Frost & Blur",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Adjust white glass opacity and backdrop blur",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.accentContainer
                    ) {
                        Text(
                            text = "$intensityPercent%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Slider(
                    value = settings.liquidGlassIntensity,
                    onValueChange = { value ->
                        onChangeLiquidGlassIntensity(value.coerceIn(0f, 1f))
                    },
                    enabled = settings.liquidGlassEnabled,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.textSecondary.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_glass_intensity_slider")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GLASS_PRESET_LEVELS) { level ->
                        val isSelected = settings.liquidGlassEnabled &&
                            abs(settings.liquidGlassIntensity - level.value) < 0.05f
                        LiquidGlassChip(
                            label = level.label,
                            selected = isSelected,
                            onClick = {
                                if (!settings.liquidGlassEnabled) {
                                    onToggleLiquidGlass(true)
                                }
                                onChangeLiquidGlassIntensity(level.value)
                            },
                            modifier = Modifier.testTag("settings_glass_preset_${level.label.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = palette.glassBorder)

                SettingsSwitchRow(
                    title = "Snowfall on Refresh",
                    checked = settings.snowfallOnRefresh,
                    onCheckedChange = onToggleSnowfallOnRefresh
                )
            }
        }
    }
}

@Composable
private fun PlaybackSettingsContent(
    settings: PlayerSettings,
    onChangeNetworkEngine: (PlaybackEngine) -> Unit,
    onChangeDefaultSpeed: (Float) -> Unit,
    onToggleResumeVideo: (Boolean) -> Unit,
    onToggleResumeAudio: (Boolean) -> Unit,
    onToggleVideoBackgroundPlay: (Boolean) -> Unit,
    onToggleAutoPlayNext: (Boolean) -> Unit,
    onToggleGestureControls: (Boolean) -> Unit,
    onToggleVlcHwAccel: (Boolean) -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSleepTimer: () -> Unit
) {
    val palette = LocalAbirPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LiquidGlassCard(cornerRadius = 22.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Network Engine",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                LiquidGlassSegmentedBar(
                    options = PlaybackEngine.entries,
                    selectedOption = settings.defaultNetworkEngine,
                    labelFor = { it.label },
                    onSelectOption = onChangeNetworkEngine
                )

                Text(
                    text = "Playback Speed",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.glassSurface)
                        .border(0.95.dp, palette.glassBorder, RoundedCornerShape(22.dp))
                        .padding(4.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { speed ->
                            LiquidGlassChip(
                                label = "${speed}x",
                                selected = speed == settings.defaultVideoSpeed,
                                onClick = { onChangeDefaultSpeed(speed) }
                            )
                        }
                    }
                }

                SettingsSwitchRow(
                    title = "Resume Video",
                    checked = settings.resumeVideoPlayback,
                    onCheckedChange = onToggleResumeVideo
                )
                SettingsSwitchRow(
                    title = "Resume Music",
                    checked = settings.resumeAudioPlayback,
                    onCheckedChange = onToggleResumeAudio
                )
                SettingsSwitchRow(
                    title = "Video Background Play",
                    checked = settings.videoBackgroundPlay,
                    onCheckedChange = onToggleVideoBackgroundPlay
                )
                SettingsSwitchRow(
                    title = "Auto-Play Next",
                    checked = settings.autoPlayNextAudio,
                    onCheckedChange = onToggleAutoPlayNext
                )
                SettingsSwitchRow(
                    title = "Swipe Gestures",
                    checked = settings.gestureControlsEnabled,
                    onCheckedChange = onToggleGestureControls
                )
                SettingsSwitchRow(
                    title = "Hardware Decoding",
                    checked = settings.vlcHardwareAcceleration,
                    onCheckedChange = onToggleVlcHwAccel
                )
            }
        }

        LiquidGlassCard(cornerRadius = 22.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SettingsActionRow(
                    icon = AbirIcons.Headphones,
                    title = "Audio Output",
                    badgeGradient = listOf(AbirOptionColors.OutputMagenta, AbirOptionColors.OutputViolet),
                    onClick = onOpenAudioOutput
                )
                SettingsActionRow(
                    icon = AbirIcons.Timer,
                    title = "Sleep Timer",
                    badgeGradient = listOf(AbirOptionColors.TimerGold, AbirOptionColors.TimerOrange),
                    onClick = onOpenSleepTimer
                )
            }
        }
    }
}

@Composable
private fun PrivacySettingsContent(
    settings: PlayerSettings,
    onOpenPrivateFolder: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val hasLock = !settings.privatePinHash.isNullOrBlank()
    LiquidGlassCard(cornerRadius = 22.dp) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Private Vault",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary
            )
            Text(
                text = if (hasLock) {
                    "Protected with ${settings.privateLockType.label} lock. Keep personal videos and audio hidden inside your vault."
                } else {
                    "Protect private videos and audio with PIN, Pattern, or Alphanumeric lock."
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            SettingsActionRow(
                icon = AbirIcons.Lock,
                title = "Open Private Folder",
                badgeGradient = listOf(AbirOptionColors.VaultTeal, AbirOptionColors.VaultBlue),
                onClick = onOpenPrivateFolder
            )
        }
    }
}

@Composable
private fun UpdatesSettingsContent(
    settings: PlayerSettings,
    appUpdateState: AppUpdateUiState,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onCheckForUpdates: (String) -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    LiquidGlassCard(cornerRadius = 22.dp) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    SettingsBadgeIcon(
                        icon = AbirIcons.Download,
                        gradient = listOf(AbirOptionColors.DownloadCyan, AbirOptionColors.DownloadIndigo)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Check for updates",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Get the latest version • v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                val checkInteraction = remember { MutableInteractionSource() }
                val isChecking = appUpdateState is AppUpdateUiState.Checking
                val isDownloading = appUpdateState is AppUpdateUiState.Downloading
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 78.dp, minHeight = 40.dp)
                        .accentGlowHalo(
                            glowColor = palette.accentGlow.copy(alpha = palette.accentGlow.alpha * 0.7f),
                            enabled = !isChecking && !isDownloading,
                            cornerRadius = 20.dp,
                            spread = 3.dp
                        )
                        .springPressScale(checkInteraction, pressedScale = 0.94f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(palette.glassSurfaceElevated, palette.glassSurface)
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (palette.isDark) 0.42f else 0.96f),
                                    palette.glassBorder
                                )
                            ),
                            RoundedCornerShape(20.dp)
                        )
                        .clickable(
                            interactionSource = checkInteraction,
                            indication = androidx.compose.material3.ripple(),
                            enabled = !isChecking && !isDownloading
                        ) {
                            performTapVibration(context, haptics)
                            onCheckForUpdates(settings.updateManifestUrl)
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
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
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.glassBorder)

            SettingsSwitchRow(
                title = "Auto-Check on Launch",
                checked = settings.autoCheckUpdates,
                onCheckedChange = onToggleAutoCheckUpdates
            )
        }
    }
}

@Composable
private fun SettingsCategoryNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeGradient: List<Color>,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .springPressScale(interaction, pressedScale = 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple()
            ) {
                performTapVibration(context, haptics)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsBadgeIcon(icon = icon, gradient = badgeGradient)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = AbirIcons.ChevronRight,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsCategoryDivider() {
    val palette = LocalAbirPalette.current
    HorizontalDivider(
        modifier = Modifier.padding(start = 64.dp, end = 16.dp),
        color = palette.glassBorder.copy(alpha = 0.65f)
    )
}

@Composable
private fun RescanLibrariesButton(onClick: () -> Unit) {
    val palette = LocalAbirPalette.current
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = palette.onAccent
        ),
        modifier = Modifier
            .fillMaxWidth()
            .accentGlowHalo(palette.accentGlow, cornerRadius = 24.dp, spread = 5.dp)
            .defaultMinSize(minHeight = 50.dp)
            .testTag("settings_rescan_button")
    ) {
        Icon(AbirIcons.Refresh, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Rescan Media Libraries", fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun SettingsBadgeIcon(
    icon: ImageVector,
    gradient: List<Color>
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(gradient)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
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

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .accentGlowHalo(
                glowColor = palette.accentGlow.copy(alpha = palette.accentGlow.alpha * 0.65f),
                enabled = checked,
                cornerRadius = 18.dp,
                spread = 3.dp
            )
            .springPressScale(interaction, pressedScale = 0.98f)
            .clip(shape)
            .background(
                if (checked) {
                    Brush.horizontalGradient(
                        listOf(
                            palette.accentContainer.copy(alpha = (palette.accentContainer.alpha + 0.04f).coerceAtMost(0.28f)),
                            palette.glassSurface
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            palette.glassSurfaceElevated.copy(alpha = 0.72f),
                            palette.glassSurface.copy(alpha = 0.68f)
                        )
                    )
                }
            )
            .border(
                width = 0.95.dp,
                brush = Brush.verticalGradient(
                    if (checked) {
                        listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.44f else 0.95f),
                            palette.accent.copy(alpha = 0.42f)
                        )
                    } else {
                        listOf(
                            palette.glassHighlight.copy(alpha = if (palette.isDark) 0.45f else 0.9f),
                            palette.glassBorder
                        )
                    }
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple()
            ) {
                performTapVibration(context, haptics)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .defaultMinSize(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        LiquidGlassToggle(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    badgeGradient: List<Color>,
    onClick: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .accentGlowHalo(
                glowColor = palette.accentGlow.copy(alpha = palette.accentGlow.alpha * 0.45f),
                cornerRadius = 18.dp,
                spread = 3.dp
            )
            .springPressScale(interaction, pressedScale = 0.975f)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.glassSurfaceElevated.copy(alpha = 0.78f),
                        palette.glassSurface.copy(alpha = 0.72f)
                    )
                )
            )
            .border(
                width = 0.95.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        palette.glassHighlight.copy(alpha = if (palette.isDark) 0.48f else 0.95f),
                        palette.glassBorder
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple()
            ) {
                performTapVibration(context, haptics)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .defaultMinSize(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsBadgeIcon(icon = icon, gradient = badgeGradient)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = AbirIcons.ChevronRight,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

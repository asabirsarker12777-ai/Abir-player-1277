package com.example.ui.screens

import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.preferences.PlayerSettings
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateUiState
import com.example.model.AccentPreset
import com.example.model.AppThemeMode
import com.example.model.BackgroundPreset
import com.example.model.PlaybackEngine
import com.example.ui.components.AbirIcons
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.UpdateGuideDialog
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.theme.AbirOptionColors
import com.example.ui.theme.LocalAbirPalette
import java.io.File
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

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
    onSaveUpdateUrl: (String) -> Unit = {},
    onToggleAutoCheckUpdates: (Boolean) -> Unit = {},
    onToggleSnowfallOnRefresh: (Boolean) -> Unit = {},
    onCheckForUpdates: (String) -> Unit = {},
    onCopiedUpdateTemplate: () -> Unit = {}
) {
    val palette = LocalAbirPalette.current
    var showUpdateGuide by remember { mutableStateOf(false) }
    var draftUpdateUrl by remember(settings.updateManifestUrl) {
        mutableStateOf(settings.updateManifestUrl)
    }
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = AbirIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.accent
                )
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary
            )
        }

        val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(boundaryNestedScroll),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Theme Mode (Dark / White / System)
            item {
                val themeTint = palette.optionTint(AbirOptionColors.NetworkIndigo, AbirOptionColors.NetworkSky)
                LiquidGlassCard(
                    cornerRadius = 22.dp,
                    gradientColors = themeTint.gradientColors,
                    borderAccentColor = themeTint.accent
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Theme Mode",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AppThemeMode.entries) { mode ->
                                LiquidGlassChip(
                                    label = mode.label,
                                    selected = mode == settings.themeMode,
                                    onClick = { onChangeThemeMode(mode) }
                                )
                            }
                        }
                    }
                }
            }

            // Background Style Gradient Presets (syncs with Dark & White themes)
            item {
                val bgTint = palette.optionTint(AbirOptionColors.VideoBlue, AbirOptionColors.NetworkIndigo)
                LiquidGlassCard(
                    cornerRadius = 22.dp,
                    gradientColors = bgTint.gradientColors,
                    borderAccentColor = bgTint.accent
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AbirIcons.Wallpaper,
                                contentDescription = null,
                                tint = bgTint.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Background Colors",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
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
                                        .clickable { onChangeBackgroundPreset(preset) }
                                        .testTag("settings_bg_preset_${preset.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(74.dp)
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Brush.linearGradient(previewColors))
                                            .border(
                                                BorderStroke(
                                                    if (selected) 2.5.dp else 1.dp,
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
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (selected) palette.accent else palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Accent Color Picker (Presets + Circular Free-Color Wheel)
            item {
                LiquidGlassCard(cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AbirIcons.Palette,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Accent Color",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                                    .border(1.5.dp, palette.textPrimary.copy(alpha = 0.7f), CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AccentPreset.entries.forEach { preset ->
                                val swatchColor = Color(preset.colorHex)
                                val selected = settings.customAccentHex == null && preset == settings.accentPreset
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onChangeAccentPreset(preset) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(
                                                BorderStroke(
                                                    if (selected) 3.dp else 1.dp,
                                                    if (selected) palette.textPrimary else palette.glassBorder
                                                ),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = AbirIcons.Check,
                                                contentDescription = preset.label,
                                                tint = if (preset == AccentPreset.EMERALD || preset == AccentPreset.AMBER) Color.Black else Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) palette.accent else palette.textSecondary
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

            // Custom Player Background Photo
            item {
                val bgFile = settings.customBackgroundPath?.let { File(it) }?.takeIf { it.exists() }
                LiquidGlassCard(cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AbirIcons.Wallpaper,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Player Background",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                            if (bgFile != null) {
                                AsyncImage(
                                    model = bgFile,
                                    contentDescription = "Background Preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, palette.accent, RoundedCornerShape(10.dp))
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
                                shape = RoundedCornerShape(14.dp),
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
                                    shape = RoundedCornerShape(14.dp),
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
            }

            // Network Engine
            item {
                LiquidGlassCard(cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Network Engine",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PlaybackEngine.entries) { engine ->
                                LiquidGlassChip(
                                    label = engine.label,
                                    selected = engine == settings.defaultNetworkEngine,
                                    onClick = { onChangeNetworkEngine(engine) }
                                )
                            }
                        }
                    }
                }
            }

            // Default Video Speed
            item {
                LiquidGlassCard(cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Playback Speed",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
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

            // Switches (option names ONLY, no details underneath)
            item {
                LiquidGlassCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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
                        SettingsSwitchRow(
                            title = "Snowfall on Refresh",
                            checked = settings.snowfallOnRefresh,
                            onCheckedChange = onToggleSnowfallOnRefresh
                        )
                    }
                }
            }

            item {
                val toolsTint = palette.optionTint(AbirOptionColors.VaultTeal, AbirOptionColors.VaultBlue)
                LiquidGlassCard(
                    cornerRadius = 22.dp,
                    gradientColors = toolsTint.gradientColors,
                    borderAccentColor = toolsTint.accent
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsActionRow(
                            icon = AbirIcons.Lock,
                            title = "Private Folder",
                            badgeGradient = listOf(AbirOptionColors.VaultTeal, AbirOptionColors.VaultBlue),
                            onClick = onOpenPrivateFolder
                        )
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

            item {
                LiquidGlassCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AbirIcons.Download,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "App Updates",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showUpdateGuide = true },
                                modifier = Modifier.testTag("settings_update_guide_button")
                            ) {
                                Icon(
                                    imageVector = AbirIcons.HelpOutline,
                                    contentDescription = "How In-App Updates Work",
                                    tint = palette.accent
                                )
                            }
                        }

                        OutlinedTextField(
                            value = draftUpdateUrl,
                            onValueChange = { draftUpdateUrl = it },
                            singleLine = true,
                            label = { Text("GitHub Repo or version.json URL") },
                            placeholder = { Text(AppUpdateManager.DEFAULT_UPDATE_SOURCE_URL) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.glassBorder,
                                focusedLabelColor = palette.accent,
                                unfocusedLabelColor = palette.textSecondary,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_update_url_input")
                        )

                        SettingsSwitchRow(
                            title = "Auto-Check on Launch",
                            checked = settings.autoCheckUpdates,
                            onCheckedChange = onToggleAutoCheckUpdates
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSaveUpdateUrl(draftUpdateUrl) },
                                border = BorderStroke(1.dp, palette.glassBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = palette.glassSurface,
                                    contentColor = palette.textPrimary
                                ),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("settings_save_update_url")
                            ) {
                                Text(
                                    text = "Save URL",
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                            }
                            Button(
                                onClick = { onCheckForUpdates(draftUpdateUrl) },
                                enabled = appUpdateState !is AppUpdateUiState.Checking &&
                                    appUpdateState !is AppUpdateUiState.Downloading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("settings_check_updates_button")
                            ) {
                                if (appUpdateState is AppUpdateUiState.Checking) {
                                    CircularProgressIndicator(
                                        color = palette.onAccent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Checking...", fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(
                                        imageVector = AbirIcons.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Check Update", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (appUpdateState is AppUpdateUiState.UpToDate) {
                            Text(
                                text = "You are running the latest version (v${appUpdateState.currentVersionName}).",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onRescanLibraries,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(AbirIcons.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Rescan Media", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showUpdateGuide) {
        UpdateGuideDialog(
            onCopiedTemplate = {
                onCopiedUpdateTemplate()
                showUpdateGuide = false
            },
            onDismiss = { showUpdateGuide = false }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent
            )
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    badgeGradient: List<Color>,
    onClick: () -> Unit
) {
    val palette = LocalAbirPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(badgeGradient)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.update.AppUpdateInfo
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateUiState
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette
import kotlinx.coroutines.launch

@Composable
fun AppUpdateDialog(
    state: AppUpdateUiState,
    onStartDownload: () -> Unit,
    onInstallApk: (String) -> Unit,
    onRequestInstallPermission: () -> Unit,
    onRetryCheck: () -> Unit,
    onCancelDownload: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val showScreen = state is AppUpdateUiState.UpdateAvailable ||
        state is AppUpdateUiState.Downloading ||
        state is AppUpdateUiState.ReadyToInstall ||
        state is AppUpdateUiState.Error
    if (!showScreen) return

    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isDownloading = state is AppUpdateUiState.Downloading

    TrackGlassOverlayBackdrop()

    val slideY = remember { Animatable(60f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        performMenuVibration(context, haptics)
        launch { alphaAnim.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
        launch {
            slideY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    LaunchedEffect(state::class) {
        if (state is AppUpdateUiState.ReadyToInstall) {
            performConfirmVibration(context, haptics)
        }
    }

    val info: AppUpdateInfo? = when (state) {
        is AppUpdateUiState.UpdateAvailable -> state.info
        is AppUpdateUiState.Downloading -> state.info
        is AppUpdateUiState.ReadyToInstall -> state.info
        is AppUpdateUiState.Error -> null
        else -> null
    }
    val currentVersionName = when (state) {
        is AppUpdateUiState.UpdateAvailable -> state.currentVersionName
        else -> BuildConfig.VERSION_NAME
    }
    val targetVersionName = info?.versionName ?: BuildConfig.VERSION_NAME

    val screenHeadline = when (state) {
        is AppUpdateUiState.UpdateAvailable -> "Update available"
        is AppUpdateUiState.Downloading -> "Downloading update"
        is AppUpdateUiState.ReadyToInstall -> if (state.needsInstallPermission) "Install permission" else "Update ready"
        is AppUpdateUiState.Error -> "Update check"
        else -> ""
    }

    val statusBadge = when (state) {
        is AppUpdateUiState.UpdateAvailable -> "LATEST UPDATE"
        is AppUpdateUiState.Downloading -> "DOWNLOADING UPDATE"
        is AppUpdateUiState.ReadyToInstall -> if (state.needsInstallPermission) "PERMISSION NEEDED" else "READY TO INSTALL"
        is AppUpdateUiState.Error -> "CONNECTION ISSUE"
        else -> ""
    }

    val screenBg = if (palette.isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF000000), Color(0xFF07080D), Color(0xFF000000))
        )
    } else {
        Brush.linearGradient(palette.backgroundGradient)
    }

    Dialog(
        onDismissRequest = {
            if (!isDownloading) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(enabled = !isDownloading) {
            onDismiss()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(screenBg)
                .graphicsLayer {
                    alpha = alphaAnim.value
                    translationY = slideY.value
                }
        ) {
            // Top Header matching reference screenshot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = screenHeadline,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (!isDownloading) {
                    FrostedCircleIconButton(
                        icon = AbirIcons.Close,
                        contentDescription = "Close update screen",
                        onClick = onDismiss,
                        modifier = Modifier.testTag("update_close_button")
                    )
                }
            }

            // Main scrollable showcase
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Centered App Icon Squircle with subtle glow
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .accentGlowHalo(
                            glowColor = palette.accentGlow,
                            cornerRadius = 24.dp,
                            spread = 8.dp
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF000000))
                        .border(
                            1.1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (palette.isDark) 0.42f else 0.90f),
                                    palette.glassBorder
                                )
                            ),
                            RoundedCornerShape(24.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_abir_app_logo),
                        contentDescription = "ABIR PLAYER",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Uppercase Status Pill Badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (state is AppUpdateUiState.Error) {
                        ErrorCoral.copy(alpha = if (palette.isDark) 0.16f else 0.12f)
                    } else {
                        palette.glassSurfaceElevated
                    },
                    border = BorderStroke(
                        0.95.dp,
                        if (state is AppUpdateUiState.Error) {
                            ErrorCoral.copy(alpha = 0.55f)
                        } else {
                            palette.glassBorder
                        }
                    )
                ) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                        color = if (state is AppUpdateUiState.Error) ErrorCoral else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (info != null) {
                    Text(
                        text = "Version ${info.versionName}",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Black,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val sizeText = AppUpdateManager.formatByteSize(info.sizeBytes)
                    Text(
                        text = buildString {
                            append("You have $currentVersionName   →   ${info.versionName}")
                            if (sizeText.isNotEmpty()) append("  ·  $sizeText")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    // Centered Brand Showcase Lockup (matching reference screenshot)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_abir_app_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, palette.glassBorder, RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = "ABIR PLAYER",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "V $targetVersionName",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.accent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "@asabirsarker12777-ai",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = AbirIcons.Language,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "asabirsarker12777-ai.github.io/Abir-player-1277",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    if (state is AppUpdateUiState.ReadyToInstall) {
                        LiquidGlassCard(
                            cornerRadius = 22.dp,
                            highlighted = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = AbirIcons.Check,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (state.needsInstallPermission) {
                                            "Allow Unknown App Installs"
                                        } else {
                                            "Package Downloaded & Verified"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary
                                    )
                                }
                                Text(
                                    text = if (state.needsInstallPermission) {
                                        "v${info.versionName} is downloaded! Turn on \"Allow from this source\" in Android Settings, then return here to finish installing."
                                    } else {
                                        "v${info.versionName} APK is ready to install. Your playlists, music, videos, and settings will stay safely intact."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // WHAT'S NEW Section matching reference screenshot
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "WHAT'S NEW",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
                        )

                        val notes = remember(info.changelog) {
                            val parsed = info.changelog
                                .lineSequence()
                                .map { it.trim().removePrefix("-").removePrefix("•").removePrefix("*").trim() }
                                .filter { it.isNotBlank() }
                                .toList()
                            if (parsed.isNotEmpty()) {
                                parsed
                            } else {
                                listOf(
                                    "Enhanced Liquid Glass visuals and smoother spring animations.",
                                    "Improved playback stability, speed, and bug fixes."
                                )
                            }
                        }

                        LiquidGlassCard(
                            cornerRadius = 22.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                notes.forEach { note ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 7.dp)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(palette.textSecondary.copy(alpha = 0.72f))
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = note,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (state is AppUpdateUiState.Error) {
                    Text(
                        text = "Unable to check updates",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    LiquidGlassCard(
                        cornerRadius = 22.dp,
                        borderAccentColor = ErrorCoral,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AbirIcons.ErrorOutline,
                                    contentDescription = null,
                                    tint = ErrorCoral,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Update Check Details",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textPrimary
                                )
                            }
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Pinned Bottom Progress & Action Capsule Bar matching screenshot 1 & 2
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (palette.isDark) Color(0xE6050609) else palette.glassSurfaceElevated.copy(alpha = 0.96f)
                    )
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(color = palette.glassBorder, thickness = 0.8.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (state) {
                        is AppUpdateUiState.UpdateAvailable -> {
                            UpdateGlassActionPill(
                                label = "Download and install",
                                icon = AbirIcons.Download,
                                highlighted = false,
                                onClick = {
                                    performTapVibration(context, haptics)
                                    onStartDownload()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_download_button")
                            )
                        }

                        is AppUpdateUiState.Downloading -> {
                            val pct = state.progressFraction?.let { (it * 100).toInt().coerceIn(0, 100) }
                            val animatedFraction by animateFloatAsState(
                                targetValue = state.progressFraction ?: 0f,
                                animationSpec = spring(
                                    dampingRatio = 0.9f,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "updateProgress"
                            )
                            val dlText = AppUpdateManager.formatByteSize(state.downloadedBytes)
                            val totalText = AppUpdateManager.formatByteSize(state.totalBytes)
                            val progressLabel = if (pct != null) {
                                "Downloading $pct%"
                            } else if (dlText.isNotEmpty()) {
                                "Downloading $dlText"
                            } else {
                                "Downloading..."
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = buildString {
                                        append(progressLabel)
                                        if (dlText.isNotEmpty() && totalText.isNotEmpty()) {
                                            append("  ($dlText / $totalText)")
                                        }
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textSecondary
                                )

                                if (state.progressFraction != null) {
                                    LinearProgressIndicator(
                                        progress = { animatedFraction },
                                        color = palette.accent,
                                        trackColor = palette.textSecondary.copy(alpha = 0.22f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = palette.accent,
                                        trackColor = palette.textSecondary.copy(alpha = 0.22f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UpdateGlassActionPill(
                                    label = progressLabel,
                                    icon = AbirIcons.Download,
                                    enabled = false,
                                    highlighted = false,
                                    onClick = {},
                                    modifier = Modifier.weight(1f)
                                )
                                FrostedCircleIconButton(
                                    icon = AbirIcons.Close,
                                    contentDescription = "Cancel download",
                                    onClick = onCancelDownload,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .testTag("update_cancel_download_button")
                                )
                            }
                        }

                        is AppUpdateUiState.ReadyToInstall -> {
                            UpdateGlassActionPill(
                                label = if (state.needsInstallPermission) "Allow Install Permission" else "Install APK",
                                icon = if (state.needsInstallPermission) AbirIcons.Security else AbirIcons.Check,
                                highlighted = true,
                                onClick = {
                                    performConfirmVibration(context, haptics)
                                    if (state.needsInstallPermission) {
                                        onRequestInstallPermission()
                                    } else {
                                        onInstallApk(state.apkFilePath)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_install_button")
                            )
                        }

                        is AppUpdateUiState.Error -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                UpdateGlassActionPill(
                                    label = "Close",
                                    icon = AbirIcons.Close,
                                    highlighted = false,
                                    onClick = {
                                        performTapVibration(context, haptics)
                                        onDismiss()
                                    },
                                    modifier = Modifier.weight(0.85f)
                                )
                                UpdateGlassActionPill(
                                    label = "Retry",
                                    icon = AbirIcons.Refresh,
                                    highlighted = true,
                                    onClick = {
                                        performTapVibration(context, haptics)
                                        onRetryCheck()
                                    },
                                    modifier = Modifier.weight(1.15f)
                                )
                            }
                        }

                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateGlassActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    highlighted: Boolean = false
) {
    val palette = LocalAbirPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(28.dp)

    val bgBrush = when {
        highlighted -> Brush.horizontalGradient(listOf(palette.accent, palette.accentDim))
        palette.isDark -> Brush.verticalGradient(
            listOf(Color(0xD81B1D24), Color(0xEB101116))
        )
        else -> Brush.verticalGradient(
            listOf(palette.glassSurfaceElevated, palette.glassSurface)
        )
    }

    val borderBrush = if (highlighted) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.65f), palette.accent))
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (palette.isDark) 0.34f else 0.96f),
                palette.glassBorder
            )
        )
    }

    val contentColor = when {
        highlighted -> palette.onAccent
        !enabled -> palette.textSecondary
        else -> palette.textPrimary
    }

    Box(
        modifier = modifier
            .height(54.dp)
            .accentGlowHalo(
                glowColor = palette.accentGlow,
                enabled = enabled,
                cornerRadius = 28.dp,
                spread = if (highlighted) 6.dp else 4.dp
            )
            .then(if (enabled) Modifier.springPressScale(interactionSource, pressedScale = 0.965f) else Modifier)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun UpdateGuideDialog(
    onCopiedTemplate: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.glassSurfaceElevated,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AbirIcons.HelpOutline,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("How In-App Updates Work", fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Option 1: GitHub Releases (Free & Easiest)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
                Text(
                    text = "Upload your signed APK as a GitHub Release (e.g. tag v1.4.0, include versionCode: 6 in notes), and paste your GitHub repo link here:\nhttps://github.com/asabirsarker12777-ai/Abir-player-1277",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )

                Text(
                    text = "Option 2: Host version.json",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.glassSurface,
                    border = BorderStroke(1.dp, palette.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = AppUpdateManager.SAMPLE_VERSION_JSON,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = palette.textPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    text = "Important: Always sign new update APKs with the same keystore so Android updates smoothly without losing user data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(AppUpdateManager.SAMPLE_VERSION_JSON))
                    onCopiedTemplate()
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(AbirIcons.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy JSON")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Got It", fontWeight = FontWeight.Bold, color = palette.accent)
            }
        }
    )
}

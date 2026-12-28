package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.update.AppUpdateInfo
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateUiState
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette
import kotlinx.coroutines.launch

private val VERSION_CODE_LINE_REGEX = Regex("^version\\s*code", RegexOption.IGNORE_CASE)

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

    val screenBg = Brush.linearGradient(palette.backgroundGradient)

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

        val (topInset, bottomInset) = rememberRobustSystemBarInsets()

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
                    .padding(top = topInset)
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
                        .background(if (palette.isDark) Color(0xFF0A0C10) else palette.glassSurfaceElevated)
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
                        color = if (state is AppUpdateUiState.Error) ErrorCoral else glassDialogSecondaryTextColor(palette.isDark),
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
                        color = glassDialogSecondaryTextColor(palette.isDark),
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

                    Spacer(modifier = Modifier.height(24.dp))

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
                                    color = glassDialogSecondaryTextColor(palette.isDark)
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
                            color = glassDialogSecondaryTextColor(palette.isDark),
                            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
                        )

                        val notes = remember(info.changelog) {
                            val parsed = info.changelog
                                .lineSequence()
                                .map { it.trim().removePrefix("-").removePrefix("•").removePrefix("*").trim() }
                                .filter { line ->
                                    line.isNotBlank() && !VERSION_CODE_LINE_REGEX.containsMatchIn(line)
                                }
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
                                                .background(glassDialogSecondaryTextColor(palette.isDark).copy(alpha = 0.72f))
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
                                color = glassDialogSecondaryTextColor(palette.isDark)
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
                    .background(palette.glassSurfaceElevated.copy(alpha = 0.96f))
                    .padding(bottom = bottomInset)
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
                                    color = glassDialogSecondaryTextColor(palette.isDark)
                                )

                                if (state.progressFraction != null) {
                                    LinearProgressIndicator(
                                        progress = { animatedFraction },
                                        color = palette.accent,
                                        trackColor = glassDialogSecondaryTextColor(palette.isDark).copy(alpha = 0.22f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = palette.accent,
                                        trackColor = glassDialogSecondaryTextColor(palette.isDark).copy(alpha = 0.22f),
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
            listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.14f))
        )
        else -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.82f), Color.White.copy(alpha = 0.66f))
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
        !enabled -> glassDialogSecondaryTextColor(palette.isDark)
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

    LiquidGlassDialogFrame(
        title = "How In-App Updates Work",
        headerIcon = AbirIcons.HelpOutline,
        onDismiss = onDismiss,
        bottomButtons = {
            GlassDialogPillButton(
                text = "Copy JSON",
                icon = AbirIcons.ContentPaste,
                onClick = {
                    clipboard.setText(AnnotatedString(AppUpdateManager.SAMPLE_VERSION_JSON))
                    onCopiedTemplate()
                }
            )
            GlassDialogPillButton(
                text = "Got It",
                primary = true,
                onClick = onDismiss
            )
        }
    ) {
        Text(
            text = "Option 1: GitHub Releases (Free & Easiest)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.accent
        )
        Text(
            text = "Upload your signed APK as a GitHub Release (e.g. tag v1.5.0, include versionCode: 7 in notes), and paste your GitHub repo link here:\nhttps://github.com/asabirsarker12777-ai/Abir-player-1277",
            style = MaterialTheme.typography.bodySmall,
            color = glassDialogSecondaryTextColor(palette.isDark)
        )

        Text(
            text = "Option 2: Host version.json",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.accent
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (palette.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.50f),
            border = BorderStroke(
                1.dp,
                if (palette.isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.86f)
            ),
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
            color = glassDialogSecondaryTextColor(palette.isDark)
        )
    }
}

@Composable
private fun rememberRobustSystemBarInsets(): Pair<Dp, Dp> {
    val view = LocalView.current
    val context = LocalContext.current
    val density = LocalDensity.current

    val composeTop = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
    val composeBottom = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateBottomPadding()

    var windowInsetsPx by remember(view, context) {
        mutableStateOf(resolveBestTopBottomInsetsPx(view, context))
    }

    DisposableEffect(view, context) {
        val root = view.rootView
        val layoutListener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val updated = resolveBestTopBottomInsetsPx(view, context)
            if (updated != windowInsetsPx) {
                windowInsetsPx = updated
            }
        }
        root.addOnLayoutChangeListener(layoutListener)
        ViewCompat.requestApplyInsets(root)
        onDispose {
            root.removeOnLayoutChangeListener(layoutListener)
        }
    }

    val resolvedTopPx = maxOf(
        windowInsetsPx.first,
        with(density) { composeTop.roundToPx() }
    )
    val resolvedBottomPx = maxOf(
        windowInsetsPx.second,
        with(density) { composeBottom.roundToPx() }
    )

    val topDp = maxOf(with(density) { resolvedTopPx.toDp() }, 24.dp)
    val bottomDp = maxOf(with(density) { resolvedBottomPx.toDp() }, 20.dp)
    return topDp to bottomDp
}

private fun resolveBestTopBottomInsetsPx(view: View, context: Context): Pair<Int, Int> {
    val dialogInsets = readTopBottomInsetsPx(view.rootView)
    val activityInsets = findActivity(context)?.window?.decorView
        ?.let { readTopBottomInsetsPx(it) }
        ?: (0 to 0)
    return maxOf(dialogInsets.first, activityInsets.first) to
        maxOf(dialogInsets.second, activityInsets.second)
}

private fun readTopBottomInsetsPx(targetView: View): Pair<Int, Int> {
    val insets = ViewCompat.getRootWindowInsets(targetView) ?: return 0 to 0
    val top = insets.getInsets(
        WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
    ).top
    val bottom = insets.getInsets(
        WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.displayCutout()
    ).bottom
    return top to bottom
}

private tailrec fun findActivity(context: Context): Activity? = when (context) {
    is Activity -> context
    is ContextWrapper -> findActivity(context.baseContext)
    else -> null
}

package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.clickable
import com.example.player.AbirIslandAccessibilityService
import com.example.player.DynamicIslandService
import com.example.player.IslandDiagnostics
import com.example.player.IslandSetupPrompter
import com.example.ui.components.AbirIcons
import com.example.ui.components.IslandDiagnosticsDialog
import com.example.ui.theme.LocalAbirPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.Locale

private val ActiveGreen = Color(0xFF22C55E)
private val WarningAmber = Color(0xFFF59E0B)
private const val RECHECK_INTERVAL_MS = 3_000L

@Composable
fun IslandSetupGuideScreen(
    onBack: () -> Unit,
    onUseBasicMode: () -> Unit = {}
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val isConnected by AbirIslandAccessibilityService.isConnectedFlow.collectAsStateWithLifecycle()
    var isEnabledInSettings by remember {
        mutableStateOf(AbirIslandAccessibilityService.isEnabledInSettings(context))
    }
    var isIgnoringBatteryOpt by remember {
        mutableStateOf(isIgnoringBatteryOptimizations(context))
    }
    var initiallyActive by remember {
        mutableStateOf(AbirIslandAccessibilityService.isConnectedOrEnabled(context))
    }
    var completedHandled by remember { mutableStateOf(false) }

    // Track how long the service has been enabled-but-disconnected while the guide screen is visible
    var disconnectedSinceMs by remember { mutableLongStateOf(0L) }
    var showStoppedWarning by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var lastExitHint by remember { mutableStateOf<String?>(null) }
    var lastExitHuman by remember { mutableStateOf<String?>(null) }

    val isActive = isConnected
    val isStopped = isEnabledInSettings && !isConnected
    val isAndroid13OrHigher = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val isColorOsDevice = remember {
        val m = Build.MANUFACTURER.lowercase(Locale.ROOT)
        m.contains("realme") || m.contains("oppo") || m.contains("oneplus")
    }

    fun refreshSystemChecks() {
        isEnabledInSettings = AbirIslandAccessibilityService.isEnabledInSettings(context)
        isIgnoringBatteryOpt = isIgnoringBatteryOptimizations(context)
        showStoppedWarning = isEnabledInSettings && !isConnected
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshSystemChecks()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isConnected, isEnabledInSettings) {
        lastExitHuman = withContext(Dispatchers.IO) {
            IslandDiagnostics.readMostRecentExitReasonHuman(context)
        }
        if (isConnected) {
            disconnectedSinceMs = 0L
            showStoppedWarning = false
            IslandSetupPrompter.cancelDisconnectNotification(context)
            IslandSetupPrompter.cancelNotification(context)
        } else {
            showStoppedWarning = isEnabledInSettings
            if (isEnabledInSettings) {
                lastExitHint = withContext(Dispatchers.IO) {
                    IslandDiagnostics.readMostRecentExitReasonHint(context)
                }
            }
        }
    }

    // Re-check every 3 seconds while the guide screen is open so status stays current
    LaunchedEffect(lifecycleOwner) {
        while (true) {
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                refreshSystemChecks()
            }
            delay(RECHECK_INTERVAL_MS)
        }
    }

    LaunchedEffect(isActive) {
        if (isActive && !initiallyActive && !completedHandled) {
            completedHandled = true
            IslandSetupPrompter.cancelNotification(context)
            IslandSetupPrompter.cancelDisconnectNotification(context)
            DynamicIslandService.startOrSync(context)
            Toast.makeText(context, "Dynamic Island is ready", Toast.LENGTH_SHORT).show()
            onBack()
        } else if (isActive) {
            IslandSetupPrompter.cancelNotification(context)
            IslandSetupPrompter.cancelDisconnectNotification(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("island_guide_back_button")
            ) {
                Icon(
                    imageVector = AbirIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Dynamic Island Setup",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .testTag("island_guide_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live status chip
                item {
                    val statusColor = when {
                        isActive -> ActiveGreen
                        isStopped -> WarningAmber
                        else -> Color.Gray
                    }
                    val statusLabel = when {
                        isActive -> "Active"
                        isStopped -> "Stopped — Not working"
                        else -> "Not enabled"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusColor.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            statusColor.copy(alpha = if (isActive || isStopped) 0.55f else 0.40f)
                        ),
                        modifier = Modifier.testTag("island_guide_status_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive || isStopped) statusColor else palette.textSecondary
                            )
                        }
                    }
                    if (!lastExitHuman.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = lastExitHuman.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .testTag("island_guide_last_exit_human")
                        )
                    }
                }

                // Show immediately when enabled in Settings but Android/OEM stopped or failed to bind the service
                if (showStoppedWarning && isStopped) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.glassSurfaceElevated,
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("island_guide_stopped_warning_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Service stopped (Not working)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Accessibility-তে Abir Player চালু আছে, কিন্তু ফোন এটি থামিয়ে দিয়েছে। Accessibility-তে গিয়ে Abir Player একবার OFF করে ON করুন, আর নিচের Auto-launch ও Lock চালু রাখুন।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                                Text(
                                    text = "Abir Player is enabled in Accessibility, but Android stopped it. Toggle Abir Player OFF and ON once in Accessibility, and enable Auto-launch, Unrestricted battery, and Recents Lock below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                                if (!lastExitHint.isNullOrBlank()) {
                                    Text(
                                        text = lastExitHint.orEmpty(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = WarningAmber,
                                        modifier = Modifier.testTag("island_guide_last_stop_hint")
                                    )
                                }
                            }
                        }
                    }
                }

                // Realme / Oppo / OnePlus guide card
                if (isColorOsDevice) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.glassSurfaceElevated,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("island_guide_coloros_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Realme / Oppo / OnePlus",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Settings → Battery → App Quick Freeze বন্ধ করুন; Apps → Abir Player → Battery usage → Allow background activity; Auto launch চালু; Recents-এ Lock করুন; Recents থেকে swipe করবেন না।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Settings → Battery → turn off App Quick Freeze; Apps → Abir Player → Battery usage → Allow background activity; turn on Auto launch; Lock in Recents; do not swipe away from Recents.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                                OutlinedButton(
                                    onClick = { openManufacturerAutoLaunchSettings(context) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("island_guide_coloros_autolaunch_button")
                                ) {
                                    Text(
                                        text = "Open Auto-launch settings",
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Keep it running / চালু রাখুন card
                item {
                    KeepRunningCard(
                        isIgnoringBatteryOpt = isIgnoringBatteryOpt,
                        onAllowBackgroundRunning = {
                            if (!isIgnoringBatteryOptimizations(context)) {
                                requestIgnoreBatteryOptimizations(context)
                            }
                        },
                        onOpenAutoLaunchSettings = {
                            openManufacturerAutoLaunchSettings(context)
                        }
                    )
                }

                // Step 1 — Accessibility settings first
                item {
                    GuideStepCard(
                        stepLabel = "Step 1",
                        noteText = null,
                        bengaliText = "Settings → Accessibility → Installed apps / Downloaded apps (Samsung: Installed apps, Xiaomi: Downloaded services, Oppo/Realme/Vivo: Downloaded apps) → Abir Player → চালু করুন (switch on) → Allow চাপুন। চালু হয়ে গেলে Step 3-এ যান।",
                        englishText = "Settings → Accessibility → Installed apps / Downloaded apps (Samsung: Installed apps, Xiaomi: Downloaded services, Oppo/Realme/Vivo: Downloaded apps) → Abir Player → switch on → tap Allow. Once enabled, go to Step 3.",
                        hintText = null,
                        buttonLabel = "Open Accessibility settings",
                        buttonTestTag = "island_guide_accessibility_button",
                        onButtonClick = { openAccessibilitySettings(context) }
                    )
                }

                // Step 2 — Android 13+ only (plain text, NO App info button)
                if (isAndroid13OrHigher) {
                    item {
                        GuideStepCard(
                            stepLabel = "Step 2 — Only if step 1 was blocked / শুধু Step 1 আটকে গেলে",
                            noteText = null,
                            bengaliText = "Android যদি 'Restricted setting' বা 'এই সেটিং এখন পাওয়া যাচ্ছে না' দেখায়, OK চাপুন। তারপর ফোনের Settings → Apps → Abir Player (App info) খুলুন। উপরে ডানে ⋮ (তিন ডট) চাপলে 'Allow restricted settings' পাবেন। কিছু ফোনে (Oppo, Realme, Xiaomi) তিন ডট থাকে না, তখন পেজ নিচে scroll করে 'Restricted settings' বা 'Allow restricted settings' সারি খুঁজুন। চাপুন, PIN বা আঙুলের ছাপ দিন, তারপর আবার Step 1 করুন।",
                            englishText = "If Android shows 'Restricted setting' or 'This setting is currently unavailable', tap OK. Then open your phone's Settings → Apps → Abir Player (App info). Tap the three dots (⋮) at the top right to find 'Allow restricted settings'. On some phones (Oppo, Realme, Xiaomi) there are no three dots — scroll down to find 'Restricted settings' or 'Allow restricted settings'. Tap it, confirm with your PIN or fingerprint, then do Step 1 again.",
                            hintText = "Settings → Apps → search 'Abir Player' → open it.",
                            buttonLabel = null,
                            buttonTestTag = null,
                            onButtonClick = {}
                        )
                    }
                }

                // Step 3
                item {
                    GuideStepCard(
                        stepLabel = "Step 3",
                        noteText = null,
                        bengaliText = "Abir Player-এ ফিরে 'Active' দেখলে কাজ শেষ।",
                        englishText = "Come back and you should see Active.",
                        hintText = null,
                        buttonLabel = null,
                        buttonTestTag = null,
                        onButtonClick = {}
                    )
                }

                // Can't do it? -> Use basic mode
                item {
                    GuideStepCard(
                        stepLabel = "পারছেন না? / Can't do it?",
                        noteText = null,
                        bengaliText = "Accessibility ছাড়াই Dynamic Island চালানো যায়: 'Use basic mode' বেছে নিন। তখন pill status bar-এর ঠিক নিচে বসবে।",
                        englishText = "You can use Dynamic Island without Accessibility: choose Use basic mode. The pill will sit just below the status bar.",
                        hintText = null,
                        buttonLabel = "Use basic mode",
                        buttonTestTag = "island_guide_basic_mode_button",
                        onButtonClick = onUseBasicMode
                    )
                }

                // Why do I see a warning?
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.glassSurface,
                        border = BorderStroke(0.8.dp, palette.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Why do I see a warning?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Android shows a standard warning for every accessibility app. Abir Player only draws the music pill above the status bar — it never reads your screen.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                // Diagnostics row
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.glassSurface,
                        border = BorderStroke(0.8.dp, palette.glassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showDiagnosticsDialog = true }
                            .testTag("island_guide_diagnostics_row")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = AbirIcons.InfoOutline,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Diagnostics",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Exit reasons, last crash & service log",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            Icon(
                                imageVector = AbirIcons.ChevronRight,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    if (showDiagnosticsDialog) {
        IslandDiagnosticsDialog(onDismiss = { showDiagnosticsDialog = false })
    }
}

@Composable
private fun KeepRunningCard(
    isIgnoringBatteryOpt: Boolean,
    onAllowBackgroundRunning: () -> Unit,
    onOpenAutoLaunchSettings: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.glassSurfaceElevated)
            .border(1.dp, palette.glassBorder, shape)
            .padding(16.dp)
            .testTag("island_guide_keep_running_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Keep it running / চালু রাখুন",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = palette.accent
        )
        Button(
            onClick = onAllowBackgroundRunning,
            enabled = !isIgnoringBatteryOpt,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = palette.onAccent,
                disabledContainerColor = ActiveGreen.copy(alpha = 0.2f),
                disabledContentColor = ActiveGreen
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("island_guide_background_button")
        ) {
            Text(
                text = if (isIgnoringBatteryOpt) "Done" else "Allow background running",
                fontWeight = FontWeight.Bold
            )
        }
        OutlinedButton(
            onClick = onOpenAutoLaunchSettings,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("island_guide_autolaunch_button")
        ) {
            Text(
                text = "Open Auto-launch settings",
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Recents-এ Abir Player কার্ড চেপে ধরে Lock দিন",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                text = "Lock the app card in Recents",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Battery → Abir Player → Unrestricted",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun GuideStepCard(
    stepLabel: String,
    noteText: String?,
    bengaliText: String,
    englishText: String,
    hintText: String?,
    buttonLabel: String?,
    buttonTestTag: String?,
    onButtonClick: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.glassSurfaceElevated)
            .border(1.dp, palette.glassBorder, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stepLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = palette.accent
        )
        if (!noteText.isNullOrBlank()) {
            Text(
                text = noteText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.textSecondary
            )
        }
        Text(
            text = bengaliText,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
        )
        Text(
            text = englishText,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
            color = palette.textSecondary
        )
        if (!buttonLabel.isNullOrBlank()) {
            Button(
                onClick = onButtonClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .then(if (buttonTestTag != null) Modifier.testTag(buttonTestTag) else Modifier)
            ) {
                Text(buttonLabel, fontWeight = FontWeight.Bold)
            }
        }
        if (!hintText.isNullOrBlank()) {
            Text(
                text = hintText,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
    return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
}

private fun requestIgnoreBatteryOptimizations(context: Context) {
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        openBatteryOptimizationFallback(context)
    } catch (_: SecurityException) {
        openBatteryOptimizationFallback(context)
    }
}

private fun openManufacturerAutoLaunchSettings(context: Context) {
    val candidates = listOf(
        ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
        ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
        ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
        ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity")
    )
    for (component in candidates) {
        val intent = Intent().apply {
            this.component = component
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
            return
        } catch (_: ActivityNotFoundException) {
            // Try next OEM screen
        } catch (_: SecurityException) {
            // Try next OEM screen
        }
    }
    openBatteryOptimizationFallback(context)
}

private fun openBatteryOptimizationFallback(context: Context) {
    val optIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(optIntent)
    } catch (_: ActivityNotFoundException) {
    } catch (_: SecurityException) {
    }
}

private fun openAccessibilitySettings(context: Context) {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

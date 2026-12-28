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
import com.example.player.AbirIslandAccessibilityService
import com.example.player.DynamicIslandService
import com.example.player.IslandSetupPrompter
import com.example.ui.components.AbirIcons
import com.example.ui.theme.LocalAbirPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val ActiveGreen = Color(0xFF22C55E)
private const val STOPPED_WARNING_THRESHOLD_MS = 10_000L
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

    val isActive = isConnected
    val isAndroid13OrHigher = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun refreshSystemChecks() {
        isEnabledInSettings = AbirIslandAccessibilityService.isEnabledInSettings(context)
        isIgnoringBatteryOpt = isIgnoringBatteryOptimizations(context)
        if (isConnected || !isEnabledInSettings) {
            disconnectedSinceMs = 0L
            showStoppedWarning = false
        } else {
            val now = SystemClock.elapsedRealtime()
            if (disconnectedSinceMs == 0L) {
                disconnectedSinceMs = now
            }
            showStoppedWarning = (now - disconnectedSinceMs) > STOPPED_WARNING_THRESHOLD_MS
        }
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

    LaunchedEffect(isConnected) {
        if (isConnected) {
            disconnectedSinceMs = 0L
            showStoppedWarning = false
            IslandSetupPrompter.cancelDisconnectNotification(context)
            IslandSetupPrompter.cancelNotification(context)
        }
    }

    // Re-check every 3 seconds while the guide screen is open so stopped warning only appears after >10s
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
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isActive) ActiveGreen.copy(alpha = 0.16f) else Color.Gray.copy(alpha = 0.18f),
                        border = BorderStroke(
                            1.dp,
                            if (isActive) ActiveGreen.copy(alpha = 0.55f) else Color.Gray.copy(alpha = 0.40f)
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
                                    .background(if (isActive) ActiveGreen else Color.Gray)
                            )
                            Text(
                                text = if (isActive) "Active" else "Not enabled",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) ActiveGreen else palette.textSecondary
                            )
                        }
                    }
                }

                // False/early warning fix: show only when enabled in Settings but NOT connected for >10s
                if (showStoppedWarning && isEnabledInSettings && !isConnected) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.glassSurfaceElevated,
                            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("island_guide_stopped_warning_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Service stopped by battery saver",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Abir Player is enabled in Accessibility, but Android stopped it. Use the steps below to keep it running.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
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

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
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

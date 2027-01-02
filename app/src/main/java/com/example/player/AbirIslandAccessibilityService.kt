package com.example.player

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.data.preferences.UserPreferencesRepository
import java.lang.ref.WeakReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Minimal AccessibilityService used ONLY as a host window to draw the existing Dynamic Island
 * overlay above the system status bar using TYPE_ACCESSIBILITY_OVERLAY.
 * Listens to no events, does not retrieve or read screen content, and never calls disableSelf().
 */
class AbirIslandAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onServiceConnected() {
        super.onServiceConnected()
        IslandDiagnostics.logIslandEvent(this, "A11y", "onServiceConnected")
        handleConnect()
    }

    override fun onRebind(intent: Intent?) {
        super.onRebind(intent)
        IslandDiagnostics.logIslandEvent(this, "A11y", "onRebind")
        handleConnect()
    }

    private fun handleConnect() {
        runCatching {
            activeInstanceRef = WeakReference(this)
            _isConnectedFlow.value = true
            runCatching { IslandSetupPrompter.cancelDisconnectNotification(this) }

            val wm = runCatching {
                getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            }.getOrNull()
            if (wm != null) {
                runCatching { onConnectedListener?.invoke(wm) }
            }

            serviceScope.launch {
                val settings = runCatching {
                    withContext(Dispatchers.IO) {
                        UserPreferencesRepository(this@AbirIslandAccessibilityService)
                            .settingsFlow
                            .first()
                    }
                }.getOrNull() ?: return@launch
                if (activeInstanceRef?.get() === this@AbirIslandAccessibilityService && _isConnectedFlow.value) {
                    if (settings.dynamicIslandEnabled && settings.dynamicIslandAboveStatusBar) {
                        runCatching { IslandKeepAliveService.sync(this@AbirIslandAccessibilityService, settings) }
                        DynamicIslandService.startOrSync(this@AbirIslandAccessibilityService)
                    }
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() {
        IslandDiagnostics.logIslandEvent(this, "A11y", "onInterrupt")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        IslandDiagnostics.logIslandEvent(this, "A11y", "onUnbind")
        handleDisconnect()
        // Return true so the system can deliver onRebind() instead of leaving the service disconnected.
        return true
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        IslandDiagnostics.logIslandEvent(this, "A11y", "onTaskRemoved")
        super.onTaskRemoved(rootIntent)
    }

    override fun onTrimMemory(level: Int) {
        IslandDiagnostics.logIslandEvent(this, "A11y", "onTrimMemory", "level=$level")
        super.onTrimMemory(level)
    }

    override fun onDestroy() {
        IslandDiagnostics.logIslandEvent(this, "A11y", "onDestroy")
        handleDisconnect()
        runCatching { serviceScope.cancel() }
        super.onDestroy()
    }

    private fun handleDisconnect() {
        runCatching {
            val current = activeInstanceRef?.get()
            if (current === this || current == null) {
                val wasConnected = _isConnectedFlow.value || current != null
                if (wasConnected) {
                    runCatching { onBeforeDisconnectListener?.invoke() }
                    activeInstanceRef = null
                    _isConnectedFlow.value = false
                }
            }
        }
    }

    companion object {
        private val _isConnectedFlow = MutableStateFlow(false)
        val isConnectedFlow: StateFlow<Boolean> = _isConnectedFlow.asStateFlow()

        @Volatile
        private var activeInstanceRef: WeakReference<AbirIslandAccessibilityService>? = null

        @Volatile
        var onConnectedListener: ((WindowManager) -> Unit)? = null

        @Volatile
        var onBeforeDisconnectListener: (() -> Unit)? = null

        fun getActiveInstance(): AbirIslandAccessibilityService? =
            activeInstanceRef?.get()

        fun getActiveWindowManager(): WindowManager? =
            runCatching {
                activeInstanceRef?.get()?.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            }.getOrNull()

        fun isEnabledInSettings(context: Context): Boolean {
            val raw = runCatching {
                Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                )
            }.getOrNull().orEmpty()
            if (raw.isBlank()) return false

            val expected = ComponentName(context, AbirIslandAccessibilityService::class.java)
            val expectedFlat = expected.flattenToString()
            val expectedShort = expected.flattenToShortString()
            return raw.split(':').any { entry ->
                val trimmed = entry.trim()
                trimmed.equals(expectedFlat, ignoreCase = true) ||
                    trimmed.equals(expectedShort, ignoreCase = true) ||
                    runCatching { ComponentName.unflattenFromString(trimmed) == expected }.getOrDefault(false)
            }
        }

        fun isConnectedOrEnabled(context: Context): Boolean =
            _isConnectedFlow.value || isEnabledInSettings(context)

        fun canHostDynamicIsland(context: Context): Boolean =
            _isConnectedFlow.value ||
                isEnabledInSettings(context) ||
                runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
    }
}

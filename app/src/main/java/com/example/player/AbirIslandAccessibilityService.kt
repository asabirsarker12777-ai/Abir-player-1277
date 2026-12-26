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

/**
 * Minimal AccessibilityService used ONLY as a host window to draw the existing Dynamic Island
 * overlay above the system status bar using TYPE_ACCESSIBILITY_OVERLAY.
 * Listens to no events and does not retrieve or read screen content.
 */
class AbirIslandAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstanceRef = WeakReference(this)
        _isConnectedFlow.value = true

        serviceScope.launch {
            val enabled = runCatching {
                UserPreferencesRepository(this@AbirIslandAccessibilityService)
                    .settingsFlow
                    .first()
                    .dynamicIslandEnabled
            }.getOrDefault(false)
            if (enabled && _isConnectedFlow.value) {
                DynamicIslandService.startOrSync(this@AbirIslandAccessibilityService)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        handleDisconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        handleDisconnect()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun handleDisconnect() {
        val wasConnected = _isConnectedFlow.value || activeInstanceRef?.get() != null
        if (wasConnected) {
            onBeforeDisconnectListener?.invoke()
            activeInstanceRef = null
            _isConnectedFlow.value = false
        }
    }

    companion object {
        private val _isConnectedFlow = MutableStateFlow(false)
        val isConnectedFlow: StateFlow<Boolean> = _isConnectedFlow.asStateFlow()

        @Volatile
        private var activeInstanceRef: WeakReference<AbirIslandAccessibilityService>? = null

        @Volatile
        var onBeforeDisconnectListener: (() -> Unit)? = null

        fun getActiveWindowManager(): WindowManager? =
            activeInstanceRef?.get()?.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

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
                    ComponentName.unflattenFromString(trimmed) == expected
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

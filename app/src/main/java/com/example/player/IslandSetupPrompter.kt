package com.example.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.PlayerSettings
import com.example.data.update.UpdateNotificationHelper

/**
 * Coordinates when to prompt the user for the Dynamic Island Accessibility host service
 * (in-app dialog once per session, or low-importance background notification at most once per 24h snooze),
 * as well as the throttled disconnect notice when an enabled service is stopped while music plays.
 */
object IslandSetupPrompter {

    const val CHANNEL_ID = "island_setup"
    const val NOTIFICATION_ID = 7102
    const val DISCONNECT_NOTIFICATION_ID = 7103
    const val EXTRA_OPEN_ISLAND_SETUP = "com.abir.player.OPEN_ISLAND_SETUP"
    const val EXTRA_OPEN_ISLAND_GUIDE = "com.abir.player.OPEN_ISLAND_GUIDE"
    private const val OPEN_SETUP_REQUEST_CODE = 7112
    private const val OPEN_GUIDE_REQUEST_CODE = 7113

    const val SNOOZE_DURATION_MS = 24L * 60L * 60L * 1000L
    const val DISCONNECT_COOLDOWN_MS = 6L * 60L * 60L * 1000L

    private const val PREFS_NAME = "island_setup_prompter_prefs"
    private const val KEY_LAST_DISCONNECT_NOTIF_MS = "last_disconnect_notif_ms"

    @Volatile
    private var dialogShownThisSession = false

    fun isOverlayReady(context: Context): Boolean =
        runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)

    fun isAccessibilityReady(context: Context): Boolean =
        AbirIslandAccessibilityService.isConnectedOrEnabled(context)

    fun shouldPrompt(
        context: Context,
        settings: PlayerSettings,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!settings.dynamicIslandEnabled) return false
        if (isOverlayReady(context)) return false
        if (settings.dynamicIslandDontAskAgain) return false
        if (nowMs < settings.dynamicIslandSnoozeUntilMs) return false
        return true
    }

    fun tryConsumeForegroundDialog(
        context: Context,
        settings: PlayerSettings,
        force: Boolean = false
    ): Boolean {
        if (isOverlayReady(context)) {
            cancelNotification(context)
            return false
        }
        if (force) {
            dialogShownThisSession = true
            return true
        }
        if (dialogShownThisSession) return false
        if (!shouldPrompt(context, settings)) return false
        dialogShownThisSession = true
        return true
    }

    fun resetSessionFlag() {
        dialogShownThisSession = false
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.island_setup_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.island_setup_channel_description)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun maybePostBackgroundNotification(
        context: Context,
        settings: PlayerSettings,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!shouldPrompt(context, settings, nowMs)) return false
        if (nowMs - settings.dynamicIslandLastNotifMs < SNOOZE_DURATION_MS) return false
        if (!UpdateNotificationHelper.canPostNotifications(context)) return false

        createNotificationChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ISLAND_SETUP, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            OPEN_SETUP_REQUEST_CODE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_play)
            .setContentTitle("Dynamic Island চালু করুন / Turn on Dynamic Island")
            .setContentText("Allow Abir Player to display over other apps")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    fun maybePostDisconnectNotification(
        context: Context,
        settings: PlayerSettings,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!settings.dynamicIslandEnabled) return false
        if (!settings.dynamicIslandAboveStatusBar) return false
        if (settings.dynamicIslandDontAskAgain) return false
        if (AbirIslandAccessibilityService.isConnectedFlow.value) return false
        if (!AbirIslandAccessibilityService.isEnabledInSettings(context)) return false
        if (!UpdateNotificationHelper.canPostNotifications(context)) return false

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastMs = prefs.getLong(KEY_LAST_DISCONNECT_NOTIF_MS, 0L)
        if (lastMs > 0L && nowMs - lastMs < DISCONNECT_COOLDOWN_MS) return false

        createNotificationChannel(context)

        val guideIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ISLAND_GUIDE, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            OPEN_GUIDE_REQUEST_CODE,
            guideIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_play)
            .setContentTitle("Dynamic Island stopped")
            .setContentText("Tap to fix")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val posted = runCatching {
            NotificationManagerCompat.from(context).notify(DISCONNECT_NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)

        if (posted) {
            prefs.edit().putLong(KEY_LAST_DISCONNECT_NOTIF_MS, nowMs).apply()
        }
        return posted
    }

    fun cancelNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    fun cancelDisconnectNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(DISCONNECT_NOTIFICATION_ID)
        }
    }
}

package com.example.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.PlayerSettings
import com.example.data.update.UpdateNotificationHelper

/**
 * Coordinates when to prompt the user for the Dynamic Island Accessibility host service
 * (in-app dialog once per session, or low-importance background notification at most once per 24h snooze).
 */
object IslandSetupPrompter {

    const val CHANNEL_ID = "island_setup"
    const val NOTIFICATION_ID = 7102
    const val EXTRA_OPEN_ISLAND_SETUP = "com.abir.player.OPEN_ISLAND_SETUP"
    private const val OPEN_SETUP_REQUEST_CODE = 7112

    const val SNOOZE_DURATION_MS = 24L * 60L * 60L * 1000L

    @Volatile
    private var dialogShownThisSession = false

    fun isAccessibilityReady(context: Context): Boolean =
        AbirIslandAccessibilityService.isConnectedOrEnabled(context)

    fun shouldPrompt(
        context: Context,
        settings: PlayerSettings,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!settings.dynamicIslandEnabled) return false
        if (isAccessibilityReady(context)) return false
        if (settings.dynamicIslandDontAskAgain) return false
        if (nowMs < settings.dynamicIslandSnoozeUntilMs) return false
        return true
    }

    fun tryConsumeForegroundDialog(
        context: Context,
        settings: PlayerSettings,
        force: Boolean = false
    ): Boolean {
        if (isAccessibilityReady(context)) {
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
            .setContentTitle("Turn on Dynamic Island")
            .setContentText("Tap to set up in 1 minute")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    fun cancelNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}

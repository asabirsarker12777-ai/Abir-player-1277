package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.PlayerSettings

/**
 * Lightweight keep-alive foreground service that prevents aggressive OEM process killers
 * (e.g. ColorOS/Realme cached-empty cleaner) from terminating the app while idle so the
 * Dynamic Island accessibility service stays alive.
 *
 * Does no work, holds no wake lock, and performs no network requests.
 */
class IslandKeepAliveService : Service() {

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel(this)
        val notification = buildNotification(this)
        val started = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        }.onFailure { err ->
            IslandDiagnostics.logIslandEvent(
                this,
                "KeepAlive",
                "startForeground_failed",
                "${err.javaClass.simpleName}: ${err.message}"
            )
        }.getOrDefault(false)

        if (!started) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!hasKeepAliveHost(this)) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        IslandDiagnostics.logIslandEvent(this, "KeepAlive", "onTaskRemoved")
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        stopForegroundCompat()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopForegroundCompat() {
        runCatching {
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
    }

    companion object {
        const val CHANNEL_ID = "island_keepalive"
        private const val CHANNEL_NAME = "Dynamic Island background status"
        private const val NOTIFICATION_ID = 4401

        private fun hasKeepAliveHost(context: Context): Boolean =
            runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false) ||
                AbirIslandAccessibilityService.isConnectedFlow.value

        fun shouldRun(context: Context, settings: PlayerSettings): Boolean =
            settings.dynamicIslandEnabled &&
                settings.dynamicIslandKeepAliveEnabled &&
                hasKeepAliveHost(context)

        fun sync(context: Context, settings: PlayerSettings) {
            if (shouldRun(context, settings)) {
                start(context)
            } else {
                stop(context)
            }
        }

        fun start(context: Context) {
            if (!hasKeepAliveHost(context)) return
            val intent = Intent(context, IslandKeepAliveService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }.onFailure { err ->
                IslandDiagnostics.logIslandEvent(
                    context,
                    "KeepAlive",
                    "start_failed",
                    "${err.javaClass.simpleName}: ${err.message}"
                )
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, IslandKeepAliveService::class.java)
            runCatching {
                context.stopService(intent)
            }
        }

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                enableLights(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
            }
            nm.createNotificationChannel(channel)
        }

        private fun buildNotification(context: Context): Notification {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_play)
                .setContentTitle("Dynamic Island চালু আছে / Dynamic Island is on")
                .setOngoing(true)
                .setSilent(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setContentIntent(pendingIntent)
                .build()
        }
    }
}

package com.example.data.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object UpdateNotificationHelper {

    const val CHANNEL_ID = "app_updates"
    const val NOTIFICATION_ID = 7001
    private const val OPEN_UPDATE_REQUEST_CODE = 7011
    private const val DOWNLOAD_UPDATE_REQUEST_CODE = 7012

    const val EXTRA_OPEN_APP_UPDATE = "com.example.EXTRA_OPEN_APP_UPDATE"
    const val EXTRA_START_UPDATE_DOWNLOAD = "com.example.EXTRA_START_UPDATE_DOWNLOAD"

    fun buildVersionKey(info: AppUpdateInfo): String {
        return "${info.versionCode}:${info.versionName.trim()}"
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.updates_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.updates_channel_description)
                setShowBadge(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        val permissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        return permissionGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showUpdateAvailableNotification(context: Context, info: AppUpdateInfo): Boolean {
        if (!canPostNotifications(context)) return false
        createNotificationChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_APP_UPDATE, true)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            OPEN_UPDATE_REQUEST_CODE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val downloadIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_APP_UPDATE, true)
            putExtra(EXTRA_START_UPDATE_DOWNLOAD, true)
        }
        val downloadPendingIntent = PendingIntent.getActivity(
            context,
            DOWNLOAD_UPDATE_REQUEST_CODE,
            downloadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val versionLabel = if (info.versionName.startsWith("v", ignoreCase = true)) {
            info.versionName
        } else {
            "v${info.versionName}"
        }
        val sizeText = AppUpdateManager.formatByteSize(info.sizeBytes)
        val summaryText = buildString {
            append("ABIR PLAYER ")
            append(versionLabel)
            if (sizeText.isNotEmpty()) {
                append(" (")
                append(sizeText)
                append(")")
            }
            append(" is ready to download.")
        }
        val expandedText = buildString {
            append(summaryText)
            val cleanNotes = info.changelog.trim()
            if (cleanNotes.isNotEmpty()) {
                append("\n\n")
                append(cleanNotes.take(450))
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_update)
            .setContentTitle("Update available • $versionLabel")
            .setContentText(summaryText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPendingIntent)
            .addAction(0, "Update Now", downloadPendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    fun cancelUpdateNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}

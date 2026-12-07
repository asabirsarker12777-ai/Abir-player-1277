package com.example.data.download

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.AbirPlayerApp
import com.example.MainActivity
import com.example.R
import com.example.data.local.AbirDao
import com.example.data.local.AbirDatabase
import com.example.data.local.DownloadItemEntity
import com.example.model.DownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.Locale

class DownloadForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var observerJob: Job? = null

    @Volatile
    private var lastActiveItems: List<DownloadItemEntity> = emptyList()

    private val dao: AbirDao by lazy {
        AbirDatabase.getInstance(applicationContext).abirDao()
    }

    private val notificationManager: NotificationManager by lazy {
        getSystemService(NotificationManager::class.java)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        promoteToForeground(buildNotification(emptyList()))
        startObservingDownloads()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                val targetId = intent.getLongExtra(EXTRA_DOWNLOAD_ID, -1L)
                serviceScope.launch {
                    val repo = (application as? AbirPlayerApp)?.repository
                    if (repo != null) {
                        if (targetId > 0L) {
                            repo.cancelDownload(targetId)
                        } else {
                            val active = dao.observeDownloads().firstOrNull().orEmpty()
                                .filter { it.isActiveDownload() }
                            active.forEach { repo.cancelDownload(it.id) }
                        }
                    }
                    delay(300L)
                    val remaining = dao.observeDownloads().firstOrNull().orEmpty()
                        .filter { it.isActiveDownload() }
                    if (remaining.isEmpty()) {
                        stopServiceCleanly()
                    }
                }
            }
            else -> {
                promoteToForeground(buildNotification(lastActiveItems))
                startObservingDownloads()
            }
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep active downloads running when the app is swiped away from recents.
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        observerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startObservingDownloads() {
        if (observerJob?.isActive == true) return
        observerJob = serviceScope.launch {
            var sawActiveItem = false
            var lastNotifyKey: String? = null
            var lastNotifyAtMs = 0L

            dao.observeDownloads()
                .distinctUntilChanged()
                .collect { allDownloads ->
                    val active = allDownloads.filter { it.isActiveDownload() }
                    lastActiveItems = active

                    if (active.isEmpty()) {
                        if (!sawActiveItem) {
                            delay(1500L)
                            val recheck = dao.observeDownloads().firstOrNull().orEmpty()
                                .filter { it.isActiveDownload() }
                            if (recheck.isEmpty()) {
                                stopServiceCleanly()
                                return@collect
                            }
                            lastActiveItems = recheck
                            sawActiveItem = true
                            postNotificationUpdate(recheck)
                            lastNotifyAtMs = System.currentTimeMillis()
                            lastNotifyKey = buildNotificationKey(recheck)
                        } else {
                            stopServiceCleanly()
                            return@collect
                        }
                    } else {
                        sawActiveItem = true
                        val key = buildNotificationKey(active)
                        val now = System.currentTimeMillis()
                        if (key != lastNotifyKey && (now - lastNotifyAtMs >= 350L || lastNotifyKey == null)) {
                            lastNotifyKey = key
                            lastNotifyAtMs = now
                            postNotificationUpdate(active)
                        }
                    }
                }
        }
    }

    private fun promoteToForeground(notification: Notification) {
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun postNotificationUpdate(activeItems: List<DownloadItemEntity>) {
        if (!canPostNotifications()) return
        runCatching {
            notificationManager.notify(NOTIFICATION_ID, buildNotification(activeItems))
        }
    }

    private fun canPostNotifications(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun stopServiceCleanly() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.downloads_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.downloads_channel_description)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(activeItems: List<DownloadItemEntity>): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            OPEN_APP_REQUEST_CODE,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelTargetId = activeItems.singleOrNull()?.id ?: -1L
        val cancelIntent = Intent(this, DownloadForegroundService::class.java).apply {
            action = ACTION_CANCEL
            putExtra(EXTRA_DOWNLOAD_ID, cancelTargetId)
        }
        val cancelPendingIntent = PendingIntent.getService(
            this,
            CANCEL_REQUEST_CODE,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_download)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(contentPendingIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, if (activeItems.size > 1) "Cancel All" else "Cancel", cancelPendingIntent)

        when {
            activeItems.isEmpty() -> {
                builder
                    .setContentTitle("Preparing download...")
                    .setContentText("Connecting to media stream")
                    .setProgress(100, 0, true)
            }
            activeItems.size == 1 -> {
                val item = activeItems.first()
                val title = item.title.ifBlank { "Downloading media" }
                builder.setContentTitle(title)
                if (item.status == DownloadStatus.QUEUED.name) {
                    builder
                        .setContentText("Queued • ${item.qualityLabel}")
                        .setProgress(100, 0, true)
                } else if (item.totalBytes > 0L) {
                    val percent = ((item.downloadedBytes * 100L) / item.totalBytes).toInt().coerceIn(0, 100)
                    val progressText = "$percent% • ${formatBytesShort(item.downloadedBytes)} / ${formatBytesShort(item.totalBytes)}"
                    builder
                        .setContentText(progressText)
                        .setProgress(100, percent, false)
                } else {
                    val statusText = if (item.downloadedBytes > 0L) {
                        "Downloading • ${formatBytesShort(item.downloadedBytes)}"
                    } else {
                        "Starting download..."
                    }
                    builder
                        .setContentText(statusText)
                        .setProgress(100, 0, true)
                }
            }
            else -> {
                val first = activeItems.first()
                val allKnownTotals = activeItems.all { it.totalBytes > 0L }
                val totalDownloaded = activeItems.sumOf { it.downloadedBytes.coerceAtLeast(0L) }
                builder.setContentTitle("Downloading ${activeItems.size} files")
                if (allKnownTotals) {
                    val totalSize = activeItems.sumOf { it.totalBytes }
                    val percent = if (totalSize > 0L) {
                        ((totalDownloaded * 100L) / totalSize).toInt().coerceIn(0, 100)
                    } else 0
                    builder
                        .setContentText("$percent% • ${first.title} (+${activeItems.size - 1} more)")
                        .setProgress(100, percent, false)
                } else {
                    builder
                        .setContentText("${first.title} (+${activeItems.size - 1} more)")
                        .setProgress(100, 0, true)
                }
            }
        }

        return builder.build()
    }

    private fun buildNotificationKey(activeItems: List<DownloadItemEntity>): String {
        val first = activeItems.firstOrNull() ?: return "empty"
        val totalSize = activeItems.sumOf { it.totalBytes.coerceAtLeast(0L) }
        val totalDown = activeItems.sumOf { it.downloadedBytes.coerceAtLeast(0L) }
        val pct = if (totalSize > 0L) ((totalDown * 100L) / totalSize).toInt() else -1
        return "${activeItems.size}|${first.id}|${first.status}|${first.title}|$pct|${totalDown / (128 * 1024)}"
    }

    private fun DownloadItemEntity.isActiveDownload(): Boolean {
        return status == DownloadStatus.DOWNLOADING.name || status == DownloadStatus.QUEUED.name
    }

    private fun formatBytesShort(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    companion object {
        const val CHANNEL_ID = "downloads"
        private const val NOTIFICATION_ID = 4102
        private const val OPEN_APP_REQUEST_CODE = 4103
        private const val CANCEL_REQUEST_CODE = 4104

        private const val ACTION_START = "com.example.data.download.action.START"
        private const val ACTION_CANCEL = "com.example.data.download.action.CANCEL"
        private const val EXTRA_DOWNLOAD_ID = "extra_download_id"

        fun start(context: Context) {
            val appContext = context.applicationContext
            val intent = Intent(appContext, DownloadForegroundService::class.java).apply {
                action = ACTION_START
            }
            runCatching {
                ContextCompat.startForegroundService(appContext, intent)
            }
        }
    }
}

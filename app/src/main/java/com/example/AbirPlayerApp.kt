package com.example

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.download.MediaDownloadManager
import com.example.data.local.AbirDatabase
import com.example.data.mediastore.AudioArtworkFetcher
import com.example.data.mediastore.MediaStoreScanner
import com.example.data.mediastore.VideoThumbnailFetcher
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MediaRepository
import com.example.data.update.UpdateCheckScheduler
import com.example.data.update.UpdateNotificationHelper
import com.example.player.IslandDiagnostics
import com.example.player.IslandKeepAliveService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AbirPlayerApp : Application(), ImageLoaderFactory {

    lateinit var repository: MediaRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        IslandDiagnostics.installCrashHandler(this)
        appScope.launch {
            IslandDiagnostics.recordProcessExitReasons(this@AbirPlayerApp)
        }
        val database = AbirDatabase.getInstance(this)
        val scanner = MediaStoreScanner(this)
        val prefs = UserPreferencesRepository(this)
        val downloadManager = MediaDownloadManager(this, database.abirDao())
        repository = MediaRepository(
            dao = database.abirDao(),
            scanner = scanner,
            prefs = prefs,
            downloadManager = downloadManager
        )
        UpdateNotificationHelper.createNotificationChannel(this)
        appScope.launch {
            val initialSettings = prefs.settingsFlow.first()
            UpdateCheckScheduler.syncSchedule(this@AbirPlayerApp, initialSettings.autoCheckUpdates)
            IslandKeepAliveService.sync(this@AbirPlayerApp, initialSettings)
        }
        appScope.launch {
            repository.completedAudioEvents.collectLatest {
                val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Manifest.permission.READ_MEDIA_AUDIO
                } else {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                }
                if (ContextCompat.checkSelfPermission(this@AbirPlayerApp, audioPermission) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    repository.refreshAudioLibrary()
                }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun newImageLoader(): ImageLoader {
        // Bounded memory, disk cache, and IO parallelism tuned for smooth scrolling without thread contention
        return ImageLoader.Builder(this)
            .components {
                add(AudioArtworkFetcher.Factory(this@AbirPlayerApp))
                add(VideoThumbnailFetcher.Factory(this@AbirPlayerApp))
            }
            .fetcherDispatcher(Dispatchers.IO.limitedParallelism(3))
            .decoderDispatcher(Dispatchers.Default.limitedParallelism(2))
            .allowRgb565(true)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_media_cache"))
                    .maxSizeBytes(48L * 1024 * 1024)
                    .build()
            }
            .crossfade(false)
            .build()
    }
}

package com.example

import android.app.Application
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

class AbirPlayerApp : Application(), ImageLoaderFactory {

    lateinit var repository: MediaRepository
        private set

    override fun onCreate() {
        super.onCreate()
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
    }

    override fun newImageLoader(): ImageLoader {
        // Bounded memory & disk cache tuned for 4GB RAM and entry-level Android devices
        return ImageLoader.Builder(this)
            .components {
                add(AudioArtworkFetcher.Factory(this@AbirPlayerApp))
                add(VideoThumbnailFetcher.Factory(this@AbirPlayerApp))
            }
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
            .crossfade(true)
            .build()
    }
}

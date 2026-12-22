package com.example.data.mediastore

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Size
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import coil.size.pxOrElse
import androidx.core.graphics.drawable.toDrawable
import com.example.model.AudioTrack
import com.example.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreScanner(private val context: Context) {

    suspend fun scanAudioTracks(): List<AudioTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<AudioTrack>()
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.IS_MUSIC
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Audio.Media.DURATION} > 1000",
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val isMusicCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_MUSIC)
                val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                } else -1

                while (cursor.moveToNext()) {
                    val mime = cursor.getStringOrNull(mimeCol).orEmpty()
                    val isMusic = cursor.getInt(isMusicCol) != 0
                    val supportedAudio = isMusic || isSupportedAudioMime(mime)
                    if (!supportedAudio) continue

                    val id = cursor.getLong(idCol)
                    val albumId = cursor.getLong(albumIdCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val rawTitle = cursor.getStringOrNull(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Track"
                    val rawArtist = cursor.getStringOrNull(artistCol)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                    val rawAlbum = cursor.getStringOrNull(albumCol)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Singles"
                    val folder = if (bucketCol >= 0) {
                        cursor.getStringOrNull(bucketCol)?.takeIf { it.isNotBlank() } ?: "Music"
                    } else "Music"
                    val artworkUri = buildAudioArtworkUri(
                        trackUri = contentUri.toString(),
                        albumId = albumId,
                        album = rawAlbum,
                        folder = folder
                    )

                    tracks.add(
                        AudioTrack(
                            id = id,
                            uri = contentUri.toString(),
                            title = rawTitle,
                            artist = rawArtist,
                            album = rawAlbum,
                            albumId = albumId,
                            durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                            mimeType = mime,
                            sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                            dateAddedSec = cursor.getLong(dateCol).coerceAtLeast(0L),
                            artworkUri = artworkUri,
                            folderName = folder,
                            formatBadge = deriveAudioBadge(mime, rawTitle)
                        )
                    )
                }
            }
        }
        tracks
    }

    suspend fun scanVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        val videos = mutableListOf<VideoItem>()
        val projection = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME
        ).toTypedArray()

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val displayCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val bucketIdCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val displayName = cursor.getStringOrNull(displayCol)
                    val title = cursor.getStringOrNull(titleCol)
                        ?.takeIf { it.isNotBlank() }
                        ?: displayName?.substringBeforeLast('.')
                        ?: "Video $id"
                    val folder = cursor.getStringOrNull(bucketNameCol)?.takeIf { it.isNotBlank() } ?: "Movies"
                    val bucketId = cursor.getStringOrNull(bucketIdCol) ?: folder

                    videos.add(
                        VideoItem(
                            id = id,
                            uri = contentUri.toString(),
                            title = title,
                            folderName = folder,
                            bucketId = bucketId,
                            durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                            width = cursor.getInt(widthCol).coerceAtLeast(0),
                            height = cursor.getInt(heightCol).coerceAtLeast(0),
                            sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                            dateAddedSec = cursor.getLong(dateCol).coerceAtLeast(0L),
                            mimeType = cursor.getStringOrNull(mimeCol) ?: "video/*"
                        )
                    )
                }
            }
        }
        videos
    }

    suspend fun resolveAudioFromSafUri(uri: Uri): AudioTrack? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.let { runCatching { Uri.decode(it) }.getOrDefault(it) }
            ?.takeIf { it.isNotBlank() }
            ?: "Local Audio"
        var size = 0L
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let {
                            c.getString(it)?.takeIf { name -> name.isNotBlank() }?.let { name ->
                                displayName = name
                            }
                        }
                        c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let {
                            size = c.getLong(it)
                        }
                    }
                }
        }
        var title = displayName.substringBeforeLast('.').ifBlank { displayName }
        var artist = "Picked Audio"
        var album = "Device Storage"
        var duration = 0L
        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { duration = it }
        }
        runCatching { retriever.release() }

        val mime = runCatching { resolver.getType(uri) }.getOrNull() ?: "audio/*"
        AudioTrack(
            id = uri.toString().hashCode().toLong(),
            uri = uri.toString(),
            title = title,
            artist = artist,
            album = album,
            albumId = -1L,
            durationMs = duration,
            mimeType = mime,
            sizeBytes = size,
            dateAddedSec = System.currentTimeMillis() / 1000L,
            artworkUri = buildAudioArtworkUri(
                trackUri = uri.toString(),
                albumId = -1L,
                album = album,
                folder = "Storage Access"
            ),
            folderName = "Storage Access",
            formatBadge = deriveAudioBadge(mime, displayName)
        )
    }

    suspend fun resolveVideoFromSafUri(uri: Uri): VideoItem = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.let { runCatching { Uri.decode(it) }.getOrDefault(it) }
            ?.takeIf { it.isNotBlank() }
            ?: "Local Video"
        var size = 0L
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let {
                            c.getString(it)?.takeIf { name -> name.isNotBlank() }?.let { name ->
                                displayName = name
                            }
                        }
                        c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let {
                            size = c.getLong(it)
                        }
                    }
                }
        }
        val mime = runCatching { resolver.getType(uri) }.getOrNull() ?: "video/*"
        VideoItem(
            id = uri.toString().hashCode().toLong(),
            uri = uri.toString(),
            title = displayName.substringBeforeLast('.').ifBlank { displayName },
            folderName = "Storage Access",
            bucketId = "saf",
            durationMs = 0L,
            width = 0,
            height = 0,
            sizeBytes = size,
            dateAddedSec = System.currentTimeMillis() / 1000L,
            mimeType = mime
        )
    }

    private fun isSupportedAudioMime(mime: String): Boolean {
        val m = mime.lowercase()
        return m.contains("mpeg") || m.contains("mp3") || m.contains("aac") ||
            m.contains("mp4a") || m.contains("flac") || m.contains("wav") ||
            m.contains("x-wav") || m.contains("ogg") || m.contains("opus")
    }

    private fun deriveAudioBadge(mime: String, title: String): String {
        val lower = "$mime $title".lowercase()
        return when {
            lower.contains("flac") -> "FLAC"
            lower.contains("wav") || lower.contains("pcm") -> "WAV"
            lower.contains("aac") || lower.contains("mp4a") || lower.contains("m4a") -> "AAC"
            lower.contains("mpeg") || lower.contains("mp3") -> "MP3"
            lower.contains("opus") -> "OPUS"
            lower.contains("ogg") -> "OGG"
            else -> "AUDIO"
        }
    }

    private fun Cursor.getStringOrNull(index: Int): String? =
        if (index >= 0 && !isNull(index)) getString(index) else null
}

data class VideoThumbnailKey(val uri: String, val mediaId: Long)

class VideoThumbnailFetcher(
    private val context: Context,
    private val data: VideoThumbnailKey,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val bitmap = loadVideoThumbnail(context.contentResolver, data) ?: return null
        return DrawableResult(
            drawable = bitmap.toDrawable(context.resources),
            isSampled = true,
            dataSource = DataSource.DISK
        )
    }

    private fun loadVideoThumbnail(resolver: ContentResolver, key: VideoThumbnailKey): Bitmap? {
        return runCatching {
            val uri = Uri.parse(key.uri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val targetW = options.size.width.pxOrElse { 480 }.coerceIn(192, 512)
                val targetH = options.size.height.pxOrElse { 270 }.coerceIn(108, 320)
                resolver.loadThumbnail(uri, Size(targetW, targetH), null)
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Video.Thumbnails.getThumbnail(
                    resolver,
                    key.mediaId,
                    MediaStore.Video.Thumbnails.MINI_KIND,
                    null
                )
            }
        }.getOrNull()
    }

    class Factory(private val context: Context) : Fetcher.Factory<VideoThumbnailKey> {
        override fun create(
            data: VideoThumbnailKey,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher = VideoThumbnailFetcher(context, data, options)
    }
}

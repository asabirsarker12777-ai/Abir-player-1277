package com.example.data.mediastore

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.core.graphics.drawable.toDrawable
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val ABIR_AUDIO_ART_SCHEME = "abirart"

fun buildAudioArtworkUri(
    trackUri: String,
    albumId: Long,
    album: String,
    folder: String
): String {
    return Uri.Builder()
        .scheme(ABIR_AUDIO_ART_SCHEME)
        .authority("track")
        .appendQueryParameter("uri", trackUri)
        .appendQueryParameter("albumId", albumId.toString())
        .appendQueryParameter("album", album)
        .appendQueryParameter("folder", folder)
        .build()
        .toString()
}

fun upgradeLegacyArtworkUri(
    artworkUri: String?,
    trackUri: String,
    albumId: Long,
    album: String,
    folder: String
): String? {
    if (trackUri.isBlank()) return artworkUri
    if (artworkUri == null || artworkUri.startsWith("content://media/external/audio/albumart")) {
        if (trackUri.startsWith("content://") || trackUri.startsWith("file://")) {
            return buildAudioArtworkUri(trackUri, albumId, album, folder)
        }
    }
    return artworkUri
}

fun loadAudioArtworkBitmap(context: Context, artUri: Uri, maxSize: Int = 512): Bitmap? {
    if (artUri.scheme != ABIR_AUDIO_ART_SCHEME) return null
    val trackUriStr = artUri.getQueryParameter("uri")?.takeIf { it.isNotBlank() } ?: return null
    val albumId = artUri.getQueryParameter("albumId")?.toLongOrNull() ?: -1L
    val album = artUri.getQueryParameter("album").orEmpty()
    val folder = artUri.getQueryParameter("folder").orEmpty()

    // 1. Always prioritize the track's own embedded artwork so songs never borrow another track's cover
    val embeddedBytes = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(trackUriStr))
            retriever.embeddedPicture
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrNull()

    if (embeddedBytes != null && embeddedBytes.isNotEmpty()) {
        decodeSampledBitmap(embeddedBytes, maxSize)?.let { return it }
    }

    // 2. Only fall back to album artwork when the track belongs to a real, non-generic album
    if (albumId > 0L && isDistinctAlbumName(album, folder)) {
        val albumArtUri = Uri.parse("content://media/external/audio/albumart/$albumId")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val thumb = runCatching {
                context.contentResolver.loadThumbnail(albumArtUri, Size(maxSize, maxSize), null)
            }.getOrNull()
            if (thumb != null) return thumb
        }
        val streamBytes = runCatching {
            context.contentResolver.openInputStream(albumArtUri)?.use { it.readBytes() }
        }.getOrNull()
        if (streamBytes != null && streamBytes.isNotEmpty()) {
            decodeSampledBitmap(streamBytes, maxSize)?.let { return it }
        }
    }
    return null
}

internal fun isDistinctAlbumName(album: String, folder: String): Boolean {
    val clean = album.trim().lowercase()
    if (clean.isBlank() ||
        clean == "<unknown>" ||
        clean == "unknown" ||
        clean == "unknown album" ||
        clean == "singles" ||
        clean == "single" ||
        clean == "music" ||
        clean == "audio" ||
        clean == "download" ||
        clean == "downloads" ||
        clean == "whatsapp audio" ||
        clean == "recordings" ||
        clean == "storage access" ||
        clean == "device storage"
    ) {
        return false
    }
    return folder.isBlank() || !clean.equals(folder.trim(), ignoreCase = true)
}

private fun decodeSampledBitmap(bytes: ByteArray, maxDim: Int): Bitmap? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sampleSize = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        if (maxSide > maxDim && maxDim > 0) {
            while (maxSide / (sampleSize * 2) >= maxDim) {
                sampleSize *= 2
            }
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }.getOrNull()
}

class AudioArtworkFetcher(
    private val context: Context,
    private val data: Uri
) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        val bitmap = loadAudioArtworkBitmap(context, data, maxSize = 512) ?: return@withContext null
        DrawableResult(
            drawable = bitmap.toDrawable(context.resources),
            isSampled = true,
            dataSource = DataSource.DISK
        )
    }

    class Factory(private val context: Context) : Fetcher.Factory<Uri> {
        override fun create(
            data: Uri,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher? {
            return if (data.scheme == ABIR_AUDIO_ART_SCHEME) {
                AudioArtworkFetcher(context, data)
            } else {
                null
            }
        }
    }
}

package com.example.data.mediastore

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.LruCache
import android.util.Size
import androidx.core.graphics.drawable.toDrawable
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import coil.size.pxOrElse
import com.example.data.local.AbirDatabase
import java.io.File

const val ABIR_AUDIO_ART_SCHEME = "abirart"

private val missingEmbeddedArtCache = object : LruCache<String, Boolean>(512) {}
private val missingAlbumArtCache = object : LruCache<Long, Boolean>(256) {}

fun clearAudioArtworkMissingCaches() {
    synchronized(missingEmbeddedArtCache) {
        missingEmbeddedArtCache.evictAll()
    }
    synchronized(missingAlbumArtCache) {
        missingAlbumArtCache.evictAll()
    }
}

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
    val knownNoEmbedded = synchronized(missingEmbeddedArtCache) {
        missingEmbeddedArtCache.get(trackUriStr) == true
    }
    if (!knownNoEmbedded) {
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
        } else {
            synchronized(missingEmbeddedArtCache) {
                missingEmbeddedArtCache.put(trackUriStr, true)
            }
        }
    }

    // 2. Fallback to saved download cover artwork (filesDir/audio_art/<id>.jpg) matched by URI, path, or name
    loadCompletedDownloadArtworkBytes(context, trackUriStr)?.let { savedBytes ->
        decodeSampledBitmap(savedBytes, maxSize)?.let { return it }
    }

    // 3. Only fall back to album artwork when the track belongs to a real, non-generic album
    if (albumId > 0L && isDistinctAlbumName(album, folder)) {
        val knownNoAlbumArt = synchronized(missingAlbumArtCache) {
            missingAlbumArtCache.get(albumId) == true
        }
        if (knownNoAlbumArt) return null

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
        synchronized(missingAlbumArtCache) {
            missingAlbumArtCache.put(albumId, true)
        }
    }
    return null
}

private data class ResolvedTrackMetadata(
    val filePath: String?,
    val displayName: String?
)

private fun loadCompletedDownloadArtworkBytes(context: Context, trackUriStr: String): ByteArray? {
    return runCatching {
        val completedWithArt = AbirDatabase.getInstance(context)
            .abirDao()
            .getCompletedDownloadsSync()
            .filter { !it.localArtworkPath.isNullOrBlank() }
        if (completedWithArt.isEmpty()) return null

        // Direct URI match first (fast path, covers Downloads player and identical MediaStore URIs)
        val exactMatch = completedWithArt.firstOrNull { it.localUri == trackUriStr }
        if (exactMatch != null) {
            val file = exactMatch.localArtworkPath?.let { File(it) }
            if (file != null && file.exists() && file.length() > 0L) {
                return file.readBytes()
            }
        }

        val trackMeta = resolveUriPathAndName(context, trackUriStr)
        val trackPathNorm = trackMeta.filePath?.lowercase()
        val trackNameNorm = trackMeta.displayName?.lowercase()
        if (trackPathNorm == null && trackNameNorm == null) return null

        val matched = completedWithArt.firstOrNull { item ->
            val itemUri = item.localUri ?: return@firstOrNull false
            val itemMeta = resolveUriPathAndName(context, itemUri)
            val pathMatched = trackPathNorm != null &&
                itemMeta.filePath != null &&
                itemMeta.filePath.equals(trackPathNorm, ignoreCase = true)
            val nameMatched = trackNameNorm != null &&
                itemMeta.displayName != null &&
                itemMeta.displayName.equals(trackNameNorm, ignoreCase = true)
            pathMatched || nameMatched
        } ?: return null

        val artFile = matched.localArtworkPath?.let { File(it) } ?: return null
        if (artFile.exists() && artFile.length() > 0L) artFile.readBytes() else null
    }.getOrNull()
}

private fun resolveUriPathAndName(context: Context, uriStr: String): ResolvedTrackMetadata {
    val parsed = runCatching { Uri.parse(uriStr) }.getOrNull()
        ?: return ResolvedTrackMetadata(null, null)
    if (parsed.scheme == "file") {
        val path = parsed.path?.takeIf { it.isNotBlank() }
        val name = path?.let { File(it).name }
        return ResolvedTrackMetadata(path, name)
    }
    if (parsed.scheme != "content") {
        return ResolvedTrackMetadata(null, null)
    }
    var filePath: String? = null
    var displayName: String? = null
    runCatching {
        @Suppress("DEPRECATION")
        val projection = arrayOf(
            MediaStore.MediaColumns.DATA,
            OpenableColumns.DISPLAY_NAME
        )
        context.contentResolver.query(parsed, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                if (dataCol >= 0) {
                    filePath = cursor.getString(dataCol)?.takeIf { it.isNotBlank() }
                }
                val nameCol = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameCol >= 0) {
                    displayName = cursor.getString(nameCol)?.takeIf { it.isNotBlank() }
                }
            }
        }
    }
    if (displayName == null && filePath != null) {
        displayName = File(filePath!!).name
    }
    return ResolvedTrackMetadata(filePath, displayName)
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
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }.getOrNull()
}

class AudioArtworkFetcher(
    private val context: Context,
    private val data: Uri,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val reqW = options.size.width.pxOrElse { 192 }
        val reqH = options.size.height.pxOrElse { 192 }
        val targetSize = maxOf(reqW, reqH).coerceIn(96, 512)
        val bitmap = loadAudioArtworkBitmap(context, data, maxSize = targetSize) ?: return null
        return DrawableResult(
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
                AudioArtworkFetcher(context, data, options)
            } else {
                null
            }
        }
    }
}

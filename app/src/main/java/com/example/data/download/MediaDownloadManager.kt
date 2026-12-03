package com.example.data.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import com.example.data.local.AbirDao
import com.example.data.local.DownloadItemEntity
import com.example.model.DownloadMediaType
import com.example.model.DownloadOption
import com.example.model.DownloadStatus
import com.example.model.InspectedMediaInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

class MediaDownloadManager(
    private val context: Context,
    private val dao: AbirDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val pausedIds = ConcurrentHashMap.newKeySet<Long>()
    private val canceledIds = ConcurrentHashMap.newKeySet<Long>()

    private val partDir: File by lazy {
        File(context.filesDir, "downloads_part").apply { mkdirs() }
    }

    init {
        scope.launch {
            // Reconcile any interrupted downloads once on cold start
            // Paused status preserves existing partial bytes on disk
            val list = dao.observeDownloads().firstOrNull().orEmpty()
            list.filter {
                (it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.QUEUED.name) &&
                    !activeJobs.containsKey(it.id)
            }.forEach { stale ->
                dao.updateDownloadStatus(stale.id, DownloadStatus.PAUSED.name, null, System.currentTimeMillis())
            }
        }
    }

    suspend fun inspectUrl(rawUrl: String): Result<InspectedMediaInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = normalizeHttpUrl(rawUrl)
                ?: error("Enter a valid http:// or https:// link.")

            val youtubeId = extractYouTubeVideoId(cleanUrl)
            if (youtubeId != null) {
                return@runCatching inspectYouTubeUrl(cleanUrl, youtubeId)
            }

            inspectDirectMediaUrl(cleanUrl)
        }
    }

    private fun inspectYouTubeUrl(cleanUrl: String, videoId: String): InspectedMediaInfo {
        val canonicalWatchUrl = "https://www.youtube.com/watch?v=$videoId"
        val oembedUrl = "https://www.youtube.com/oembed?url=${URLEncoder.encode(canonicalWatchUrl, "UTF-8")}&format=json"

        var title = "YouTube Video ($videoId)"
        var author = "YouTube Channel"
        var thumbnailUrl: String? = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        var resolutionLabel: String? = null

        runCatching {
            val conn = openConnection(oembedUrl, method = "GET")
            val code = conn.responseCode
            if (code in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                title = json.optString("title").takeIf { it.isNotBlank() } ?: title
                author = json.optString("author_name").takeIf { it.isNotBlank() } ?: author
                thumbnailUrl = json.optString("thumbnail_url").takeIf { it.isNotBlank() } ?: thumbnailUrl
                val w = json.optInt("width", 0)
                val h = json.optInt("height", 0)
                if (w > 0 && h > 0) {
                    resolutionLabel = "${w}x${h}"
                }
            }
            conn.disconnect()
        }

        val options = listOf(
            DownloadOption(
                id = "yt_1080",
                label = "1080p MP4",
                mediaType = DownloadMediaType.MP4,
                downloadUrl = null,
                mimeType = "video/mp4",
                isAuthorized = false
            ),
            DownloadOption(
                id = "yt_720",
                label = "720p MP4",
                mediaType = DownloadMediaType.MP4,
                downloadUrl = null,
                mimeType = "video/mp4",
                isAuthorized = false
            ),
            DownloadOption(
                id = "yt_audio",
                label = "Audio M4A",
                mediaType = DownloadMediaType.AUDIO,
                downloadUrl = null,
                mimeType = "audio/mp4",
                isAuthorized = false
            )
        )

        return InspectedMediaInfo(
            originalUrl = canonicalWatchUrl,
            isYouTubeLink = true,
            videoId = videoId,
            title = title,
            author = author,
            thumbnailUrl = thumbnailUrl,
            resolutionLabel = resolutionLabel,
            isAuthorizedForDownload = false,
            authorizationNote = "YouTube restricts direct third-party MP4/audio downloads. Open in YouTube for official offline saving, or provide an authorized direct media URL below.",
            options = options
        )
    }

    private fun inspectDirectMediaUrl(cleanUrl: String): InspectedMediaInfo {
        val uri = Uri.parse(cleanUrl)
        val lower = cleanUrl.lowercase()
        val host = uri.host ?: "Direct Media"

        var contentType = ""
        var contentLength = -1L
        var filename = uri.lastPathSegment?.takeIf { it.isNotBlank() } ?: "media_file"

        // Probe HTTP headers with HEAD, fallback to 1-byte GET if server rejects HEAD
        var probed = false
        runCatching {
            val conn = openConnection(cleanUrl, method = "HEAD")
            val code = conn.responseCode
            if (code in 200..299) {
                contentType = conn.contentType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
                contentLength = conn.contentLengthLong
                parseDispositionFilename(conn.getHeaderField("Content-Disposition"))?.let { filename = it }
                probed = true
            }
            conn.disconnect()
        }

        if (!probed) {
            runCatching {
                val conn = openConnection(cleanUrl, method = "GET")
                conn.setRequestProperty("Range", "bytes=0-0")
                val code = conn.responseCode
                if (code in 200..299 || code == 206) {
                    contentType = conn.contentType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
                    val cr = conn.getHeaderField("Content-Range")
                    contentLength = cr?.substringAfterLast('/')?.toLongOrNull() ?: conn.contentLengthLong
                    parseDispositionFilename(conn.getHeaderField("Content-Disposition"))?.let { filename = it }
                }
                conn.disconnect()
            }
        }

        val isHls = lower.contains(".m3u8") ||
            contentType == "application/vnd.apple.mpegurl" ||
            contentType == "application/x-mpegurl"

        if (isHls) {
            val hlsOptions = parseHlsVariants(cleanUrl)
            return InspectedMediaInfo(
                originalUrl = cleanUrl,
                isYouTubeLink = false,
                videoId = null,
                title = filename.substringBeforeLast('.').ifBlank { "HLS Stream" },
                author = host,
                thumbnailUrl = null,
                resolutionLabel = "HLS",
                isAuthorizedForDownload = false,
                authorizationNote = "HLS (.m3u8) playlists stream live segments rather than a single MP4 file. Play via Network tab or use a direct MP4/audio URL to download.",
                options = hlsOptions
            )
        }

        val isAudio = contentType.startsWith("audio/") ||
            lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".aac") ||
            lower.endsWith(".flac") || lower.endsWith(".wav") || lower.endsWith(".ogg")

        val resolvedMime = when {
            contentType.startsWith("video/") || contentType.startsWith("audio/") -> contentType
            isAudio -> {
                val ext = filename.substringAfterLast('.', "m4a").lowercase()
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "audio/mp4"
            }
            else -> "video/mp4"
        }

        val mediaType = if (isAudio) DownloadMediaType.AUDIO else DownloadMediaType.MP4
        val cleanTitle = filename.substringBeforeLast('.').ifBlank { "Downloaded Media" }

        val options = listOf(
            DownloadOption(
                id = "direct_primary",
                label = if (isAudio) "Audio (${filename.substringAfterLast('.', "M4A").uppercase()})" else "MP4 Video",
                mediaType = mediaType,
                downloadUrl = cleanUrl,
                mimeType = resolvedMime,
                sizeBytes = contentLength,
                isAuthorized = true
            )
        )

        return InspectedMediaInfo(
            originalUrl = cleanUrl,
            isYouTubeLink = false,
            videoId = null,
            title = cleanTitle,
            author = host,
            thumbnailUrl = null,
            resolutionLabel = if (isAudio) "Audio" else "MP4",
            isAuthorizedForDownload = true,
            authorizationNote = null,
            options = options
        )
    }

    private fun parseHlsVariants(masterUrl: String): List<DownloadOption> {
        val list = mutableListOf<DownloadOption>()
        runCatching {
            val conn = openConnection(masterUrl, method = "GET")
            if (conn.responseCode in 200..299) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val lines = text.lines()
                lines.forEachIndexed { idx, line ->
                    if (line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                        val res = Regex("RESOLUTION=([0-9]+x[0-9]+)").find(line)?.groupValues?.get(1)
                        val bw = Regex("BANDWIDTH=([0-9]+)").find(line)?.groupValues?.get(1)?.toLongOrNull()
                        val label = res ?: bw?.let { "${it / 1000} kbps" } ?: "Stream ${list.size + 1}"
                        list.add(
                            DownloadOption(
                                id = "hls_$idx",
                                label = label,
                                mediaType = DownloadMediaType.MP4,
                                downloadUrl = null,
                                mimeType = "application/vnd.apple.mpegurl",
                                isAuthorized = false
                            )
                        )
                    }
                }
            }
            conn.disconnect()
        }
        if (list.isEmpty()) {
            list.add(
                DownloadOption(
                    id = "hls_auto",
                    label = "HLS Auto",
                    mediaType = DownloadMediaType.MP4,
                    downloadUrl = null,
                    mimeType = "application/vnd.apple.mpegurl",
                    isAuthorized = false
                )
            )
        }
        return list
    }

    suspend fun enqueueDownload(
        sourceUrl: String,
        downloadUrl: String,
        title: String,
        author: String,
        thumbnailUrl: String?,
        mediaType: DownloadMediaType,
        qualityLabel: String,
        mimeType: String,
        expectedBytes: Long
    ): Long {
        val now = System.currentTimeMillis()
        val entity = DownloadItemEntity(
            sourceUrl = sourceUrl,
            downloadUrl = downloadUrl,
            title = title.ifBlank { "Media Download" },
            author = author.ifBlank { "ABIR PLAYER" },
            thumbnailUrl = thumbnailUrl,
            mediaType = mediaType.name,
            qualityLabel = qualityLabel,
            mimeType = mimeType,
            status = DownloadStatus.QUEUED.name,
            downloadedBytes = 0L,
            totalBytes = expectedBytes,
            supportsResume = false,
            partFilePath = "",
            createdAt = now,
            updatedAt = now
        )
        val id = dao.insertDownload(entity)
        val partFile = File(partDir, "download_$id.part")
        dao.updateDownloadPartPath(id, partFile.absolutePath)
        launchDownloadJob(id)
        return id
    }

    fun resumeDownload(id: Long) {
        if (activeJobs.containsKey(id)) return
        pausedIds.remove(id)
        canceledIds.remove(id)
        launchDownloadJob(id)
    }

    fun pauseDownload(id: Long) {
        pausedIds.add(id)
        activeJobs.remove(id)?.cancel()
        scope.launch {
            dao.updateDownloadStatus(id, DownloadStatus.PAUSED.name, null, System.currentTimeMillis())
        }
    }

    fun cancelDownload(id: Long) {
        canceledIds.add(id)
        pausedIds.remove(id)
        activeJobs.remove(id)?.cancel()
        scope.launch {
            val item = dao.getDownloadById(id)
            if (item != null && item.partFilePath.isNotBlank()) {
                runCatching { File(item.partFilePath).delete() }
            }
            dao.updateDownloadProgress(id, 0L, item?.totalBytes ?: -1L, false, DownloadStatus.CANCELED.name, System.currentTimeMillis())
        }
    }

    fun deleteDownload(id: Long) {
        canceledIds.add(id)
        activeJobs.remove(id)?.cancel()
        scope.launch {
            val item = dao.getDownloadById(id)
            if (item != null && item.partFilePath.isNotBlank()) {
                runCatching { File(item.partFilePath).delete() }
            }
            dao.deleteDownload(id)
        }
    }

    fun clearFinishedHistory() {
        scope.launch {
            dao.clearFinishedDownloads()
        }
    }

    private fun launchDownloadJob(id: Long) {
        val job = scope.launch {
            executeDownload(id)
        }
        activeJobs[id] = job
    }

    private suspend fun executeDownload(id: Long) {
        var conn: HttpURLConnection? = null
        try {
            val item = dao.getDownloadById(id) ?: return
            val partFile = if (item.partFilePath.isNotBlank()) {
                File(item.partFilePath)
            } else {
                File(partDir, "download_$id.part").also { dao.updateDownloadPartPath(id, it.absolutePath) }
            }
            partFile.parentFile?.mkdirs()

            var existingBytes = if (partFile.exists()) partFile.length() else 0L
            dao.updateDownloadProgress(
                id = id,
                downloadedBytes = existingBytes,
                totalBytes = item.totalBytes,
                supportsResume = item.supportsResume,
                status = DownloadStatus.DOWNLOADING.name,
                updatedAt = System.currentTimeMillis()
            )

            conn = openConnection(item.downloadUrl, method = "GET")
            if (existingBytes > 0L) {
                conn.setRequestProperty("Range", "bytes=$existingBytes-")
            }

            var responseCode = conn.responseCode
            if (responseCode == 416) {
                // Range not satisfiable; restart cleanly from 0
                conn.disconnect()
                partFile.delete()
                existingBytes = 0L
                conn = openConnection(item.downloadUrl, method = "GET")
                responseCode = conn.responseCode
            }

            if (responseCode !in 200..299 && responseCode != 206) {
                error("HTTP $responseCode while downloading")
            }

            val isPartial = responseCode == 206
            val append = isPartial && existingBytes > 0L
            if (!append) {
                existingBytes = 0L
            }

            val acceptRangesHeader = conn.getHeaderField("Accept-Ranges")?.lowercase().orEmpty()
            val supportsResume = isPartial || acceptRangesHeader.contains("bytes")
            val contentLength = conn.contentLengthLong
            val totalBytes = when {
                isPartial -> {
                    val cr = conn.getHeaderField("Content-Range")
                    cr?.substringAfterLast('/')?.toLongOrNull()
                        ?: if (contentLength > 0) existingBytes + contentLength else item.totalBytes
                }
                contentLength > 0 -> contentLength
                else -> item.totalBytes
            }

            var downloaded = existingBytes
            var lastDbUpdate = 0L
            val buffer = ByteArray(32 * 1024)

            conn.inputStream.use { input ->
                FileOutputStream(partFile, append).use { output ->
                    while (currentCoroutineContext().isActive) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastDbUpdate >= 350L) {
                            lastDbUpdate = now
                            dao.updateDownloadProgress(
                                id = id,
                                downloadedBytes = downloaded,
                                totalBytes = totalBytes,
                                supportsResume = supportsResume,
                                status = DownloadStatus.DOWNLOADING.name,
                                updatedAt = now
                            )
                        }
                    }
                    output.flush()
                }
            }

            if (!currentCoroutineContext().isActive || pausedIds.contains(id) || canceledIds.contains(id)) {
                return
            }

            val finalUri = exportCompletedFile(
                partFile = partFile,
                title = item.title,
                mediaType = item.mediaType,
                mimeType = item.mimeType
            )
            val finalSize = partFile.length().coerceAtLeast(downloaded)
            runCatching { partFile.delete() }
            dao.markDownloadCompleted(
                id = id,
                totalBytes = finalSize,
                localUri = finalUri,
                updatedAt = System.currentTimeMillis()
            )
        } catch (_: CancellationException) {
            when {
                canceledIds.remove(id) -> {
                    dao.updateDownloadStatus(id, DownloadStatus.CANCELED.name, null, System.currentTimeMillis())
                }
                pausedIds.remove(id) -> {
                    dao.updateDownloadStatus(id, DownloadStatus.PAUSED.name, null, System.currentTimeMillis())
                }
                else -> {
                    dao.updateDownloadStatus(id, DownloadStatus.PAUSED.name, null, System.currentTimeMillis())
                }
            }
        } catch (t: Throwable) {
            if (!pausedIds.remove(id) && !canceledIds.remove(id)) {
                dao.updateDownloadStatus(
                    id = id,
                    status = DownloadStatus.FAILED.name,
                    errorMessage = t.localizedMessage ?: "Download failed",
                    updatedAt = System.currentTimeMillis()
                )
            }
        } finally {
            runCatching { conn?.disconnect() }
            activeJobs.remove(id)
        }
    }

    private fun exportCompletedFile(
        partFile: File,
        title: String,
        mediaType: String,
        mimeType: String
    ): String {
        val ext = when {
            mimeType.contains("mpeg") -> "mp3"
            mimeType.contains("flac") -> "flac"
            mimeType.contains("wav") -> "wav"
            mimeType.contains("ogg") -> "ogg"
            mediaType == DownloadMediaType.AUDIO.name -> "m4a"
            else -> "mp4"
        }
        val safeTitle = title.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().ifEmpty { "abir_media" }
        val fileName = "${safeTitle}_${System.currentTimeMillis() % 10000}.$ext"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ABIR PLAYER")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    partFile.inputStream().use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                return uri.toString()
            }
        }

        val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "ABIR_PLAYER").apply { mkdirs() }
        val destFile = File(outDir, fileName)
        partFile.inputStream().use { input ->
            FileOutputStream(destFile).use { out -> input.copyTo(out) }
        }
        return Uri.fromFile(destFile).toString()
    }

    private fun openConnection(rawUrl: String, method: String): HttpURLConnection {
        return (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 ABIRPlayer/1.0")
        }
    }

    private fun parseDispositionFilename(disposition: String?): String? {
        if (disposition.isNullOrBlank()) return null
        val match = Regex("filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?", RegexOption.IGNORE_CASE)
            .find(disposition)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    companion object {
        fun normalizeHttpUrl(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            val match = Regex("^(https?)://(.+)$", RegexOption.IGNORE_CASE).find(trimmed) ?: return null
            val scheme = match.groupValues[1].lowercase()
            return "$scheme://${match.groupValues[2]}"
        }

        fun extractYouTubeVideoId(url: String): String? {
            val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
            val host = uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.") ?: return null
            val segments = uri.rawPath.orEmpty().split('/').filter { it.isNotBlank() }
            if (host == "youtu.be") {
                return segments.firstOrNull()?.takeIf { it.isNotBlank() }
            }
            if (host == "youtube.com" || host == "music.youtube.com") {
                val queryPairs = uri.rawQuery.orEmpty().split('&')
                for (pair in queryPairs) {
                    val eqIdx = pair.indexOf('=')
                    if (eqIdx > 0) {
                        val key = runCatching { URLDecoder.decode(pair.substring(0, eqIdx), "UTF-8") }.getOrNull()
                        if (key == "v") {
                            val value = runCatching { URLDecoder.decode(pair.substring(eqIdx + 1), "UTF-8") }.getOrNull()
                            if (!value.isNullOrBlank()) return value
                        }
                    }
                }
                if (segments.size >= 2 && segments[0] in setOf("shorts", "live", "embed", "v")) {
                    return segments[1].takeIf { it.isNotBlank() }
                }
            }
            return null
        }
    }
}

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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class MediaDownloadManager(
    private val context: Context,
    private val dao: AbirDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val pausedIds = ConcurrentHashMap.newKeySet<Long>()
    private val canceledIds = ConcurrentHashMap.newKeySet<Long>()

    private val apiClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(75, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val streamClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val partDir: File by lazy {
        File(context.filesDir, "downloads_part").apply { mkdirs() }
    }

    init {
        scope.launch {
            val list = dao.observeDownloads().firstOrNull().orEmpty()
            list.filter {
                (it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.QUEUED.name) &&
                    !activeJobs.containsKey(it.id)
            }.forEach { stale ->
                dao.updateDownloadStatus(stale.id, DownloadStatus.PAUSED.name, null, System.currentTimeMillis())
            }
        }
    }

    suspend fun fetchMediaInfo(
        rawUrl: String,
        serverBaseUrl: String = API_BASE_URL
    ): Result<InspectedMediaInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = normalizeHttpUrl(rawUrl)
                ?: error("Enter a valid http:// or https:// media URL.")
            val resolvedBase = normalizeServerBaseUrl(serverBaseUrl) ?: API_BASE_URL

            val payload = buildJsonObject {
                put("url", cleanUrl)
            }.toString().toRequestBody(JSON_MEDIA_TYPE)

            val request = Request.Builder()
                .url("$resolvedBase/api/info")
                .post(payload)
                .header("Accept", "application/json")
                .build()

            try {
                apiClient.newCall(request).execute().use { response ->
                    val bodyText = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val serverErr = extractServerError(bodyText)
                        error(serverErr ?: "Server returned HTTP ${response.code} from /api/info")
                    }
                    parseMediaInfoResponse(cleanUrl, bodyText).getOrThrow()
                }
            } catch (e: Throwable) {
                throw IllegalStateException(mapBackendFailureMessage(e, "/api/info", resolvedBase), e)
            }
        }
    }

    suspend fun startBackendDownload(
        info: InspectedMediaInfo,
        option: DownloadOption,
        serverBaseUrl: String = API_BASE_URL
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val resolvedBase = normalizeServerBaseUrl(serverBaseUrl) ?: API_BASE_URL
            val payload = buildJsonObject {
                put("url", info.originalUrl)
                put("format", option.formatId)
                put("formatId", option.formatId)
                put("quality", option.label)
                put("ext", option.ext)
            }.toString().toRequestBody(JSON_MEDIA_TYPE)

            val request = Request.Builder()
                .url("$resolvedBase/api/download")
                .post(payload)
                .build()

            val response = try {
                streamClient.newCall(request).execute()
            } catch (e: Throwable) {
                throw IllegalStateException(mapBackendFailureMessage(e, "/api/download", resolvedBase), e)
            }

            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                response.close()
                val serverErr = extractServerError(errBody)
                error(serverErr ?: "Server returned HTTP ${response.code} from /api/download")
            }

            val contentType = response.header("Content-Type")?.substringBefore(';')?.trim()?.lowercase().orEmpty()
            if (contentType.contains("application/json")) {
                val jsonText = response.body?.string().orEmpty()
                response.close()
                val resolvedUrl = parseDownloadLinkResponse(jsonText, resolvedBase).getOrThrow()
                return@runCatching enqueueDirectUrlDownload(
                    sourceUrl = info.originalUrl,
                    downloadUrl = resolvedUrl,
                    title = info.title,
                    author = info.author,
                    thumbnailUrl = info.thumbnailUrl,
                    option = option
                )
            }

            // Response is a direct binary media stream from POST /api/download
            val dispositionName = parseDispositionFilename(response.header("Content-Disposition"))
            val effectiveTitle = dispositionName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: info.title
            val resolvedMime = when {
                contentType.startsWith("video/") || contentType.startsWith("audio/") -> contentType
                else -> option.mimeType
            }

            val now = System.currentTimeMillis()
            val entity = DownloadItemEntity(
                sourceUrl = info.originalUrl,
                downloadUrl = "$resolvedBase/api/download",
                title = effectiveTitle.ifBlank { "Media Download" },
                author = info.author.ifBlank { "Media Archive" },
                thumbnailUrl = info.thumbnailUrl,
                mediaType = option.mediaType.name,
                qualityLabel = option.label,
                mimeType = resolvedMime,
                status = DownloadStatus.DOWNLOADING.name,
                downloadedBytes = 0L,
                totalBytes = option.sizeBytes,
                supportsResume = false,
                partFilePath = "",
                createdAt = now,
                updatedAt = now
            )
            val id = dao.insertDownload(entity)
            val partFile = File(partDir, "download_$id.part")
            dao.updateDownloadPartPath(id, partFile.absolutePath)

            val job = scope.launch {
                streamOpenResponseToFile(
                    id = id,
                    response = response,
                    partFile = partFile,
                    title = effectiveTitle,
                    mediaType = option.mediaType.name,
                    mimeType = resolvedMime,
                    fallbackTotalBytes = option.sizeBytes
                )
            }
            activeJobs[id] = job
            id
        }
    }

    private suspend fun enqueueDirectUrlDownload(
        sourceUrl: String,
        downloadUrl: String,
        title: String,
        author: String,
        thumbnailUrl: String?,
        option: DownloadOption
    ): Long {
        val now = System.currentTimeMillis()
        val entity = DownloadItemEntity(
            sourceUrl = sourceUrl,
            downloadUrl = downloadUrl,
            title = title.ifBlank { "Media Download" },
            author = author.ifBlank { "Media Archive" },
            thumbnailUrl = thumbnailUrl,
            mediaType = option.mediaType.name,
            qualityLabel = option.label,
            mimeType = option.mimeType,
            status = DownloadStatus.QUEUED.name,
            downloadedBytes = 0L,
            totalBytes = option.sizeBytes,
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
            dao.updateDownloadProgress(
                id,
                0L,
                item?.totalBytes ?: -1L,
                false,
                DownloadStatus.CANCELED.name,
                System.currentTimeMillis()
            )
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
            executeGetDownload(id)
        }
        activeJobs[id] = job
    }

    private suspend fun streamOpenResponseToFile(
        id: Long,
        response: Response,
        partFile: File,
        title: String,
        mediaType: String,
        mimeType: String,
        fallbackTotalBytes: Long
    ) {
        try {
            response.use { res ->
                val body = res.body ?: error("Empty response stream from server")
                val contentLength = body.contentLength()
                val totalBytes = if (contentLength > 0L) contentLength else fallbackTotalBytes
                var downloaded = 0L
                var lastDbUpdate = 0L
                val buffer = ByteArray(32 * 1024)
                partFile.parentFile?.mkdirs()

                body.byteStream().use { input ->
                    FileOutputStream(partFile, false).use { output ->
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
                                    supportsResume = false,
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
                    title = title,
                    mediaType = mediaType,
                    mimeType = mimeType
                )
                val finalSize = partFile.length().coerceAtLeast(downloaded)
                runCatching { partFile.delete() }
                dao.markDownloadCompleted(
                    id = id,
                    totalBytes = finalSize,
                    localUri = finalUri,
                    updatedAt = System.currentTimeMillis()
                )
            }
        } catch (_: CancellationException) {
            when {
                canceledIds.remove(id) ->
                    dao.updateDownloadStatus(id, DownloadStatus.CANCELED.name, null, System.currentTimeMillis())
                else ->
                    dao.updateDownloadStatus(id, DownloadStatus.PAUSED.name, null, System.currentTimeMillis())
            }
        } catch (t: Throwable) {
            if (!pausedIds.remove(id) && !canceledIds.remove(id)) {
                dao.updateDownloadStatus(
                    id = id,
                    status = DownloadStatus.FAILED.name,
                    errorMessage = mapBackendFailureMessage(t, "/api/download"),
                    updatedAt = System.currentTimeMillis()
                )
            }
        } finally {
            activeJobs.remove(id)
        }
    }

    private suspend fun executeGetDownload(id: Long) {
        try {
            val item = dao.getDownloadById(id) ?: return
            if (item.downloadUrl.endsWith("/api/download")) {
                dao.updateDownloadStatus(
                    id = id,
                    status = DownloadStatus.FAILED.name,
                    errorMessage = "Tap Fetch Media and start a fresh download from /api/download.",
                    updatedAt = System.currentTimeMillis()
                )
                return
            }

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

            fun buildGetRequest(offset: Long): Request {
                val rb = Request.Builder().url(item.downloadUrl)
                if (offset > 0L) rb.header("Range", "bytes=$offset-")
                return rb.build()
            }

            var response = streamClient.newCall(buildGetRequest(existingBytes)).execute()
            if (response.code == 416) {
                response.close()
                partFile.delete()
                existingBytes = 0L
                response = streamClient.newCall(buildGetRequest(0L)).execute()
            }

            response.use { res ->
                if (!res.isSuccessful && res.code != 206) {
                    error("HTTP ${res.code} while downloading")
                }

                val isPartial = res.code == 206
                val append = isPartial && existingBytes > 0L
                if (!append) existingBytes = 0L

                val acceptRangesHeader = res.header("Accept-Ranges")?.lowercase().orEmpty()
                val supportsResume = isPartial || acceptRangesHeader.contains("bytes")
                val body = res.body ?: error("Empty download body")
                val contentLength = body.contentLength()
                val totalBytes = when {
                    isPartial -> {
                        val cr = res.header("Content-Range")
                        cr?.substringAfterLast('/')?.toLongOrNull()
                            ?: if (contentLength > 0L) existingBytes + contentLength else item.totalBytes
                    }
                    contentLength > 0L -> contentLength
                    else -> item.totalBytes
                }

                var downloaded = existingBytes
                var lastDbUpdate = 0L
                val buffer = ByteArray(32 * 1024)

                body.byteStream().use { input ->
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
            }
        } catch (_: CancellationException) {
            when {
                canceledIds.remove(id) ->
                    dao.updateDownloadStatus(id, DownloadStatus.CANCELED.name, null, System.currentTimeMillis())
                else ->
                    dao.updateDownloadStatus(id, DownloadStatus.PAUSED.name, null, System.currentTimeMillis())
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
            mimeType.contains("mpeg") || mimeType.contains("mp3") -> "mp3"
            mimeType.contains("flac") -> "flac"
            mimeType.contains("wav") -> "wav"
            mimeType.contains("ogg") -> "ogg"
            mimeType.contains("webm") -> "webm"
            mediaType == DownloadMediaType.AUDIO.name -> "m4a"
            else -> MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)?.takeIf { it.isNotBlank() } ?: "mp4"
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

    private fun parseDispositionFilename(disposition: String?): String? {
        if (disposition.isNullOrBlank()) return null
        val match = Regex("filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?", RegexOption.IGNORE_CASE)
            .find(disposition)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    companion object {
        const val API_BASE_URL = "https://abir-media-server.onrender.com"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val jsonParser = Json { ignoreUnknownKeys = true }

        fun normalizeHttpUrl(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            val match = Regex("^(https?)://(.+)$", RegexOption.IGNORE_CASE).find(trimmed) ?: return null
            val scheme = match.groupValues[1].lowercase()
            return "$scheme://${match.groupValues[2]}"
        }

        fun normalizeServerBaseUrl(raw: String): String? {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isEmpty()) return null
            val withScheme = when {
                trimmed.startsWith("http://", ignoreCase = true) -> "http://${trimmed.substring(7)}"
                trimmed.startsWith("https://", ignoreCase = true) -> "https://${trimmed.substring(8)}"
                trimmed.contains("://") -> return null
                trimmed.startsWith("localhost", ignoreCase = true) ||
                    trimmed.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+(:\\d+)?(/.*)?$")) -> "http://$trimmed"
                else -> "https://$trimmed"
            }
            val parsed = runCatching { URI(withScheme) }.getOrNull() ?: return null
            val scheme = parsed.scheme?.lowercase() ?: return null
            val host = parsed.host?.takeIf { it.isNotBlank() } ?: return null
            val portPart = if (parsed.port != -1) ":${parsed.port}" else ""
            val pathPart = parsed.rawPath?.trimEnd('/').orEmpty()
            return "$scheme://$host$portPart$pathPart"
        }

        private fun JsonObject.str(key: String): String =
            (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

        private fun JsonObject.longVal(key: String): Long? =
            (this[key] as? JsonPrimitive)?.longOrNull

        fun extractServerError(rawBody: String): String? {
            val trimmed = rawBody.trim()
            if (trimmed.isEmpty()) return null
            return runCatching {
                val obj = jsonParser.parseToJsonElement(trimmed) as? JsonObject ?: return@runCatching null
                listOf("error", "message", "detail")
                    .firstNotNullOfOrNull { obj.str(it).takeIf { s -> s.isNotEmpty() } }
            }.getOrNull()
        }

        fun mapBackendFailureMessage(
            err: Throwable,
            endpoint: String,
            serverBaseUrl: String = API_BASE_URL
        ): String {
            return when (err) {
                is ConnectException, is UnknownHostException ->
                    "Backend server unreachable at $serverBaseUrl ($endpoint). Ensure your media server is running."
                is SocketTimeoutException ->
                    "Request to $serverBaseUrl$endpoint timed out. Check your server and try again."
                is IOException ->
                    "Network error connecting to $serverBaseUrl$endpoint: ${err.localizedMessage ?: "I/O error"}"
                else -> err.localizedMessage ?: "Failed to communicate with $serverBaseUrl$endpoint"
            }
        }

        fun parseMediaInfoResponse(requestedUrl: String, rawJson: String): Result<InspectedMediaInfo> = runCatching {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) error("Empty response from /api/info")
            val obj = jsonParser.parseToJsonElement(trimmed) as? JsonObject
                ?: error("Invalid JSON response from /api/info")

            extractServerError(trimmed)?.let { err -> error(err) }

            val title = listOf("title", "name")
                .firstNotNullOfOrNull { obj.str(it).takeIf { s -> s.isNotEmpty() } }
                ?: "Media Stream"
            val author = listOf("author", "uploader", "channel", "artist")
                .firstNotNullOfOrNull { obj.str(it).takeIf { s -> s.isNotEmpty() } }
                ?: runCatching { URI(requestedUrl).host }.getOrNull().orEmpty().ifEmpty { "Media Server" }
            val thumbnailUrl = listOf("thumbnail", "thumbnailUrl", "thumb", "artwork")
                .firstNotNullOfOrNull { obj.str(it).takeIf { s -> s.startsWith("http", ignoreCase = true) } }
            val durationLabel = listOf("durationLabel", "duration_string", "duration")
                .firstNotNullOfOrNull { obj.str(it).takeIf { s -> s.isNotEmpty() } }

            val rawFormats = (obj["formats"] as? JsonArray)
                ?: (obj["qualities"] as? JsonArray)
                ?: (obj["options"] as? JsonArray)
                ?: error("Server did not return any quality formats.")

            val parsedOptions = rawFormats.mapIndexedNotNull { idx, el ->
                val fmt = el as? JsonObject ?: return@mapIndexedNotNull null
                val formatId = listOf("formatId", "format_id", "id", "format")
                    .firstNotNullOfOrNull { fmt.str(it).takeIf { s -> s.isNotEmpty() } }
                    ?: "fmt_$idx"
                val label = listOf("label", "quality", "resolution", "name")
                    .firstNotNullOfOrNull { fmt.str(it).takeIf { s -> s.isNotEmpty() } }
                    ?: formatId
                val ext = listOf("ext", "container")
                    .firstNotNullOfOrNull { fmt.str(it).takeIf { s -> s.isNotEmpty() } }
                    ?.lowercase()
                    ?: if (label.contains("mp3", ignoreCase = true)) "mp3" else "mp4"
                val typeStr = listOf("mediaType", "media_type", "type")
                    .firstNotNullOfOrNull { fmt.str(it).takeIf { s -> s.isNotEmpty() } }
                    .orEmpty()
                val isAudio = typeStr.equals("audio", ignoreCase = true) ||
                    ext in setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus") ||
                    label.contains("audio", ignoreCase = true) ||
                    label.contains("mp3", ignoreCase = true)
                val mimeType = listOf("mimeType", "mime_type")
                    .firstNotNullOfOrNull { fmt.str(it).takeIf { s -> s.isNotEmpty() } }
                    ?: when (ext) {
                        "mp3" -> "audio/mpeg"
                        "m4a", "aac" -> "audio/mp4"
                        "flac" -> "audio/flac"
                        "wav" -> "audio/wav"
                        "ogg" -> "audio/ogg"
                        "webm" -> if (isAudio) "audio/webm" else "video/webm"
                        else -> if (isAudio) "audio/mp4" else "video/mp4"
                    }
                val directUrl = listOf("downloadUrl", "download_url", "url")
                    .firstNotNullOfOrNull { fmt.str(it).takeIf { s -> s.isNotEmpty() } }
                val sizeBytes = fmt.longVal("sizeBytes") ?: fmt.longVal("filesize") ?: fmt.longVal("size") ?: -1L

                DownloadOption(
                    id = "${formatId}_$idx",
                    label = label,
                    mediaType = if (isAudio) DownloadMediaType.AUDIO else DownloadMediaType.MP4,
                    formatId = formatId,
                    ext = ext,
                    mimeType = mimeType,
                    downloadUrl = directUrl,
                    sizeBytes = sizeBytes
                )
            }

            if (parsedOptions.isEmpty()) {
                error("No downloadable quality options available for this URL.")
            }

            InspectedMediaInfo(
                originalUrl = requestedUrl,
                title = title,
                author = author,
                thumbnailUrl = thumbnailUrl,
                durationLabel = durationLabel,
                options = parsedOptions
            )
        }

        fun parseDownloadLinkResponse(rawJson: String, baseUrl: String = API_BASE_URL): Result<String> = runCatching {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) error("Empty response from /api/download")
            val obj = jsonParser.parseToJsonElement(trimmed) as? JsonObject
                ?: error("Invalid JSON response from /api/download")
            extractServerError(trimmed)?.let { err -> error(err) }

            val rawLink = listOf("downloadUrl", "download_url", "url", "link")
                .firstNotNullOfOrNull { obj.str(it).takeIf { s -> s.isNotEmpty() } }
                ?: error("Server response did not include a download URL.")

            val resolved = if (rawLink.startsWith("/")) {
                "${baseUrl.trimEnd('/')}$rawLink"
            } else {
                rawLink
            }
            normalizeHttpUrl(resolved) ?: error("Invalid download URL returned by server.")
        }
    }
}

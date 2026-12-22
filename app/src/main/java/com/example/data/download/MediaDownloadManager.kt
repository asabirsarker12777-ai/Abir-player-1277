package com.example.data.download

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.muxer.BufferInfo as Media3BufferInfo
import androidx.media3.muxer.Mp4Muxer
import com.example.data.local.AbirDao
import com.example.data.local.DownloadItemEntity
import com.example.data.mediastore.clearAudioArtworkMissingCaches
import com.example.model.DownloadMediaType
import com.example.model.DownloadOption
import com.example.model.DownloadStatus
import com.example.model.InspectedMediaInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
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
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

import kotlin.coroutines.resume

class MediaDownloadManager(
    private val context: Context,
    private val dao: AbirDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val pausedIds = ConcurrentHashMap.newKeySet<Long>()
    private val canceledIds = ConcurrentHashMap.newKeySet<Long>()

    private val _completedAudioEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val completedAudioEvents: SharedFlow<Unit> = _completedAudioEvents.asSharedFlow()

    private val _downloadSpeeds = MutableStateFlow<Map<Long, Long>>(emptyMap())
    val downloadSpeeds: StateFlow<Map<Long, Long>> = _downloadSpeeds.asStateFlow()

    private fun clearDownloadSpeed(id: Long) {
        if (_downloadSpeeds.value.containsKey(id)) {
            _downloadSpeeds.update { current -> current - id }
        }
    }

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

    private val audioArtDir: File by lazy {
        File(context.filesDir, "audio_art").apply { mkdirs() }
    }

    init {
        scope.launch {
            val list = dao.observeDownloads().firstOrNull().orEmpty()
            list.filter {
                (it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.QUEUED.name) &&
                    !activeJobs.containsKey(it.id)
            }.forEach { stale ->
                when {
                    stale.userPaused -> {
                        dao.updateDownloadStatusWithUserPaused(
                            id = stale.id,
                            status = DownloadStatus.PAUSED.name,
                            errorMessage = null,
                            userPaused = true,
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                    stale.downloadUrl.endsWith("/api/download") -> {
                        dao.updateDownloadStatus(
                            id = stale.id,
                            status = DownloadStatus.FAILED.name,
                            errorMessage = "Tap Fetch Media and start a fresh download from /api/download.",
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                    else -> {
                        resumeInterruptedDownload(stale.id)
                    }
                }
            }
            backfillMissingAudioArtwork()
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
    ): Result<Long> = scope.async {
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
            DownloadForegroundService.start(context)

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
    }.await()

    suspend fun startDirectDownload(
        info: InspectedMediaInfo,
        option: DownloadOption
    ): Result<Long> = scope.async {
        runCatching {
            val videoUrl = normalizeHttpUrl(option.downloadUrl.orEmpty())
                ?: error("No valid direct download URL is available for this format.")
            val audioUrl = option.audioUrl
                ?.takeIf { it.isNotBlank() }
                ?.let { rawAudio ->
                    normalizeHttpUrl(rawAudio)
                        ?: error("Invalid audio stream URL for this format.")
                }

            if (audioUrl == null) {
                enqueueDirectUrlDownload(
                    sourceUrl = info.originalUrl,
                    downloadUrl = videoUrl,
                    title = info.title,
                    author = info.author,
                    thumbnailUrl = info.thumbnailUrl,
                    option = option
                )
            } else {
                enqueueDualStreamDownload(
                    sourceUrl = info.originalUrl,
                    videoUrl = videoUrl,
                    audioUrl = audioUrl,
                    title = info.title,
                    author = info.author,
                    thumbnailUrl = info.thumbnailUrl,
                    option = option
                )
            }
        }
    }.await()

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

    private suspend fun enqueueDualStreamDownload(
        sourceUrl: String,
        videoUrl: String,
        audioUrl: String,
        title: String,
        author: String,
        thumbnailUrl: String?,
        option: DownloadOption
    ): Long {
        val now = System.currentTimeMillis()
        val entity = DownloadItemEntity(
            sourceUrl = sourceUrl,
            downloadUrl = encodeDualStreamUrls(videoUrl, audioUrl),
            title = title.ifBlank { "Media Download" },
            author = author.ifBlank { "Media Archive" },
            thumbnailUrl = thumbnailUrl,
            mediaType = DownloadMediaType.MP4.name,
            qualityLabel = option.label,
            mimeType = "video/mp4",
            status = DownloadStatus.QUEUED.name,
            downloadedBytes = 0L,
            totalBytes = option.sizeBytes,
            supportsResume = true,
            partFilePath = "",
            createdAt = now,
            updatedAt = now
        )
        val id = dao.insertDownload(entity)
        val videoPartFile = File(partDir, "download_${id}_v.part")
        dao.updateDownloadPartPath(id, videoPartFile.absolutePath)
        launchDownloadJob(id)
        return id
    }

    fun resumeDownload(id: Long) {
        if (activeJobs.containsKey(id)) return
        pausedIds.remove(id)
        canceledIds.remove(id)
        launchDownloadJob(id, markResuming = true)
    }

    private fun resumeInterruptedDownload(id: Long) {
        if (activeJobs.containsKey(id)) return
        pausedIds.remove(id)
        canceledIds.remove(id)
        launchDownloadJob(id, markResuming = false)
    }

    fun pauseDownload(id: Long) {
        pausedIds.add(id)
        activeJobs.remove(id)?.cancel()
        scope.launch {
            dao.updateDownloadStatusWithUserPaused(
                id = id,
                status = DownloadStatus.PAUSED.name,
                errorMessage = null,
                userPaused = true,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    fun cancelDownload(id: Long) {
        canceledIds.add(id)
        pausedIds.remove(id)
        activeJobs.remove(id)?.cancel()
        scope.launch {
            val item = dao.getDownloadById(id)
            deletePartFilesForDownload(id, item?.partFilePath)
            val now = System.currentTimeMillis()
            dao.updateDownloadProgress(
                id,
                0L,
                item?.totalBytes ?: -1L,
                false,
                DownloadStatus.CANCELED.name,
                now
            )
            dao.updateDownloadStatusWithUserPaused(
                id = id,
                status = DownloadStatus.CANCELED.name,
                errorMessage = null,
                userPaused = false,
                updatedAt = now
            )
        }
    }

    fun deleteDownload(id: Long) {
        canceledIds.add(id)
        activeJobs.remove(id)?.cancel()
        scope.launch {
            val item = dao.getDownloadById(id)
            deletePartFilesForDownload(id, item?.partFilePath)
            dao.deleteDownload(id)
        }
    }

    private fun deletePartFilesForDownload(id: Long, primaryPath: String?) {
        if (!primaryPath.isNullOrBlank()) {
            runCatching { File(primaryPath).delete() }
        }
        runCatching { File(partDir, "download_$id.part").delete() }
        runCatching { File(partDir, "download_${id}_v.part").delete() }
        runCatching { File(partDir, "download_${id}_a.part").delete() }
        runCatching { File(partDir, "download_${id}_muxed.mp4").delete() }
    }

    fun clearFinishedHistory() {
        scope.launch {
            dao.clearFinishedDownloads()
        }
    }

    private fun launchDownloadJob(id: Long, markResuming: Boolean = false) {
        DownloadForegroundService.start(context)
        val job = scope.launch {
            if (markResuming) {
                dao.updateDownloadStatusWithUserPaused(
                    id = id,
                    status = DownloadStatus.QUEUED.name,
                    errorMessage = null,
                    userPaused = false,
                    updatedAt = System.currentTimeMillis()
                )
            }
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

                if (mediaType == DownloadMediaType.AUDIO.name) {
                    val item = dao.getDownloadById(id)
                    processCompletedAudioBeforeExport(
                        id = id,
                        title = item?.title ?: title,
                        author = item?.author.orEmpty(),
                        thumbnailUrl = item?.thumbnailUrl,
                        existingLocalArtworkPath = item?.localArtworkPath,
                        partFile = partFile,
                        mimeType = mimeType
                    )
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
                if (mediaType == DownloadMediaType.AUDIO.name) {
                    clearAudioArtworkMissingCaches()
                    _completedAudioEvents.tryEmit(Unit)
                }
            }
        } catch (_: CancellationException) {
            when {
                canceledIds.remove(id) ->
                    dao.updateDownloadStatusWithUserPaused(
                        id = id,
                        status = DownloadStatus.CANCELED.name,
                        errorMessage = null,
                        userPaused = false,
                        updatedAt = System.currentTimeMillis()
                    )
                else -> {
                    pausedIds.remove(id)
                    dao.updateDownloadStatusWithUserPaused(
                        id = id,
                        status = DownloadStatus.PAUSED.name,
                        errorMessage = null,
                        userPaused = true,
                        updatedAt = System.currentTimeMillis()
                    )
                }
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
            pausedIds.remove(id)
            canceledIds.remove(id)
        }
    }

    private sealed interface ChunkDownloadOutcome {
        data class Completed(val totalBytes: Long, val supportsResume: Boolean) : ChunkDownloadOutcome
        data object Interrupted : ChunkDownloadOutcome
    }

    private class StreamUrlExpiredException(val httpCode: Int) :
        IOException("HTTP $httpCode: Stream link expired.")

    private suspend fun executeGetDownload(id: Long) {
        try {
            val item = dao.getDownloadById(id) ?: return
            val dualStreams = parseDualStreamUrls(item.downloadUrl)
            if (dualStreams != null) {
                executeDualStreamDownload(
                    id = id,
                    item = item,
                    initialVideoUrl = dualStreams.first,
                    initialAudioUrl = dualStreams.second
                )
                return
            }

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

            val existingBytes = if (partFile.exists()) partFile.length() else 0L
            dao.updateDownloadProgress(
                id = id,
                downloadedBytes = existingBytes,
                totalBytes = item.totalBytes,
                supportsResume = item.supportsResume,
                status = DownloadStatus.DOWNLOADING.name,
                updatedAt = System.currentTimeMillis()
            )

            var currentUrl = item.downloadUrl
            var didRefreshYoutubeUrl = false
            var outcome: ChunkDownloadOutcome
            while (true) {
                try {
                    outcome = downloadStreamInChunks(
                        id = id,
                        url = currentUrl,
                        partFile = partFile
                    ) { downloaded, knownTotal, supportsResume ->
                        val resolvedTotal = if (knownTotal > 0L) knownTotal else item.totalBytes
                        dao.updateDownloadProgress(
                            id = id,
                            downloadedBytes = downloaded,
                            totalBytes = resolvedTotal,
                            supportsResume = supportsResume,
                            status = DownloadStatus.DOWNLOADING.name,
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                    break
                } catch (expired: StreamUrlExpiredException) {
                    if (!didRefreshYoutubeUrl && YoutubeExtractor.isYoutubeUrl(item.sourceUrl)) {
                        didRefreshYoutubeUrl = true
                        val refreshedOption = refreshYoutubeOptionForItem(item, requireDualStream = false)
                        val freshUrl = normalizeHttpUrl(refreshedOption.downloadUrl.orEmpty())
                            ?: throw expired
                        currentUrl = freshUrl
                        dao.updateDownloadUrl(id, freshUrl, System.currentTimeMillis())
                    } else {
                        throw expired
                    }
                }
            }

            if (outcome !is ChunkDownloadOutcome.Completed ||
                !currentCoroutineContext().isActive ||
                pausedIds.contains(id) ||
                canceledIds.contains(id)
            ) {
                return
            }

            if (item.mediaType == DownloadMediaType.AUDIO.name) {
                processCompletedAudioBeforeExport(
                    id = id,
                    title = item.title,
                    author = item.author,
                    thumbnailUrl = item.thumbnailUrl,
                    existingLocalArtworkPath = item.localArtworkPath,
                    partFile = partFile,
                    mimeType = item.mimeType
                )
            }

            val finalUri = exportCompletedFile(
                partFile = partFile,
                title = item.title,
                mediaType = item.mediaType,
                mimeType = item.mimeType
            )
            val finalSize = partFile.length().coerceAtLeast(outcome.totalBytes)
            runCatching { partFile.delete() }
            dao.markDownloadCompleted(
                id = id,
                totalBytes = finalSize,
                localUri = finalUri,
                updatedAt = System.currentTimeMillis()
            )
            if (item.mediaType == DownloadMediaType.AUDIO.name) {
                clearAudioArtworkMissingCaches()
                _completedAudioEvents.tryEmit(Unit)
            }
        } catch (_: CancellationException) {
            when {
                canceledIds.remove(id) ->
                    dao.updateDownloadStatusWithUserPaused(
                        id = id,
                        status = DownloadStatus.CANCELED.name,
                        errorMessage = null,
                        userPaused = false,
                        updatedAt = System.currentTimeMillis()
                    )
                else -> {
                    pausedIds.remove(id)
                    dao.updateDownloadStatusWithUserPaused(
                        id = id,
                        status = DownloadStatus.PAUSED.name,
                        errorMessage = null,
                        userPaused = true,
                        updatedAt = System.currentTimeMillis()
                    )
                }
            }
        } catch (t: Throwable) {
            if (!pausedIds.remove(id) && !canceledIds.remove(id)) {
                dao.updateDownloadStatus(
                    id = id,
                    status = DownloadStatus.FAILED.name,
                    errorMessage = readableDownloadError(t),
                    updatedAt = System.currentTimeMillis()
                )
            }
        } finally {
            activeJobs.remove(id)
            pausedIds.remove(id)
            canceledIds.remove(id)
            clearDownloadSpeed(id)
        }
    }

    private suspend fun executeDualStreamDownload(
        id: Long,
        item: DownloadItemEntity,
        initialVideoUrl: String,
        initialAudioUrl: String
    ) {
        partDir.mkdirs()
        val videoPart = File(partDir, "download_${id}_v.part")
        val audioPart = File(partDir, "download_${id}_a.part")
        val muxedPart = File(partDir, "download_${id}_muxed.mp4")

        var videoDownloaded = if (videoPart.exists()) videoPart.length() else 0L
        var audioDownloaded = if (audioPart.exists()) audioPart.length() else 0L
        var videoTotal = -1L
        var audioTotal = -1L

        suspend fun publishCombinedProgress(supportsResume: Boolean) {
            val combinedDownloaded = videoDownloaded + audioDownloaded
            val combinedTotal = if (videoTotal > 0L && audioTotal > 0L) {
                videoTotal + audioTotal
            } else {
                item.totalBytes
            }
            dao.updateDownloadProgress(
                id = id,
                downloadedBytes = combinedDownloaded,
                totalBytes = combinedTotal,
                supportsResume = supportsResume,
                status = DownloadStatus.DOWNLOADING.name,
                updatedAt = System.currentTimeMillis()
            )
        }

        publishCombinedProgress(supportsResume = true)

        var currentVideoUrl = initialVideoUrl
        var currentAudioUrl = initialAudioUrl
        var didRefreshYoutubeUrl = false

        while (true) {
            try {
                // Download audio stream first (typically smaller), then video stream, both in ~9 MB chunks
                val audioOutcome = downloadStreamInChunks(
                    id = id,
                    url = currentAudioUrl,
                    partFile = audioPart
                ) { downloaded, knownTotal, supportsResume ->
                    audioDownloaded = downloaded
                    if (knownTotal > 0L) audioTotal = knownTotal
                    publishCombinedProgress(supportsResume)
                }
                if (audioOutcome !is ChunkDownloadOutcome.Completed ||
                    !currentCoroutineContext().isActive ||
                    pausedIds.contains(id) ||
                    canceledIds.contains(id)
                ) {
                    return
                }
                audioDownloaded = audioPart.length().coerceAtLeast(audioOutcome.totalBytes)
                audioTotal = audioOutcome.totalBytes.coerceAtLeast(audioDownloaded)

                val videoOutcome = downloadStreamInChunks(
                    id = id,
                    url = currentVideoUrl,
                    partFile = videoPart
                ) { downloaded, knownTotal, supportsResume ->
                    videoDownloaded = downloaded
                    if (knownTotal > 0L) videoTotal = knownTotal
                    publishCombinedProgress(supportsResume)
                }
                if (videoOutcome !is ChunkDownloadOutcome.Completed ||
                    !currentCoroutineContext().isActive ||
                    pausedIds.contains(id) ||
                    canceledIds.contains(id)
                ) {
                    return
                }
                videoDownloaded = videoPart.length().coerceAtLeast(videoOutcome.totalBytes)
                videoTotal = videoOutcome.totalBytes.coerceAtLeast(videoDownloaded)
                break
            } catch (expired: StreamUrlExpiredException) {
                if (!didRefreshYoutubeUrl && YoutubeExtractor.isYoutubeUrl(item.sourceUrl)) {
                    didRefreshYoutubeUrl = true
                    val refreshedOption = refreshYoutubeOptionForItem(item, requireDualStream = true)
                    val freshVideoUrl = normalizeHttpUrl(refreshedOption.downloadUrl.orEmpty())
                        ?: throw expired
                    val freshAudioUrl = normalizeHttpUrl(refreshedOption.audioUrl.orEmpty())
                        ?: throw expired
                    currentVideoUrl = freshVideoUrl
                    currentAudioUrl = freshAudioUrl
                    dao.updateDownloadUrl(
                        id = id,
                        downloadUrl = encodeDualStreamUrls(freshVideoUrl, freshAudioUrl),
                        updatedAt = System.currentTimeMillis()
                    )
                } else {
                    throw expired
                }
            }
        }

        publishCombinedProgress(supportsResume = true)

        val muxed = muxVideoAndAudioToMp4(
            id = id,
            videoFile = videoPart,
            audioFile = audioPart,
            outputFile = muxedPart
        )
        if (!muxed || !currentCoroutineContext().isActive || pausedIds.contains(id) || canceledIds.contains(id)) {
            runCatching { muxedPart.delete() }
            return
        }

        val finalUri = exportCompletedFile(
            partFile = muxedPart,
            title = item.title,
            mediaType = DownloadMediaType.MP4.name,
            mimeType = "video/mp4"
        )
        val finalSize = muxedPart.length().coerceAtLeast(videoDownloaded + audioDownloaded)
        runCatching { videoPart.delete() }
        runCatching { audioPart.delete() }
        runCatching { muxedPart.delete() }

        dao.markDownloadCompleted(
            id = id,
            totalBytes = finalSize,
            localUri = finalUri,
            updatedAt = System.currentTimeMillis()
        )
    }

    private suspend fun refreshYoutubeOptionForItem(
        item: DownloadItemEntity,
        requireDualStream: Boolean
    ): DownloadOption {
        val info = YoutubeExtractor.fetchInfo(item.sourceUrl).getOrThrow()
        val matched = selectMatchingRefreshOption(
            options = info.options,
            qualityLabel = item.qualityLabel,
            mediaType = item.mediaType,
            mimeType = item.mimeType,
            requireDualStream = requireDualStream
        ) ?: error("Could not find matching YouTube stream (${item.qualityLabel}) to resume.")

        val requestedLang = item.qualityLabel.substringAfter("•", "").trim()
        val chosenTrack = if (requestedLang.isNotEmpty()) {
            info.audioTracks.firstOrNull {
                it.language.equals(requestedLang, ignoreCase = true)
            }
        } else null

        return YoutubeExtractor.applySelectedAudioTrack(matched, chosenTrack)
    }

    private suspend fun downloadStreamInChunks(
        id: Long,
        url: String,
        partFile: File,
        onProgress: suspend (downloadedForThisFile: Long, totalForThisFile: Long, supportsResume: Boolean) -> Unit
    ): ChunkDownloadOutcome {
        partFile.parentFile?.mkdirs()
        var downloaded = if (partFile.exists()) partFile.length() else 0L
        var knownTotalBytes = -1L
        var supportsResume = false
        var lastDbUpdate = 0L
        val buffer = ByteArray(32 * 1024)

        while (currentCoroutineContext().isActive) {
            if (pausedIds.contains(id) || canceledIds.contains(id)) {
                return ChunkDownloadOutcome.Interrupted
            }

            val rangeEnd = downloaded + CHUNK_SIZE_BYTES - 1L
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", STREAM_USER_AGENT)
                .header("Range", "bytes=$downloaded-$rangeEnd")
                .build()

            streamClient.newCall(request).execute().use { res ->
                if (res.code == 416) {
                    val remoteTotal = parseTotalFromContentRange(res.header("Content-Range"))
                        ?: probeRemoteContentLength(url)
                    if (remoteTotal != null && remoteTotal > 0L && downloaded == remoteTotal) {
                        onProgress(downloaded, remoteTotal, true)
                        return ChunkDownloadOutcome.Completed(remoteTotal, true)
                    }
                    if (downloaded > 0L) {
                        runCatching { partFile.delete() }
                        downloaded = 0L
                        return@use
                    }
                    error("HTTP 416: Requested media byte range is not available.")
                }

                if (res.code == 403 || res.code == 410) {
                    throw StreamUrlExpiredException(res.code)
                }

                if (!res.isSuccessful && res.code != 206) {
                    error(readableHttpError(res.code))
                }

                val isPartial = res.code == 206
                val acceptRangesHeader = res.header("Accept-Ranges")?.lowercase().orEmpty()
                if (isPartial || acceptRangesHeader.contains("bytes")) {
                    supportsResume = true
                }

                val body = res.body ?: error("Empty download body received from server.")
                val contentLength = body.contentLength()
                if (isPartial) {
                    val crTotal = parseTotalFromContentRange(res.header("Content-Range"))
                    if (crTotal != null && crTotal > 0L) {
                        knownTotalBytes = crTotal
                    }
                } else if (contentLength > 0L) {
                    knownTotalBytes = contentLength
                }

                val append = isPartial && downloaded > 0L
                if (!append && downloaded > 0L) {
                    downloaded = 0L
                }

                var bytesReadThisChunk = 0L
                var lastSpeedBytes = downloaded
                var lastSpeedTimestamp = System.currentTimeMillis()
                body.byteStream().use { input ->
                    FileOutputStream(partFile, append).use { output ->
                        while (currentCoroutineContext().isActive) {
                            if (pausedIds.contains(id) || canceledIds.contains(id)) {
                                break
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            bytesReadThisChunk += read
                            val now = System.currentTimeMillis()
                            if (now - lastDbUpdate >= 350L) {
                                val elapsedMs = (now - lastSpeedTimestamp).coerceAtLeast(1L)
                                val deltaBytes = (downloaded - lastSpeedBytes).coerceAtLeast(0L)
                                val bps = (deltaBytes * 1000L) / elapsedMs
                                lastSpeedBytes = downloaded
                                lastSpeedTimestamp = now
                                _downloadSpeeds.update { it + (id to bps) }
                                lastDbUpdate = now
                                onProgress(downloaded, knownTotalBytes, supportsResume)
                            }
                        }
                        output.flush()
                    }
                }

                if (!currentCoroutineContext().isActive || pausedIds.contains(id) || canceledIds.contains(id)) {
                    return ChunkDownloadOutcome.Interrupted
                }

                if (!isPartial) {
                    val finalTotal = if (knownTotalBytes > 0L) knownTotalBytes else downloaded
                    onProgress(downloaded, finalTotal, supportsResume)
                    return ChunkDownloadOutcome.Completed(finalTotal, supportsResume)
                }

                if (knownTotalBytes > 0L && downloaded >= knownTotalBytes) {
                    onProgress(downloaded, knownTotalBytes, supportsResume)
                    return ChunkDownloadOutcome.Completed(knownTotalBytes, supportsResume)
                }

                if (bytesReadThisChunk == 0L || (knownTotalBytes <= 0L && bytesReadThisChunk < CHUNK_SIZE_BYTES)) {
                    val finalTotal = if (knownTotalBytes > 0L) knownTotalBytes else downloaded
                    onProgress(downloaded, finalTotal, supportsResume)
                    return ChunkDownloadOutcome.Completed(finalTotal, supportsResume)
                }
            }
        }
        return ChunkDownloadOutcome.Interrupted
    }

    private fun probeRemoteContentLength(url: String): Long? {
        val probeReq = Request.Builder()
            .url(url)
            .header("User-Agent", STREAM_USER_AGENT)
            .header("Range", "bytes=0-0")
            .build()
        return runCatching {
            streamClient.newCall(probeReq).execute().use { res ->
                parseTotalFromContentRange(res.header("Content-Range"))
                    ?: res.header("Content-Length")?.toLongOrNull()?.takeIf { it > 1L }
            }
        }.getOrNull()
    }

    private suspend fun muxVideoAndAudioToMp4(
        id: Long,
        videoFile: File,
        audioFile: File,
        outputFile: File
    ): Boolean {
        if (!videoFile.exists() || videoFile.length() <= 0L) {
            error("Downloaded video stream part file is missing or empty.")
        }
        if (!audioFile.exists() || audioFile.length() <= 0L) {
            error("Downloaded audio stream part file is missing or empty.")
        }

        outputFile.parentFile?.mkdirs()
        if (outputFile.exists()) {
            runCatching { outputFile.delete() }
        }

        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)

            val videoTrackIdx = findTrackIndex(videoExtractor, "video/")
                ?: error("Could not locate a video track in the downloaded stream.")
            val audioTrackIdx = findTrackIndex(audioExtractor, "audio/")
                ?: error("Could not locate an audio track in the downloaded stream.")

            videoExtractor.selectTrack(videoTrackIdx)
            audioExtractor.selectTrack(audioTrackIdx)

            val videoFormat = videoExtractor.getTrackFormat(videoTrackIdx)
            val audioFormat = audioExtractor.getTrackFormat(audioTrackIdx)
            val videoMime = videoFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            val audioMime = audioFormat.getString(MediaFormat.KEY_MIME).orEmpty()

            if (requiresMedia3Mp4Muxer(videoMime, audioMime)) {
                runCatching { videoExtractor.release() }
                runCatching { audioExtractor.release() }
                return muxWithMedia3Mp4Muxer(
                    id = id,
                    videoFile = videoFile,
                    audioFile = audioFile,
                    outputFile = outputFile,
                    videoMime = videoMime,
                    audioMime = audioMime
                )
            }

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var fallbackToMedia3 = false
            val muxVideoTrack = try {
                muxer.addTrack(videoFormat)
            } catch (_: Throwable) {
                fallbackToMedia3 = true
                -1
            }
            val muxAudioTrack = if (!fallbackToMedia3) {
                try {
                    muxer.addTrack(audioFormat)
                } catch (_: Throwable) {
                    fallbackToMedia3 = true
                    -1
                }
            } else {
                -1
            }

            if (fallbackToMedia3) {
                runCatching { muxer.release() }
                muxer = null
                runCatching { outputFile.delete() }
                runCatching { videoExtractor.release() }
                runCatching { audioExtractor.release() }
                return muxWithMedia3Mp4Muxer(
                    id = id,
                    videoFile = videoFile,
                    audioFile = audioFile,
                    outputFile = outputFile,
                    videoMime = videoMime,
                    audioMime = audioMime
                )
            }

            muxer.start()
            muxerStarted = true

            val videoMax = if (videoFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                videoFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
            } else 0
            val audioMax = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
            } else 0
            val bufferSize = maxOf(videoMax, audioMax, 2 * 1024 * 1024).coerceAtMost(8 * 1024 * 1024)
            val buffer = ByteBuffer.allocate(bufferSize)
            val bufferInfo = MediaCodec.BufferInfo()

            var videoDone = false
            var audioDone = false
            var lastVideoPts = 0L
            var lastAudioPts = 0L
            var sampleCount = 0

            while (!videoDone || !audioDone) {
                if (sampleCount++ % 256 == 0) {
                    if (!currentCoroutineContext().isActive || pausedIds.contains(id) || canceledIds.contains(id)) {
                        return false
                    }
                }

                val pickVideo = !videoDone && (audioDone || videoExtractor.sampleTime <= audioExtractor.sampleTime)
                if (pickVideo) {
                    buffer.clear()
                    val sampleSize = videoExtractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) {
                        videoDone = true
                    } else {
                        val rawPts = videoExtractor.sampleTime
                        val pts = if (rawPts >= 0L) rawPts else lastVideoPts
                        lastVideoPts = maxOf(lastVideoPts, pts)
                        bufferInfo.set(0, sampleSize, pts, mapExtractorFlags(videoExtractor.sampleFlags))
                        muxer.writeSampleData(muxVideoTrack, buffer, bufferInfo)
                        if (!videoExtractor.advance()) {
                            videoDone = true
                        }
                    }
                } else if (!audioDone) {
                    buffer.clear()
                    val sampleSize = audioExtractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) {
                        audioDone = true
                    } else {
                        val rawPts = audioExtractor.sampleTime
                        val pts = if (rawPts >= 0L) rawPts else lastAudioPts
                        lastAudioPts = maxOf(lastAudioPts, pts)
                        bufferInfo.set(0, sampleSize, pts, mapExtractorFlags(audioExtractor.sampleFlags))
                        muxer.writeSampleData(muxAudioTrack, buffer, bufferInfo)
                        if (!audioExtractor.advance()) {
                            audioDone = true
                        }
                    }
                }
            }
            return true
        } finally {
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            runCatching { videoExtractor.release() }
            runCatching { audioExtractor.release() }
        }
    }

    private fun requiresMedia3Mp4Muxer(videoMime: String, audioMime: String): Boolean {
        val v = videoMime.lowercase()
        val a = audioMime.lowercase()
        return v.contains("av01") ||
            v.contains("vp9") ||
            v.contains("vp09") ||
            a.contains("opus") ||
            a.contains("vorbis")
    }

    @OptIn(UnstableApi::class)
    private suspend fun muxWithMedia3Mp4Muxer(
        id: Long,
        videoFile: File,
        audioFile: File,
        outputFile: File,
        videoMime: String,
        audioMime: String
    ): Boolean {
        if (outputFile.exists()) {
            runCatching { outputFile.delete() }
        }
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var fos: FileOutputStream? = null
        var mp4Muxer: Mp4Muxer? = null

        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)

            val videoTrackIdx = findTrackIndex(videoExtractor, "video/")
                ?: error("Could not locate a video track in the downloaded stream.")
            val audioTrackIdx = findTrackIndex(audioExtractor, "audio/")
                ?: error("Could not locate an audio track in the downloaded stream.")

            videoExtractor.selectTrack(videoTrackIdx)
            audioExtractor.selectTrack(audioTrackIdx)

            val videoFormat = videoExtractor.getTrackFormat(videoTrackIdx)
            val audioFormat = audioExtractor.getTrackFormat(audioTrackIdx)
            val m3VideoFormat = MediaFormatUtil.createFormatFromMediaFormat(videoFormat)
            val m3AudioFormat = MediaFormatUtil.createFormatFromMediaFormat(audioFormat)

            fos = FileOutputStream(outputFile)
            mp4Muxer = Mp4Muxer.Builder(fos)
                .setSampleCopyingEnabled(true)
                .build()

            val muxVideoTrack = try {
                mp4Muxer.addTrack(m3VideoFormat)
            } catch (t: Throwable) {
                throw IllegalStateException(
                    "Video codec ($videoMime) is not compatible with MP4 merging. Try another MP4 quality.",
                    t
                )
            }
            val muxAudioTrack = try {
                mp4Muxer.addTrack(m3AudioFormat)
            } catch (t: Throwable) {
                throw IllegalStateException(
                    "Audio codec ($audioMime) is not compatible with MP4 merging. Try another MP4 quality.",
                    t
                )
            }

            val videoMax = if (videoFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                videoFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
            } else 0
            val audioMax = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
            } else 0
            val bufferSize = maxOf(videoMax, audioMax, 2 * 1024 * 1024).coerceAtMost(8 * 1024 * 1024)
            val buffer = ByteBuffer.allocate(bufferSize)

            var videoDone = false
            var audioDone = false
            var lastVideoPts = 0L
            var lastAudioPts = 0L
            var sampleCount = 0

            while (!videoDone || !audioDone) {
                if (sampleCount++ % 256 == 0) {
                    if (!currentCoroutineContext().isActive || pausedIds.contains(id) || canceledIds.contains(id)) {
                        return false
                    }
                }

                val pickVideo = !videoDone && (audioDone || videoExtractor.sampleTime <= audioExtractor.sampleTime)
                if (pickVideo) {
                    buffer.clear()
                    val sampleSize = videoExtractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) {
                        videoDone = true
                    } else {
                        val rawPts = videoExtractor.sampleTime
                        val pts = if (rawPts >= 0L) rawPts else lastVideoPts
                        lastVideoPts = maxOf(lastVideoPts, pts)
                        buffer.position(0)
                        buffer.limit(sampleSize)
                        val flags = if ((videoExtractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                            C.BUFFER_FLAG_KEY_FRAME
                        } else {
                            0
                        }
                        mp4Muxer.writeSampleData(muxVideoTrack, buffer, Media3BufferInfo(pts, sampleSize, flags))
                        if (!videoExtractor.advance()) {
                            videoDone = true
                        }
                    }
                } else if (!audioDone) {
                    buffer.clear()
                    val sampleSize = audioExtractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) {
                        audioDone = true
                    } else {
                        val rawPts = audioExtractor.sampleTime
                        val pts = if (rawPts >= 0L) rawPts else lastAudioPts
                        lastAudioPts = maxOf(lastAudioPts, pts)
                        buffer.position(0)
                        buffer.limit(sampleSize)
                        val flags = if ((audioExtractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                            C.BUFFER_FLAG_KEY_FRAME
                        } else {
                            0
                        }
                        mp4Muxer.writeSampleData(muxAudioTrack, buffer, Media3BufferInfo(pts, sampleSize, flags))
                        if (!audioExtractor.advance()) {
                            audioDone = true
                        }
                    }
                }
            }
            return true
        } finally {
            runCatching { mp4Muxer?.close() }
            runCatching { fos?.close() }
            runCatching { videoExtractor.release() }
            runCatching { audioExtractor.release() }
        }
    }

    private fun findTrackIndex(extractor: MediaExtractor, mimePrefix: String): Int? {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith(mimePrefix, ignoreCase = true)) {
                return i
            }
        }
        return null
    }

    private fun mapExtractorFlags(sampleFlags: Int): Int {
        var codecFlags = 0
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
            codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
        }
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0) {
            codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
        }
        return codecFlags
    }

    private fun readableHttpError(code: Int): String = when (code) {
        403 -> "HTTP 403: Stream URL expired or access denied. Fetch media info again."
        404 -> "HTTP 404: Media stream was not found."
        410 -> "HTTP 410: Stream link expired. Fetch media info again."
        429 -> "HTTP 429: Too many requests from server. Please wait and retry."
        else -> "HTTP $code while downloading media stream."
    }

    private fun readableDownloadError(t: Throwable): String = when (t) {
        is StreamUrlExpiredException -> readableHttpError(t.httpCode)
        is UnknownHostException, is ConnectException ->
            "Network unreachable while downloading. Check your internet connection."
        is SocketTimeoutException ->
            "Download timed out while waiting for the server."
        is IOException ->
            t.localizedMessage?.takeIf { it.isNotBlank() }?.let { "Network error: $it" }
                ?: "Network connection interrupted during download."
        else ->
            t.localizedMessage?.takeIf { it.isNotBlank() } ?: "Download failed."
    }

    private suspend fun processCompletedAudioBeforeExport(
        id: Long,
        title: String,
        author: String,
        thumbnailUrl: String?,
        existingLocalArtworkPath: String?,
        partFile: File,
        mimeType: String
    ) {
        runCatching {
            val coverBytes = existingLocalArtworkPath
                ?.takeIf { it.isNotBlank() }
                ?.let { File(it) }
                ?.takeIf { it.exists() && it.length() > 0L }
                ?.let { runCatching { it.readBytes() }.getOrNull() }
                ?: downloadAndSaveSquareArtwork(id, thumbnailUrl)

            val resolvedArtist = author.takeIf { it.isNotBlank() } ?: "ABIR PLAYER"
            val embedded = AudioMetadataTagger.embedAudioMetadata(
                audioFile = partFile,
                mimeType = mimeType,
                title = title.ifBlank { "Media Download" },
                artist = resolvedArtist,
                album = resolvedArtist,
                coverJpegBytes = coverBytes
            )
            Log.d(
                TAG,
                "Embed result id=$id embedded=$embedded mime=$mimeType hasCover=${coverBytes != null} file=${partFile.name}"
            )
        }.onFailure { err ->
            Log.w(TAG, "Audio metadata processing failed for id=$id: ${err.message}", err)
        }
    }

    private suspend fun downloadAndSaveSquareArtwork(
        downloadId: Long,
        thumbnailUrl: String?
    ): ByteArray? {
        Log.d(TAG, "Audio download id=$downloadId thumbnailUrl=$thumbnailUrl")
        val normalizedUrl = normalizeHttpUrl(thumbnailUrl.orEmpty()) ?: return null
        return runCatching {
            val request = Request.Builder()
                .url(normalizedUrl)
                .header("User-Agent", STREAM_USER_AGENT)
                .build()
            val rawBytes = apiClient.newCall(request).execute().use { res ->
                val bytes = if (res.isSuccessful) res.body?.bytes() else null
                Log.d(
                    TAG,
                    "Thumbnail download id=$downloadId http=${res.code} bytes=${bytes?.size ?: 0}"
                )
                bytes
            } ?: return null

            val squareJpeg = AudioMetadataTagger.prepareSquareJpegArtwork(rawBytes, targetSize = 600)
                ?: return null
            audioArtDir.mkdirs()
            val artFile = File(audioArtDir, "$downloadId.jpg")
            FileOutputStream(artFile, false).use { out ->
                out.write(squareJpeg)
                out.flush()
            }
            dao.updateDownloadLocalArtworkPath(downloadId, artFile.absolutePath)
            Log.d(
                TAG,
                "Saved square audio artwork id=$downloadId path=${artFile.absolutePath} bytes=${squareJpeg.size}"
            )
            squareJpeg
        }.onFailure { err ->
            Log.w(TAG, "Thumbnail download/save failed for id=$downloadId: ${err.message}")
        }.getOrNull()
    }

    private suspend fun backfillMissingAudioArtwork() {
        runCatching {
            val candidates = dao.getCompletedDownloads().filter { item ->
                item.mediaType == DownloadMediaType.AUDIO.name &&
                    !item.thumbnailUrl.isNullOrBlank() &&
                    (item.localArtworkPath.isNullOrBlank() || !File(item.localArtworkPath).exists())
            }
            if (candidates.isEmpty()) return
            Log.d(TAG, "Starting startup artwork backfill for ${candidates.size} audio download(s)")
            var anySaved = false
            for (item in candidates) {
                val saved = downloadAndSaveSquareArtwork(item.id, item.thumbnailUrl)
                if (saved != null) {
                    anySaved = true
                }
            }
            if (anySaved) {
                clearAudioArtworkMissingCaches()
                _completedAudioEvents.tryEmit(Unit)
            }
        }.onFailure { err ->
            Log.w(TAG, "Startup artwork backfill error: ${err.message}")
        }
    }

    private suspend fun exportCompletedFile(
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

                val savedPath = resolveMediaStoreFilePath(uri)
                Log.d(TAG, "Saved file path=$savedPath uri=$uri mime=$mimeType")
                if (!savedPath.isNullOrBlank()) {
                    scanExportedFileAndWait(savedPath, mimeType)
                }
                return uri.toString()
            }
        }

        val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "ABIR_PLAYER").apply { mkdirs() }
        val destFile = File(outDir, fileName)
        partFile.inputStream().use { input ->
            FileOutputStream(destFile).use { out -> input.copyTo(out) }
        }
        Log.d(TAG, "Saved file path=${destFile.absolutePath} uri=${Uri.fromFile(destFile)} mime=$mimeType")
        scanExportedFileAndWait(destFile.absolutePath, mimeType)
        return Uri.fromFile(destFile).toString()
    }

    private fun resolveMediaStoreFilePath(uri: Uri): String? {
        return runCatching {
            @Suppress("DEPRECATION")
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.DATA),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val col = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                    if (col >= 0) cursor.getString(col)?.takeIf { it.isNotBlank() } else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private suspend fun scanExportedFileAndWait(path: String, mimeType: String) {
        withTimeoutOrNull(2500L) {
            suspendCancellableCoroutine<Unit> { cont ->
                runCatching {
                    MediaScannerConnection.scanFile(
                        context,
                        arrayOf(path),
                        arrayOf(mimeType)
                    ) { _, scannedUri ->
                        Log.d(TAG, "MediaScanner scanned path=$path uri=$scannedUri")
                        if (cont.isActive) cont.resume(Unit)
                    }
                }.onFailure { err ->
                    Log.w(TAG, "MediaScanner failed for $path: ${err.message}")
                    if (cont.isActive) cont.resume(Unit)
                }
            }
        }
    }

    private fun parseDispositionFilename(disposition: String?): String? {
        if (disposition.isNullOrBlank()) return null
        val match = Regex("filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?", RegexOption.IGNORE_CASE)
            .find(disposition)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    companion object {
        private const val TAG = "MediaDownloadManager"
        const val API_BASE_URL = "https://abir-media-server.onrender.com"
        internal const val CHUNK_SIZE_BYTES = 9L * 1024L * 1024L
        private const val DUAL_STREAM_SEPARATOR = "\n"
        private const val STREAM_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val jsonParser = Json { ignoreUnknownKeys = true }

        internal fun encodeDualStreamUrls(videoUrl: String, audioUrl: String): String =
            "$videoUrl$DUAL_STREAM_SEPARATOR$audioUrl"

        internal fun parseDualStreamUrls(raw: String): Pair<String, String>? {
            if (!raw.contains(DUAL_STREAM_SEPARATOR)) return null
            val parts = raw.split(DUAL_STREAM_SEPARATOR, limit = 2)
            if (parts.size != 2) return null
            val video = parts[0].trim()
            val audio = parts[1].trim()
            if (video.isEmpty() || audio.isEmpty()) return null
            return video to audio
        }

        internal fun parseTotalFromContentRange(header: String?): Long? {
            if (header.isNullOrBlank()) return null
            val totalPart = header.substringAfterLast('/').trim()
            if (totalPart.isEmpty() || totalPart == "*") return null
            return totalPart.toLongOrNull()?.takeIf { it > 0L }
        }

        internal fun selectMatchingRefreshOption(
            options: List<DownloadOption>,
            qualityLabel: String,
            mediaType: String,
            mimeType: String,
            requireDualStream: Boolean
        ): DownloadOption? {
            val withValidUrl = options.filter { !it.downloadUrl.isNullOrBlank() }
            if (withValidUrl.isEmpty()) return null

            val sameStreamMode = withValidUrl.filter { (it.audioUrl != null) == requireDualStream }
            val sameMediaAndMode = sameStreamMode.filter { it.mediaType.name == mediaType }

            sameMediaAndMode.firstOrNull {
                it.label.equals(qualityLabel, ignoreCase = true)
            }?.let { return it }

            val resolutionToken = Regex("""(\d{3,4}p)""", RegexOption.IGNORE_CASE)
                .find(qualityLabel)?.groupValues?.getOrNull(1)
            if (!resolutionToken.isNullOrBlank()) {
                sameMediaAndMode.firstOrNull {
                    it.label.contains(resolutionToken, ignoreCase = true) && it.ext.equals("mp4", ignoreCase = true)
                }?.let { return it }
                sameMediaAndMode.firstOrNull {
                    it.label.contains(resolutionToken, ignoreCase = true)
                }?.let { return it }
            }

            if (mediaType == DownloadMediaType.AUDIO.name && !requireDualStream) {
                sameMediaAndMode.firstOrNull {
                    it.mimeType.equals(mimeType, ignoreCase = true)
                }?.let { return it }
                sameMediaAndMode.firstOrNull()?.let { return it }
            }

            return withValidUrl.firstOrNull {
                it.mediaType.name == mediaType && it.label.equals(qualityLabel, ignoreCase = true)
            }
        }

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
                val audioUrl = listOf("audioUrl", "audio_url")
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
                    sizeBytes = sizeBytes,
                    audioUrl = audioUrl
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

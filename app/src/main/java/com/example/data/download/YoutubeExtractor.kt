package com.example.data.download

import android.net.Uri
import com.example.model.DownloadMediaType
import com.example.model.DownloadOption
import com.example.model.InspectedMediaInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request as NewPipeRequest
import org.schabi.newpipe.extractor.downloader.Response as NewPipeResponse
import org.schabi.newpipe.extractor.exceptions.ExtractionException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.VideoStream
import java.io.IOException
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

object YoutubeExtractor {

    private const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val YOUTUBE_HOSTS = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtu.be"
    )

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val newPipeDownloader: Downloader by lazy {
        OkHttpNewPipeDownloader(okHttpClient)
    }

    @Volatile
    private var initialized = false

    private fun ensureInitialized() {
        if (initialized) return
        synchronized(this) {
            if (!initialized) {
                NewPipe.init(newPipeDownloader)
                initialized = true
            }
        }
    }

    fun isYoutubeUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"

        val scheme = runCatching { URI(candidate).scheme?.lowercase(Locale.ROOT) }.getOrNull()
            ?: runCatching { Uri.parse(candidate).scheme?.lowercase(Locale.ROOT) }.getOrNull()
        if (scheme != "http" && scheme != "https") return false

        val host = (runCatching { URI(candidate).host }.getOrNull()
            ?: runCatching { Uri.parse(candidate).host }.getOrNull())
            ?.lowercase(Locale.ROOT)
            ?.trimEnd('.')
            ?: return false

        return host in YOUTUBE_HOSTS
    }

    suspend fun fetchInfo(rawUrl: String): Result<InspectedMediaInfo> = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Please enter a valid YouTube video URL.")
            )
        }
        val cleanUrl = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        if (!isYoutubeUrl(cleanUrl)) {
            return@withContext Result.failure(
                IllegalArgumentException("The provided link is not a supported YouTube URL.")
            )
        }

        try {
            ensureInitialized()
            val streamInfo = StreamInfo.getInfo(cleanUrl)

            val audioStreams = streamInfo.audioStreams
                .orEmpty()
                .filter { it.isUrl && !it.content.isNullOrBlank() }
                .sortedByDescending { it.effectiveBitrateKbps() }

            val bestM4aAudioUrl = audioStreams
                .firstOrNull { stream ->
                    stream.format == MediaFormat.M4A ||
                        stream.format?.suffix.equals("m4a", ignoreCase = true)
                }
                ?.content
                ?.takeIf { it.isNotBlank() }
                ?: audioStreams.firstOrNull()?.content?.takeIf { it.isNotBlank() }

            val options = mutableListOf<DownloadOption>()
            val seenIds = mutableSetOf<String>()
            val seenVideoKeys = mutableSetOf<String>()

            // 1. Progressive video streams (video + audio muxed)
            val progressiveStreams = streamInfo.videoStreams
                .orEmpty()
                .filter { !it.isVideoOnly && it.isUrl && !it.content.isNullOrBlank() }
                .sortedByDescending { it.heightValue() }

            progressiveStreams.forEachIndexed { idx, stream ->
                val res = stream.readableResolution()
                val ext = stream.format?.suffix?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() } ?: "mp4"
                val mime = stream.format?.mimeType?.takeIf { it.isNotBlank() } ?: "video/mp4"
                val key = "${res.lowercase(Locale.ROOT)}_$ext"
                if (seenVideoKeys.add(key)) {
                    val formatId = stream.itag.takeIf { it > 0 }?.toString()
                        ?: stream.id?.takeIf { it.isNotBlank() }
                        ?: "prog_$idx"
                    val uniqueId = uniqueOptionId("prog_$formatId", seenIds)
                    options += DownloadOption(
                        id = uniqueId,
                        label = "$res ${ext.uppercase(Locale.US)}",
                        mediaType = DownloadMediaType.MP4,
                        formatId = formatId,
                        ext = ext,
                        mimeType = mime,
                        downloadUrl = stream.content,
                        sizeBytes = -1L
                    )
                }
            }

            // 2. Higher-quality video-only streams (720p, 1080p, ...)
            val videoOnlyStreams = streamInfo.videoOnlyStreams
                .orEmpty()
                .filter { it.isUrl && !it.content.isNullOrBlank() }
                .sortedWith(
                    compareByDescending<VideoStream> { it.heightValue() }
                        .thenByDescending { it.format == MediaFormat.MPEG_4 }
                        .thenByDescending { it.bitrate }
                )

            videoOnlyStreams.forEachIndexed { idx, stream ->
                val res = stream.readableResolution()
                val ext = stream.format?.suffix?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() } ?: "mp4"
                val mime = stream.format?.mimeType?.takeIf { it.isNotBlank() } ?: "video/mp4"
                val key = "${res.lowercase(Locale.ROOT)}_$ext"
                if (seenVideoKeys.add(key)) {
                    val formatId = stream.itag.takeIf { it > 0 }?.toString()
                        ?: stream.id?.takeIf { it.isNotBlank() }
                        ?: "vonly_$idx"
                    val uniqueId = uniqueOptionId("vonly_$formatId", seenIds)
                    options += DownloadOption(
                        id = uniqueId,
                        label = "$res ${ext.uppercase(Locale.US)}",
                        mediaType = DownloadMediaType.MP4,
                        formatId = formatId,
                        ext = ext,
                        mimeType = mime,
                        downloadUrl = stream.content,
                        sizeBytes = -1L,
                        audioUrl = bestM4aAudioUrl
                    )
                }
            }

            // 3. Audio-only streams, best bitrate first
            val seenAudioKeys = mutableSetOf<String>()
            audioStreams.forEachIndexed { idx, stream ->
                val ext = stream.format?.suffix?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() } ?: "m4a"
                val mime = stream.format?.mimeType?.takeIf { it.isNotBlank() } ?: "audio/mp4"
                val kbps = stream.effectiveBitrateKbps()
                val label = if (kbps > 0) {
                    "Audio ${kbps}kbps ${ext.uppercase(Locale.US)}"
                } else {
                    "Audio ${ext.uppercase(Locale.US)}"
                }
                val audioKey = "${kbps}_$ext"
                if (seenAudioKeys.add(audioKey)) {
                    val formatId = stream.itag.takeIf { it > 0 }?.toString()
                        ?: stream.id?.takeIf { it.isNotBlank() }
                        ?: "aud_$idx"
                    val uniqueId = uniqueOptionId("aud_$formatId", seenIds)
                    options += DownloadOption(
                        id = uniqueId,
                        label = label,
                        mediaType = DownloadMediaType.AUDIO,
                        formatId = formatId,
                        ext = ext,
                        mimeType = mime,
                        downloadUrl = stream.content,
                        sizeBytes = -1L
                    )
                }
            }

            if (options.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("No downloadable video or audio streams were found for this YouTube link.")
                )
            }

            val thumbnailUrl = streamInfo.thumbnails
                .orEmpty()
                .maxByOrNull { img ->
                    val w = img.width.coerceAtLeast(0)
                    val h = img.height.coerceAtLeast(0)
                    w * h
                }
                ?.url
                ?.takeIf { it.isNotBlank() }

            val title = streamInfo.name?.takeIf { it.isNotBlank() } ?: "YouTube Media"
            val author = streamInfo.uploaderName?.takeIf { it.isNotBlank() } ?: "YouTube"
            val durationLabel = formatDurationSeconds(streamInfo.duration)

            Result.success(
                InspectedMediaInfo(
                    originalUrl = cleanUrl,
                    title = title,
                    author = author,
                    thumbnailUrl = thumbnailUrl,
                    durationLabel = durationLabel,
                    options = options
                )
            )
        } catch (e: ReCaptchaException) {
            Result.failure(
                IllegalStateException("YouTube requested verification (reCAPTCHA). Please try again later.", e)
            )
        } catch (e: ExtractionException) {
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Unable to extract stream details from YouTube."
            Result.failure(IllegalStateException(detail, e))
        } catch (e: IOException) {
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Network error"
            Result.failure(
                IllegalStateException("Failed to reach YouTube: $detail", e)
            )
        } catch (t: Throwable) {
            val detail = t.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Unexpected error while loading YouTube video info."
            Result.failure(IllegalStateException(detail, t))
        }
    }

    private fun AudioStream.effectiveBitrateKbps(): Int {
        if (averageBitrate > 0) return averageBitrate
        if (bitrate > 0) return (bitrate / 1000).coerceAtLeast(1)
        return 0
    }

    private fun VideoStream.heightValue(): Int {
        if (width > 0 && height > 0) return minOf(width, height)
        if (height > 0) return height
        val resDigits = Regex("""(\d{3,4})p""").find(getResolution().orEmpty())
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
        return resDigits ?: 0
    }

    private fun VideoStream.readableResolution(): String {
        if (width > 0 && height > 0) {
            return "${minOf(width, height)}p"
        }
        val rawRes = getResolution()?.trim().orEmpty()
        if (rawRes.isNotEmpty() && rawRes != VideoStream.RESOLUTION_UNKNOWN) {
            return rawRes
        }
        val q = quality?.trim().orEmpty()
        if (q.isNotEmpty()) return q
        return if (height > 0) "${height}p" else "Video"
    }

    private fun formatDurationSeconds(seconds: Long): String? {
        if (seconds <= 0L) return null
        val hours = seconds / 3600L
        val minutes = (seconds % 3600L) / 60L
        val secs = seconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, secs)
        }
    }

    private fun uniqueOptionId(base: String, seenIds: MutableSet<String>): String {
        var candidate = base
        var suffix = 1
        while (!seenIds.add(candidate)) {
            candidate = "${base}_${suffix++}"
        }
        return candidate
    }

    private class OkHttpNewPipeDownloader(
        private val client: OkHttpClient
    ) : Downloader() {

        @Throws(IOException::class, ReCaptchaException::class)
        override fun execute(request: NewPipeRequest): NewPipeResponse {
            val method = request.httpMethod().uppercase(Locale.ROOT)
            val url = request.url()
            val headersMap = request.headers().orEmpty()
            val dataToSend = request.dataToSend()

            val builder = okhttp3.Request.Builder().url(url)

            var hasUserAgent = false
            var contentTypeHeader: String? = null

            for ((headerName, headerValues) in headersMap) {
                if (headerName.equals("User-Agent", ignoreCase = true)) {
                    hasUserAgent = true
                }
                if (headerName.equals("Content-Type", ignoreCase = true)) {
                    contentTypeHeader = headerValues.firstOrNull()
                }
                for (value in headerValues) {
                    builder.addHeader(headerName, value)
                }
            }

            if (!hasUserAgent) {
                builder.header("User-Agent", DESKTOP_USER_AGENT)
            }

            when (method) {
                "GET" -> builder.get()
                "HEAD" -> builder.head()
                "POST" -> {
                    val bodyBytes = dataToSend ?: ByteArray(0)
                    val mediaType = contentTypeHeader?.toMediaTypeOrNull()
                    builder.post(bodyBytes.toRequestBody(mediaType))
                }
                else -> {
                    val bodyBytes = dataToSend
                    val requestBody = bodyBytes?.toRequestBody(contentTypeHeader?.toMediaTypeOrNull())
                    builder.method(method, requestBody)
                }
            }

            client.newCall(builder.build()).execute().use { response ->
                if (response.code == 429) {
                    throw ReCaptchaException("reCaptcha Challenge requested", url)
                }
                val bodyString = response.body?.string().orEmpty()
                val latestUrl = response.request.url.toString()
                return NewPipeResponse(
                    response.code,
                    response.message,
                    response.headers.toMultimap(),
                    bodyString,
                    latestUrl
                )
            }
        }
    }
}

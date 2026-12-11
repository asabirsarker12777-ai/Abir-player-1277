package com.example.data.download

import android.net.Uri
import android.util.Log
import com.example.model.AudioTrackOption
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
import org.schabi.newpipe.extractor.stream.AudioTrackType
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

            val allAudioStreams = streamInfo.audioStreams
                .orEmpty()
                .filter { it.isUrl && !it.content.isNullOrBlank() }

            val extractedTracks = extractDistinctAudioTracks(allAudioStreams)
            val audioTrackOptions = extractedTracks.map { it.option }
            val defaultTrack = extractedTracks.firstOrNull { it.option.isOriginal }
                ?: extractedTracks.firstOrNull()

            val defaultTrackStreams = (defaultTrack?.streams ?: allAudioStreams)
                .sortedWith(
                    compareByDescending<AudioStream> { isM4aOrMp4aStream(it) }
                        .thenByDescending { it.effectiveBitrateKbps() }
                )

            val defaultAudioUrl = defaultTrack?.option?.url?.takeIf { it.isNotBlank() }
                ?: defaultTrackStreams.firstOrNull()?.content?.takeIf { it.isNotBlank() }

            val options = mutableListOf<DownloadOption>()
            val seenIds = mutableSetOf<String>()
            val seenVideoKeys = mutableSetOf<String>()

            val progressiveStreams = streamInfo.videoStreams
                .orEmpty()
                .filter { !it.isVideoOnly && it.isUrl && !it.content.isNullOrBlank() }
                .sortedByDescending { it.heightValue() }

            val videoOnlyStreams = streamInfo.videoOnlyStreams
                .orEmpty()
                .filter { it.isUrl && !it.content.isNullOrBlank() }
                .sortedWith(
                    compareByDescending<VideoStream> { it.heightValue() }
                        .thenByDescending { it.format == MediaFormat.MPEG_4 }
                        .thenByDescending { it.bitrate }
                )

            fun addProgressiveStreams() {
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
                            sizeBytes = -1L,
                            audioTracks = if (audioTrackOptions.size > 1) audioTrackOptions else emptyList()
                        )
                    }
                }
            }

            fun addVideoOnlyStreams() {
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
                            audioUrl = defaultAudioUrl,
                            audioTracks = audioTrackOptions
                        )
                    }
                }
            }

            // When multiple audio languages exist, prefer video-only DASH streams so every quality
            // can mux with the user's chosen audio track; otherwise keep progressive first.
            if (audioTrackOptions.size > 1 && videoOnlyStreams.isNotEmpty() && defaultAudioUrl != null) {
                addVideoOnlyStreams()
                addProgressiveStreams()
            } else {
                addProgressiveStreams()
                addVideoOnlyStreams()
            }

            // Audio-only options use the selected default track, not simply highest bitrate across tracks
            val seenAudioKeys = mutableSetOf<String>()
            val audioOptionCandidates = defaultTrackStreams.sortedByDescending { it.effectiveBitrateKbps() }
            audioOptionCandidates.forEachIndexed { idx, stream ->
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
                        sizeBytes = -1L,
                        audioTracks = audioTrackOptions
                    )
                }
            }

            if (options.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("No downloadable video or audio streams were found for this YouTube link.")
                )
            }

            val thumbnailUrl = selectBestThumbnailUrl(streamInfo.thumbnails.orEmpty())
            Log.d(
                "YoutubeExtractor",
                "fetchInfo thumbnailUrl=$thumbnailUrl (candidates=${streamInfo.thumbnails?.size ?: 0})"
            )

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
                    options = options,
                    audioTracks = audioTrackOptions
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

    internal data class ResolvedAudioTrack(
        val groupKey: String,
        val option: AudioTrackOption,
        val streams: List<AudioStream>
    )

    internal data class AudioTrackMeta(
        val key: String,
        val language: String,
        val trackType: AudioTrackType?,
        val rawTrackName: String?,
        val hasRegionVariant: Boolean
    )

    private fun extractDistinctAudioTracks(audioStreams: List<AudioStream>): List<ResolvedAudioTrack> {
        if (audioStreams.isEmpty()) return emptyList()

        // Group streams belonging to the same language / track type / variant
        val grouped = LinkedHashMap<String, MutableList<AudioStream>>()
        for (stream in audioStreams) {
            val key = audioStreamGroupKey(stream)
            grouped.getOrPut(key) { mutableListOf() }.add(stream)
        }

        // Determine if any base language appears multiple times with different locales (e.g. es-ES vs es-419)
        val distinctTagsByLang = grouped.values
            .mapNotNull { it.firstOrNull()?.audioLocale }
            .groupBy { it.language.lowercase(Locale.ROOT) }
            .mapValues { (_, locs) -> locs.map { it.toLanguageTag().lowercase(Locale.ROOT) }.toSet().size }

        val seenTrackIds = mutableSetOf<String>()
        val resolved = grouped.entries.mapIndexedNotNull { idx, (key, streams) ->
            val bestStream = streams
                .sortedWith(
                    compareByDescending<AudioStream> { isM4aOrMp4aStream(it) }
                        .thenByDescending { it.effectiveBitrateKbps() }
                )
                .firstOrNull()
                ?: return@mapIndexedNotNull null

            val url = bestStream.content?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            val locale = bestStream.audioLocale
            val rawTrackName = bestStream.audioTrackName?.trim()?.takeIf { it.isNotEmpty() }
            val trackType = bestStream.audioTrackType
            val langCode = locale?.language?.lowercase(Locale.ROOT).orEmpty()
            val includeCountry = (distinctTagsByLang[langCode] ?: 0) > 1

            val language = resolveReadableLanguage(
                locale = locale,
                rawTrackName = rawTrackName,
                includeCountry = includeCountry,
                fallbackIndex = idx + 1
            )
            val isOriginal = trackType == AudioTrackType.ORIGINAL ||
                (trackType == null && rawTrackName?.contains("original", ignoreCase = true) == true)

            val label = formatAudioTrackChipLabel(
                language = language,
                trackType = trackType,
                rawTrackName = rawTrackName
            )

            val ext = bestStream.format?.suffix?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() } ?: "m4a"
            val mime = bestStream.format?.mimeType?.takeIf { it.isNotBlank() } ?: "audio/mp4"
            val optionId = uniqueOptionId(
                base = bestStream.audioTrackId?.trim()?.takeIf { it.isNotEmpty() } ?: key,
                seenIds = seenTrackIds
            )

            ResolvedAudioTrack(
                groupKey = key,
                option = AudioTrackOption(
                    id = optionId,
                    label = label,
                    language = language,
                    isOriginal = isOriginal,
                    url = url,
                    ext = ext,
                    mimeType = mime
                ),
                streams = streams
            )
        }

        val sorted = resolved.sortedWith(
            compareByDescending<ResolvedAudioTrack> { it.option.isOriginal }
                .thenBy { it.option.trackTypeOrder() }
                .thenBy { it.option.label.lowercase(Locale.ROOT) }
        )

        return sorted
    }

    private fun ResolvedAudioTrack.letFirstOriginal(list: List<ResolvedAudioTrack>): ResolvedAudioTrack? =
        list.firstOrNull { it.option.isOriginal } ?: list.firstOrNull()

    private fun AudioTrackOption.trackTypeOrder(): Int = when {
        isOriginal -> 0
        label.contains("(dubbed)", ignoreCase = true) -> 1
        label.contains("(secondary)", ignoreCase = true) -> 2
        label.contains("(descriptive)", ignoreCase = true) -> 3
        else -> 4
    }

    internal fun audioStreamGroupKey(stream: AudioStream): String {
        val localeTag = stream.audioLocale?.toLanguageTag()
            ?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("und", ignoreCase = true) }
        val trackName = stream.audioTrackName?.trim()?.takeIf { it.isNotEmpty() }
        val trackId = stream.audioTrackId?.trim()?.takeIf { it.isNotEmpty() }
        val typeName = stream.audioTrackType?.name.orEmpty()
        return when {
            localeTag != null -> "loc:${localeTag.lowercase(Locale.ROOT)}|$typeName"
            trackName != null -> "name:${stripTrackTypeKeywords(trackName).lowercase(Locale.ROOT)}|$typeName"
            trackId != null -> "id:${trackId.lowercase(Locale.ROOT)}"
            else -> "default|$typeName"
        }
    }

    internal fun isM4aOrMp4aStream(stream: AudioStream): Boolean {
        val formatMatch = stream.format == MediaFormat.M4A ||
            stream.format?.suffix.equals("m4a", ignoreCase = true)
        val codecMatch = stream.codec?.contains("mp4a", ignoreCase = true) == true ||
            stream.codec?.contains("aac", ignoreCase = true) == true
        return formatMatch || codecMatch
    }

    internal fun resolveReadableLanguage(
        locale: Locale?,
        rawTrackName: String?,
        includeCountry: Boolean = false,
        fallbackIndex: Int = 1
    ): String {
        if (locale != null && locale.language.isNotBlank() && !locale.language.equals("und", ignoreCase = true)) {
            val localized = if (includeCountry && locale.country.isNotBlank()) {
                locale.getDisplayName(Locale.ENGLISH)
            } else {
                locale.getDisplayLanguage(Locale.ENGLISH)
            }.trim()
            if (localized.isNotBlank() && !localized.equals("und", ignoreCase = true)) {
                return localized.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.ENGLISH) else it.toString()
                }
            }
        }
        val cleanedName = rawTrackName?.let(::stripTrackTypeKeywords)?.takeIf { it.isNotBlank() }
        if (cleanedName != null) return cleanedName
        return if (fallbackIndex <= 1) "Default" else "Audio $fallbackIndex"
    }

    private fun stripTrackTypeKeywords(raw: String): String =
        raw.replace(Regex("""\(\s*(original|dubbed|descriptive|secondary|auto-dubbed)\s*\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(original|auto-dubbed|dubbed|descriptive)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()

    internal fun formatAudioTrackChipLabel(
        language: String,
        trackType: AudioTrackType?,
        rawTrackName: String? = null
    ): String {
        val suffix = when (trackType) {
            AudioTrackType.ORIGINAL -> "original"
            AudioTrackType.DUBBED -> "dubbed"
            AudioTrackType.DESCRIPTIVE -> "descriptive"
            AudioTrackType.SECONDARY -> "secondary"
            null -> when {
                rawTrackName?.contains("original", ignoreCase = true) == true -> "original"
                rawTrackName?.contains("dubbed", ignoreCase = true) == true -> "dubbed"
                rawTrackName?.contains("descriptive", ignoreCase = true) == true -> "descriptive"
                else -> null
            }
        }
        return if (suffix != null) "$language ($suffix)" else language
    }

    fun applySelectedAudioTrack(
        option: DownloadOption,
        selectedTrack: AudioTrackOption?
    ): DownloadOption {
        if (selectedTrack == null) return option
        val updatedLabel = formatDownloadQualityLabel(option.label, selectedTrack)
        return when {
            option.mediaType == DownloadMediaType.AUDIO -> option.copy(
                label = updatedLabel,
                downloadUrl = selectedTrack.url,
                ext = selectedTrack.ext,
                mimeType = selectedTrack.mimeType
            )
            !option.audioUrl.isNullOrBlank() -> option.copy(
                label = updatedLabel,
                audioUrl = selectedTrack.url
            )
            else -> option
        }
    }

    fun formatDownloadQualityLabel(
        baseLabel: String,
        selectedTrack: AudioTrackOption?
    ): String {
        if (selectedTrack == null || selectedTrack.isOriginal) return baseLabel
        val lang = selectedTrack.language.trim()
        if (lang.isEmpty()) return baseLabel
        return if (baseLabel.contains("• $lang", ignoreCase = true)) baseLabel else "$baseLabel • $lang"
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

    internal fun selectBestThumbnailUrl(
        thumbnails: List<org.schabi.newpipe.extractor.Image>
    ): String? {
        if (thumbnails.isEmpty()) return null
        val candidates = thumbnails.mapNotNull { img ->
            val raw = img.url?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val normalized = when {
                raw.startsWith("//") -> "https:$raw"
                else -> raw
            }
            val isHttps = normalized.startsWith("https://", ignoreCase = true)
            val area = img.width.coerceAtLeast(0).toLong() * img.height.coerceAtLeast(0).toLong()
            val urlQualityRank = when {
                normalized.contains("maxresdefault", ignoreCase = true) -> 5
                normalized.contains("sddefault", ignoreCase = true) -> 4
                normalized.contains("hq720", ignoreCase = true) -> 3
                normalized.contains("hqdefault", ignoreCase = true) -> 2
                normalized.contains("mqdefault", ignoreCase = true) -> 1
                else -> 0
            }
            val levelOrdinal = img.estimatedResolutionLevel?.ordinal ?: -1
            Triple(normalized, isHttps, Triple(area, urlQualityRank, levelOrdinal))
        }
        return candidates
            .sortedWith(
                compareByDescending<Triple<String, Boolean, Triple<Long, Int, Int>>> { it.second }
                    .thenByDescending { it.third.first }
                    .thenByDescending { it.third.second }
                    .thenByDescending { it.third.third }
            )
            .firstOrNull()
            ?.first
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

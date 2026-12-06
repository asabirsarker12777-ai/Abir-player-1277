package com.example.data.converter

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.mediastore.buildAudioArtworkUri
import com.example.model.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

enum class AudioExtractFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val subtitle: String
) {
    M4A_AAC(
        label = "M4A (AAC)",
        extension = "m4a",
        mimeType = "audio/mp4",
        subtitle = "Fast & compact — plays everywhere"
    ),
    WAV_PCM(
        label = "WAV (PCM)",
        extension = "wav",
        mimeType = "audio/wav",
        subtitle = "Uncompressed lossless audio"
    )
}

data class ConvertedAudioResult(
    val outputUri: String,
    val displayName: String,
    val format: AudioExtractFormat,
    val durationMs: Long,
    val sizeBytes: Long,
    val savedLocationLabel: String,
    val track: AudioTrack
)

sealed interface VideoToAudioUiState {
    data object Idle : VideoToAudioUiState
    data class Ready(
        val sourceUri: String,
        val sourceTitle: String,
        val durationMs: Long,
        val selectedFormat: AudioExtractFormat = AudioExtractFormat.M4A_AAC,
        val outputName: String
    ) : VideoToAudioUiState

    data class Converting(
        val sourceTitle: String,
        val format: AudioExtractFormat,
        val progress: Float,
        val stageLabel: String
    ) : VideoToAudioUiState

    data class Completed(
        val result: ConvertedAudioResult
    ) : VideoToAudioUiState

    data class Error(
        val sourceUri: String?,
        val sourceTitle: String?,
        val durationMs: Long,
        val message: String
    ) : VideoToAudioUiState
}

object VideoToAudioConverter {

    private const val CODEC_TIMEOUT_US = 10_000L
    private const val DEFAULT_SAMPLE_BUFFER_BYTES = 512 * 1024
    private const val AAC_BITRATE = 192_000

    suspend fun inspectSourceTitleAndDuration(
        context: Context,
        sourceUri: Uri,
        fallbackTitle: String? = null
    ): Pair<String, Long> = withContext(Dispatchers.IO) {
        val rawTitle = fallbackTitle?.takeIf { it.isNotBlank() }
            ?: queryDisplayName(context, sourceUri)
            ?: sourceUri.lastPathSegment?.substringAfterLast('/')
            ?: "Extracted Audio"
        val cleanTitle = stripExtension(rawTitle).ifBlank { "Extracted Audio" }

        var durationMs = 0L
        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, sourceUri)
            durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L) ?: 0L
        }
        runCatching { retriever.release() }

        cleanTitle to durationMs
    }

    suspend fun extractAudio(
        context: Context,
        sourceUri: Uri,
        outputTitle: String,
        format: AudioExtractFormat,
        knownDurationMs: Long = 0L,
        onProgress: (Float, String) -> Unit
    ): Result<ConvertedAudioResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBaseName = sanitizeFileTitle(outputTitle)
            val cacheDir = File(context.cacheDir, "audio_extract").apply { mkdirs() }
            val tempFile = File(
                cacheDir,
                "extract_${System.currentTimeMillis()}.${format.extension}"
            )

            var finalDurationMs = knownDurationMs
            try {
                val extractor = MediaExtractor()
                try {
                    extractor.setDataSource(context, sourceUri, null)
                    val audioTrackIndex = findAudioTrackIndex(extractor)
                        ?: error("This video does not contain an audio track.")
                    extractor.selectTrack(audioTrackIndex)
                    val inputFormat = extractor.getTrackFormat(audioTrackIndex)
                    val sourceMime = inputFormat.getString(MediaFormat.KEY_MIME).orEmpty()
                    val trackDurationUs = if (inputFormat.containsKey(MediaFormat.KEY_DURATION)) {
                        inputFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(0L)
                    } else {
                        (knownDurationMs * 1000L).coerceAtLeast(0L)
                    }
                    if (finalDurationMs <= 0L && trackDurationUs > 0L) {
                        finalDurationMs = trackDurationUs / 1000L
                    }

                    when (format) {
                        AudioExtractFormat.M4A_AAC -> {
                            if (sourceMime.equals(MediaFormat.MIMETYPE_AUDIO_AAC, ignoreCase = true)) {
                                onProgress(0.05f, "Copying AAC audio stream...")
                                remuxAacToM4a(
                                    extractor = extractor,
                                    inputFormat = inputFormat,
                                    tempFile = tempFile,
                                    durationUs = trackDurationUs,
                                    onProgress = onProgress
                                )
                            } else {
                                onProgress(0.04f, "Converting audio to AAC...")
                                transcodeAudioToM4a(
                                    extractor = extractor,
                                    inputFormat = inputFormat,
                                    sourceMime = sourceMime,
                                    tempFile = tempFile,
                                    durationUs = trackDurationUs,
                                    onProgress = onProgress
                                )
                            }
                        }

                        AudioExtractFormat.WAV_PCM -> {
                            onProgress(0.04f, "Decoding lossless PCM audio...")
                            decodeAudioToWav(
                                extractor = extractor,
                                inputFormat = inputFormat,
                                sourceMime = sourceMime,
                                tempFile = tempFile,
                                durationUs = trackDurationUs,
                                onProgress = onProgress
                            )
                        }
                    }
                } finally {
                    runCatching { extractor.release() }
                }

                currentCoroutineContext().ensureActive()
                if (!tempFile.exists() || tempFile.length() <= 44L) {
                    error("No audio frames could be extracted from this video.")
                }

                onProgress(0.96f, "Saving to Music library...")
                val saved = exportAudioToLibrary(
                    context = context,
                    tempFile = tempFile,
                    cleanBaseName = cleanBaseName,
                    format = format,
                    durationMs = finalDurationMs
                )
                onProgress(1f, "Done")
                saved
            } finally {
                runCatching { tempFile.delete() }
            }
        }
    }

    private suspend fun remuxAacToM4a(
        extractor: MediaExtractor,
        inputFormat: MediaFormat,
        tempFile: File,
        durationUs: Long,
        onProgress: (Float, String) -> Unit
    ) {
        val maxInputSize = if (inputFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
            inputFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(DEFAULT_SAMPLE_BUFFER_BYTES)
        } else {
            DEFAULT_SAMPLE_BUFFER_BYTES
        }
        val buffer = ByteBuffer.allocateDirect(maxInputSize)
        val bufferInfo = MediaCodec.BufferInfo()
        val muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxStarted = false

        try {
            val muxTrackIndex = muxer.addTrack(inputFormat)
            muxer.start()
            muxStarted = true

            var lastPts = -1L
            var lastProgressMs = 0L
            while (true) {
                currentCoroutineContext().ensureActive()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                val sampleTime = extractor.sampleTime.coerceAtLeast(0L)
                val safePts = if (sampleTime <= lastPts) lastPts + 1L else sampleTime
                lastPts = safePts

                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = safePts
                val sampleFlags = extractor.sampleFlags
                var codecFlags = 0
                if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
                }
                if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0) {
                    codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
                }
                bufferInfo.flags = codecFlags
                muxer.writeSampleData(muxTrackIndex, buffer, bufferInfo)

                val now = System.currentTimeMillis()
                if (durationUs > 0L && now - lastProgressMs >= 80L) {
                    lastProgressMs = now
                    val fraction = (sampleTime.toFloat() / durationUs.toFloat()).coerceIn(0.05f, 0.94f)
                    onProgress(fraction, "Extracting AAC track...")
                }
                extractor.advance()
            }
        } finally {
            if (muxStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
        }
    }

    private suspend fun transcodeAudioToM4a(
        extractor: MediaExtractor,
        inputFormat: MediaFormat,
        sourceMime: String,
        tempFile: File,
        durationUs: Long,
        onProgress: (Float, String) -> Unit
    ) {
        val sampleRate = inputFormat.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44_100)
        val channelCount = inputFormat.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2)
        val decoder = MediaCodec.createDecoderByType(sourceMime)
        var encoder: MediaCodec? = null
        val muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxStarted = false
        var muxTrackIndex = -1
        var actualSampleRate = sampleRate
        var actualChannels = channelCount

        try {
            decoder.configure(inputFormat, null, null, 0)
            decoder.start()

            fun ensureEncoderStarted(): MediaCodec {
                encoder?.let { return it }
                val encFormat = MediaFormat.createAudioFormat(
                    MediaFormat.MIMETYPE_AUDIO_AAC,
                    actualSampleRate,
                    actualChannels
                ).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, AAC_BITRATE)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 64 * 1024)
                }
                val newEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
                newEncoder.configure(encFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                newEncoder.start()
                encoder = newEncoder
                return newEncoder
            }

            val decInfo = MediaCodec.BufferInfo()
            val encInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var decodeDone = false
            var encodeDone = false
            var lastEncPts = -1L
            var lastMuxPts = -1L
            var lastProgressMs = 0L

            fun drainEncoder(enc: MediaCodec, endOfStream: Boolean) {
                while (!encodeDone) {
                    val outIdx = enc.dequeueOutputBuffer(encInfo, if (endOfStream) CODEC_TIMEOUT_US else 0L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxStarted) {
                                muxTrackIndex = muxer.addTrack(enc.outputFormat)
                                muxer.start()
                                muxStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = enc.getOutputBuffer(outIdx)
                            val isCodecConfig = (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (outBuf != null && encInfo.size > 0 && !isCodecConfig && muxStarted && muxTrackIndex >= 0) {
                                outBuf.position(encInfo.offset)
                                outBuf.limit(encInfo.offset + encInfo.size)
                                val safePts = if (encInfo.presentationTimeUs <= lastMuxPts) {
                                    lastMuxPts + 1L
                                } else {
                                    encInfo.presentationTimeUs
                                }
                                lastMuxPts = safePts
                                val writeInfo = MediaCodec.BufferInfo().apply {
                                    set(encInfo.offset, encInfo.size, safePts, encInfo.flags)
                                }
                                muxer.writeSampleData(muxTrackIndex, outBuf, writeInfo)
                            }
                            enc.releaseOutputBuffer(outIdx, false)
                            if ((encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                encodeDone = true
                                break
                            }
                        }
                    }
                }
            }

            suspend fun feedEncoder(pcmBytes: ByteArray, ptsUs: Long) {
                val enc = ensureEncoderStarted()
                var offset = 0
                while (offset < pcmBytes.size) {
                    currentCoroutineContext().ensureActive()
                    val inIdx = enc.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = enc.getInputBuffer(inIdx) ?: break
                        inBuf.clear()
                        val chunk = minOf(inBuf.remaining(), pcmBytes.size - offset)
                        inBuf.put(pcmBytes, offset, chunk)
                        val safePts = if (ptsUs <= lastEncPts) lastEncPts + 1L else ptsUs
                        lastEncPts = safePts
                        enc.queueInputBuffer(inIdx, 0, chunk, safePts, 0)
                        offset += chunk
                    }
                    drainEncoder(enc, endOfStream = false)
                }
            }

            while (!decodeDone) {
                currentCoroutineContext().ensureActive()
                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)!!
                        val size = extractor.readSampleData(inBuf, 0)
                        if (size < 0) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val pts = extractor.sampleTime.coerceAtLeast(0L)
                            decoder.queueInputBuffer(inIdx, 0, size, pts, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = decoder.dequeueOutputBuffer(decInfo, CODEC_TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val fmt = decoder.outputFormat
                        actualSampleRate = fmt.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, actualSampleRate)
                        actualChannels = fmt.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, actualChannels)
                    }
                    outIdx >= 0 -> {
                        val outBuf = decoder.getOutputBuffer(outIdx)
                        if (outBuf != null && decInfo.size > 0) {
                            outBuf.position(decInfo.offset)
                            outBuf.limit(decInfo.offset + decInfo.size)
                            val pcm = ByteArray(decInfo.size)
                            outBuf.get(pcm)
                            feedEncoder(pcm, decInfo.presentationTimeUs)
                        }
                        val eos = (decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        decoder.releaseOutputBuffer(outIdx, false)

                        val now = System.currentTimeMillis()
                        if (durationUs > 0L && now - lastProgressMs >= 80L) {
                            lastProgressMs = now
                            val frac = (decInfo.presentationTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0.05f, 0.94f)
                            onProgress(frac, "Encoding M4A audio...")
                        }
                        if (eos) {
                            decodeDone = true
                        }
                    }
                }
            }

            val enc = ensureEncoderStarted()
            val eosInIdx = enc.dequeueInputBuffer(CODEC_TIMEOUT_US)
            if (eosInIdx >= 0) {
                enc.queueInputBuffer(eosInIdx, 0, 0, lastEncPts + 1L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            }
            drainEncoder(enc, endOfStream = true)
        } finally {
            runCatching { decoder.stop() }
            runCatching { decoder.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            if (muxStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
        }
    }

    private suspend fun decodeAudioToWav(
        extractor: MediaExtractor,
        inputFormat: MediaFormat,
        sourceMime: String,
        tempFile: File,
        durationUs: Long,
        onProgress: (Float, String) -> Unit
    ) {
        var actualSampleRate = inputFormat.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44_100)
        var actualChannels = inputFormat.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2)
        val decoder = MediaCodec.createDecoderByType(sourceMime)
        var pcmBytesWritten = 0L

        FileOutputStream(tempFile).use { fos ->
            fos.write(ByteArray(44)) // reserve RIFF/WAVE header

            try {
                decoder.configure(inputFormat, null, null, 0)
                decoder.start()

                val decInfo = MediaCodec.BufferInfo()
                var inputDone = false
                var decodeDone = false
                var lastProgressMs = 0L

                while (!decodeDone) {
                    currentCoroutineContext().ensureActive()
                    if (!inputDone) {
                        val inIdx = decoder.dequeueInputBuffer(CODEC_TIMEOUT_US)
                        if (inIdx >= 0) {
                            val inBuf = decoder.getInputBuffer(inIdx)!!
                            val size = extractor.readSampleData(inBuf, 0)
                            if (size < 0) {
                                decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val pts = extractor.sampleTime.coerceAtLeast(0L)
                                decoder.queueInputBuffer(inIdx, 0, size, pts, 0)
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = decoder.dequeueOutputBuffer(decInfo, CODEC_TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val fmt = decoder.outputFormat
                            actualSampleRate = fmt.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, actualSampleRate)
                            actualChannels = fmt.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, actualChannels)
                        }
                        outIdx >= 0 -> {
                            val outBuf = decoder.getOutputBuffer(outIdx)
                            if (outBuf != null && decInfo.size > 0) {
                                outBuf.position(decInfo.offset)
                                outBuf.limit(decInfo.offset + decInfo.size)
                                val chunk = ByteArray(decInfo.size)
                                outBuf.get(chunk)
                                fos.write(chunk)
                                pcmBytesWritten += chunk.size
                            }
                            val eos = (decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            decoder.releaseOutputBuffer(outIdx, false)

                            val now = System.currentTimeMillis()
                            if (durationUs > 0L && now - lastProgressMs >= 80L) {
                                lastProgressMs = now
                                val frac = (decInfo.presentationTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0.05f, 0.94f)
                                onProgress(frac, "Writing lossless WAV...")
                            }
                            if (eos) {
                                decodeDone = true
                            }
                        }
                    }
                }
                fos.flush()
            } finally {
                runCatching { decoder.stop() }
                runCatching { decoder.release() }
            }
        }

        val header = buildWavHeader(
            pcmDataSize = pcmBytesWritten,
            sampleRate = actualSampleRate,
            channels = actualChannels,
            bitsPerSample = 16
        )
        RandomAccessFile(tempFile, "rw").use { raf ->
            raf.seek(0L)
            raf.write(header)
        }
    }

    private fun exportAudioToLibrary(
        context: Context,
        tempFile: File,
        cleanBaseName: String,
        format: AudioExtractFormat,
        durationMs: Long
    ): ConvertedAudioResult {
        val displayName = "$cleanBaseName.${format.extension}"
        val fileSize = tempFile.length().coerceAtLeast(0L)
        val nowSec = System.currentTimeMillis() / 1000L

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Audio.Media.TITLE, cleanBaseName)
                put(MediaStore.Audio.Media.ARTIST, "Extracted from Video")
                put(MediaStore.Audio.Media.ALBUM, "ABIR PLAYER")
                put(MediaStore.Audio.Media.MIME_TYPE, format.mimeType)
                if (durationMs > 0L) {
                    put(MediaStore.Audio.Media.DURATION, durationMs)
                }
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/ABIR PLAYER")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val insertedUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            if (insertedUri != null) {
                resolver.openOutputStream(insertedUri)?.use { out ->
                    tempFile.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Unable to write to Music folder.")
                values.clear()
                values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                resolver.update(insertedUri, values, null, null)

                val mediaId = runCatching { ContentUris.parseId(insertedUri) }.getOrDefault(insertedUri.hashCode().toLong())
                val track = AudioTrack(
                    id = mediaId,
                    uri = insertedUri.toString(),
                    title = cleanBaseName,
                    artist = "Extracted from Video",
                    album = "ABIR PLAYER",
                    albumId = -1L,
                    durationMs = durationMs,
                    mimeType = format.mimeType,
                    sizeBytes = fileSize,
                    dateAddedSec = nowSec,
                    artworkUri = buildAudioArtworkUri(
                        trackUri = insertedUri.toString(),
                        albumId = -1L,
                        album = "ABIR PLAYER",
                        folder = "ABIR PLAYER"
                    ),
                    folderName = "ABIR PLAYER",
                    formatBadge = format.extension.uppercase()
                )
                return ConvertedAudioResult(
                    outputUri = insertedUri.toString(),
                    displayName = displayName,
                    format = format,
                    durationMs = durationMs,
                    sizeBytes = fileSize,
                    savedLocationLabel = "Music/ABIR PLAYER/$displayName",
                    track = track
                )
            }
        }

        val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "ABIR_PLAYER").apply { mkdirs() }
        val destFile = resolveUniqueFile(outDir, cleanBaseName, format.extension)
        tempFile.inputStream().use { input ->
            FileOutputStream(destFile).use { out -> input.copyTo(out) }
        }
        MediaScannerConnection.scanFile(
            context,
            arrayOf(destFile.absolutePath),
            arrayOf(format.mimeType),
            null
        )
        val outUri = Uri.fromFile(destFile).toString()
        val track = AudioTrack(
            id = outUri.hashCode().toLong(),
            uri = outUri,
            title = destFile.nameWithoutExtension,
            artist = "Extracted from Video",
            album = "ABIR PLAYER",
            albumId = -1L,
            durationMs = durationMs,
            mimeType = format.mimeType,
            sizeBytes = fileSize,
            dateAddedSec = nowSec,
            artworkUri = buildAudioArtworkUri(
                trackUri = outUri,
                albumId = -1L,
                album = "ABIR PLAYER",
                folder = "ABIR PLAYER"
            ),
            folderName = "ABIR PLAYER",
            formatBadge = format.extension.uppercase()
        )
        return ConvertedAudioResult(
            outputUri = outUri,
            displayName = destFile.name,
            format = format,
            durationMs = durationMs,
            sizeBytes = fileSize,
            savedLocationLabel = "ABIR_PLAYER/${destFile.name}",
            track = track
        )
    }

    private fun resolveUniqueFile(dir: File, baseName: String, ext: String): File {
        var candidate = File(dir, "$baseName.$ext")
        var idx = 2
        while (candidate.exists()) {
            candidate = File(dir, "${baseName}_$idx.$ext")
            idx++
        }
        return candidate
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int? {
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/", ignoreCase = true)) {
                return i
            }
        }
        return null
    }

    private fun MediaFormat.getIntOrDefault(key: String, defaultValue: Int): Int {
        return if (containsKey(key)) getInteger(key).takeIf { it > 0 } ?: defaultValue else defaultValue
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
        }.getOrNull()
    }

    fun stripExtension(name: String): String {
        val clean = name.trim()
        val dot = clean.lastIndexOf('.')
        return if (dot > 0) clean.substring(0, dot) else clean
    }

    fun sanitizeFileTitle(raw: String): String {
        val stripped = stripExtension(raw)
        val safe = stripped.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        return safe.ifEmpty { "abir_audio_${System.currentTimeMillis() % 10000}" }
    }

    fun buildWavHeader(
        pcmDataSize: Long,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int = 16
    ): ByteArray {
        val safeSampleRate = sampleRate.coerceAtLeast(8000)
        val safeChannels = channels.coerceIn(1, 8)
        val byteRate = safeSampleRate.toLong() * safeChannels * (bitsPerSample / 8)
        val blockAlign = (safeChannels * (bitsPerSample / 8)).toShort()
        val totalDataLen = (pcmDataSize + 36L).coerceAtMost(0xFFFFFFFFL).toInt()
        val audioLen = pcmDataSize.coerceAtMost(0xFFFFFFFFL).toInt()

        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put('R'.code.toByte())
            put('I'.code.toByte())
            put('F'.code.toByte())
            put('F'.code.toByte())
            putInt(totalDataLen)
            put('W'.code.toByte())
            put('A'.code.toByte())
            put('V'.code.toByte())
            put('E'.code.toByte())
            put('f'.code.toByte())
            put('m'.code.toByte())
            put('t'.code.toByte())
            put(' '.code.toByte())
            putInt(16) // PCM subchunk size
            putShort(1) // PCM format = 1
            putShort(safeChannels.toShort())
            putInt(safeSampleRate)
            putInt(byteRate.toInt())
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put('d'.code.toByte())
            put('a'.code.toByte())
            put('t'.code.toByte())
            put('a'.code.toByte())
            putInt(audioLen)
        }.array()
    }
}

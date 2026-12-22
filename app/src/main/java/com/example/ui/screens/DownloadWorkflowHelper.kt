package com.example.ui.screens

import com.example.model.DownloadMediaType
import com.example.model.DownloadOption
import java.util.Locale

private val BITRATE_REGEX = Regex("""(\d+)\s*kbps""", RegexOption.IGNORE_CASE)
private val RESOLUTION_REGEX = Regex("""(\d{3,4}p|\b4K\b|\b2K\b|\b8K\b)""", RegexOption.IGNORE_CASE)

/**
 * Normalizes a container/extension string into an uppercase display badge (e.g. "MP3", "M4A", "MP4", "WebM").
 */
internal fun normalizeFormatLabel(ext: String): String {
    val clean = ext.trim().lowercase(Locale.ROOT)
    return when (clean) {
        "webm" -> "WebM"
        "mkv" -> "MKV"
        "mp4" -> "MP4"
        "mp3" -> "MP3"
        "m4a" -> "M4A"
        "aac" -> "AAC"
        "flac" -> "FLAC"
        "ogg", "oga" -> "OGG"
        "wav" -> "WAV"
        "opus" -> "OPUS"
        "" -> "MEDIA"
        else -> clean.uppercase(Locale.US)
    }
}

internal fun extractAudioFormats(options: List<DownloadOption>): List<String> =
    options
        .asSequence()
        .filter { it.mediaType == DownloadMediaType.AUDIO }
        .map { normalizeFormatLabel(it.ext) }
        .distinct()
        .toList()

internal fun extractVideoFormats(options: List<DownloadOption>): List<String> =
    options
        .asSequence()
        .filter { it.mediaType != DownloadMediaType.AUDIO }
        .map { normalizeFormatLabel(it.ext) }
        .distinct()
        .toList()

internal fun filterAudioOptions(
    options: List<DownloadOption>,
    formatLabel: String?
): List<DownloadOption> {
    val audioOnly = options.filter { it.mediaType == DownloadMediaType.AUDIO }
    if (formatLabel.isNullOrBlank()) return audioOnly
    return audioOnly.filter { normalizeFormatLabel(it.ext).equals(formatLabel, ignoreCase = true) }
}

internal fun filterVideoOptions(
    options: List<DownloadOption>,
    formatLabel: String?
): List<DownloadOption> {
    val videoOnly = options.filter { it.mediaType != DownloadMediaType.AUDIO }
    if (formatLabel.isNullOrBlank()) return videoOnly
    return videoOnly.filter { normalizeFormatLabel(it.ext).equals(formatLabel, ignoreCase = true) }
}

/**
 * Produces a concise Audio quality label (e.g. "128 kbps", "320 kbps", or "Standard").
 * Never includes video resolutions.
 */
internal fun audioQualityLabel(option: DownloadOption): String {
    val match = BITRATE_REGEX.find(option.label)
    if (match != null) {
        return "${match.groupValues[1]} kbps"
    }
    val cleaned = option.label
        .replace(Regex("""\baudio\b""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\b${Regex.escape(option.ext)}\b""", RegexOption.IGNORE_CASE), "")
        .replace(RESOLUTION_REGEX, "")
        .replace(Regex("""\s{2,}"""), " ")
        .trim()
    return cleaned.ifBlank { "Source" }
}

/**
 * Produces a concise Video resolution label (e.g. "360p", "720p", "1080p", "4K").
 * Never includes audio bitrates.
 */
internal fun videoResolutionLabel(option: DownloadOption): String {
    val match = RESOLUTION_REGEX.find(option.label)
    if (match != null) {
        return match.groupValues[1]
    }
    val cleaned = option.label
        .replace(BITRATE_REGEX, "")
        .replace(Regex("""\b${Regex.escape(option.ext)}\b""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\bvideo\b""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s{2,}"""), " ")
        .trim()
    return cleaned.ifBlank { "Source" }
}

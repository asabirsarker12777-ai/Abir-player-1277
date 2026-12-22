package com.example.ui.util

import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.data.download.YoutubeExtractor

/**
 * Pending confirmation prompt when user opens/shares an M3U/IPTV playlist.
 */
data class PendingM3uImport(
    val uri: Uri? = null,
    val url: String? = null,
    val suggestedName: String
)

/**
 * Pure classification helpers for external ACTION_VIEW, ACTION_SEND, and ACTION_SEND_MULTIPLE
 * intents so routing rules stay easy to test without Android framework mocks.
 */
object ExternalIntentHelper {

    val SUPPORTED_LIVE_STREAM_SCHEMES = setOf("rtsp", "rtsps", "rtmp", "rtmps", "mms")
    val SUPPORTED_NETWORK_STREAM_SCHEMES = setOf("http", "https", "rtsp", "rtsps", "rtmp", "rtmps", "mms")

    val AUDIO_EXTENSIONS = setOf(".mp3", ".m4a", ".aac", ".flac", ".wav", ".ogg", ".opus", ".wma")
    val VIDEO_EXTENSIONS = setOf(".mp4", ".mkv", ".webm", ".mov", ".avi", ".3gp", ".m4v", ".ts", ".flv")
    val STREAM_EXTENSIONS = setOf(".m3u8", ".mpd", ".flv")
    val M3U_EXTENSIONS = setOf(".m3u", ".m3u8")
    val M3U_MIME_TYPES = setOf(
        "audio/x-mpegurl",
        "audio/mpegurl",
        "application/x-mpegurl",
        "application/vnd.apple.mpegurl"
    )
    val DASH_MIME_TYPES = setOf("application/dash+xml")

    fun cleanPathLower(rawUrl: String): String {
        return rawUrl.trim()
            .substringBefore('#')
            .substringBefore('?')
            .lowercase()
    }

    fun hasExtension(rawUrl: String, extensions: Set<String>): Boolean {
        val clean = cleanPathLower(rawUrl)
        return extensions.any { clean.endsWith(it) }
    }

    fun isLiveStreamScheme(scheme: String?): Boolean {
        return scheme?.lowercase() in SUPPORTED_LIVE_STREAM_SCHEMES
    }

    fun isSupportedStreamScheme(scheme: String?): Boolean {
        return scheme?.lowercase() in SUPPORTED_NETWORK_STREAM_SCHEMES
    }

    fun isAudioMimeOrExt(rawUrl: String, mimeType: String?): Boolean {
        val mime = mimeType?.lowercase().orEmpty()
        if (mime in M3U_MIME_TYPES) return false
        return mime.startsWith("audio/") || (mime.isEmpty() && hasExtension(rawUrl, AUDIO_EXTENSIONS))
    }

    fun isVideoMimeOrExt(rawUrl: String, mimeType: String?): Boolean {
        val mime = mimeType?.lowercase().orEmpty()
        return mime.startsWith("video/") || hasExtension(rawUrl, VIDEO_EXTENSIONS)
    }

    fun isM3uMimeOrExt(rawUrl: String, mimeType: String?): Boolean {
        val mime = mimeType?.lowercase().orEmpty()
        return mime in M3U_MIME_TYPES || hasExtension(rawUrl, M3U_EXTENSIONS)
    }

    fun isPureM3uExtension(rawUrl: String, mimeType: String?): Boolean {
        val mime = mimeType?.lowercase().orEmpty()
        val clean = cleanPathLower(rawUrl)
        return clean.endsWith(".m3u") ||
            mime == "audio/x-mpegurl" ||
            mime == "audio/mpegurl" ||
            mime == "application/x-mpegurl"
    }

    /**
     * Returns true when an http(s) URL points directly to a playable media file or adaptive stream
     * (excluding YouTube watch/shorts pages which belong in the Downloader flow).
     */
    fun isDirectMediaUrl(rawUrl: String, mimeType: String? = null): Boolean {
        val trimmed = rawUrl.trim()
        val lower = trimmed.lowercase()
        val scheme = lower.substringBefore("://", missingDelimiterValue = "")
        if (isLiveStreamScheme(scheme)) return true
        if (scheme != "http" && scheme != "https") return false
        if (YoutubeExtractor.isYoutubeUrl(trimmed)) return false

        val mime = mimeType?.lowercase().orEmpty()
        if (mime.startsWith("video/") || mime.startsWith("audio/") ||
            mime in M3U_MIME_TYPES || mime in DASH_MIME_TYPES
        ) {
            return true
        }
        return hasExtension(trimmed, VIDEO_EXTENSIONS) ||
            hasExtension(trimmed, AUDIO_EXTENSIONS) ||
            hasExtension(trimmed, STREAM_EXTENSIONS) ||
            hasExtension(trimmed, M3U_EXTENSIONS)
    }

    /**
     * Distinguishes an IPTV / multi-channel M3U playlist (which should ask "Import this playlist to Network?")
     * from a single HLS streaming manifest (.m3u8 with #EXT-X-TARGETDURATION / #EXT-X-STREAM-INF / .ts segments).
     */
    fun isIptvPlaylistText(text: String): Boolean {
        if (text.isBlank()) return false
        val upper = text.uppercase()
        // Single adaptive HLS master or media playlist markers -> play directly as stream!
        val isHlsManifest = upper.contains("#EXT-X-STREAM-INF") ||
            upper.contains("#EXT-X-TARGETDURATION") ||
            upper.contains("#EXT-X-MEDIA-SEQUENCE") ||
            upper.contains("#EXT-X-ENDLIST")
        if (isHlsManifest) return false
        return upper.contains("#EXTINF")
    }

    fun deriveFriendlyName(raw: String, fallback: String = "Playlist"): String {
        val cleaned = raw
            .substringBefore('#')
            .substringBefore('?')
            .substringAfterLast('/')
            .substringBeforeLast('.')
            .trim()
        return cleaned.takeIf { it.isNotBlank() } ?: fallback
    }

    fun extractSharedStreamUris(intent: Intent): List<Uri> {
        return when (intent.action) {
            Intent.ACTION_SEND -> {
                val single: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                listOfNotNull(single)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val multiple: ArrayList<Uri>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                multiple?.filterNotNull().orEmpty()
            }
            else -> emptyList()
        }
    }
}

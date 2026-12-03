package com.example.model

import androidx.compose.runtime.Immutable

enum class AppThemeMode(val label: String) {
    DARK("Dark"),
    WHITE("White"),
    SYSTEM("System")
}

enum class AccentPreset(val label: String, val colorHex: Long, val dimHex: Long) {
    RED("Red", 0xFFFF1E38, 0xFFD10F27),
    EMERALD("Emerald", 0xFF00D69A, 0xFF00A375),
    BLUE("Blue", 0xFF2E8BFF, 0xFF1868D6),
    AMBER("Amber", 0xFFFFAB00, 0xFFD48B00),
    VIOLET("Violet", 0xFFA855F7, 0xFF8333D4)
}

enum class PlaybackEngine(val label: String) {
    AUTO("Auto"),
    EXOPLAYER("Media3"),
    LIBVLC("RTSP TCP")
}

enum class StreamProtocol(val badge: String) {
    HTTP("HTTP"),
    HTTPS("HTTPS"),
    HLS("HLS / M3U8"),
    DASH("MPEG-DASH"),
    RTSP("RTSP"),
    RTMP("RTMP"),
    OTHER("STREAM");

    companion object {
        fun detect(url: String): StreamProtocol {
            val lower = url.trim().lowercase()
            return when {
                lower.startsWith("rtmp://") || lower.startsWith("rtmps://") -> RTMP
                lower.startsWith("rtsp://") || lower.startsWith("rtsps://") -> RTSP
                lower.contains(".mpd") || lower.contains("format=mpd") -> DASH
                lower.contains(".m3u8") || lower.contains("m3u8") -> HLS
                lower.startsWith("https://") -> HTTPS
                lower.startsWith("http://") -> HTTP
                else -> OTHER
            }
        }
    }
}

enum class RepeatModeOption {
    OFF,
    ALL,
    ONE
}

@Immutable
data class AudioTrack(
    val id: Long,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val mimeType: String,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val artworkUri: String?,
    val folderName: String,
    val formatBadge: String
)

@Immutable
data class AlbumSummary(
    val albumId: Long,
    val name: String,
    val artist: String,
    val artworkUri: String?,
    val trackCount: Int
)

@Immutable
data class ArtistSummary(
    val name: String,
    val trackCount: Int,
    val albumCount: Int
)

@Immutable
data class VideoItem(
    val id: Long,
    val uri: String,
    val title: String,
    val folderName: String,
    val bucketId: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val mimeType: String,
    val resumePositionMs: Long = 0L
)

@Immutable
data class VideoFolderSummary(
    val bucketId: String,
    val name: String,
    val videoCount: Int
)

@Immutable
data class ActiveVideoRequest(
    val uri: String,
    val title: String,
    val subtitleUri: String? = null,
    val isNetworkStream: Boolean = false,
    val preferredEngine: PlaybackEngine = PlaybackEngine.AUTO,
    val startPositionMs: Long = 0L,
    val userAgent: String? = null,
    val referrer: String? = null
)

@Immutable
data class AudioPlaybackState(
    val currentTrack: AudioTrack? = null,
    val queue: List<AudioTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val isBackgroundVideo: Boolean = false,
    val isBackgroundVideoStream: Boolean = false,
    val playbackError: String? = null
)

enum class DownloadMediaType(val label: String) {
    MP4("MP4 Video"),
    AUDIO("Audio")
}

enum class DownloadStatus(val label: String) {
    QUEUED("Queued"),
    DOWNLOADING("Downloading"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELED("Canceled")
}

@Immutable
data class DownloadOption(
    val id: String,
    val label: String,
    val mediaType: DownloadMediaType,
    val downloadUrl: String?,
    val mimeType: String,
    val sizeBytes: Long = -1L,
    val isAuthorized: Boolean
)

@Immutable
data class InspectedMediaInfo(
    val originalUrl: String,
    val isYouTubeLink: Boolean,
    val videoId: String?,
    val title: String,
    val author: String,
    val thumbnailUrl: String?,
    val resolutionLabel: String?,
    val isAuthorizedForDownload: Boolean,
    val authorizationNote: String?,
    val options: List<DownloadOption>
)

enum class SortField(val label: String) {
    NAME("Name"),
    DATE("Date"),
    SIZE("Size"),
    DURATION("Duration")
}

@Immutable
data class MediaSortOption(
    val field: SortField = SortField.NAME,
    val ascending: Boolean = true
)

enum class AudioOutputType(val label: String) {
    AUTO("System Default"),
    SPEAKER("Phone Speaker"),
    BLUETOOTH("Bluetooth"),
    WIRED("Wired Headphone")
}

@Immutable
data class AudioOutputDevice(
    val id: Int,
    val name: String,
    val type: AudioOutputType
)

@Immutable
data class MediaTrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String? = null,
    val bitrate: Int = 0,
    val resolution: String? = null,
    val isSelected: Boolean = false,
    val isSupported: Boolean = true
)

@Immutable
data class VideoTechnicalInfo(
    val title: String,
    val resolution: String,
    val fps: String,
    val videoCodec: String,
    val videoBitrate: String,
    val audioCodec: String,
    val audioChannels: String,
    val durationMs: Long,
    val containerMime: String,
    val sourceUri: String
)

@Immutable
data class SleepTimerState(
    val isActive: Boolean = false,
    val remainingMs: Long = 0L,
    val stopAtEndOfTrack: Boolean = false
)


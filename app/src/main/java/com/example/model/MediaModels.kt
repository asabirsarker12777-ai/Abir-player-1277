package com.example.model

import androidx.compose.runtime.Immutable

enum class AppThemeMode(val label: String) {
    DARK("Dark"),
    WHITE("White"),
    SYSTEM("System")
}

enum class AccentPreset(val label: String, val colorHex: Long, val dimHex: Long) {
    MONOCHROME_GLOW("Liquid Glow", 0xFFFFFFFF, 0xFF0A0B10),
    TEAL("Minimal Teal", 0xFF14B8A6, 0xFF0D9488),
    VIOLET("Soft Violet", 0xFF8B5CF6, 0xFF6D28D9),
    CYAN("Electric Cyan", 0xFF22D3EE, 0xFF0891B2),
    RED("Crimson", 0xFFFF1E38, 0xFFD10F27),
    ROYAL_BLUE("Royal Indigo", 0xFF5B3DE8, 0xFF4228BA),
    EMERALD("Emerald", 0xFF00D69A, 0xFF00A375),
    BLUE("Electric Blue", 0xFF2E8BFF, 0xFF1868D6),
    AMBER("Amber", 0xFFFFAB00, 0xFFD48B00)
}

enum class BackgroundPreset(
    val label: String,
    val darkStartHex: Long,
    val darkMidHex: Long,
    val darkEndHex: Long,
    val lightStartHex: Long,
    val lightMidHex: Long,
    val lightEndHex: Long
) {
    MIDNIGHT_SLATE(
        label = "Lavender & Dark",
        darkStartHex = 0xFF0D0F14,
        darkMidHex = 0xFF13161E,
        darkEndHex = 0xFF0D0F14,
        lightStartHex = 0xFFF4F1FA,
        lightMidHex = 0xFFEDE8F6,
        lightEndHex = 0xFFFFFFFF
    ),
    OBSIDIAN_BLACK(
        label = "Obsidian OLED",
        darkStartHex = 0xFF000000,
        darkMidHex = 0xFF05060A,
        darkEndHex = 0xFF090B10,
        lightStartHex = 0xFFECEFF6,
        lightMidHex = 0xFFE3E8F4,
        lightEndHex = 0xFFF3F6FC
    ),
    PREMIUM_DARK_BLUE(
        label = "Dark Blue",
        darkStartHex = 0xFF040B22,
        darkMidHex = 0xFF0A1D52,
        darkEndHex = 0xFF153482,
        lightStartHex = 0xFFECF3FF,
        lightMidHex = 0xFFDCEAFF,
        lightEndHex = 0xFFF2ECFF
    ),
    ROYAL_INDIGO(
        label = "Royal Violet",
        darkStartHex = 0xFF21147D,
        darkMidHex = 0xFF3320B5,
        darkEndHex = 0xFF4B32E0,
        lightStartHex = 0xFFEAE8FF,
        lightMidHex = 0xFFF3ECFF,
        lightEndHex = 0xFFFDEBF3
    ),
    PASTEL_MIST(
        label = "Pastel Aura",
        darkStartHex = 0xFF141B42,
        darkMidHex = 0xFF261E5C,
        darkEndHex = 0xFF3D1D4C,
        lightStartHex = 0xFFE8F1FF,
        lightMidHex = 0xFFF3ECFF,
        lightEndHex = 0xFFFDEBF3
    ),
    SAPPHIRE_OCEAN(
        label = "Ocean Blue",
        darkStartHex = 0xFF041428,
        darkMidHex = 0xFF082D54,
        darkEndHex = 0xFF0E4B7D,
        lightStartHex = 0xFFE5F6FF,
        lightMidHex = 0xFFD9EEFF,
        lightEndHex = 0xFFE8FCFF
    ),
    AURORA_TEAL(
        label = "Aurora Teal",
        darkStartHex = 0xFF031A1D,
        darkMidHex = 0xFF063842,
        darkEndHex = 0xFF0E535E,
        lightStartHex = 0xFFE6FFF9,
        lightMidHex = 0xFFD9FAF4,
        lightEndHex = 0xFFECF6FF
    ),
    CRIMSON_VELVET(
        label = "Crimson Night",
        darkStartHex = 0xFF1A050D,
        darkMidHex = 0xFF33091B,
        darkEndHex = 0xFF4F0E29,
        lightStartHex = 0xFFFFEEF2,
        lightMidHex = 0xFFFFE5EE,
        lightEndHex = 0xFFF8EBFF
    )
}

enum class PrivateLockType(val label: String) {
    PIN("Number PIN"),
    PATTERN("Pattern"),
    ALPHANUMERIC("Password")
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
    MMS("MMS"),
    OTHER("STREAM");

    companion object {
        fun detect(url: String): StreamProtocol {
            val lower = url.trim().lowercase()
            return when {
                lower.startsWith("mms://") -> MMS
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
data class MusicFolderSummary(
    val name: String,
    val trackCount: Int,
    val artworkUri: String?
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
    val bufferedPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val isBackgroundVideo: Boolean = false,
    val isBackgroundVideoStream: Boolean = false,
    val playbackError: String? = null
)

enum class DynamicIslandMode(val label: String) {
    SHOW_WHILE_PLAYING("Show while playing"),
    TRACK_CHANGE_ONLY("Only when the track changes")
}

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
data class AudioTrackOption(
    val id: String,
    val label: String,
    val language: String,
    val isOriginal: Boolean,
    val url: String,
    val ext: String = "m4a",
    val mimeType: String = "audio/mp4"
)

@Immutable
data class DownloadOption(
    val id: String,
    val label: String,
    val mediaType: DownloadMediaType,
    val formatId: String,
    val ext: String,
    val mimeType: String,
    val downloadUrl: String? = null,
    val sizeBytes: Long = -1L,
    val audioUrl: String? = null,
    val audioTracks: List<AudioTrackOption> = emptyList()
)

@Immutable
data class InspectedMediaInfo(
    val originalUrl: String,
    val title: String,
    val author: String,
    val thumbnailUrl: String?,
    val durationLabel: String?,
    val options: List<DownloadOption>,
    val audioTracks: List<AudioTrackOption> = emptyList()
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

@Immutable
data class EqualizerBandUi(
    val bandIndex: Int,
    val centerFreqHz: Int,
    val levelMb: Int
)

@Immutable
data class EqualizerUiState(
    val isSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val bands: List<EqualizerBandUi> = emptyList(),
    val presetNames: List<String> = emptyList(),
    val currentPreset: Int = -1
)


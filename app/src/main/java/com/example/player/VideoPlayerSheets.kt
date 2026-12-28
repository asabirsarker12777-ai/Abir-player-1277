package com.example.player

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.model.ActiveVideoRequest
import com.example.model.MediaTrackOption
import com.example.model.VideoTechnicalInfo
import com.example.ui.components.AbirIcons
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration
import com.example.ui.util.formatResolutionBadge
import java.util.Locale

@OptIn(UnstableApi::class)
fun extractTrackOptions(tracks: Tracks, trackType: Int): List<MediaTrackOption> {
    val result = mutableListOf<MediaTrackOption>()
    tracks.groups.forEachIndexed { groupIndex, group ->
        if (group.type != trackType) return@forEachIndexed
        for (trackIndex in 0 until group.length) {
            val supported = group.isTrackSupported(trackIndex)
            val format = group.getTrackFormat(trackIndex)
            if (trackType == C.TRACK_TYPE_VIDEO && !supported && format.width <= 0 && format.height <= 0) {
                continue
            }
            val langCode = format.language?.takeIf { it.isNotBlank() && it != C.LANGUAGE_UNDETERMINED }
            val langDisplay = langCode?.let { code ->
                Locale.forLanguageTag(code).getDisplayLanguage(Locale.ENGLISH)
                    .takeIf { it.isNotBlank() && !it.equals(code, ignoreCase = true) }
                    ?: Locale(code).getDisplayLanguage(Locale.ENGLISH).takeIf { it.isNotBlank() }
                    ?: code.uppercase(Locale.ENGLISH)
            }

            val label = when (trackType) {
                C.TRACK_TYPE_AUDIO -> {
                    val base = format.label?.takeIf { it.isNotBlank() }
                        ?: langDisplay
                        ?: "Audio Track ${result.size + 1}"
                    val ch = when (format.channelCount) {
                        1 -> "Mono"
                        2 -> "Stereo"
                        6 -> "5.1"
                        8 -> "7.1"
                        in 3..99 -> "${format.channelCount}ch"
                        else -> null
                    }
                    val codec = format.sampleMimeType?.substringAfter('/')?.uppercase()
                        ?.takeIf { it.isNotBlank() && it != "UNKNOWN" }
                    val unsupportedTag = if (!supported) "Unsupported" else null
                    listOfNotNull(base, ch, codec, unsupportedTag).joinToString(" · ")
                }

                C.TRACK_TYPE_TEXT -> {
                    format.label?.takeIf { it.isNotBlank() }
                        ?: langDisplay
                        ?: "Subtitle ${result.size + 1}"
                }

                C.TRACK_TYPE_VIDEO -> {
                    val resBadge = formatResolutionBadge(format.width, format.height)
                    val res = if (format.width > 0 && format.height > 0 && resBadge != null) {
                        "$resBadge (${format.width}x${format.height})"
                    } else {
                        "Stream ${result.size + 1}"
                    }
                    val mbps = if (format.bitrate > 0) {
                        if (format.bitrate >= 1_000_000) {
                            String.format(Locale.US, "%.1f Mbps", format.bitrate / 1_000_000f)
                        } else {
                            "${format.bitrate / 1000} kbps"
                        }
                    } else null
                    listOfNotNull(res, mbps).joinToString(" · ")
                }

                else -> format.label ?: "Track ${result.size + 1}"
            }

            val resolution = if (format.width > 0 && format.height > 0) {
                "${format.width}x${format.height}"
            } else null

            result.add(
                MediaTrackOption(
                    groupIndex = groupIndex,
                    trackIndex = trackIndex,
                    label = label,
                    language = langDisplay,
                    bitrate = format.bitrate.coerceAtLeast(0),
                    resolution = resolution,
                    isSelected = group.isTrackSelected(trackIndex),
                    isSupported = supported
                )
            )
        }
    }
    return result
}

@OptIn(UnstableApi::class)
fun applyTrackSelection(
    player: ExoPlayer,
    trackType: Int,
    option: MediaTrackOption?
) {
    val builder = player.trackSelectionParameters.buildUpon()
    builder.clearOverridesOfType(trackType)
    if (option == null) {
        if (trackType == C.TRACK_TYPE_TEXT) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            builder.setTrackTypeDisabled(trackType, false)
            if (trackType == C.TRACK_TYPE_VIDEO) {
                builder.clearVideoSizeConstraints()
                builder.setMaxVideoBitrate(Int.MAX_VALUE)
            }
        }
    } else {
        builder.setTrackTypeDisabled(trackType, false)
        if (trackType == C.TRACK_TYPE_VIDEO) {
            builder.clearVideoSizeConstraints()
            builder.setMaxVideoBitrate(Int.MAX_VALUE)
        }
        if (trackType == C.TRACK_TYPE_AUDIO) {
            builder.setPreferredAudioLanguages()
            builder.setPreferredAudioRoleFlags(0)
        }
        if (trackType == C.TRACK_TYPE_TEXT) {
            builder.setPreferredTextLanguages()
            builder.setPreferredTextRoleFlags(0)
        }
        val group = player.currentTracks.groups.getOrNull(option.groupIndex)
            ?.takeIf { it.type == trackType && option.trackIndex in 0 until it.length }
            ?: player.currentTracks.groups.filter { it.type == trackType }
                .firstOrNull { g -> option.trackIndex in 0 until g.length }
        if (group != null && option.trackIndex in 0 until group.length) {
            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex)))
        }
    }
    player.trackSelectionParameters = builder.build()
}

@OptIn(UnstableApi::class)
fun buildVideoTechnicalInfo(
    context: Context,
    vFmt: androidx.media3.common.Format?,
    aFmt: androidx.media3.common.Format?,
    request: ActiveVideoRequest,
    durationMs: Long
): VideoTechnicalInfo {
    var width = vFmt?.width?.takeIf { it > 0 } ?: 0
    var height = vFmt?.height?.takeIf { it > 0 } ?: 0
    var fpsVal = vFmt?.frameRate?.takeIf { it > 0f } ?: 0f
    var bitrateVal = vFmt?.bitrate?.takeIf { it > 0 } ?: 0
    var mimeContainer = vFmt?.containerMimeType ?: vFmt?.sampleMimeType ?: ""
    var resolvedDuration = durationMs

    if (!request.isNetworkStream && (width == 0 || bitrateVal == 0 || fpsVal <= 0f)) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(request.uri))
            if (width == 0) {
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 0
            }
            if (height == 0) {
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 0
            }
            if (bitrateVal == 0) {
                bitrateVal = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                    ?.toIntOrNull() ?: 0
            }
            if (fpsVal <= 0f) {
                fpsVal = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)
                    ?.toFloatOrNull() ?: 0f
            }
            if (mimeContainer.isBlank()) {
                mimeContainer = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty()
            }
            if (resolvedDuration <= 0L) {
                resolvedDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
            }
        } catch (_: Throwable) {
        } finally {
            runCatching { retriever.release() }
        }
    }

    val resBadge = formatResolutionBadge(width, height)
    val resolutionText = if (width > 0 && height > 0 && resBadge != null) {
        "$resBadge (${width} x ${height})"
    } else {
        "Unknown"
    }
    val fpsText = if (fpsVal > 0f) String.format(Locale.US, "%.2f fps", fpsVal) else "Variable / Unknown"
    val videoCodecText = listOfNotNull(
        vFmt?.sampleMimeType?.substringAfter('/')?.uppercase(),
        vFmt?.codecs?.takeIf { it.isNotBlank() }
    ).distinct().joinToString(" · ").ifBlank { "Hardware / Auto" }

    val bitrateText = when {
        bitrateVal >= 1_000_000 -> String.format(Locale.US, "%.2f Mbps", bitrateVal / 1_000_000f)
        bitrateVal > 0 -> "${bitrateVal / 1000} kbps"
        else -> "Variable / Adaptive"
    }

    val audioCodecText = listOfNotNull(
        aFmt?.sampleMimeType?.substringAfter('/')?.uppercase(),
        aFmt?.sampleRate?.takeIf { it > 0 }?.let { "${it / 1000} kHz" }
    ).joinToString(" · ").ifBlank { "None / Unknown" }

    val audioChannelsText = when (aFmt?.channelCount ?: -1) {
        1 -> "Mono (1 ch)"
        2 -> "Stereo (2 ch)"
        6 -> "5.1 Surround (6 ch)"
        8 -> "7.1 Surround (8 ch)"
        in 3..99 -> "${aFmt?.channelCount} Channels"
        else -> "Unknown"
    }

    return VideoTechnicalInfo(
        title = request.title,
        resolution = resolutionText,
        fps = fpsText,
        videoCodec = videoCodecText,
        videoBitrate = bitrateText,
        audioCodec = audioCodecText,
        audioChannels = audioChannelsText,
        durationMs = resolvedDuration,
        containerMime = mimeContainer.ifBlank { if (request.isNetworkStream) "Network Stream" else "Video File" },
        sourceUri = request.uri
    )
}

@Composable
private fun resolveSheetAccent(): Color {
    val accent = LocalAbirPalette.current.accent
    val luminance = 0.299f * accent.red + 0.587f * accent.green + 0.114f * accent.blue
    return if (luminance < 0.35f) Color.White else accent
}

@Composable
fun AudioTrackSelectorDialog(
    tracks: List<MediaTrackOption>,
    preferSoftwareAudio: Boolean,
    onToggleSoftwareAudio: (Boolean) -> Unit,
    onSelect: (MediaTrackOption) -> Unit,
    onDismiss: () -> Unit
) {
    val hudAccent = resolveSheetAccent()
    com.example.ui.components.LiquidGlassDialogFrame(
        title = "Audio Track",
        headerIcon = AbirIcons.Audiotrack,
        forceDarkGlass = true,
        maxHeightFraction = 0.85f,
        onDismiss = onDismiss,
        bottomButtons = {
            com.example.ui.components.GlassDialogPillButton(
                text = "Close",
                forceDarkGlass = true,
                onClick = onDismiss
            )
        }
    ) {
        com.example.ui.components.GlassDialogOptionRow(
            onClick = { onToggleSoftwareAudio(!preferSoftwareAudio) },
            selected = preferSoftwareAudio,
            forceDarkGlass = true,
            modifier = Modifier.testTag("audio_sw_decoder_toggle")
        ) {
            Icon(
                imageVector = AbirIcons.Tune,
                contentDescription = null,
                tint = if (preferSoftwareAudio) hudAccent else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (preferSoftwareAudio) "SW Audio Decoder (FFmpeg)" else "Auto Audio Decoder",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = if (preferSoftwareAudio) "Software PCM decoding active" else "Tap if stream has no sound",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
            if (preferSoftwareAudio) {
                Icon(
                    imageVector = AbirIcons.Check,
                    contentDescription = "Active",
                    tint = hudAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (tracks.isEmpty()) {
            Text(
                text = "Single default audio track",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.padding(vertical = 6.dp)
            )
        } else {
            tracks.forEach { opt ->
                com.example.ui.components.GlassDialogOptionRow(
                    onClick = {
                        onSelect(opt)
                        onDismiss()
                    },
                    selected = opt.isSelected,
                    forceDarkGlass = true
                ) {
                    Icon(
                        imageVector = AbirIcons.Audiotrack,
                        contentDescription = null,
                        tint = if (opt.isSelected) hudAccent else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = opt.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    if (opt.isSelected) {
                        Icon(
                            imageVector = AbirIcons.Check,
                            contentDescription = "Selected",
                            tint = hudAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubtitleSelectorDialog(
    tracks: List<MediaTrackOption>,
    subtitlesEnabled: Boolean,
    externalCount: Int,
    onSelectTrack: (MediaTrackOption?) -> Unit,
    onAddExternalSubtitle: () -> Unit,
    onDismiss: () -> Unit
) {
    val hudAccent = resolveSheetAccent()
    com.example.ui.components.LiquidGlassDialogFrame(
        title = "Subtitles",
        headerIcon = AbirIcons.Subtitles,
        forceDarkGlass = true,
        maxHeightFraction = 0.85f,
        onDismiss = onDismiss,
        bottomButtons = {
            com.example.ui.components.GlassDialogPillButton(
                text = "Close",
                forceDarkGlass = true,
                onClick = onDismiss
            )
        }
    ) {
        com.example.ui.components.GlassDialogOptionRow(
            onClick = {
                onSelectTrack(null)
                onDismiss()
            },
            selected = !subtitlesEnabled,
            forceDarkGlass = true
        ) {
            Icon(
                imageVector = AbirIcons.ClosedCaptionDisabled,
                contentDescription = null,
                tint = if (!subtitlesEnabled) hudAccent else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Off",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            if (!subtitlesEnabled) {
                Icon(AbirIcons.Check, contentDescription = "Selected", tint = hudAccent)
            }
        }

        tracks.forEach { opt ->
            val selected = subtitlesEnabled && opt.isSelected
            com.example.ui.components.GlassDialogOptionRow(
                onClick = {
                    onSelectTrack(opt)
                    onDismiss()
                },
                selected = selected,
                forceDarkGlass = true
            ) {
                Icon(
                    imageVector = AbirIcons.Subtitles,
                    contentDescription = null,
                    tint = if (selected) hudAccent else Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = opt.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(AbirIcons.Check, contentDescription = "Selected", tint = hudAccent)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        com.example.ui.components.GlassDialogPillButton(
            text = if (externalCount > 0) "Add Subtitle ($externalCount added)" else "Add Subtitle File",
            icon = AbirIcons.Add,
            primary = true,
            forceDarkGlass = true,
            onClick = {
                onDismiss()
                onAddExternalSubtitle()
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("video_add_subtitle_file")
        )
    }
}

@Composable
fun StreamQualityDialog(
    qualities: List<MediaTrackOption>,
    isAuto: Boolean,
    onSelectQuality: (MediaTrackOption?) -> Unit,
    onDismiss: () -> Unit
) {
    val hudAccent = resolveSheetAccent()
    com.example.ui.components.LiquidGlassDialogFrame(
        title = "Stream Quality",
        headerIcon = AbirIcons.Tune,
        forceDarkGlass = true,
        maxHeightFraction = 0.85f,
        onDismiss = onDismiss,
        bottomButtons = {
            com.example.ui.components.GlassDialogPillButton(
                text = "Close",
                forceDarkGlass = true,
                onClick = onDismiss
            )
        }
    ) {
        com.example.ui.components.GlassDialogOptionRow(
            onClick = {
                onSelectQuality(null)
                onDismiss()
            },
            selected = isAuto,
            forceDarkGlass = true
        ) {
            Icon(
                imageVector = AbirIcons.Tune,
                contentDescription = null,
                tint = if (isAuto) hudAccent else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Auto (Adaptive)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            if (isAuto) {
                Icon(AbirIcons.Check, contentDescription = "Selected", tint = hudAccent)
            }
        }

        qualities.forEach { opt ->
            val selected = !isAuto && opt.isSelected
            com.example.ui.components.GlassDialogOptionRow(
                onClick = {
                    onSelectQuality(opt)
                    onDismiss()
                },
                selected = selected,
                forceDarkGlass = true
            ) {
                Text(
                    text = opt.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(AbirIcons.Check, contentDescription = "Selected", tint = hudAccent)
                }
            }
        }
    }
}

@Composable
fun VideoInfoDialog(
    info: VideoTechnicalInfo,
    onDismiss: () -> Unit
) {
    val rows = listOf(
        "Title" to info.title,
        "Resolution" to info.resolution,
        "Frame Rate" to info.fps,
        "Video Codec" to info.videoCodec,
        "Bitrate" to info.videoBitrate,
        "Audio Codec" to info.audioCodec,
        "Audio Channels" to info.audioChannels,
        "Duration" to if (info.durationMs > 0L) formatDuration(info.durationMs) else "LIVE / Stream",
        "Format" to info.containerMime
    )

    com.example.ui.components.LiquidGlassDialogFrame(
        title = "Video Information",
        headerIcon = AbirIcons.Info,
        forceDarkGlass = true,
        maxHeightFraction = 0.85f,
        onDismiss = onDismiss,
        bottomButtons = {
            com.example.ui.components.GlassDialogPillButton(
                text = "Close",
                forceDarkGlass = true,
                onClick = onDismiss
            )
        }
    ) {
        rows.forEach { (label, value) ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.09f),
                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

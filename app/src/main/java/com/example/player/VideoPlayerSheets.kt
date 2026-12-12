package com.example.player

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
fun AudioTrackSelectorDialog(
    tracks: List<MediaTrackOption>,
    preferSoftwareAudio: Boolean,
    onToggleSoftwareAudio: (Boolean) -> Unit,
    onSelect: (MediaTrackOption) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.glassSurfaceElevated,
        title = { Text("Audio Track", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { onToggleSoftwareAudio(!preferSoftwareAudio) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (preferSoftwareAudio) palette.accentContainer else palette.glassSurface,
                    border = BorderStroke(
                        1.dp,
                        if (preferSoftwareAudio) palette.accent else palette.glassBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("audio_sw_decoder_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AbirIcons.Tune,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (preferSoftwareAudio) "SW Audio Decoder (FFmpeg)" else "Auto Audio Decoder",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (preferSoftwareAudio) palette.accent else palette.textPrimary
                            )
                            Text(
                                text = if (preferSoftwareAudio) "Software PCM decoding active" else "Tap if stream has no sound",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        if (preferSoftwareAudio) {
                            Icon(
                                imageVector = AbirIcons.Check,
                                contentDescription = "Active",
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (tracks.isEmpty()) {
                    Text(
                        text = "Single default audio track",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    )
                } else {
                    tracks.forEach { opt ->
                        Surface(
                            onClick = {
                                onSelect(opt)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (opt.isSelected) palette.accentContainer else palette.glassSurface,
                            border = BorderStroke(
                                1.dp,
                                if (opt.isSelected) palette.accent else palette.glassBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Audiotrack,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (opt.isSelected) palette.accent else palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (opt.isSelected) {
                                    Icon(
                                        imageVector = AbirIcons.Check,
                                        contentDescription = "Selected",
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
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
    val palette = LocalAbirPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.glassSurfaceElevated,
        title = { Text("Subtitles", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        onSelectTrack(null)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (!subtitlesEnabled) palette.accentContainer else palette.glassSurface,
                    border = BorderStroke(
                        1.dp,
                        if (!subtitlesEnabled) palette.accent else palette.glassBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AbirIcons.ClosedCaptionDisabled,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Off",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (!subtitlesEnabled) palette.accent else palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (!subtitlesEnabled) {
                            Icon(AbirIcons.Check, contentDescription = "Selected", tint = palette.accent)
                        }
                    }
                }

                tracks.forEach { opt ->
                    val selected = subtitlesEnabled && opt.isSelected
                    Surface(
                        onClick = {
                            onSelectTrack(opt)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.accentContainer else palette.glassSurface,
                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.glassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AbirIcons.Subtitles,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) palette.accent else palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(AbirIcons.Check, contentDescription = "Selected", tint = palette.accent)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {
                        onDismiss()
                        onAddExternalSubtitle()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_add_subtitle_file")
                ) {
                    Icon(AbirIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (externalCount > 0) "Add Subtitle ($externalCount added)" else "Add Subtitle File",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun StreamQualityDialog(
    qualities: List<MediaTrackOption>,
    isAuto: Boolean,
    onSelectQuality: (MediaTrackOption?) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.glassSurfaceElevated,
        title = { Text("Stream Quality", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        onSelectQuality(null)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isAuto) palette.accentContainer else palette.glassSurface,
                    border = BorderStroke(1.dp, if (isAuto) palette.accent else palette.glassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(AbirIcons.Tune, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Auto (Adaptive)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isAuto) palette.accent else palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (isAuto) {
                            Icon(AbirIcons.Check, contentDescription = "Selected", tint = palette.accent)
                        }
                    }
                }

                qualities.forEach { opt ->
                    val selected = !isAuto && opt.isSelected
                    Surface(
                        onClick = {
                            onSelectQuality(opt)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.accentContainer else palette.glassSurface,
                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.glassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) palette.accent else palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(AbirIcons.Check, contentDescription = "Selected", tint = palette.accent)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun VideoInfoDialog(
    info: VideoTechnicalInfo,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.glassSurfaceElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AbirIcons.Info, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Video Information", fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { (label, value) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.glassSurface,
                        border = BorderStroke(1.dp, palette.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.textSecondary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

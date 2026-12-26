package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.converter.AudioExtractFormat
import com.example.data.converter.ConvertedAudioResult
import com.example.data.converter.VideoToAudioUiState
import com.example.model.VideoItem
import com.example.ui.theme.AbirOptionColors
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize

@Composable
fun VideoToAudioDialog(
    state: VideoToAudioUiState,
    videos: List<VideoItem>,
    onPickVideoFile: () -> Unit,
    onSelectVideo: (VideoItem) -> Unit,
    onUpdateOutputName: (String) -> Unit,
    onSelectFormat: (AudioExtractFormat) -> Unit,
    onStartConvert: () -> Unit,
    onCancelConvert: () -> Unit,
    onPlayResult: (ConvertedAudioResult) -> Unit,
    onShareResult: (ConvertedAudioResult) -> Unit,
    onConvertAnother: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val canDismiss = state !is VideoToAudioUiState.Converting

    AlertDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        containerColor = palette.glassSurfaceElevated,
        title = {
            EnableNativeDialogBlur(blurRadiusDp = 12.dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(AbirOptionColors.AudioFileEmerald, AbirOptionColors.AudioFileTeal)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AbirIcons.GraphicEq,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Video to Audio",
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
            }
        },
        text = {
            when (state) {
                is VideoToAudioUiState.Idle -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Extract clean audio from any video and save it straight to your Music library.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )

                        Button(
                            onClick = onPickVideoFile,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("v2a_pick_video_button")
                        ) {
                            Icon(
                                imageVector = AbirIcons.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Browse Video File", fontWeight = FontWeight.Bold)
                        }

                        if (videos.isNotEmpty()) {
                            Text(
                                text = "Or pick from your Videos",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(videos.take(40), key = { it.uri }) { video ->
                                    Surface(
                                        onClick = { onSelectVideo(video) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.glassSurface,
                                        border = BorderStroke(1.dp, palette.glassBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("v2a_video_item_${video.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = AbirIcons.VideoFile,
                                                contentDescription = null,
                                                tint = palette.accent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = video.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val meta = buildString {
                                                    if (video.durationMs > 0L) append(formatDuration(video.durationMs))
                                                    if (video.sizeBytes > 0L) {
                                                        if (isNotEmpty()) append(" · ")
                                                        append(formatFileSize(video.sizeBytes))
                                                    }
                                                }
                                                if (meta.isNotEmpty()) {
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.textSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is VideoToAudioUiState.Ready -> {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.glassSurface,
                            border = BorderStroke(1.dp, palette.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AbirIcons.VideoFile,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = state.sourceTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (state.durationMs > 0L) {
                                        Text(
                                            text = "Duration: ${formatDuration(state.durationMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = onConvertAnother,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Change", color = palette.accent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.outputName,
                            onValueChange = onUpdateOutputName,
                            singleLine = true,
                            label = { Text("Output Audio Name") },
                            suffix = {
                                Text(
                                    text = ".${state.selectedFormat.extension}",
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.glassBorder,
                                focusedLabelColor = palette.accent,
                                unfocusedLabelColor = palette.textSecondary,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("v2a_output_name_input")
                        )

                        Text(
                            text = "Audio Format",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )

                        AudioExtractFormat.entries.forEach { format ->
                            val selected = format == state.selectedFormat
                            Surface(
                                onClick = { onSelectFormat(format) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) palette.accentContainer else palette.glassSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.accent else palette.glassBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("v2a_format_${format.extension}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AbirIcons.MusicNote,
                                        contentDescription = null,
                                        tint = if (selected) palette.accent else palette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = format.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = format.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    if (selected) {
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

                        Text(
                            text = "Saves directly to Music/ABIR PLAYER and appears in your Music tab.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }

                is VideoToAudioUiState.Converting -> {
                    val percent = (state.progress * 100f).toInt().coerceIn(0, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = state.sourceTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = { state.progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = palette.accent,
                            trackColor = palette.glassBorder
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.stageLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            Text(
                                text = "$percent%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.accent
                            )
                        }
                    }
                }

                is VideoToAudioUiState.Completed -> {
                    val res = state.result
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.accentContainer,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Check,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = res.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val stats = buildString {
                                        append(res.format.label)
                                        if (res.sizeBytes > 0L) append(" · ${formatFileSize(res.sizeBytes)}")
                                        if (res.durationMs > 0L) append(" · ${formatDuration(res.durationMs)}")
                                    }
                                    Text(
                                        text = stats,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Saved to ${res.savedLocationLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onShareResult(res) },
                                border = BorderStroke(1.dp, palette.glassBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = palette.glassSurface,
                                    contentColor = palette.textPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("v2a_share_result_button")
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onPlayResult(res) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("v2a_play_result_button")
                            ) {
                                Icon(
                                    imageVector = AbirIcons.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play Audio", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                is VideoToAudioUiState.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!state.sourceTitle.isNullOrBlank()) {
                            Text(
                                text = state.sourceTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                        }
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (state) {
                is VideoToAudioUiState.Ready -> {
                    Button(
                        onClick = onStartConvert,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("v2a_convert_button")
                    ) {
                        Text("Convert to Audio", fontWeight = FontWeight.Bold)
                    }
                }

                is VideoToAudioUiState.Completed -> {
                    TextButton(
                        onClick = onConvertAnother,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Convert Another", color = palette.accent, fontWeight = FontWeight.Bold)
                    }
                }

                is VideoToAudioUiState.Error -> {
                    Button(
                        onClick = onConvertAnother,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Try Another", fontWeight = FontWeight.Bold)
                    }
                }

                else -> Unit
            }
        },
        dismissButton = {
            when (state) {
                is VideoToAudioUiState.Converting -> {
                    TextButton(
                        onClick = onCancelConvert,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("v2a_cancel_button")
                    ) {
                        Text("Cancel", color = palette.textSecondary, fontWeight = FontWeight.Bold)
                    }
                }

                else -> {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Close", color = palette.textSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    )
}

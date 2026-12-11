package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import android.os.Build
import com.example.model.AudioPlaybackState
import com.example.model.AudioTrack
import com.example.model.RepeatModeOption
import com.example.model.SleepTimerState
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassDialogFrame
import com.example.ui.components.LocalAppHazeState
import com.example.ui.components.hyperGlassBlurDp
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun MusicPlayerSheet(
    state: AudioPlaybackState,
    isFavorite: Boolean,
    sleepTimerState: SleepTimerState,
    hasCustomAudioOutput: Boolean,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onShareTrack: (AudioTrack) -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onReturnToVideo: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val appHazeState = LocalAppHazeState.current
    val track = state.currentTrack ?: return
    var showTrackInfo by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val dragOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(LocalDensity.current) { 128.dp.toPx() }
    val sheetBlurDp = remember(palette.liquidGlassEnabled, palette.liquidGlassIntensity) {
        hyperGlassBlurDp(palette, baseMinDp = 4.dp, rangeDp = 7.dp)
    }
    val canLiveBlur = appHazeState != null &&
        palette.liquidGlassEnabled &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    BackHandler(onBack = onDismiss)

    val sheetSurfaceModifier = if (canLiveBlur) {
        val resolvedState = appHazeState!!
        val t = palette.liquidGlassIntensity.coerceIn(0f, 1f)
        val frostAlpha = if (palette.isDark) (0.03f + t * 0.04f) else (0.14f + t * 0.14f)
        val dimAlpha = if (palette.isDark) 0.24f else 0.34f
        Modifier.hazeEffect(state = resolvedState) {
            this.blurEnabled = true
            this.blurRadius = sheetBlurDp
            this.noiseFactor = 0f
            this.inputScale = HazeInputScale.Fixed(0.5f)
            this.tints = listOf(
                HazeTint(androidx.compose.ui.graphics.Color.White.copy(alpha = frostAlpha)),
                HazeTint(palette.background.copy(alpha = dimAlpha)),
                HazeTint(palette.accent.copy(alpha = if (palette.isDark) 0.08f else 0.06f))
            )
            this.fallbackTint = HazeTint(palette.background.copy(alpha = 0.88f))
            this.forceInvalidateOnPreDraw = true
        }
    } else {
        Modifier.background(
            Brush.verticalGradient(
                listOf(
                    palette.accent.copy(alpha = if (palette.isDark) 0.24f else 0.16f),
                    palette.background.copy(alpha = if (palette.isDark) 0.88f else 0.90f),
                    palette.background.copy(alpha = if (palette.isDark) 0.94f else 0.96f)
                )
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, dragOffsetY.value.roundToInt()) }
            .then(sheetSurfaceModifier)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        coroutineScope.launch {
                            if (dragOffsetY.value > dismissThresholdPx) {
                                onDismiss()
                                dragOffsetY.snapTo(0f)
                            } else {
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch {
                            dragOffsetY.animateTo(0f)
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                        coroutineScope.launch {
                            dragOffsetY.snapTo(next)
                        }
                    }
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.textPrimary.copy(alpha = 0.34f))
                    .testTag("music_sheet_drag_handle")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("music_sheet_collapse")
                ) {
                    Icon(
                        imageVector = AbirIcons.KeyboardArrowDown,
                        contentDescription = "Collapse Player",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = if (state.isBackgroundVideo) "BACKGROUND VIDEO" else "NOW PLAYING",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showTrackInfo = true },
                        modifier = Modifier.testTag("music_sheet_info")
                    ) {
                        Icon(
                            imageVector = AbirIcons.Info,
                            contentDescription = "Audio Information",
                            tint = palette.textPrimary
                        )
                    }
                    IconButton(
                        onClick = { onShareTrack(track) },
                        modifier = Modifier.testTag("music_sheet_share")
                    ) {
                        Icon(
                            imageVector = AbirIcons.Share,
                            contentDescription = "Share",
                            tint = palette.textPrimary
                        )
                    }
                    IconButton(
                        onClick = { onToggleFavorite(track) },
                        modifier = Modifier.testTag("music_sheet_favorite")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) AbirIcons.Favorite else AbirIcons.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) palette.accent else palette.textPrimary
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(252.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(palette.accentGlow)
                    .border(1.5.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(32.dp))
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                ArtworkThumbnail(
                    artworkUri = track.artworkUri,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 28.dp,
                    decodeSizeDp = 252.dp
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isBackgroundVideo) {
                    Button(
                        onClick = {
                            onDismiss()
                            onReturnToVideo()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("music_sheet_return_video")
                    ) {
                        Icon(AbirIcons.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Return to Video", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accentGlow
                    ) {
                        Text(
                            text = track.formatBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                state.playbackError?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }

            LiquidGlassCard(
                cornerRadius = 28.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    val safeDuration = state.durationMs.coerceAtLeast(1L)
                    Slider(
                        value = state.positionMs.toFloat().coerceIn(0f, safeDuration.toFloat()),
                        onValueChange = { onSeekTo(it.toLong()) },
                        valueRange = 0f..safeDuration.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.textSecondary.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_sheet_seekbar")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(state.positionMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Text(
                            text = formatDuration(state.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onToggleShuffle,
                            modifier = Modifier.testTag("music_sheet_shuffle")
                        ) {
                            Icon(
                                imageVector = AbirIcons.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (state.shuffleEnabled) palette.accent else palette.textSecondary
                            )
                        }
                        IconButton(
                            onClick = onPrevious,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(palette.glassSurfaceElevated)
                                .border(1.dp, palette.glassBorder, CircleShape)
                                .testTag("music_sheet_previous")
                        ) {
                            Icon(
                                imageVector = AbirIcons.SkipPrevious,
                                contentDescription = "Previous",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                                .testTag("music_sheet_play_pause")
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) AbirIcons.Pause else AbirIcons.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = palette.onAccent,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        IconButton(
                            onClick = onNext,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(palette.glassSurfaceElevated)
                                .border(1.dp, palette.glassBorder, CircleShape)
                                .testTag("music_sheet_next")
                        ) {
                            Icon(
                                imageVector = AbirIcons.SkipNext,
                                contentDescription = "Next",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(
                            onClick = onCycleRepeat,
                            modifier = Modifier.testTag("music_sheet_repeat")
                        ) {
                            Icon(
                                imageVector = if (state.repeatMode == RepeatModeOption.ONE) {
                                    AbirIcons.RepeatOne
                                } else {
                                    AbirIcons.Repeat
                                },
                                contentDescription = "Repeat Mode",
                                tint = if (state.repeatMode != RepeatModeOption.OFF) palette.accent else palette.textSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onOpenAudioOutput,
                            shape = RoundedCornerShape(14.dp),
                            color = if (hasCustomAudioOutput) palette.accentContainer else palette.glassSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (hasCustomAudioOutput) palette.accent else palette.glassBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("music_sheet_audio_output")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Headphones,
                                    contentDescription = "Audio Output",
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Audio Output",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenSleepTimer,
                            shape = RoundedCornerShape(14.dp),
                            color = if (sleepTimerState.isActive) palette.accentContainer else palette.glassSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (sleepTimerState.isActive) palette.accent else palette.glassBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("music_sheet_sleep_timer")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Timer,
                                    contentDescription = "Sleep Timer",
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (sleepTimerState.isActive && !sleepTimerState.stopAtEndOfTrack) {
                                        formatDuration(sleepTimerState.remainingMs)
                                    } else if (sleepTimerState.stopAtEndOfTrack) {
                                        "Track End"
                                    } else {
                                        "Sleep Timer"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTrackInfo) {
        val resolvedDuration = state.durationMs.takeIf { it > 0L } ?: track.durationMs
        val infoRows = listOf(
            "Title" to track.title,
            "Artist" to track.artist.ifBlank { "Unknown Artist" },
            "Album" to track.album.ifBlank { "Unknown Album" },
            "Format" to track.formatBadge.ifBlank { track.mimeType.ifBlank { "Audio" } },
            "Duration" to if (resolvedDuration > 0L) formatDuration(resolvedDuration) else "Stream",
            "Size" to formatFileSize(track.sizeBytes).ifBlank { "Stream / Unknown" },
            "Folder" to track.folderName.ifBlank { "Device" }
        )
        LiquidGlassDialogFrame(
            onDismissRequest = { showTrackInfo = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AbirIcons.Info,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Audio Information", fontWeight = FontWeight.ExtraBold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    infoRows.forEach { (label, value) ->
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
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTrackInfo = false }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

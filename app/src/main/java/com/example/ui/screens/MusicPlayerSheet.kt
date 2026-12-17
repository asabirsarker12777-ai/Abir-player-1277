package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.AudioPlaybackState
import com.example.model.AudioTrack
import com.example.model.EqualizerUiState
import com.example.model.RepeatModeOption
import com.example.model.SleepTimerState
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.performTapVibration
import com.example.ui.components.tvFocusOutline
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun MusicPlayerSheet(
    state: AudioPlaybackState,
    isFavorite: Boolean,
    sleepTimerState: SleepTimerState,
    hasCustomAudioOutput: Boolean,
    equalizerState: EqualizerUiState = EqualizerUiState(),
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
    onReturnToVideo: () -> Unit,
    onChangeSpeed: (Float) -> Unit = {},
    onSelectQueueIndex: (Int) -> Unit = {},
    onSetEqualizerEnabled: (Boolean) -> Unit = {},
    onSetEqualizerBand: (Int, Int) -> Unit = { _, _ -> },
    onSelectEqualizerPreset: (Int) -> Unit = {}
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val track = state.currentTrack ?: return
    var showTrackInfo by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showEqualizerDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val dragOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(LocalDensity.current) { 128.dp.toPx() }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, dragOffsetY.value.roundToInt()) }
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f),
                        palette.secondaryBackground,
                        palette.background
                    )
                )
            )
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
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.textPrimary.copy(alpha = 0.28f))
                        .testTag("music_sheet_drag_handle")
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            performTapVibration(context, haptics)
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .tvFocusOutline(cornerRadius = 999.dp)
                            .testTag("music_sheet_collapse")
                    ) {
                        Icon(
                            imageVector = AbirIcons.KeyboardArrowDown,
                            contentDescription = "Collapse Player",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (state.isBackgroundVideo) "BACKGROUND VIDEO" else "NOW PLAYING",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        if (state.queue.size > 1 && state.currentIndex >= 0) {
                            Text(
                                text = "Track ${state.currentIndex + 1} of ${state.queue.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                showTrackInfo = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .tvFocusOutline(cornerRadius = 999.dp)
                                .testTag("music_sheet_info")
                        ) {
                            Icon(
                                imageVector = AbirIcons.Info,
                                contentDescription = "Audio Information",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                onShareTrack(track)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .tvFocusOutline(cornerRadius = 999.dp)
                                .testTag("music_sheet_share")
                        ) {
                            Icon(
                                imageVector = AbirIcons.Share,
                                contentDescription = "Share",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                onToggleFavorite(track)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .tvFocusOutline(cornerRadius = 999.dp)
                                .testTag("music_sheet_favorite")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) AbirIcons.Favorite else AbirIcons.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFavorite) palette.accent else palette.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                val artSize = minOf(maxWidth * 0.78f, maxHeight * 0.90f, 288.dp).coerceAtLeast(148.dp)
                Box(
                    modifier = Modifier
                        .size(artSize)
                        .clip(RoundedCornerShape(28.dp))
                        .background(palette.glassSurface)
                        .border(1.dp, palette.divider, RoundedCornerShape(28.dp))
                        .padding(5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ArtworkThumbnail(
                        artworkUri = track.artworkUri,
                        contentDescription = track.title,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 24.dp,
                        decodeSizeDp = 288.dp
                    )
                }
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("music_sheet_return_video")
                    ) {
                        Icon(AbirIcons.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Return to Video", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.accentContainer,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = track.formatBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (abs(state.playbackSpeed - 1.0f) > 0.01f) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.secondaryAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = formatSpeedLabel(state.playbackSpeed),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.secondaryAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineSmall,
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
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                state.playbackError?.let { err ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LiquidGlassCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    val safeDuration = state.durationMs.coerceAtLeast(1L)
                    Slider(
                        value = state.positionMs.toFloat().coerceIn(0f, safeDuration.toFloat()),
                        onValueChange = { onSeekTo(it.toLong()) },
                        valueRange = 0f..safeDuration.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.divider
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

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                onToggleShuffle()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .tvFocusOutline(cornerRadius = 999.dp)
                                .testTag("music_sheet_shuffle")
                        ) {
                            Icon(
                                imageVector = AbirIcons.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (state.shuffleEnabled) palette.accent else palette.textSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                onPrevious()
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(palette.glassSurfaceElevated)
                                .border(1.dp, palette.divider, CircleShape)
                                .tvFocusOutline(cornerRadius = 999.dp)
                                .testTag("music_sheet_previous")
                        ) {
                            Icon(
                                imageVector = AbirIcons.SkipPrevious,
                                contentDescription = "Previous",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                onTogglePlayPause()
                            },
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                                .tvFocusOutline(cornerRadius = 999.dp)
                                .testTag("music_sheet_play_pause")
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) AbirIcons.Pause else AbirIcons.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = palette.onAccent,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                onNext()
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(palette.glassSurfaceElevated)
                                .border(1.dp, palette.divider, CircleShape)
                                .tvFocusOutline(cornerRadius = 999.dp)
                                .testTag("music_sheet_next")
                        ) {
                            Icon(
                                imageVector = AbirIcons.SkipNext,
                                contentDescription = "Next",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                onCycleRepeat()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .tvFocusOutline(cornerRadius = 999.dp)
                                .testTag("music_sheet_repeat")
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

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        if (state.queue.isNotEmpty()) {
                            item("tool_queue") {
                                PlayerToolPill(
                                    icon = AbirIcons.QueueMusic,
                                    label = "Queue (${state.queue.size})",
                                    active = showQueueDialog,
                                    testTag = "music_sheet_queue",
                                    onClick = {
                                        performTapVibration(context, haptics)
                                        showQueueDialog = true
                                    }
                                )
                            }
                        }
                        item("tool_speed") {
                            PlayerToolPill(
                                icon = AbirIcons.SpeedGauge,
                                label = formatSpeedLabel(state.playbackSpeed),
                                active = abs(state.playbackSpeed - 1.0f) > 0.01f,
                                testTag = "music_sheet_speed",
                                onClick = {
                                    performTapVibration(context, haptics)
                                    showSpeedDialog = true
                                }
                            )
                        }
                        item("tool_sleep") {
                            PlayerToolPill(
                                icon = AbirIcons.Clock,
                                label = when {
                                    sleepTimerState.isActive && !sleepTimerState.stopAtEndOfTrack ->
                                        formatDuration(sleepTimerState.remainingMs)
                                    sleepTimerState.stopAtEndOfTrack -> "Track End"
                                    else -> "Sleep"
                                },
                                active = sleepTimerState.isActive,
                                testTag = "music_sheet_sleep_timer",
                                onClick = {
                                    performTapVibration(context, haptics)
                                    onOpenSleepTimer()
                                }
                            )
                        }
                        item("tool_output") {
                            PlayerToolPill(
                                icon = AbirIcons.Headphones,
                                label = "Output",
                                active = hasCustomAudioOutput,
                                testTag = "music_sheet_audio_output",
                                onClick = {
                                    performTapVibration(context, haptics)
                                    onOpenAudioOutput()
                                }
                            )
                        }
                        if (equalizerState.isSupported && equalizerState.bands.isNotEmpty()) {
                            item("tool_eq") {
                                PlayerToolPill(
                                    icon = AbirIcons.Sliders,
                                    label = "Equalizer",
                                    active = equalizerState.isEnabled,
                                    testTag = "music_sheet_equalizer",
                                    onClick = {
                                        performTapVibration(context, haptics)
                                        showEqualizerDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = palette.secondaryBackground,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AbirIcons.SpeedGauge,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Playback Speed", fontWeight = FontWeight.ExtraBold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    speeds.chunked(3).forEach { rowSpeeds ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSpeeds.forEach { spd ->
                                val selected = abs(state.playbackSpeed - spd) < 0.02f
                                Surface(
                                    onClick = {
                                        performTapVibration(context, haptics)
                                        onChangeSpeed(spd)
                                        showSpeedDialog = false
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) palette.accent else palette.glassSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) palette.accent else palette.divider
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = formatSpeedLabel(spd),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) palette.onAccent else palette.textPrimary
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowSpeeds.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSpeedDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
            }
        )
    }

    if (showQueueDialog) {
        AlertDialog(
            onDismissRequest = { showQueueDialog = false },
            containerColor = palette.secondaryBackground,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AbirIcons.QueueMusic,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Up Next (${state.queue.size})", fontWeight = FontWeight.ExtraBold)
                    }
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(state.queue, key = { idx, item -> "${idx}_${item.uri}" }) { idx, qTrack ->
                        val isCurrent = idx == state.currentIndex
                        Surface(
                            onClick = {
                                performTapVibration(context, haptics)
                                onSelectQueueIndex(idx)
                                showQueueDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) palette.accentContainer else palette.glassSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isCurrent) palette.accent.copy(alpha = 0.55f) else palette.divider
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("music_queue_item_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtworkThumbnail(
                                    artworkUri = qTrack.artworkUri,
                                    contentDescription = qTrack.title,
                                    modifier = Modifier.size(40.dp),
                                    cornerRadius = 10.dp,
                                    decodeSizeDp = 40.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = qTrack.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isCurrent) palette.accent else palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = qTrack.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isCurrent) {
                                    Icon(
                                        imageVector = AbirIcons.GraphicEq,
                                        contentDescription = "Playing",
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = formatDuration(qTrack.durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showQueueDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
            }
        )
    }

    if (showEqualizerDialog && equalizerState.isSupported) {
        AlertDialog(
            onDismissRequest = { showEqualizerDialog = false },
            containerColor = palette.secondaryBackground,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AbirIcons.Sliders,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Equalizer", fontWeight = FontWeight.ExtraBold)
                    }
                    Switch(
                        checked = equalizerState.isEnabled,
                        onCheckedChange = { onSetEqualizerEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onAccent,
                            checkedTrackColor = palette.accent
                        ),
                        modifier = Modifier.testTag("music_eq_toggle")
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (equalizerState.presetNames.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(equalizerState.presetNames) { idx, presetName ->
                                LiquidGlassChip(
                                    label = presetName,
                                    selected = equalizerState.currentPreset == idx,
                                    onClick = { onSelectEqualizerPreset(idx) }
                                )
                            }
                        }
                    }

                    val minVal = equalizerState.minLevelMb.toFloat()
                    val maxVal = equalizerState.maxLevelMb.toFloat().coerceAtLeast(minVal + 100f)
                    equalizerState.bands.forEach { band ->
                        val dbVal = band.levelMb / 100f
                        val dbFormatted = if (dbVal >= 0f) {
                            "+%.1f dB".format(dbVal)
                        } else {
                            "%.1f dB".format(dbVal)
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatEqFreq(band.centerFreqHz),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = dbFormatted,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (equalizerState.isEnabled) palette.accent else palette.textSecondary
                                )
                            }
                            Slider(
                                value = band.levelMb.toFloat().coerceIn(minVal, maxVal),
                                onValueChange = { nextLevel ->
                                    onSetEqualizerBand(band.bandIndex, nextLevel.roundToInt())
                                },
                                valueRange = minVal..maxVal,
                                enabled = equalizerState.isEnabled,
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.accent,
                                    activeTrackColor = palette.accent,
                                    inactiveTrackColor = palette.divider
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showEqualizerDialog = false }) {
                    Text("Done", fontWeight = FontWeight.Bold, color = palette.accent)
                }
            }
        )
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
        AlertDialog(
            onDismissRequest = { showTrackInfo = false },
            containerColor = palette.secondaryBackground,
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
                            border = BorderStroke(1.dp, palette.divider),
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

@Composable
private fun PlayerToolPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalAbirPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) palette.accentContainer else palette.glassSurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (active) palette.accent else palette.divider
        ),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .tvFocusOutline(cornerRadius = 14.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) palette.accent else palette.textPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (active) palette.accent else palette.textPrimary,
                maxLines = 1
            )
        }
    }
}

private fun formatSpeedLabel(speed: Float): String {
    return if (speed % 1f == 0f) {
        "${speed.toInt()}x"
    } else {
        "${"%.2f".format(speed).trimEnd('0').trimEnd('.')}x"
    }
}

private fun formatEqFreq(freqHz: Int): String {
    return if (freqHz >= 1000) {
        val khz = freqHz / 1000f
        if (khz % 1f == 0f) "${khz.toInt()} kHz" else "${"%.1f".format(khz)} kHz"
    } else {
        "$freqHz Hz"
    }
}

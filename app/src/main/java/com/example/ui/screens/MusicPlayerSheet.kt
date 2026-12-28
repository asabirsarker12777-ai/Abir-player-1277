package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.components.AbirJointSeekBar
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.MorphingFavoriteIcon
import com.example.ui.components.MorphingPlayPauseIcon
import com.example.ui.components.MusicGlassDefaults
import com.example.ui.components.MusicGlassSurface
import com.example.ui.components.RealAudioVisualizerBars
import com.example.ui.components.TrackGlassOverlayBackdrop
import com.example.ui.components.musicGlass
import com.example.ui.components.performTapVibration
import com.example.ui.components.rememberReduceMotionEnabled
import com.example.ui.components.tvFocusOutline
import com.example.ui.motion.AumsMotionSpecs
import com.example.ui.motion.AumsTrackDirection
import com.example.ui.motion.AumsTransitionKeys
import com.example.ui.motion.JointMotionCoordinator
import com.example.ui.motion.LocalAumsAnimatedVisibilityScope
import com.example.ui.motion.LocalAumsSharedScope
import com.example.ui.motion.MorphingLayoutController
import com.example.ui.motion.PlaybackStateSynchronizer
import com.example.ui.motion.aumsSpringPress
import com.example.ui.motion.rememberDynamicArtworkBackground
import com.example.ui.motion.rememberJointMotionCoordinator
import com.example.ui.motion.rememberTrackTransitionDirection
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MusicPlayerSheet(
    state: AudioPlaybackState,
    isFavorite: Boolean,
    sleepTimerState: SleepTimerState,
    hasCustomAudioOutput: Boolean,
    equalizerState: EqualizerUiState = EqualizerUiState(),
    audioSessionId: Int = 0,
    coordinator: JointMotionCoordinator = rememberJointMotionCoordinator(),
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
    val reduceMotion = rememberReduceMotionEnabled()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val track = state.currentTrack ?: return
    val sharedScope = LocalAumsSharedScope.current
    val animVisScope = LocalAumsAnimatedVisibilityScope.current
    val boundsTransform = remember(reduceMotion) { AumsMotionSpecs.sharedBoundsTransform(reduceMotion) }

    val trackDirection = rememberTrackTransitionDirection(
        coordinator = coordinator,
        trackUri = track.uri,
        trackIndex = state.currentIndex
    )
    val dynamicBg = rememberDynamicArtworkBackground(
        artworkUri = track.artworkUri,
        palette = palette,
        reduceMotion = reduceMotion
    )

    var showTrackInfo by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showEqualizerDialog by remember { mutableStateOf(false) }
    var scrubPositionMs by remember(track.uri) { mutableStateOf<Long?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val dragOffsetY = remember { Animatable(0f) }
    val artworkSwipeX = remember { Animatable(0f) }
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 128.dp.toPx() }
    val swipeTrackThresholdPx = with(density) { 84.dp.toPx() }
    val dragFraction = (dragOffsetY.value / (dismissThresholdPx * 2.1f)).coerceIn(0f, 1f)
    val sheetScale = MorphingLayoutController.dismissalScale(dragFraction)
    val sheetCornerRadius = MorphingLayoutController.dismissalCornerRadius(dragFraction)
    val sheetAlpha = MorphingLayoutController.dismissalAlpha(dragFraction)

    val playInteraction = remember { MutableInteractionSource() }
    val prevInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    val shuffleInteraction = remember { MutableInteractionSource() }
    val repeatInteraction = remember { MutableInteractionSource() }
    val favInteraction = remember { MutableInteractionSource() }

    // Synchronized single-source timeline state
    val timeline = remember(state.positionMs, state.durationMs, state.bufferedPositionMs, scrubPositionMs) {
        PlaybackStateSynchronizer.fromAudioState(state, overridePositionMs = scrubPositionMs)
    }

    val surfaceSharedModifier = if (sharedScope != null && animVisScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = AumsTransitionKeys.surface()),
                animatedVisibilityScope = animVisScope,
                boundsTransform = boundsTransform,
                resizeMode = androidx.compose.animation.SharedTransitionScope.ResizeMode.ScaleToBounds()
            )
        }
    } else Modifier

    val artworkSharedModifier = if (sharedScope != null && animVisScope != null) {
        with(sharedScope) {
            Modifier.sharedElement(
                state = rememberSharedContentState(key = AumsTransitionKeys.artwork(track.uri)),
                animatedVisibilityScope = animVisScope,
                boundsTransform = boundsTransform
            )
        }
    } else Modifier

    val titleSharedModifier = if (sharedScope != null && animVisScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = AumsTransitionKeys.title(track.uri)),
                animatedVisibilityScope = animVisScope,
                boundsTransform = boundsTransform
            )
        }
    } else Modifier

    val artistSharedModifier = if (sharedScope != null && animVisScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = AumsTransitionKeys.artist(track.uri)),
                animatedVisibilityScope = animVisScope,
                boundsTransform = boundsTransform
            )
        }
    } else Modifier

    val playSharedModifier = if (sharedScope != null && animVisScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = AumsTransitionKeys.playPause()),
                animatedVisibilityScope = animVisScope,
                boundsTransform = boundsTransform
            )
        }
    } else Modifier

    val nextSharedModifier = if (sharedScope != null && animVisScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = AumsTransitionKeys.next()),
                animatedVisibilityScope = animVisScope,
                boundsTransform = boundsTransform
            )
        }
    } else Modifier

    BackHandler(onBack = onDismiss)

    val artworkPlaybackScale by animateFloatAsState(
        targetValue = when {
            coordinator.isFocusVisualMode && state.isPlaying -> 1.05f
            coordinator.isFocusVisualMode -> 1.02f
            state.isPlaying -> 1.0f
            else -> 0.94f
        },
        animationSpec = AumsMotionSpecs.expansionSpring(reduceMotion),
        label = "aumsArtworkPlaybackScale"
    )
    val artworkBorderColor by animateColorAsState(
        targetValue = if (state.isPlaying) dynamicBg.glowColor.copy(alpha = 0.55f) else palette.divider,
        animationSpec = AumsMotionSpecs.paletteColorSpec(reduceMotion),
        label = "aumsArtworkBorder"
    )
    val shuffleTint by animateColorAsState(
        targetValue = if (state.shuffleEnabled) palette.accent else palette.textSecondary,
        animationSpec = AumsMotionSpecs.paletteColorSpec(reduceMotion),
        label = "aumsShuffleTint"
    )
    val repeatTint by animateColorAsState(
        targetValue = if (state.repeatMode != RepeatModeOption.OFF) palette.accent else palette.textSecondary,
        animationSpec = AumsMotionSpecs.paletteColorSpec(reduceMotion),
        label = "aumsRepeatTint"
    )
    val dragHandleWidth by animateDpAsState(
        targetValue = if (dragOffsetY.value > 8f) 56.dp else 42.dp,
        animationSpec = AumsMotionSpecs.snapSpring(reduceMotion),
        label = "aumsHandleWidth"
    )

    TrackGlassOverlayBackdrop()

    val canBlurBackdrop = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && !reduceMotion
    val sheetScrimBrush = remember(dynamicBg.gradientColors, canBlurBackdrop) {
        val colors = dynamicBg.gradientColors
        if (colors.size >= 3) {
            if (canBlurBackdrop) {
                Brush.verticalGradient(
                    listOf(
                        colors[0].copy(alpha = 0.50f),
                        colors[1].copy(alpha = 0.62f),
                        colors[2].copy(alpha = 0.72f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        colors[0].copy(alpha = 0.90f),
                        colors[1].copy(alpha = 0.90f),
                        colors[2].copy(alpha = 0.90f)
                    )
                )
            }
        } else {
            dynamicBg.scrimBrush
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = dragOffsetY.value
                scaleX = sheetScale
                scaleY = sheetScale
                alpha = sheetAlpha
            }
            .clip(RoundedCornerShape(sheetCornerRadius))
            .then(surfaceSharedModifier)
            .background(sheetScrimBrush)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        coroutineScope.launch {
                            if (dragOffsetY.value > dismissThresholdPx) {
                                coordinator.resetDismissDrag()
                                onDismiss()
                                dragOffsetY.snapTo(0f)
                            } else {
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = AumsMotionSpecs.gestureReleaseSpring(reduceMotion)
                                )
                                coordinator.resetDismissDrag()
                            }
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch {
                            dragOffsetY.animateTo(
                                targetValue = 0f,
                                animationSpec = AumsMotionSpecs.gestureReleaseSpring(reduceMotion)
                            )
                            coordinator.resetDismissDrag()
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                        coroutineScope.launch {
                            dragOffsetY.snapTo(next)
                            coordinator.updateDismissDrag(next / (dismissThresholdPx * 2.1f))
                        }
                    }
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("music_player_sheet_root")
    ) {
        // Controlled subtle radial glow driven by cached dominant artwork color
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(dynamicBg.glowColor, Color.Transparent),
                        radius = 860f
                    )
                )
        )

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
                        .width(dragHandleWidth)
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
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .musicGlass(shape = CircleShape, isDark = palette.isDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AbirIcons.KeyboardArrowDown,
                                contentDescription = "Collapse Player",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RealAudioVisualizerBars(
                                audioSessionId = audioSessionId,
                                isPlaying = state.isPlaying,
                                color = palette.accent,
                                maxBarHeight = 13.dp,
                                barWidth = 2.5.dp
                            )
                            Text(
                                text = if (state.isBackgroundVideo) "BACKGROUND VIDEO" else "NOW PLAYING",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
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
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .musicGlass(shape = CircleShape, isDark = palette.isDark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Info,
                                    contentDescription = "Audio Information",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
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
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .musicGlass(shape = CircleShape, isDark = palette.isDark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Share,
                                    contentDescription = "Share",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                onToggleFavorite(track)
                            },
                            interactionSource = favInteraction,
                            modifier = Modifier
                                .size(48.dp)
                                .aumsSpringPress(favInteraction, reduceMotion)
                                .tvFocusOutline(cornerRadius = 999.dp)
                                .testTag("music_sheet_favorite")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .musicGlass(
                                        shape = CircleShape,
                                        isDark = palette.isDark,
                                        accentTint = if (isFavorite) palette.accent else null,
                                        accentFillAlpha = if (isFavorite) MusicGlassDefaults.ACTIVE_ACCENT_FILL_ALPHA else 0f,
                                        borderTint = if (isFavorite) palette.accent else null
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                MorphingFavoriteIcon(
                                    isFavorite = isFavorite,
                                    activeTint = palette.accent,
                                    inactiveTint = palette.textPrimary,
                                    size = 21.dp
                                )
                            }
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
                val artSize = minOf(maxWidth * 0.80f, maxHeight * 0.92f, 300.dp).coerceAtLeast(156.dp)
                Box(
                    modifier = Modifier
                        .size(artSize)
                        .graphicsLayer {
                            scaleX = artworkPlaybackScale
                            scaleY = artworkPlaybackScale
                            translationX = artworkSwipeX.value
                        }
                        .then(artworkSharedModifier)
                        .shadow(
                            elevation = if (palette.isDark) 18.dp else 12.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.28f else 0.12f),
                            spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.24f else 0.10f)
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .border(
                            1.1.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = if (palette.isDark) 0.55f else 0.90f),
                                    artworkBorderColor,
                                    Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.28f)
                                )
                            ),
                            RoundedCornerShape(28.dp)
                        )
                        .clickable {
                            performTapVibration(context, haptics)
                            coordinator.toggleFocusVisualMode()
                        }
                        .pointerInput(track.uri, state.queue.size) {
                            if (state.queue.size <= 1) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    coroutineScope.launch {
                                        val dx = artworkSwipeX.value
                                        if (dx < -swipeTrackThresholdPx) {
                                            coordinator.signalTrackAction(AumsTrackDirection.NEXT)
                                            onNext()
                                        } else if (dx > swipeTrackThresholdPx) {
                                            coordinator.signalTrackAction(AumsTrackDirection.PREVIOUS)
                                            onPrevious()
                                        }
                                        artworkSwipeX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = AumsMotionSpecs.gestureReleaseSpring(reduceMotion)
                                        )
                                    }
                                },
                                onDragCancel = {
                                    coroutineScope.launch {
                                        artworkSwipeX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = AumsMotionSpecs.gestureReleaseSpring(reduceMotion)
                                        )
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    val next = (artworkSwipeX.value + dragAmount).coerceIn(-220f, 220f)
                                    coroutineScope.launch { artworkSwipeX.snapTo(next) }
                                }
                            )
                        }
                        .padding(5.dp)
                        .testTag("music_sheet_artwork"),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = track,
                        contentKey = { it.uri },
                        transitionSpec = {
                            AumsMotionSpecs.trackContentTransform(
                                direction = trackDirection,
                                reduceMotion = reduceMotion
                            )
                        },
                        label = "aumsArtworkTransition"
                    ) { activeTrack ->
                        ArtworkThumbnail(
                            artworkUri = activeTrack.artworkUri,
                            contentDescription = activeTrack.title,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 24.dp,
                            decodeSizeDp = 300.dp
                        )
                    }
                }
            }

            // Coordinated metadata transition driven synchronously with artwork direction
            AnimatedContent(
                targetState = track,
                contentKey = { it.uri },
                transitionSpec = {
                    AumsMotionSpecs.metadataTransform(
                        direction = trackDirection,
                        reduceMotion = reduceMotion
                    )
                },
                label = "aumsMetadataTransition",
                modifier = Modifier.fillMaxWidth()
            ) { activeTrack ->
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
                    } else if (!coordinator.isFocusVisualMode) {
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
                                    text = activeTrack.formatBadge,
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
                        text = activeTrack.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = if (activeTrack.uri == track.uri) titleSharedModifier else Modifier
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = activeTrack.artist,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = if (activeTrack.uri == track.uri) artistSharedModifier else Modifier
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
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .musicGlass(
                        shape = RoundedCornerShape(28.dp),
                        elevated = true,
                        isDark = palette.isDark
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    val safeDuration = timeline.durationMs.coerceAtLeast(1L)
                    // Shared three-part horizontal timeline identical to Video Player
                    AbirJointSeekBar(
                        value = timeline.positionMs.toFloat().coerceIn(0f, safeDuration.toFloat()),
                        bufferedValue = timeline.bufferedMs.toFloat().coerceIn(0f, safeDuration.toFloat()),
                        onValueChange = { nextPos ->
                            val targetMs = nextPos.toLong()
                            scrubPositionMs = targetMs
                            onSeekTo(targetMs)
                        },
                        onValueChangeFinished = { scrubPositionMs = null },
                        valueRange = 0f..safeDuration.toFloat(),
                        enabled = timeline.durationMs > 0L,
                        barTestTag = "music_sheet_seekbar",
                        trackTestTag = "music_sheet_seek_track",
                        thumbTestTag = "music_sheet_seek_thumb",
                        semanticsDescription = "Audio playback timeline",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(timeline.positionMs),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textSecondary,
                            modifier = Modifier.testTag("music_sheet_current_time")
                        )
                        Text(
                            text = if (timeline.isLiveOrUnknown) "LIVE" else formatDuration(timeline.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textSecondary,
                            modifier = Modifier.testTag("music_sheet_total_time")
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
                            interactionSource = shuffleInteraction,
                            modifier = Modifier
                                .size(48.dp)
                                .aumsSpringPress(shuffleInteraction, reduceMotion)
                                .tvFocusOutline(cornerRadius = 999.dp)
                                .testTag("music_sheet_shuffle")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .musicGlass(
                                        shape = CircleShape,
                                        isDark = palette.isDark,
                                        accentTint = if (state.shuffleEnabled) palette.accent else null,
                                        accentFillAlpha = if (state.shuffleEnabled) MusicGlassDefaults.ACTIVE_ACCENT_FILL_ALPHA else 0f,
                                        borderTint = if (state.shuffleEnabled) palette.accent else null
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = shuffleTint
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                coordinator.signalTrackAction(AumsTrackDirection.PREVIOUS)
                                onPrevious()
                            },
                            interactionSource = prevInteraction,
                            modifier = Modifier
                                .size(52.dp)
                                .aumsSpringPress(prevInteraction, reduceMotion)
                                .musicGlass(shape = CircleShape, isDark = palette.isDark)
                                .clip(CircleShape)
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
                            interactionSource = playInteraction,
                            modifier = Modifier
                                .size(72.dp)
                                .aumsSpringPress(playInteraction, reduceMotion, pressedScale = 0.89f)
                                .then(playSharedModifier)
                                .musicGlass(
                                    shape = CircleShape,
                                    elevated = true,
                                    isDark = palette.isDark,
                                    accentTint = palette.accent,
                                    accentFillAlpha = MusicGlassDefaults.ACTIVE_ACCENT_FILL_ALPHA,
                                    borderTint = palette.accent
                                )
                                .clip(CircleShape)
                                .tvFocusOutline(cornerRadius = 999.dp)
                                .testTag("music_sheet_play_pause")
                        ) {
                            MorphingPlayPauseIcon(
                                isPlaying = state.isPlaying,
                                tint = palette.textPrimary,
                                size = 34.dp
                            )
                        }
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                coordinator.signalTrackAction(AumsTrackDirection.NEXT)
                                onNext()
                            },
                            interactionSource = nextInteraction,
                            modifier = Modifier
                                .size(52.dp)
                                .aumsSpringPress(nextInteraction, reduceMotion)
                                .then(nextSharedModifier)
                                .musicGlass(shape = CircleShape, isDark = palette.isDark)
                                .clip(CircleShape)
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
                            interactionSource = repeatInteraction,
                            modifier = Modifier
                                .size(48.dp)
                                .aumsSpringPress(repeatInteraction, reduceMotion)
                                .tvFocusOutline(cornerRadius = 999.dp)
                                .testTag("music_sheet_repeat")
                        ) {
                            val repeatActive = state.repeatMode != RepeatModeOption.OFF
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .musicGlass(
                                        shape = CircleShape,
                                        isDark = palette.isDark,
                                        accentTint = if (repeatActive) palette.accent else null,
                                        accentFillAlpha = if (repeatActive) MusicGlassDefaults.ACTIVE_ACCENT_FILL_ALPHA else 0f,
                                        borderTint = if (repeatActive) palette.accent else null
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (state.repeatMode == RepeatModeOption.ONE) {
                                        AbirIcons.RepeatOne
                                    } else {
                                        AbirIcons.Repeat
                                    },
                                    contentDescription = "Repeat Mode",
                                    tint = repeatTint
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !coordinator.isFocusVisualMode,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(140))
                    ) {
                        Column {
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
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        com.example.ui.components.LiquidGlassDialogFrame(
            title = "Playback Speed",
            headerIcon = AbirIcons.SpeedGauge,
            onDismiss = { showSpeedDialog = false },
            bottomButtons = {
                com.example.ui.components.GlassDialogPillButton(
                    text = "Close",
                    onClick = { showSpeedDialog = false }
                )
            }
        ) {
            speeds.chunked(3).forEach { rowSpeeds ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowSpeeds.forEach { spd ->
                        val selected = abs(state.playbackSpeed - spd) < 0.02f
                        val pillShape = RoundedCornerShape(18.dp)
                        Surface(
                            onClick = {
                                performTapVibration(context, haptics)
                                onChangeSpeed(spd)
                                showSpeedDialog = false
                            },
                            shape = pillShape,
                            color = if (selected) palette.accent
                            else if (palette.isDark) Color.White.copy(alpha = 0.12f)
                            else Color.White.copy(alpha = 0.50f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) palette.accent
                                else if (palette.isDark) Color.White.copy(alpha = 0.30f)
                                else Color.White.copy(alpha = 0.88f)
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
    }

    if (showQueueDialog) {
        com.example.ui.components.LiquidGlassDialogFrame(
            title = "Up Next (${state.queue.size})",
            headerIcon = AbirIcons.QueueMusic,
            onDismiss = { showQueueDialog = false },
            scrollable = false,
            bottomButtons = {
                com.example.ui.components.GlassDialogPillButton(
                    text = "Close",
                    onClick = { showQueueDialog = false }
                )
            }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(state.queue, key = { idx, item -> "${idx}_${item.uri}" }) { idx, qTrack ->
                    val isCurrent = idx == state.currentIndex
                    com.example.ui.components.GlassDialogOptionRow(
                        onClick = {
                            performTapVibration(context, haptics)
                            onSelectQueueIndex(idx)
                            showQueueDialog = false
                        },
                        selected = isCurrent,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("music_queue_item_$idx")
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
                                color = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark),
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
                                color = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEqualizerDialog && equalizerState.isSupported) {
        com.example.ui.components.LiquidGlassDialogFrame(
            title = "Equalizer",
            headerIcon = AbirIcons.Sliders,
            onDismiss = { showEqualizerDialog = false },
            headerTrailing = {
                Switch(
                    checked = equalizerState.isEnabled,
                    onCheckedChange = { onSetEqualizerEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = palette.accent
                    ),
                    modifier = Modifier.testTag("music_eq_toggle")
                )
            },
            bottomButtons = {
                com.example.ui.components.GlassDialogPillButton(
                    text = "Done",
                    primary = true,
                    onClick = { showEqualizerDialog = false }
                )
            }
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
                            color = if (equalizerState.isEnabled) palette.accent else com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark)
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
        com.example.ui.components.LiquidGlassDialogFrame(
            title = "Audio Information",
            headerIcon = AbirIcons.Info,
            onDismiss = { showTrackInfo = false },
            bottomButtons = {
                com.example.ui.components.GlassDialogPillButton(
                    text = "Close",
                    onClick = { showTrackInfo = false }
                )
            }
        ) {
            infoRows.forEach { (label, value) ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (palette.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.70f),
                    border = BorderStroke(
                        0.95.dp,
                        if (palette.isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.90f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = com.example.ui.components.glassDialogSecondaryTextColor(palette.isDark)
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
    val pillShape = RoundedCornerShape(50)
    MusicGlassSurface(
        onClick = onClick,
        shape = pillShape,
        elevated = false,
        accentTint = if (active) palette.accent else null,
        accentFillAlpha = if (active) MusicGlassDefaults.ACTIVE_ACCENT_FILL_ALPHA else 0f,
        borderTint = if (active) palette.accent else null,
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .tvFocusOutline(cornerRadius = 24.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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

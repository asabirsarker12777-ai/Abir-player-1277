package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.util.formatDuration

enum class DynamicIslandVisualState {
    COMPACT,
    TRACK_CHANGE,
    EXPANDED
}

data class DynamicIslandDimensions(
    val width: Dp,
    val height: Dp,
    val cornerRadius: Dp
)

private data class IslandTrackPayload(
    val trackKey: String,
    val title: String,
    val artist: String,
    val artworkUri: String?
)

/**
 * Computes the scaled pill dimensions shared by WindowManager LayoutParams and the Compose container.
 */
fun computeDynamicIslandDimensions(
    visualState: DynamicIslandVisualState,
    screenWidthDp: Int,
    sizePercent: Int
): DynamicIslandDimensions {
    val scale = (sizePercent.coerceIn(80, 140) / 100f)
    val maxAllowedWidth = (screenWidthDp - 12).coerceAtLeast(110).dp
    val wideCap = (screenWidthDp - 24).coerceAtLeast(180).dp

    return when (visualState) {
        DynamicIslandVisualState.COMPACT -> {
            val h = (32f * scale).dp
            val w = (110f * scale).dp.coerceAtMost(maxAllowedWidth)
            DynamicIslandDimensions(width = w, height = h, cornerRadius = h / 2f)
        }

        DynamicIslandVisualState.TRACK_CHANGE -> {
            val w = (296f * scale).dp.coerceAtMost(wideCap).coerceAtMost(maxAllowedWidth)
            val h = (56f * scale).dp
            DynamicIslandDimensions(width = w, height = h, cornerRadius = (28f * scale).dp.coerceAtMost(h / 2f))
        }

        DynamicIslandVisualState.EXPANDED -> {
            val w = (336f * scale).dp.coerceAtMost(wideCap).coerceAtMost(maxAllowedWidth)
            val h = (146f * scale).dp
            DynamicIslandDimensions(width = w, height = h, cornerRadius = (32f * scale).dp)
        }
    }
}

/**
 * iPhone Dynamic Island-inspired floating black music pill rendered inside DynamicIslandService.
 * Contains ONLY the 4 requested animations (appear/disappear, container morph, track change slide/fade,
 * and the existing AudioVisualizerBars), all respecting rememberReduceMotionEnabled().
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynamicIslandPill(
    visible: Boolean,
    visualState: DynamicIslandVisualState,
    screenWidthDp: Int,
    sizePercent: Int,
    trackKey: String,
    title: String,
    artist: String,
    artworkUri: String?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onAppearFractionChanged: (Float) -> Unit,
    onDisappearAnimationFinished: () -> Unit,
    onExpand: () -> Unit,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = rememberReduceMotionEnabled()
    val scale = (sizePercent.coerceIn(80, 140) / 100f)
    val density = LocalDensity.current

    val currentOnAppearFractionChanged by rememberUpdatedState(onAppearFractionChanged)
    val currentOnDisappearFinished by rememberUpdatedState(onDisappearAnimationFinished)

    // Animation (a): Appear/disappear — ~300ms spring scale 0.8->1, alpha 0->1, and y slide via service
    val appearAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        snapshotFlow { appearAnim.value }.collect { fraction ->
            currentOnAppearFractionChanged(fraction)
        }
    }
    LaunchedEffect(visible, reduceMotion) {
        if (visible) {
            if (reduceMotion) {
                appearAnim.snapTo(1f)
            } else {
                appearAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMedium,
                        visibilityThreshold = 0.005f
                    )
                )
            }
        } else {
            if (reduceMotion) {
                appearAnim.snapTo(0f)
            } else {
                appearAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.85f,
                        stiffness = Spring.StiffnessMedium,
                        visibilityThreshold = 0.01f
                    )
                )
            }
            currentOnDisappearFinished()
        }
    }

    // Animation (b): One container morphing width, height, and corner radius (~350ms spring)
    val targetDims = remember(visualState, screenWidthDp, sizePercent) {
        computeDynamicIslandDimensions(visualState, screenWidthDp, sizePercent)
    }
    val containerMorphSpec = if (reduceMotion) {
        snap<Dp>()
    } else {
        spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
    }
    val animWidth by animateDpAsState(targetDims.width, containerMorphSpec, label = "diWidth")
    val animHeight by animateDpAsState(targetDims.height, containerMorphSpec, label = "diHeight")
    val animCorner by animateDpAsState(targetDims.cornerRadius, containerMorphSpec, label = "diCorner")

    val shape = RoundedCornerShape(animCorner)
    val swipeThresholdPx = with(density) { 28.dp.toPx() }
    val trackPayload = remember(trackKey, title, artist, artworkUri) {
        IslandTrackPayload(trackKey, title, artist, artworkUri)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .width(animWidth)
                .height(animHeight)
                .graphicsLayer {
                    val f = appearAnim.value.coerceIn(0f, 1f)
                    val s = 0.8f + 0.2f * f
                    scaleX = s
                    scaleY = s
                    alpha = f
                }
                .clip(shape)
                .background(Color.Black)
                .pointerInput(visualState) {
                    if (visualState != DynamicIslandVisualState.COMPACT) {
                        var totalDragY = 0f
                        detectVerticalDragGestures(
                            onDragStart = { totalDragY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                totalDragY += dragAmount
                                if (totalDragY <= -swipeThresholdPx) {
                                    totalDragY = 0f
                                    onCollapse()
                                }
                            }
                        )
                    }
                }
                .then(
                    if (visualState == DynamicIslandVisualState.EXPANDED) {
                        Modifier
                    } else {
                        Modifier.combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onExpand,
                            onLongClick = onOpenNowPlaying
                        )
                    }
                )
        ) {
            AnimatedContent(
                targetState = visualState,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(snap()).togetherWith(fadeOut(snap()))
                    } else {
                        fadeIn(tween(durationMillis = 220))
                            .togetherWith(fadeOut(tween(durationMillis = 150)))
                    }
                },
                label = "diContentFade",
                modifier = Modifier.fillMaxSize()
            ) { state ->
                when (state) {
                    DynamicIslandVisualState.COMPACT -> {
                        CompactIslandContent(
                            artworkUri = artworkUri,
                            title = title,
                            isPlaying = isPlaying,
                            scale = scale
                        )
                    }

                    DynamicIslandVisualState.TRACK_CHANGE -> {
                        TrackChangeIslandContent(
                            payload = trackPayload,
                            isPlaying = isPlaying,
                            reduceMotion = reduceMotion,
                            scale = scale
                        )
                    }

                    DynamicIslandVisualState.EXPANDED -> {
                        ExpandedIslandContent(
                            payload = trackPayload,
                            isPlaying = isPlaying,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            reduceMotion = reduceMotion,
                            scale = scale,
                            onTogglePlayPause = {
                                onUserInteraction()
                                onTogglePlayPause()
                            },
                            onNext = {
                                onUserInteraction()
                                onNext()
                            },
                            onPrevious = {
                                onUserInteraction()
                                onPrevious()
                            },
                            onSeekTo = { pos ->
                                onUserInteraction()
                                onSeekTo(pos)
                            },
                            onOpenNowPlaying = onOpenNowPlaying,
                            onUserInteraction = onUserInteraction
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactIslandContent(
    artworkUri: String?,
    title: String,
    isPlaying: Boolean,
    scale: Float
) {
    val artSize = (24f * scale).dp
    val padH = (5f * scale).dp
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = padH),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        ArtworkThumbnail(
            artworkUri = artworkUri,
            contentDescription = title,
            cornerRadius = artSize / 2f,
            decodeSizeDp = 48.dp,
            modifier = Modifier.size(artSize)
        )
        Box(
            modifier = Modifier.padding(end = (3f * scale).dp),
            contentAlignment = Alignment.Center
        ) {
            AudioVisualizerBars(
                isPlaying = isPlaying,
                color = Color.White,
                barWidth = (2.2f * scale).dp.coerceAtLeast(2.dp),
                maxBarHeight = (13f * scale).dp
            )
        }
    }
}

@Composable
private fun TrackChangeIslandContent(
    payload: IslandTrackPayload,
    isPlaying: Boolean,
    reduceMotion: Boolean,
    scale: Float
) {
    val artSize = (36f * scale).dp
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = (10f * scale).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Animation (c): Track change short slide + fade (~180 ms)
        AnimatedContent(
            targetState = payload,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(snap()).togetherWith(fadeOut(snap()))
                } else {
                    (slideInHorizontally(tween(180)) { it / 5 } + fadeIn(tween(180)))
                        .togetherWith(slideOutHorizontally(tween(160)) { -it / 5 } + fadeOut(tween(150)))
                }
            },
            label = "diTrackChangeBanner",
            modifier = Modifier.weight(1f)
        ) { track ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtworkThumbnail(
                    artworkUri = track.artworkUri,
                    contentDescription = track.title,
                    cornerRadius = (9f * scale).dp,
                    decodeSizeDp = 64.dp,
                    modifier = Modifier.size(artSize)
                )
                Spacer(modifier = Modifier.width((10f * scale).dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title.ifBlank { "Unknown Track" },
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = (12.5f * scale).sp),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist.ifBlank { "Unknown Artist" },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = (10.5f * scale).sp),
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width((8f * scale).dp))
        AudioVisualizerBars(
            isPlaying = isPlaying,
            color = Color.White,
            barWidth = (2.3f * scale).dp.coerceAtLeast(2.dp),
            maxBarHeight = (14f * scale).dp
        )
    }
}

@Composable
private fun ExpandedIslandContent(
    payload: IslandTrackPayload,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    reduceMotion: Boolean,
    scale: Float,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onUserInteraction: () -> Unit
) {
    val artSize = (46f * scale).dp.coerceAtMost(58.dp)
    val safeDuration = durationMs.coerceAtLeast(0L)
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(positionMs.coerceIn(0L, safeDuration).toFloat()) }
    val displayPosMs = if (isScrubbing) scrubValue.toLong() else positionMs.coerceIn(0L, safeDuration)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = (14f * scale).dp, vertical = (10f * scale).dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header row: Artwork (tap opens Now Playing) + Title/Artist + Visualizer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Animation (c): Track change short slide + fade (~180 ms)
            AnimatedContent(
                targetState = payload,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(snap()).togetherWith(fadeOut(snap()))
                    } else {
                        (slideInHorizontally(tween(180)) { it / 6 } + fadeIn(tween(180)))
                            .togetherWith(slideOutHorizontally(tween(150)) { -it / 6 } + fadeOut(tween(140)))
                    }
                },
                label = "diTrackChangeExpanded",
                modifier = Modifier.weight(1f)
            ) { track ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ArtworkThumbnail(
                        artworkUri = track.artworkUri,
                        contentDescription = "Open Now Playing",
                        cornerRadius = (10f * scale).dp,
                        decodeSizeDp = 96.dp,
                        modifier = Modifier
                            .size(artSize)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onOpenNowPlaying
                            )
                    )
                    Spacer(modifier = Modifier.width((10f * scale).dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title.ifBlank { "Unknown Track" },
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = (13.5f * scale).sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = track.artist.ifBlank { "Unknown Artist" },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = (11.5f * scale).sp),
                            color = Color.White.copy(alpha = 0.68f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            AudioVisualizerBars(
                isPlaying = isPlaying,
                color = Color.White,
                barWidth = 2.4.dp,
                maxBarHeight = 14.dp
            )
        }

        // Timeline row reusing existing AbirJointSeekBar with forced dark overlay colors
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = formatDuration(displayPosMs),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1
            )
            AbirJointSeekBar(
                value = displayPosMs.toFloat(),
                onValueChange = { newVal ->
                    isScrubbing = true
                    scrubValue = newVal
                    onUserInteraction()
                },
                onValueChangeFinished = {
                    isScrubbing = false
                    onSeekTo(scrubValue.toLong())
                },
                valueRange = 0f..safeDuration.coerceAtLeast(1L).toFloat(),
                enabled = safeDuration > 0L,
                forceDarkOverlayColors = true,
                modifier = Modifier
                    .weight(1f)
                    .height(18.dp)
            )
            Text(
                text = formatDuration(safeDuration),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1
            )
        }

        // Playback controls row (48.dp touch targets)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = AbirIcons.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.size(48.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) AbirIcons.Pause else AbirIcons.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(
                onClick = onNext,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = AbirIcons.SkipNext,
                    contentDescription = "Next track",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

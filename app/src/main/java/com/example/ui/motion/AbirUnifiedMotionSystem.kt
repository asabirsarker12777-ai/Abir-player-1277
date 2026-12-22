package com.example.ui.motion

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.model.AudioPlaybackState

/**
 * ABIR Unified Motion System (AUMS)
 *
 * Coordinated, lightweight motion architecture driving:
 * - Joint Motion Coordinator (shared state & transition progress)
 * - Shared Element Transition Manager (stable transition keys & scoped locals)
 * - Morphing Layout Controller (continuous interpolation helpers)
 * - Motion Timeline Controller & Spring Physics Controller (synchronized specs)
 * - Artwork Transition Controller (directional track-to-track transitions)
 * - Playback State Synchronizer (single-source-of-truth timeline state)
 */

enum class AumsTrackDirection(val sign: Int) {
    NEXT(1),
    PREVIOUS(-1),
    NEUTRAL(0)
}

/**
 * Shared Element Transition Manager:
 * Deterministic transition keys keeping Mini Player, Full Music Player, and
 * Music Library cards visually connected without key collisions.
 */
object AumsTransitionKeys {
    fun artwork(trackUri: String): String = "aums_art_$trackUri"
    fun libraryArtwork(trackUri: String): String = "aums_lib_art_$trackUri"
    fun title(trackUri: String): String = "aums_title_$trackUri"
    fun artist(trackUri: String): String = "aums_artist_$trackUri"
    fun surface(): String = "aums_player_surface"
    fun playPause(): String = "aums_ctrl_play_pause"
    fun next(): String = "aums_ctrl_next"
}

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalAumsSharedScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAumsAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Spring Physics Controller & Motion Timeline Controller:
 * One centralized set of spring and timing specs so every linked UI element
 * moves along a unified, phase-locked physical curve.
 */
object AumsMotionSpecs {
    const val BASE_DURATION_MS = 280
    const val TRACK_TRANSITION_MS = 280
    const val PALETTE_MORPH_MS = 420
    const val SCRUB_SETTLE_MS = 140

    fun <T> expansionSpring(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(1)
        else spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)

    fun <T> snapSpring(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(1)
        else spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium)

    fun <T> gestureReleaseSpring(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(1)
        else spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)

    fun <T> controlPressSpring(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(1)
        else spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)

    fun paletteColorSpec(reduceMotion: Boolean): FiniteAnimationSpec<Color> =
        if (reduceMotion) tween(1)
        else tween(durationMillis = PALETTE_MORPH_MS, easing = FastOutSlowInEasing)

    fun progressTickSpec(reduceMotion: Boolean, isDragging: Boolean): FiniteAnimationSpec<Float> =
        if (reduceMotion || isDragging) tween(1)
        else tween(durationMillis = SCRUB_SETTLE_MS, easing = FastOutSlowInEasing)

    @OptIn(ExperimentalSharedTransitionApi::class)
    fun sharedBoundsTransform(reduceMotion: Boolean): BoundsTransform = BoundsTransform { _, _ ->
        if (reduceMotion) tween(1)
        else spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
    }

    /**
     * Directional song-to-song transition used synchronously by artwork,
     * song title, artist name, and metadata badges.
     */
    fun trackContentTransform(
        direction: AumsTrackDirection,
        reduceMotion: Boolean,
        offsetFraction: Float = 0.24f
    ): ContentTransform {
        if (reduceMotion || direction == AumsTrackDirection.NEUTRAL) {
            return fadeIn(tween(if (reduceMotion) 1 else 200, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(if (reduceMotion) 1 else 150, easing = FastOutSlowInEasing))
        }
        val sign = direction.sign
        return (slideInHorizontally(
            animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            initialOffsetX = { width -> (width * offsetFraction * sign).toInt() }
        ) + fadeIn(
            animationSpec = tween(TRACK_TRANSITION_MS, easing = FastOutSlowInEasing)
        ) + scaleIn(
            initialScale = 0.94f,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
        )) togetherWith (slideOutHorizontally(
            animationSpec = spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMedium),
            targetOffsetX = { width -> (-width * offsetFraction * sign).toInt() }
        ) + fadeOut(
            animationSpec = tween((TRACK_TRANSITION_MS * 0.72f).toInt(), easing = FastOutSlowInEasing)
        ) + scaleOut(
            targetScale = 0.94f,
            animationSpec = tween((TRACK_TRANSITION_MS * 0.72f).toInt(), easing = FastOutSlowInEasing)
        ))
    }

    /**
     * Coordinated metadata line transition with slightly softer travel than artwork.
     */
    fun metadataTransform(
        direction: AumsTrackDirection,
        reduceMotion: Boolean
    ): ContentTransform = trackContentTransform(
        direction = direction,
        reduceMotion = reduceMotion,
        offsetFraction = 0.14f
    )
}

/**
 * Morphing Layout Controller:
 * Interpolates continuous visual properties from one normalized progress value
 * (`0f` = collapsed Mini Player, `1f` = expanded Full Music Player).
 */
@Immutable
data class PlayerMorphMetrics(
    val artworkSize: Dp,
    val artworkCornerRadius: Dp,
    val titleSize: TextUnit,
    val artistSize: TextUnit,
    val controlSpacing: Dp,
    val backdropAlpha: Float,
    val surfaceCornerRadius: Dp
)

object MorphingLayoutController {
    fun computeMetrics(
        expansionProgress: Float,
        expandedArtworkSize: Dp = 288.dp
    ): PlayerMorphMetrics {
        val p = expansionProgress.coerceIn(0f, 1f)
        return PlayerMorphMetrics(
            artworkSize = lerp(42.dp, expandedArtworkSize, p),
            artworkCornerRadius = lerp(10.dp, 24.dp, p),
            titleSize = lerp(14.sp, 24.sp, p),
            artistSize = lerp(12.sp, 16.sp, p),
            controlSpacing = lerp(6.dp, 18.dp, p),
            backdropAlpha = lerp(0f, 1f, p),
            surfaceCornerRadius = lerp(18.dp, 0.dp, p)
        )
    }

    /**
     * Computes live dismissal visual transform while swiping down the Full Player.
     */
    fun dismissalScale(dragFraction: Float): Float = lerp(1f, 0.90f, dragFraction.coerceIn(0f, 1f))
    fun dismissalCornerRadius(dragFraction: Float): Dp = lerp(0.dp, 28.dp, dragFraction.coerceIn(0f, 1f))
    fun dismissalAlpha(dragFraction: Float): Float = lerp(1f, 0.86f, dragFraction.coerceIn(0f, 1f))
}

/**
 * Playback State Synchronizer:
 * One authoritative timeline state shared across seekbar, mini player progress bar,
 * elapsed time label, and total duration label.
 */
@Immutable
data class SynchronizedTimelineState(
    val positionMs: Long,
    val bufferedMs: Long,
    val durationMs: Long,
    val progressFraction: Float,
    val bufferedFraction: Float,
    val isLiveOrUnknown: Boolean
)

object PlaybackStateSynchronizer {
    fun compute(
        positionMs: Long,
        durationMs: Long,
        bufferedMs: Long = 0L
    ): SynchronizedTimelineState {
        val safeDur = durationMs.coerceAtLeast(0L)
        if (safeDur <= 0L) {
            return SynchronizedTimelineState(
                positionMs = positionMs.coerceAtLeast(0L),
                bufferedMs = bufferedMs.coerceAtLeast(0L),
                durationMs = 0L,
                progressFraction = 0f,
                bufferedFraction = 0f,
                isLiveOrUnknown = true
            )
        }
        val clampedPos = positionMs.coerceIn(0L, safeDur)
        val clampedBuf = bufferedMs.coerceIn(clampedPos, safeDur)
        return SynchronizedTimelineState(
            positionMs = clampedPos,
            bufferedMs = clampedBuf,
            durationMs = safeDur,
            progressFraction = (clampedPos.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f),
            bufferedFraction = (clampedBuf.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f),
            isLiveOrUnknown = false
        )
    }

    fun fromAudioState(state: AudioPlaybackState, overridePositionMs: Long? = null): SynchronizedTimelineState {
        val effectivePos = overridePositionMs ?: state.positionMs
        return compute(
            positionMs = effectivePos,
            durationMs = state.durationMs,
            bufferedMs = state.bufferedPositionMs
        )
    }
}

/**
 * Joint Motion Coordinator:
 * Single observable state hub for player expansion, dismissal gesture progress,
 * track-switching direction, and artwork focus mode.
 */
@Stable
class JointMotionCoordinator {
    var isExpanded by mutableStateOf(false)
        private set

    var dismissDragFraction by mutableFloatStateOf(0f)
        private set

    var trackDirection by mutableStateOf(AumsTrackDirection.NEUTRAL)
        private set

    var isFocusVisualMode by mutableStateOf(false)
        private set

    var lastTrackKey by mutableStateOf<String?>(null)
        private set

    var lastTrackIndex by mutableIntStateOf(-1)
        private set

    fun updateExpanded(expanded: Boolean) {
        isExpanded = expanded
        if (!expanded) {
            dismissDragFraction = 0f
            isFocusVisualMode = false
        }
    }

    fun updateDismissDrag(fraction: Float) {
        dismissDragFraction = fraction.coerceIn(0f, 1f)
    }

    fun resetDismissDrag() {
        dismissDragFraction = 0f
    }

    fun toggleFocusVisualMode() {
        isFocusVisualMode = !isFocusVisualMode
    }

    fun signalTrackAction(direction: AumsTrackDirection) {
        trackDirection = direction
    }

    /**
     * Resolves directional motion when track changes automatically or via Queue/Next/Previous.
     */
    fun onTrackObserved(trackUri: String?, trackIndex: Int) {
        if (trackUri == null) {
            lastTrackKey = null
            lastTrackIndex = -1
            trackDirection = AumsTrackDirection.NEUTRAL
            return
        }
        val prevKey = lastTrackKey
        if (prevKey != null && prevKey != trackUri) {
            if (trackDirection == AumsTrackDirection.NEUTRAL) {
                trackDirection = when {
                    trackIndex >= 0 && lastTrackIndex >= 0 && trackIndex > lastTrackIndex -> AumsTrackDirection.NEXT
                    trackIndex >= 0 && lastTrackIndex >= 0 && trackIndex < lastTrackIndex -> AumsTrackDirection.PREVIOUS
                    else -> AumsTrackDirection.NEXT
                }
            }
        }
        lastTrackKey = trackUri
        lastTrackIndex = trackIndex
    }

    val effectiveMorphProgress: Float
        get() = if (isExpanded) (1f - dismissDragFraction).coerceIn(0f, 1f) else 0f
}

@Composable
fun rememberJointMotionCoordinator(): JointMotionCoordinator = remember {
    JointMotionCoordinator()
}

/**
 * Tracks directional changes between songs safely across recompositions.
 */
@Composable
fun rememberTrackTransitionDirection(
    coordinator: JointMotionCoordinator,
    trackUri: String?,
    trackIndex: Int
): AumsTrackDirection {
    LaunchedEffect(trackUri, trackIndex) {
        coordinator.onTrackObserved(trackUri, trackIndex)
    }
    return coordinator.trackDirection
}

/**
 * Reusable spring-based press scale feedback for coordinated playback controls.
 */
fun Modifier.aumsSpringPress(
    interactionSource: InteractionSource,
    reduceMotion: Boolean = false,
    pressedScale: Float = 0.91f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) pressedScale else 1f,
        animationSpec = AumsMotionSpecs.controlPressSpring(reduceMotion),
        label = "aumsSpringPressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Helper to avoid unused warning if callers prefer Compose-level direction resolution.
 */
@Suppress("unused")
fun resolveTrackDirection(
    previousIndex: Int,
    nextIndex: Int,
    explicitDirection: AumsTrackDirection = AumsTrackDirection.NEUTRAL
): AumsTrackDirection = when {
    explicitDirection != AumsTrackDirection.NEUTRAL -> explicitDirection
    previousIndex >= 0 && nextIndex > previousIndex -> AumsTrackDirection.NEXT
    previousIndex >= 0 && nextIndex < previousIndex -> AumsTrackDirection.PREVIOUS
    else -> AumsTrackDirection.NEUTRAL
}

/**
 * Helper returning shared bounds AnimatedContent transition for non-shared fallbacks.
 */
@Suppress("unused")
fun AnimatedContentTransitionScope<Boolean>.playerSheetFallbackTransform(
    reduceMotion: Boolean
): ContentTransform {
    if (reduceMotion) {
        return fadeIn(tween(1)) togetherWith fadeOut(tween(1))
    }
    return (fadeIn(tween(AumsMotionSpecs.BASE_DURATION_MS, easing = FastOutSlowInEasing)) +
        scaleIn(initialScale = 0.95f, animationSpec = AumsMotionSpecs.expansionSpring(false))) togetherWith
        (fadeOut(tween(200, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.95f, animationSpec = AumsMotionSpecs.snapSpring(false)))
}

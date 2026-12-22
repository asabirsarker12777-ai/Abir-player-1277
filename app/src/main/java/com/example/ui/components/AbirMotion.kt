package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.DownloadStatus
import com.example.ui.theme.ErrorCoral

/**
 * Lightweight, unified motion tokens using standard Jetpack Compose animation APIs.
 * Designed for 60 FPS on mid-range and low-end Android devices with zero heavy shaders.
 */
object AbirMotionTokens {
    const val DURATION_FAST_MS = 150
    const val DURATION_STANDARD_MS = 220
    const val DURATION_MEDIUM_MS = 280
    const val DURATION_THEME_MS = 210

    val EasingStandard = FastOutSlowInEasing

    fun <T> standardSpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> bouncySpring() = spring<T>(
        dampingRatio = 0.58f,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> fastTween() = tween<T>(
        durationMillis = DURATION_FAST_MS,
        easing = EasingStandard
    )

    fun <T> standardTween() = tween<T>(
        durationMillis = DURATION_STANDARD_MS,
        easing = EasingStandard
    )

    fun modalTransform(reduceMotion: Boolean): ContentTransform = if (reduceMotion) {
        fadeIn(tween(1)) togetherWith fadeOut(tween(1))
    } else {
        (fadeIn(tween(DURATION_STANDARD_MS, easing = EasingStandard)) +
            scaleIn(initialScale = 0.96f, animationSpec = tween(DURATION_STANDARD_MS, easing = EasingStandard))) togetherWith
            (fadeOut(tween(DURATION_FAST_MS, easing = EasingStandard)) +
                scaleOut(targetScale = 0.96f, animationSpec = tween(DURATION_FAST_MS, easing = EasingStandard)))
    }
}

/**
 * Reads Android's accessibility animator duration scale to honor Reduce Motion preferences.
 * Gracefully defaults to false in headless/test environments.
 */
@Composable
fun rememberReduceMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Coordinated Play <-> Pause icon morph with scale and subtle rotation transition.
 */
@Composable
fun MorphingPlayPauseIcon(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    val reduceMotion = rememberReduceMotionEnabled()
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
            } else {
                (fadeIn(tween(160)) + scaleIn(initialScale = 0.65f, animationSpec = AbirMotionTokens.bouncySpring())) togetherWith
                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.72f))
            }
        },
        label = "morphPlayPause",
        modifier = modifier
    ) { playing ->
        Icon(
            imageVector = if (playing) AbirIcons.Pause else AbirIcons.PlayArrow,
            contentDescription = if (playing) "Pause" else "Play",
            tint = tint,
            modifier = Modifier.size(size)
        )
    }
}

/**
 * Favorite heart icon morph with a spring pop burst when favorited.
 */
@Composable
fun MorphingFavoriteIcon(
    isFavorite: Boolean,
    activeTint: Color,
    inactiveTint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 21.dp
) {
    val reduceMotion = rememberReduceMotionEnabled()
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(isFavorite, reduceMotion) {
        if (isFavorite && !reduceMotion) {
            popScale.snapTo(0.76f)
            popScale.animateTo(1.20f, animationSpec = tween(110, easing = FastOutSlowInEasing))
            popScale.animateTo(1f, animationSpec = AbirMotionTokens.bouncySpring())
        } else {
            popScale.snapTo(1f)
        }
    }
    val tint by animateColorAsState(
        targetValue = if (isFavorite) activeTint else inactiveTint,
        animationSpec = if (reduceMotion) tween(1) else AbirMotionTokens.fastTween(),
        label = "favoriteTint"
    )
    Icon(
        imageVector = if (isFavorite) AbirIcons.Favorite else AbirIcons.FavoriteBorder,
        contentDescription = if (isFavorite) "Remove favorite" else "Favorite",
        tint = tint,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
    )
}

/**
 * Lightweight 3-bar audio level visualizer that automatically stops animating
 * when paused, off-screen, or when Reduce Motion is enabled.
 */
@Composable
fun AudioVisualizerBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    barWidth: Dp = 3.dp,
    maxBarHeight: Dp = 16.dp
) {
    val reduceMotion = rememberReduceMotionEnabled()
    val active = isPlaying && !reduceMotion

    val h1: Float
    val h2: Float
    val h3: Float
    if (active) {
        val transition = rememberInfiniteTransition(label = "audioViz")
        val a1 by transition.animateFloat(
            initialValue = 0.30f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "vizBar1"
        )
        val a2 by transition.animateFloat(
            initialValue = 0.85f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(410, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "vizBar2"
        )
        val a3 by transition.animateFloat(
            initialValue = 0.42f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(640, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "vizBar3"
        )
        h1 = a1
        h2 = a2
        h3 = a3
    } else {
        h1 = if (isPlaying) 0.55f else 0.28f
        h2 = if (isPlaying) 0.88f else 0.42f
        h3 = if (isPlaying) 0.65f else 0.28f
    }

    Row(
        modifier = modifier.height(maxBarHeight),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(h1, h2, h3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .fillMaxHeight(fraction.coerceIn(0.2f, 1f))
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

/**
 * Download status ring/badge that morphs smoothly from live progress -> checkmark on completion.
 */
@Composable
fun DownloadStatusMorphBadge(
    status: DownloadStatus,
    progressFraction: Float,
    accentColor: Color,
    mutedColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    val reduceMotion = rememberReduceMotionEnabled()
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) tween(1) else tween(220, easing = FastOutSlowInEasing),
        label = "dlMorphProgress"
    )
    val badgeKey = when (status) {
        DownloadStatus.COMPLETED -> "done"
        DownloadStatus.FAILED, DownloadStatus.CANCELED -> "err"
        DownloadStatus.PAUSED -> "pause"
        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> "run"
    }
    AnimatedContent(
        targetState = badgeKey,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
            } else {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.72f, animationSpec = AbirMotionTokens.bouncySpring())) togetherWith
                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.78f))
            }
        },
        label = "dlStatusBadge",
        modifier = modifier
    ) { state ->
        when (state) {
            "done" -> Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AbirIcons.Check,
                    contentDescription = "Completed",
                    tint = accentColor,
                    modifier = Modifier.size(size * 0.62f)
                )
            }
            "err" -> Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(ErrorCoral.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AbirIcons.ErrorOutline,
                    contentDescription = "Failed",
                    tint = ErrorCoral,
                    modifier = Modifier.size(size * 0.62f)
                )
            }
            "pause" -> Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(mutedColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AbirIcons.Pause,
                    contentDescription = "Paused",
                    tint = mutedColor,
                    modifier = Modifier.size(size * 0.58f)
                )
            }
            else -> Box(
                modifier = Modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                if (animatedProgress > 0.01f) {
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        strokeWidth = 2.5.dp,
                        color = accentColor,
                        trackColor = accentColor.copy(alpha = 0.18f),
                        modifier = Modifier.size(size)
                    )
                } else {
                    CircularProgressIndicator(
                        strokeWidth = 2.5.dp,
                        color = accentColor,
                        trackColor = accentColor.copy(alpha = 0.18f),
                        modifier = Modifier.size(size)
                    )
                }
            }
        }
    }
}

/**
 * Lightweight section/card reveal animation honoring Reduce Motion.
 */
@Composable
fun AnimatedSectionReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = rememberReduceMotionEnabled()
    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) {
            fadeIn(tween(1))
        } else {
            fadeIn(tween(AbirMotionTokens.DURATION_STANDARD_MS, easing = AbirMotionTokens.EasingStandard)) +
                slideInVertically(
                    animationSpec = AbirMotionTokens.standardTween(),
                    initialOffsetY = { it / 8 }
                )
        },
        exit = if (reduceMotion) {
            fadeOut(tween(1))
        } else {
            fadeOut(tween(AbirMotionTokens.DURATION_FAST_MS, easing = AbirMotionTokens.EasingStandard)) +
                slideOutVertically(
                    animationSpec = AbirMotionTokens.fastTween(),
                    targetOffsetY = { it / 10 }
                )
        },
        modifier = modifier
    ) {
        content()
    }
}

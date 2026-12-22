package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * First-open staggered entrance modifier for the first 8 visible list items.
 * Fades in and rises 16 dp with a 30 ms per-item stagger ONLY on first appearance
 * after app start or tab open; never replays while scrolling and immediately
 * no-ops when reduce-motion is enabled.
 */
fun Modifier.firstVisitListEntrance(
    index: Int,
    itemKey: String,
    animatedKeys: MutableSet<String>,
    reduceMotion: Boolean
): Modifier = composed {
    if (reduceMotion || index >= 8 || animatedKeys.contains(itemKey)) {
        animatedKeys.add(itemKey)
        return@composed this
    }

    val startOffsetPx = with(LocalDensity.current) { 16.dp.toPx() }
    val alphaAnim = remember(itemKey) { Animatable(0f) }
    val offsetYAnim = remember(itemKey) { Animatable(startOffsetPx) }

    LaunchedEffect(itemKey) {
        if (animatedKeys.contains(itemKey)) {
            alphaAnim.snapTo(1f)
            offsetYAnim.snapTo(0f)
            return@LaunchedEffect
        }
        animatedKeys.add(itemKey)
        delay(index * 30L)
        launch {
            alphaAnim.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
        launch {
            offsetYAnim.animateTo(0f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
    }

    graphicsLayer {
        alpha = alphaAnim.value
        translationY = offsetYAnim.value
    }
}

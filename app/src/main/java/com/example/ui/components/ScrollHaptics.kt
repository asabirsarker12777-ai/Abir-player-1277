package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Velocity

private fun performBoundaryVibration(context: Context, haptic: HapticFeedback) {
    val vibrated = runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(28L)
            }
            true
        } else {
            false
        }
    }.getOrDefault(false)

    if (!vibrated) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
}

@Composable
fun rememberBoundaryVibrationState(): Pair<LazyListState, NestedScrollConnection> {
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val tracker = remember {
        object {
            var lastHitMs = 0L
            var overscrollNotified = false
        }
    }

    // Detects fling/programmatic scroll reaching the top or bottom boundary
    LaunchedEffect(listState) {
        var wasScrolling = false
        var prevCanBackward = listState.canScrollBackward
        var prevCanForward = listState.canScrollForward

        snapshotFlow {
            Triple(
                listState.isScrollInProgress,
                listState.canScrollBackward,
                listState.canScrollForward
            )
        }.collect { (isScrolling, canBackward, canForward) ->
            val isScrollable = canBackward || canForward
            if ((isScrolling || wasScrolling) && isScrollable) {
                val hitTop = prevCanBackward && !canBackward
                val hitBottom = prevCanForward && !canForward
                val now = System.currentTimeMillis()
                if ((hitTop || hitBottom) && now - tracker.lastHitMs > 280L) {
                    tracker.lastHitMs = now
                    tracker.overscrollNotified = true
                    performBoundaryVibration(context, haptic)
                }
            }
            if (canBackward && canForward) {
                tracker.overscrollNotified = false
            }
            wasScrolling = isScrolling
            prevCanBackward = canBackward
            prevCanForward = canForward
        }
    }

    // Detects user trying to drag past the top or bottom boundary even when already at an edge
    val connection = remember(listState, context, haptic) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    val isScrollable = listState.canScrollBackward || listState.canScrollForward
                    val hitTopAttempt = available.y > 6f && !listState.canScrollBackward && isScrollable
                    val hitBottomAttempt = available.y < -6f && !listState.canScrollForward && isScrollable
                    if ((hitTopAttempt || hitBottomAttempt) && !tracker.overscrollNotified) {
                        val now = System.currentTimeMillis()
                        if (now - tracker.lastHitMs > 280L) {
                            tracker.lastHitMs = now
                            tracker.overscrollNotified = true
                            performBoundaryVibration(context, haptic)
                        }
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                tracker.overscrollNotified = false
                return Velocity.Zero
            }
        }
    }

    return listState to connection
}

@Composable
fun rememberBoundaryGridVibrationState(): Pair<LazyGridState, NestedScrollConnection> {
    val gridState = rememberLazyGridState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val tracker = remember {
        object {
            var lastHitMs = 0L
            var overscrollNotified = false
        }
    }

    LaunchedEffect(gridState) {
        var wasScrolling = false
        var prevCanBackward = gridState.canScrollBackward
        var prevCanForward = gridState.canScrollForward

        snapshotFlow {
            Triple(
                gridState.isScrollInProgress,
                gridState.canScrollBackward,
                gridState.canScrollForward
            )
        }.collect { (isScrolling, canBackward, canForward) ->
            val isScrollable = canBackward || canForward
            if ((isScrolling || wasScrolling) && isScrollable) {
                val hitTop = prevCanBackward && !canBackward
                val hitBottom = prevCanForward && !canForward
                val now = System.currentTimeMillis()
                if ((hitTop || hitBottom) && now - tracker.lastHitMs > 280L) {
                    tracker.lastHitMs = now
                    tracker.overscrollNotified = true
                    performBoundaryVibration(context, haptic)
                }
            }
            if (canBackward && canForward) {
                tracker.overscrollNotified = false
            }
            wasScrolling = isScrolling
            prevCanBackward = canBackward
            prevCanForward = canForward
        }
    }

    val connection = remember(gridState, context, haptic) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    val isScrollable = gridState.canScrollBackward || gridState.canScrollForward
                    val hitTopAttempt = available.y > 6f && !gridState.canScrollBackward && isScrollable
                    val hitBottomAttempt = available.y < -6f && !gridState.canScrollForward && isScrollable
                    if ((hitTopAttempt || hitBottomAttempt) && !tracker.overscrollNotified) {
                        val now = System.currentTimeMillis()
                        if (now - tracker.lastHitMs > 280L) {
                            tracker.lastHitMs = now
                            tracker.overscrollNotified = true
                            performBoundaryVibration(context, haptic)
                        }
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                tracker.overscrollNotified = false
                return Velocity.Zero
            }
        }
    }

    return gridState to connection
}

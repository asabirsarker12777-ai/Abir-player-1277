package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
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

/**
 * Heavy tactile thud for long-press, 3-dot glass action menu, and primary reveals.
 */
fun performMenuVibration(context: Context, haptic: HapticFeedback) {
    performWaveformOrPulse(
        context = context,
        haptic = haptic,
        timings = longArrayOf(0L, 26L, 16L, 48L),
        amplitudes = intArrayOf(0, 235, 0, 255),
        fallbackDurationMs = 52L,
        fallbackType = HapticFeedbackType.LongPress
    )
}

/**
 * Crisp, weighty mechanical click for buttons, tabs, switches, and segmented controls.
 */
fun performTapVibration(context: Context, haptic: HapticFeedback, durationMs: Long = 28L) {
    performOneShotVibration(
        context = context,
        haptic = haptic,
        durationMs = durationMs,
        amplitude = 255,
        fallbackType = HapticFeedbackType.LongPress
    )
}

/**
 * Satisfying double-pulse haptic for update ready, save confirmation, and refresh completion.
 */
fun performConfirmVibration(context: Context, haptic: HapticFeedback) {
    performWaveformOrPulse(
        context = context,
        haptic = haptic,
        timings = longArrayOf(0L, 22L, 20L, 38L),
        amplitudes = intArrayOf(0, 220, 0, 255),
        fallbackDurationMs = 46L,
        fallbackType = HapticFeedbackType.LongPress
    )
}

private fun performBoundaryVibration(context: Context, haptic: HapticFeedback) {
    performOneShotVibration(
        context = context,
        haptic = haptic,
        durationMs = 38L,
        amplitude = 255,
        fallbackType = HapticFeedbackType.LongPress
    )
}

@Volatile
private var cachedVibrator: Vibrator? = null
@Volatile
private var vibratorResolved: Boolean = false

private fun resolveVibrator(context: Context): Vibrator? {
    if (vibratorResolved) return cachedVibrator
    val appCtx = context.applicationContext ?: context
    val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    cachedVibrator = vib
    vibratorResolved = true
    return vib
}

private fun dispatchVibrationEffect(vibrator: Vibrator, effect: VibrationEffect) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val attrs = VibrationAttributes.Builder()
            .setUsage(VibrationAttributes.USAGE_TOUCH)
            .build()
        vibrator.vibrate(effect, attrs)
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(effect)
    }
}

private fun performWaveformOrPulse(
    context: Context,
    haptic: HapticFeedback,
    timings: LongArray,
    amplitudes: IntArray,
    fallbackDurationMs: Long,
    fallbackType: HapticFeedbackType
) {
    val vibrated = runCatching {
        val vibrator = resolveVibrator(context)
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createOneShot(fallbackDurationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                dispatchVibrationEffect(vibrator, effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(fallbackDurationMs)
            }
            true
        } else {
            false
        }
    }.getOrDefault(false)

    if (!vibrated) {
        haptic.performHapticFeedback(fallbackType)
    }
}

private fun performOneShotVibration(
    context: Context,
    haptic: HapticFeedback,
    durationMs: Long,
    amplitude: Int = 255,
    fallbackType: HapticFeedbackType
) {
    val vibrated = runCatching {
        val vibrator = resolveVibrator(context)
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val resolvedAmp = if (vibrator.hasAmplitudeControl()) {
                    amplitude.coerceIn(1, 255)
                } else {
                    VibrationEffect.DEFAULT_AMPLITUDE
                }
                dispatchVibrationEffect(
                    vibrator,
                    VibrationEffect.createOneShot(durationMs, resolvedAmp)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
            true
        } else {
            false
        }
    }.getOrDefault(false)

    if (!vibrated) {
        haptic.performHapticFeedback(fallbackType)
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

    LaunchedEffect(listState) {
        var wasScrolling = false
        var prevCanBackward = listState.canScrollBackward
        var prevCanForward = listState.canScrollForward

        snapshotFlow {
            (if (listState.isScrollInProgress) 1 else 0) or
                (if (listState.canScrollBackward) 2 else 0) or
                (if (listState.canScrollForward) 4 else 0)
        }.collect { mask ->
            val isScrolling = (mask and 1) != 0
            val canBackward = (mask and 2) != 0
            val canForward = (mask and 4) != 0
            val isScrollable = canBackward || canForward
            if ((isScrolling || wasScrolling) && isScrollable) {
                val hitTop = prevCanBackward && !canBackward
                val hitBottom = prevCanForward && !canForward
                val now = System.currentTimeMillis()
                if ((hitTop || hitBottom) && now - tracker.lastHitMs > 260L) {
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
                        if (now - tracker.lastHitMs > 260L) {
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
            (if (gridState.isScrollInProgress) 1 else 0) or
                (if (gridState.canScrollBackward) 2 else 0) or
                (if (gridState.canScrollForward) 4 else 0)
        }.collect { mask ->
            val isScrolling = (mask and 1) != 0
            val canBackward = (mask and 2) != 0
            val canForward = (mask and 4) != 0
            val isScrollable = canBackward || canForward
            if ((isScrolling || wasScrolling) && isScrollable) {
                val hitTop = prevCanBackward && !canBackward
                val hitBottom = prevCanForward && !canForward
                val now = System.currentTimeMillis()
                if ((hitTop || hitBottom) && now - tracker.lastHitMs > 260L) {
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
                        if (now - tracker.lastHitMs > 260L) {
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

package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class SnowflakeSpec(
    val startXFraction: Float,
    val initialYOffsetFraction: Float,
    val radiusDp: Float,
    val speedDpPerSec: Float,
    val swayAmplitudeDp: Float,
    val swayFrequency: Float,
    val swayPhase: Float,
    val windDriftDpPerSec: Float,
    val baseAlpha: Float,
    val isCrystal: Boolean
)

object SnowfallPhysics {
    fun generateSnowflakes(count: Int = 58, seed: Long = 101L): List<SnowflakeSpec> {
        if (count <= 0) return emptyList()
        val rng = Random(seed)
        return List(count) { idx ->
            val depth = rng.nextFloat() // 0f = distant tiny flake, 1f = close foreground flake
            SnowflakeSpec(
                startXFraction = rng.nextFloat(),
                initialYOffsetFraction = -0.05f - rng.nextFloat() * 0.85f,
                radiusDp = 1.8f + depth * 3.8f,
                speedDpPerSec = 95f + depth * 155f,
                swayAmplitudeDp = 8f + rng.nextFloat() * 18f,
                swayFrequency = 1.2f + rng.nextFloat() * 2.0f,
                swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
                windDriftDpPerSec = -10f + rng.nextFloat() * 26f,
                baseAlpha = 0.42f + depth * 0.50f,
                isCrystal = idx % 5 == 0 && depth > 0.55f
            )
        }
    }
}

@Composable
fun SnowfallOverlay(
    triggerId: Int,
    isRefreshing: Boolean,
    enabled: Boolean,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    if (!enabled || triggerId <= 0) return

    var isActive by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var globalAlpha by remember { mutableFloatStateOf(0f) }

    val flakes = remember(triggerId) {
        SnowfallPhysics.generateSnowflakes(
            count = 58,
            seed = 7919L + triggerId * 104729L
        )
    }

    LaunchedEffect(triggerId) {
        isActive = true
        elapsedSec = 0f
        globalAlpha = 1f
        var lastNanos = 0L
        val fadeInSec = 0.15f
        val fadeOutStartSec = 1.50f
        val fadeOutSec = 0.50f

        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = frameNanos
                elapsedSec += dt

                val fadeIn = (elapsedSec / fadeInSec).coerceIn(0f, 1f)
                val fadeOut = if (elapsedSec >= fadeOutStartSec) {
                    (1f - (elapsedSec - fadeOutStartSec) / fadeOutSec).coerceIn(0f, 1f)
                } else {
                    1f
                }

                globalAlpha = fadeIn * fadeOut
                if (elapsedSec >= fadeOutStartSec + fadeOutSec || (elapsedSec >= fadeOutStartSec && fadeOut <= 0.005f)) {
                    isActive = false
                }
            }
        }
    }

    if (!isActive || globalAlpha <= 0.005f) return

    val density = LocalDensity.current
    val resolvedFlakes = remember(flakes, density) {
        with(density) {
            flakes.map { flake ->
                ResolvedSnowflake(
                    startXFraction = flake.startXFraction,
                    initialYOffsetFraction = flake.initialYOffsetFraction,
                    radiusPx = flake.radiusDp.dp.toPx(),
                    speedPx = flake.speedDpPerSec.dp.toPx(),
                    swayPx = flake.swayAmplitudeDp.dp.toPx(),
                    windPx = flake.windDriftDpPerSec.dp.toPx(),
                    swayFrequency = flake.swayFrequency,
                    swayPhase = flake.swayPhase,
                    baseAlpha = flake.baseAlpha,
                    isCrystal = flake.isCrystal
                )
            }
        }
    }
    val flakeCoreColor = if (isDarkTheme) Color.White else Color(0xFF3B82F6)
    val flakeHaloColor = if (isDarkTheme) Color(0xFF93C5FD) else Color(0xFF93C5FD)
    val crystalHighlight = if (isDarkTheme) Color(0xFFE0F2FE) else Color.White

    Canvas(modifier = modifier.fillMaxSize()) {
        val widthPx = size.width
        val heightPx = size.height
        if (widthPx <= 0f || heightPx <= 0f) return@Canvas

        val t = elapsedSec
        val wrapHeight = heightPx * 1.15f

        resolvedFlakes.forEach { flake ->
            val radiusPx = flake.radiusPx
            val rawY = flake.initialYOffsetFraction * heightPx + flake.speedPx * t
            val y = if (rawY < -radiusPx * 3f) {
                rawY
            } else {
                ((rawY % wrapHeight) + wrapHeight) % wrapHeight - radiusPx * 2f
            }

            if (y < -radiusPx * 3f || y > heightPx + radiusPx * 3f) return@forEach

            val rawX = flake.startXFraction * widthPx +
                flake.windPx * t +
                sin(t * flake.swayFrequency + flake.swayPhase) * flake.swayPx
            val x = ((rawX % widthPx) + widthPx) % widthPx
            val alpha = (flake.baseAlpha * globalAlpha).coerceIn(0f, 1f)
            val center = Offset(x, y)

            // Soft frosty halo
            drawCircle(
                color = flakeHaloColor.copy(alpha = alpha * 0.28f),
                radius = radiusPx * 1.95f,
                center = center
            )

            // Main snow particle
            drawCircle(
                color = flakeCoreColor.copy(alpha = alpha),
                radius = radiusPx,
                center = center
            )

            // Delicate 6-point crystal sparkle on foreground flakes
            if (flake.isCrystal) {
                val arm = radiusPx * 1.75f
                val rot = t * 0.9f + flake.swayPhase
                for (k in 0 until 3) {
                    val angle = rot + k * (PI.toFloat() / 3f)
                    val dx = cos(angle) * arm
                    val dy = sin(angle) * arm
                    drawLine(
                        color = crystalHighlight.copy(alpha = alpha * 0.85f),
                        start = Offset(x - dx, y - dy),
                        end = Offset(x + dx, y + dy),
                        strokeWidth = (radiusPx * 0.34f).coerceAtLeast(1.2f),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

private data class ResolvedSnowflake(
    val startXFraction: Float,
    val initialYOffsetFraction: Float,
    val radiusPx: Float,
    val speedPx: Float,
    val swayPx: Float,
    val windPx: Float,
    val swayFrequency: Float,
    val swayPhase: Float,
    val baseAlpha: Float,
    val isCrystal: Boolean
)

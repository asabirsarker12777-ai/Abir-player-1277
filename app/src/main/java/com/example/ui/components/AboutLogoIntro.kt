package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.cos
import kotlin.math.exp

private const val INTRO_DURATION_MS = 1600
private const val PHASE_1_END = 0.7f / 1.6f   // 0.4375f -> 0.0 to 0.7 s (color mixing)
private const val PHASE_2_END = 1.2f / 1.6f   // 0.7500f -> 0.7 to 1.2 s (logo forms)

private data class IntroBlobSpec(
    val color: Color,
    val lightColor: Color,
    val startNorm: Offset,   // Relative to canvas half-size (-1..1 around center)
    val controlNorm: Offset, // Quadratic bezier control point for curved drift path
    val mergeNorm: Offset,   // Overlapping cluster position at end of Phase 1
    val radiusFactor: Float
)

// Colors sampled from ic_abir_app_logo.png: green, cyan, blue, violet, magenta + light accent
private val INTRO_BLOBS = listOf(
    IntroBlobSpec(
        color = Color(0xFF1EFF28),
        lightColor = Color(0xFF16CC2F),
        startNorm = Offset(-0.92f, -0.70f),
        controlNorm = Offset(-0.42f, -0.82f),
        mergeNorm = Offset(-0.22f, -0.22f),
        radiusFactor = 0.34f
    ),
    IntroBlobSpec(
        color = Color(0xFF00D4FF),
        lightColor = Color(0xFF00A8D6),
        startNorm = Offset(-0.98f, 0.24f),
        controlNorm = Offset(-0.56f, 0.56f),
        mergeNorm = Offset(-0.22f, 0.20f),
        radiusFactor = 0.33f
    ),
    IntroBlobSpec(
        color = Color(0xFF1E6BFF),
        lightColor = Color(0xFF1858E0),
        startNorm = Offset(0.95f, -0.58f),
        controlNorm = Offset(0.66f, -0.18f),
        mergeNorm = Offset(0.22f, -0.16f),
        radiusFactor = 0.35f
    ),
    IntroBlobSpec(
        color = Color(0xFF6A2DFF),
        lightColor = Color(0xFF5A24E0),
        startNorm = Offset(-0.56f, 0.94f),
        controlNorm = Offset(0.06f, 0.68f),
        mergeNorm = Offset(-0.04f, 0.24f),
        radiusFactor = 0.32f
    ),
    IntroBlobSpec(
        color = Color(0xFFFF00D6),
        lightColor = Color(0xFFD900B5),
        startNorm = Offset(0.94f, 0.72f),
        controlNorm = Offset(0.54f, 0.58f),
        mergeNorm = Offset(0.22f, 0.20f),
        radiusFactor = 0.33f
    ),
    IntroBlobSpec(
        color = Color(0xFFC8F8FF),
        lightColor = Color(0xFF8BE9FD),
        startNorm = Offset(0.10f, -0.94f),
        controlNorm = Offset(-0.20f, -0.28f),
        mergeNorm = Offset(0.0f, 0.0f),
        radiusFactor = 0.25f
    )
)

private val INTRO_ICON_GRADIENT = listOf(
    Color(0xFF1EFF28),
    Color(0xFF00D4FF),
    Color(0xFF1E6BFF),
    Color(0xFF6A2DFF),
    Color(0xFFFF00D6)
)

private fun easeOutCubic(t: Float): Float {
    val inv = 1f - t
    return 1f - inv * inv * inv
}

private fun smoothStep(t: Float): Float = t * t * (3f - 2f * t)

private fun phase2SpringCurve(t2: Float): Float {
    val clamped = t2.coerceIn(0f, 1f)
    val raw = 1f - exp(-4.0f * clamped) * cos(7.2f * clamped)
    return if (clamped > 0.85f) {
        val blend = (clamped - 0.85f) / 0.15f
        raw + (1f - raw) * blend
    } else {
        raw
    }
}

private fun quadBezier(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        x = u * u * p0.x + 2f * u * t * p1.x + t * t * p2.x,
        y = u * u * p0.y + 2f * u * t * p1.y + t * t * p2.y
    )
}

/**
 * Lightweight 1.6 s one-shot intro overlay for the About screen.
 * Driven by a single [Animatable] progress (0..1) using only Canvas draw ops and graphicsLayer.
 */
@Composable
internal fun AboutLogoIntro(
    isDark: Boolean,
    onRevealContent: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    var revealTriggered by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val logoSize = 116.dp
    val logoSizePx = with(density) { logoSize.toPx() }
    val liftDistancePx = with(density) { 80.dp.toPx() }
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = INTRO_DURATION_MS, easing = LinearEasing)
        ) {
            if (!revealTriggered && value >= PHASE_2_END) {
                revealTriggered = true
                onRevealContent()
            }
        }
        if (!revealTriggered) {
            revealTriggered = true
            onRevealContent()
        }
        if (!completed) {
            completed = true
            onFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (!completed) {
                        completed = true
                        if (!revealTriggered) {
                            revealTriggered = true
                            onRevealContent()
                        }
                        onFinished()
                    }
                }
            )
            .testTag("about_logo_intro"),
        contentAlignment = Alignment.Center
    ) {
        // Offscreen compositing ensures BlendMode.Plus mixes cleanly among the 6 blobs in dark mode
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = if (isDark) {
                        CompositingStrategy.Offscreen
                    } else {
                        CompositingStrategy.Auto
                    }
                }
        ) {
            val p = progress.value
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val halfW = size.width * 0.5f
            val halfH = size.height * 0.5f
            val minDim = size.minDimension

            // Phase 1 (0..0.7s) & fade-out during Phase 2 (0.7..1.2s): 6 radial-gradient color blobs
            if (p < PHASE_2_END) {
                val t1 = (p / PHASE_1_END).coerceIn(0f, 1f)
                val e1 = easeOutCubic(t1)
                val t2 = if (p > PHASE_1_END) {
                    ((p - PHASE_1_END) / (PHASE_2_END - PHASE_1_END)).coerceIn(0f, 1f)
                } else {
                    0f
                }

                val phase1FadeIn = (t1 / 0.22f).coerceIn(0f, 1f)
                val phase2FadeOut = 1f - smoothStep(t2)
                val basePeakAlpha = if (isDark) 0.78f else 0.88f
                val blobAlpha = basePeakAlpha * phase1FadeIn * phase2FadeOut
                val blobBlend = if (isDark) BlendMode.Plus else BlendMode.SrcOver
                val radiusScale = (0.76f + 0.28f * e1) * (1f - 0.36f * t2)

                if (blobAlpha > 0.01f) {
                    for (i in INTRO_BLOBS.indices) {
                        val blob = INTRO_BLOBS[i]
                        val startPos = Offset(cx + blob.startNorm.x * halfW, cy + blob.startNorm.y * halfH)
                        val ctrlPos = Offset(cx + blob.controlNorm.x * halfW, cy + blob.controlNorm.y * halfH)
                        val mergePos = Offset(cx + blob.mergeNorm.x * logoSizePx, cy + blob.mergeNorm.y * logoSizePx)

                        val curved = quadBezier(startPos, ctrlPos, mergePos, e1)
                        val pullToCenter = easeOutCubic(t2)
                        val blobCenter = Offset(
                            x = curved.x + (cx - curved.x) * pullToCenter,
                            y = curved.y + (cy - curved.y) * pullToCenter
                        )
                        val radius = (minDim * blob.radiusFactor * radiusScale).coerceAtLeast(1f)
                        val tint = if (isDark) blob.color else blob.lightColor

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tint.copy(alpha = blobAlpha),
                                    tint.copy(alpha = blobAlpha * 0.45f),
                                    Color.Transparent
                                ),
                                center = blobCenter,
                                radius = radius
                            ),
                            radius = radius,
                            center = blobCenter,
                            blendMode = blobBlend
                        )
                    }
                }
            }

            // Phase 2 (0.7..1.2s): rounded square (22% corner radius) filled with mixed icon gradient
            if (p >= PHASE_1_END && p < PHASE_2_END) {
                val t2 = ((p - PHASE_1_END) / (PHASE_2_END - PHASE_1_END)).coerceIn(0f, 1f)
                val springProgress = phase2SpringCurve(t2)
                val squareScale = 0.85f + 0.15f * springProgress
                val side = logoSizePx * squareScale
                val corner = side * 0.22f
                val topLeft = Offset(cx - side * 0.5f, cy - side * 0.5f)
                val squareAlpha = when {
                    t2 < 0.35f -> smoothStep(t2 / 0.35f)
                    else -> 1f - smoothStep(((t2 - 0.55f) / 0.45f).coerceIn(0f, 1f))
                }
                if (squareAlpha > 0.01f) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = INTRO_ICON_GRADIENT,
                            start = topLeft,
                            end = Offset(topLeft.x + side, topLeft.y + side)
                        ),
                        topLeft = topLeft,
                        size = Size(side, side),
                        cornerRadius = CornerRadius(corner, corner),
                        alpha = squareAlpha
                    )
                }
            }
        }

        // Real logo crossfades in during Phase 2 (0.7..1.2s) and lifts/fades out in Phase 3 (1.2..1.6s)
        Image(
            painter = painterResource(id = R.drawable.ic_abir_app_logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(logoSize)
                .graphicsLayer {
                    val p = progress.value
                    when {
                        p < PHASE_1_END -> {
                            alpha = 0f
                            scaleX = 0.85f
                            scaleY = 0.85f
                            translationY = 0f
                        }

                        p < PHASE_2_END -> {
                            val t2 = ((p - PHASE_1_END) / (PHASE_2_END - PHASE_1_END)).coerceIn(0f, 1f)
                            val springScale = 0.85f + 0.15f * phase2SpringCurve(t2)
                            alpha = smoothStep(((t2 - 0.20f) / 0.65f).coerceIn(0f, 1f))
                            scaleX = springScale
                            scaleY = springScale
                            translationY = 0f
                        }

                        else -> {
                            val t3 = ((p - PHASE_2_END) / (1f - PHASE_2_END)).coerceIn(0f, 1f)
                            val e3 = smoothStep(t3)
                            val handoffScale = 1f - 0.4f * e3
                            alpha = 1f - e3
                            scaleX = handoffScale
                            scaleY = handoffScale
                            translationY = -liftDistancePx * e3
                        }
                    }
                }
        )
    }
}

package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

// Exact 4.5-second timeline (in normalized 0f..1f progress)
internal const val ABOUT_INTRO_DURATION_MS = 4500
private const val T_WAVES_END = 1000f / 4500f        // 0.0–1.0 s: Waves enter from different directions
private const val T_SWIRL_END = 2000f / 4500f        // 1.0–2.0 s: Colors flow, swirl & blend together
private const val T_CONVERGE_END = 2500f / 4500f     // 2.0–2.5 s: Fluid converges tightly to center
private const val T_LOGO_FORM_END = 3500f / 4500f    // 2.5–3.5 s: Fluid transforms into original logo
private const val T_BRAND_REVEAL_END = 4000f / 4500f // 3.5–4.0 s: "ABIR PLAYER" fades in with tracking

// All 7 requested fusion colors
private val FUSION_RED = Color(0xFFFF2A4B)
private val FUSION_BLUE = Color(0xFF1E6BFF)
private val FUSION_PURPLE = Color(0xFF8A2BFF)
private val FUSION_CYAN = Color(0xFF00E5FF)
private val FUSION_GREEN = Color(0xFF1EFF5A)
private val FUSION_ORANGE = Color(0xFFFF7A18)
private val FUSION_MAGENTA = Color(0xFFFF00C8)

private val FUSION_RING_COLORS = listOf(
    FUSION_CYAN,
    FUSION_BLUE,
    FUSION_PURPLE,
    FUSION_MAGENTA,
    FUSION_RED,
    FUSION_ORANGE,
    FUSION_GREEN,
    FUSION_CYAN
)

private data class LiquidWaveSpec(
    val color: Color,
    val startAngleRad: Float,
    val swirlSign: Float,
    val radiusStartNorm: Float,
    val orbitRadiusNorm: Float,
    val widthFactor: Float,
    val phaseOffset: Float,
    val waveFreq: Float
)

private val LIQUID_WAVES = listOf(
    LiquidWaveSpec(FUSION_RED,     startAngleRad = -2.55f, swirlSign =  1f, radiusStartNorm = 1.28f, orbitRadiusNorm = 0.25f, widthFactor = 0.145f, phaseOffset = 0.0f, waveFreq = 2.6f),
    LiquidWaveSpec(FUSION_BLUE,    startAngleRad = -0.58f, swirlSign = -1f, radiusStartNorm = 1.26f, orbitRadiusNorm = 0.27f, widthFactor = 0.150f, phaseOffset = 1.1f, waveFreq = 2.3f),
    LiquidWaveSpec(FUSION_PURPLE,  startAngleRad =  0.72f, swirlSign =  1f, radiusStartNorm = 1.24f, orbitRadiusNorm = 0.22f, widthFactor = 0.138f, phaseOffset = 2.0f, waveFreq = 2.9f),
    LiquidWaveSpec(FUSION_CYAN,    startAngleRad = -1.62f, swirlSign = -1f, radiusStartNorm = 1.22f, orbitRadiusNorm = 0.24f, widthFactor = 0.140f, phaseOffset = 2.8f, waveFreq = 2.4f),
    LiquidWaveSpec(FUSION_GREEN,   startAngleRad =  2.35f, swirlSign =  1f, radiusStartNorm = 1.30f, orbitRadiusNorm = 0.29f, widthFactor = 0.142f, phaseOffset = 3.7f, waveFreq = 2.7f),
    LiquidWaveSpec(FUSION_ORANGE,  startAngleRad =  3.08f, swirlSign = -1f, radiusStartNorm = 1.26f, orbitRadiusNorm = 0.26f, widthFactor = 0.136f, phaseOffset = 4.6f, waveFreq = 2.5f),
    LiquidWaveSpec(FUSION_MAGENTA, startAngleRad =  1.52f, swirlSign =  1f, radiusStartNorm = 1.25f, orbitRadiusNorm = 0.21f, widthFactor = 0.144f, phaseOffset = 5.4f, waveFreq = 2.8f)
)

private data class FusionParticle(
    val color: Color,
    val baseAngle: Float,
    val startRadiusNorm: Float,
    val driftTurns: Float,
    val sizeDp: Float,
    val birthT: Float,
    val seed: Float
)

private val FUSION_PARTICLES = listOf(
    FusionParticle(FUSION_CYAN,    0.20f, 0.72f,  1.15f, 2.8f, 0.06f, 0.4f),
    FusionParticle(FUSION_RED,     0.95f, 0.80f, -1.05f, 2.3f, 0.09f, 1.3f),
    FusionParticle(FUSION_GREEN,   1.68f, 0.68f,  1.25f, 2.6f, 0.11f, 2.1f),
    FusionParticle(FUSION_MAGENTA, 2.42f, 0.82f, -1.18f, 3.0f, 0.05f, 2.9f),
    FusionParticle(FUSION_ORANGE,  3.15f, 0.74f,  0.98f, 2.2f, 0.14f, 3.7f),
    FusionParticle(FUSION_BLUE,    3.90f, 0.78f, -1.22f, 2.7f, 0.08f, 4.5f),
    FusionParticle(FUSION_PURPLE,  4.65f, 0.66f,  1.10f, 2.4f, 0.13f, 5.2f),
    FusionParticle(Color.White,    5.40f, 0.60f, -0.92f, 1.8f, 0.16f, 0.9f),
    FusionParticle(FUSION_CYAN,    0.58f, 0.56f, -1.30f, 2.0f, 0.18f, 1.7f),
    FusionParticle(FUSION_ORANGE,  1.32f, 0.64f,  1.05f, 2.1f, 0.20f, 2.5f),
    FusionParticle(FUSION_BLUE,    2.06f, 0.70f, -1.12f, 2.4f, 0.15f, 3.3f),
    FusionParticle(FUSION_GREEN,   2.85f, 0.58f,  1.28f, 1.9f, 0.22f, 4.1f),
    FusionParticle(FUSION_MAGENTA, 3.60f, 0.62f, -1.04f, 2.2f, 0.19f, 4.9f),
    FusionParticle(Color.White,    4.32f, 0.54f,  1.18f, 1.7f, 0.24f, 5.8f)
)

private fun easeOutCubic(t: Float): Float {
    val inv = 1f - t.coerceIn(0f, 1f)
    return 1f - inv * inv * inv
}

private fun easeInOutCubic(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).let { it * it * it } / 2f
}

private fun smoothStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun logoSpringSettle(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    val raw = 1f - exp(-4.8f * x) * cos(7.6f * x)
    return if (x > 0.85f) {
        val blend = (x - 0.85f) / 0.15f
        raw + (1f - raw) * blend
    } else {
        raw
    }
}

private fun segmentProgress(value: Float, start: Float, end: Float): Float =
    ((value - start) / (end - start)).coerceIn(0f, 1f)

/**
 * Checks whether to enable the full Android 12+ cinematic blending path or the
 * streamlined fallback for older / low-RAM devices.
 */
@Composable
private fun rememberUseFullFusionExperience(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val isAndroid12Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        isAndroid12Plus && !isLowRam
    }
}

/**
 * Full-screen 4.5-second cinematic Color Fusion intro that transforms 7 organic liquid
 * color waves into the original ABIR PLAYER logo, reveals the brand wordmark, and
 * smoothly transitions into the About page.
 *
 * Driven by a single [Animatable] (0f..1f) with reused Path buffers and zero blur filters.
 */
@Composable
internal fun AboutLogoIntro(
    onRevealContent: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    var revealTriggered by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    val useFullExperience = rememberUseFullFusionExperience()

    val density = LocalDensity.current
    val logoSize = 112.dp
    val logoSizePx = with(density) { logoSize.toPx() }
    val brandShiftUpPx = with(density) { 26.dp.toPx() }
    val exitLiftPx = with(density) { 26.dp.toPx() }
    val brandTextOffsetPx = with(density) { 14.dp.toPx() }

    // Pre-allocated single Path reused across every frame (zero GC churn)
    val reusableWavePath = remember { Path() }
    val bgInteraction = remember { MutableInteractionSource() }
    val skipInteraction = remember { MutableInteractionSource() }

    val finishImmediately: () -> Unit = remember(onRevealContent, onFinished) {
        {
            if (!completed) {
                completed = true
                if (!revealTriggered) {
                    revealTriggered = true
                    onRevealContent()
                }
                onFinished()
            }
        }
    }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = ABOUT_INTRO_DURATION_MS, easing = LinearEasing)
        ) {
            if (!revealTriggered && value >= T_BRAND_REVEAL_END) {
                revealTriggered = true
                onRevealContent()
            }
        }
        finishImmediately()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = progress.value
                alpha = if (p >= T_BRAND_REVEAL_END) {
                    1f - smoothStep(segmentProgress(p, T_BRAND_REVEAL_END, 1f))
                } else {
                    1f
                }
            }
            .background(Color.Black)
            .clickable(
                interactionSource = bgInteraction,
                indication = null,
                onClick = finishImmediately
            )
            .testTag("about_logo_intro"),
        contentAlignment = Alignment.Center
    ) {
        // Liquid Color Fusion Canvas (0.0s – 3.5s) + glow bloom through 4.5s
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = if (useFullExperience) {
                        CompositingStrategy.Offscreen
                    } else {
                        CompositingStrategy.Auto
                    }
                }
        ) {
            val p = progress.value
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f - (brandShiftUpPx * smoothStep(segmentProgress(p, T_LOGO_FORM_END, T_BRAND_REVEAL_END)))
            val minDim = size.minDimension
            val maxDim = size.maxDimension
            val waveBlend = if (useFullExperience) BlendMode.Plus else BlendMode.SrcOver

            // --- Phase 1 & 2 (0.0–2.5s): 7 Organic Liquid Waves + Swirling Blend + Convergence ---
            if (p < T_LOGO_FORM_END) {
                val tEnter = segmentProgress(p, 0f, T_WAVES_END)
                val tSwirl = segmentProgress(p, T_WAVES_END, T_SWIRL_END)
                val tConverge = segmentProgress(p, T_SWIRL_END, T_CONVERGE_END)
                val tFadeIntoLogo = segmentProgress(p, T_CONVERGE_END, T_CONVERGE_END + 0.08f)

                val eEnter = easeOutCubic(tEnter)
                val eSwirl = easeInOutCubic(tSwirl)
                val eConverge = easeInOutCubic(tConverge)
                val waveGlobalAlpha =
                    smoothStep((tEnter / 0.30f).coerceIn(0f, 1f)) *
                        (1f - smoothStep(tFadeIntoLogo))

                if (waveGlobalAlpha > 0.008f) {
                    // Subtle ambient fusion pool growing at center as waves meet (1.0–2.5s)
                    val poolStrength = (0.14f + 0.38f * eSwirl + 0.24f * eConverge) * waveGlobalAlpha
                    val poolRadius = minDim * (0.48f - 0.18f * eConverge)
                    if (poolRadius > 2f && poolStrength > 0.01f) {
                        val spin = p * 2.8f
                        val c1 = Offset(
                            cx + cos(spin) * poolRadius * 0.22f,
                            cy + sin(spin) * poolRadius * 0.18f
                        )
                        val c2 = Offset(
                            cx - cos(spin * 0.8f) * poolRadius * 0.24f,
                            cy - sin(spin * 1.1f) * poolRadius * 0.20f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    FUSION_PURPLE.copy(alpha = poolStrength * (if (useFullExperience) 0.55f else 0.36f)),
                                    FUSION_BLUE.copy(alpha = poolStrength * 0.24f),
                                    Color.Transparent
                                ),
                                center = c1,
                                radius = poolRadius * 1.15f
                            ),
                            radius = poolRadius * 1.15f,
                            center = c1,
                            blendMode = waveBlend
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    FUSION_CYAN.copy(alpha = poolStrength * (if (useFullExperience) 0.48f else 0.30f)),
                                    FUSION_MAGENTA.copy(alpha = poolStrength * 0.20f),
                                    Color.Transparent
                                ),
                                center = c2,
                                radius = poolRadius
                            ),
                            radius = poolRadius,
                            center = c2,
                            blendMode = waveBlend
                        )
                    }

                    // 7 organic curving liquid wave ribbons
                    for (i in LIQUID_WAVES.indices) {
                        val wave = LIQUID_WAVES[i]
                        drawLiquidWaveRibbon(
                            spec = wave,
                            path = reusableWavePath,
                            cx = cx,
                            cy = cy,
                            minDim = minDim,
                            maxDim = maxDim,
                            p = p,
                            eEnter = eEnter,
                            eSwirl = eSwirl,
                            eConverge = eConverge,
                            globalAlpha = waveGlobalAlpha,
                            blendMode = waveBlend,
                            useFullExperience = useFullExperience
                        )
                    }
                }
            }

            // --- Luminous Particles (0.3–3.2s) ---
            val particleCount = if (useFullExperience) FUSION_PARTICLES.size else 6
            val particleGlobalFade = when {
                p < 0.08f -> segmentProgress(p, 0f, 0.08f)
                p > 0.66f -> 1f - smoothStep(segmentProgress(p, 0.66f, T_LOGO_FORM_END))
                else -> 1f
            }
            if (particleGlobalFade > 0.01f) {
                for (i in 0 until particleCount) {
                    val pt = FUSION_PARTICLES[i]
                    val life = segmentProgress(p, pt.birthT, T_CONVERGE_END + 0.14f)
                    if (life <= 0f || life >= 1f) continue
                    val localAlpha = sin(life * PI.toFloat()).coerceIn(0f, 1f) * particleGlobalFade * 0.85f
                    if (localAlpha < 0.02f) continue

                    val pull = easeInOutCubic(life)
                    val wobble = sin(life * 9f + pt.seed) * 0.045f * (1f - pull)
                    val dist = minDim * (pt.startRadiusNorm * (1f - pull * 0.90f) + wobble)
                    val angle = pt.baseAngle + pt.driftTurns * PI.toFloat() * pull
                    val px = cx + cos(angle) * dist
                    val py = cy + sin(angle) * dist
                    val coreR = (pt.sizeDp.dp.toPx()) * (0.65f + 0.45f * sin(life * PI.toFloat()))
                    val haloR = coreR * 3.8f

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(pt.color.copy(alpha = localAlpha * 0.52f), Color.Transparent),
                            center = Offset(px, py),
                            radius = haloR
                        ),
                        radius = haloR,
                        center = Offset(px, py),
                        blendMode = waveBlend
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = localAlpha * 0.85f),
                        radius = coreR,
                        center = Offset(px, py),
                        blendMode = waveBlend
                    )
                }
            }

            // --- Phase 2 -> 3 Bridge (2.05–3.5s): Converged Luminous Core -> Rounded Icon Halo ---
            if (p >= T_SWIRL_END && p < T_BRAND_REVEAL_END + 0.08f) {
                val tCore = segmentProgress(p, T_SWIRL_END, T_CONVERGE_END)
                val tForm = segmentProgress(p, T_CONVERGE_END, T_LOGO_FORM_END)
                val coreIntensity = smoothStep(tCore) * (1f - 0.55f * easeOutCubic(tForm))
                val coreRadius = logoSizePx * (0.55f + 0.85f * tCore * (1f - tForm * 0.25f) + 0.35f * sin(tForm * PI.toFloat()))
                val coreAlpha = (coreIntensity * (if (useFullExperience) 0.72f else 0.52f)).coerceIn(0f, 1f)

                if (coreAlpha > 0.01f && coreRadius > 2f) {
                    val rot = p * 5.0f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = coreAlpha * (0.65f * (1f - tForm) + 0.14f)),
                                FUSION_CYAN.copy(alpha = coreAlpha * 0.45f),
                                FUSION_PURPLE.copy(alpha = coreAlpha * 0.30f),
                                FUSION_MAGENTA.copy(alpha = coreAlpha * 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(cx + cos(rot) * 6f, cy + sin(rot) * 6f),
                            radius = coreRadius
                        ),
                        radius = coreRadius,
                        center = Offset(cx, cy),
                        blendMode = waveBlend
                    )
                }

                // Multi-color energy rounded-square outline morphing directly around the real logo
                if (p >= T_CONVERGE_END && p < T_BRAND_REVEAL_END) {
                    val ringSpring = logoSpringSettle(tForm)
                    val side = logoSizePx * (0.76f + 0.28f * ringSpring)
                    val corner = side * 0.22f
                    val topLeft = Offset(cx - side * 0.5f, cy - side * 0.5f)
                    val ringAlpha = when {
                        tForm < 0.28f -> smoothStep(tForm / 0.28f)
                        else -> (1f - smoothStep(segmentProgress(p, T_CONVERGE_END + 0.10f, T_LOGO_FORM_END)))
                    } * 0.92f

                    if (ringAlpha > 0.015f) {
                        val strokePx = (2.6.dp.toPx()) * (1.2f - 0.35f * tForm)
                        drawRoundRect(
                            brush = Brush.sweepGradient(
                                colors = FUSION_RING_COLORS,
                                center = Offset(cx, cy)
                            ),
                            topLeft = topLeft,
                            size = Size(side, side),
                            cornerRadius = CornerRadius(corner, corner),
                            style = Stroke(width = strokePx),
                            alpha = ringAlpha
                        )
                    }
                }
            }
        }

        // Centered Original Logo + "ABIR PLAYER" Brand Reveal Lockup
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                val p = progress.value
                val exitT = if (p >= T_BRAND_REVEAL_END) {
                    smoothStep(segmentProgress(p, T_BRAND_REVEAL_END, 1f))
                } else {
                    0f
                }
                val lockupScale = 1f - 0.06f * exitT
                scaleX = lockupScale
                scaleY = lockupScale
                translationY = -exitLiftPx * exitT
            }
        ) {
            // Subtle breathing glow behind original logo once formed (3.0–4.5s)
            Box(contentAlignment = Alignment.Center) {
                Canvas(
                    modifier = Modifier
                        .size(logoSize + 44.dp)
                        .graphicsLayer {
                            val p = progress.value
                            val formGlow = segmentProgress(p, T_CONVERGE_END + 0.04f, T_LOGO_FORM_END)
                            val breathe = if (p > T_LOGO_FORM_END) {
                                0.92f + 0.08f * sin((p - T_LOGO_FORM_END) * 18f)
                            } else {
                                1f
                            }
                            alpha = smoothStep(formGlow) * 0.58f * breathe
                        }
                ) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                FUSION_CYAN.copy(alpha = 0.42f),
                                FUSION_PURPLE.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.5f
                        )
                    )
                }

                // EXISTING original ABIR PLAYER logo asset — never replaced
                Image(
                    painter = painterResource(id = R.drawable.ic_abir_app_logo),
                    contentDescription = "ABIR PLAYER logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(logoSize)
                        .graphicsLayer {
                            val p = progress.value
                            if (p < T_CONVERGE_END) {
                                alpha = 0f
                                scaleX = 0.46f
                                scaleY = 0.46f
                                translationY = 0f
                            } else {
                                val tForm = segmentProgress(p, T_CONVERGE_END, T_LOGO_FORM_END)
                                val settled = logoSpringSettle(tForm)
                                val logoScale = 0.46f + 0.54f * settled
                                val fadeIn = smoothStep(segmentProgress(tForm, 0.0f, 0.48f))
                                alpha = fadeIn
                                scaleX = logoScale
                                scaleY = logoScale
                                translationY = 0f
                            }
                        }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Phase 4 (3.5–4.0s): "ABIR PLAYER" elegant white typography with fade + tracking settle
            val p = progress.value
            val tBrand = segmentProgress(p, T_LOGO_FORM_END, T_BRAND_REVEAL_END)
            val eBrand = easeOutCubic(tBrand)
            val letterSpacingSp = 9.0f - 6.0f * eBrand // 9.0sp -> 3.0sp

            Text(
                text = "ABIR PLAYER",
                style = MaterialTheme.typography.headlineSmall.copy(
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = letterSpacingSp.sp,
                    fontSize = 24.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .graphicsLayer {
                        alpha = smoothStep(tBrand)
                        translationY = brandTextOffsetPx * (1f - eBrand)
                    }
                    .testTag("about_intro_brand_title")
            )
        }

        // Top-right Skip Animation control (48.dp touch target, safe area inset aware)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.09f))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.10f)
                        )
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = skipInteraction,
                    indication = androidx.compose.material3.ripple(color = Color.White),
                    role = Role.Button,
                    onClick = finishImmediately
                )
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .testTag("about_intro_skip"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Skip",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.92f),
                letterSpacing = 0.4.sp
            )
        }
    }
}

/**
 * Draws one organic liquid ribbon flowing from an outer direction into a swirling fusion
 * orbit and finally condensing tightly into the center point.
 */
private fun DrawScope.drawLiquidWaveRibbon(
    spec: LiquidWaveSpec,
    path: Path,
    cx: Float,
    cy: Float,
    minDim: Float,
    maxDim: Float,
    p: Float,
    eEnter: Float,
    eSwirl: Float,
    eConverge: Float,
    globalAlpha: Float,
    blendMode: BlendMode,
    useFullExperience: Boolean
) {
    // Radius glides inward from outside viewport -> fusion orbit -> tight center
    val startDist = maxDim * spec.radiusStartNorm * 0.56f
    val orbitDist = minDim * spec.orbitRadiusNorm
    val enteredDist = startDist + (orbitDist - startDist) * eEnter
    val currentDist = enteredDist * (1f - eConverge * 0.94f)

    // Angle sweeps gently during enter, accelerates into counter-swirl, then spirals to center
    val headAngle = spec.startAngleRad +
        spec.swirlSign * (0.55f * eEnter + 2.35f * eSwirl + 1.85f * eConverge)
    val arcSpan = (0.78f + 0.95f * eSwirl - 0.55f * eConverge).coerceAtLeast(0.32f)

    val segments = if (useFullExperience) 14 else 10
    val waveAmp = minDim * 0.042f * (1f - eConverge * 0.85f)
    val timePhase = p * 12f + spec.phaseOffset

    path.reset()
    for (s in 0..segments) {
        val frac = s.toFloat() / segments.toFloat()
        val a = headAngle - spec.swirlSign * arcSpan * frac
        val radialRipple = sin(frac * PI.toFloat() * spec.waveFreq + timePhase) * waveAmp
        val tailSpread = minDim * 0.24f * frac * (1f - eSwirl * 0.45f) * (1f - eConverge * 0.82f)
        val r = (currentDist + tailSpread + radialRipple).coerceAtLeast(0f)
        val x = cx + cos(a) * r
        val y = cy + sin(a) * r
        if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }

    // Head glow coordinates for directional liquid gradient
    val headX = cx + cos(headAngle) * currentDist
    val headY = cy + sin(headAngle) * currentDist
    val tailAngle = headAngle - spec.swirlSign * arcSpan
    val tailR = (currentDist + minDim * 0.20f * (1f - eConverge * 0.8f)).coerceAtLeast(1f)
    val tailX = cx + cos(tailAngle) * tailR
    val tailY = cy + sin(tailAngle) * tailR

    val ribbonWidth = minDim * spec.widthFactor * (1f - eConverge * 0.35f)
    val outerAlpha = (if (useFullExperience) 0.44f else 0.34f) * globalAlpha
    val innerAlpha = (if (useFullExperience) 0.78f else 0.62f) * globalAlpha

    // Broad soft liquid body
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(
                spec.color.copy(alpha = outerAlpha),
                spec.color.copy(alpha = outerAlpha * 0.65f),
                Color.Transparent
            ),
            start = Offset(headX, headY),
            end = Offset(tailX, tailY)
        ),
        style = Stroke(width = ribbonWidth, cap = StrokeCap.Round),
        blendMode = blendMode
    )

    // Luminous inner liquid filament
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = innerAlpha * 0.42f),
                spec.color.copy(alpha = innerAlpha),
                Color.Transparent
            ),
            start = Offset(headX, headY),
            end = Offset(tailX, tailY)
        ),
        style = Stroke(width = ribbonWidth * 0.34f, cap = StrokeCap.Round),
        blendMode = blendMode
    )

    // Soft glowing droplet crest leading the wave
    val crestRadius = ribbonWidth * 0.68f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = innerAlpha * 0.36f),
                spec.color.copy(alpha = innerAlpha * 0.62f),
                Color.Transparent
            ),
            center = Offset(headX, headY),
            radius = crestRadius
        ),
        radius = crestRadius,
        center = Offset(headX, headY),
        blendMode = blendMode
    )
}

package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AbirGlassPalette
import com.example.ui.theme.LocalAbirPalette
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.launch

/**
 * HazeState for the ambient background layer (gradient + wallpaper + ambient blooms).
 * Safe for static top controls or large hero/feature cards.
 */
val LocalAmbientHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * HazeState for the full screen content layer (ambient background + HorizontalPager/NavHost).
 * Used by floating overlays sitting above NavHost (GlassBottomNavBar, AudioMiniPlayerBar,
 * LiquidGlassTopPopup, MultiSelectGlassBar, MusicPlayerSheet) so content behind them blurs live.
 */
val LocalAppHazeState = staticCompositionLocalOf<HazeState?> { null }

fun hyperGlassBlurDp(
    palette: AbirGlassPalette,
    baseMinDp: Dp = 2.dp,
    rangeDp: Dp = 7.dp
): Dp {
    if (!palette.liquidGlassEnabled) return 0.dp
    return baseMinDp + rangeDp * palette.liquidGlassIntensity.coerceIn(0f, 1f)
}

fun hyperGlassHazeTints(
    palette: AbirGlassPalette,
    highlighted: Boolean = false,
    elevated: Boolean = false
): List<HazeTint> {
    val t = palette.liquidGlassIntensity.coerceIn(0f, 1f)
    return if (palette.isDark) {
        // Ultra-clear white frost tint (alpha ~0.02..0.08) so scrolling background remains sharply visible through glass
        val baseAlpha = (if (elevated) 0.032f else 0.020f) + t * 0.045f
        val frostTint = HazeTint(Color.White.copy(alpha = baseAlpha.coerceIn(0.015f, 0.085f)))
        if (highlighted) {
            listOf(
                frostTint,
                HazeTint(palette.accent.copy(alpha = (0.045f + t * 0.035f).coerceIn(0.04f, 0.09f)))
            )
        } else {
            listOf(frostTint)
        }
    } else {
        val baseAlpha = (if (elevated) 0.16f else 0.12f) + t * 0.18f
        val frostTint = HazeTint(Color.White.copy(alpha = baseAlpha.coerceIn(0.12f, 0.38f)))
        if (highlighted) {
            listOf(
                frostTint,
                HazeTint(palette.accent.copy(alpha = (0.045f + t * 0.035f).coerceIn(0.04f, 0.10f)))
            )
        } else {
            listOf(frostTint)
        }
    }
}

fun Modifier.liquidGlassHazeSurface(
    palette: AbirGlassPalette,
    hazeState: HazeState?,
    shape: Shape,
    blurRadius: Dp = hyperGlassBlurDp(palette),
    highlighted: Boolean = false,
    elevated: Boolean = false,
    gradientColors: List<Color>? = null,
    borderWidth: Dp = 1.0.dp,
    borderAccentColor: Color? = null,
    noiseFactor: Float = 0f
): Modifier {
    val borderBrush = hyperGlassRimBorderBrush(
        palette = palette,
        highlighted = highlighted,
        borderAccentColor = borderAccentColor
    )
    val canLiveBlur = hazeState != null &&
        palette.liquidGlassEnabled &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        gradientColors.isNullOrEmpty()

    val surfaceModifier = if (canLiveBlur) {
        val resolvedState = hazeState!!
        val tints = hyperGlassHazeTints(
            palette = palette,
            highlighted = highlighted,
            elevated = elevated
        )
        val fallbackColor = if (palette.isDark) {
            Color.White.copy(alpha = 0.06f)
        } else {
            Color.White.copy(alpha = 0.36f)
        }
        this
            .clip(shape)
            .hazeEffect(state = resolvedState) {
                this.blurEnabled = true
                this.blurRadius = blurRadius
                this.noiseFactor = noiseFactor
                this.inputScale = HazeInputScale.Fixed(0.5f)
                this.tints = tints
                this.fallbackTint = HazeTint(fallbackColor)
                this.forceInvalidateOnPreDraw = true
            }
    } else {
        val bgBrush = hyperGlassFrostBrush(
            palette = palette,
            highlighted = highlighted,
            elevated = elevated,
            gradientColors = gradientColors
        )
        this
            .clip(shape)
            .background(bgBrush)
    }

    return surfaceModifier
        .hyperGlassTopSheen(palette)
        .border(borderWidth, borderBrush, shape)
}

fun hyperGlassFrostBrush(
    palette: AbirGlassPalette,
    highlighted: Boolean = false,
    elevated: Boolean = false,
    gradientColors: List<Color>? = null
): Brush {
    if (!gradientColors.isNullOrEmpty()) {
        return Brush.linearGradient(gradientColors)
    }
    if (!palette.liquidGlassEnabled) {
        return Brush.verticalGradient(
            listOf(palette.glassSurfaceElevated, palette.glassSurface)
        )
    }
    val t = palette.liquidGlassIntensity.coerceIn(0f, 1f)
    return if (palette.isDark) {
        val topAlpha = (if (elevated) 0.085f else 0.055f) + t * (if (elevated) 0.095f else 0.075f)
        val bottomAlpha = (if (elevated) 0.040f else 0.025f) + t * (if (elevated) 0.065f else 0.045f)
        if (highlighted) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = (topAlpha + 0.025f).coerceAtMost(0.22f)),
                    palette.accentContainer.copy(alpha = (palette.accentContainer.alpha + 0.05f).coerceAtMost(0.22f)),
                    Color.White.copy(alpha = bottomAlpha.coerceAtMost(0.14f))
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = topAlpha.coerceIn(0.045f, 0.20f)),
                    Color.White.copy(alpha = bottomAlpha.coerceIn(0.02f, 0.13f))
                )
            )
        }
    } else {
        val topAlpha = (if (elevated) 0.62f else 0.44f) + t * (if (elevated) 0.32f else 0.40f)
        val bottomAlpha = (if (elevated) 0.46f else 0.32f) + t * (if (elevated) 0.34f else 0.38f)
        if (highlighted) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = topAlpha.coerceIn(0.45f, 0.96f)),
                    palette.accentContainer.copy(alpha = 0.28f),
                    Color.White.copy(alpha = bottomAlpha.coerceIn(0.32f, 0.86f))
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = topAlpha.coerceIn(0.40f, 0.96f)),
                    Color.White.copy(alpha = bottomAlpha.coerceIn(0.28f, 0.88f))
                )
            )
        }
    }
}

fun hyperGlassRimBorderBrush(
    palette: AbirGlassPalette,
    highlighted: Boolean = false,
    borderAccentColor: Color? = null
): Brush {
    val resolvedAccent = borderAccentColor ?: palette.accent
    val t = palette.liquidGlassIntensity.coerceIn(0f, 1f)
    return when {
        borderAccentColor != null -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (palette.isDark) 0.68f else 0.96f),
                resolvedAccent.copy(alpha = 0.56f),
                resolvedAccent.copy(alpha = 0.28f),
                Color.White.copy(alpha = if (palette.isDark) 0.36f else 0.72f)
            )
        )
        highlighted -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (palette.isDark) 0.74f else 0.98f),
                palette.accent.copy(alpha = 0.62f),
                palette.glassBorderAccent.copy(alpha = 0.40f),
                Color.White.copy(alpha = if (palette.isDark) 0.42f else 0.78f)
            )
        )
        !palette.liquidGlassEnabled -> Brush.verticalGradient(
            listOf(palette.glassHighlight, palette.glassBorder)
        )
        palette.isDark -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (0.48f + t * 0.32f).coerceIn(0.44f, 0.84f)),
                Color.White.copy(alpha = (0.14f + t * 0.14f).coerceIn(0.12f, 0.30f)),
                Color.White.copy(alpha = (0.07f + t * 0.08f).coerceIn(0.06f, 0.18f)),
                Color.White.copy(alpha = (0.28f + t * 0.22f).coerceIn(0.24f, 0.54f))
            )
        )
        else -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.98f),
                Color.White.copy(alpha = (0.56f + t * 0.26f).coerceIn(0.54f, 0.88f)),
                Color(0xFF0B1024).copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.88f)
            )
        )
    }
}

fun Modifier.hyperGlassTopSheen(
    palette: AbirGlassPalette
): Modifier = if (!palette.liquidGlassEnabled) {
    this
} else {
    val t = palette.liquidGlassIntensity.coerceIn(0f, 1f)
    val topAlpha = if (palette.isDark) (0.032f + t * 0.038f).coerceAtMost(0.075f) else (0.18f + t * 0.14f).coerceAtMost(0.34f)
    this.drawBehind {
        if (size.height > 2f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topAlpha),
                        Color.White.copy(alpha = topAlpha * 0.22f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.22f
                ),
                size = Size(size.width, size.height * 0.22f)
            )
        }
    }
}

/**
 * Unified Xiaomi HyperOS 4 Liquid Glass modal shell replacing raw Material AlertDialogs.
 * Triggers full-screen backdrop blur via TrackGlassOverlayBackdrop(), pops in with a spring
 * scale/fade curve, and wraps content in a frosted translucent lens with 3D specular rim light.
 */
@Composable
fun LiquidGlassDialogFrame(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable RowScope.() -> Unit = {},
    dismissButton: @Composable RowScope.() -> Unit = {},
    borderAccentColor: Color? = null,
    maxWidth: Dp = 440.dp
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    TrackGlassOverlayBackdrop()

    val scaleAnim = remember { Animatable(0.88f) }
    val alphaAnim = remember { Animatable(0f) }
    val shiftYAnim = remember { Animatable(24f) }

    LaunchedEffect(Unit) {
        performTapVibration(context, haptics, durationMs = 20L)
        launch { alphaAnim.animateTo(1f, tween(170, easing = FastOutSlowInEasing)) }
        launch {
            scaleAnim.animateTo(
                1f,
                spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)
            )
        }
        launch {
            shiftYAnim.animateTo(
                0f,
                spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (palette.isDark) 0.36f else 0.20f) * alphaAnim.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            val shape = RoundedCornerShape(30.dp)
            val frostBrush = hyperGlassFrostBrush(palette = palette, elevated = true)
            val borderBrush = hyperGlassRimBorderBrush(
                palette = palette,
                borderAccentColor = borderAccentColor
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxWidth)
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        alpha = alphaAnim.value
                        translationY = shiftYAnim.value
                    }
                    .shadow(
                        elevation = 22.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.35f),
                        spotColor = Color.Black.copy(alpha = 0.35f)
                    )
                    .clip(shape)
                    .background(frostBrush)
                    .hyperGlassTopSheen(palette)
                    .border(1.1.dp, borderBrush, shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(20.dp)
            ) {
                ProvideTextStyle(
                    androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(
                        color = palette.textPrimary
                    )
                ) {
                    title()
                }
                Spacer(modifier = Modifier.height(12.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    ProvideTextStyle(
                        androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(
                            color = palette.textSecondary
                        )
                    ) {
                        text()
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dismissButton()
                    confirmButton()
                }
            }
        }
    }
}

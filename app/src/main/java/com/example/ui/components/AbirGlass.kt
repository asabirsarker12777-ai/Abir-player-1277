package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAbirPalette

/**
 * Fill opacity levels for the shared static Glassmorphism helper.
 * - Soft: inset controls, search bars, unselected chips, segmented bar tracks.
 * - Normal: buttons, pills, logo badge ring, selected chips/segments, music player panels.
 * - Strong: floating bars over scrolling content (bottom nav bar, multi-select bar, top popup).
 */
enum class AbirGlassStrength {
    Soft,
    Normal,
    Strong
}

/**
 * Static visual tokens for theme-aware Glassmorphism surfaces across Abir Player.
 * Pure cached vector gradients and outer-only shadows with zero blur or animation.
 */
object AbirGlassDefaults {
    const val DEFAULT_INTENSITY = 0.5f
    const val MAX_FILL_ALPHA = 0.85f
    const val LIGHT_FAINT_DARK_TINT_ALPHA = 0.03f
    const val ACTIVE_ACCENT_FILL_ALPHA = 0.18f

    val PanelShape = RoundedCornerShape(28.dp)
    val MiniPlayerShape = RoundedCornerShape(18.dp)
    val PillShape = RoundedCornerShape(50)

    /** Returns true when an accent is very dark (e.g. monochrome black theme), so glass selection stays bright. */
    fun isDarkAccent(color: Color): Boolean {
        val luminance = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
        return luminance < 0.22f
    }
}

/**
 * Applies a static, theme-aware Glassmorphism surface:
 * - Dark theme (no black base layer):
 *   - Soft: diagonal white 0.12 -> 0.05
 *   - Normal: diagonal white 0.20 -> 0.07
 *   - Strong: diagonal white 0.28 -> 0.12
 * - Light theme (with faint 0.03 dark tint):
 *   - Soft: diagonal white 0.45 -> 0.22
 *   - Normal: diagonal white 0.62 -> 0.30
 *   - Strong: diagonal white 0.80 -> 0.55
 * - 1 dp gradient inner border (dark: white 0.55 -> 0.10; light: white 0.90 -> 0.25),
 *   thin top highlight line, and soft outer-only shadow (dark ~0.20, light ~0.08).
 * - White fill alpha is clamped (default <= 0.85f) so text always stays readable.
 * - Uses drawWithCache so nothing allocates per frame; no blur, RenderEffect, or animation.
 */
fun Modifier.abirGlass(
    shape: Shape = AbirGlassDefaults.PanelShape,
    strength: AbirGlassStrength = AbirGlassStrength.Normal,
    elevated: Boolean = false,
    isDark: Boolean = true,
    intensity: Float = AbirGlassDefaults.DEFAULT_INTENSITY,
    accentTint: Color? = null,
    accentFillAlpha: Float = 0f,
    borderTint: Color? = null,
    borderBrighter: Boolean = false,
    maxWhiteFillAlpha: Float = AbirGlassDefaults.MAX_FILL_ALPHA,
    drawShadow: Boolean = true,
    borderWidth: Dp = 1.dp,
    darkTintAlpha: Float? = null,
    fillTopAlphaOverride: Float? = null,
    fillBottomAlphaOverride: Float? = null
): Modifier {
    val clampedIntensity = intensity.coerceIn(0f, 1f)
    val fillScale = 0.85f + clampedIntensity * 0.30f
    val borderScale = 0.88f + clampedIntensity * 0.24f

    val (baseTopAlpha, baseBottomAlpha) = when (strength) {
        AbirGlassStrength.Soft -> if (isDark) 0.12f to 0.05f else 0.45f to 0.22f
        AbirGlassStrength.Normal -> if (isDark) 0.20f to 0.07f else 0.62f to 0.30f
        AbirGlassStrength.Strong -> if (isDark) 0.28f to 0.12f else 0.80f to 0.55f
    }
    val safeMaxFill = maxWhiteFillAlpha.coerceIn(0.10f, 1f)
    val resolvedFillTop = fillTopAlphaOverride?.coerceIn(0f, safeMaxFill)
        ?: (baseTopAlpha * fillScale).coerceIn(0.04f, safeMaxFill)
    val resolvedFillBottom = fillBottomAlphaOverride?.coerceIn(0f, safeMaxFill)
        ?: (baseBottomAlpha * fillScale).coerceIn(0.03f, safeMaxFill)

    val borderTopAlpha = if (borderBrighter && borderTint == null) {
        if (isDark) 0.78f else 0.96f
    } else {
        ((if (isDark) 0.55f else 0.90f) * borderScale).coerceIn(0.35f, 0.96f)
    }
    val borderBottomAlpha = if (borderBrighter && borderTint == null) {
        if (isDark) 0.34f else 0.52f
    } else {
        ((if (isDark) 0.10f else 0.25f) * borderScale).coerceIn(0.06f, 0.40f)
    }
    val topLineAlpha = ((if (isDark) 0.42f else 0.78f) * borderScale).coerceIn(0.24f, 0.92f)
    val resolvedAccentFillAlpha = accentFillAlpha.coerceIn(0f, 0.75f)
    val baseBorderColor = borderTint ?: Color.White
    val resolvedDarkTintAlpha = (darkTintAlpha ?: if (!isDark) AbirGlassDefaults.LIGHT_FAINT_DARK_TINT_ALPHA else 0f)
        .coerceIn(0f, 0.6f)

    return this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val clipShapePath = Path().apply { addOutline(outline) }
        val strokePx = borderWidth.toPx()
        val innerHighlightPx = 0.8.dp.toPx()

        val baseDarkTintColor = if (resolvedDarkTintAlpha > 0.001f) {
            Color.Black.copy(alpha = resolvedDarkTintAlpha)
        } else {
            null
        }
        val optionalAccentFill = if (accentTint != null && resolvedAccentFillAlpha > 0.001f) {
            accentTint.copy(alpha = resolvedAccentFillAlpha)
        } else {
            null
        }

        val fillBrush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = resolvedFillTop),
                Color.White.copy(alpha = resolvedFillBottom)
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
        val borderBrush = Brush.linearGradient(
            colors = if (borderTint != null) {
                val topAlpha = if (isDark) {
                    if (borderBrighter) 0.90f else 0.78f
                } else {
                    if (borderBrighter) 0.94f else 0.85f
                }
                val bottomAlpha = if (isDark) {
                    if (borderBrighter) 0.48f else 0.36f
                } else {
                    if (borderBrighter) 0.56f else 0.45f
                }
                listOf(
                    baseBorderColor.copy(alpha = topAlpha),
                    baseBorderColor.copy(alpha = bottomAlpha)
                )
            } else {
                listOf(
                    baseBorderColor.copy(alpha = borderTopAlpha),
                    baseBorderColor.copy(alpha = borderBottomAlpha)
                )
            },
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )

        // Outer-only shadow totals ~0.20 (dark) and ~0.08 (light), drawn strictly outside shape.
        // Skipped completely when drawShadow is false (e.g. scrolling list rows).
        val shadowLayers = if (!drawShadow) {
            emptyList()
        } else {
            when {
                isDark && elevated -> listOf(
                    Triple(1.5.dp.toPx(), 4.dp.toPx(), Color.Black.copy(alpha = 0.095f)),
                    Triple(2.5.dp.toPx(), 9.dp.toPx(), Color.Black.copy(alpha = 0.065f)),
                    Triple(4.dp.toPx(), 15.dp.toPx(), Color.Black.copy(alpha = 0.040f))
                )
                isDark -> listOf(
                    Triple(1.dp.toPx(), 3.dp.toPx(), Color.Black.copy(alpha = 0.080f)),
                    Triple(2.dp.toPx(), 7.dp.toPx(), Color.Black.copy(alpha = 0.050f)),
                    Triple(3.dp.toPx(), 12.dp.toPx(), Color.Black.copy(alpha = 0.030f))
                )
                elevated -> listOf(
                    Triple(1.5.dp.toPx(), 4.dp.toPx(), Color.Black.copy(alpha = 0.038f)),
                    Triple(2.5.dp.toPx(), 9.dp.toPx(), Color.Black.copy(alpha = 0.026f)),
                    Triple(4.dp.toPx(), 14.dp.toPx(), Color.Black.copy(alpha = 0.016f))
                )
                else -> listOf(
                    Triple(1.dp.toPx(), 3.dp.toPx(), Color.Black.copy(alpha = 0.032f)),
                    Triple(2.dp.toPx(), 7.dp.toPx(), Color.Black.copy(alpha = 0.020f)),
                    Triple(3.dp.toPx(), 11.dp.toPx(), Color.Black.copy(alpha = 0.012f))
                )
            }
        }

        val highlightInset = (minOf(size.width, size.height) * 0.22f).coerceIn(8.dp.toPx(), 44.dp.toPx())
        val highlightY = strokePx + innerHighlightPx * 0.5f
        val canDrawTopLine = size.width > highlightInset * 2f + 4f
        val topLineBrush = if (canDrawTopLine) {
            Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = topLineAlpha),
                    Color.Transparent
                ),
                startX = highlightInset,
                endX = size.width - highlightInset
            )
        } else {
            null
        }

        onDrawWithContent {
            if (shadowLayers.isNotEmpty()) {
                clipPath(clipShapePath, clipOp = ClipOp.Difference) {
                    for ((offsetY, widthPx, color) in shadowLayers) {
                        translate(top = offsetY) {
                            drawOutline(
                                outline = outline,
                                color = color,
                                style = Stroke(width = widthPx)
                            )
                        }
                    }
                }
            }
            clipPath(clipShapePath) {
                if (baseDarkTintColor != null) {
                    drawOutline(outline = outline, color = baseDarkTintColor)
                }
                drawOutline(outline = outline, brush = fillBrush)
                if (optionalAccentFill != null) {
                    drawOutline(outline = outline, color = optionalAccentFill)
                }
            }
            drawContent()
            clipPath(clipShapePath) {
                if (topLineBrush != null) {
                    drawLine(
                        brush = topLineBrush,
                        start = Offset(highlightInset, highlightY),
                        end = Offset(size.width - highlightInset, highlightY),
                        strokeWidth = innerHighlightPx
                    )
                }
                // Double stroke width clipped to shape produces a crisp 1dp inner glass edge.
                drawOutline(
                    outline = outline,
                    brush = borderBrush,
                    style = Stroke(width = strokePx * 2f)
                )
            }
        }
    }
}

/**
 * Theme-aware static Glassmorphism surface container.
 */
@Composable
fun AbirGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = AbirGlassDefaults.PanelShape,
    strength: AbirGlassStrength = AbirGlassStrength.Normal,
    elevated: Boolean = false,
    intensity: Float = AbirGlassDefaults.DEFAULT_INTENSITY,
    accentTint: Color? = null,
    accentFillAlpha: Float = 0f,
    borderTint: Color? = null,
    borderBrighter: Boolean = false,
    maxWhiteFillAlpha: Float = AbirGlassDefaults.MAX_FILL_ALPHA,
    drawShadow: Boolean = true,
    borderWidth: Dp = 1.dp,
    darkTintAlpha: Float? = null,
    fillTopAlphaOverride: Float? = null,
    fillBottomAlphaOverride: Float? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalAbirPalette.current.isDark
    Box(
        modifier = modifier.abirGlass(
            shape = shape,
            strength = strength,
            elevated = elevated,
            isDark = isDark,
            intensity = intensity,
            accentTint = accentTint,
            accentFillAlpha = accentFillAlpha,
            borderTint = borderTint,
            borderBrighter = borderBrighter,
            maxWhiteFillAlpha = maxWhiteFillAlpha,
            drawShadow = drawShadow,
            borderWidth = borderWidth,
            darkTintAlpha = darkTintAlpha,
            fillTopAlphaOverride = fillTopAlphaOverride,
            fillBottomAlphaOverride = fillBottomAlphaOverride
        ),
        contentAlignment = contentAlignment,
        content = content
    )
}

/**
 * Clickable theme-aware static Glassmorphism surface container.
 */
@Composable
fun AbirGlassSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    shape: Shape = AbirGlassDefaults.PillShape,
    strength: AbirGlassStrength = AbirGlassStrength.Normal,
    elevated: Boolean = false,
    intensity: Float = AbirGlassDefaults.DEFAULT_INTENSITY,
    accentTint: Color? = null,
    accentFillAlpha: Float = 0f,
    borderTint: Color? = null,
    borderBrighter: Boolean = false,
    maxWhiteFillAlpha: Float = AbirGlassDefaults.MAX_FILL_ALPHA,
    drawShadow: Boolean = true,
    borderWidth: Dp = 1.dp,
    darkTintAlpha: Float? = null,
    fillTopAlphaOverride: Float? = null,
    fillBottomAlphaOverride: Float? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalAbirPalette.current.isDark
    Box(
        modifier = modifier
            .abirGlass(
                shape = shape,
                strength = strength,
                elevated = elevated,
                isDark = isDark,
                intensity = intensity,
                accentTint = accentTint,
                accentFillAlpha = accentFillAlpha,
                borderTint = borderTint,
                borderBrighter = borderBrighter,
                maxWhiteFillAlpha = maxWhiteFillAlpha,
                drawShadow = drawShadow,
                borderWidth = borderWidth,
                darkTintAlpha = darkTintAlpha,
                fillTopAlphaOverride = fillTopAlphaOverride,
                fillBottomAlphaOverride = fillBottomAlphaOverride
            )
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (isDark) Color.White else Color.Black),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = contentAlignment,
        content = content
    )
}

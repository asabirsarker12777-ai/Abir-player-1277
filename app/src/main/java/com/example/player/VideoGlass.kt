package com.example.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/**
 * Shared visual tokens for the see-through white-frosted glass video player HUD.
 * Pure vector translucent white gradients with zero backdrop blur so video shines
 * clearly through every control without any dark/black plate underlay.
 */
object VideoGlassDefaults {
    val TintColor = Color(0xFF0A0C12)
    const val DEFAULT_TINT_ALPHA = 0f
    const val SHEET_TINT_ALPHA = 0.12f
    const val MAX_SHEET_TINT_ALPHA = 0.12f
    const val BRIGHT_VIDEO_TINT_ALPHA = 0.32f

    const val DEFAULT_FILL_TOP_ALPHA = 0.20f
    const val DEFAULT_FILL_BOTTOM_ALPHA = 0.06f
    const val TRANSPORT_PRIMARY_FILL_TOP_ALPHA = 0.24f
    const val TRANSPORT_PRIMARY_FILL_BOTTOM_ALPHA = 0.08f
    const val SHEET_FILL_TOP_ALPHA = 0.28f
    const val SHEET_FILL_BOTTOM_ALPHA = 0.12f
    const val MAX_WHITE_FILL_ALPHA = 0.35f

    const val DEFAULT_INTENSITY = 0.5f

    val CapsuleShape = RoundedCornerShape(50)
    val PanelShape = RoundedCornerShape(26.dp)
    val SheetShape = RoundedCornerShape(26.dp)
    val MenuShape = RoundedCornerShape(20.dp)
    val OptionShape = RoundedCornerShape(16.dp)

    val TextShadow = Shadow(
        color = Color.Black.copy(alpha = 0.65f),
        offset = Offset(0f, 1.2f),
        blurRadius = 4f
    )

    val StrongTextShadow = Shadow(
        color = Color.Black.copy(alpha = 0.92f),
        offset = Offset(0f, 1.5f),
        blurRadius = 8f
    )

    fun hudTextStyle(base: TextStyle, highContrast: Boolean = false): TextStyle =
        base.copy(shadow = if (highContrast) StrongTextShadow else TextShadow)
}

/**
 * Applies a see-through frosted glass style using only a white-based diagonal gradient,
 * a 1dp glass edge stroke, a thin inner top highlight line, and a light outer-only shadow
 * (drawn strictly outside the shape so translucent panels never show a dark plate underneath).
 *
 * No Haze, Modifier.blur, RenderEffect, or backdrop blur is used.
 */
fun Modifier.videoGlass(
    shape: Shape = VideoGlassDefaults.PanelShape,
    tint: Color = VideoGlassDefaults.TintColor,
    tintAlpha: Float = VideoGlassDefaults.DEFAULT_TINT_ALPHA,
    dense: Boolean = false,
    elevated: Boolean = false,
    borderTint: Color? = null,
    fillTopAlpha: Float = if (dense) VideoGlassDefaults.SHEET_FILL_TOP_ALPHA else VideoGlassDefaults.DEFAULT_FILL_TOP_ALPHA,
    fillBottomAlpha: Float = if (dense) VideoGlassDefaults.SHEET_FILL_BOTTOM_ALPHA else VideoGlassDefaults.DEFAULT_FILL_BOTTOM_ALPHA,
    intensity: Float = VideoGlassDefaults.DEFAULT_INTENSITY,
    brightBackdrop: Boolean = false
): Modifier {
    val clampedIntensity = intensity.coerceIn(0f, 1f)
    // Scale glass alpha safely within readable bounds (white fill never exceeds 0.35f).
    val fillScale = 0.80f + clampedIntensity * 0.40f
    val borderScale = 0.84f + clampedIntensity * 0.32f

    val resolvedTintAlpha = tintAlpha.coerceIn(0f, VideoGlassDefaults.MAX_SHEET_TINT_ALPHA)
    val resolvedFillTop = (fillTopAlpha * fillScale).coerceIn(0.06f, VideoGlassDefaults.MAX_WHITE_FILL_ALPHA)
    val resolvedFillBottom = (fillBottomAlpha * fillScale).coerceIn(0.03f, VideoGlassDefaults.MAX_WHITE_FILL_ALPHA)
    val borderTopAlpha = (0.55f * borderScale).coerceIn(0.40f, 0.68f)
    val borderBottomAlpha = (0.10f * borderScale).coerceIn(0.06f, 0.16f)
    val topLineAlpha = (0.44f * borderScale).coerceIn(0.28f, 0.58f)
    val baseBorderColor = borderTint ?: Color.White

    return this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val clipShapePath = Path().apply { addOutline(outline) }
        val strokePx = 1.dp.toPx()
        val innerHighlightPx = 0.8.dp.toPx()
        val optionalTintColor = if (resolvedTintAlpha > 0.001f) tint.copy(alpha = resolvedTintAlpha) else null

        val fillBrush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = resolvedFillTop),
                Color.White.copy(alpha = resolvedFillBottom)
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
        val borderBrush = Brush.linearGradient(
            colors = listOf(
                baseBorderColor.copy(alpha = borderTopAlpha),
                baseBorderColor.copy(alpha = borderBottomAlpha)
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )

        val shadowLayers = if (elevated) {
            listOf(
                Triple(1.5.dp.toPx(), 4.dp.toPx(), Color.Black.copy(alpha = 0.075f)),
                Triple(2.5.dp.toPx(), 9.dp.toPx(), Color.Black.copy(alpha = 0.055f)),
                Triple(4.dp.toPx(), 15.dp.toPx(), Color.Black.copy(alpha = 0.035f))
            )
        } else {
            listOf(
                Triple(1.dp.toPx(), 3.dp.toPx(), Color.Black.copy(alpha = 0.055f)),
                Triple(2.dp.toPx(), 7.dp.toPx(), Color.Black.copy(alpha = 0.040f)),
                Triple(3.dp.toPx(), 12.dp.toPx(), Color.Black.copy(alpha = 0.025f))
            )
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
            // Draw soft light shadow strictly outside the shape so it never darkens the see-through glass.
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
            clipPath(clipShapePath) {
                if (brightBackdrop) {
                    drawOutline(
                        outline = outline,
                        color = Color.Black.copy(alpha = VideoGlassDefaults.BRIGHT_VIDEO_TINT_ALPHA)
                    )
                }
                if (optionalTintColor != null) {
                    drawOutline(outline = outline, color = optionalTintColor)
                }
                drawOutline(outline = outline, brush = fillBrush)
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

@Composable
fun VideoGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = VideoGlassDefaults.PanelShape,
    tint: Color = VideoGlassDefaults.TintColor,
    tintAlpha: Float = VideoGlassDefaults.DEFAULT_TINT_ALPHA,
    dense: Boolean = false,
    elevated: Boolean = false,
    borderTint: Color? = null,
    fillTopAlpha: Float = if (dense) VideoGlassDefaults.SHEET_FILL_TOP_ALPHA else VideoGlassDefaults.DEFAULT_FILL_TOP_ALPHA,
    fillBottomAlpha: Float = if (dense) VideoGlassDefaults.SHEET_FILL_BOTTOM_ALPHA else VideoGlassDefaults.DEFAULT_FILL_BOTTOM_ALPHA,
    intensity: Float = VideoGlassDefaults.DEFAULT_INTENSITY,
    brightBackdrop: Boolean = false,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(
            modifier = modifier.videoGlass(
                shape = shape,
                tint = tint,
                tintAlpha = tintAlpha,
                dense = dense,
                elevated = elevated,
                borderTint = borderTint,
                fillTopAlpha = fillTopAlpha,
                fillBottomAlpha = fillBottomAlpha,
                intensity = intensity,
                brightBackdrop = brightBackdrop
            ),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}

@Composable
fun VideoGlassSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = VideoGlassDefaults.CapsuleShape,
    tint: Color = VideoGlassDefaults.TintColor,
    tintAlpha: Float = VideoGlassDefaults.DEFAULT_TINT_ALPHA,
    dense: Boolean = false,
    elevated: Boolean = false,
    borderTint: Color? = null,
    fillTopAlpha: Float = if (dense) VideoGlassDefaults.SHEET_FILL_TOP_ALPHA else VideoGlassDefaults.DEFAULT_FILL_TOP_ALPHA,
    fillBottomAlpha: Float = if (dense) VideoGlassDefaults.SHEET_FILL_BOTTOM_ALPHA else VideoGlassDefaults.DEFAULT_FILL_BOTTOM_ALPHA,
    intensity: Float = VideoGlassDefaults.DEFAULT_INTENSITY,
    brightBackdrop: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(
            modifier = modifier
                .videoGlass(
                    shape = shape,
                    tint = tint,
                    tintAlpha = tintAlpha,
                    dense = dense,
                    elevated = elevated,
                    borderTint = borderTint,
                    fillTopAlpha = fillTopAlpha,
                    fillBottomAlpha = fillBottomAlpha,
                    intensity = intensity,
                    brightBackdrop = brightBackdrop
                )
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}

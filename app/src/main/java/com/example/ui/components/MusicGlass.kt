package com.example.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape

/**
 * Static visual tokens for theme-aware Glassmorphism music player surfaces.
 * Delegates rendering directly to [abirGlass] / [AbirGlassSurface] so drawing code is never duplicated.
 */
object MusicGlassDefaults {
    const val DEFAULT_INTENSITY = AbirGlassDefaults.DEFAULT_INTENSITY
    const val MAX_WHITE_FILL_ALPHA = 0.65f
    const val LIGHT_FAINT_DARK_TINT_ALPHA = AbirGlassDefaults.LIGHT_FAINT_DARK_TINT_ALPHA
    const val ACTIVE_ACCENT_FILL_ALPHA = 0.25f

    val PanelShape: RoundedCornerShape = AbirGlassDefaults.PanelShape
    val MiniPlayerShape: RoundedCornerShape = AbirGlassDefaults.MiniPlayerShape
    val PillShape: RoundedCornerShape = AbirGlassDefaults.PillShape
}

/**
 * Delegates to [Modifier.abirGlass] with [AbirGlassStrength.Normal] and the music player's
 * 0.65f white fill clamp so existing Music player visuals remain identical.
 */
fun Modifier.musicGlass(
    shape: Shape = MusicGlassDefaults.PanelShape,
    elevated: Boolean = false,
    isDark: Boolean = true,
    intensity: Float = MusicGlassDefaults.DEFAULT_INTENSITY,
    accentTint: Color? = null,
    accentFillAlpha: Float = 0f,
    borderTint: Color? = null
): Modifier = abirGlass(
    shape = shape,
    strength = AbirGlassStrength.Normal,
    elevated = elevated,
    isDark = isDark,
    intensity = intensity,
    accentTint = accentTint,
    accentFillAlpha = accentFillAlpha,
    borderTint = borderTint,
    borderBrighter = false,
    maxWhiteFillAlpha = MusicGlassDefaults.MAX_WHITE_FILL_ALPHA
)

/**
 * Theme-aware static Glassmorphism surface container for Music mini player and Now Playing sheet.
 */
@Composable
fun MusicGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MusicGlassDefaults.PanelShape,
    elevated: Boolean = false,
    intensity: Float = MusicGlassDefaults.DEFAULT_INTENSITY,
    accentTint: Color? = null,
    accentFillAlpha: Float = 0f,
    borderTint: Color? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    AbirGlassSurface(
        modifier = modifier,
        shape = shape,
        strength = AbirGlassStrength.Normal,
        elevated = elevated,
        intensity = intensity,
        accentTint = accentTint,
        accentFillAlpha = accentFillAlpha,
        borderTint = borderTint,
        borderBrighter = false,
        maxWhiteFillAlpha = MusicGlassDefaults.MAX_WHITE_FILL_ALPHA,
        contentAlignment = contentAlignment,
        content = content
    )
}

/**
 * Clickable theme-aware static Glassmorphism surface container for Music player controls.
 */
@Composable
fun MusicGlassSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    shape: Shape = MusicGlassDefaults.PillShape,
    elevated: Boolean = false,
    intensity: Float = MusicGlassDefaults.DEFAULT_INTENSITY,
    accentTint: Color? = null,
    accentFillAlpha: Float = 0f,
    borderTint: Color? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    AbirGlassSurface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        strength = AbirGlassStrength.Normal,
        elevated = elevated,
        intensity = intensity,
        accentTint = accentTint,
        accentFillAlpha = accentFillAlpha,
        borderTint = borderTint,
        borderBrighter = false,
        maxWhiteFillAlpha = MusicGlassDefaults.MAX_WHITE_FILL_ALPHA,
        contentAlignment = contentAlignment,
        content = content
    )
}

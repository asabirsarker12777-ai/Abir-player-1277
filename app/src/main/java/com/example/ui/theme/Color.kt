package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.model.AccentPreset

// Base AMOLED & Light Surfaces
val AmoledBlack = Color(0xFF000000)
val ObsidianSurface = Color(0xFF0B0B0D)
val ObsidianElevated = Color(0xFF141418)

val PureWhite = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFF3F4F6)
val LightElevated = Color(0xFFFFFFFF)

// Default Crimson Red Accent
val RedAccent = Color(0xFFFF1E38)
val ErrorCoral = Color(0xFFFF3B54)

@Immutable
data class AbirGlassPalette(
    val isDark: Boolean,
    val background: Color,
    val accent: Color,
    val accentDim: Color,
    val onAccent: Color,
    val accentGlow: Color,
    val accentContainer: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassHighlight: Color,
    val glassBorder: Color,
    val glassBorderAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val navBarBottomTint: Color
)

fun buildAbirGlassPalette(
    isDark: Boolean,
    accentPreset: AccentPreset,
    customAccentHex: Long? = null,
    hasCustomBackground: Boolean = false
): AbirGlassPalette {
    val accent = customAccentHex?.let(::Color) ?: Color(accentPreset.colorHex)
    val accentDim = if (customAccentHex != null) {
        Color(
            red = (accent.red * 0.78f).coerceIn(0f, 1f),
            green = (accent.green * 0.78f).coerceIn(0f, 1f),
            blue = (accent.blue * 0.78f).coerceIn(0f, 1f),
            alpha = 1f
        )
    } else {
        Color(accentPreset.dimHex)
    }
    val luminance = 0.299f * accent.red + 0.587f * accent.green + 0.114f * accent.blue
    val onAccent = if (luminance > 0.62f) Color.Black else Color.White

    return if (isDark) {
        AbirGlassPalette(
            isDark = true,
            background = AmoledBlack,
            accent = accent,
            accentDim = accentDim,
            onAccent = onAccent,
            accentGlow = accent.copy(alpha = 0.24f),
            accentContainer = accent.copy(alpha = 0.20f),
            glassSurface = Color(if (hasCustomBackground) 0x8F14151C else 0xB8121318),
            glassSurfaceElevated = Color(if (hasCustomBackground) 0xB31E202B else 0xD61A1B22),
            glassHighlight = Color(if (hasCustomBackground) 0x48FFFFFF else 0x36FFFFFF),
            glassBorder = Color(if (hasCustomBackground) 0x36FFFFFF else 0x29FFFFFF),
            glassBorderAccent = accent.copy(alpha = 0.62f),
            textPrimary = Color(0xFFFAFAFC),
            textSecondary = Color(if (hasCustomBackground) 0xFFD2D5DF else 0xFFA6A8B2),
            textMuted = Color(if (hasCustomBackground) 0xFFA3A7B5 else 0xFF6E707A),
            navBarBottomTint = Color(if (hasCustomBackground) 0xB80A0B10 else 0xE608080B)
        )
    } else {
        AbirGlassPalette(
            isDark = false,
            background = Color(0xFFF6F7FA),
            accent = accent,
            accentDim = accentDim,
            onAccent = onAccent,
            accentGlow = accent.copy(alpha = 0.16f),
            accentContainer = accent.copy(alpha = 0.14f),
            glassSurface = Color(if (hasCustomBackground) 0xA8FFFFFF else 0xC8FFFFFF),
            glassSurfaceElevated = Color(if (hasCustomBackground) 0xCCFFFFFF else 0xE8FFFFFF),
            glassHighlight = Color(0xFFFFFFFF),
            glassBorder = Color(if (hasCustomBackground) 0x44FFFFFF else 0x24000000),
            glassBorderAccent = accent.copy(alpha = 0.56f),
            textPrimary = Color(0xFF101116),
            textSecondary = Color(if (hasCustomBackground) 0xFF282B36 else 0xFF4F5360),
            textMuted = Color(if (hasCustomBackground) 0xFF565B6B else 0xFF818696),
            navBarBottomTint = Color(if (hasCustomBackground) 0xC8F2F4F8 else 0xE8F2F3F7)
        )
    }
}

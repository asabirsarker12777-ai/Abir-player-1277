package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.model.AccentPreset
import com.example.model.BackgroundPreset

// Base AMOLED & Light Surfaces
val AmoledBlack = Color(0xFF000000)
val ObsidianSurface = Color(0xFF0B1124)
val ObsidianElevated = Color(0xFF141D3B)

val PureWhite = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFF0F4FF)
val LightElevated = Color(0xFFFFFFFF)

// Default Crimson Red Accent
val RedAccent = Color(0xFFFF1E38)
val ErrorCoral = Color(0xFFFF3B54)

@Immutable
data class OptionGradientTint(
    val accent: Color,
    val gradientColors: List<Color>
)

@Immutable
data class AbirGlassPalette(
    val isDark: Boolean,
    val background: Color,
    val backgroundGradient: List<Color>,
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
    val navBarBottomTint: Color,
    val liquidGlassEnabled: Boolean = true,
    val liquidGlassIntensity: Float = 0.45f
) {
    fun optionTint(primary: Color, secondary: Color): OptionGradientTint {
        return if (isDark) {
            OptionGradientTint(
                accent = primary,
                gradientColors = listOf(
                    primary.copy(alpha = 0.24f),
                    secondary.copy(alpha = 0.14f),
                    glassSurface
                )
            )
        } else {
            OptionGradientTint(
                accent = primary,
                gradientColors = listOf(
                    primary.copy(alpha = 0.13f),
                    secondary.copy(alpha = 0.08f),
                    glassSurfaceElevated
                )
            )
        }
    }
}

object AbirOptionColors {
    val MusicRose = Color(0xFFFF3D7F)
    val MusicPlum = Color(0xFF9333EA)

    val VideoBlue = Color(0xFF2E8BFF)
    val VideoCyan = Color(0xFF06B6D4)

    val NetworkIndigo = Color(0xFF6D4AFF)
    val NetworkSky = Color(0xFF3B82F6)

    val AudioFileEmerald = Color(0xFF00D69A)
    val AudioFileTeal = Color(0xFF0EA5E9)

    val VideoFileAmber = Color(0xFFFF9800)
    val VideoFileCoral = Color(0xFFFF4D6D)

    val DownloadCyan = Color(0xFF00C2FF)
    val DownloadIndigo = Color(0xFF4F46E5)

    val OutputMagenta = Color(0xFFE040FB)
    val OutputViolet = Color(0xFF7C3AED)

    val TimerGold = Color(0xFFFFB300)
    val TimerOrange = Color(0xFFFF6D00)

    val VaultTeal = Color(0xFF14B8A6)
    val VaultBlue = Color(0xFF2563EB)
}

fun buildAbirGlassPalette(
    isDark: Boolean,
    accentPreset: AccentPreset,
    customAccentHex: Long? = null,
    hasCustomBackground: Boolean = false,
    backgroundPreset: BackgroundPreset = BackgroundPreset.OBSIDIAN_BLACK,
    liquidGlassEnabled: Boolean = true,
    liquidGlassIntensity: Float = 0.45f
): AbirGlassPalette {
    val isAdaptiveGlow = customAccentHex == null && accentPreset == AccentPreset.MONOCHROME_GLOW
    val accent = when {
        customAccentHex != null -> Color(customAccentHex)
        isAdaptiveGlow -> if (isDark) Color(0xFFFFFFFF) else Color(0xFF0A0B10)
        else -> Color(accentPreset.colorHex)
    }
    val accentDim = when {
        customAccentHex != null -> Color(
            red = (accent.red * 0.78f).coerceIn(0f, 1f),
            green = (accent.green * 0.78f).coerceIn(0f, 1f),
            blue = (accent.blue * 0.78f).coerceIn(0f, 1f),
            alpha = 1f
        )
        isAdaptiveGlow -> if (isDark) Color(0xFFD8DBE4) else Color(0xFF232634)
        else -> Color(accentPreset.dimHex)
    }
    val luminance = 0.299f * accent.red + 0.587f * accent.green + 0.114f * accent.blue
    val onAccent = if (luminance > 0.62f) Color.Black else Color.White
    val t = if (liquidGlassEnabled) liquidGlassIntensity.coerceIn(0f, 1f) else 0f

    return if (isDark) {
        val bgStart = Color(backgroundPreset.darkStartHex)
        val bgMid = Color(backgroundPreset.darkMidHex)
        val bgEnd = Color(backgroundPreset.darkEndHex)
        val isObsidian = backgroundPreset == BackgroundPreset.OBSIDIAN_BLACK

        val whiteGlassSurface = if (liquidGlassEnabled) {
            val baseAlpha = if (hasCustomBackground) 0.06f else 0.045f
            Color.White.copy(alpha = (baseAlpha + t * 0.165f).coerceIn(0.045f, 0.25f))
        } else {
            Color(if (isObsidian) 0xE614151B else 0xE6101B38)
        }
        val whiteGlassElevated = if (liquidGlassEnabled) {
            val baseAlpha = if (hasCustomBackground) 0.105f else 0.085f
            Color.White.copy(alpha = (baseAlpha + t * 0.205f).coerceIn(0.08f, 0.32f))
        } else {
            Color(if (isObsidian) 0xF01C1E26 else 0xF016254C)
        }
        val glassHighlightColor = if (liquidGlassEnabled) {
            Color.White.copy(alpha = (0.44f + t * 0.38f).coerceIn(0.42f, 0.84f))
        } else {
            Color.White.copy(alpha = 0.14f)
        }
        val glassBorderColor = if (liquidGlassEnabled) {
            Color.White.copy(alpha = (0.16f + t * 0.22f).coerceIn(0.14f, 0.40f))
        } else {
            Color.White.copy(alpha = 0.10f)
        }

        AbirGlassPalette(
            isDark = true,
            background = bgStart,
            backgroundGradient = listOf(bgStart, bgMid, bgEnd),
            accent = accent,
            accentDim = accentDim,
            onAccent = onAccent,
            accentGlow = accent.copy(alpha = if (isAdaptiveGlow) 0.28f else 0.26f),
            accentContainer = accent.copy(alpha = if (isAdaptiveGlow) 0.18f else 0.22f),
            glassSurface = whiteGlassSurface,
            glassSurfaceElevated = whiteGlassElevated,
            glassHighlight = glassHighlightColor,
            glassBorder = glassBorderColor,
            glassBorderAccent = accent.copy(alpha = if (isAdaptiveGlow) 0.62f else 0.68f),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(if (isObsidian) 0xFFD0D4E0 else if (hasCustomBackground) 0xFFE8EEF9 else 0xFFD4DCEE),
            textMuted = Color(if (isObsidian) 0xFF969CAF else if (hasCustomBackground) 0xFFBCC6E0 else 0xFFA0ACC8),
            navBarBottomTint = bgStart.copy(alpha = if (hasCustomBackground) 0.42f else 0.50f),
            liquidGlassEnabled = liquidGlassEnabled,
            liquidGlassIntensity = t
        )
    } else {
        val bgStart = Color(backgroundPreset.lightStartHex)
        val bgMid = Color(backgroundPreset.lightMidHex)
        val bgEnd = Color(backgroundPreset.lightEndHex)

        val lightGlassSurface = if (liquidGlassEnabled) {
            val baseAlpha = if (hasCustomBackground) 0.34f else 0.42f
            Color.White.copy(alpha = (baseAlpha + t * 0.44f).coerceIn(0.34f, 0.88f))
        } else {
            Color(0xFFF3F6FC)
        }
        val lightGlassElevated = if (liquidGlassEnabled) {
            val baseAlpha = if (hasCustomBackground) 0.52f else 0.60f
            Color.White.copy(alpha = (baseAlpha + t * 0.34f).coerceIn(0.50f, 0.95f))
        } else {
            Color.White
        }
        val lightHighlight = if (liquidGlassEnabled) {
            Color.White.copy(alpha = (0.82f + t * 0.18f).coerceIn(0.80f, 1.0f))
        } else {
            Color.White
        }
        val lightBorder = if (liquidGlassEnabled) {
            if (hasCustomBackground) {
                Color.White.copy(alpha = (0.50f + t * 0.38f).coerceIn(0.48f, 0.92f))
            } else {
                Color(0xFF0B1024).copy(alpha = 0.11f + t * 0.10f)
            }
        } else {
            Color(0x200B1024)
        }

        AbirGlassPalette(
            isDark = false,
            background = bgStart,
            backgroundGradient = listOf(bgStart, bgMid, bgEnd),
            accent = accent,
            accentDim = accentDim,
            onAccent = onAccent,
            accentGlow = accent.copy(alpha = if (isAdaptiveGlow) 0.20f else 0.19f),
            accentContainer = accent.copy(alpha = if (isAdaptiveGlow) 0.12f else 0.15f),
            glassSurface = lightGlassSurface,
            glassSurfaceElevated = lightGlassElevated,
            glassHighlight = lightHighlight,
            glassBorder = lightBorder,
            glassBorderAccent = accent.copy(alpha = if (isAdaptiveGlow) 0.44f else 0.62f),
            textPrimary = Color(0xFF0A0C14),
            textSecondary = Color(if (hasCustomBackground) 0xFF212840 else 0xFF475068),
            textMuted = Color(if (hasCustomBackground) 0xFF4B5570 else 0xFF747D94),
            navBarBottomTint = bgMid.copy(alpha = if (hasCustomBackground) 0.72f else 0.84f),
            liquidGlassEnabled = liquidGlassEnabled,
            liquidGlassIntensity = t
        )
    }
}

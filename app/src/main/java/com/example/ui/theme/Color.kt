package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.model.AccentPreset
import com.example.model.BackgroundPreset

// UI 2.0 Core Dark Palette
val AmoledBlack = Color(0xFF000000)
val Ui2Background = Color(0xFF090B10)
val Ui2SecondaryBg = Color(0xFF10141D)
val Ui2CardBg = Color(0xFF171C27)
val Ui2PrimaryAccent = Color(0xFF8B5CF6)
val Ui2SecondaryAccent = Color(0xFF22D3EE)
val Ui2TextPrimary = Color(0xFFFFFFFF)
val Ui2TextSecondary = Color(0xFF9299A8)
val Ui2Divider = Color(0xFF252B38)

val ObsidianSurface = Ui2SecondaryBg
val ObsidianElevated = Ui2CardBg

val PureWhite = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFF3F6FC)
val LightElevated = Color(0xFFFFFFFF)

// Semantic Accents
val RedAccent = Color(0xFFFF1E38)
val ErrorCoral = Color(0xFFEF4444)

@Immutable
data class OptionGradientTint(
    val accent: Color,
    val gradientColors: List<Color>
)

@Immutable
data class AbirGlassPalette(
    val isDark: Boolean,
    val background: Color,
    val secondaryBackground: Color,
    val backgroundGradient: List<Color>,
    val accent: Color,
    val accentDim: Color,
    val secondaryAccent: Color,
    val onAccent: Color,
    val accentGlow: Color,
    val accentContainer: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassHighlight: Color,
    val glassBorder: Color,
    val glassBorderAccent: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val navBarBottomTint: Color
) {
    fun optionTint(primary: Color, secondary: Color): OptionGradientTint {
        return if (isDark) {
            OptionGradientTint(
                accent = primary,
                gradientColors = listOf(
                    primary.copy(alpha = 0.22f),
                    secondary.copy(alpha = 0.12f),
                    glassSurface
                )
            )
        } else {
            OptionGradientTint(
                accent = primary,
                gradientColors = listOf(
                    primary.copy(alpha = 0.12f),
                    secondary.copy(alpha = 0.07f),
                    glassSurfaceElevated
                )
            )
        }
    }
}

object AbirOptionColors {
    val MusicRose = Color(0xFFEC4899)
    val MusicPlum = Color(0xFF8B5CF6)

    val VideoBlue = Color(0xFF3B82F6)
    val VideoCyan = Color(0xFF22D3EE)

    val NetworkIndigo = Color(0xFF8B5CF6)
    val NetworkSky = Color(0xFF22D3EE)

    val AudioFileEmerald = Color(0xFF10B981)
    val AudioFileTeal = Color(0xFF22D3EE)

    val VideoFileAmber = Color(0xFFF59E0B)
    val VideoFileCoral = Color(0xFFFB7185)

    val DownloadCyan = Color(0xFF22D3EE)
    val DownloadIndigo = Color(0xFF6366F1)

    val OutputMagenta = Color(0xFFD946EF)
    val OutputViolet = Color(0xFF8B5CF6)

    val TimerGold = Color(0xFFF59E0B)
    val TimerOrange = Color(0xFFEA580C)

    val VaultTeal = Color(0xFF14B8A6)
    val VaultBlue = Color(0xFF3B82F6)
}

fun buildAbirGlassPalette(
    isDark: Boolean,
    accentPreset: AccentPreset,
    customAccentHex: Long? = null,
    hasCustomBackground: Boolean = false,
    backgroundPreset: BackgroundPreset = BackgroundPreset.MIDNIGHT_SLATE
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
    val secondaryAccent = if (accentPreset == AccentPreset.CYAN && customAccentHex == null) {
        Ui2PrimaryAccent
    } else {
        Ui2SecondaryAccent
    }
    val luminance = 0.299f * accent.red + 0.587f * accent.green + 0.114f * accent.blue
    val onAccent = if (luminance > 0.65f) Color.Black else Color.White

    return if (isDark) {
        val bgStart = Color(backgroundPreset.darkStartHex)
        val bgMid = Color(backgroundPreset.darkMidHex)
        val bgEnd = Color(backgroundPreset.darkEndHex)
        val isMidnightSlate = backgroundPreset == BackgroundPreset.MIDNIGHT_SLATE
        val isObsidian = backgroundPreset == BackgroundPreset.OBSIDIAN_BLACK
        val tintedGlass = when {
            isMidnightSlate -> Color(if (hasCustomBackground) 0xA8171C27 else 0xF2171C27)
            isObsidian -> Color(if (hasCustomBackground) 0x8C0E1015 else 0xE6101218)
            else -> Color(if (hasCustomBackground) 0x99121B36 else 0xD9141E3B)
        }
        val tintedGlassElevated = when {
            isMidnightSlate -> Color(if (hasCustomBackground) 0xBA1E2433 else 0xFF1D2332)
            isObsidian -> Color(if (hasCustomBackground) 0xA6161922 else 0xFF161922)
            else -> Color(if (hasCustomBackground) 0xB21A264A else 0xEB1A264A)
        }
        val dividerColor = if (isMidnightSlate || isObsidian) Ui2Divider else Color(0x33FFFFFF)

        AbirGlassPalette(
            isDark = true,
            background = bgStart,
            secondaryBackground = bgMid,
            backgroundGradient = listOf(bgStart, bgMid, bgEnd),
            accent = accent,
            accentDim = accentDim,
            secondaryAccent = secondaryAccent,
            onAccent = onAccent,
            accentGlow = accent.copy(alpha = if (isAdaptiveGlow) 0.24f else 0.22f),
            accentContainer = accent.copy(alpha = if (isAdaptiveGlow) 0.16f else 0.18f),
            glassSurface = tintedGlass,
            glassSurfaceElevated = tintedGlassElevated,
            glassHighlight = Color(if (isMidnightSlate) 0x2EFFFFFF else if (isObsidian) 0x28FFFFFF else 0x38FFFFFF),
            glassBorder = if (isMidnightSlate) Ui2Divider else if (isObsidian) Color(0xFF222733) else Color(0x2EFFFFFF),
            glassBorderAccent = accent.copy(alpha = if (isAdaptiveGlow) 0.56f else 0.62f),
            divider = dividerColor,
            textPrimary = Ui2TextPrimary,
            textSecondary = if (isMidnightSlate) Ui2TextSecondary else if (isObsidian) Color(0xFFA0A7B5) else Color(0xFFB8C2DC),
            textMuted = if (isMidnightSlate || isObsidian) Color(0xFF666E80) else Color(0xFF8390B2),
            navBarBottomTint = bgStart.copy(alpha = if (hasCustomBackground) 0.72f else 0.88f)
        )
    } else {
        val bgStart = Color(backgroundPreset.lightStartHex)
        val bgMid = Color(backgroundPreset.lightMidHex)
        val bgEnd = Color(backgroundPreset.lightEndHex)

        AbirGlassPalette(
            isDark = false,
            background = bgStart,
            secondaryBackground = bgMid,
            backgroundGradient = listOf(bgStart, bgMid, bgEnd),
            accent = accent,
            accentDim = accentDim,
            secondaryAccent = Color(0xFF0891B2),
            onAccent = onAccent,
            accentGlow = accent.copy(alpha = 0.18f),
            accentContainer = accent.copy(alpha = 0.13f),
            glassSurface = Color(if (hasCustomBackground) 0xADFFFFFF else 0xEAFFFFFF),
            glassSurfaceElevated = Color(if (hasCustomBackground) 0xD6FFFFFF else 0xFFFFFFFF),
            glassHighlight = Color(0xFFFFFFFF),
            glassBorder = Color(if (hasCustomBackground) 0x66FFFFFF else 0xFFD9DFEC),
            glassBorderAccent = accent.copy(alpha = 0.55f),
            divider = Color(0xFFE1E6F0),
            textPrimary = Color(0xFF090B10),
            textSecondary = Color(0xFF525A6B),
            textMuted = Color(0xFF7B8394),
            navBarBottomTint = bgMid.copy(alpha = if (hasCustomBackground) 0.84f else 0.94f)
        )
    }
}

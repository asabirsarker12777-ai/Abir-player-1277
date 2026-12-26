package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.model.AccentPreset
import com.example.model.BackgroundPreset

// Core Minimal Palette (Soft Lavender Light / Deep Dark / Subtle Teal)
val AmoledBlack = Color(0xFF000000)
val Ui2Background = Color(0xFF0D0F14)
val Ui2SecondaryBg = Color(0xFF13161E)
val Ui2CardBg = Color(0xFF1A1E29)
val Ui2PrimaryAccent = Color(0xFF14B8A6)
val Ui2SecondaryAccent = Color(0xFF0D9488)
val Ui2TextPrimary = Color(0xFFFFFFFF)
val Ui2TextSecondary = Color(0xFF9AA3B5)
val Ui2Divider = Color(0xFF262C3B)

val ObsidianSurface = Ui2SecondaryBg
val ObsidianElevated = Ui2CardBg

val PureWhite = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFF4F1FA)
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
    val secondaryAccent = when {
        isAdaptiveGlow -> if (isDark) Color(0xFFD0D5E2) else Color(0xFF33384A)
        accentPreset == AccentPreset.TEAL && customAccentHex == null -> Color(0xFF0D9488)
        accentPreset == AccentPreset.CYAN && customAccentHex == null -> Ui2PrimaryAccent
        else -> accentDim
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
            isMidnightSlate -> Color(if (hasCustomBackground) 0xA61A1E29 else 0xD41A1E29)
            isObsidian -> Color(if (hasCustomBackground) 0x9911141B else 0xCF12151C)
            else -> Color(if (hasCustomBackground) 0xA1141E3B else 0xC715203E)
        }
        val tintedGlassElevated = when {
            isMidnightSlate -> Color(if (hasCustomBackground) 0xBF222836 else 0xE6222836)
            isObsidian -> Color(if (hasCustomBackground) 0xB3191D27 else 0xE0191D27)
            else -> Color(if (hasCustomBackground) 0xBF1C294D else 0xDA1C294D)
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
            accentGlow = accent.copy(alpha = if (isAdaptiveGlow) 0.16f else 0.15f),
            accentContainer = accent.copy(alpha = if (isAdaptiveGlow) 0.15f else 0.17f),
            glassSurface = tintedGlass,
            glassSurfaceElevated = tintedGlassElevated,
            glassHighlight = Color(if (isMidnightSlate) 0x36FFFFFF else if (isObsidian) 0x2EFFFFFF else 0x3DFFFFFF),
            glassBorder = if (isMidnightSlate) Color(0x2BFFFFFF) else if (isObsidian) Color(0x24FFFFFF) else Color(0x33FFFFFF),
            glassBorderAccent = accent.copy(alpha = if (isAdaptiveGlow) 0.50f else 0.58f),
            divider = dividerColor,
            textPrimary = Ui2TextPrimary,
            textSecondary = if (isMidnightSlate) Ui2TextSecondary else if (isObsidian) Color(0xFFA0A7B5) else Color(0xFFB8C2DC),
            textMuted = if (isMidnightSlate || isObsidian) Color(0xFF70798C) else Color(0xFF8390B2),
            navBarBottomTint = bgStart.copy(alpha = if (hasCustomBackground) 0.72f else 0.80f)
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
            secondaryAccent = when {
                isAdaptiveGlow -> Color(0xFF33384A)
                accentPreset == AccentPreset.TEAL && customAccentHex == null -> Color(0xFF0F766E)
                else -> accentDim
            },
            onAccent = onAccent,
            accentGlow = accent.copy(alpha = 0.12f),
            accentContainer = accent.copy(alpha = 0.12f),
            glassSurface = Color(if (hasCustomBackground) 0xC8FFFFFF else 0xDBFFFFFF),
            glassSurfaceElevated = Color(if (hasCustomBackground) 0xDEFFFFFF else 0xEEFFFFFF),
            glassHighlight = Color(0xFFFFFFFF),
            glassBorder = Color(if (hasCustomBackground) 0xB8FFFFFF else 0xCCE5DFF2),
            glassBorderAccent = accent.copy(alpha = 0.50f),
            divider = Color(0xFFE6E0F2),
            textPrimary = Color(0xFF111319),
            textSecondary = Color(0xFF525666),
            textMuted = Color(0xFF777B8E),
            navBarBottomTint = Color(0xFFFFFFFF).copy(alpha = if (hasCustomBackground) 0.76f else 0.84f)
        )
    }
}

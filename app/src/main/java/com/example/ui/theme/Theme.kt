package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AccentPreset
import com.example.model.AppThemeMode
import com.example.model.BackgroundPreset

val LocalAbirPalette = staticCompositionLocalOf {
    buildAbirGlassPalette(
        isDark = true,
        accentPreset = AccentPreset.MONOCHROME_GLOW,
        backgroundPreset = BackgroundPreset.OBSIDIAN_BLACK
    )
}

private val AbirShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun AbirPlayerTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    accentPreset: AccentPreset = AccentPreset.MONOCHROME_GLOW,
    backgroundPreset: BackgroundPreset = BackgroundPreset.OBSIDIAN_BLACK,
    customAccentHex: Long? = null,
    hasCustomBackground: Boolean = false,
    liquidGlassEnabled: Boolean = true,
    liquidGlassIntensity: Float = 0.45f,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.WHITE -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val palette = buildAbirGlassPalette(
        isDark = isDark,
        accentPreset = accentPreset,
        customAccentHex = customAccentHex,
        hasCustomBackground = hasCustomBackground,
        backgroundPreset = backgroundPreset,
        liquidGlassEnabled = liquidGlassEnabled,
        liquidGlassIntensity = liquidGlassIntensity
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.accent,
            secondary = palette.accentDim,
            onSecondary = palette.onAccent,
            secondaryContainer = ObsidianElevated,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.accent,
            onTertiary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.background,
            onSurface = palette.textPrimary,
            surfaceVariant = ObsidianSurface,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainer = ObsidianSurface,
            surfaceContainerHigh = ObsidianElevated,
            outline = palette.glassBorder,
            outlineVariant = palette.glassHighlight,
            error = ErrorCoral,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.accent,
            secondary = palette.accentDim,
            onSecondary = palette.onAccent,
            secondaryContainer = LightSurface,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.accent,
            onTertiary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.background,
            onSurface = palette.textPrimary,
            surfaceVariant = LightSurface,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainer = LightElevated,
            surfaceContainerHigh = PureWhite,
            outline = palette.glassBorder,
            outlineVariant = palette.glassHighlight,
            error = ErrorCoral,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalAbirPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AbirTypography,
            shapes = AbirShapes,
            content = content
        )
    }
}

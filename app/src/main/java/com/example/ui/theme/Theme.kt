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
        accentPreset = AccentPreset.VIOLET,
        backgroundPreset = BackgroundPreset.MIDNIGHT_SLATE
    )
}

private val AbirShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp)
)

@Composable
fun AbirPlayerTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    accentPreset: AccentPreset = AccentPreset.VIOLET,
    backgroundPreset: BackgroundPreset = BackgroundPreset.MIDNIGHT_SLATE,
    customAccentHex: Long? = null,
    hasCustomBackground: Boolean = false,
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
        backgroundPreset = backgroundPreset
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.accent,
            secondary = palette.secondaryAccent,
            onSecondary = Color.Black,
            secondaryContainer = ObsidianElevated,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.secondaryAccent,
            onTertiary = Color.Black,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.secondaryBackground,
            onSurface = palette.textPrimary,
            surfaceVariant = ObsidianElevated,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainer = ObsidianSurface,
            surfaceContainerHigh = ObsidianElevated,
            outline = palette.glassBorder,
            outlineVariant = palette.divider,
            error = ErrorCoral,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.accent,
            secondary = palette.secondaryAccent,
            onSecondary = Color.White,
            secondaryContainer = LightSurface,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.secondaryAccent,
            onTertiary = Color.White,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.background,
            onSurface = palette.textPrimary,
            surfaceVariant = LightSurface,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainer = LightElevated,
            surfaceContainerHigh = PureWhite,
            outline = palette.glassBorder,
            outlineVariant = palette.divider,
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

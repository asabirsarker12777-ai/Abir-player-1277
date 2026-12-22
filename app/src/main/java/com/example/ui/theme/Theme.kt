package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.AccentPreset
import com.example.model.AppThemeMode
import com.example.model.BackgroundPreset

val LocalAbirPalette = staticCompositionLocalOf {
    buildAbirGlassPalette(
        isDark = true,
        accentPreset = AccentPreset.MONOCHROME_GLOW,
        backgroundPreset = BackgroundPreset.MIDNIGHT_SLATE
    )
}

private val AbirShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
private fun rememberSystemReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun AbirPlayerTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.MONOCHROME_GLOW,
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

    val targetPalette = remember(isDark, accentPreset, backgroundPreset, customAccentHex, hasCustomBackground) {
        buildAbirGlassPalette(
            isDark = isDark,
            accentPreset = accentPreset,
            customAccentHex = customAccentHex,
            hasCustomBackground = hasCustomBackground,
            backgroundPreset = backgroundPreset
        )
    }

    val reduceMotion = rememberSystemReduceMotion()
    val colorSpec = remember(reduceMotion) {
        if (reduceMotion) SnapSpec()
        else tween<Color>(durationMillis = 210, easing = FastOutSlowInEasing)
    }

    // Smooth synchronized cross-transition prevents partial-frame flicker between Dark & White modes
    val background by animateColorAsState(targetPalette.background, colorSpec, label = "theme_bg")
    val secondaryBackground by animateColorAsState(targetPalette.secondaryBackground, colorSpec, label = "theme_sec_bg")
    val accent by animateColorAsState(targetPalette.accent, colorSpec, label = "theme_accent")
    val accentDim by animateColorAsState(targetPalette.accentDim, colorSpec, label = "theme_accent_dim")
    val secondaryAccent by animateColorAsState(targetPalette.secondaryAccent, colorSpec, label = "theme_sec_accent")
    val glassSurface by animateColorAsState(targetPalette.glassSurface, colorSpec, label = "theme_surface")
    val glassSurfaceElevated by animateColorAsState(targetPalette.glassSurfaceElevated, colorSpec, label = "theme_surface_elev")
    val divider by animateColorAsState(targetPalette.divider, colorSpec, label = "theme_divider")
    val glassBorder by animateColorAsState(targetPalette.glassBorder, colorSpec, label = "theme_border")
    val textPrimary by animateColorAsState(targetPalette.textPrimary, colorSpec, label = "theme_text_pri")
    val textSecondary by animateColorAsState(targetPalette.textSecondary, colorSpec, label = "theme_text_sec")
    val textMuted by animateColorAsState(targetPalette.textMuted, colorSpec, label = "theme_text_muted")
    val navBarBottomTint by animateColorAsState(targetPalette.navBarBottomTint, colorSpec, label = "theme_nav_tint")

    val bgStart by animateColorAsState(
        targetPalette.backgroundGradient.getOrElse(0) { targetPalette.background },
        colorSpec,
        label = "theme_grad_0"
    )
    val bgMid by animateColorAsState(
        targetPalette.backgroundGradient.getOrElse(1) { targetPalette.secondaryBackground },
        colorSpec,
        label = "theme_grad_1"
    )
    val bgEnd by animateColorAsState(
        targetPalette.backgroundGradient.getOrElse(2) { targetPalette.background },
        colorSpec,
        label = "theme_grad_2"
    )

    val palette = remember(
        targetPalette,
        background,
        secondaryBackground,
        accent,
        accentDim,
        secondaryAccent,
        glassSurface,
        glassSurfaceElevated,
        divider,
        glassBorder,
        textPrimary,
        textSecondary,
        textMuted,
        navBarBottomTint,
        bgStart,
        bgMid,
        bgEnd
    ) {
        targetPalette.copy(
            background = background,
            secondaryBackground = secondaryBackground,
            backgroundGradient = listOf(bgStart, bgMid, bgEnd),
            accent = accent,
            accentDim = accentDim,
            secondaryAccent = secondaryAccent,
            accentGlow = accent.copy(alpha = targetPalette.accentGlow.alpha),
            accentContainer = accent.copy(alpha = targetPalette.accentContainer.alpha),
            glassSurface = glassSurface,
            glassSurfaceElevated = glassSurfaceElevated,
            glassBorder = glassBorder,
            glassBorderAccent = accent.copy(alpha = targetPalette.glassBorderAccent.alpha),
            divider = divider,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            textMuted = textMuted,
            navBarBottomTint = navBarBottomTint
        )
    }

    val colorScheme = remember(palette) {
        val secondaryLum = 0.299f * palette.secondaryAccent.red +
            0.587f * palette.secondaryAccent.green +
            0.114f * palette.secondaryAccent.blue
        val onSecondary = if (secondaryLum > 0.65f) Color.Black else Color.White

        if (palette.isDark) {
            darkColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                primaryContainer = palette.accentContainer,
                onPrimaryContainer = palette.accent,
                secondary = palette.secondaryAccent,
                onSecondary = onSecondary,
                secondaryContainer = palette.glassSurfaceElevated,
                onSecondaryContainer = palette.textPrimary,
                tertiary = palette.secondaryAccent,
                onTertiary = onSecondary,
                background = palette.background,
                onBackground = palette.textPrimary,
                surface = palette.secondaryBackground,
                onSurface = palette.textPrimary,
                surfaceVariant = palette.glassSurfaceElevated,
                onSurfaceVariant = palette.textSecondary,
                surfaceContainer = palette.glassSurface,
                surfaceContainerHigh = palette.glassSurfaceElevated,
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
                onSecondary = onSecondary,
                secondaryContainer = palette.secondaryBackground,
                onSecondaryContainer = palette.textPrimary,
                tertiary = palette.secondaryAccent,
                onTertiary = onSecondary,
                background = palette.background,
                onBackground = palette.textPrimary,
                surface = palette.glassSurface,
                onSurface = palette.textPrimary,
                surfaceVariant = palette.secondaryBackground,
                onSurfaceVariant = palette.textSecondary,
                surfaceContainer = palette.glassSurface,
                surfaceContainerHigh = palette.glassSurfaceElevated,
                outline = palette.glassBorder,
                outlineVariant = palette.divider,
                error = ErrorCoral,
                onError = Color.White
            )
        }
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

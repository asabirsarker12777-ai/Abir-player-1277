package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette
import kotlinx.coroutines.launch

data class GlassMenuOption(
    val label: String,
    val subtitle: String? = null,
    val icon: ImageVector,
    val isDestructive: Boolean = false,
    val accentTint: Color? = null,
    val testTag: String? = null,
    val onClick: () -> Unit
)

@Composable
fun LiquidGlassActionDialog(
    title: String,
    subtitle: String? = null,
    artworkUri: String? = null,
    headerIcon: ImageVector? = null,
    message: String? = null,
    options: List<GlassMenuOption>,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotionEnabled()

    TrackGlassOverlayBackdrop()

    val scaleAnim = remember { Animatable(if (reduceMotion) 1f else 0.88f) }
    val alphaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val shiftYAnim = remember { Animatable(if (reduceMotion) 0f else 28f) }

    // Crisp tactile vibration + spring pop animation when translucent Liquid Glass menu opens
    LaunchedEffect(title, options.size, reduceMotion) {
        performMenuVibration(context, haptics)
        if (reduceMotion) {
            alphaAnim.snapTo(1f)
            scaleAnim.snapTo(1f)
            shiftYAnim.snapTo(0f)
        } else {
            launch {
                alphaAnim.animateTo(1f, tween(170, easing = FastOutSlowInEasing))
            }
            launch {
                scaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.74f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                shiftYAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.80f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableNativeDialogBlur(blurRadiusDp = 18.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glassDialogScrimColor(palette.isDark, alphaAnim.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            val containerShape = RoundedCornerShape(30.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        alpha = alphaAnim.value
                        translationY = shiftYAnim.value
                    }
                    .glassmorphismPanel(
                        cornerRadius = 30.dp,
                        isDark = palette.isDark,
                        accentColor = palette.accent,
                        elevation = if (palette.isDark) 20.dp else 14.dp
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!artworkUri.isNullOrBlank()) {
                        ArtworkThumbnail(
                            artworkUri = artworkUri,
                            contentDescription = title,
                            modifier = Modifier.size(48.dp),
                            cornerRadius = 14.dp
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (palette.isDark) Color.White.copy(alpha = 0.10f) else palette.accentGlow
                                )
                                .border(
                                    0.9.dp,
                                    Color.White.copy(alpha = if (palette.isDark) 0.18f else 0.4f),
                                    RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = headerIcon ?: AbirIcons.MoreVert,
                                contentDescription = null,
                                tint = if (palette.isDark) Color.White else palette.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = glassDialogSecondaryTextColor(palette.isDark),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            performTapVibration(context, haptics)
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("glass_menu_close")
                    ) {
                        Icon(
                            imageVector = AbirIcons.Close,
                            contentDescription = "Close options",
                            tint = glassDialogSecondaryTextColor(palette.isDark)
                        )
                    }
                }

                if (!message.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glassDialogSecondaryTextColor(palette.isDark)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { option ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val rowTint = when {
                            option.isDestructive -> ErrorCoral
                            option.accentTint != null -> option.accentTint
                            else -> palette.accent
                        }
                        val rowBg = when {
                            option.isDestructive -> Brush.verticalGradient(
                                listOf(
                                    ErrorCoral.copy(alpha = if (palette.isDark) 0.22f else 0.16f),
                                    ErrorCoral.copy(alpha = if (palette.isDark) 0.10f else 0.08f)
                                )
                            )
                            palette.isDark -> Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.18f),
                                    Color.White.copy(alpha = 0.10f)
                                )
                            )
                            else -> Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.80f),
                                    Color.White.copy(alpha = 0.64f)
                                )
                            )
                        }
                        val rowBorderBrush = when {
                            option.isDestructive -> Brush.verticalGradient(
                                listOf(ErrorCoral.copy(alpha = 0.62f), ErrorCoral.copy(alpha = 0.26f))
                            )
                            else -> Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (palette.isDark) 0.40f else 0.94f),
                                    rowTint.copy(alpha = if (palette.isDark) 0.24f else 0.22f)
                                )
                            )
                        }
                        val optionShape = RoundedCornerShape(18.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .accentGlowHalo(
                                    glowColor = rowTint.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                                    cornerRadius = 18.dp,
                                    spread = 3.dp
                                )
                                .springPressScale(interactionSource, pressedScale = 0.965f)
                                .defaultMinSize(minHeight = 50.dp)
                                .clip(optionShape)
                                .background(rowBg)
                                .border(0.95.dp, rowBorderBrush, optionShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = androidx.compose.material3.ripple()
                                ) {
                                    performTapVibration(context, haptics)
                                    onDismiss()
                                    option.onClick()
                                }
                                .let { m -> if (option.testTag != null) m.testTag(option.testTag) else m }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(rowTint.copy(alpha = if (palette.isDark) 0.16f else 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = option.label,
                                        tint = rowTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (option.isDestructive) ErrorCoral else palette.textPrimary
                                    )
                                    if (!option.subtitle.isNullOrBlank()) {
                                        Text(
                                            text = option.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glassDialogSecondaryTextColor(palette.isDark),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MultiSelectGlassBar(
    selectedCount: Int,
    allSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    onClose: () -> Unit,
    onDeleteSelected: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    secondaryActionIcon: ImageVector? = null,
    onSecondaryAction: (() -> Unit)? = null,
    tertiaryActionLabel: String? = null,
    tertiaryActionIcon: ImageVector? = null,
    onTertiaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(24.dp)
    val pillShape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .abirGlass(
                shape = shape,
                strength = AbirGlassStrength.Strong,
                elevated = true,
                isDark = palette.isDark
            )
            .clip(shape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("multi_select_bar")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    performTapVibration(context, haptics)
                    onClose()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("multi_select_close")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .abirGlass(
                            shape = CircleShape,
                            strength = AbirGlassStrength.Normal,
                            isDark = palette.isDark
                        )
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AbirIcons.Close,
                        contentDescription = "Exit multi-select",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$selectedCount selected",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Text(
                    text = "Tap items to toggle selection",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
            AbirGlassSurface(
                onClick = {
                    performTapVibration(context, haptics)
                    onToggleSelectAll()
                },
                shape = pillShape,
                strength = AbirGlassStrength.Normal,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("multi_select_toggle_all")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = AbirIcons.SelectAll,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (allSelected) "Clear" else "All",
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (selectedCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    AbirGlassSurface(
                        onClick = {
                            performTapVibration(context, haptics)
                            onSecondaryAction()
                        },
                        shape = pillShape,
                        strength = AbirGlassStrength.Normal,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("multi_select_secondary_action")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            if (secondaryActionIcon != null) {
                                Icon(
                                    imageVector = secondaryActionIcon,
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = secondaryActionLabel,
                                color = palette.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (tertiaryActionLabel != null && onTertiaryAction != null) {
                    AbirGlassSurface(
                        onClick = {
                            performTapVibration(context, haptics)
                            onTertiaryAction()
                        },
                        shape = pillShape,
                        strength = AbirGlassStrength.Normal,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("multi_select_tertiary_action")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            if (tertiaryActionIcon != null) {
                                Icon(
                                    imageVector = tertiaryActionIcon,
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = tertiaryActionLabel,
                                color = palette.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (onDeleteSelected != null) {
                    AbirGlassSurface(
                        onClick = {
                            performMenuVibration(context, haptics)
                            onDeleteSelected()
                        },
                        shape = pillShape,
                        strength = AbirGlassStrength.Normal,
                        accentTint = ErrorCoral,
                        accentFillAlpha = 0.72f,
                        borderTint = ErrorCoral,
                        borderBrighter = true,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("multi_select_delete")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = AbirIcons.DeleteOutline,
                                contentDescription = "Delete selected",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Delete ($selectedCount)",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteGlassDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(title) {
        performMenuVibration(context, haptics)
    }

    LiquidGlassDialogFrame(
        title = title,
        headerIcon = AbirIcons.DeleteOutline,
        onDismiss = onDismiss,
        bottomButtons = {
            GlassDialogPillButton(
                text = "Cancel",
                onClick = {
                    performTapVibration(context, haptics)
                    onDismiss()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("confirm_delete_cancel")
            )
            GlassDialogPillButton(
                text = confirmLabel,
                destructive = true,
                onClick = {
                    performMenuVibration(context, haptics)
                    onConfirm()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("confirm_delete_proceed")
            )
        }
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = glassDialogSecondaryTextColor(palette.isDark)
        )
    }
}

/**
 * Shared frosted glass dialog frame reusing the exact open animation, blur, dim,
 * rounded panel styling, header row, and theme awareness of [LiquidGlassActionDialog].
 */
@Composable
fun LiquidGlassDialogFrame(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    headerIcon: ImageVector? = null,
    headerBadgeBrush: Brush? = null,
    headerTrailing: (@Composable () -> Unit)? = null,
    dismissOnBackdropClick: Boolean = true,
    showCloseButton: Boolean = true,
    forceDarkGlass: Boolean = false,
    scrollable: Boolean = true,
    maxHeightFraction: Float? = null,
    scrollState: ScrollState = rememberScrollState(),
    bottomButtons: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotionEnabled()
    val isDarkGlass = forceDarkGlass || palette.isDark
    val accentLum = 0.299f * palette.accent.red + 0.587f * palette.accent.green + 0.114f * palette.accent.blue
    val effectiveAccent = if (isDarkGlass && accentLum < 0.35f) Color.White else palette.accent
    val titleColor = if (isDarkGlass) Color.White else palette.textPrimary
    val subtitleColor = glassDialogSecondaryTextColor(isDarkGlass)

    TrackGlassOverlayBackdrop()

    val scaleAnim = remember { Animatable(if (reduceMotion) 1f else 0.88f) }
    val alphaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val shiftYAnim = remember { Animatable(if (reduceMotion) 0f else 28f) }

    LaunchedEffect(title, reduceMotion) {
        if (reduceMotion) {
            alphaAnim.snapTo(1f)
            scaleAnim.snapTo(1f)
            shiftYAnim.snapTo(0f)
        } else {
            launch {
                alphaAnim.animateTo(1f, tween(170, easing = FastOutSlowInEasing))
            }
            launch {
                scaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.74f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                shiftYAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.80f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableNativeDialogBlur(blurRadiusDp = 18.dp)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(glassDialogScrimColor(isDarkGlass, alphaAnim.value))
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { if (dismissOnBackdropClick) onDismiss() }
                )
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            val resolvedMaxHeight = maxHeight * (maxHeightFraction ?: 0.88f)
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 420.dp)
                    .heightIn(max = resolvedMaxHeight)
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        alpha = alphaAnim.value
                        translationY = shiftYAnim.value
                    }
                    .glassmorphismPanel(
                        cornerRadius = 30.dp,
                        isDark = isDarkGlass,
                        accentColor = effectiveAccent,
                        elevation = if (isDarkGlass) 20.dp else 14.dp
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (headerIcon != null) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .let { base ->
                                    if (headerBadgeBrush != null) {
                                        base.background(headerBadgeBrush)
                                    } else {
                                        base
                                            .background(
                                                if (isDarkGlass) Color.White.copy(alpha = 0.10f) else palette.accentGlow
                                            )
                                            .border(
                                                0.9.dp,
                                                Color.White.copy(alpha = if (isDarkGlass) 0.18f else 0.4f),
                                                RoundedCornerShape(14.dp)
                                            )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = headerIcon,
                                contentDescription = null,
                                tint = if (headerBadgeBrush != null || isDarkGlass) Color.White else palette.accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (headerTrailing != null) {
                        headerTrailing()
                    }
                    if (showCloseButton) {
                        IconButton(
                            onClick = {
                                performTapVibration(context, haptics)
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("glass_dialog_close")
                        ) {
                            Icon(
                                imageVector = AbirIcons.Close,
                                contentDescription = "Close",
                                tint = subtitleColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .let { base -> if (scrollable) base.verticalScroll(scrollState) else base },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content
                )

                if (bottomButtons != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        content = bottomButtons
                    )
                }
            }
        }
    }
}

/**
 * Rounded glass pill action button for [LiquidGlassDialogFrame] bottom rows.
 */
@Composable
fun GlassDialogPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true,
    forceDarkGlass: Boolean = false,
    icon: ImageVector? = null
) {
    val palette = LocalAbirPalette.current
    val isDarkGlass = forceDarkGlass || palette.isDark
    val shape = RoundedCornerShape(18.dp)
    val accentLum = 0.299f * palette.accent.red + 0.587f * palette.accent.green + 0.114f * palette.accent.blue
    val primaryBg = if (isDarkGlass && accentLum < 0.35f) Color.White else palette.accent
    val primaryFg = if (isDarkGlass && accentLum < 0.35f) Color.Black else palette.onAccent

    when {
        destructive -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ErrorCoral,
                    contentColor = Color.White
                ),
                modifier = modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                if (icon != null) {
                    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(text = text, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        primary -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryBg,
                    contentColor = primaryFg
                ),
                modifier = modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                if (icon != null) {
                    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(text = text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        else -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                border = BorderStroke(
                    1.dp,
                    if (isDarkGlass) Color.White.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.90f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isDarkGlass) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.72f),
                    contentColor = if (isDarkGlass) Color.White else palette.textPrimary
                ),
                modifier = modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                if (icon != null) {
                    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(text = text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Rounded pill content row matching [LiquidGlassActionDialog] option pills.
 */
@Composable
fun GlassDialogOptionRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    forceDarkGlass: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val palette = LocalAbirPalette.current
    val isDarkGlass = forceDarkGlass || palette.isDark
    val accentLum = 0.299f * palette.accent.red + 0.587f * palette.accent.green + 0.114f * palette.accent.blue
    val effectiveAccent = if (isDarkGlass && accentLum < 0.35f) Color.White else palette.accent
    val shape = RoundedCornerShape(18.dp)
    val interaction = remember { MutableInteractionSource() }

    val rowBg = when {
        selected && isDarkGlass -> Brush.verticalGradient(
            listOf(effectiveAccent.copy(alpha = 0.30f), effectiveAccent.copy(alpha = 0.14f))
        )
        selected -> Brush.verticalGradient(
            listOf(palette.accent.copy(alpha = 0.20f), palette.accent.copy(alpha = 0.10f))
        )
        isDarkGlass -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.10f))
        )
        else -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.80f), Color.White.copy(alpha = 0.64f))
        )
    }
    val rowBorder = Brush.verticalGradient(
        listOf(
            if (selected) effectiveAccent.copy(alpha = 0.85f)
            else Color.White.copy(alpha = if (isDarkGlass) 0.40f else 0.94f),
            if (selected) effectiveAccent.copy(alpha = 0.45f)
            else effectiveAccent.copy(alpha = if (isDarkGlass) 0.22f else 0.20f)
        )
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .springPressScale(interaction, pressedScale = 0.97f)
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(rowBg)
            .border(0.95.dp, rowBorder, shape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Shared readable secondary text color for glass popups and dropdowns:
 * - Light theme: slate gray [Color(0xFF424754)] for >= 4.5:1 contrast on light glass panels.
 * - Dark theme: white at 0.78 alpha.
 */
fun glassDialogSecondaryTextColor(isDark: Boolean): Color {
    return if (isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF424754)
}

/**
 * Translucent scrim behind frosted glass popups so the blurred app stays luminous.
 */
fun glassDialogScrimColor(isDark: Boolean, alphaMultiplier: Float = 1f): Color {
    return Color.Black.copy(alpha = (if (isDark) 0.28f else 0.14f) * alphaMultiplier)
}

/**
 * True Glassmorphism container modifier shared across all dialogs and popups:
 * light & even translucent white gradient (light: 0.82 -> 0.66; dark: 0.22 -> 0.14),
 * crisp glass rim border, soft top sheen line, and light outer shadow.
 */
fun Modifier.glassmorphismPanel(
    cornerRadius: Dp = 30.dp,
    isDark: Boolean,
    accentColor: Color,
    elevation: Dp = if (isDark) 20.dp else 14.dp
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val baseGlassBrush = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.14f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.82f),
                Color.White.copy(alpha = 0.66f)
            )
        }
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.60f else 0.96f),
            accentColor.copy(alpha = if (isDark) 0.34f else 0.22f),
            Color.White.copy(alpha = if (isDark) 0.20f else 0.64f)
        )
    )
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (isDark) 0.28f else 0.12f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.24f else 0.10f)
        )
        .clip(shape)
        .background(baseGlassBrush)
        .liquidGlassTopSheen(
            cornerRadius = cornerRadius,
            alpha = if (isDark) 0.50f else 0.96f,
            strokeWidth = 1.dp
        )
        .border(1.1.dp, borderBrush, shape)
}

/**
 * Applies the same frosted translucent Glassmorphism style to DropdownMenu popovers
 * without altering their native open/close animation.
 */
fun Modifier.glassDropdownMenuStyle(
    isDark: Boolean,
    accentColor: Color,
    cornerRadius: Dp = 20.dp
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.14f))
        } else {
            listOf(Color.White.copy(alpha = 0.82f), Color.White.copy(alpha = 0.66f))
        }
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.58f else 0.96f),
            accentColor.copy(alpha = if (isDark) 0.34f else 0.22f),
            Color.White.copy(alpha = if (isDark) 0.18f else 0.62f)
        )
    )
    return this
        .clip(shape)
        .background(bgBrush)
        .liquidGlassTopSheen(
            cornerRadius = cornerRadius,
            alpha = if (isDark) 0.48f else 0.95f,
            strokeWidth = 1.dp
        )
        .border(1.1.dp, borderBrush, shape)
}

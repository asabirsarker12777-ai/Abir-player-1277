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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
        EnableNativeDialogBlur(blurRadiusDp = 16.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (palette.isDark) 0.40f else 0.24f) * alphaAnim.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            val containerShape = RoundedCornerShape(30.dp)
            val glassGradient = Brush.verticalGradient(
                colors = if (palette.isDark) {
                    listOf(
                        Color(0xC2202430),
                        Color(0xB811131A),
                        Color(0xCC0A0B10)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.92f),
                        palette.glassSurfaceElevated.copy(alpha = 0.84f),
                        palette.glassSurface.copy(alpha = 0.78f)
                    )
                }
            )
            val borderGradient = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (palette.isDark) 0.48f else 0.96f),
                    palette.accent.copy(alpha = if (palette.isDark) 0.34f else 0.28f),
                    Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.50f)
                )
            )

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
                    .shadow(
                        elevation = if (palette.isDark) 24.dp else 18.dp,
                        shape = containerShape,
                        ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.20f),
                        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.16f)
                    )
                    .clip(containerShape)
                    .background(glassGradient)
                    .liquidGlassTopSheen(cornerRadius = 30.dp, alpha = if (palette.isDark) 0.36f else 0.95f, strokeWidth = 1.dp)
                    .border(1.1.dp, borderGradient, containerShape)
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
                                color = palette.textSecondary,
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
                            tint = palette.textSecondary
                        )
                    }
                }

                if (!message.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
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
                                    ErrorCoral.copy(alpha = if (palette.isDark) 0.18f else 0.12f),
                                    ErrorCoral.copy(alpha = if (palette.isDark) 0.10f else 0.06f)
                                )
                            )
                            palette.isDark -> Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.10f),
                                    Color.White.copy(alpha = 0.055f)
                                )
                            )
                            else -> Brush.verticalGradient(
                                listOf(
                                    palette.glassSurfaceElevated,
                                    palette.glassSurface
                                )
                            )
                        }
                        val rowBorderBrush = when {
                            option.isDestructive -> Brush.verticalGradient(
                                listOf(ErrorCoral.copy(alpha = 0.55f), ErrorCoral.copy(alpha = 0.22f))
                            )
                            else -> Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (palette.isDark) 0.32f else 0.95f),
                                    rowTint.copy(alpha = if (palette.isDark) 0.24f else 0.20f)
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
                                            color = palette.textSecondary,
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
    val bgBrush = Brush.horizontalGradient(
        colors = if (palette.isDark) {
            listOf(Color(0xE01E1E26), Color(0xE014141A))
        } else {
            listOf(
                palette.accentContainer.copy(alpha = 0.42f),
                palette.glassSurfaceElevated.copy(alpha = 0.94f),
                palette.glassSurface.copy(alpha = 0.92f)
            )
        }
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, palette.glassHighlight, shape)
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
                Icon(
                    imageVector = AbirIcons.Close,
                    contentDescription = "Exit multi-select",
                    tint = palette.textPrimary
                )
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
            OutlinedButton(
                onClick = {
                    performTapVibration(context, haptics)
                    onToggleSelectAll()
                },
                border = BorderStroke(1.dp, palette.glassHighlight),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("multi_select_toggle_all")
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
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (selectedCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    OutlinedButton(
                        onClick = {
                            performTapVibration(context, haptics)
                            onSecondaryAction()
                        },
                        border = BorderStroke(1.dp, palette.glassBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("multi_select_secondary_action")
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
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (tertiaryActionLabel != null && onTertiaryAction != null) {
                    OutlinedButton(
                        onClick = {
                            performTapVibration(context, haptics)
                            onTertiaryAction()
                        },
                        border = BorderStroke(1.dp, palette.glassBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("multi_select_tertiary_action")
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
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onDeleteSelected != null) {
                    Button(
                        onClick = {
                            performMenuVibration(context, haptics)
                            onDeleteSelected()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ErrorCoral,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("multi_select_delete")
                    ) {
                        Icon(
                            imageVector = AbirIcons.DeleteOutline,
                            contentDescription = "Delete selected",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete ($selectedCount)", fontWeight = FontWeight.ExtraBold, maxLines = 1)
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
    val reduceMotion = rememberReduceMotionEnabled()

    TrackGlassOverlayBackdrop()

    val scaleAnim = remember { Animatable(if (reduceMotion) 1f else 0.90f) }
    val alphaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(title, reduceMotion) {
        performMenuVibration(context, haptics)
        if (reduceMotion) {
            alphaAnim.snapTo(1f)
            scaleAnim.snapTo(1f)
        } else {
            launch { alphaAnim.animateTo(1f, tween(160, easing = FastOutSlowInEasing)) }
            launch {
                scaleAnim.animateTo(
                    1f,
                    spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium)
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableNativeDialogBlur(blurRadiusDp = 14.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (palette.isDark) 0.40f else 0.24f) * alphaAnim.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            val shape = RoundedCornerShape(28.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        alpha = alphaAnim.value
                    }
                    .shadow(
                        elevation = if (palette.isDark) 22.dp else 16.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.18f),
                        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.14f)
                    )
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            if (palette.isDark) {
                                listOf(Color(0xD2252530), Color(0xC614141B))
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.94f),
                                    palette.glassSurface.copy(alpha = 0.88f)
                                )
                            }
                        )
                    )
                    .liquidGlassTopSheen(cornerRadius = 28.dp, alpha = if (palette.isDark) 0.32f else 0.95f, strokeWidth = 1.dp)
                    .border(
                        1.1.dp,
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.42f else 0.95f),
                                ErrorCoral.copy(alpha = 0.54f),
                                ErrorCoral.copy(alpha = 0.24f)
                            )
                        ),
                        shape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ErrorCoral.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AbirIcons.DeleteOutline,
                            contentDescription = null,
                            tint = ErrorCoral
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            performTapVibration(context, haptics)
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, palette.glassBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("confirm_delete_cancel")
                    ) {
                        Text("Cancel", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            performMenuVibration(context, haptics)
                            onConfirm()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ErrorCoral,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("confirm_delete_proceed")
                    ) {
                        Text(confirmLabel, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

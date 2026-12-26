package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette

data class TopGlassPopupState(
    val message: String,
    val isLoading: Boolean = false,
    val isError: Boolean = false
)

/**
 * Dynamic-Island style top floating Liquid Glass capsule pop-up matching the reference video.
 * Smoothly slides down from under the status bar during refresh, update checks, and info events.
 */
@Composable
fun LiquidGlassTopPopup(
    popupState: TopGlassPopupState?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotionEnabled()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp, start = 18.dp, end = 18.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = popupState != null,
            enter = if (reduceMotion) fadeIn(tween(0)) else slideInVertically(
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetY = { -it - 64 }
            ) + fadeIn(tween(180)) + scaleIn(
                initialScale = 0.88f,
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = Spring.StiffnessMedium
                )
            ),
            exit = if (reduceMotion) fadeOut(tween(0)) else slideOutVertically(
                animationSpec = spring(
                    dampingRatio = 0.90f,
                    stiffness = Spring.StiffnessMedium
                ),
                targetOffsetY = { -it - 64 }
            ) + fadeOut(tween(160)) + scaleOut(targetScale = 0.92f)
        ) {
            val state = popupState ?: return@AnimatedVisibility
            val shape = RoundedCornerShape(50)
            val pillBrush = if (palette.isDark) {
                Brush.verticalGradient(
                    listOf(
                        Color(0xDE242834),
                        Color(0xE8101219)
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        Color(0xF5FFFFFF),
                        Color(0xE6EEF0F8)
                    )
                )
            }
            val borderBrush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (palette.isDark) 0.42f else 0.98f),
                    if (state.isError) ErrorCoral.copy(alpha = 0.55f)
                    else palette.accent.copy(alpha = if (palette.isDark) 0.34f else 0.24f)
                )
            )
            val glowColor = if (state.isError) {
                ErrorCoral.copy(alpha = 0.28f)
            } else {
                palette.accentGlow.copy(alpha = palette.accentGlow.alpha * 0.85f)
            }

            Row(
                modifier = Modifier
                    .widthIn(min = 180.dp, max = 360.dp)
                    .shadow(
                        elevation = if (palette.isDark) 16.dp else 12.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.48f else 0.16f),
                        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.42f else 0.14f)
                    )
                    .accentGlowHalo(
                        glowColor = glowColor,
                        cornerRadius = 28.dp,
                        spread = 4.dp
                    )
                    .clip(shape)
                    .background(pillBrush)
                    .liquidGlassTopSheen(cornerRadius = 28.dp, alpha = if (palette.isDark) 0.38f else 0.95f, strokeWidth = 0.95.dp)
                    .border(1.dp, borderBrush, shape)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount < -10f && !state.isLoading) {
                                performTapVibration(context, haptics, durationMs = 20L)
                                onDismiss()
                            }
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = !state.isLoading
                    ) {
                        performTapVibration(context, haptics, durationMs = 20L)
                        onDismiss()
                    }
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .testTag("liquid_glass_top_popup"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                AnimatedContent(
                    targetState = state,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.94f))
                            .togetherWith(fadeOut(tween(120)))
                    },
                    label = "topPopupContent"
                ) { active ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (active.isLoading) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        } else if (active.isError) {
                            Icon(
                                imageVector = AbirIcons.ErrorOutline,
                                contentDescription = null,
                                tint = ErrorCoral,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = active.message,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

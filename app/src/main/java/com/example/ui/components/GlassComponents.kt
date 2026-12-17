package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.model.AudioPlaybackState
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.LocalAbirPalette
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

fun Modifier.accentGlowHalo(
    glowColor: Color,
    enabled: Boolean = true,
    cornerRadius: Dp = 22.dp,
    spread: Dp = 6.dp
): Modifier = if (!enabled) {
    this
} else {
    this.drawWithCache {
        val pad = spread.toPx()
        val radius = (size.maxDimension * 0.62f + pad).coerceAtLeast(1f)
        val glowBrush = Brush.radialGradient(
            colors = listOf(glowColor, glowColor.copy(alpha = glowColor.alpha * 0.35f), Color.Transparent),
            center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.5f),
            radius = radius
        )
        val topLeft = androidx.compose.ui.geometry.Offset(-pad * 0.45f, -pad * 0.45f)
        val rectSize = androidx.compose.ui.geometry.Size(size.width + pad * 0.9f, size.height + pad * 0.9f)
        val rectCorner = CornerRadius(cornerRadius.toPx() + pad, cornerRadius.toPx() + pad)
        onDrawBehind {
            drawRoundRect(
                brush = glowBrush,
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = rectCorner
            )
        }
    }
}

@Stable
class GlassOverlayTracker {
    var activeOverlayCount by mutableIntStateOf(0)
        private set

    fun acquire() {
        activeOverlayCount += 1
    }

    fun release() {
        activeOverlayCount = (activeOverlayCount - 1).coerceAtLeast(0)
    }
}

val LocalGlassOverlayTracker = staticCompositionLocalOf<GlassOverlayTracker?> { null }

@Composable
fun TrackGlassOverlayBackdrop() {
    val tracker = LocalGlassOverlayTracker.current
    DisposableEffect(tracker) {
        tracker?.acquire()
        onDispose { tracker?.release() }
    }
}

fun Modifier.springPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "springPressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

fun Modifier.tvFocusOutline(
    cornerRadius: Dp = 18.dp,
    borderWidth: Dp = 2.dp
): Modifier = composed {
    val palette = LocalAbirPalette.current
    var focused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { focused = it.isFocused }
        .then(
            if (focused) {
                Modifier.border(borderWidth, palette.secondaryAccent, RoundedCornerShape(cornerRadius))
            } else {
                Modifier
            }
        )
}

enum class MainTab(
    val label: String,
    val icon: ImageVector,
    val testTag: String
) {
    HOME("Home", AbirIcons.Home, "nav_home"),
    MUSIC("Music", AbirIcons.MusicNote, "nav_music"),
    VIDEOS("Videos", AbirIcons.VideoLibrary, "nav_videos"),
    NETWORK("Network", AbirIcons.Language, "nav_network")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    highlighted: Boolean = false,
    gradientColors: List<Color>? = null,
    borderAccentColor: Color? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val resolvedAccent = borderAccentColor ?: palette.accent
    val interactionSource = remember { MutableInteractionSource() }

    val borderBrush = remember(palette, borderAccentColor, highlighted, resolvedAccent) {
        Brush.verticalGradient(
            colors = when {
                borderAccentColor != null -> listOf(
                    resolvedAccent.copy(alpha = 0.56f),
                    palette.divider,
                    resolvedAccent.copy(alpha = 0.24f)
                )
                highlighted -> listOf(
                    palette.accent.copy(alpha = 0.68f),
                    palette.divider,
                    palette.glassBorderAccent
                )
                else -> listOf(
                    palette.glassHighlight,
                    palette.divider
                )
            }
        )
    }
    val bgBrush = remember(palette, gradientColors, highlighted) {
        Brush.linearGradient(
            colors = when {
                !gradientColors.isNullOrEmpty() -> gradientColors
                highlighted -> listOf(
                    palette.accentContainer.copy(alpha = (palette.accentContainer.alpha + 0.06f).coerceAtMost(0.36f)),
                    palette.glassSurfaceElevated,
                    palette.glassSurface
                )
                else -> listOf(
                    palette.glassSurfaceElevated,
                    palette.glassSurface
                )
            }
        )
    }

    val glowActive = highlighted || borderAccentColor != null
    val cardModifier = modifier
        .accentGlowHalo(
            glowColor = resolvedAccent.copy(alpha = if (palette.isDark) 0.14f else 0.09f),
            enabled = glowActive,
            cornerRadius = cornerRadius,
            spread = 4.dp
        )
        .tvFocusOutline(cornerRadius = cornerRadius)
        .clip(shape)
        .background(bgBrush)
        .border(1.dp, borderBrush, shape)
        .let { base ->
            when {
                onLongClick != null -> base.combinedClickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = { onClick?.invoke() },
                    onLongClick = {
                        performMenuVibration(context, haptics)
                        onLongClick()
                    }
                )
                onClick != null -> base.clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick
                )
                else -> base
            }
        }

    Column(modifier = cardModifier, content = content)
}

@Composable
fun BentoGradientTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = remember { RoundedCornerShape(22.dp) }
    val bgBrush = remember(gradientColors) { Brush.linearGradient(gradientColors) }
    val borderBrush = remember {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.06f))
        )
    }
    val sheenBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.11f)
            )
        )
    }

    Box(
        modifier = modifier
            .height(114.dp)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 0.95.dp,
                brush = borderBrush,
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                onClick = {
                    performTapVibration(context, haptics)
                    onClick()
                }
            )
    ) {
        // Signature Lyrically split-panel frosted glass sheen on right half
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.47f)
                .align(Alignment.CenterEnd)
                .background(sheenBrush)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.align(Alignment.TopStart)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(34.dp)
            )
        }
    }
}

@Composable
fun FrostedCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    containerColor: Color? = null
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val resolvedBg = containerColor ?: if (palette.isDark) Color(0x8809090D) else Color(0xE0FFFFFF)

    Box(
        modifier = modifier
            .size(48.dp)
            .springPressScale(interactionSource, pressedScale = 0.88f)
            .clip(CircleShape)
            .background(resolvedBg)
            .border(
                width = 0.95.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (palette.isDark) 0.36f else 0.95f),
                        if (palette.isDark) Color.White.copy(alpha = 0.10f) else palette.glassBorder
                    )
                ),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    performTapVibration(context, haptics)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: palette.textPrimary,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
fun LiquidGlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val resolvedAccent = accentColor ?: palette.accent
    val interactionSource = remember { MutableInteractionSource() }
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquidToggleProgress"
    )
    val motionStretch = 1f + (1f - abs(progress * 2f - 1f)) * 0.24f
    val trackShape = RoundedCornerShape(17.dp)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 58.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch
            ) {
                performTapVibration(context, haptics)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(58.dp)
                .height(32.dp)
                .accentGlowHalo(
                    glowColor = resolvedAccent.copy(alpha = if (palette.isDark) 0.34f else 0.22f),
                    enabled = checked,
                    cornerRadius = 17.dp,
                    spread = 5.dp
                )
                .clip(trackShape)
                .background(
                    if (checked) {
                        Brush.horizontalGradient(
                            listOf(
                                resolvedAccent.copy(alpha = if (palette.isDark) 0.36f else 0.24f),
                                resolvedAccent.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                palette.glassSurfaceElevated,
                                palette.glassSurface
                            )
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        if (checked) {
                            listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.56f else 0.90f),
                                resolvedAccent.copy(alpha = if (palette.isDark) 0.68f else 0.55f)
                            )
                        } else {
                            listOf(
                                palette.glassHighlight.copy(alpha = if (palette.isDark) 0.6f else 0.95f),
                                palette.glassBorder
                            )
                        }
                    ),
                    shape = trackShape
                )
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val thumbShape = RoundedCornerShape(13.dp)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((progress * 26.dp.toPx()).roundToInt(), 0)
                    }
                    .size(width = 24.dp, height = 24.dp)
                    .graphicsLayer {
                        scaleX = motionStretch
                    }
                    .accentGlowHalo(
                        glowColor = resolvedAccent.copy(alpha = if (palette.isDark) 0.42f else 0.26f),
                        enabled = checked,
                        cornerRadius = 13.dp,
                        spread = 3.dp
                    )
                    .clip(thumbShape)
                    .background(
                        if (checked) {
                            Brush.verticalGradient(
                                listOf(
                                    resolvedAccent,
                                    resolvedAccent.copy(alpha = 0.88f)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    if (palette.isDark) Color(0xD6FFFFFF) else Color(0xFFFFFFFF),
                                    if (palette.isDark) Color(0x99CFCFD9) else Color(0xFFE6EAF2)
                                )
                            )
                        }
                    )
                    .border(
                        width = 0.8.dp,
                        color = if (checked) {
                            Color.White.copy(alpha = if (palette.isDark) 0.65f else 0.45f)
                        } else {
                            palette.glassBorder
                        },
                        shape = thumbShape
                    )
            )
        }
    }
}

@Composable
fun <T> LiquidGlassSegmentedBar(
    options: List<T>,
    selectedOption: T,
    labelFor: (T) -> String,
    onSelectOption: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagFor: ((T) -> String)? = null
) {
    if (options.isEmpty()) return
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "segmentedBarSlide"
    )
    val motionDelta = abs(selectedIndex - animatedIndex).coerceIn(0f, 1f)
    val barShape = RoundedCornerShape(22.dp)
    val pillShape = RoundedCornerShape(17.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(barShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.glassSurface,
                        palette.glassSurfaceElevated.copy(alpha = 0.78f)
                    )
                )
            )
            .border(
                width = 0.95.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        palette.glassHighlight.copy(alpha = if (palette.isDark) 0.65f else 0.95f),
                        palette.glassBorder
                    )
                ),
                shape = barShape
            )
            .padding(4.dp)
    ) {
        val slotWidth = maxWidth / options.size

        // Soft white glowing halo behind active pill
        Box(
            modifier = Modifier
                .offset { IntOffset((animatedIndex * slotWidth.toPx()).roundToInt(), 0) }
                .width(slotWidth)
                .height(42.dp)
                .graphicsLayer {
                    scaleX = 1.08f + motionDelta * 0.16f
                    scaleY = 1.08f
                }
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.24f else 0.35f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Morphing frosted white-glow pill
        Box(
            modifier = Modifier
                .offset { IntOffset((animatedIndex * slotWidth.toPx()).roundToInt(), 0) }
                .width(slotWidth)
                .height(42.dp)
                .graphicsLayer {
                    scaleX = 1f + motionDelta * 0.14f
                    scaleY = 1f - motionDelta * 0.05f
                }
                .clip(pillShape)
                .background(
                    Brush.verticalGradient(
                        if (palette.isDark) {
                            listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.White.copy(alpha = 0.11f)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.96f),
                                Color.White.copy(alpha = 0.82f)
                            )
                        }
                    )
                )
                .border(
                    width = 0.95.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.65f else 1f),
                            Color.White.copy(alpha = if (palette.isDark) 0.28f else 0.72f)
                        )
                    ),
                    shape = pillShape
                )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                val interaction = remember { MutableInteractionSource() }
                val labelTint = if (palette.isDark) Color.White else palette.textPrimary
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .defaultMinSize(minHeight = 48.dp)
                        .springPressScale(interaction, pressedScale = 0.95f)
                        .clip(pillShape)
                        .clickable(
                            interactionSource = interaction,
                            indication = androidx.compose.material3.ripple(),
                            onClick = {
                                performTapVibration(context, haptics)
                                onSelectOption(option)
                            }
                        )
                        .let { m ->
                            val tag = testTagFor?.invoke(option)
                            if (tag != null) m.testTag(tag) else m
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelFor(option),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = labelTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LiquidGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = remember { RoundedCornerShape(18.dp) }
    val borderBrush = remember(palette, selected) {
        Brush.verticalGradient(
            colors = if (selected) {
                listOf(
                    Color.White.copy(alpha = if (palette.isDark) 0.56f else 0.95f),
                    palette.accent.copy(alpha = if (palette.isDark) 0.65f else 0.45f)
                )
            } else {
                listOf(
                    palette.glassHighlight.copy(alpha = if (palette.isDark) 0.65f else 0.95f),
                    palette.glassBorder
                )
            }
        )
    }
    val bgBrush = remember(palette, selected) {
        if (selected) {
            Brush.verticalGradient(
                listOf(
                    palette.accentContainer.copy(alpha = (palette.accentContainer.alpha + 0.08f).coerceAtMost(0.34f)),
                    palette.glassSurfaceElevated
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    palette.glassSurfaceElevated,
                    palette.glassSurface
                )
            )
        }
    }
    Box(
        modifier = modifier
            .accentGlowHalo(
                glowColor = palette.accentGlow,
                enabled = selected,
                cornerRadius = 18.dp,
                spread = 4.dp
            )
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .background(bgBrush)
            .border(0.95.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    performTapVibration(context, haptics)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                color = if (selected) palette.accent else palette.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ArtworkThumbnail(
    artworkUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    decodeSizeDp: Dp = 64.dp
) {
    val palette = LocalAbirPalette.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val bgColor = if (palette.isDark) Color(0xFF0B0B0F) else palette.background

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(0.8.dp, palette.glassBorder, shape),
        contentAlignment = Alignment.Center
    ) {
        val fallbackPainter = painterResource(id = R.drawable.ic_abir_app_logo)
        if (artworkUri.isNullOrBlank()) {
            Image(
                painter = fallbackPainter,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val context = LocalContext.current
            val density = LocalDensity.current
            val sizePx = remember(decodeSizeDp, density) {
                val targetPx = with(density) { decodeSizeDp.roundToPx() }.coerceIn(96, 512)
                Size(targetPx, targetPx)
            }
            val request = remember(artworkUri, sizePx) {
                ImageRequest.Builder(context)
                    .data(artworkUri)
                    .size(sizePx)
                    .allowRgb565(true)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                placeholder = fallbackPainter,
                error = fallbackPainter,
                fallback = fallbackPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassBottomNavBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onLongPressHome: () -> Unit = {},
    pageOffsetFloat: Float = selectedTab.ordinal.toFloat(),
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val tabCount = MainTab.entries.size

    val coroutineScope = rememberCoroutineScope()
    val currentSelectedTab by rememberUpdatedState(selectedTab)
    val currentOnSelectTab by rememberUpdatedState(onSelectTab)
    val pillAnim = remember { Animatable(selectedTab.ordinal.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var dragHoveredIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(selectedTab, isDragging) {
        if (!isDragging) {
            val target = selectedTab.ordinal.toFloat()
            if (abs(pillAnim.value - target) > 0.005f) {
                pillAnim.animateTo(
                    targetValue = target,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            } else {
                pillAnim.snapTo(target)
            }
        }
    }

    val outerScrimBrush = remember(palette.isDark, palette.background) {
        Brush.verticalGradient(
            listOf(
                Color.Transparent,
                palette.background.copy(alpha = if (palette.isDark) 0.72f else 0.28f)
            )
        )
    }
    val barShape = remember { RoundedCornerShape(30.dp) }
    val capsuleBg = remember(palette.isDark, palette.secondaryBackground, palette.glassSurfaceElevated) {
        if (palette.isDark) {
            Brush.verticalGradient(
                listOf(
                    palette.glassSurfaceElevated.copy(alpha = 0.94f),
                    palette.secondaryBackground.copy(alpha = 0.97f)
                )
            )
        } else {
            Brush.verticalGradient(listOf(Color(0xEBFFFFFF), Color(0xE0EDF1F8)))
        }
    }
    val capsuleBorderBrush = remember(palette.isDark, palette.divider, palette.glassHighlight) {
        Brush.verticalGradient(
            listOf(
                palette.glassHighlight,
                palette.divider
            )
        )
    }
    val pillShape = remember { RoundedCornerShape(24.dp) }
    val pillBgBrush = remember(palette.isDark, palette.accent) {
        if (palette.isDark) {
            Brush.verticalGradient(
                listOf(
                    palette.accent.copy(alpha = 0.28f),
                    palette.accent.copy(alpha = 0.14f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    palette.accent.copy(alpha = 0.18f),
                    palette.accent.copy(alpha = 0.09f)
                )
            )
        }
    }
    val pillBorderBrush = remember(palette.isDark, palette.accent) {
        Brush.verticalGradient(
            listOf(
                palette.accent.copy(alpha = if (palette.isDark) 0.58f else 0.45f),
                palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.18f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(outerScrimBrush)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(barShape)
                .background(capsuleBg)
                .border(
                    width = 1.dp,
                    brush = capsuleBorderBrush,
                    shape = barShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val pillWidth = maxWidth / tabCount
            val displayIndex = if (isDragging) {
                pillAnim.value.coerceIn(0f, (tabCount - 1).toFloat())
            } else if (abs(pageOffsetFloat - pageOffsetFloat.roundToInt()) > 0.01f) {
                pageOffsetFloat.coerceIn(0f, (tabCount - 1).toFloat())
            } else {
                pillAnim.value.coerceIn(0f, (tabCount - 1).toFloat())
            }
            val activeSlotIndex = if (isDragging) {
                dragHoveredIndex ?: selectedTab.ordinal
            } else {
                selectedTab.ordinal
            }
            val travelDelta = abs(activeSlotIndex.toFloat() - displayIndex).coerceIn(0f, 1f)
            val pillScaleX = if (isDragging) 1.045f else 1f + travelDelta * 0.12f
            val pillScaleY = if (isDragging) 1.02f else 1f - travelDelta * 0.04f

            val dragModifier = Modifier.pointerInput(tabCount) {
                var currentX = 0f
                var latestIdx = currentSelectedTab.ordinal.toFloat()
                var lastHapticTab = currentSelectedTab.ordinal
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        currentX = offset.x
                        val idx = ((currentX / size.width.coerceAtLeast(1)) * tabCount - 0.5f)
                            .coerceIn(0f, (tabCount - 1).toFloat())
                        latestIdx = idx
                        val snapped = idx.roundToInt().coerceIn(0, tabCount - 1)
                        lastHapticTab = snapped
                        dragHoveredIndex = snapped
                        coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                            pillAnim.snapTo(idx)
                        }
                    },
                    onDragEnd = {
                        val finalIdx = latestIdx.roundToInt().coerceIn(0, tabCount - 1)
                        isDragging = false
                        dragHoveredIndex = null
                        val targetTab = MainTab.entries[finalIdx]
                        if (targetTab != currentSelectedTab) {
                            performTapVibration(context, haptics)
                            currentOnSelectTab(targetTab)
                        } else {
                            coroutineScope.launch {
                                pillAnim.animateTo(
                                    targetValue = finalIdx.toFloat(),
                                    animationSpec = spring(
                                        dampingRatio = 0.78f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        dragHoveredIndex = null
                        coroutineScope.launch {
                            pillAnim.animateTo(
                                targetValue = currentSelectedTab.ordinal.toFloat(),
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        currentX += dragAmount
                        val idx = ((currentX / size.width.coerceAtLeast(1)) * tabCount - 0.5f)
                            .coerceIn(0f, (tabCount - 1).toFloat())
                        latestIdx = idx
                        coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                            pillAnim.snapTo(idx)
                        }
                        val snapped = idx.roundToInt().coerceIn(0, tabCount - 1)
                        dragHoveredIndex = snapped
                        if (snapped != lastHapticTab) {
                            lastHapticTab = snapped
                            performTapVibration(context, haptics)
                        }
                    }
                )
            }

            // Soft white radial glow behind selected pill
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((displayIndex * pillWidth.toPx()).roundToInt(), 0)
                    }
                    .width(pillWidth)
                    .height(58.dp)
                    .graphicsLayer {
                        scaleX = pillScaleX * 1.12f
                        scaleY = pillScaleY * 1.12f
                    }
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.24f else 0.42f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Frosted White-Glow Liquid Glass indicator pill
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((displayIndex * pillWidth.toPx()).roundToInt(), 0)
                    }
                    .width(pillWidth)
                    .height(58.dp)
                    .graphicsLayer {
                        scaleX = pillScaleX
                        scaleY = pillScaleY
                    }
                    .clip(pillShape)
                    .background(pillBgBrush)
                    .border(
                        width = 0.95.dp,
                        brush = pillBorderBrush,
                        shape = pillShape
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(dragModifier),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val highlighted = if (isDragging) {
                        tab.ordinal == (dragHoveredIndex ?: selectedTab.ordinal)
                    } else {
                        tab == selectedTab
                    }
                    val targetTint = if (highlighted) {
                        if (palette.isDark) Color.White else palette.accent
                    } else {
                        palette.textSecondary
                    }
                    val contentTint by animateColorAsState(
                        targetValue = targetTint,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                        label = "navTabTint"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .tvFocusOutline(cornerRadius = 24.dp)
                            .clip(pillShape)
                            .combinedClickable(
                                onClick = {
                                    performTapVibration(context, haptics)
                                    onSelectTab(tab)
                                },
                                onLongClick = if (tab == MainTab.HOME) {
                                    {
                                        performMenuVibration(context, haptics)
                                        onLongPressHome()
                                    }
                                } else {
                                    null
                                }
                            )
                            .testTag(tab.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = contentTint,
                                modifier = Modifier.size(23.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                fontFamily = BodyFontFamily,
                                fontSize = 11.sp,
                                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                                color = contentTint,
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
fun AudioMiniPlayerBar(
    playbackState: AudioPlaybackState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onReturnToVideo: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val track = playbackState.currentTrack ?: return
    val progress = remember(playbackState.positionMs, playbackState.durationMs) {
        if (playbackState.durationMs > 0L) {
            (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
    }
    val darkGradient = remember(palette.glassSurfaceElevated, palette.secondaryBackground) {
        listOf(
            palette.glassSurfaceElevated.copy(alpha = 0.96f),
            palette.secondaryBackground.copy(alpha = 0.98f)
        )
    }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .testTag("audio_mini_player"),
        cornerRadius = 20.dp,
        gradientColors = if (palette.isDark) darkGradient else null,
        onClick = onExpand
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkThumbnail(
                    artworkUri = track.artworkUri,
                    contentDescription = track.title,
                    modifier = Modifier.size(44.dp),
                    cornerRadius = 12.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (playbackState.isBackgroundVideo && onReturnToVideo != null) {
                    IconButton(
                        onClick = onReturnToVideo,
                        modifier = Modifier.testTag("mini_player_return_video")
                    ) {
                        Icon(
                            imageVector = AbirIcons.VideoLibrary,
                            contentDescription = "Return to Video",
                            tint = palette.secondaryAccent
                        )
                    }
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mini_player_play_pause")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) AbirIcons.Pause else AbirIcons.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = palette.onAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = AbirIcons.SkipNext,
                        contentDescription = "Next Track",
                        tint = palette.textPrimary
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = palette.accent,
                trackColor = palette.divider
            )
        }
    }
}

@Composable
fun MediaPermissionCard(
    title: String,
    onGrantPermission: () -> Unit,
    onPickWithSaf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        highlighted = true
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(palette.accentGlow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AbirIcons.Security,
                        contentDescription = null,
                        tint = palette.accent
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onGrantPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .accentGlowHalo(
                            glowColor = palette.accentGlow,
                            cornerRadius = 24.dp,
                            spread = 4.dp
                        )
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("grant_media_permission_button")
                ) {
                    Text("Scan Device", fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = onPickWithSaf,
                    border = BorderStroke(1.dp, palette.glassBorder),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("open_saf_picker_button")
                ) {
                    Icon(
                        imageVector = AbirIcons.FolderOpen,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick File", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
            }
        }
    }
}

@Composable
fun EmptyStateGlassCard(
    icon: ImageVector,
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    LiquidGlassCard(modifier = modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(if (palette.isDark) Color(0xFF1F1F26) else palette.accentContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier
                        .accentGlowHalo(
                            glowColor = palette.accentGlow,
                            cornerRadius = 24.dp,
                            spread = 4.dp
                        )
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

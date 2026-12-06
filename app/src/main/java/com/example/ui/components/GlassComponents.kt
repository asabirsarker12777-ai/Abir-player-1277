package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AudioPlaybackState
import com.example.ui.theme.LocalAbirPalette
import kotlin.math.abs
import kotlin.math.roundToInt

fun Modifier.accentGlowHalo(
    glowColor: Color,
    enabled: Boolean = true,
    cornerRadius: Dp = 22.dp,
    spread: Dp = 6.dp
): Modifier = if (!enabled) {
    this
} else {
    this.drawBehind {
        val pad = spread.toPx()
        val radius = (size.maxDimension * 0.62f + pad).coerceAtLeast(1f)
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(glowColor, glowColor.copy(alpha = glowColor.alpha * 0.35f), Color.Transparent),
                center = center,
                radius = radius
            ),
            topLeft = androidx.compose.ui.geometry.Offset(-pad * 0.45f, -pad * 0.45f),
            size = androidx.compose.ui.geometry.Size(size.width + pad * 0.9f, size.height + pad * 0.9f),
            cornerRadius = CornerRadius(cornerRadius.toPx() + pad, cornerRadius.toPx() + pad)
        )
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
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedAccent = borderAccentColor ?: palette.accent
    val interactionSource = remember { MutableInteractionSource() }

    val borderBrush = Brush.verticalGradient(
        colors = when {
            borderAccentColor != null -> listOf(
                resolvedAccent.copy(alpha = 0.62f),
                palette.glassHighlight.copy(alpha = if (palette.isDark) 0.34f else 0.85f),
                resolvedAccent.copy(alpha = 0.30f)
            )
            highlighted -> listOf(
                palette.accent.copy(alpha = 0.78f),
                palette.glassHighlight.copy(alpha = if (palette.isDark) 0.38f else 0.90f),
                palette.glassBorderAccent
            )
            else -> listOf(
                palette.glassHighlight,
                palette.glassBorder,
                palette.glassBorder.copy(alpha = if (palette.isDark) 0.35f else 0.65f)
            )
        }
    )
    val bgBrush = Brush.linearGradient(
        colors = when {
            !gradientColors.isNullOrEmpty() -> gradientColors
            highlighted -> listOf(
                palette.accentContainer.copy(alpha = (palette.accentContainer.alpha + 0.08f).coerceAtMost(0.42f)),
                palette.glassSurfaceElevated,
                palette.glassSurface
            )
            else -> listOf(
                palette.glassSurfaceElevated,
                palette.glassSurface
            )
        }
    )

    val interactive = onClick != null || onLongClick != null
    val glowActive = highlighted || borderAccentColor != null
    val cardModifier = modifier
        .accentGlowHalo(
            glowColor = resolvedAccent.copy(alpha = if (palette.isDark) 0.20f else 0.12f),
            enabled = glowActive,
            cornerRadius = cornerRadius,
            spread = 5.dp
        )
        .then(if (interactive) Modifier.springPressScale(interactionSource) else Modifier)
        .clip(shape)
        .background(bgBrush)
        .border(0.95.dp, borderBrush, shape)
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
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .springPressScale(interactionSource, pressedScale = 0.945f)
            .height(114.dp)
            .clip(shape)
            .background(Brush.linearGradient(gradientColors))
            .border(
                width = 0.95.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.06f))
                ),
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
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.11f)
                        )
                    )
                )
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

        // Soft glowing halo behind active pill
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
                            palette.accentGlow,
                            Color.Transparent
                        )
                    )
                )
        )

        // Morphing frosted glass pill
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
                        listOf(
                            palette.accentContainer.copy(alpha = (palette.accentContainer.alpha + 0.10f).coerceAtMost(0.34f)),
                            palette.glassSurfaceElevated
                        )
                    )
                )
                .border(
                    width = 0.95.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.56f else 0.95f),
                            palette.accent.copy(alpha = if (palette.isDark) 0.52f else 0.36f)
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
                        color = if (isSelected) palette.accent else palette.textSecondary,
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
    val shape = RoundedCornerShape(18.dp)
    val borderBrush = Brush.verticalGradient(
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
    Box(
        modifier = modifier
            .accentGlowHalo(
                glowColor = palette.accentGlow,
                enabled = selected,
                cornerRadius = 18.dp,
                spread = 4.dp
            )
            .springPressScale(interactionSource, pressedScale = 0.95f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .background(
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
            )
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
    cornerRadius: Dp = 14.dp
) {
    val palette = LocalAbirPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(if (palette.isDark) Color(0xFF0B0B0F) else palette.background)
            .border(0.8.dp, palette.glassBorder, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_abir_app_logo),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        if (!artworkUri.isNullOrBlank()) {
            val context = LocalContext.current
            key(artworkUri) {
                val request = remember(artworkUri) {
                    ImageRequest.Builder(context)
                        .data(artworkUri)
                        .memoryCacheKey(artworkUri)
                        .diskCacheKey(artworkUri)
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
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

    var dragOffsetIndex by remember { mutableStateOf<Float?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = if (palette.isDark) 0.26f else 0.08f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val barShape = RoundedCornerShape(34.dp)
        val capsuleBg = if (palette.isDark) {
            Brush.verticalGradient(
                listOf(
                    Color(0xA8111116),
                    Color(0xBD060609)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xE0FFFFFF),
                    Color(0xD4EDF1F8)
                )
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(barShape)
                .background(capsuleBg)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.36f else 0.96f),
                            if (palette.isDark) Color.White.copy(alpha = 0.10f) else Color(0x280B1024),
                            if (palette.isDark) Color.White.copy(alpha = 0.20f) else Color(0x160B1024)
                        )
                    ),
                    shape = barShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val pillWidth = maxWidth / tabCount
            val clampedOffset = pageOffsetFloat.coerceIn(0f, (tabCount - 1).toFloat())
            val activeTarget = (dragOffsetIndex ?: clampedOffset).coerceIn(0f, (tabCount - 1).toFloat())
            val animatedIndex by animateFloatAsState(
                targetValue = activeTarget,
                animationSpec = spring(
                    dampingRatio = 0.70f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "navPillSlide"
            )
            val displayIndex = when {
                dragOffsetIndex != null -> dragOffsetIndex!!
                abs(clampedOffset - clampedOffset.roundToInt()) > 0.01f -> clampedOffset
                else -> animatedIndex
            }
            val motionDelta = abs(activeTarget - animatedIndex).coerceIn(0f, 1.35f) +
                if (dragOffsetIndex != null) 0.22f else 0f
            val pillStretchX = 1f + motionDelta * 0.24f
            val pillCompressY = 1f - motionDelta * 0.06f
            val pillShape = RoundedCornerShape(28.dp)

            var lastHapticTab by remember { mutableIntStateOf(selectedTab.ordinal) }
            val dragModifier = Modifier.pointerInput(tabCount) {
                var currentX = 0f
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        currentX = offset.x
                        val idx = ((currentX / size.width.coerceAtLeast(1)) * tabCount - 0.5f)
                            .coerceIn(0f, (tabCount - 1).toFloat())
                        dragOffsetIndex = idx
                        lastHapticTab = idx.roundToInt()
                    },
                    onDragEnd = {
                        val finalIdx = (dragOffsetIndex ?: clampedOffset)
                            .roundToInt()
                            .coerceIn(0, tabCount - 1)
                        dragOffsetIndex = null
                        val targetTab = MainTab.entries[finalIdx]
                        if (targetTab != selectedTab) {
                            performTapVibration(context, haptics)
                            onSelectTab(targetTab)
                        }
                    },
                    onDragCancel = { dragOffsetIndex = null },
                    onHorizontalDrag = { _, dragAmount ->
                        currentX += dragAmount
                        val idx = ((currentX / size.width.coerceAtLeast(1)) * tabCount - 0.5f)
                            .coerceIn(0f, (tabCount - 1).toFloat())
                        dragOffsetIndex = idx
                        val snapped = idx.roundToInt().coerceIn(0, tabCount - 1)
                        if (snapped != lastHapticTab) {
                            lastHapticTab = snapped
                            performTapVibration(context, haptics)
                            onSelectTab(MainTab.entries[snapped])
                        }
                    }
                )
            }

            // Luminous radial glass lens aura behind gliding pill (White glow in dark, Black glow in white)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((displayIndex * pillWidth.toPx()).roundToInt(), 0)
                    }
                    .width(pillWidth)
                    .height(54.dp)
                    .graphicsLayer {
                        scaleX = pillStretchX * 1.18f
                        scaleY = 1.12f
                    }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = (if (palette.isDark) 0.28f else 0.20f) + motionDelta * 0.12f),
                                palette.accent.copy(alpha = if (palette.isDark) 0.08f else 0.05f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Smoothly morphing frosted Liquid Glass indicator pill
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((displayIndex * pillWidth.toPx()).roundToInt(), 0)
                    }
                    .width(pillWidth)
                    .height(54.dp)
                    .graphicsLayer {
                        scaleX = pillStretchX
                        scaleY = pillCompressY
                    }
                    .clip(pillShape)
                    .background(
                        if (palette.isDark) {
                            Brush.verticalGradient(
                                listOf(
                                    palette.accent.copy(alpha = 0.21f + motionDelta * 0.05f),
                                    palette.accent.copy(alpha = 0.08f)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    palette.accent.copy(alpha = 0.15f + motionDelta * 0.04f),
                                    palette.accent.copy(alpha = 0.07f)
                                )
                            )
                        }
                    )
                    .border(
                        width = 0.95.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.44f else 0.90f),
                                palette.accent.copy(alpha = if (palette.isDark) 0.24f else 0.28f)
                            )
                        ),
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
                    val isSelected = tab == selectedTab
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.13f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "navIconScale_${tab.name}"
                    )
                    val activeTint = palette.accent
                    val inactiveTint = palette.textSecondary

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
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
                                tint = if (isSelected) activeTint else inactiveTint,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSelected) activeTint else inactiveTint,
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
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .testTag("audio_mini_player"),
        cornerRadius = 24.dp,
        gradientColors = if (palette.isDark) {
            listOf(Color(0xB8111218), Color(0xCC060609))
        } else null,
        onClick = onExpand
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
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
                            tint = palette.accent
                        )
                    }
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(44.dp)
                        .accentGlowHalo(
                            glowColor = palette.accentGlow,
                            cornerRadius = 22.dp,
                            spread = 4.dp
                        )
                        .clip(CircleShape)
                        .background(palette.accent)
                        .testTag("mini_player_play_pause")
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) AbirIcons.Pause else AbirIcons.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = palette.onAccent
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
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
                    .height(2.dp),
                color = palette.accent,
                trackColor = palette.textSecondary.copy(alpha = 0.16f)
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

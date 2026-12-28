package com.example.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.ui.motion.aumsSpringPress
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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

private val NavBarShape = RoundedCornerShape(30.dp)
private val NavPillShape = RoundedCornerShape(24.dp)
private val SearchBarShape = RoundedCornerShape(20.dp)
private val ChipShape = RoundedCornerShape(16.dp)

/**
 * Draws a crisp, lightweight horizontal specular highlight along the top inner edge of a glass surface.
 * Uses a single Canvas line draw op with zero blur overhead for smooth 60fps on low-end devices.
 */
fun Modifier.liquidGlassTopSheen(
    cornerRadius: Dp = 22.dp,
    alpha: Float = 0.28f,
    strokeWidth: Dp = 1.dp
): Modifier = if (alpha <= 0.005f) {
    this
} else {
    this.drawWithContent {
        drawContent()
        val inset = cornerRadius.toPx().coerceAtMost(size.width * 0.38f)
        val y = strokeWidth.toPx() * 0.65f
        if (size.width > inset * 2f + 4f) {
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = alpha),
                        Color.Transparent
                    ),
                    startX = inset * 0.35f,
                    endX = size.width - inset * 0.35f
                ),
                start = Offset(inset * 0.35f, y),
                end = Offset(size.width - inset * 0.35f, y),
                strokeWidth = strokeWidth.toPx()
            )
        }
    }
}

/**
 * Enables lightweight hardware-composited SurfaceFlinger blur behind open Dialog windows on API 31+
 * only when the system permits cross-window blur (respecting battery saver & low-RAM settings).
 * Falls back silently to translucent frosted scrim on older or constrained devices.
 */
@Composable
fun EnableNativeDialogBlur(blurRadiusDp: Dp = 14.dp) {
    val view = LocalView.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val blurPx = remember(blurRadiusDp, density) {
        with(density) { blurRadiusDp.roundToPx() }.coerceIn(0, 64)
    }
    SideEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 0) {
            runCatching {
                val wm = context.getSystemService(WindowManager::class.java)
                if (wm?.isCrossWindowBlurEnabled == true) {
                    val window = (view.parent as? DialogWindowProvider)?.window
                    if (window != null) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                        window.setBackgroundBlurRadius(blurPx)
                        window.attributes = window.attributes.apply {
                            blurBehindRadius = blurPx
                        }
                    }
                }
            }
        }
    }
}

fun Modifier.accentGlowHalo(
    glowColor: Color,
    enabled: Boolean = true,
    cornerRadius: Dp = 22.dp,
    spread: Dp = 6.dp
): Modifier = if (!enabled) {
    this
} else {
    // Lightweight flat alpha halo avoids expensive per-item RadialGradient shader allocations.
    this.drawBehind {
        val pad = (spread * 0.45f).toPx()
        val cr = CornerRadius(cornerRadius.toPx() + pad, cornerRadius.toPx() + pad)
        drawRoundRect(
            color = glowColor.copy(alpha = (glowColor.alpha * 0.42f).coerceAtMost(0.16f)),
            topLeft = Offset(-pad, -pad),
            size = androidx.compose.ui.geometry.Size(size.width + pad * 2f, size.height + pad * 2f),
            cornerRadius = cr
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
    val reduceMotion = rememberReduceMotionEnabled()
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) pressedScale else 1f,
        animationSpec = if (reduceMotion) snap() else spring(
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
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    useMusicGlass: Boolean = false,
    denseGlass: Boolean = false,
    glassStrength: AbirGlassStrength? = null,
    drawShadow: Boolean = true,
    borderWidth: Dp = 1.dp,
    selectedBrightGlass: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val resolvedAccent = borderAccentColor ?: palette.accent
    val isInteractive = onClick != null || onLongClick != null
    val useSharedGlass = glassStrength != null || selectedBrightGlass
    val isDarkAccent = remember(resolvedAccent) { AbirGlassDefaults.isDarkAccent(resolvedAccent) }

    val borderBrush = if (useSharedGlass || useMusicGlass) null else remember(palette.isDark, palette.glassBorder, palette.glassHighlight, resolvedAccent, highlighted, borderAccentColor) {
        when {
            borderAccentColor != null -> Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = if (palette.isDark) 0.34f else 0.72f),
                    resolvedAccent.copy(alpha = 0.56f),
                    resolvedAccent.copy(alpha = 0.24f)
                )
            )
            highlighted -> Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = if (palette.isDark) 0.44f else 0.85f),
                    palette.accent.copy(alpha = 0.62f),
                    palette.accent.copy(alpha = 0.26f)
                )
            )
            palette.isDark -> Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.24f),
                    palette.glassBorder,
                    Color.White.copy(alpha = 0.07f)
                )
            )
            else -> Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.95f),
                    palette.glassBorder,
                    palette.divider.copy(alpha = 0.85f)
                )
            )
        }
    }

    val cardBgBrush = if (useSharedGlass || useMusicGlass) {
        null
    } else if (!gradientColors.isNullOrEmpty()) {
        remember(gradientColors) { Brush.linearGradient(gradientColors) }
    } else {
        remember(palette.isDark, palette.glassSurface, palette.glassSurfaceElevated, palette.accentContainer, highlighted) {
            when {
                highlighted -> Brush.verticalGradient(
                    listOf(
                        palette.accentContainer.copy(alpha = (palette.accentContainer.alpha * 1.18f).coerceAtMost(0.32f)),
                        palette.accentContainer
                    )
                )
                palette.isDark -> Brush.verticalGradient(
                    listOf(
                        palette.glassSurfaceElevated.copy(alpha = (palette.glassSurfaceElevated.alpha * 0.94f).coerceIn(0f, 1f)),
                        palette.glassSurface
                    )
                )
                else -> Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = (palette.glassSurfaceElevated.alpha).coerceIn(0f, 1f)),
                        palette.glassSurface
                    )
                )
            }
        }
    }

    val topSheenAlpha = if (palette.isDark) 0.24f else 0.80f

    val cardBaseModifier = modifier
        .then(if (isInteractive) Modifier.springPressScale(interactionSource, pressedScale = 0.982f) else Modifier)
        .tvFocusOutline(cornerRadius = cornerRadius)
        .let { base ->
            when {
                useMusicGlass -> {
                    if (denseGlass) {
                        base
                            .abirGlass(
                                shape = shape,
                                strength = AbirGlassStrength.Normal,
                                elevated = true,
                                isDark = palette.isDark,
                                maxWhiteFillAlpha = 0.95f,
                                darkTintAlpha = if (palette.isDark) 0.18f else 0.03f,
                                fillTopAlphaOverride = if (palette.isDark) 0.26f else 0.90f,
                                fillBottomAlphaOverride = if (palette.isDark) 0.16f else 0.80f,
                                borderTint = borderAccentColor
                            )
                            .clip(shape)
                    } else {
                        base
                            .musicGlass(
                                shape = shape,
                                elevated = true,
                                isDark = palette.isDark,
                                borderTint = borderAccentColor
                            )
                            .clip(shape)
                    }
                }
                useSharedGlass -> {
                    val effectiveStrength = if (highlighted && selectedBrightGlass) {
                        AbirGlassStrength.Normal
                    } else {
                        glassStrength ?: AbirGlassStrength.Normal
                    }
                    val brightSelectedTint = if (highlighted && !isDarkAccent) resolvedAccent else null
                    val brightSelectedBorder = if (highlighted) {
                        if (isDarkAccent) Color.White else resolvedAccent
                    } else if (borderAccentColor != null && !isDarkAccent) {
                        borderAccentColor
                    } else {
                        null
                    }
                    base
                        .abirGlass(
                            shape = shape,
                            strength = effectiveStrength,
                            elevated = drawShadow,
                            isDark = palette.isDark,
                            drawShadow = drawShadow,
                            borderWidth = if (highlighted && selectedBrightGlass) 1.5.dp else borderWidth,
                            accentTint = brightSelectedTint,
                            accentFillAlpha = if (brightSelectedTint != null) (if (palette.isDark) 0.16f else 0.11f) else 0f,
                            borderTint = brightSelectedBorder,
                            borderBrighter = highlighted,
                            fillTopAlphaOverride = if (highlighted && isDarkAccent) {
                                if (palette.isDark) 0.28f else 0.82f
                            } else null,
                            fillBottomAlphaOverride = if (highlighted && isDarkAccent) {
                                if (palette.isDark) 0.14f else 0.56f
                            } else null
                        )
                        .clip(shape)
                }
                else -> {
                    base
                        .clip(shape)
                        .background(cardBgBrush!!)
                        .liquidGlassTopSheen(cornerRadius = cornerRadius, alpha = topSheenAlpha, strokeWidth = 0.9.dp)
                        .border(0.95.dp, borderBrush!!, shape)
                }
            }
        }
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

    Column(modifier = cardBaseModifier, content = content)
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

    Box(
        modifier = modifier
            .size(48.dp)
            .springPressScale(interactionSource, pressedScale = 0.90f)
            .clip(CircleShape)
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
        Box(
            modifier = Modifier
                .size(40.dp)
                .abirGlass(
                    shape = CircleShape,
                    strength = AbirGlassStrength.Normal,
                    isDark = palette.isDark,
                    accentTint = containerColor,
                    accentFillAlpha = if (containerColor != null) AbirGlassDefaults.ACTIVE_ACCENT_FILL_ALPHA else 0f
                )
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint ?: palette.textPrimary,
                modifier = Modifier.size(19.dp)
            )
        }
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
    val reduceMotion = rememberReduceMotionEnabled()
    val resolvedAccent = accentColor ?: palette.accent
    val interactionSource = remember { MutableInteractionSource() }
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquidToggleProgress"
    )
    val motionStretch = if (reduceMotion) 1f else 1f + (1f - abs(progress * 2f - 1f)) * 0.24f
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
                                    palette.textPrimary.copy(alpha = if (palette.isDark) 0.90f else 1.0f),
                                    palette.textSecondary.copy(alpha = if (palette.isDark) 0.72f else 0.42f)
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
    val reduceMotion = rememberReduceMotionEnabled()
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "segmentedBarSlide"
    )
    val motionDelta = if (reduceMotion) 0f else abs(selectedIndex - animatedIndex).coerceIn(0f, 1f)
    val barShape = remember { RoundedCornerShape(22.dp) }
    val pillShape = remember { RoundedCornerShape(18.dp) }

    val darkAccent = remember(palette.accent) { AbirGlassDefaults.isDarkAccent(palette.accent) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .abirGlass(
                shape = barShape,
                strength = AbirGlassStrength.Soft,
                isDark = palette.isDark,
                drawShadow = false
            )
            .clip(barShape)
            .padding(4.dp)
    ) {
        val slotWidth = maxWidth / options.size

        // Morphing frosted pill
        Box(
            modifier = Modifier
                .offset { IntOffset((animatedIndex * slotWidth.toPx()).roundToInt(), 0) }
                .width(slotWidth)
                .height(40.dp)
                .graphicsLayer {
                    scaleX = 1f + motionDelta * 0.10f
                    scaleY = 1f - motionDelta * 0.04f
                }
                .abirGlass(
                    shape = pillShape,
                    strength = AbirGlassStrength.Normal,
                    isDark = palette.isDark,
                    drawShadow = false,
                    borderWidth = 1.4.dp,
                    accentTint = if (darkAccent) null else palette.accent,
                    accentFillAlpha = if (darkAccent) 0f else AbirGlassDefaults.ACTIVE_ACCENT_FILL_ALPHA,
                    borderTint = if (darkAccent) Color.White else palette.accent,
                    borderBrighter = true,
                    fillTopAlphaOverride = if (palette.isDark) 0.26f else 0.84f,
                    fillBottomAlphaOverride = if (palette.isDark) 0.14f else 0.66f
                )
                .clip(pillShape)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                val interaction = remember { MutableInteractionSource() }
                val labelTint by animateColorAsState(
                    targetValue = if (isSelected) palette.textPrimary else palette.textSecondary,
                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                    label = "segLabelTint"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .defaultMinSize(minHeight = 48.dp)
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
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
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

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .springPressScale(interactionSource, pressedScale = 0.94f)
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
            modifier = Modifier
                .abirGlass(
                    shape = ChipShape,
                    strength = if (selected) AbirGlassStrength.Normal else AbirGlassStrength.Soft,
                    isDark = palette.isDark,
                    accentTint = if (selected) palette.accent else null,
                    accentFillAlpha = if (selected) AbirGlassDefaults.ACTIVE_ACCENT_FILL_ALPHA else 0f,
                    borderTint = if (selected) palette.accent else null,
                    borderBrighter = selected
                )
                .clip(ChipShape)
                .padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) palette.accent else palette.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CompactGlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    inputTestTag: String? = null
) {
    val palette = LocalAbirPalette.current
    val focusManager = LocalFocusManager.current
    val reduceMotion = rememberReduceMotionEnabled()
    var isFocused by remember { mutableStateOf(false) }

    val focusScale by animateFloatAsState(
        targetValue = if (isFocused && !reduceMotion) 1.015f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = 0.76f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "searchFocusScale"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                }
                .accentGlowHalo(
                    glowColor = palette.accentGlow,
                    enabled = isFocused,
                    cornerRadius = 20.dp,
                    spread = 5.dp
                )
                .abirGlass(
                    shape = SearchBarShape,
                    strength = AbirGlassStrength.Soft,
                    isDark = palette.isDark,
                    drawShadow = false,
                    accentTint = if (isFocused) palette.accent else null,
                    accentFillAlpha = if (isFocused) 0.10f else 0f,
                    borderTint = if (isFocused) palette.accent else null,
                    borderBrighter = isFocused
                )
                .clip(SearchBarShape)
                .padding(start = 12.dp, end = if (query.isNotEmpty()) 2.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = AbirIcons.Search,
                contentDescription = null,
                tint = if (isFocused) palette.accent else palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = palette.textPrimary
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .let { m -> if (inputTestTag != null) m.testTag(inputTestTag) else m }
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = AbirIcons.Close,
                        contentDescription = "Clear search",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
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
    val bgColor = palette.secondaryBackground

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
    applyBottomPadding: Boolean = true,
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

    val fadeBrush = remember(palette.isDark, palette.background) {
        Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                palette.background.copy(alpha = if (palette.isDark) 0.62f else 0.22f)
            )
        )
    }

    val barBrush = remember(palette.isDark, palette.glassSurfaceElevated, palette.navBarBottomTint) {
        Brush.verticalGradient(
            colors = if (palette.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.13f),
                    palette.glassSurfaceElevated.copy(alpha = 0.78f),
                    palette.navBarBottomTint.copy(alpha = 0.86f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.88f),
                    palette.navBarBottomTint.copy(alpha = 0.80f),
                    Color.White.copy(alpha = 0.76f)
                )
            }
        )
    }

    val barBorderBrush = remember(palette.isDark, palette.glassBorder, palette.divider) {
        Brush.verticalGradient(
            colors = if (palette.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.36f),
                    palette.glassBorder,
                    Color.White.copy(alpha = 0.10f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.98f),
                    palette.glassBorder,
                    palette.divider.copy(alpha = 0.90f)
                )
            }
        )
    }

    val pillBrush = remember(palette.isDark, palette.accent) {
        Brush.verticalGradient(
            colors = if (palette.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.16f),
                    palette.accent.copy(alpha = 0.20f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.96f),
                    palette.accent.copy(alpha = 0.12f)
                )
            }
        )
    }

    val pillBorderBrush = remember(palette.isDark, palette.accent) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (palette.isDark) 0.50f else 0.98f),
                palette.accent.copy(alpha = if (palette.isDark) 0.52f else 0.38f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (applyBottomPadding) {
                    Modifier
                        .background(fadeBrush)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp)
                } else {
                    Modifier.padding(horizontal = 12.dp)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = if (palette.isDark) 16.dp else 12.dp,
                    shape = NavBarShape,
                    ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.18f),
                    spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.14f)
                )
                .clip(NavBarShape)
                .background(barBrush)
                .liquidGlassTopSheen(
                    cornerRadius = 30.dp,
                    alpha = if (palette.isDark) 0.36f else 0.95f,
                    strokeWidth = 1.dp
                )
                .border(
                    width = 1.dp,
                    brush = barBorderBrush,
                    shape = NavBarShape
                )
                .padding(horizontal = 4.dp, vertical = 4.dp)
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
            val pillScaleX = if (isDragging) 1.04f else 1f + travelDelta * 0.10f
            val pillScaleY = if (isDragging) 1.01f else 1f - travelDelta * 0.03f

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

            // Frosted pill indicator matching app-release.apk
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((displayIndex * pillWidth.toPx()).roundToInt(), 0)
                    }
                    .width(pillWidth)
                    .height(54.dp)
                    .graphicsLayer {
                        scaleX = pillScaleX
                        scaleY = pillScaleY
                    }
                    .clip(NavPillShape)
                    .background(pillBrush)
                    .liquidGlassTopSheen(
                        cornerRadius = 24.dp,
                        alpha = if (palette.isDark) 0.34f else 0.95f,
                        strokeWidth = 0.9.dp
                    )
                    .border(
                        width = 1.dp,
                        brush = pillBorderBrush,
                        shape = NavPillShape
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
                    val targetTint = if (highlighted) palette.accent else palette.textSecondary
                    val contentTint by animateColorAsState(
                        targetValue = targetTint,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "navTabTint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (highlighted) 1.09f else 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                        label = "navIconScale"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .tvFocusOutline(cornerRadius = 22.dp)
                            .clip(NavPillShape)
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
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = contentTint,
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
                                fontFamily = BodyFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
                                color = contentTint,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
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
    val reduceMotion = rememberReduceMotionEnabled()
    val track = playbackState.currentTrack ?: return
    val sharedScope = com.example.ui.motion.LocalAumsSharedScope.current
    val animVisScope = com.example.ui.motion.LocalAumsAnimatedVisibilityScope.current
    val timeline = remember(playbackState.positionMs, playbackState.durationMs, playbackState.bufferedPositionMs) {
        com.example.ui.motion.PlaybackStateSynchronizer.fromAudioState(playbackState)
    }
    val smoothProgress by animateFloatAsState(
        targetValue = timeline.progressFraction,
        animationSpec = com.example.ui.motion.AumsMotionSpecs.progressTickSpec(
            reduceMotion = reduceMotion,
            isDragging = false
        ),
        label = "miniPlayerProgress"
    )
    val dynamicBg = com.example.ui.motion.rememberDynamicArtworkBackground(
        artworkUri = track.artworkUri,
        palette = palette,
        reduceMotion = reduceMotion
    )
    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    val boundsTransform = remember(reduceMotion) {
        com.example.ui.motion.AumsMotionSpecs.sharedBoundsTransform(reduceMotion)
    }

    val surfaceSharedModifier = if (sharedScope != null && animVisScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(
                    key = com.example.ui.motion.AumsTransitionKeys.surface()
                ),
                animatedVisibilityScope = animVisScope,
                boundsTransform = boundsTransform,
                resizeMode = androidx.compose.animation.SharedTransitionScope.ResizeMode.ScaleToBounds()
            )
        }
    } else Modifier

    val artworkSharedModifier = if (sharedScope != null && animVisScope != null) {
        with(sharedScope) {
            Modifier.sharedElement(
                state = rememberSharedContentState(
                    key = com.example.ui.motion.AumsTransitionKeys.artwork(track.uri)
                ),
                animatedVisibilityScope = animVisScope,
                boundsTransform = boundsTransform
            )
        }
    } else Modifier

    val titleSharedModifier = if (sharedScope != null && animVisScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(
                    key = com.example.ui.motion.AumsTransitionKeys.title(track.uri)
                ),
                animatedVisibilityScope = animVisScope,
                boundsTransform = boundsTransform
            )
        }
    } else Modifier

    val artistSharedModifier = if (sharedScope != null && animVisScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(
                    key = com.example.ui.motion.AumsTransitionKeys.artist(track.uri)
                ),
                animatedVisibilityScope = animVisScope,
                boundsTransform = boundsTransform
            )
        }
    } else Modifier

    val playSharedModifier = if (sharedScope != null && animVisScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(
                    key = com.example.ui.motion.AumsTransitionKeys.playPause()
                ),
                animatedVisibilityScope = animVisScope,
                boundsTransform = boundsTransform
            )
        }
    } else Modifier

    val nextSharedModifier = if (sharedScope != null && animVisScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(
                    key = com.example.ui.motion.AumsTransitionKeys.next()
                ),
                animatedVisibilityScope = animVisScope,
                boundsTransform = boundsTransform
            )
        }
    } else Modifier

    val gradientColors = remember(dynamicBg.gradientColors, palette.isDark, palette.glassSurfaceElevated) {
        if (palette.isDark) {
            listOf(
                dynamicBg.gradientColors.first().copy(alpha = 0.96f),
                palette.glassSurfaceElevated.copy(alpha = 0.96f)
            )
        } else {
            listOf(
                dynamicBg.gradientColors.first().copy(alpha = 0.94f),
                palette.glassSurfaceElevated.copy(alpha = 0.96f)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .then(surfaceSharedModifier)
                .testTag("audio_mini_player"),
            cornerRadius = 18.dp,
            gradientColors = gradientColors,
            useMusicGlass = true,
            denseGlass = true,
            onClick = onExpand
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 2.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicGlassSurface(
                        shape = CircleShape,
                        elevated = false,
                        modifier = Modifier
                            .size(42.dp)
                            .then(artworkSharedModifier)
                    ) {
                        ArtworkThumbnail(
                            artworkUri = track.artworkUri,
                            contentDescription = track.title,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(1.5.dp),
                            cornerRadius = 21.dp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = titleSharedModifier
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = artistSharedModifier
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
                                tint = palette.secondaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onTogglePlayPause,
                        interactionSource = playInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .aumsSpringPress(playInteraction, reduceMotion)
                            .testTag("mini_player_play_pause")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .then(playSharedModifier)
                                .musicGlass(
                                    shape = CircleShape,
                                    elevated = false,
                                    isDark = palette.isDark,
                                    accentTint = palette.accent,
                                    accentFillAlpha = MusicGlassDefaults.ACTIVE_ACCENT_FILL_ALPHA,
                                    borderTint = palette.accent
                                )
                                .clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            MorphingPlayPauseIcon(
                                isPlaying = playbackState.isPlaying,
                                tint = palette.textPrimary,
                                size = 19.dp
                            )
                        }
                    }
                    IconButton(
                        onClick = onNext,
                        interactionSource = nextInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .aumsSpringPress(nextInteraction, reduceMotion)
                            .then(nextSharedModifier)
                            .testTag("mini_player_next")
                    ) {
                        Icon(
                            imageVector = AbirIcons.SkipNext,
                            contentDescription = "Next Track",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { smoothProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = palette.accent,
                    trackColor = palette.divider
                )
            }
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
                    .background(if (palette.isDark) palette.glassSurfaceElevated else palette.accentContainer),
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

package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.data.preferences.PlayerSettings
import com.example.ui.components.AbirIcons
import com.example.ui.components.AboutLogoIntro
import com.example.ui.components.performTapVibration
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.components.rememberReduceMotionEnabled
import com.example.ui.theme.LocalAbirPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val CREATOR_FACEBOOK_URL = "https://www.facebook.com/abir.sarker.276104"
private const val CREATOR_EMAIL_ADDRESS = "asabirsarker12777@gmail.com"
private const val SIGNATURE_ASPECT_RATIO = 1672f / 941f
private const val ABOUT_HERO_TAGLINE = "THE ULTIMATE EDITION OF ABIR PLAYER"
private const val ABOUT_HERO_DESCRIPTION =
    "High-precision Android multimedia suite engineered for local libraries, live streams, and offline playback."

// Pure RGB invert so the white-on-black handwritten signature renders as crisp dark ink on white in Light Mode
private val SignatureLightInvertFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private data class AboutFeatureSpec(
    val title: String,
    val icon: ImageVector
)

private val IMPLEMENTED_FEATURES = listOf(
    AboutFeatureSpec("Music Player", AbirIcons.MusicNote),
    AboutFeatureSpec("Video Player", AbirIcons.VideoLibrary),
    AboutFeatureSpec("IPTV Player", AbirIcons.Language),
    AboutFeatureSpec("M3U Playlist Support", AbirIcons.QueueMusic),
    AboutFeatureSpec("Xtream Codes Support", AbirIcons.Tune),
    AboutFeatureSpec("Network Streaming", AbirIcons.Link),
    AboutFeatureSpec("Offline Downloads", AbirIcons.Download)
)

internal fun openCreatorFacebookProfile(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(CREATOR_FACEBOOK_URL))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

internal fun openCreatorEmailCompose(context: Context) {
    val mailUri = Uri.parse("mailto:$CREATOR_EMAIL_ADDRESS")
    val gmailIntent = Intent(Intent.ACTION_SENDTO, mailUri).apply {
        setPackage("com.google.android.gm")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val openedGmail = runCatching { context.startActivity(gmailIntent) }.isSuccess
    if (!openedGmail) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_SENDTO, mailUri)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

private fun formatCountUpVersionName(targetVersion: String, progress: Float): String {
    if (progress >= 0.999f) return targetVersion
    val clamped = progress.coerceIn(0f, 1f)
    val regex = Regex("\\d+")
    return regex.replace(targetVersion) { match ->
        val target = match.value.toIntOrNull() ?: return@replace match.value
        (target * clamped).roundToInt().coerceIn(0, target).toString()
    }
}

@Composable
internal fun AboutScreenContent(
    settings: PlayerSettings,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val reduceMotion = rememberReduceMotionEnabled()
    var introFinished by remember { mutableStateOf(reduceMotion) }
    var contentRevealed by remember { mutableStateOf(reduceMotion) }
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
    val appName = stringResource(id = R.string.app_name)

    // Stop all continuous animations whenever the About page is not visible/resumed
    var isLifecycleActive by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isLifecycleActive = when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val animateContinuously = isLifecycleActive && !reduceMotion

    // 1. Opening slide-up & fade-in (400 ms) + logo zoom-in with small pop
    val density = LocalDensity.current
    val openingSlideDistancePx = with(density) { 28.dp.toPx() }
    val pageAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val pageOffsetY = remember { Animatable(if (reduceMotion) 0f else openingSlideDistancePx) }
    val logoPopScale = remember { Animatable(if (reduceMotion) 1f else 0.65f) }
    val logoTapBounce = remember { Animatable(1f) }
    val versionCountProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(contentRevealed, reduceMotion) {
        if (reduceMotion) {
            introFinished = true
            contentRevealed = true
            pageAlpha.snapTo(1f)
            pageOffsetY.snapTo(0f)
            logoPopScale.snapTo(1f)
            logoTapBounce.snapTo(1f)
            versionCountProgress.snapTo(1f)
        } else if (contentRevealed) {
            launch {
                pageAlpha.animateTo(1f, tween(durationMillis = 400, easing = FastOutSlowInEasing))
            }
            launch {
                pageOffsetY.animateTo(0f, tween(durationMillis = 400, easing = FastOutSlowInEasing))
            }
            launch {
                delay(80L)
                logoPopScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.56f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                delay(180L)
                versionCountProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    // 6. Description typing effect, played once per visit
    var typedCharCount by remember {
        mutableIntStateOf(if (reduceMotion) ABOUT_HERO_DESCRIPTION.length else 0)
    }
    var typingFinished by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(isLifecycleActive, contentRevealed, reduceMotion) {
        if (reduceMotion) {
            typedCharCount = ABOUT_HERO_DESCRIPTION.length
            typingFinished = true
        } else if (contentRevealed && !typingFinished && isLifecycleActive) {
            if (typedCharCount == 0) delay(240L)
            while (typedCharCount < ABOUT_HERO_DESCRIPTION.length) {
                typedCharCount += 1
                delay(18L)
            }
            typingFinished = true
        }
    }

    // 2, 3, 4, 5. Single lightweight infinite transition ONLY while page is visible & motion enabled
    val bgShift: Float
    val logoFloatDp: Float
    val ringRotationDeg: Float
    val shimmerProgress: Float
    if (animateContinuously) {
        val infinite = rememberInfiniteTransition(label = "aboutLoop")
        bgShift = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8500, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aboutBgShift"
        ).value
        logoFloatDp = infinite.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aboutLogoFloat"
        ).value
        ringRotationDeg = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aboutLogoRing"
        ).value
        shimmerProgress = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aboutShimmer"
        ).value
    } else {
        bgShift = 0.5f
        logoFloatDp = 0f
        ringRotationDeg = 0f
        shimmerProgress = -1f
    }

    // 7. Track which lower cards have been scrolled into view so they fade in smoothly when seen
    val revealedCards = remember { mutableStateMapOf<String, Boolean>() }
    val visibleKeys by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String }.toSet()
        }
    }
    LaunchedEffect(visibleKeys) {
        visibleKeys.forEach { key -> revealedCards[key] = true }
    }

    val isDark = palette.isDark
    val glowPrimary = remember(palette.accent, isDark) {
        if (isDark) Color(0xFF42D3FF) else Color(0xFF5B6BFF)
    }
    val glowSecondary = remember(palette.secondaryAccent, isDark) {
        if (isDark) Color(0xFFA970FF) else Color(0xFF00B8A9)
    }

    Box(modifier = modifier.fillMaxSize()) {
    // Subtle slowly shifting gradient background (no blur, no particles, pure drawBehind)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val shiftX = size.width * (0.12f + 0.76f * bgShift)
                val shiftY = size.height * (0.10f + 0.42f * bgShift)
                val shiftX2 = size.width * (0.88f - 0.72f * bgShift)
                val shiftY2 = size.height * (0.85f - 0.48f * bgShift)
                val alpha1 = if (isDark) 0.16f else 0.12f
                val alpha2 = if (isDark) 0.13f else 0.10f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            glowPrimary.copy(alpha = alpha1),
                            Color.Transparent,
                            glowSecondary.copy(alpha = alpha2)
                        ),
                        start = Offset(shiftX, 0f),
                        end = Offset(shiftX2, size.height)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowPrimary.copy(alpha = alpha1 * 0.85f), Color.Transparent),
                        center = Offset(shiftX, shiftY),
                        radius = size.minDimension * 0.78f
                    ),
                    center = Offset(shiftX, shiftY),
                    radius = size.minDimension * 0.78f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowSecondary.copy(alpha = alpha2 * 0.85f), Color.Transparent),
                        center = Offset(shiftX2, shiftY2),
                        radius = size.minDimension * 0.72f
                    ),
                    center = Offset(shiftX2, shiftY2),
                    radius = size.minDimension * 0.72f
                )
            }
            .graphicsLayer {
                alpha = pageAlpha.value
                translationY = pageOffsetY.value
            },
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .nestedScroll(boundaryNestedScroll),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Application Identity Card
            item(key = "about_card_identity") {
                ScrollRevealAboutItem(
                    revealed = contentRevealed,
                    delayMillis = 0,
                    slideUp = true,
                    reduceMotion = reduceMotion
                ) {
                    AdaptiveAboutCard(reduceMotion = reduceMotion) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // 3. Floating Logo with rotating glow ring & tap bounce
                            val logoInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .size(98.dp)
                                    .graphicsLayer {
                                        val s = logoPopScale.value * logoTapBounce.value
                                        scaleX = s
                                        scaleY = s
                                        translationY = with(density) { logoFloatDp.dp.toPx() }
                                    }
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = logoInteraction,
                                        indication = null,
                                        role = Role.Button
                                    ) {
                                        performTapVibration(context, haptics)
                                        if (!reduceMotion) {
                                            scope.launch {
                                                logoTapBounce.snapTo(0.84f)
                                                logoTapBounce.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.40f,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    .testTag("about_logo_interactive"),
                                contentAlignment = Alignment.Center
                            ) {
                                val ringColors = remember(glowPrimary, glowSecondary, isDark) {
                                    listOf(
                                        glowPrimary.copy(alpha = 0.92f),
                                        glowSecondary.copy(alpha = 0.85f),
                                        Color.Transparent,
                                        glowPrimary.copy(alpha = 0.25f),
                                        glowPrimary.copy(alpha = 0.92f)
                                    )
                                }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            rotationZ = ringRotationDeg
                                            alpha = if (animateContinuously) 0.92f else 0.55f
                                        }
                                ) {
                                    val strokeWidth = 2.6.dp.toPx()
                                    drawCircle(
                                        brush = Brush.sweepGradient(colors = ringColors),
                                        radius = (size.minDimension / 2f) - strokeWidth,
                                        style = Stroke(width = strokeWidth)
                                    )
                                    // Crisp subtle inner glow track without blur
                                    drawCircle(
                                        color = glowPrimary.copy(alpha = if (isDark) 0.22f else 0.16f),
                                        radius = (size.minDimension / 2f) - strokeWidth * 2.2f,
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }
                                Image(
                                    painter = painterResource(id = R.drawable.ic_abir_app_logo),
                                    contentDescription = "$appName logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(68.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // 4. App name with sweeping shimmer
                            ShimmerText(
                                text = appName,
                                shimmerProgress = shimmerProgress,
                                baseColor = palette.textPrimary,
                                highlightColor = if (isDark) glowPrimary else Color.White,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("about_app_name")
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // 5. Directly below the app name: bold gradient tagline with shimmer (wraps cleanly)
                            GradientShimmerTagline(
                                text = ABOUT_HERO_TAGLINE,
                                shimmerProgress = shimmerProgress,
                                isDark = isDark,
                                accentColor = palette.accent,
                                glowPrimary = glowPrimary,
                                glowSecondary = glowSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
                                    .testTag("about_hero_tagline")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // 9. Version number count-up ending on real BuildConfig values
                            val displayVersion = formatCountUpVersionName(
                                BuildConfig.VERSION_NAME,
                                versionCountProgress.value
                            )
                            val displayBuildCode = if (versionCountProgress.value >= 0.999f) {
                                BuildConfig.VERSION_CODE
                            } else {
                                (BuildConfig.VERSION_CODE * versionCountProgress.value)
                                    .roundToInt()
                                    .coerceIn(0, BuildConfig.VERSION_CODE)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.accentContainer)
                                    .border(0.8.dp, palette.accent.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "v$displayVersion • Build $displayBuildCode",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("about_version_badge")
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // 6. Description typing effect (invisible remainder reserves layout height to prevent jumping)
                            val typedText = remember(typedCharCount, palette.textSecondary) {
                                buildAnnotatedString {
                                    val safeEnd = typedCharCount.coerceIn(0, ABOUT_HERO_DESCRIPTION.length)
                                    withStyle(SpanStyle(color = palette.textSecondary)) {
                                        append(ABOUT_HERO_DESCRIPTION.substring(0, safeEnd))
                                    }
                                    if (safeEnd < ABOUT_HERO_DESCRIPTION.length) {
                                        withStyle(SpanStyle(color = Color.Transparent)) {
                                            append(ABOUT_HERO_DESCRIPTION.substring(safeEnd))
                                        }
                                    }
                                }
                            }
                            Text(
                                text = typedText,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("about_hero_description")
                            )
                        }
                    }
                }
            }

            // About The Application + Supported Features Grid
            item(key = "about_card_features") {
                ScrollRevealAboutItem(
                    revealed = contentRevealed,
                    delayMillis = 110,
                    slideUp = true,
                    reduceMotion = reduceMotion
                ) {
                    AdaptiveAboutCard(reduceMotion = reduceMotion) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeaderLabel("ABOUT THE APPLICATION")
                            Text(
                                text = "ABIR PLAYER brings your local music collection, HD video library, IPTV channels, and live network streams together inside one fast, distraction-free player with Media3 ExoPlayer and FFmpeg decoding.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                lineHeight = 20.sp
                            )

                            Spacer(modifier = Modifier.height(2.dp))
                            SectionHeaderLabel("SUPPORTED FEATURES")

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                IMPLEMENTED_FEATURES.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { feature ->
                                            FeatureGridTile(
                                                feature = feature,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Founder & Owner Profile + Social Connections + Personal Signature
            item(key = "about_card_founder") {
                ScrollRevealAboutItem(
                    revealed = contentRevealed,
                    delayMillis = 200,
                    slideUp = true,
                    reduceMotion = reduceMotion
                ) {
                    AdaptiveAboutCard(reduceMotion = reduceMotion) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionHeaderLabel("FOUNDER & OWNER")

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.creator_abir_avatar),
                                    contentDescription = "Profile photo of Abir Sarker",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .border(1.4.dp, palette.accent.copy(alpha = 0.45f), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Abir Sarker",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Founder, Owner & Developer",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Creator of ABIR PLAYER.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            AdaptiveDivider()

                            // Social Connections (preserved Facebook & Gmail contact actions)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    SectionHeaderLabel("CONNECT")
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Facebook & Gmail",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularSocialIconButton(
                                        icon = AbirIcons.Facebook,
                                        contentDescription = "Open creator Facebook profile",
                                        testTag = "about_creator_facebook",
                                        reduceMotion = reduceMotion,
                                        onClick = {
                                            performTapVibration(context, haptics)
                                            openCreatorFacebookProfile(context)
                                        }
                                    )
                                    CircularSocialIconButton(
                                        icon = AbirIcons.Gmail,
                                        contentDescription = "Send email to creator",
                                        testTag = "about_creator_gmail",
                                        reduceMotion = reduceMotion,
                                        onClick = {
                                            performTapVibration(context, haptics)
                                            openCreatorEmailCompose(context)
                                        }
                                    )
                                }
                            }

                            AdaptiveDivider()

                            // Personal Signature (exact original asset, aspect-ratio preserved & crisp in Light/Dark Mode)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SectionHeaderLabel("PERSONAL SIGNATURE")
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (palette.isDark) Color(0xFF000000) else Color(0xFFFFFFFF))
                                        .border(0.9.dp, palette.glassBorder, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.creator_abir_signature),
                                        contentDescription = "Handwritten personal signature of Abir Sarker",
                                        contentScale = ContentScale.Fit,
                                        colorFilter = if (palette.isDark) null else SignatureLightInvertFilter,
                                        modifier = Modifier
                                            .fillMaxWidth(0.62f)
                                            .aspectRatio(SIGNATURE_ASPECT_RATIO)
                                            .testTag("about_personal_signature")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Technical Information Card (fades in when scrolled into view)
            item(key = "about_card_technical") {
                ScrollRevealAboutItem(
                    revealed = reduceMotion || (contentRevealed && revealedCards["about_card_technical"] == true),
                    delayMillis = 0,
                    slideUp = false,
                    reduceMotion = reduceMotion
                ) {
                    AdaptiveAboutCard(reduceMotion = reduceMotion) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                SectionHeaderLabel("TECHNICAL INFORMATION")
                            }
                            Spacer(modifier = Modifier.height(6.dp))

                            TechnicalInfoRow(
                                label = "Application Name",
                                value = appName
                            )
                            AdaptiveRowDivider()
                            TechnicalInfoRow(
                                label = "Installed Version",
                                value = "v${BuildConfig.VERSION_NAME}"
                            )
                            AdaptiveRowDivider()
                            TechnicalInfoRow(
                                label = "Build Number",
                                value = BuildConfig.VERSION_CODE.toString()
                            )
                            AdaptiveRowDivider()
                            TechnicalInfoRow(
                                label = "UI Theme",
                                value = "${settings.themeMode.label} • ${settings.backgroundPreset.label}"
                            )
                            AdaptiveRowDivider()
                            TechnicalInfoRow(
                                label = "Media Engine",
                                value = "Media3 ExoPlayer & FFmpeg (${settings.defaultNetworkEngine.label})"
                            )
                            AdaptiveRowDivider()
                            TechnicalInfoRow(
                                label = "Supported Media Features",
                                value = "Music, Video, IPTV, M3U, Xtream, Streams, Offline"
                            )
                        }
                    }
                }
            }

            // Copyright Footer (fades in when scrolled into view)
            item(key = "about_card_footer") {
                ScrollRevealAboutItem(
                    revealed = reduceMotion || (contentRevealed && revealedCards["about_card_footer"] == true),
                    delayMillis = 40,
                    slideUp = false,
                    reduceMotion = reduceMotion
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "ABIR PLAYER",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            letterSpacing = 1.2.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Designed & Developed by Abir Sarker",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "© 2026 All Rights Reserved.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (!introFinished) {
        AboutLogoIntro(
            isDark = isDark,
            onRevealContent = { contentRevealed = true },
            onFinished = { introFinished = true }
        )
    }
    }
}

@Composable
private fun ShimmerText(
    text: String,
    shimmerProgress: Float,
    baseColor: Color,
    highlightColor: Color,
    style: TextStyle,
    textAlign: TextAlign,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val resolvedStyle = if (shimmerProgress >= 0f && widthPx > 1f) {
        val band = (widthPx * 0.42f).coerceAtLeast(80f)
        val startX = -band + shimmerProgress * (widthPx + band * 2f)
        style.copy(
            brush = Brush.linearGradient(
                colors = listOf(baseColor, baseColor, highlightColor, baseColor, baseColor),
                start = Offset(startX, 0f),
                end = Offset(startX + band, 0f)
            )
        )
    } else {
        style.copy(color = baseColor)
    }
    Text(
        text = text,
        style = resolvedStyle,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier.onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
    )
}

@Composable
private fun GradientShimmerTagline(
    text: String,
    shimmerProgress: Float,
    isDark: Boolean,
    accentColor: Color,
    glowPrimary: Color,
    glowSecondary: Color,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val startColor = if (isDark) glowPrimary else Color(0xFF283593)
    val midColor = if (isDark) glowSecondary else accentColor.takeIf {
        0.299f * it.red + 0.587f * it.green + 0.114f * it.blue < 0.72f
    } ?: Color(0xFF00897B)
    val endColor = if (isDark) Color(0xFFFF7BD5) else Color(0xFF6A1B9A)
    val shimmerHighlight = if (isDark) Color.White else Color(0xFF80DEEA)

    val gradientBrush = if (shimmerProgress >= 0f && widthPx > 1f) {
        val sweepOffset = -widthPx * 0.4f + shimmerProgress * (widthPx * 1.8f)
        Brush.linearGradient(
            colors = listOf(startColor, midColor, shimmerHighlight, endColor, startColor),
            start = Offset(sweepOffset, 0f),
            end = Offset(sweepOffset + widthPx * 0.9f, 40f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(startColor, midColor, endColor)
        )
    }

    Text(
        text = text,
        style = TextStyle(
            brush = gradientBrush,
            fontSize = 18.sp,
            lineHeight = 23.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp
        ),
        textAlign = TextAlign.Center,
        softWrap = true,
        modifier = modifier.onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
    )
}

@Composable
private fun ScrollRevealAboutItem(
    revealed: Boolean,
    delayMillis: Int,
    slideUp: Boolean,
    reduceMotion: Boolean,
    content: @Composable () -> Unit
) {
    val startOffsetPx = with(LocalDensity.current) { if (slideUp) 22.dp.toPx() else 0f }
    val alphaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val offsetAnim = remember { Animatable(if (reduceMotion) 0f else startOffsetPx) }

    LaunchedEffect(revealed, reduceMotion) {
        if (reduceMotion) {
            alphaAnim.snapTo(1f)
            offsetAnim.snapTo(0f)
        } else if (revealed) {
            if (delayMillis > 0 && alphaAnim.value < 0.05f) {
                delay(delayMillis.toLong())
            }
            launch {
                alphaAnim.animateTo(1f, tween(durationMillis = 340, easing = FastOutSlowInEasing))
            }
            if (slideUp) {
                launch {
                    offsetAnim.animateTo(0f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = alphaAnim.value
                translationY = offsetAnim.value
            }
    ) {
        content()
    }
}

private fun Modifier.aboutPressScale(
    interactionSource: MutableInteractionSource,
    reduceMotion: Boolean,
    pressedScale: Float
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) pressedScale else 1f,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = 0.62f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "aboutPressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

private fun Modifier.aboutCardPressEffect(
    reduceMotion: Boolean,
    pressedScale: Float = 0.975f
): Modifier = composed {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) pressedScale else 1f,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = 0.62f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "aboutCardPressScale"
    )
    pointerInput(reduceMotion) {
        if (reduceMotion) return@pointerInput
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = true)
            isPressed = true
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    if (event.changes.all { !it.pressed }) break
                    if (event.changes.any { it.isConsumed && it.positionChanged() }) break
                }
            } finally {
                isPressed = false
            }
        }
    }.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
private fun AdaptiveAboutCard(
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAbirPalette.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aboutCardPressEffect(reduceMotion = reduceMotion, pressedScale = 0.975f)
            .clip(shape)
            .background(palette.glassSurface)
            .border(1.dp, palette.glassBorder, shape),
        content = content
    )
}

@Composable
private fun SectionHeaderLabel(text: String) {
    val palette = LocalAbirPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        color = palette.textMuted
    )
}

@Composable
private fun FeatureGridTile(
    feature: AboutFeatureSpec,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (palette.isDark) palette.glassSurfaceElevated else palette.secondaryBackground.copy(alpha = 0.72f))
            .border(0.85.dp, palette.glassBorder, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = feature.icon,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = feature.title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CircularSocialIconButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    reduceMotion: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .aboutPressScale(interaction, reduceMotion = reduceMotion, pressedScale = 0.90f)
            .clip(CircleShape)
            .background(if (palette.isDark) palette.glassSurfaceElevated else palette.secondaryBackground)
            .border(0.95.dp, palette.glassBorder, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.accent,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun TechnicalInfoRow(
    label: String,
    value: String
) {
    val palette = LocalAbirPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            modifier = Modifier.weight(0.44f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.56f)
        )
    }
}

@Composable
private fun AdaptiveDivider() {
    val palette = LocalAbirPalette.current
    HorizontalDivider(
        thickness = 0.7.dp,
        color = palette.divider
    )
}

@Composable
private fun AdaptiveRowDivider() {
    val palette = LocalAbirPalette.current
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 0.65.dp,
        color = palette.divider
    )
}

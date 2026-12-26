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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.data.preferences.PlayerSettings
import com.example.ui.components.AbirIcons
import com.example.ui.components.AboutLegalDialog
import com.example.ui.components.AboutLegalTopic
import com.example.ui.components.AboutLogoIntro
import com.example.ui.components.performTapVibration
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.components.rememberReduceMotionEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val CREATOR_FACEBOOK_URL = "https://www.facebook.com/abir.sarker.276104"
private const val CREATOR_EMAIL_ADDRESS = "asabirsarker12777@gmail.com"
private const val SIGNATURE_ASPECT_RATIO = 1672f / 941f
private const val ABOUT_HERO_TAGLINE = "THE ULTIMATE EDITION OF ABIR PLAYER"
private const val ABOUT_HERO_DESCRIPTION =
    "Engineered for smooth local libraries, live network streams, IPTV playlists, and background playback."

// Restrained pure-black dark palette dedicated to the premium About experience
private val AboutBgBlack = Color(0xFF000000)
private val AboutCardSurface = Color(0xFF0C0C10)
private val AboutTileSurface = Color(0xFF14141A)
private val AboutBorderSubtle = Color(0x18FFFFFF)
private val AboutDividerSubtle = Color(0x14FFFFFF)
private val AboutTextPrimary = Color(0xFFFFFFFF)
private val AboutTextSecondary = Color(0xB8FFFFFF)
private val AboutTextMuted = Color(0x78FFFFFF)
private val AboutAccentCyan = Color(0xFF00E5FF)
private val AboutAccentPurple = Color(0xFF9C6BFF)
private val AboutAccentMagenta = Color(0xFFFF4DD2)

private val AboutHeroGradient = listOf(
    AboutAccentCyan,
    AboutAccentPurple,
    AboutAccentMagenta
)

private val AboutRingGradient = listOf(
    AboutAccentCyan.copy(alpha = 0.85f),
    AboutAccentPurple.copy(alpha = 0.72f),
    Color.Transparent,
    AboutAccentMagenta.copy(alpha = 0.35f),
    AboutAccentCyan.copy(alpha = 0.85f)
)

private data class AboutFeatureSpec(
    val title: String,
    val icon: ImageVector
)

// Only features that genuinely exist in ABIR PLAYER
private val IMPLEMENTED_FEATURES = listOf(
    AboutFeatureSpec("Music Player", AbirIcons.MusicNote),
    AboutFeatureSpec("Video Player", AbirIcons.VideoLibrary),
    AboutFeatureSpec("Network Streaming", AbirIcons.Link),
    AboutFeatureSpec("IPTV Support", AbirIcons.Language),
    AboutFeatureSpec("M3U Playlist Support", AbirIcons.QueueMusic),
    AboutFeatureSpec("Xtream Server Support", AbirIcons.Tune),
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

@Composable
internal fun AboutScreenContent(
    settings: PlayerSettings,
    modifier: Modifier = Modifier,
    externalIntroManaged: Boolean = false,
    contentRevealedExternal: Boolean = true
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val reduceMotion = rememberReduceMotionEnabled()
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
    val appName = stringResource(id = R.string.app_name)

    // Standalone intro state (used only when NOT hosted inside SettingsScreen's full-screen overlay)
    var localIntroFinished by remember { mutableStateOf(reduceMotion || externalIntroManaged) }
    var localContentRevealed by remember { mutableStateOf(reduceMotion || externalIntroManaged) }
    val contentRevealed = if (externalIntroManaged) contentRevealedExternal || reduceMotion else localContentRevealed
    val showStandaloneIntro = !externalIntroManaged && !localIntroFinished && !reduceMotion

    var activeLegalTopic by remember { mutableStateOf<AboutLegalTopic?>(null) }

    // Pause subtle background/ring motion when screen is not active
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
    val animateAmbient = isLifecycleActive && !reduceMotion && contentRevealed

    val density = LocalDensity.current
    val entryLiftPx = with(density) { 20.dp.toPx() }
    val pageAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val pageOffsetY = remember { Animatable(if (reduceMotion) 0f else entryLiftPx) }
    val logoTapBounce = remember { Animatable(1f) }

    LaunchedEffect(contentRevealed, reduceMotion) {
        if (reduceMotion) {
            localIntroFinished = true
            localContentRevealed = true
            pageAlpha.snapTo(1f)
            pageOffsetY.snapTo(0f)
            logoTapBounce.snapTo(1f)
        } else if (contentRevealed) {
            launch {
                pageAlpha.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
            }
            launch {
                pageOffsetY.animateTo(0f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
            }
        }
    }

    // Restrained ambient ring rotation (single lightweight infinite transition, GPU-only)
    val ringRotationDeg: Float
    if (animateAmbient) {
        val infinite = rememberInfiniteTransition(label = "aboutAmbient")
        ringRotationDeg = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aboutLogoRing"
        ).value
    } else {
        ringRotationDeg = 0f
    }

    // Track sections once seen so scrolling reveals them once and never replays
    val revealedCards = remember { mutableStateMapOf<String, Boolean>() }
    val visibleKeys by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String }.toSet()
        }
    }
    LaunchedEffect(visibleKeys) {
        visibleKeys.forEach { key -> revealedCards[key] = true }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AboutBgBlack)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    // Extremely restrained radial glow anchored at the top behind the logo header
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AboutAccentCyan.copy(alpha = 0.08f),
                                AboutAccentPurple.copy(alpha = 0.05f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.14f),
                            radius = size.minDimension * 0.72f
                        ),
                        radius = size.minDimension * 0.72f,
                        center = Offset(size.width * 0.5f, size.height * 0.14f)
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
                    .nestedScroll(boundaryNestedScroll)
                    .testTag("about_scroll_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Brand Header
                item(key = "about_card_identity") {
                    AboutSectionReveal(
                        revealed = contentRevealed,
                        delayMillis = 0,
                        reduceMotion = reduceMotion
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val logoInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .size(104.dp)
                                    .graphicsLayer {
                                        val s = logoTapBounce.value
                                        scaleX = s
                                        scaleY = s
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
                                                logoTapBounce.snapTo(0.88f)
                                                logoTapBounce.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.45f,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    .testTag("about_logo_interactive"),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            rotationZ = ringRotationDeg
                                            alpha = if (animateAmbient) 0.80f else 0.42f
                                        }
                                ) {
                                    val strokeWidth = 1.8.dp.toPx()
                                    drawCircle(
                                        brush = Brush.sweepGradient(colors = AboutRingGradient),
                                        radius = (size.minDimension / 2f) - strokeWidth,
                                        style = Stroke(width = strokeWidth)
                                    )
                                }
                                Image(
                                    painter = painterResource(id = R.drawable.ic_abir_app_logo),
                                    contentDescription = "$appName logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(74.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = appName.uppercase(),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 2.0.sp
                                ),
                                color = AboutTextPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("about_app_name")
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = ABOUT_HERO_TAGLINE,
                                style = TextStyle(
                                    brush = Brush.linearGradient(colors = AboutHeroGradient),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                ),
                                textAlign = TextAlign.Center,
                                softWrap = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                                    .testTag("about_hero_tagline")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.07f))
                                    .border(0.8.dp, AboutBorderSubtle, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AboutTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("about_version_badge")
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = ABOUT_HERO_DESCRIPTION,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AboutTextSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 21.sp,
                                modifier = Modifier
                                    .widthIn(max = 420.dp)
                                    .testTag("about_hero_description")
                            )
                        }
                    }
                }

                // 2. About Application & Implemented Features
                item(key = "about_card_features") {
                    AboutSectionReveal(
                        revealed = contentRevealed,
                        delayMillis = 90,
                        reduceMotion = reduceMotion
                    ) {
                        AboutDarkCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AboutSectionLabel("ABOUT APPLICATION")
                                Text(
                                    text = "ABIR PLAYER unites your local music library, HD videos, network streams, IPTV channels, and M3U playlists inside one fast, dark-first media player powered by Media3 ExoPlayer and FFmpeg decoding.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AboutTextSecondary,
                                    lineHeight = 21.sp
                                )

                                Spacer(modifier = Modifier.height(2.dp))
                                AboutSectionLabel("IMPLEMENTED FEATURES")

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IMPLEMENTED_FEATURES.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { feature ->
                                                AboutFeatureTile(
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

                // 3. Developer Section (existing photo, name, role, bio, signature, links)
                item(key = "about_card_founder") {
                    AboutSectionReveal(
                        revealed = reduceMotion || (contentRevealed && revealedCards["about_card_founder"] == true),
                        delayMillis = 120,
                        reduceMotion = reduceMotion
                    ) {
                        AboutDarkCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                AboutSectionLabel("DEVELOPER")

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
                                            .border(
                                                width = 1.4.dp,
                                                brush = Brush.linearGradient(colors = AboutHeroGradient),
                                                shape = CircleShape
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Abir Sarker",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = AboutTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Founder, Owner & Developer",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AboutAccentCyan.copy(alpha = 0.90f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Creator of ABIR PLAYER.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AboutTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                AboutFullDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        AboutSectionLabel("CONNECT")
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Facebook & Gmail",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AboutTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AboutSocialButton(
                                            icon = AbirIcons.Facebook,
                                            contentDescription = "Open creator Facebook profile",
                                            testTag = "about_creator_facebook",
                                            reduceMotion = reduceMotion,
                                            onClick = {
                                                performTapVibration(context, haptics)
                                                openCreatorFacebookProfile(context)
                                            }
                                        )
                                        AboutSocialButton(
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

                                AboutFullDivider()

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AboutSectionLabel("SIGNATURE")
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(AboutBgBlack)
                                            .border(0.8.dp, AboutBorderSubtle, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.creator_abir_signature),
                                            contentDescription = "Handwritten personal signature of Abir Sarker",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth(0.60f)
                                                .aspectRatio(SIGNATURE_ASPECT_RATIO)
                                                .testTag("about_personal_signature")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Application Details
                item(key = "about_card_technical") {
                    AboutSectionReveal(
                        revealed = reduceMotion || (contentRevealed && revealedCards["about_card_technical"] == true),
                        delayMillis = 0,
                        reduceMotion = reduceMotion
                    ) {
                        AboutDarkCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                                    AboutSectionLabel("APPLICATION DETAILS")
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                AboutInfoRow(label = "App Version", value = "v${BuildConfig.VERSION_NAME}")
                                AboutInsetDivider()
                                AboutInfoRow(label = "Build Number", value = BuildConfig.VERSION_CODE.toString())
                                AboutInsetDivider()
                                AboutInfoRow(label = "Package Name", value = BuildConfig.APPLICATION_ID)
                                AboutInsetDivider()
                                AboutInfoRow(
                                    label = "Media Engine",
                                    value = "Media3 ExoPlayer & FFmpeg (${settings.defaultNetworkEngine.label})"
                                )
                                AboutInsetDivider()
                                AboutInfoRow(label = "Copyright", value = "© 2026 Abir Sarker")
                            }
                        }
                    }
                }

                // 5. Additional Information (all functional)
                item(key = "about_card_links") {
                    AboutSectionReveal(
                        revealed = reduceMotion || (contentRevealed && revealedCards["about_card_links"] == true),
                        delayMillis = 0,
                        reduceMotion = reduceMotion
                    ) {
                        AboutDarkCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                                ) {
                                    AboutSectionLabel("ADDITIONAL INFORMATION")
                                }
                                AboutActionRow(
                                    icon = AbirIcons.Security,
                                    title = "Privacy Policy",
                                    testTag = "about_link_privacy",
                                    onClick = {
                                        performTapVibration(context, haptics)
                                        activeLegalTopic = AboutLegalTopic.PRIVACY_POLICY
                                    }
                                )
                                AboutInsetDivider()
                                AboutActionRow(
                                    icon = AbirIcons.InfoOutline,
                                    title = "Terms & Conditions",
                                    testTag = "about_link_terms",
                                    onClick = {
                                        performTapVibration(context, haptics)
                                        activeLegalTopic = AboutLegalTopic.TERMS
                                    }
                                )
                                AboutInsetDivider()
                                AboutActionRow(
                                    icon = AbirIcons.Info,
                                    title = "Open Source Licenses",
                                    testTag = "about_link_licenses",
                                    onClick = {
                                        performTapVibration(context, haptics)
                                        activeLegalTopic = AboutLegalTopic.OPEN_SOURCE
                                    }
                                )
                                AboutInsetDivider()
                                AboutActionRow(
                                    icon = AbirIcons.Gmail,
                                    title = "Contact Developer",
                                    subtitle = CREATOR_EMAIL_ADDRESS,
                                    testTag = "about_link_contact",
                                    onClick = {
                                        performTapVibration(context, haptics)
                                        openCreatorEmailCompose(context)
                                    }
                                )
                            }
                        }
                    }
                }

                // Footer
                item(key = "about_card_footer") {
                    AboutSectionReveal(
                        revealed = reduceMotion || (contentRevealed && revealedCards["about_card_footer"] == true),
                        delayMillis = 0,
                        reduceMotion = reduceMotion
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "ABIR PLAYER",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = AboutTextPrimary,
                                letterSpacing = 1.6.sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Designed & Developed by Abir Sarker",
                                style = MaterialTheme.typography.bodySmall,
                                color = AboutTextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "© 2026 All Rights Reserved.",
                                style = MaterialTheme.typography.labelSmall,
                                color = AboutTextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Standalone fallback intro (used when AboutScreenContent is invoked directly without SettingsScreen)
        if (showStandaloneIntro) {
            AboutLogoIntro(
                onRevealContent = { localContentRevealed = true },
                onFinished = { localIntroFinished = true }
            )
        }

        activeLegalTopic?.let { topic ->
            AboutLegalDialog(
                topic = topic,
                onDismiss = { activeLegalTopic = null },
                onContactDeveloper = { openCreatorEmailCompose(context) }
            )
        }
    }
}

@Composable
private fun AboutSectionReveal(
    revealed: Boolean,
    delayMillis: Int,
    reduceMotion: Boolean,
    content: @Composable () -> Unit
) {
    val startOffsetPx = with(LocalDensity.current) { 16.dp.toPx() }
    val alphaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val offsetAnim = remember { Animatable(if (reduceMotion) 0f else startOffsetPx) }

    LaunchedEffect(revealed, reduceMotion) {
        if (reduceMotion) {
            alphaAnim.snapTo(1f)
            offsetAnim.snapTo(0f)
        } else if (revealed && alphaAnim.value < 0.99f) {
            if (delayMillis > 0 && alphaAnim.value < 0.05f) {
                delay(delayMillis.toLong())
            }
            launch {
                alphaAnim.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
            }
            launch {
                offsetAnim.animateTo(0f, tween(durationMillis = 380, easing = FastOutSlowInEasing))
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

@Composable
private fun AboutDarkCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AboutCardSurface)
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.12f),
                        Color.White.copy(alpha = 0.04f)
                    )
                ),
                shape = shape
            ),
        content = content
    )
}

@Composable
private fun AboutSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.4.sp,
        color = AboutTextMuted
    )
}

@Composable
private fun AboutFeatureTile(
    feature: AboutFeatureSpec,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(AboutTileSurface)
            .border(0.8.dp, AboutBorderSubtle, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = feature.icon,
            contentDescription = null,
            tint = AboutAccentCyan.copy(alpha = 0.90f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = feature.title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = AboutTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AboutSocialButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    reduceMotion: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .aboutPressScale(interaction, reduceMotion = reduceMotion, pressedScale = 0.90f)
            .clip(CircleShape)
            .background(AboutTileSurface)
            .border(0.9.dp, AboutBorderSubtle, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = AboutTextPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun AboutInfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = AboutTextSecondary,
            modifier = Modifier.weight(0.42f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = AboutTextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun AboutActionRow(
    icon: ImageVector,
    title: String,
    testTag: String,
    onClick: () -> Unit,
    subtitle: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AboutAccentCyan.copy(alpha = 0.85f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = AboutTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = AboutTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = AbirIcons.ChevronRight,
            contentDescription = null,
            tint = AboutTextMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun AboutFullDivider() {
    HorizontalDivider(thickness = 0.7.dp, color = AboutDividerSubtle)
}

@Composable
private fun AboutInsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 0.65.dp,
        color = AboutDividerSubtle
    )
}

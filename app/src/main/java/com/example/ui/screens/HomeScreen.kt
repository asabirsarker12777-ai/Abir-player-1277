package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.NetworkStreamEntity
import com.example.data.local.PlaybackProgressEntity
import com.example.model.AudioTrack
import com.example.model.PlaybackEngine
import com.example.model.StreamProtocol
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.BentoGradientTile
import com.example.ui.components.ConfirmDeleteGlassDialog
import com.example.ui.components.EditNetworkStreamDialog
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.FrostedCircleIconButton
import com.example.ui.components.GlassMenuOption
import com.example.ui.components.LiquidGlassActionDialog
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MainTab
import com.example.ui.components.accentGlowHalo
import com.example.ui.components.performMenuVibration
import com.example.ui.components.performTapVibration
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.components.springPressScale
import com.example.ui.theme.LocalAbirPalette
import kotlinx.coroutines.delay

private sealed interface HomeMenuTarget {
    data class RecentVideo(val progress: PlaybackProgressEntity) : HomeMenuTarget
    data class FavoriteTrack(val track: AudioTrack, val index: Int) : HomeMenuTarget
    data class RecentStream(val stream: NetworkStreamEntity) : HomeMenuTarget
}

private data class HomeHeroSlide(
    val id: String,
    val category: String,
    val title: String,
    val artworkUri: String?,
    val action: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    musicCount: Int,
    videoCount: Int,
    streamCount: Int,
    activeDownloadCount: Int = 0,
    isTabVisible: Boolean = true,
    isRefreshing: Boolean,
    recentVideos: List<PlaybackProgressEntity>,
    favoriteTracks: List<AudioTrack>,
    recentStreams: List<NetworkStreamEntity>,
    onToggleDarkWhite: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenVideoToAudio: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    onRefresh: () -> Unit,
    onPickAudioSaf: () -> Unit,
    onPickVideoSaf: () -> Unit,
    onResumeVideo: (PlaybackProgressEntity) -> Unit,
    onPlayFavorite: (List<AudioTrack>, Int) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onShareTrack: (AudioTrack) -> Unit,
    onPlayStream: (NetworkStreamEntity) -> Unit,
    onShareStream: (NetworkStreamEntity) -> Unit,
    onEditStream: (id: Long, name: String, url: String, engine: PlaybackEngine) -> String?,
    onDeleteStream: (Long) -> Unit,
    contentBottomPadding: Dp
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
    val pullState = rememberPullToRefreshState()

    var isLifecycleResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isLifecycleResumed = true
            else if (event == Lifecycle.Event.ON_PAUSE) isLifecycleResumed = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val isHeroVisible by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 }
    }
    val animateHero = isTabVisible && isHeroVisible && isLifecycleResumed

    var activeMenuTarget by remember { mutableStateOf<HomeMenuTarget?>(null) }
    var editingStream by remember { mutableStateOf<NetworkStreamEntity?>(null) }
    var deletingStream by remember { mutableStateOf<NetworkStreamEntity?>(null) }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                containerColor = palette.glassSurfaceElevated,
                color = palette.accent,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .nestedScroll(boundaryNestedScroll),
            contentPadding = PaddingValues(bottom = contentBottomPadding),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Full-Bleed Lyrically Hero Banner with auto-crossfade carousel, Ken Burns zoom & scroll parallax
            item {
                val heroSlides = remember(recentVideos, favoriteTracks, musicCount, videoCount, streamCount) {
                    buildList {
                        recentVideos.take(2).forEach { vid ->
                            add(
                                HomeHeroSlide(
                                    id = "vid_${vid.mediaUri}",
                                    category = "Continue Watching",
                                    title = vid.title,
                                    artworkUri = null,
                                    action = { onResumeVideo(vid) }
                                )
                            )
                        }
                        favoriteTracks.take(4).forEachIndexed { idx, track ->
                            add(
                                HomeHeroSlide(
                                    id = "fav_${track.uri}",
                                    category = track.artist,
                                    title = track.title,
                                    artworkUri = track.artworkUri,
                                    action = { onPlayFavorite(favoriteTracks, idx) }
                                )
                            )
                        }
                        if (isEmpty()) {
                            add(
                                HomeHeroSlide(
                                    id = "default_hero",
                                    category = "$musicCount songs • $videoCount videos • $streamCount streams",
                                    title = "ABIR PLAYER",
                                    artworkUri = null,
                                    action = { onNavigateTab(MainTab.MUSIC) }
                                )
                            )
                        }
                    }
                }
                var heroIndex by remember(heroSlides.size) { mutableIntStateOf(0) }
                LaunchedEffect(heroSlides.size, animateHero) {
                    if (heroSlides.size > 1 && animateHero) {
                        while (true) {
                            delay(5500L)
                            heroIndex = (heroIndex + 1) % heroSlides.size
                        }
                    }
                }
                val currentSlide = heroSlides[heroIndex.coerceIn(0, heroSlides.lastIndex)]

                val kenBurnsScale: Float
                val ambientGlowAlpha: Float
                if (animateHero) {
                    val heroInfinite = rememberInfiniteTransition(label = "heroMotion")
                    kenBurnsScale = heroInfinite.animateFloat(
                        initialValue = 1.0f,
                        targetValue = 1.07f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(6800, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "heroKenBurns"
                    ).value
                    ambientGlowAlpha = heroInfinite.animateFloat(
                        initialValue = 0.22f,
                        targetValue = 0.40f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(3600, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "featuredGlow"
                    ).value
                } else {
                    kenBurnsScale = 1.0f
                    ambientGlowAlpha = 0.28f
                }
                val parallaxY by remember {
                    derivedStateOf {
                        if (listState.firstVisibleItemIndex == 0) {
                            listState.firstVisibleItemScrollOffset * 0.42f
                        } else 0f
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(348.dp)
                        .clip(RoundedCornerShape(0.dp))
                ) {
                    val density = LocalDensity.current
                    val heroWidthPx = remember(maxWidth, density) {
                        with(density) { maxWidth.roundToPx() }.coerceIn(360, 1080)
                    }
                    val heroHeightPx = remember(maxHeight, density) {
                        with(density) { maxHeight.roundToPx() }.coerceIn(360, 960)
                    }
                    Crossfade(
                        targetState = currentSlide,
                        animationSpec = tween(750, easing = FastOutSlowInEasing),
                        label = "heroCrossfade"
                    ) { slide ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = kenBurnsScale
                                    scaleY = kenBurnsScale
                                    translationY = parallaxY
                                }
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_abir_app_logo),
                                contentDescription = "ABIR PLAYER Hero",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            val artUri = slide.artworkUri
                            if (!artUri.isNullOrBlank()) {
                                val heroArtRequest = remember(artUri, heroWidthPx, heroHeightPx) {
                                    ImageRequest.Builder(context)
                                        .data(artUri)
                                        .size(heroWidthPx, heroHeightPx)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .crossfade(true)
                                        .build()
                                }
                                AsyncImage(
                                    model = heroArtRequest,
                                    contentDescription = slide.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // Vertical ambient fade into theme background (AMOLED dark or Porcelain white)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = if (palette.isDark) {
                                        arrayOf(
                                            0.0f to Color.Black.copy(alpha = 0.30f),
                                            0.40f to Color.Black.copy(alpha = 0.36f),
                                            0.78f to palette.background.copy(alpha = 0.90f),
                                            1.0f to palette.background
                                        )
                                    } else {
                                        arrayOf(
                                            0.0f to palette.background.copy(alpha = 0.36f),
                                            0.40f to palette.background.copy(alpha = 0.48f),
                                            0.78f to palette.background.copy(alpha = 0.94f),
                                            1.0f to palette.background
                                        )
                                    }
                                )
                            )
                    )

                    // Floating Frosted Top Controls Bar (respecting status bar insets while hero bleeds full-bleed)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(if (palette.isDark) Color(0x8809090D) else Color(0xE0FFFFFF))
                                .border(
                                    0.95.dp,
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = if (palette.isDark) 0.36f else 0.95f),
                                            if (palette.isDark) Color.White.copy(alpha = 0.10f) else palette.glassBorder
                                        )
                                    ),
                                    CircleShape
                                )
                                .clickable {
                                    performTapVibration(context, haptics)
                                    onNavigateTab(MainTab.MUSIC)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_abir_app_logo),
                                contentDescription = "ABIR PLAYER",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                            )
                        }

                        val heroButtonBg = if (palette.isDark) Color(0x8809090D) else Color(0xE0FFFFFF)
                        val heroButtonTint = if (palette.isDark) Color.White else palette.textPrimary
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box {
                                FrostedCircleIconButton(
                                    icon = AbirIcons.Download,
                                    contentDescription = "Downloads",
                                    onClick = onOpenDownloads,
                                    tint = heroButtonTint,
                                    containerColor = heroButtonBg,
                                    modifier = Modifier.testTag("home_open_downloads")
                                )
                                if (activeDownloadCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-1).dp, y = 1.dp)
                                            .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent)
                                            .padding(horizontal = 4.dp)
                                            .testTag("home_downloads_badge"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (activeDownloadCount > 9) "9+" else activeDownloadCount.toString(),
                                            fontSize = 10.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.onAccent,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            FrostedCircleIconButton(
                                icon = if (palette.isDark) AbirIcons.LightMode else AbirIcons.DarkMode,
                                contentDescription = "Switch Theme",
                                onClick = onToggleDarkWhite,
                                tint = heroButtonTint,
                                containerColor = heroButtonBg,
                                modifier = Modifier.testTag("home_theme_toggle")
                            )
                            FrostedCircleIconButton(
                                icon = AbirIcons.Settings,
                                contentDescription = "Settings",
                                onClick = onOpenSettings,
                                tint = heroButtonTint,
                                containerColor = heroButtonBg,
                                modifier = Modifier.testTag("home_settings_button")
                            )
                        }
                    }

                    // Bottom-Left Hero Title & Translucent Liquid Glass Play Pill + Carousel Dots
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Crossfade(
                            targetState = currentSlide,
                            animationSpec = tween(550, easing = FastOutSlowInEasing),
                            label = "heroTextCrossfade"
                        ) { slide ->
                            Column {
                                Text(
                                    text = slide.category,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (palette.isDark) Color.White.copy(alpha = 0.80f) else palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = slide.title,
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Black,
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val playInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    performTapVibration(context, haptics)
                                    currentSlide.action()
                                },
                                interactionSource = playInteraction,
                                shape = RoundedCornerShape(16.dp),
                                color = if (palette.isDark) Color.White.copy(alpha = 0.14f) else palette.glassSurfaceElevated,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = if (palette.isDark) 0.45f else 0.95f),
                                            palette.accent.copy(alpha = if (palette.isDark) 0.35f else 0.32f)
                                        )
                                    )
                                ),
                                modifier = Modifier
                                    .accentGlowHalo(
                                        glowColor = palette.accentGlow,
                                        cornerRadius = 16.dp,
                                        spread = 4.dp
                                    )
                                    .springPressScale(playInteraction, pressedScale = 0.94f)
                                    .defaultMinSize(minHeight = 44.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AbirIcons.PlayArrow,
                                        contentDescription = "Play",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Play",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary
                                    )
                                }
                            }

                            if (heroSlides.size > 1) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    heroSlides.forEachIndexed { idx, _ ->
                                        val active = idx == heroIndex
                                        Box(
                                            modifier = Modifier
                                                .width(if (active) 16.dp else 6.dp)
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (active) palette.accent else palette.textSecondary.copy(alpha = 0.38f)
                                                )
                                                .clickable { heroIndex = idx }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Soft ambient light halo peeking below hero into the Featured Liquid Glass card
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(0.85f)
                            .height(24.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        palette.accent.copy(alpha = ambientGlowAlpha * 0.55f),
                                        Color(0xFF6D4AFF).copy(alpha = ambientGlowAlpha * 0.35f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
            }

            // Frosted Liquid Glass Featured Studio Banner
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    LiquidGlassCard(
                        cornerRadius = 24.dp,
                        highlighted = true,
                        gradientColors = if (palette.isDark) {
                            listOf(Color(0xBA171822), Color(0xCC09090E))
                        } else null,
                        borderAccentColor = palette.accent.copy(alpha = 0.45f),
                        onClick = onOpenVideoToAudio
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "FEATURED TOOL",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Video to Audio Studio",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Extract M4A or WAV • tap to convert",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .accentGlowHalo(
                                        glowColor = palette.accentGlow,
                                        cornerRadius = 25.dp,
                                        spread = 5.dp
                                    )
                                    .clip(CircleShape)
                                    .background(palette.accent)
                                    .testTag("home_open_video_to_audio"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AbirIcons.GraphicEq,
                                    contentDescription = "Open Video to Audio",
                                    tint = palette.onAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Lyrically 2x2 Bento Quick Hub
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BentoGradientTile(
                            title = "Music",
                            subtitle = "$musicCount tracks",
                            icon = AbirIcons.MusicNote,
                            gradientColors = listOf(Color(0xFFE11D48), Color(0xFF9F1239)),
                            onClick = { onNavigateTab(MainTab.MUSIC) },
                            modifier = Modifier.weight(1f)
                        )
                        BentoGradientTile(
                            title = "Videos",
                            subtitle = "$videoCount videos",
                            icon = AbirIcons.VideoLibrary,
                            gradientColors = listOf(Color(0xFF2563EB), Color(0xFF1E3A8A)),
                            onClick = { onNavigateTab(MainTab.VIDEOS) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BentoGradientTile(
                            title = "Network IPTV",
                            subtitle = "$streamCount streams",
                            icon = AbirIcons.Language,
                            gradientColors = listOf(Color(0xFF7C3AED), Color(0xFF4C1D95)),
                            onClick = { onNavigateTab(MainTab.NETWORK) },
                            modifier = Modifier.weight(1f)
                        )
                        BentoGradientTile(
                            title = "Open Media",
                            subtitle = "Audio & Video files",
                            icon = AbirIcons.FolderOpen,
                            gradientColors = listOf(Color(0xFF0D9488), Color(0xFF115E59)),
                            onClick = onPickVideoSaf,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_open_video_saf")
                        )
                    }
                }
            }

            // Quick Tools Pill Strip (Open Audio, Audio Output, Sleep Timer)
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "Quick Workspace",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        item(key = "quick_audio") {
                            QuickPillChip(
                                icon = AbirIcons.AudioFile,
                                label = "Open Audio",
                                onClick = onPickAudioSaf,
                                modifier = Modifier.testTag("home_open_audio_saf")
                            )
                        }
                        item(key = "quick_output") {
                            QuickPillChip(
                                icon = AbirIcons.Headphones,
                                label = "Audio Output",
                                onClick = onOpenAudioOutput,
                                modifier = Modifier.testTag("home_open_audio_output")
                            )
                        }
                        item(key = "quick_timer") {
                            QuickPillChip(
                                icon = AbirIcons.Timer,
                                label = "Sleep Timer",
                                onClick = onOpenSleepTimer,
                                modifier = Modifier.testTag("home_open_sleep_timer")
                            )
                        }
                    }
                }
            }

            // Continue Watching
            if (recentVideos.isNotEmpty()) {
                item(key = "continue_watching_section") {
                    Column {
                        Text(
                            text = "Continue Watching",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(recentVideos, key = { it.mediaUri }, contentType = { "recent_video" }) { progress ->
                                val ratio = remember(progress.positionMs, progress.durationMs) {
                                    if (progress.durationMs > 0L) {
                                        (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
                                    } else 0f
                                }
                                LiquidGlassCard(
                                    modifier = Modifier.width(224.dp),
                                    cornerRadius = 20.dp,
                                    onClick = { onResumeVideo(progress) },
                                    onLongClick = { activeMenuTarget = HomeMenuTarget.RecentVideo(progress) }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (palette.isDark) Color.White.copy(alpha = 0.14f)
                                                        else palette.accentContainer
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = AbirIcons.PlayArrow,
                                                    contentDescription = "Resume",
                                                    tint = palette.textPrimary
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = progress.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { activeMenuTarget = HomeMenuTarget.RecentVideo(progress) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = AbirIcons.MoreVert,
                                                    contentDescription = "More Options",
                                                    tint = palette.textSecondary
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                            color = palette.accent,
                                            trackColor = palette.textSecondary.copy(alpha = 0.18f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Picks / Favorites (Lyrically clean borderless song rows!)
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quick picks",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = palette.textPrimary
                        )
                        if (favoriteTracks.isNotEmpty()) {
                            Text(
                                text = "See all",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.textSecondary,
                                modifier = Modifier
                                    .clickable { onNavigateTab(MainTab.MUSIC) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (favoriteTracks.isEmpty()) {
                        EmptyStateGlassCard(
                            icon = AbirIcons.Favorite,
                            title = "No Favorites Yet",
                            actionLabel = "Browse Music",
                            onAction = { onNavigateTab(MainTab.MUSIC) }
                        )
                    } else {
                        val quickPicks = remember(favoriteTracks) { favoriteTracks.take(8) }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            quickPicks.forEachIndexed { idx, track ->
                                key(track.uri) {
                                val interactionSource = remember { MutableInteractionSource() }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .springPressScale(interactionSource, pressedScale = 0.98f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .combinedClickable(
                                            interactionSource = interactionSource,
                                            indication = androidx.compose.material3.ripple(),
                                            onClick = { onPlayFavorite(favoriteTracks, idx) },
                                            onLongClick = {
                                                performMenuVibration(context, haptics)
                                                activeMenuTarget = HomeMenuTarget.FavoriteTrack(track, idx)
                                            }
                                        )
                                        .padding(start = 4.dp, end = 2.dp, top = 7.dp, bottom = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ArtworkThumbnail(
                                        artworkUri = track.artworkUri,
                                        contentDescription = track.title,
                                        modifier = Modifier.size(52.dp),
                                        cornerRadius = 10.dp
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
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { activeMenuTarget = HomeMenuTarget.FavoriteTrack(track, idx) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = AbirIcons.MoreVert,
                                            contentDescription = "More Options",
                                            tint = palette.textSecondary
                                        )
                                    }
                                }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Streams (Clean Lyrically list style)
            if (recentStreams.isNotEmpty()) {
                item(key = "recent_streams_section") {
                    val topRecentStreams = remember(recentStreams) { recentStreams.take(4) }
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = "Recent Streams",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            topRecentStreams.forEach { stream ->
                                key(stream.id) {
                                val proto = remember(stream.protocol, stream.url) {
                                    runCatching { StreamProtocol.valueOf(stream.protocol) }
                                        .getOrDefault(StreamProtocol.detect(stream.url))
                                }
                                LiquidGlassCard(
                                    cornerRadius = 18.dp,
                                    onClick = { onPlayStream(stream) },
                                    onLongClick = { activeMenuTarget = HomeMenuTarget.RecentStream(stream) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(0xFF7C3AED), Color(0xFF2563EB))
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = AbirIcons.Language,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stream.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = proto.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                        IconButton(
                                            onClick = { activeMenuTarget = HomeMenuTarget.RecentStream(stream) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = AbirIcons.MoreVert,
                                                contentDescription = "More Options",
                                                tint = palette.textSecondary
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
    }

    when (val target = activeMenuTarget) {
        is HomeMenuTarget.RecentVideo -> {
            LiquidGlassActionDialog(
                title = target.progress.title,
                subtitle = "Continue Watching",
                headerIcon = AbirIcons.VideoLibrary,
                options = listOf(
                    GlassMenuOption(
                        label = "Resume Playback",
                        icon = AbirIcons.PlayArrow,
                        onClick = { onResumeVideo(target.progress) }
                    ),
                    GlassMenuOption(
                        label = "Open Videos Library",
                        icon = AbirIcons.Folder,
                        onClick = { onNavigateTab(MainTab.VIDEOS) }
                    )
                ),
                onDismiss = { activeMenuTarget = null }
            )
        }
        is HomeMenuTarget.FavoriteTrack -> {
            LiquidGlassActionDialog(
                title = target.track.title,
                subtitle = target.track.artist,
                artworkUri = target.track.artworkUri,
                options = listOf(
                    GlassMenuOption(
                        label = "Play Track",
                        icon = AbirIcons.PlayArrow,
                        onClick = { onPlayFavorite(favoriteTracks, target.index) }
                    ),
                    GlassMenuOption(
                        label = "Remove from Favorites",
                        icon = AbirIcons.FavoriteBorder,
                        onClick = { onToggleFavorite(target.track) }
                    ),
                    GlassMenuOption(
                        label = "Share",
                        icon = AbirIcons.Share,
                        onClick = { onShareTrack(target.track) }
                    )
                ),
                onDismiss = { activeMenuTarget = null }
            )
        }
        is HomeMenuTarget.RecentStream -> {
            LiquidGlassActionDialog(
                title = target.stream.name,
                subtitle = target.stream.url,
                headerIcon = AbirIcons.Language,
                options = listOf(
                    GlassMenuOption(
                        label = "Play Stream",
                        icon = AbirIcons.PlayArrow,
                        onClick = { onPlayStream(target.stream) }
                    ),
                    GlassMenuOption(
                        label = "Edit Stream Details",
                        icon = AbirIcons.Edit,
                        onClick = { editingStream = target.stream }
                    ),
                    GlassMenuOption(
                        label = "Share Link",
                        icon = AbirIcons.Share,
                        onClick = { onShareStream(target.stream) }
                    ),
                    GlassMenuOption(
                        label = "Delete Stream",
                        icon = AbirIcons.DeleteOutline,
                        isDestructive = true,
                        onClick = { deletingStream = target.stream }
                    )
                ),
                onDismiss = { activeMenuTarget = null }
            )
        }
        null -> {}
    }

    editingStream?.let { stream ->
        EditNetworkStreamDialog(
            stream = stream,
            onSave = { name, url, engine -> onEditStream(stream.id, name, url, engine) },
            onDismiss = { editingStream = null }
        )
    }

    deletingStream?.let { stream ->
        ConfirmDeleteGlassDialog(
            title = "Delete Stream",
            message = "Remove \"${stream.name}\" from saved/recent streams?",
            onConfirm = {
                onDeleteStream(stream.id)
                deletingStream = null
            },
            onDismiss = { deletingStream = null }
        )
    }
}

@Composable
private fun QuickPillChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .accentGlowHalo(
                glowColor = palette.accentGlow.copy(alpha = palette.accentGlow.alpha * 0.65f),
                cornerRadius = 22.dp,
                spread = 3.dp
            )
            .springPressScale(interactionSource, pressedScale = 0.94f)
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.glassSurfaceElevated,
                        palette.glassSurface
                    )
                )
            )
            .border(
                width = 0.95.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (palette.isDark) 0.36f else 0.95f),
                        palette.accent.copy(alpha = if (palette.isDark) 0.24f else 0.20f)
                    )
                ),
                shape = shape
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
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1
            )
        }
    }
}

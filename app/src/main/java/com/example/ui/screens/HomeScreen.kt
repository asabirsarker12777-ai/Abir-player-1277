package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.NetworkStreamEntity
import com.example.data.local.PlaybackProgressEntity
import com.example.model.AudioTrack
import com.example.model.StreamProtocol
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MainTab
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.theme.AbirOptionColors
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.theme.OptionGradientTint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    musicCount: Int,
    videoCount: Int,
    streamCount: Int,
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
    onPlayStream: (NetworkStreamEntity) -> Unit,
    contentBottomPadding: Dp
) {
    val palette = LocalAbirPalette.current
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
    val pullState = rememberPullToRefreshState()

    val musicTint = palette.optionTint(AbirOptionColors.MusicRose, AbirOptionColors.MusicPlum)
    val videoTint = palette.optionTint(AbirOptionColors.VideoBlue, AbirOptionColors.VideoCyan)
    val networkTint = palette.optionTint(AbirOptionColors.NetworkIndigo, AbirOptionColors.NetworkSky)
    val openAudioTint = palette.optionTint(AbirOptionColors.AudioFileEmerald, AbirOptionColors.AudioFileTeal)
    val openVideoTint = palette.optionTint(AbirOptionColors.VideoFileAmber, AbirOptionColors.VideoFileCoral)
    val downloadTint = palette.optionTint(AbirOptionColors.DownloadCyan, AbirOptionColors.DownloadIndigo)
    val outputTint = palette.optionTint(AbirOptionColors.OutputMagenta, AbirOptionColors.OutputViolet)
    val timerTint = palette.optionTint(AbirOptionColors.TimerGold, AbirOptionColors.TimerOrange)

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
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = contentBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar with App Name centered at Top Mid
            item {
                Box(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        onClick = onToggleDarkWhite,
                        shape = CircleShape,
                        color = palette.glassSurfaceElevated,
                        border = BorderStroke(1.dp, palette.glassBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.CenterStart)
                            .testTag("home_theme_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (palette.isDark) AbirIcons.LightMode else AbirIcons.DarkMode,
                                contentDescription = "Switch Theme",
                                tint = palette.accent
                            )
                        }
                    }

                    Text(
                        text = "ABIR PLAYER",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center)
                    )

                    Surface(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        color = palette.glassSurfaceElevated,
                        border = BorderStroke(1.dp, palette.glassBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.CenterEnd)
                            .testTag("home_settings_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AbirIcons.Settings,
                                contentDescription = "Settings",
                                tint = palette.accent
                            )
                        }
                    }
                }
            }

            // Library Tiles with per-option multi-color gradients
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeStatTile(
                        icon = AbirIcons.MusicNote,
                        title = "Music",
                        count = musicCount,
                        tint = musicTint,
                        secondaryAccent = AbirOptionColors.MusicPlum,
                        onClick = { onNavigateTab(MainTab.MUSIC) },
                        modifier = Modifier.weight(1f)
                    )
                    HomeStatTile(
                        icon = AbirIcons.VideoLibrary,
                        title = "Videos",
                        count = videoCount,
                        tint = videoTint,
                        secondaryAccent = AbirOptionColors.VideoCyan,
                        onClick = { onNavigateTab(MainTab.VIDEOS) },
                        modifier = Modifier.weight(1f)
                    )
                    HomeStatTile(
                        icon = AbirIcons.Language,
                        title = "Network",
                        count = streamCount,
                        tint = networkTint,
                        secondaryAccent = AbirOptionColors.NetworkSky,
                        onClick = { onNavigateTab(MainTab.NETWORK) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Quick Open with distinct gradients per option
            item {
                Text(
                    text = "Quick Open",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionGlassButton(
                        icon = AbirIcons.AudioFile,
                        label = "Open Audio",
                        tint = openAudioTint,
                        secondaryAccent = AbirOptionColors.AudioFileTeal,
                        onClick = onPickAudioSaf,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_open_audio_saf")
                    )
                    QuickActionGlassButton(
                        icon = AbirIcons.VideoFile,
                        label = "Open Video",
                        tint = openVideoTint,
                        secondaryAccent = AbirOptionColors.VideoFileCoral,
                        onClick = onPickVideoSaf,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_open_video_saf")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionGlassButton(
                        icon = AbirIcons.Download,
                        label = "Downloads",
                        tint = downloadTint,
                        secondaryAccent = AbirOptionColors.DownloadIndigo,
                        onClick = onOpenDownloads,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_open_downloads")
                    )
                    QuickActionGlassButton(
                        icon = AbirIcons.GraphicEq,
                        label = "Video to Audio",
                        tint = openAudioTint,
                        secondaryAccent = AbirOptionColors.AudioFileTeal,
                        onClick = onOpenVideoToAudio,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_open_video_to_audio")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionGlassButton(
                        icon = AbirIcons.Headphones,
                        label = "Audio Output",
                        tint = outputTint,
                        secondaryAccent = AbirOptionColors.OutputViolet,
                        onClick = onOpenAudioOutput,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_open_audio_output")
                    )
                    QuickActionGlassButton(
                        icon = AbirIcons.Timer,
                        label = "Sleep Timer",
                        tint = timerTint,
                        secondaryAccent = AbirOptionColors.TimerOrange,
                        onClick = onOpenSleepTimer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_open_sleep_timer")
                    )
                }
            }

            // Continue Watching
            if (recentVideos.isNotEmpty()) {
                item {
                    Text(
                        text = "Continue Watching",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentVideos, key = { it.mediaUri }) { progress ->
                            val ratio = if (progress.durationMs > 0L) {
                                (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            LiquidGlassCard(
                                modifier = Modifier.width(204.dp),
                                cornerRadius = 20.dp,
                                gradientColors = videoTint.gradientColors,
                                borderAccentColor = videoTint.accent,
                                onClick = { onResumeVideo(progress) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(AbirOptionColors.VideoBlue, AbirOptionColors.VideoCyan)
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = AbirIcons.PlayArrow,
                                                contentDescription = "Resume",
                                                tint = Color.White
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = progress.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        color = videoTint.accent,
                                        trackColor = palette.textSecondary.copy(alpha = 0.20f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Favorites
            item {
                Text(
                    text = "Favorites",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (favoriteTracks.isEmpty()) {
                    EmptyStateGlassCard(
                        icon = AbirIcons.Favorite,
                        title = "No Favorites Yet",
                        actionLabel = "Browse Music",
                        onAction = { onNavigateTab(MainTab.MUSIC) }
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(favoriteTracks.take(10), key = { it.uri }) { track ->
                            val idx = favoriteTracks.indexOf(track)
                            LiquidGlassCard(
                                modifier = Modifier.width(152.dp),
                                cornerRadius = 20.dp,
                                gradientColors = musicTint.gradientColors,
                                borderAccentColor = musicTint.accent,
                                onClick = { onPlayFavorite(favoriteTracks, idx) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    ArtworkThumbnail(
                                        artworkUri = track.artworkUri,
                                        contentDescription = track.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(100.dp),
                                        cornerRadius = 14.dp
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Streams
            if (recentStreams.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Streams",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        recentStreams.take(4).forEach { stream ->
                            val proto = runCatching { StreamProtocol.valueOf(stream.protocol) }
                                .getOrDefault(StreamProtocol.detect(stream.url))
                            LiquidGlassCard(
                                cornerRadius = 20.dp,
                                gradientColors = networkTint.gradientColors,
                                borderAccentColor = networkTint.accent,
                                onClick = { onPlayStream(stream) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(AbirOptionColors.NetworkIndigo, AbirOptionColors.NetworkSky)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = AbirIcons.Language,
                                            contentDescription = null,
                                            tint = Color.White
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = stream.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = networkTint.accent.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = proto.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = networkTint.accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
private fun HomeStatTile(
    icon: ImageVector,
    title: String,
    count: Int,
    tint: OptionGradientTint,
    secondaryAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        gradientColors = tint.gradientColors,
        borderAccentColor = tint.accent,
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(tint.accent, secondaryAccent))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = tint.accent
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickActionGlassButton(
    icon: ImageVector,
    label: String,
    tint: OptionGradientTint,
    secondaryAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    LiquidGlassCard(
        modifier = modifier.defaultMinSize(minHeight = 52.dp),
        cornerRadius = 18.dp,
        gradientColors = tint.gradientColors,
        borderAccentColor = tint.accent,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(tint.accent, secondaryAccent))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

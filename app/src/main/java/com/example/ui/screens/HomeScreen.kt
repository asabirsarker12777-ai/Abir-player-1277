package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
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
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration

@Composable
fun HomeScreen(
    musicCount: Int,
    videoCount: Int,
    streamCount: Int,
    recentVideos: List<PlaybackProgressEntity>,
    favoriteTracks: List<AudioTrack>,
    recentStreams: List<NetworkStreamEntity>,
    onToggleDarkWhite: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    onRequestMediaScan: () -> Unit,
    onPickAudioSaf: () -> Unit,
    onPickVideoSaf: () -> Unit,
    onResumeVideo: (PlaybackProgressEntity) -> Unit,
    onPlayFavorite: (List<AudioTrack>, Int) -> Unit,
    onPlayStream: (NetworkStreamEntity) -> Unit,
    contentBottomPadding: Dp
) {
    val palette = LocalAbirPalette.current
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()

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

        // Hero Liquid Glass Banner
        item {
            LiquidGlassCard(
                cornerRadius = 26.dp,
                highlighted = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_red_banner_1796217277632),
                        contentDescription = "ABIR PLAYER banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.82f),
                                        Color.Black.copy(alpha = 0.35f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_abir_red_logo_1796217276226),
                                contentDescription = "ABIR PLAYER Logo",
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            IconButton(
                                onClick = onRequestMediaScan,
                                modifier = Modifier.testTag("home_scan_media_button")
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Refresh,
                                    contentDescription = "Scan Media",
                                    tint = palette.accent
                                )
                            }
                        }

                        Text(
                            text = "Media Hub",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Library Tiles (no details under option names)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeStatTile(
                    icon = AbirIcons.MusicNote,
                    title = "Music",
                    count = musicCount,
                    onClick = { onNavigateTab(MainTab.MUSIC) },
                    modifier = Modifier.weight(1f)
                )
                HomeStatTile(
                    icon = AbirIcons.VideoLibrary,
                    title = "Videos",
                    count = videoCount,
                    onClick = { onNavigateTab(MainTab.VIDEOS) },
                    modifier = Modifier.weight(1f)
                )
                HomeStatTile(
                    icon = AbirIcons.Language,
                    title = "Network",
                    count = streamCount,
                    onClick = { onNavigateTab(MainTab.NETWORK) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Open
        item {
            Text(
                text = "Quick Open",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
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
                    onClick = onPickAudioSaf,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_open_audio_saf")
                )
                QuickActionGlassButton(
                    icon = AbirIcons.VideoFile,
                    label = "Open Video",
                    onClick = onPickVideoSaf,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_open_video_saf")
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            QuickActionGlassButton(
                icon = AbirIcons.Download,
                label = "Downloads",
                onClick = onOpenDownloads,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_open_downloads")
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionGlassButton(
                    icon = AbirIcons.Headphones,
                    label = "Audio Output",
                    onClick = onOpenAudioOutput,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_open_audio_output")
                )
                QuickActionGlassButton(
                    icon = AbirIcons.Timer,
                    label = "Sleep Timer",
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
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentVideos, key = { it.mediaUri }) { progress ->
                        val ratio = if (progress.durationMs > 0L) {
                            (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        LiquidGlassCard(
                            modifier = Modifier.width(200.dp),
                            cornerRadius = 20.dp,
                            onClick = { onResumeVideo(progress) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(palette.accentGlow),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = AbirIcons.PlayArrow,
                                            contentDescription = "Resume",
                                            tint = palette.accent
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
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = palette.accent,
                                    trackColor = palette.textSecondary.copy(alpha = 0.16f)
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
                fontWeight = FontWeight.Bold,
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
                                    fontWeight = FontWeight.Bold,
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
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recentStreams.take(4).forEach { stream ->
                        val proto = runCatching { StreamProtocol.valueOf(stream.protocol) }
                            .getOrDefault(StreamProtocol.detect(stream.url))
                        LiquidGlassCard(
                            cornerRadius = 20.dp,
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
                                        .background(palette.accentGlow),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AbirIcons.Language,
                                        contentDescription = null,
                                        tint = palette.accent
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stream.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.accentGlow
                                ) {
                                    Text(
                                        text = proto.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accent,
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

@Composable
private fun HomeStatTile(
    icon: ImageVector,
    title: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 20.dp,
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
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.accentGlow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.accent
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.accent,
                modifier = Modifier.size(20.dp)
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

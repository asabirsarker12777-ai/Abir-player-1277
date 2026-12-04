package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AudioPlaybackState
import com.example.ui.theme.LocalAbirPalette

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

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    highlighted: Boolean = false,
    gradientColors: List<Color>? = null,
    borderAccentColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAbirPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedAccent = borderAccentColor ?: palette.accent
    val borderBrush = Brush.verticalGradient(
        colors = if (borderAccentColor != null) {
            listOf(
                resolvedAccent.copy(alpha = 0.78f),
                palette.glassHighlight.copy(alpha = 0.45f),
                resolvedAccent.copy(alpha = 0.45f)
            )
        } else if (highlighted) {
            listOf(
                palette.accent.copy(alpha = 0.85f),
                palette.glassHighlight.copy(alpha = 0.45f),
                palette.glassBorderAccent
            )
        } else {
            listOf(
                palette.glassHighlight,
                palette.glassBorder,
                palette.glassHighlight.copy(alpha = 0.24f)
            )
        }
    )
    val bgBrush = Brush.linearGradient(
        colors = when {
            !gradientColors.isNullOrEmpty() -> gradientColors
            highlighted -> listOf(
                palette.accentContainer.copy(alpha = (palette.accentContainer.alpha + 0.10f).coerceAtMost(0.50f)),
                palette.glassSurfaceElevated,
                palette.glassSurface
            )
            else -> listOf(
                palette.glassSurfaceElevated,
                palette.glassSurface
            )
        }
    )

    val cardModifier = modifier
        .clip(shape)
        .background(bgBrush)
        .border(1.1.dp, borderBrush, shape)
        .let { base ->
            if (onClick != null) base.clickable(onClick = onClick) else base
        }

    Column(modifier = cardModifier, content = content)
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
    val shape = RoundedCornerShape(18.dp)
    val borderBrush = Brush.verticalGradient(
        colors = if (selected) {
            listOf(palette.accent.copy(alpha = 0.9f), palette.glassBorderAccent)
        } else {
            listOf(palette.glassHighlight.copy(alpha = 0.7f), palette.glassBorder)
        }
    )
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) palette.accentContainer else palette.glassSurfaceElevated,
        border = BorderStroke(1.dp, borderBrush),
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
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
                fontWeight = FontWeight.ExtraBold,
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
            .background(palette.background)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_abir_red_logo_1796217276226),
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
                        .crossfade(false)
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
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val shape = RoundedCornerShape(28.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(palette.glassSurfaceElevated, palette.navBarBottomTint)
                    )
                )
                .border(1.2.dp, Brush.verticalGradient(listOf(palette.glassHighlight, palette.glassBorder)), shape)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (isSelected) palette.accentGlow else Color.Transparent)
                        .combinedClickable(
                            onClick = { onSelectTab(tab) },
                            onLongClick = if (tab == MainTab.HOME) {
                                {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPressHome()
                                }
                            } else {
                                null
                            }
                        )
                        .padding(vertical = 8.dp)
                        .testTag(tab.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (isSelected) palette.accent else palette.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isSelected) palette.accent else palette.textSecondary,
                            maxLines = 1
                        )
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
            .padding(horizontal = 16.dp)
            .testTag("audio_mini_player"),
        cornerRadius = 22.dp,
        highlighted = true,
        onClick = onExpand
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        style = MaterialTheme.typography.bodyMedium,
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
                        .size(48.dp)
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
                Spacer(modifier = Modifier.width(4.dp))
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
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grant_media_permission_button")
                ) {
                    Text("Scan Device", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onPickWithSaf,
                    border = BorderStroke(1.dp, palette.glassBorder),
                    modifier = Modifier
                        .weight(1f)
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
    LiquidGlassCard(modifier = modifier.fillMaxWidth()) {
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
                    .background(palette.accentGlow),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    )
                ) {
                    Text(actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

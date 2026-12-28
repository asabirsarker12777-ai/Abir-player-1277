package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.download.YoutubeExtractor
import com.example.model.DownloadMediaType
import com.example.model.DownloadOption
import com.example.model.InspectedMediaInfo
import com.example.ui.components.AbirGlassStrength
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.EnableNativeDialogBlur
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.TrackGlassOverlayBackdrop
import com.example.ui.components.abirGlass
import com.example.ui.components.glassDialogScrimColor
import com.example.ui.components.glassDialogSecondaryTextColor
import com.example.ui.components.liquidGlassTopSheen
import com.example.ui.components.rememberReduceMotionEnabled
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatFileSize
import kotlinx.coroutines.launch
import java.util.Locale

private val SheetTopCornerShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
private val OptionRowShape = RoundedCornerShape(16.dp)
private val BITRATE_SHORT_REGEX = Regex("""(\d+)\s*kbps""", RegexOption.IGNORE_CASE)
private val RESOLUTION_SHORT_REGEX = Regex("""^(\d{3,4})p$""", RegexOption.IGNORE_CASE)

/**
 * Bottom-sheet glassmorphism popup displayed after fetching media formats.
 * Presents Music (audio) options on top and Video options below with radio selection
 * and a fixed bottom DOWNLOAD button, matching Abir Player's Dark/White glass theme.
 */
@Composable
internal fun DownloadFormatBottomSheet(
    info: InspectedMediaInfo,
    initialPreferVideo: Boolean,
    isStartingDownload: Boolean,
    inspectError: String?,
    onStartDownload: (InspectedMediaInfo, DownloadOption) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val isDark = palette.isDark
    val reduceMotion = rememberReduceMotionEnabled()
    val secondaryColor = glassDialogSecondaryTextColor(isDark)
    val accentLum = 0.299f * palette.accent.red + 0.587f * palette.accent.green + 0.114f * palette.accent.blue
    val effectiveAccent = if (isDark && accentLum < 0.35f) Color.White else palette.accent

    val audioOptions = remember(info.options) {
        info.options.filter { it.mediaType == DownloadMediaType.AUDIO }
    }
    val videoOptions = remember(info.options) {
        info.options.filter { it.mediaType != DownloadMediaType.AUDIO }
    }

    var selectedOptionId by remember(info.originalUrl) {
        val defaultOption = when {
            initialPreferVideo && videoOptions.isNotEmpty() -> pickDefaultVideoOption(videoOptions)
            !initialPreferVideo && audioOptions.isNotEmpty() -> audioOptions.first()
            videoOptions.isNotEmpty() -> pickDefaultVideoOption(videoOptions)
            else -> audioOptions.firstOrNull()
        }
        mutableStateOf(defaultOption?.id)
    }

    var selectedAudioTrackId by remember(info.originalUrl) {
        mutableStateOf(
            info.audioTracks.firstOrNull { it.isOriginal }?.id
                ?: info.audioTracks.firstOrNull()?.id
        )
    }

    val baseSelectedOption = remember(info.options, selectedOptionId) {
        info.options.firstOrNull { it.id == selectedOptionId }
            ?: videoOptions.firstOrNull()
            ?: audioOptions.firstOrNull()
    }
    val isVideoSelected = baseSelectedOption != null && baseSelectedOption.mediaType != DownloadMediaType.AUDIO
    val selectedAudioTrack = remember(info.audioTracks, selectedAudioTrackId) {
        if (info.audioTracks.size > 1) {
            info.audioTracks.firstOrNull { it.id == selectedAudioTrackId }
                ?: info.audioTracks.firstOrNull { it.isOriginal }
                ?: info.audioTracks.firstOrNull()
        } else null
    }
    val resolvedDownloadOption = remember(baseSelectedOption, selectedAudioTrack, info.audioTracks.size, isVideoSelected) {
        when {
            baseSelectedOption == null -> null
            isVideoSelected && info.audioTracks.size > 1 && selectedAudioTrack != null ->
                YoutubeExtractor.applySelectedAudioTrack(baseSelectedOption, selectedAudioTrack)
            else -> baseSelectedOption
        }
    }

    TrackGlassOverlayBackdrop()

    val density = LocalDensity.current
    val initialOffsetPx = remember(density) { with(density) { 420.dp.toPx() } }
    val alphaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val slideYAnim = remember { Animatable(if (reduceMotion) 0f else initialOffsetPx) }

    LaunchedEffect(info.originalUrl, reduceMotion) {
        if (reduceMotion) {
            alphaAnim.snapTo(1f)
            slideYAnim.snapTo(0f)
        } else {
            launch {
                alphaAnim.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
            }
            launch {
                slideYAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    val scrollState = rememberScrollState()
    val canScrollDown by remember {
        derivedStateOf { scrollState.value < scrollState.maxValue }
    }

    val panelBgBrush = remember(isDark) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.14f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.88f),
                    Color.White.copy(alpha = 0.74f)
                )
            }
        )
    }
    val panelBorderBrush = remember(isDark, effectiveAccent) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.58f else 0.96f),
                effectiveAccent.copy(alpha = if (isDark) 0.34f else 0.22f),
                Color.White.copy(alpha = if (isDark) 0.18f else 0.60f)
            )
        )
    }
    val dividerColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        EnableNativeDialogBlur(blurRadiusDp = 18.dp)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(glassDialogScrimColor(isDark, alphaAnim.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            val sheetMaxHeight = maxHeight * 0.86f

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .heightIn(max = sheetMaxHeight)
                    .graphicsLayer {
                        translationY = slideYAnim.value
                        alpha = alphaAnim.value.coerceIn(0f, 1f)
                    }
                    .shadow(
                        elevation = if (isDark) 22.dp else 16.dp,
                        shape = SheetTopCornerShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.14f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.28f else 0.12f)
                    )
                    .clip(SheetTopCornerShape)
                    .background(panelBgBrush)
                    .liquidGlassTopSheen(
                        cornerRadius = 30.dp,
                        alpha = if (isDark) 0.50f else 0.96f,
                        strokeWidth = 1.dp
                    )
                    .border(1.1.dp, panelBorderBrush, SheetTopCornerShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("download_format_bottom_sheet")
            ) {
                // Drag handle indicator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDark) Color.White.copy(alpha = 0.34f)
                                else Color.Black.copy(alpha = 0.18f)
                            )
                    )
                }

                // Media preview header (thumbnail with duration badge, title, author, close)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(106.dp)
                            .height(66.dp)
                    ) {
                        ArtworkThumbnail(
                            artworkUri = info.thumbnailUrl,
                            contentDescription = info.title,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 14.dp,
                            decodeSizeDp = 120.dp
                        )
                        info.durationLabel?.takeIf { it.isNotBlank() }?.let { duration ->
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = duration,
                                    fontSize = 10.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = info.title,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color.White else palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (info.author.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = info.author,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = secondaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    GlassCircleIconButton(
                        icon = AbirIcons.Close,
                        contentDescription = "Close",
                        tint = if (isDark) Color.White.copy(alpha = 0.85f) else palette.textPrimary,
                        onClick = onDismiss,
                        testTag = "downloads_clear_inspected_button",
                        visualSize = 34.dp,
                        iconSize = 18.dp,
                        strength = AbirGlassStrength.Soft
                    )
                }

                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = dividerColor,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )

                // Scrollable Music + Video sections
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        // MUSIC (AUDIO) SECTION - TOP
                        SheetSectionHeader(
                            icon = AbirIcons.MusicNote,
                            title = "Music",
                            accentColor = effectiveAccent,
                            isDark = isDark
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        if (audioOptions.isEmpty()) {
                            Text(
                                text = "No audio-only formats found for this link.",
                                fontSize = 13.sp,
                                color = secondaryColor,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("downloads_no_audio_formats")
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                audioOptions.forEach { opt ->
                                    val selected = opt.id == baseSelectedOption?.id
                                    DownloadFormatRadioRow(
                                        qualityLabel = formatShortAudioQuality(opt),
                                        formatLabel = normalizeFormatLabel(opt.ext).uppercase(Locale.US),
                                        sizeLabel = if (opt.sizeBytes > 0L) formatFileSize(opt.sizeBytes) else "—",
                                        selected = selected,
                                        accentColor = effectiveAccent,
                                        isDark = isDark,
                                        secondaryColor = secondaryColor,
                                        onClick = { selectedOptionId = opt.id },
                                        testTag = "download_option_${opt.id}"
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(
                            thickness = 0.8.dp,
                            color = dividerColor,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // VIDEO SECTION - BOTTOM
                        SheetSectionHeader(
                            icon = AbirIcons.VideoFile,
                            title = "Video",
                            accentColor = effectiveAccent,
                            isDark = isDark
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        if (videoOptions.isEmpty()) {
                            Text(
                                text = "No video formats found for this link.",
                                fontSize = 13.sp,
                                color = secondaryColor,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("downloads_no_video_formats")
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                videoOptions.forEach { opt ->
                                    val selected = opt.id == baseSelectedOption?.id
                                    DownloadFormatRadioRow(
                                        qualityLabel = formatShortVideoResolution(opt),
                                        formatLabel = normalizeFormatLabel(opt.ext).uppercase(Locale.US),
                                        sizeLabel = if (opt.sizeBytes > 0L) formatFileSize(opt.sizeBytes) else "—",
                                        selected = selected,
                                        accentColor = effectiveAccent,
                                        isDark = isDark,
                                        secondaryColor = secondaryColor,
                                        onClick = { selectedOptionId = opt.id },
                                        testTag = "download_option_${opt.id}"
                                    )
                                }
                            }
                        }

                        // Multi-language audio track selector for videos when available
                        if (info.audioTracks.size > 1 && videoOptions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Audio Language",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = secondaryColor,
                                modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                items(info.audioTracks, key = { it.id }) { track ->
                                    LiquidGlassChip(
                                        label = track.label,
                                        selected = track.id == selectedAudioTrack?.id,
                                        icon = AbirIcons.Headphones,
                                        onClick = { selectedAudioTrackId = track.id },
                                        modifier = Modifier.testTag("download_audio_track_${track.id}")
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    // Subtle bottom scroll cue when more formats lie below
                    androidx.compose.animation.AnimatedVisibility(
                        visible = canScrollDown,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDark) Color.Black.copy(alpha = 0.34f)
                                    else Color.White.copy(alpha = 0.85f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AbirIcons.KeyboardArrowDown,
                                contentDescription = "More formats below",
                                tint = secondaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Fixed bottom footer with optional error + DOWNLOAD CTA
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp)
                ) {
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = dividerColor,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    inspectError?.takeIf { it.isNotBlank() }?.let { err ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .abirGlass(
                                    shape = RoundedCornerShape(14.dp),
                                    strength = AbirGlassStrength.Soft,
                                    isDark = isDark,
                                    accentTint = ErrorCoral,
                                    accentFillAlpha = if (isDark) 0.16f else 0.10f,
                                    borderTint = ErrorCoral.copy(alpha = 0.65f)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AbirIcons.ErrorOutline,
                                contentDescription = "Error",
                                tint = ErrorCoral,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = err,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = ErrorCoral,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (resolvedDownloadOption != null) {
                        val selectedSummary = buildString {
                            append(if (isVideoSelected) "Video" else "Music")
                            append(" • ")
                            append(
                                if (isVideoSelected) formatShortVideoResolution(resolvedDownloadOption)
                                else formatShortAudioQuality(resolvedDownloadOption)
                            )
                            append(" ")
                            append(normalizeFormatLabel(resolvedDownloadOption.ext).uppercase(Locale.US))
                            if (resolvedDownloadOption.sizeBytes > 0L) {
                                append(" • ")
                                append(formatFileSize(resolvedDownloadOption.sizeBytes))
                            }
                        }
                        Text(
                            text = selectedSummary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = secondaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        )
                    }

                    GradientAccentCapsuleButton(
                        label = if (isStartingDownload) "STARTING DOWNLOAD..." else "DOWNLOAD",
                        icon = if (isStartingDownload) null else AbirIcons.Download,
                        loading = isStartingDownload,
                        enabled = !isStartingDownload && resolvedDownloadOption != null,
                        onClick = {
                            resolvedDownloadOption?.let { opt ->
                                onStartDownload(info, opt)
                            }
                        },
                        testTag = "downloads_start_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetSectionHeader(
    icon: ImageVector,
    title: String,
    accentColor: Color,
    isDark: Boolean
) {
    val palette = LocalAbirPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = if (isDark) 0.22f else 0.14f))
                .border(
                    width = 0.8.dp,
                    color = accentColor.copy(alpha = if (isDark) 0.48f else 0.36f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color.White else palette.textPrimary
        )
    }
}

@Composable
private fun DownloadFormatRadioRow(
    qualityLabel: String,
    formatLabel: String,
    sizeLabel: String,
    selected: Boolean,
    accentColor: Color,
    isDark: Boolean,
    secondaryColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalAbirPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val rowBg = if (selected) {
        Brush.horizontalGradient(
            listOf(
                accentColor.copy(alpha = if (isDark) 0.24f else 0.15f),
                accentColor.copy(alpha = if (isDark) 0.10f else 0.06f)
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.06f else 0.34f),
                Color.White.copy(alpha = if (isDark) 0.03f else 0.20f)
            )
        )
    }
    val rowBorder = if (selected) {
        accentColor.copy(alpha = if (isDark) 0.72f else 0.56f)
    } else {
        Color.White.copy(alpha = if (isDark) 0.12f else 0.50f)
    }

    val primaryTextColor = when {
        selected -> accentColor
        isDark -> Color.White
        else -> palette.textPrimary
    }
    val metaTextColor = if (selected) accentColor else secondaryColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(OptionRowShape)
            .background(rowBg)
            .border(width = if (selected) 1.dp else 0.7.dp, color = rowBorder, shape = OptionRowShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = accentColor),
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Glass radio circle matching screenshot
        Box(
            modifier = Modifier
                .size(21.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 2.dp else 1.6.dp,
                    color = if (selected) accentColor else secondaryColor.copy(alpha = 0.65f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = qualityLabel,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = primaryTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.2f)
        )

        Text(
            text = formatLabel,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = metaTextColor,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 56.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = sizeLabel,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = metaTextColor,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 76.dp)
        )
    }
}

private fun pickDefaultVideoOption(videoOptions: List<DownloadOption>): DownloadOption {
    // Prefer 360p/480p as a balanced default if available, otherwise fall back to first video option
    return videoOptions.firstOrNull { opt ->
        val label = videoResolutionLabel(opt).lowercase(Locale.US)
        label == "360p"
    } ?: videoOptions.firstOrNull { opt ->
        val label = videoResolutionLabel(opt).lowercase(Locale.US)
        label == "480p"
    } ?: videoOptions.first()
}

private fun formatShortAudioQuality(option: DownloadOption): String {
    val bitrateMatch = BITRATE_SHORT_REGEX.find(option.label)
    if (bitrateMatch != null) {
        return "${bitrateMatch.groupValues[1]}K"
    }
    return audioQualityLabel(option)
}

private fun formatShortVideoResolution(option: DownloadOption): String {
    val raw = videoResolutionLabel(option)
    val upper = raw.uppercase(Locale.US)
    val resMatch = RESOLUTION_SHORT_REGEX.find(raw)
    if (resMatch != null) {
        val height = resMatch.groupValues[1].toIntOrNull() ?: return upper
        return when {
            height >= 2160 -> "4K HD"
            height >= 1440 -> "2K HD"
            height >= 720 -> "${height}P HD"
            else -> "${height}P"
        }
    }
    return when {
        upper == "4K" -> "4K HD"
        upper == "2K" -> "2K HD"
        upper == "8K" -> "8K HD"
        else -> upper
    }
}

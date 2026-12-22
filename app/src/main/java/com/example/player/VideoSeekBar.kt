package com.example.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.components.AbirJointSeekBar
import com.example.ui.components.resolveJointSeekBarColors

/**
 * Color contract for the video timeline / seek bar delegated to the shared
 * three-part AbirJointSeekBar used identically across Music and Video Players.
 */
@Immutable
data class VideoTimelineColors(
    val activeTrack: Color,
    val inactiveTrack: Color,
    val trackStroke: Color,
    val thumbFill: Color,
    val thumbStroke: Color,
    val thumbCore: Color
)

/**
 * Computes theme-adaptive seek bar colors matching the unified three-part timeline:
 * - Dark Mode: crisp light/white contrasting stroke, light played track, light thumb.
 * - White Mode: crisp dark contrasting stroke, dark played track, dark thumb.
 */
fun resolveVideoTimelineColors(
    isDark: Boolean,
    accentColor: Color
): VideoTimelineColors {
    val joint = resolveJointSeekBarColors(
        isDark = isDark,
        accentColor = accentColor,
        forceContrastOverVideo = true
    )
    return VideoTimelineColors(
        activeTrack = joint.playedTrack,
        inactiveTrack = joint.remainingTrack,
        trackStroke = joint.trackStroke,
        thumbFill = joint.thumbFill,
        thumbStroke = joint.thumbStroke,
        thumbCore = joint.thumbStroke
    )
}

/**
 * Video player timeline delegating directly to the shared reusable three-part
 * [AbirJointSeekBar] so Music Player and Video Player share identical thumb design,
 * track thickness, corner radius, animation physics, drag behavior, and theme adaptation.
 */
@Composable
fun StrokedVideoTimeline(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    bufferedValue: Float = valueRange.start,
    onValueChangeFinished: (() -> Unit)? = null
) {
    AbirJointSeekBar(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        enabled = enabled,
        bufferedValue = bufferedValue,
        onValueChangeFinished = onValueChangeFinished,
        forceContrastOverVideo = true,
        forceDarkOverlayColors = true,
        barTestTag = "video_seek_bar",
        trackTestTag = "video_seek_track",
        thumbTestTag = "video_seek_thumb",
        semanticsDescription = "Video playback timeline",
        modifier = modifier
    )
}

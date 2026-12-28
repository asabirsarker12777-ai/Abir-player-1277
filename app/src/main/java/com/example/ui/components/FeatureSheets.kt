package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AudioOutputDevice
import com.example.model.AudioOutputType
import com.example.model.SleepTimerState
import com.example.model.SortField
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration

@Composable
fun SleepTimerDialog(
    state: SleepTimerState,
    onSelectMinutes: (Int) -> Unit,
    onSelectEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val presets = listOf(10, 15, 30, 45, 60)

    LiquidGlassDialogFrame(
        title = "Sleep Timer",
        headerIcon = AbirIcons.Timer,
        onDismiss = onDismiss,
        bottomButtons = {
            GlassDialogPillButton(
                text = "Close",
                onClick = onDismiss
            )
            if (state.isActive) {
                GlassDialogPillButton(
                    text = "Turn Off",
                    primary = true,
                    onClick = {
                        onCancelTimer()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("sleep_timer_cancel")
                )
            }
        }
    ) {
        if (state.isActive) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.accentContainer,
                border = BorderStroke(1.dp, palette.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .accentGlowHalo(palette.accentGlow, cornerRadius = 16.dp, spread = 4.dp)
            ) {
                Text(
                    text = if (state.stopAtEndOfTrack) {
                        "Active: End of Track"
                    } else {
                        "Remaining: ${formatDuration(state.remainingMs)}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }

        presets.forEach { mins ->
            GlassDialogOptionRow(
                onClick = {
                    onSelectMinutes(mins)
                    onDismiss()
                },
                modifier = Modifier.testTag("sleep_timer_${mins}m")
            ) {
                Icon(
                    imageVector = AbirIcons.Timer,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "$mins Minutes",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
        }

        GlassDialogOptionRow(
            selected = state.stopAtEndOfTrack,
            onClick = {
                onSelectEndOfTrack()
                onDismiss()
            },
            modifier = Modifier
                .accentGlowHalo(
                    glowColor = palette.accentGlow,
                    enabled = state.stopAtEndOfTrack,
                    cornerRadius = 18.dp,
                    spread = 4.dp
                )
                .testTag("sleep_timer_end_of_track")
        ) {
            Icon(
                imageVector = AbirIcons.MusicNote,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "End of Track",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }
    }
}

@Composable
fun AudioOutputDialog(
    devices: List<AudioOutputDevice>,
    selectedDeviceId: Int?,
    onSelectDevice: (AudioOutputDevice) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current

    LiquidGlassDialogFrame(
        title = "Audio Output",
        headerIcon = AbirIcons.Headphones,
        headerTrailing = {
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = AbirIcons.Refresh,
                    contentDescription = "Refresh Audio Outputs",
                    tint = palette.accent
                )
            }
        },
        onDismiss = onDismiss,
        bottomButtons = {
            GlassDialogPillButton(
                text = "Close",
                onClick = onDismiss
            )
        }
    ) {
        devices.forEach { device ->
            val isSelected = (device.type == AudioOutputType.AUTO && selectedDeviceId == null) ||
                (device.id > 0 && device.id == selectedDeviceId)
            val icon = when (device.type) {
                AudioOutputType.SPEAKER -> AbirIcons.Speaker
                AudioOutputType.BLUETOOTH -> AbirIcons.Bluetooth
                AudioOutputType.WIRED -> AbirIcons.Headphones
                AudioOutputType.AUTO -> AbirIcons.VolumeUp
            }
            GlassDialogOptionRow(
                selected = isSelected,
                onClick = {
                    onSelectDevice(device)
                    onDismiss()
                },
                modifier = Modifier
                    .accentGlowHalo(
                        glowColor = palette.accentGlow,
                        enabled = isSelected,
                        cornerRadius = 18.dp,
                        spread = 4.dp
                    )
                    .testTag("audio_output_${device.type.name.lowercase()}")
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = device.name,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) palette.accent else palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isSelected) {
                    Icon(
                        imageVector = AbirIcons.Check,
                        contentDescription = "Selected",
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SortSelectorBar(
    selectedField: SortField,
    ascending: Boolean,
    onSelectSort: (SortField, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val dirInteraction = remember { MutableInteractionSource() }
    val dirShape = remember { RoundedCornerShape(14.dp) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(SortField.entries) { field ->
                val active = field == selectedField
                LiquidGlassChip(
                    label = field.label,
                    selected = active,
                    icon = if (active) AbirIcons.Sort else null,
                    onClick = {
                        if (active) {
                            onSelectSort(field, !ascending)
                        } else {
                            onSelectSort(field, true)
                        }
                    },
                    modifier = Modifier.testTag("sort_chip_${field.name.lowercase()}")
                )
            }
        }
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clickable(
                    interactionSource = dirInteraction,
                    indication = androidx.compose.material3.ripple()
                ) {
                    performTapVibration(context, haptics)
                    onSelectSort(selectedField, !ascending)
                }
                .testTag("sort_direction_toggle"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .abirGlass(
                        shape = dirShape,
                        strength = AbirGlassStrength.Normal,
                        isDark = palette.isDark,
                        accentTint = palette.accent,
                        accentFillAlpha = AbirGlassDefaults.ACTIVE_ACCENT_FILL_ALPHA,
                        borderTint = palette.accent,
                        borderBrighter = true
                    )
                    .clip(dirShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = AbirIcons.Sort,
                    contentDescription = "Toggle Sort Order",
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (ascending) "↑" else "↓",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.accent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

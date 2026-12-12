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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.glassSurfaceElevated,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AbirIcons.Timer,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Sleep Timer",
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.isActive) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.accentContainer,
                        border = BorderStroke(1.dp, palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .accentGlowHalo(palette.accentGlow, cornerRadius = 14.dp, spread = 4.dp)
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
                    val interaction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            onSelectMinutes(mins)
                            onDismiss()
                        },
                        interactionSource = interaction,
                        shape = RoundedCornerShape(16.dp),
                        color = palette.glassSurface,
                        border = BorderStroke(0.95.dp, palette.glassHighlight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .springPressScale(interaction, pressedScale = 0.97f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("sleep_timer_${mins}m")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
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
                }

                val eotInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        onSelectEndOfTrack()
                        onDismiss()
                    },
                    interactionSource = eotInteraction,
                    shape = RoundedCornerShape(16.dp),
                    color = if (state.stopAtEndOfTrack) palette.accentContainer else palette.glassSurface,
                    border = BorderStroke(
                        1.dp,
                        if (state.stopAtEndOfTrack) palette.accent else palette.glassHighlight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .accentGlowHalo(
                            glowColor = palette.accentGlow,
                            enabled = state.stopAtEndOfTrack,
                            cornerRadius = 16.dp,
                            spread = 4.dp
                        )
                        .springPressScale(eotInteraction, pressedScale = 0.97f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("sleep_timer_end_of_track")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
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
        },
        confirmButton = {
            if (state.isActive) {
                Button(
                    onClick = {
                        onCancelTimer()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier.testTag("sleep_timer_cancel")
                ) {
                    Text("Turn Off", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold, color = palette.textPrimary)
            }
        }
    )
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.glassSurfaceElevated,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AbirIcons.Headphones,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Audio Output", fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = AbirIcons.Refresh,
                        contentDescription = "Refresh Audio Outputs",
                        tint = palette.accent
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                devices.forEach { device ->
                    val isSelected = (device.type == AudioOutputType.AUTO && selectedDeviceId == null) ||
                        (device.id > 0 && device.id == selectedDeviceId)
                    val icon = when (device.type) {
                        AudioOutputType.SPEAKER -> AbirIcons.Speaker
                        AudioOutputType.BLUETOOTH -> AbirIcons.Bluetooth
                        AudioOutputType.WIRED -> AbirIcons.Headphones
                        AudioOutputType.AUTO -> AbirIcons.VolumeUp
                    }
                    val interaction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            onSelectDevice(device)
                            onDismiss()
                        },
                        interactionSource = interaction,
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) palette.accentContainer else palette.glassSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) palette.accent else palette.glassHighlight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .accentGlowHalo(
                                glowColor = palette.accentGlow,
                                enabled = isSelected,
                                cornerRadius = 16.dp,
                                spread = 4.dp
                            )
                            .springPressScale(interaction, pressedScale = 0.97f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("audio_output_${device.type.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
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
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold, color = palette.textPrimary)
            }
        }
    )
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
    val barShape = RoundedCornerShape(22.dp)
    val dirInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(barShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.glassSurface,
                        palette.glassSurfaceElevated.copy(alpha = 0.78f)
                    )
                )
            )
            .border(
                width = 0.95.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        palette.glassHighlight.copy(alpha = if (palette.isDark) 0.65f else 0.95f),
                        palette.glassBorder
                    )
                ),
                shape = barShape
            )
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(end = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(SortField.entries) { field ->
                val active = field == selectedField
                LiquidGlassChip(
                    label = if (active) "${field.label} ${if (ascending) "↑" else "↓"}" else field.label,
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
        val dirShape = RoundedCornerShape(18.dp)
        Box(
            modifier = Modifier
                .accentGlowHalo(
                    glowColor = palette.accentGlow.copy(alpha = palette.accentGlow.alpha * 0.65f),
                    cornerRadius = 18.dp,
                    spread = 3.dp
                )
                .springPressScale(dirInteraction, pressedScale = 0.94f)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(dirShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.accentContainer.copy(alpha = (palette.accentContainer.alpha + 0.06f).coerceAtMost(0.32f)),
                            palette.glassSurfaceElevated
                        )
                    )
                )
                .border(
                    width = 0.95.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.45f else 0.95f),
                            palette.accent.copy(alpha = 0.35f)
                        )
                    ),
                    shape = dirShape
                )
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
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = AbirIcons.Sort,
                    contentDescription = "Toggle Sort Order",
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (ascending) "Asc" else "Desc",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.accent
                )
            }
        }
    }
}

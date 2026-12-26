package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.NetworkStreamEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.StreamPlaylistEntity
import com.example.data.local.XtreamServerEntity
import com.example.model.PlaybackEngine
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette
import kotlinx.coroutines.launch

@Composable
private fun GlassEditorDialogShell(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotionEnabled()

    TrackGlassOverlayBackdrop()

    val scaleAnim = remember { Animatable(if (reduceMotion) 1f else 0.91f) }
    val alphaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(title, reduceMotion) {
        if (reduceMotion) {
            alphaAnim.snapTo(1f)
            scaleAnim.snapTo(1f)
        } else {
            launch { alphaAnim.animateTo(1f, tween(170, easing = FastOutSlowInEasing)) }
            launch {
                scaleAnim.animateTo(
                    1f,
                    spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium)
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableNativeDialogBlur(blurRadiusDp = 14.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (palette.isDark) 0.40f else 0.24f) * alphaAnim.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 18.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            val shape = RoundedCornerShape(30.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        alpha = alphaAnim.value
                    }
                    .shadow(
                        elevation = if (palette.isDark) 22.dp else 16.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.18f),
                        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.14f)
                    )
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            if (palette.isDark) {
                                listOf(Color(0xD6222633), Color(0xCE12141C))
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.94f),
                                    palette.glassSurface.copy(alpha = 0.86f)
                                )
                            }
                        )
                    )
                    .liquidGlassTopSheen(cornerRadius = 30.dp, alpha = if (palette.isDark) 0.34f else 0.95f, strokeWidth = 1.dp)
                    .border(
                        1.1.dp,
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.42f else 0.95f),
                                palette.glassBorder,
                                Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.45f)
                            )
                        ),
                        shape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            performTapVibration(context, haptics)
                            onDismiss()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = AbirIcons.Close,
                            contentDescription = "Close editor",
                            tint = palette.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                content()
            }
        }
    }
}

@Composable
fun PlaylistEditorGlassDialog(
    initialPlaylist: PlaylistEntity? = null,
    selectedCoverUri: String?,
    onPickCoverPhoto: () -> Unit,
    onClearCoverPhoto: () -> Unit,
    onSave: (name: String, coverUri: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var name by remember(initialPlaylist?.id) { mutableStateOf(initialPlaylist?.name.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    GlassEditorDialogShell(
        title = if (initialPlaylist == null) "New playlist" else "Edit playlist",
        subtitle = "Give it a name and choose a custom cover photo",
        onDismiss = onDismiss
    ) {
        // Centered large square artwork preview + Choose cover photo pill (matching Lyrically video)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ArtworkThumbnail(
                artworkUri = selectedCoverUri,
                contentDescription = name.ifBlank { "Playlist cover" },
                modifier = Modifier.size(144.dp),
                cornerRadius = 22.dp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        performTapVibration(context, haptics)
                        onPickCoverPhoto()
                    },
                    border = BorderStroke(1.dp, palette.glassHighlight),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("playlist_pick_cover_button")
                ) {
                    Icon(
                        imageVector = AbirIcons.Wallpaper,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (selectedCoverUri.isNullOrBlank()) "Choose cover photo" else "Change cover photo",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!selectedCoverUri.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            performTapVibration(context, haptics)
                            onClearCoverPhoto()
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Remove", color = palette.textSecondary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                error = null
            },
            label = { Text("Playlist name") },
            placeholder = { Text("e.g. Late night drive") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                cursorColor = palette.accent,
                focusedLabelColor = palette.accent,
                unfocusedLabelColor = palette.textSecondary,
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.glassBorder,
                focusedContainerColor = palette.glassSurface,
                unfocusedContainerColor = palette.glassSurface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("playlist_editor_name_input")
        )
        if (error != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = error!!, color = ErrorCoral, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, palette.glassBorder),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(0.85f)
                    .defaultMinSize(minHeight = 50.dp)
            ) {
                Text("Cancel", color = palette.textPrimary, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        error = "Enter a playlist name"
                    } else {
                        performTapVibration(context, haptics)
                        onSave(trimmed, selectedCoverUri)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1.25f)
                    .accentGlowHalo(palette.accentGlow, cornerRadius = 24.dp, spread = 4.dp)
                    .defaultMinSize(minHeight = 50.dp)
                    .testTag("playlist_editor_save_button")
            ) {
                Text(
                    text = if (initialPlaylist == null) "+ Create playlist" else "Save changes",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun EditNetworkStreamDialog(
    stream: NetworkStreamEntity,
    onSave: (name: String, url: String, engine: PlaybackEngine) -> String?,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var name by remember(stream.id) { mutableStateOf(stream.name) }
    var url by remember(stream.id) { mutableStateOf(stream.url) }
    var engine by remember(stream.id) {
        mutableStateOf(runCatching { PlaybackEngine.valueOf(stream.preferredEngine) }.getOrDefault(PlaybackEngine.AUTO))
    }
    var error by remember { mutableStateOf<String?>(null) }

    GlassEditorDialogShell(
        title = "Edit Stream Details",
        subtitle = "Update channel name, link, and playback engine",
        onDismiss = onDismiss
    ) {
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.accent,
            focusedLabelColor = palette.accent,
            unfocusedLabelColor = palette.textSecondary,
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.glassBorder,
            focusedContainerColor = palette.glassSurface,
            unfocusedContainerColor = palette.glassSurface
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Stream Name") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_stream_name_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = url,
            onValueChange = {
                url = it
                error = null
            },
            label = { Text("Stream Link (URL)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_stream_url_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Preferred Engine",
            style = MaterialTheme.typography.labelLarge,
            color = palette.textSecondary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        LiquidGlassSegmentedBar(
            options = PlaybackEngine.entries,
            selectedOption = engine,
            labelFor = { it.label },
            onSelectOption = { engine = it }
        )
        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = error!!, color = ErrorCoral, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, palette.glassBorder),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Cancel", color = palette.textPrimary)
            }
            Button(
                onClick = {
                    val err = onSave(name, url, engine)
                    if (err != null) {
                        error = err
                    } else {
                        performTapVibration(context, haptics)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .accentGlowHalo(palette.accentGlow, cornerRadius = 24.dp, spread = 4.dp)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("edit_stream_save_button")
            ) {
                Text("Save Changes", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun EditStreamPlaylistDialog(
    playlist: StreamPlaylistEntity,
    onSave: (name: String, sourceUrl: String?, refreshAfterSave: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var name by remember(playlist.id) { mutableStateOf(playlist.name) }
    var sourceUrl by remember(playlist.id) { mutableStateOf(playlist.sourceUrl.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    GlassEditorDialogShell(
        title = "Edit M3U Playlist",
        subtitle = "Update playlist title or remote M3U / M3U8 link",
        onDismiss = onDismiss
    ) {
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.accent,
            focusedLabelColor = palette.accent,
            unfocusedLabelColor = palette.textSecondary,
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.glassBorder,
            focusedContainerColor = palette.glassSurface,
            unfocusedContainerColor = palette.glassSurface
        )
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                error = null
            },
            label = { Text("Playlist Name") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_stream_playlist_name_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = sourceUrl,
            onValueChange = {
                sourceUrl = it
                error = null
            },
            label = { Text("M3U / M3U8 Source Link (optional)") },
            placeholder = { Text("https://example.com/playlist.m3u8") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_stream_playlist_url_input")
        )
        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = error!!, color = ErrorCoral, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        error = "Enter a playlist name"
                    } else {
                        performTapVibration(context, haptics)
                        onSave(trimmed, sourceUrl.trim().takeIf { it.isNotEmpty() }, false)
                        onDismiss()
                    }
                },
                border = BorderStroke(1.dp, palette.glassBorder),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("edit_stream_playlist_save_button")
            ) {
                Text("Save", color = palette.textPrimary, fontWeight = FontWeight.Bold)
            }
            if (sourceUrl.trim().startsWith("http", ignoreCase = true)) {
                Button(
                    onClick = {
                        val trimmed = name.trim()
                        if (trimmed.isEmpty()) {
                            error = "Enter a playlist name"
                        } else {
                            performTapVibration(context, haptics)
                            onSave(trimmed, sourceUrl.trim(), true)
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .accentGlowHalo(palette.accentGlow, cornerRadius = 24.dp, spread = 4.dp)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("edit_stream_playlist_save_refresh_button")
                ) {
                    Text("Save & Refresh", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun EditXtreamServerDialog(
    server: XtreamServerEntity,
    onSave: (
        name: String,
        serverUrl: String,
        username: String,
        password: String,
        reconnectAfterSave: Boolean
    ) -> String?,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var name by remember(server.id) { mutableStateOf(server.name) }
    var serverUrl by remember(server.id) { mutableStateOf(server.serverUrl) }
    var username by remember(server.id) { mutableStateOf(server.username) }
    var password by remember(server.id) { mutableStateOf(server.password) }
    var showPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    GlassEditorDialogShell(
        title = "Edit Xtreme Server",
        subtitle = "Update server name, link, username, and password",
        onDismiss = onDismiss
    ) {
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.accent,
            focusedLabelColor = palette.accent,
            unfocusedLabelColor = palette.textSecondary,
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.glassBorder,
            focusedContainerColor = palette.glassSurface,
            unfocusedContainerColor = palette.glassSurface
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Server Name") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_xtream_name_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = serverUrl,
            onValueChange = {
                serverUrl = it
                error = null
            },
            label = { Text("Server Link (http://domain:port)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_xtream_url_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = username,
            onValueChange = {
                username = it
                error = null
            },
            label = { Text("Username") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_xtream_username_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                error = null
            },
            label = { Text("Password") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(
                    onClick = { showPassword = !showPassword },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (showPassword) AbirIcons.VisibilityOff else AbirIcons.Visibility,
                        contentDescription = if (showPassword) "Hide password" else "Show password",
                        tint = palette.textSecondary
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_xtream_password_input")
        )
        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = error!!, color = ErrorCoral, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val err = onSave(name, serverUrl, username, password, false)
                    if (err != null) {
                        error = err
                    } else {
                        performTapVibration(context, haptics)
                        onDismiss()
                    }
                },
                border = BorderStroke(1.dp, palette.glassBorder),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("edit_xtream_save_button")
            ) {
                Text("Save", color = palette.textPrimary, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    val err = onSave(name, serverUrl, username, password, true)
                    if (err != null) {
                        error = err
                    } else {
                        performTapVibration(context, haptics)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1.25f)
                    .accentGlowHalo(palette.accentGlow, cornerRadius = 24.dp, spread = 4.dp)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("edit_xtream_save_connect_button")
            ) {
                Text("Save & Connect", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

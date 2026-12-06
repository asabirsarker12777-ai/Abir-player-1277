package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.XtreamServerEntity
import com.example.model.XtreamBrowserState
import com.example.model.XtreamContentType
import com.example.model.XtreamSeriesDetail
import com.example.model.XtreamStreamItem
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.FrostedCircleIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.accentGlowHalo
import com.example.ui.components.performTapVibration
import com.example.ui.theme.AbirOptionColors
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette

fun LazyListScope.xtreamServerItems(
    xtreamServers: List<XtreamServerEntity>,
    xtreamState: XtreamBrowserState,
    serverNameInput: String,
    onServerNameChange: (String) -> Unit,
    serverUrlInput: String,
    onServerUrlChange: (String) -> Unit,
    usernameInput: String,
    onUsernameChange: (String) -> Unit,
    passwordInput: String,
    onPasswordChange: (String) -> Unit,
    showPassword: Boolean,
    onToggleShowPassword: () -> Unit,
    onConnectAndSave: () -> Unit,
    onConnectSaved: (XtreamServerEntity) -> Unit,
    onOpenServerMenu: (XtreamServerEntity) -> Unit,
    onEditActiveServer: (XtreamServerEntity) -> Unit,
    isMultiSelectMode: Boolean,
    selectedServerIds: Set<Long>,
    onToggleSelectServer: (Long) -> Unit,
    onSwitchContentType: (XtreamContentType) -> Unit,
    onRefreshSection: () -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleLiveFormat: () -> Unit,
    onPlayStream: (name: String, url: String) -> Unit,
    onOpenSeries: (XtreamStreamItem) -> Unit,
    onDisconnect: () -> Unit,
    onOpenItemMenu: (XtreamStreamItem) -> Unit
) {
    val activeServer = xtreamState.activeServer
    if (activeServer == null) {
        if (!isMultiSelectMode) {
            item(key = "xtream_login_card") {
                val palette = LocalAbirPalette.current
                LiquidGlassCard(cornerRadius = 24.dp) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(AbirOptionColors.MusicRose, AbirOptionColors.MusicPlum)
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
                                    text = "Xtreme Codes IPTV",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Connect Live TV, Movies & Series",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val xtreamFieldColors = OutlinedTextFieldDefaults.colors(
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
                            value = serverNameInput,
                            onValueChange = onServerNameChange,
                            label = { Text("Server Name", fontWeight = FontWeight.SemiBold) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = xtreamFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("xtream_name_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = serverUrlInput,
                            onValueChange = onServerUrlChange,
                            label = { Text("Server URL", fontWeight = FontWeight.SemiBold) },
                            placeholder = { Text("http://example.com:8080") },
                            leadingIcon = {
                                Icon(AbirIcons.Link, contentDescription = null, tint = palette.textSecondary)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = xtreamFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("xtream_url_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = usernameInput,
                            onValueChange = onUsernameChange,
                            label = { Text("Username", fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(AbirIcons.Person, contentDescription = null, tint = palette.textSecondary)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = xtreamFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("xtream_user_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = onPasswordChange,
                            label = { Text("Password", fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(AbirIcons.Lock, contentDescription = null, tint = palette.textSecondary)
                            },
                            trailingIcon = {
                                TextButton(onClick = onToggleShowPassword) {
                                    Text(
                                        text = if (showPassword) "Hide" else "Show",
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = xtreamFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("xtream_pass_input")
                        )

                        xtreamState.errorMessage?.let { err ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AbirIcons.ErrorOutline,
                                    contentDescription = null,
                                    tint = ErrorCoral,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ErrorCoral
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = onConnectAndSave,
                            enabled = !xtreamState.isConnecting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .accentGlowHalo(palette.accentGlow, cornerRadius = 24.dp, spread = 4.dp)
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("xtream_connect_button")
                        ) {
                            if (xtreamState.isConnecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = palette.onAccent,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Connecting...", fontWeight = FontWeight.ExtraBold)
                            } else {
                                Icon(AbirIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Connect & Play", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }

        item(key = "xtream_saved_header") {
            val palette = LocalAbirPalette.current
            Text(
                text = "Saved Xtreme Servers",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary
            )
        }

        if (xtreamServers.isEmpty()) {
            item(key = "xtream_empty_servers") {
                EmptyStateGlassCard(
                    icon = AbirIcons.Language,
                    title = "No Xtreme Servers"
                )
            }
        } else {
            items(xtreamServers, key = { "xserver_${it.id}" }) { server ->
                val palette = LocalAbirPalette.current
                val context = LocalContext.current
                val haptics = LocalHapticFeedback.current
                val isSelected = selectedServerIds.contains(server.id)
                LiquidGlassCard(
                    cornerRadius = 22.dp,
                    highlighted = isSelected,
                    onClick = {
                        if (isMultiSelectMode) {
                            performTapVibration(context, haptics)
                            onToggleSelectServer(server.id)
                        } else {
                            onConnectSaved(server)
                        }
                    },
                    onLongClick = {
                        if (isMultiSelectMode) {
                            onToggleSelectServer(server.id)
                        } else {
                            onOpenServerMenu(server)
                        }
                    },
                    modifier = Modifier.testTag("xtream_server_card_${server.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isMultiSelectMode) {
                            Icon(
                                imageVector = if (isSelected) AbirIcons.CheckCircle else AbirIcons.RadioButtonUnchecked,
                                contentDescription = if (isSelected) "Selected" else "Not selected",
                                tint = if (isSelected) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(26.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(AbirOptionColors.MusicRose, AbirOptionColors.MusicPlum)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AbirIcons.PlayArrow,
                                    contentDescription = "Connect",
                                    tint = Color.White
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = server.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${server.serverUrl} · ${server.username}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isMultiSelectMode) {
                            IconButton(
                                onClick = {
                                    performTapVibration(context, haptics)
                                    onConnectSaved(server)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("xtream_refresh_${server.id}")
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Refresh,
                                    contentDescription = "Connect & Refresh Server",
                                    tint = palette.textPrimary
                                )
                            }
                            IconButton(
                                onClick = { onOpenServerMenu(server) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("xtream_server_menu_${server.id}")
                            ) {
                                Icon(
                                    imageVector = AbirIcons.MoreVert,
                                    contentDescription = "Server options",
                                    tint = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Connected Xtreme Server Browser
        item(key = "xtream_active_header") {
            val palette = LocalAbirPalette.current
            LiquidGlassCard(cornerRadius = 24.dp, highlighted = true) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeServer.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            xtreamState.accountInfo?.let { info ->
                                Text(
                                    text = "${info.status} · Exp ${info.expiryLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accent
                                )
                            }
                        }
                        FrostedCircleIconButton(
                            icon = AbirIcons.Edit,
                            contentDescription = "Edit Server Details",
                            onClick = { onEditActiveServer(activeServer) },
                            modifier = Modifier.testTag("xtream_active_edit_button")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        FrostedCircleIconButton(
                            icon = AbirIcons.Refresh,
                            contentDescription = "Refresh Channels",
                            onClick = onRefreshSection
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        OutlinedButton(
                            onClick = onDisconnect,
                            border = BorderStroke(1.dp, palette.glassBorder),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("xtream_disconnect_button")
                        ) {
                            Text("Exit", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(palette.glassSurface)
                            .border(0.95.dp, palette.glassBorder, RoundedCornerShape(22.dp))
                            .padding(4.dp)
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(XtreamContentType.entries) { type ->
                                LiquidGlassChip(
                                    label = type.label,
                                    selected = type == xtreamState.contentType,
                                    onClick = { onSwitchContentType(type) },
                                    modifier = Modifier.testTag("xtream_type_${type.name.lowercase()}")
                                )
                            }
                            if (xtreamState.contentType == XtreamContentType.LIVE) {
                                item {
                                    LiquidGlassChip(
                                        label = if (xtreamState.useHlsForLive) "HLS" else "TS",
                                        selected = true,
                                        onClick = onToggleLiveFormat,
                                        modifier = Modifier.testTag("xtream_live_format_toggle")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "xtream_search_and_cats") {
            val palette = LocalAbirPalette.current
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = xtreamState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search ${xtreamState.contentType.label}...", color = palette.textSecondary) },
                    leadingIcon = { Icon(AbirIcons.Search, contentDescription = null, tint = palette.textSecondary) },
                    trailingIcon = {
                        if (xtreamState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(AbirIcons.Close, contentDescription = "Clear", tint = palette.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(26.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.accent,
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.glassBorder,
                        focusedContainerColor = palette.glassSurface,
                        unfocusedContainerColor = palette.glassSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("xtream_search_input")
                )

                if (xtreamState.categories.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            LiquidGlassChip(
                                label = "All",
                                selected = xtreamState.selectedCategoryId == null,
                                onClick = { onSelectCategory(null) }
                            )
                        }
                        items(xtreamState.categories, key = { "xcat_${it.categoryId}" }) { cat ->
                            LiquidGlassChip(
                                label = cat.categoryName,
                                selected = xtreamState.selectedCategoryId == cat.categoryId,
                                onClick = { onSelectCategory(cat.categoryId) }
                            )
                        }
                    }
                }
            }
        }

        if (xtreamState.isLoadingSection || xtreamState.isLoadingSeries) {
            item(key = "xtream_loading") {
                val palette = LocalAbirPalette.current
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = palette.accent)
                }
            }
        } else if (xtreamState.errorMessage != null) {
            item(key = "xtream_error") {
                val palette = LocalAbirPalette.current
                LiquidGlassCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = xtreamState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = ErrorCoral
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onRefreshSection,
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            )
                        ) {
                            Text("Retry", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        } else {
            val q = xtreamState.searchQuery.trim().lowercase()
            val catId = xtreamState.selectedCategoryId
            val filtered = xtreamState.items.filter { item ->
                (catId == null || item.categoryId == catId) &&
                    (q.isEmpty() || item.name.lowercase().contains(q))
            }

            if (filtered.isEmpty()) {
                item(key = "xtream_empty_results") {
                    EmptyStateGlassCard(
                        icon = AbirIcons.Language,
                        title = "No Channels Found"
                    )
                }
            } else {
                itemsIndexed(
                    items = filtered,
                    key = { index, item -> "xitem_${item.contentType.name}_${index}_${item.id}" }
                ) { _, item ->
                    val palette = LocalAbirPalette.current
                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        onClick = {
                            if (item.contentType == XtreamContentType.SERIES) {
                                onOpenSeries(item)
                            } else {
                                onPlayStream(item.name, item.streamUrl)
                            }
                        },
                        onLongClick = { onOpenItemMenu(item) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkThumbnail(
                                artworkUri = item.streamIcon,
                                contentDescription = item.name,
                                modifier = Modifier.size(48.dp),
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (palette.isDark) Color(0xFF23232C) else palette.accentGlow
                            ) {
                                Text(
                                    text = if (item.contentType == XtreamContentType.SERIES) {
                                        "SERIES"
                                    } else {
                                        item.containerExtension.uppercase()
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            IconButton(
                                onClick = { onOpenItemMenu(item) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = AbirIcons.MoreVert,
                                    contentDescription = "Channel options",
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

@Composable
fun XtreamSeriesEpisodesDialog(
    series: XtreamSeriesDetail,
    onPlayEpisode: (name: String, url: String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val seasonKeys = remember(series) { series.seasons.keys.toList() }
    var selectedSeason by remember(series) { mutableStateOf(seasonKeys.firstOrNull() ?: 1) }
    val episodes = series.seasons[selectedSeason].orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.glassSurfaceElevated,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Text(
                text = series.title,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (seasonKeys.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(seasonKeys) { s ->
                            LiquidGlassChip(
                                label = "Season $s",
                                selected = s == selectedSeason,
                                onClick = { selectedSeason = s }
                            )
                        }
                    }
                }
                if (episodes.isEmpty()) {
                    Text("No episodes available", fontWeight = FontWeight.Bold)
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        episodes.forEach { ep ->
                            Surface(
                                onClick = {
                                    onDismiss()
                                    onPlayEpisode("${series.title} - S${ep.season}E${ep.episodeNumber}", ep.streamUrl)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = palette.glassSurface,
                                border = BorderStroke(1.dp, palette.glassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AbirIcons.PlayArrow,
                                        contentDescription = "Play Episode",
                                        tint = palette.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = ep.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

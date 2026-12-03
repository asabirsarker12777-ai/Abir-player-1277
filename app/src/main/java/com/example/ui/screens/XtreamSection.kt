package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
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
    onDeleteServer: (Long) -> Unit,
    onSwitchContentType: (XtreamContentType) -> Unit,
    onRefreshSection: () -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleLiveFormat: () -> Unit,
    onPlayStream: (name: String, url: String) -> Unit,
    onOpenSeries: (XtreamStreamItem) -> Unit,
    onDisconnect: () -> Unit,
    onShareStream: (name: String, url: String) -> Unit
) {
    val activeServer = xtreamState.activeServer
    if (activeServer == null) {
        item(key = "xtream_login_card") {
            val palette = LocalAbirPalette.current
            LiquidGlassCard(
                cornerRadius = 24.dp,
                highlighted = true
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Xtreme Server Login",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = serverNameInput,
                        onValueChange = onServerNameChange,
                        label = { Text("Server Name", fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.glassBorder,
                            focusedContainerColor = palette.glassSurface,
                            unfocusedContainerColor = palette.glassSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("xtream_name_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = serverUrlInput,
                        onValueChange = onServerUrlChange,
                        label = { Text("Server URL", fontWeight = FontWeight.Bold) },
                        placeholder = { Text("http://example.com:8080") },
                        leadingIcon = {
                            Icon(AbirIcons.Link, contentDescription = null, tint = palette.accent)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.glassBorder,
                            focusedContainerColor = palette.glassSurface,
                            unfocusedContainerColor = palette.glassSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("xtream_url_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = onUsernameChange,
                        label = { Text("Username", fontWeight = FontWeight.Bold) },
                        leadingIcon = {
                            Icon(AbirIcons.Person, contentDescription = null, tint = palette.accent)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.glassBorder,
                            focusedContainerColor = palette.glassSurface,
                            unfocusedContainerColor = palette.glassSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("xtream_user_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = onPasswordChange,
                        label = { Text("Password", fontWeight = FontWeight.Bold) },
                        leadingIcon = {
                            Icon(AbirIcons.Lock, contentDescription = null, tint = palette.accent)
                        },
                        trailingIcon = {
                            TextButton(onClick = onToggleShowPassword) {
                                Text(
                                    text = if (showPassword) "Hide" else "Show",
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.glassBorder,
                            focusedContainerColor = palette.glassSurface,
                            unfocusedContainerColor = palette.glassSurface
                        ),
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
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("xtream_connect_button")
                    ) {
                        if (xtreamState.isConnecting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = palette.onAccent,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Connecting...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(AbirIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Connect & Play", fontWeight = FontWeight.Bold)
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
                fontWeight = FontWeight.Bold,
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
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    onClick = { onConnectSaved(server) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(palette.accentGlow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AbirIcons.PlayArrow,
                                contentDescription = "Connect",
                                tint = palette.accent
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = server.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onConnectSaved(server) },
                            modifier = Modifier.testTag("xtream_refresh_${server.id}")
                        ) {
                            Icon(
                                imageVector = AbirIcons.Refresh,
                                contentDescription = "Update Server",
                                tint = palette.accent
                            )
                        }
                        IconButton(onClick = { onDeleteServer(server.id) }) {
                            Icon(
                                imageVector = AbirIcons.DeleteOutline,
                                contentDescription = "Delete Server",
                                tint = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    } else {
        // Connected Xtreme Server Browser
        item(key = "xtream_active_header") {
            val palette = LocalAbirPalette.current
            LiquidGlassCard(cornerRadius = 22.dp, highlighted = true) {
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
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent
                                )
                            }
                        }
                        IconButton(onClick = onRefreshSection) {
                            Icon(
                                imageVector = AbirIcons.Refresh,
                                contentDescription = "Refresh Channels",
                                tint = palette.accent
                            )
                        }
                        OutlinedButton(
                            onClick = onDisconnect,
                            border = BorderStroke(1.dp, palette.glassBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("xtream_disconnect_button")
                        ) {
                            Text("Exit", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        item(key = "xtream_search_and_cats") {
            val palette = LocalAbirPalette.current
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = xtreamState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = { Text("Search ${xtreamState.contentType.label}", fontWeight = FontWeight.Bold) },
                    leadingIcon = { Icon(AbirIcons.Search, contentDescription = null, tint = palette.accent) },
                    trailingIcon = {
                        if (xtreamState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(AbirIcons.Close, contentDescription = "Clear", tint = palette.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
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
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            )
                        ) {
                            Text("Retry", fontWeight = FontWeight.Bold)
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
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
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
                                shape = RoundedCornerShape(8.dp),
                                color = palette.accentGlow
                            ) {
                                Text(
                                    text = if (item.contentType == XtreamContentType.SERIES) {
                                        "SERIES"
                                    } else {
                                        item.containerExtension.uppercase()
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (item.contentType != XtreamContentType.SERIES) {
                                IconButton(onClick = { onShareStream(item.name, item.streamUrl) }) {
                                    Icon(
                                        imageVector = AbirIcons.Share,
                                        contentDescription = "Share Stream",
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
        title = {
            Text(
                text = series.title,
                fontWeight = FontWeight.ExtraBold,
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

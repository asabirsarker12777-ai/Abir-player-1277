package com.example.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

internal enum class AboutLegalTopic(val title: String, val testTag: String) {
    PRIVACY_POLICY("Privacy Policy", "about_dialog_privacy"),
    TERMS("Terms & Conditions", "about_dialog_terms"),
    OPEN_SOURCE("Open Source Licenses", "about_dialog_licenses")
}

private data class OpenSourceDependency(
    val name: String,
    val license: String
)

// Actual libraries configured in app/build.gradle.kts
private val OPEN_SOURCE_DEPENDENCIES = listOf(
    OpenSourceDependency("AndroidX & Jetpack Compose", "Apache License 2.0"),
    OpenSourceDependency("AndroidX Media3 (ExoPlayer & Session)", "Apache License 2.0"),
    OpenSourceDependency("Jellyfin Media3 FFmpeg Decoder", "LGPL 2.1 / Apache 2.0"),
    OpenSourceDependency("OkHttp", "Apache License 2.0"),
    OpenSourceDependency("Coil Compose", "Apache License 2.0"),
    OpenSourceDependency("Kotlinx Coroutines & Serialization", "Apache License 2.0"),
    OpenSourceDependency("AndroidX Room, DataStore & WorkManager", "Apache License 2.0"),
    OpenSourceDependency("NewPipeExtractor", "GNU GPL v3.0")
)

private val PRIVACY_SECTIONS = listOf(
    "Local-First Playback" to
        "ABIR PLAYER plays audio and video stored on your device or streamed directly from links and playlists you choose to add.",
    "Permissions Used" to
        "Storage/media access is used strictly to browse your local songs and videos. Network access is used for streaming, IPTV/M3U playback, downloads, and optional update checks.",
    "Data Collection" to
        "ABIR PLAYER does not require an account, does not sell personal data, and stores playlists, playback progress, and settings locally on your device."
)

private val TERMS_SECTIONS = listOf(
    "Media Player Only" to
        "ABIR PLAYER is a client-side media player. It does not host, provide, or distribute copyrighted movies, TV channels, or IPTV subscriptions.",
    "User Responsibility" to
        "You are solely responsible for the media files, URLs, M3U playlists, and Xtream server credentials you choose to load or download in the app.",
    "Updates & Availability" to
        "Features may evolve across versions. Optional in-app update checks connect only to the configured release source."
)

@Composable
internal fun AboutLegalDialog(
    topic: AboutLegalTopic,
    onDismiss: () -> Unit,
    onContactDeveloper: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableNativeDialogBlur(blurRadiusDp = 14.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.64f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Color(0xFF0E0E12).copy(alpha = 0.96f))
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.20f),
                                Color.White.copy(alpha = 0.06f)
                            )
                        ),
                        shape = shape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .testTag(topic.testTag)
            ) {
                Text(
                    text = topic.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (topic) {
                        AboutLegalTopic.PRIVACY_POLICY -> {
                            PRIVACY_SECTIONS.forEach { (heading, body) ->
                                LegalParagraph(heading = heading, body = body)
                            }
                        }

                        AboutLegalTopic.TERMS -> {
                            TERMS_SECTIONS.forEach { (heading, body) ->
                                LegalParagraph(heading = heading, body = body)
                            }
                        }

                        AboutLegalTopic.OPEN_SOURCE -> {
                            Text(
                                text = "ABIR PLAYER is built using the following open-source libraries:",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            OPEN_SOURCE_DEPENDENCIES.forEachIndexed { index, dep ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = dep.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = dep.license,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF00E5FF).copy(alpha = 0.85f)
                                    )
                                }
                                if (index != OPEN_SOURCE_DEPENDENCIES.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.6.dp,
                                        color = Color.White.copy(alpha = 0.08f)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (topic != AboutLegalTopic.OPEN_SOURCE) {
                        TextButton(
                            onClick = {
                                onDismiss()
                                onContactDeveloper()
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                text = "Contact",
                                color = Color.White.copy(alpha = 0.78f),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("about_legal_dialog_close")
                    ) {
                        Text(
                            text = "Close",
                            color = Color(0xFF00E5FF),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalParagraph(heading: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.72f),
            lineHeight = 19.sp
        )
    }
}

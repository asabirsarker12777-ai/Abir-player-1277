package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.preferences.PlayerSettings
import com.example.ui.components.AbirIcons
import com.example.ui.components.performTapVibration
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.components.springPressScale
import com.example.ui.theme.LocalAbirPalette

private const val CREATOR_FACEBOOK_URL = "https://www.facebook.com/abir.sarker.276104"
private const val CREATOR_EMAIL_ADDRESS = "asabirsarker12777@gmail.com"
private const val SIGNATURE_ASPECT_RATIO = 1672f / 941f

// Pure RGB invert so the white-on-black handwritten signature renders as crisp dark ink on white in Light Mode
private val SignatureLightInvertFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private data class AboutFeatureSpec(
    val title: String,
    val icon: ImageVector
)

private val IMPLEMENTED_FEATURES = listOf(
    AboutFeatureSpec("Music Player", AbirIcons.MusicNote),
    AboutFeatureSpec("Video Player", AbirIcons.VideoLibrary),
    AboutFeatureSpec("IPTV Player", AbirIcons.Language),
    AboutFeatureSpec("M3U Playlist Support", AbirIcons.QueueMusic),
    AboutFeatureSpec("Xtream Codes Support", AbirIcons.Tune),
    AboutFeatureSpec("Network Streaming", AbirIcons.Link),
    AboutFeatureSpec("Offline Downloads", AbirIcons.Download)
)

internal fun openCreatorFacebookProfile(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(CREATOR_FACEBOOK_URL))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

internal fun openCreatorEmailCompose(context: Context) {
    val mailUri = Uri.parse("mailto:$CREATOR_EMAIL_ADDRESS")
    val gmailIntent = Intent(Intent.ACTION_SENDTO, mailUri).apply {
        setPackage("com.google.android.gm")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val openedGmail = runCatching { context.startActivity(gmailIntent) }.isSuccess
    if (!openedGmail) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_SENDTO, mailUri)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

@Composable
internal fun AboutScreenContent(
    settings: PlayerSettings,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
    val appName = stringResource(id = R.string.app_name)

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .nestedScroll(boundaryNestedScroll),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Application Identity Card
            item {
                AnimatedRevealSection(visible = visible, delayMillis = 0) {
                    AdaptiveAboutCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_abir_app_logo),
                                    contentDescription = "$appName logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(68.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = appName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(palette.accentContainer)
                                            .border(0.8.dp, palette.accent.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("about_version_badge")
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "High-precision Android multimedia suite engineered for local libraries, live streams, and offline playback.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            // About The Application + Supported Features Grid
            item {
                AnimatedRevealSection(visible = visible, delayMillis = 30) {
                    AdaptiveAboutCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeaderLabel("ABOUT THE APPLICATION")
                            Text(
                                text = "ABIR PLAYER brings your local music collection, HD video library, IPTV channels, and live network streams together inside one fast, distraction-free player with Media3 ExoPlayer and FFmpeg decoding.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                lineHeight = 20.sp
                            )

                            Spacer(modifier = Modifier.height(2.dp))
                            SectionHeaderLabel("SUPPORTED FEATURES")

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                IMPLEMENTED_FEATURES.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { feature ->
                                            FeatureGridTile(
                                                feature = feature,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Founder & Owner Profile + Social Connections + Personal Signature
            item {
                AnimatedRevealSection(visible = visible, delayMillis = 60) {
                    AdaptiveAboutCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionHeaderLabel("FOUNDER & OWNER")

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.creator_abir_avatar),
                                    contentDescription = "Profile photo of Abir Sarker",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .border(1.4.dp, palette.accent.copy(alpha = 0.45f), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Abir Sarker",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Founder, Owner & Developer",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Creator of ABIR PLAYER.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            AdaptiveDivider()

                            // Social Connections (preserved Facebook & Gmail contact actions)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    SectionHeaderLabel("CONNECT")
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Facebook & Gmail",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularSocialIconButton(
                                        icon = AbirIcons.Facebook,
                                        contentDescription = "Open creator Facebook profile",
                                        testTag = "about_creator_facebook",
                                        onClick = {
                                            performTapVibration(context, haptics)
                                            openCreatorFacebookProfile(context)
                                        }
                                    )
                                    CircularSocialIconButton(
                                        icon = AbirIcons.Gmail,
                                        contentDescription = "Send email to creator",
                                        testTag = "about_creator_gmail",
                                        onClick = {
                                            performTapVibration(context, haptics)
                                            openCreatorEmailCompose(context)
                                        }
                                    )
                                }
                            }

                            AdaptiveDivider()

                            // Personal Signature (exact original asset, aspect-ratio preserved & crisp in Light/Dark Mode)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SectionHeaderLabel("PERSONAL SIGNATURE")
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (palette.isDark) Color(0xFF000000) else Color(0xFFFFFFFF))
                                        .border(0.9.dp, palette.glassBorder, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.creator_abir_signature),
                                        contentDescription = "Handwritten personal signature of Abir Sarker",
                                        contentScale = ContentScale.Fit,
                                        colorFilter = if (palette.isDark) null else SignatureLightInvertFilter,
                                        modifier = Modifier
                                            .fillMaxWidth(0.62f)
                                            .aspectRatio(SIGNATURE_ASPECT_RATIO)
                                            .testTag("about_personal_signature")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Technical Information Card
            item {
                AnimatedRevealSection(visible = visible, delayMillis = 90) {
                    AdaptiveAboutCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                SectionHeaderLabel("TECHNICAL INFORMATION")
                            }
                            Spacer(modifier = Modifier.height(6.dp))

                            TechnicalInfoRow(
                                label = "Application Name",
                                value = appName
                            )
                            AdaptiveRowDivider()
                            TechnicalInfoRow(
                                label = "Installed Version",
                                value = "v${BuildConfig.VERSION_NAME}"
                            )
                            AdaptiveRowDivider()
                            TechnicalInfoRow(
                                label = "Build Number",
                                value = BuildConfig.VERSION_CODE.toString()
                            )
                            AdaptiveRowDivider()
                            TechnicalInfoRow(
                                label = "UI Theme",
                                value = "${settings.themeMode.label} • ${settings.backgroundPreset.label}"
                            )
                            AdaptiveRowDivider()
                            TechnicalInfoRow(
                                label = "Media Engine",
                                value = "Media3 ExoPlayer & FFmpeg (${settings.defaultNetworkEngine.label})"
                            )
                            AdaptiveRowDivider()
                            TechnicalInfoRow(
                                label = "Supported Media Features",
                                value = "Music, Video, IPTV, M3U, Xtream, Streams, Offline"
                            )
                        }
                    }
                }
            }

            // Copyright Footer
            item {
                AnimatedRevealSection(visible = visible, delayMillis = 110) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "ABIR PLAYER",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            letterSpacing = 1.2.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Designed & Developed by Abir Sarker",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "© 2026 All Rights Reserved.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedRevealSection(
    visible: Boolean,
    delayMillis: Int,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = 160,
                delayMillis = delayMillis,
                easing = FastOutSlowInEasing
            )
        ) + slideInVertically(
            animationSpec = tween(
                durationMillis = 180,
                delayMillis = delayMillis,
                easing = FastOutSlowInEasing
            ),
            initialOffsetY = { it / 22 }
        )
    ) {
        content()
    }
}

@Composable
private fun AdaptiveAboutCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAbirPalette.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.glassSurface)
            .border(1.dp, palette.glassBorder, shape),
        content = content
    )
}

@Composable
private fun SectionHeaderLabel(text: String) {
    val palette = LocalAbirPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        color = palette.textMuted
    )
}

@Composable
private fun FeatureGridTile(
    feature: AboutFeatureSpec,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (palette.isDark) palette.glassSurfaceElevated else palette.secondaryBackground.copy(alpha = 0.72f))
            .border(0.85.dp, palette.glassBorder, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = feature.icon,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = feature.title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CircularSocialIconButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .springPressScale(interaction, pressedScale = 0.92f)
            .clip(CircleShape)
            .background(if (palette.isDark) palette.glassSurfaceElevated else palette.secondaryBackground)
            .border(0.95.dp, palette.glassBorder, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.accent,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun TechnicalInfoRow(
    label: String,
    value: String
) {
    val palette = LocalAbirPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            modifier = Modifier.weight(0.44f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.56f)
        )
    }
}

@Composable
private fun AdaptiveDivider() {
    val palette = LocalAbirPalette.current
    HorizontalDivider(
        thickness = 0.7.dp,
        color = palette.divider
    )
}

@Composable
private fun AdaptiveRowDivider() {
    val palette = LocalAbirPalette.current
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 0.65.dp,
        color = palette.divider
    )
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateUiState
import com.example.ui.theme.LocalAbirPalette

@Composable
fun AppUpdateDialog(
    state: AppUpdateUiState,
    onStartDownload: () -> Unit,
    onInstallApk: (String) -> Unit,
    onRequestInstallPermission: () -> Unit,
    onRetryCheck: () -> Unit,
    onCancelDownload: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current

    when (state) {
        is AppUpdateUiState.UpdateAvailable -> {
            val sizeText = AppUpdateManager.formatByteSize(state.info.sizeBytes)
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.glassSurfaceElevated,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AbirIcons.Download,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Update Available",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.accentContainer,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "v${state.info.versionName}" +
                                        if (state.info.versionCode > 0) " (Build ${state.info.versionCode})" else "",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.accent
                                )
                                val sub = buildString {
                                    append("Current: v${state.currentVersionName} (${state.currentVersionCode})")
                                    if (sizeText.isNotEmpty()) append(" · $sizeText")
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        if (state.info.changelog.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.glassSurface,
                                border = BorderStroke(1.dp, palette.glassBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 180.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "What's New",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = state.info.changelog,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onStartDownload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("update_download_button")
                    ) {
                        Text("Download & Install", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Later", color = palette.textSecondary)
                    }
                }
            )
        }

        is AppUpdateUiState.Downloading -> {
            val pct = state.progressFraction?.let { (it * 100).toInt() }
            AlertDialog(
                onDismissRequest = {},
                containerColor = palette.glassSurfaceElevated,
                title = {
                    Text(
                        text = "Downloading v${state.info.versionName}",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (state.progressFraction != null) {
                            LinearProgressIndicator(
                                progress = { state.progressFraction },
                                color = palette.accent,
                                trackColor = palette.textSecondary.copy(alpha = 0.25f),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(
                                color = palette.accent,
                                trackColor = palette.textSecondary.copy(alpha = 0.25f),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        val dlText = AppUpdateManager.formatByteSize(state.downloadedBytes)
                        val totalText = AppUpdateManager.formatByteSize(state.totalBytes)
                        val status = buildString {
                            if (pct != null) append("$pct%  ")
                            if (dlText.isNotEmpty()) append(dlText)
                            if (totalText.isNotEmpty()) append(" / $totalText")
                        }.ifEmpty { "Downloading APK..." }
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(
                        onClick = onCancelDownload,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Cancel", color = palette.textSecondary)
                    }
                }
            )
        }

        is AppUpdateUiState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.glassSurfaceElevated,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AbirIcons.Check,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.needsInstallPermission) {
                                "Allow APK Install"
                            } else {
                                "Update Ready"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                },
                text = {
                    Text(
                        text = if (state.needsInstallPermission) {
                            "v${state.info.versionName} is downloaded! Turn on \"Allow from this source\" in Android Settings, then come back to install."
                        } else {
                            "v${state.info.versionName} APK is ready to install. Android will verify the package signature and update your app without erasing your library."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (state.needsInstallPermission) {
                                onRequestInstallPermission()
                            } else {
                                onInstallApk(state.apkFilePath)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("update_install_button")
                    ) {
                        Text(
                            text = if (state.needsInstallPermission) "Open Permission" else "Install APK",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Close", color = palette.textSecondary)
                    }
                }
            )
        }

        is AppUpdateUiState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.glassSurfaceElevated,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AbirIcons.ErrorOutline,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Update Check", fontWeight = FontWeight.ExtraBold)
                    }
                },
                text = {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onRetryCheck,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Close", color = palette.textSecondary)
                    }
                }
            )
        }

        else -> Unit
    }
}

@Composable
fun UpdateGuideDialog(
    onCopiedTemplate: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAbirPalette.current
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.glassSurfaceElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AbirIcons.HelpOutline,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("How In-App Updates Work", fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Option 1: GitHub Releases (Free & Easiest)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
                Text(
                    text = "Upload your signed APK as a GitHub Release (e.g. tag v1.3.0, include versionCode: 5 in notes), and paste your GitHub repo link here:\nhttps://github.com/asabirsarker12777-ai/Abir-player-1277",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )

                Text(
                    text = "Option 2: Host version.json",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.glassSurface,
                    border = BorderStroke(1.dp, palette.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = AppUpdateManager.SAMPLE_VERSION_JSON,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = palette.textPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    text = "Important: Always sign new update APKs with the same keystore so Android updates smoothly without losing user data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(AppUpdateManager.SAMPLE_VERSION_JSON))
                    onCopiedTemplate()
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(AbirIcons.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy JSON")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Got It", fontWeight = FontWeight.Bold, color = palette.accent)
            }
        }
    )
}

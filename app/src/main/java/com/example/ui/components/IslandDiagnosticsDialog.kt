package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.player.DiagnosticsSnapshot
import com.example.player.IslandDiagnostics
import com.example.ui.theme.LocalAbirPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun IslandDiagnosticsDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalAbirPalette.current
    val secondaryText = glassDialogSecondaryTextColor(palette.isDark)
    var refreshKey by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf(DiagnosticsSnapshot()) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(refreshKey) {
        val result = withContext(Dispatchers.IO) {
            IslandDiagnostics.recordProcessExitReasons(context)
            IslandDiagnostics.readSnapshot(context)
        }
        snapshot = result
        loaded = true
    }

    LiquidGlassDialogFrame(
        title = "Diagnostics",
        subtitle = "Dynamic Island",
        headerIcon = AbirIcons.InfoOutline,
        onDismiss = onDismiss,
        maxHeightFraction = 0.86f,
        bottomButtons = {
            GlassDialogPillButton(
                text = "Clear",
                destructive = true,
                enabled = loaded,
                onClick = {
                    IslandDiagnostics.clearAll(context)
                    snapshot = DiagnosticsSnapshot()
                    refreshKey++
                    Toast.makeText(context, "Diagnostics cleared", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.testTag("island_diagnostics_clear_button")
            )
            GlassDialogPillButton(
                text = "Copy",
                enabled = loaded,
                onClick = {
                    val report = IslandDiagnostics.formatFullReport(context, snapshot)
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Abir Player Diagnostics", report))
                    Toast.makeText(context, "Copied diagnostics", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.testTag("island_diagnostics_copy_button")
            )
            GlassDialogPillButton(
                text = "Share",
                primary = true,
                enabled = loaded,
                onClick = {
                    val report = IslandDiagnostics.formatFullReport(context, snapshot)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Abir Player Dynamic Island Diagnostics")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, "Share diagnostics"))
                    }
                },
                modifier = Modifier.testTag("island_diagnostics_share_button")
            )
        }
    ) {
        Text(
            text = "এই তথ্য শুধু এই ফোনে থাকে / This data stays on this phone.",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = secondaryText,
            modifier = Modifier.testTag("island_diagnostics_privacy_note")
        )

        DiagnosticsSectionCard(
            title = "Last 5 process exit reasons",
            body = if (!loaded) {
                "Loading..."
            } else {
                snapshot.exitReasonsText.ifBlank { "No exit reasons recorded yet (Android 11+)." }
            },
            testTag = "island_diagnostics_exit_reasons"
        )

        DiagnosticsSectionCard(
            title = "Last crash (first 12 lines)",
            body = if (!loaded) {
                "Loading..."
            } else {
                snapshot.lastCrashPreview.ifBlank { "No crashes recorded." }
            },
            testTag = "island_diagnostics_last_crash"
        )

        DiagnosticsSectionCard(
            title = "Service log (last 15 lines)",
            body = if (!loaded) {
                "Loading..."
            } else {
                snapshot.serviceLogPreview.ifBlank { "No service events recorded yet." }
            },
            testTag = "island_diagnostics_service_log"
        )
    }
}

@Composable
private fun DiagnosticsSectionCard(
    title: String,
    body: String,
    testTag: String
) {
    val palette = LocalAbirPalette.current
    val secondaryText = glassDialogSecondaryTextColor(palette.isDark)
    AbirGlassSurface(
        shape = RoundedCornerShape(16.dp),
        strength = AbirGlassStrength.Soft,
        drawShadow = false,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                ),
                color = secondaryText
            )
        }
    }
}

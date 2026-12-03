package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PrivateMediaEntity
import com.example.ui.components.AbirIcons
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration

private val PresetSecurityQuestions = listOf(
    "First pet's name",
    "Birth city",
    "Mother's maiden name",
    "Favorite movie"
)

@Composable
fun PrivateFolderScreen(
    hasPinConfigured: Boolean,
    securityQuestion: String?,
    isUnlocked: Boolean,
    items: List<PrivateMediaEntity>,
    onBack: () -> Unit,
    onSetupPin: (pin: String, question: String, answer: String) -> Boolean,
    onUnlockWithPin: (String) -> Boolean,
    onResetPinWithAnswer: (answer: String, newPin: String) -> String?,
    onLockFolder: () -> Unit,
    onImportAudio: () -> Unit,
    onImportVideo: () -> Unit,
    onPlayItem: (PrivateMediaEntity) -> Unit,
    onShareItem: (PrivateMediaEntity) -> Unit,
    onUnhideItem: (String) -> Unit
) {
    val palette = LocalAbirPalette.current
    var pinBuffer by remember(hasPinConfigured, isUnlocked) { mutableStateOf("") }
    var isChangingPin by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    var questionInput by remember(securityQuestion, isChangingPin) {
        mutableStateOf(securityQuestion?.takeIf { it.isNotBlank() } ?: PresetSecurityQuestions.first())
    }
    var answerInput by remember(isChangingPin) { mutableStateOf("") }

    var showForgotDialog by remember { mutableStateOf(false) }
    var recoveryAnswer by remember { mutableStateOf("") }
    var recoveryNewPin by remember { mutableStateOf("") }
    var recoveryError by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (isChangingPin) {
            isChangingPin = false
            pinBuffer = ""
            errorText = null
        } else {
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (isChangingPin) {
                        isChangingPin = false
                        pinBuffer = ""
                        errorText = null
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.testTag("private_back_button")
            ) {
                Icon(
                    imageVector = AbirIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.accent
                )
            }
            Text(
                text = "Private Folder",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (isUnlocked && !isChangingPin) {
                IconButton(
                    onClick = {
                        pinBuffer = ""
                        errorText = null
                        answerInput = ""
                        isChangingPin = true
                    },
                    modifier = Modifier.testTag("private_change_pin_button")
                ) {
                    Icon(
                        imageVector = AbirIcons.Settings,
                        contentDescription = "Change PIN",
                        tint = palette.accent
                    )
                }
                IconButton(
                    onClick = {
                        onLockFolder()
                        pinBuffer = ""
                    },
                    modifier = Modifier.testTag("private_lock_button")
                ) {
                    Icon(
                        imageVector = AbirIcons.Lock,
                        contentDescription = "Lock Folder",
                        tint = palette.accent
                    )
                }
            }
        }

        if (!isUnlocked || isChangingPin) {
            val isSettingUpPin = !hasPinConfigured || isChangingPin
            PinKeypadGate(
                title = when {
                    isChangingPin -> "Set New PIN"
                    !hasPinConfigured -> "Create Folder PIN"
                    else -> "Enter PIN"
                },
                pinLength = pinBuffer.length,
                errorText = errorText,
                isSettingUp = isSettingUpPin,
                questionInput = questionInput,
                onQuestionChange = { questionInput = it },
                answerInput = answerInput,
                onAnswerChange = {
                    answerInput = it
                    errorText = null
                },
                showForgotPin = hasPinConfigured && !isChangingPin,
                onForgotPinClick = {
                    recoveryAnswer = ""
                    recoveryNewPin = ""
                    recoveryError = null
                    showForgotDialog = true
                },
                onDigit = { digit ->
                    if (pinBuffer.length < 6) {
                        pinBuffer += digit
                        errorText = null
                    }
                },
                onBackspace = {
                    if (pinBuffer.isNotEmpty()) {
                        pinBuffer = pinBuffer.dropLast(1)
                        errorText = null
                    }
                },
                onSubmit = {
                    if (pinBuffer.length !in 4..6) {
                        errorText = "Enter 4 to 6 digits"
                    } else if (isSettingUpPin) {
                        if (!hasPinConfigured && (questionInput.isBlank() || answerInput.isBlank())) {
                            errorText = "Set a security question & answer"
                        } else if (isChangingPin && answerInput.isNotBlank() && questionInput.isBlank()) {
                            errorText = "Enter a security question"
                        } else {
                            val q = if (answerInput.isNotBlank()) questionInput else ""
                            val a = answerInput
                            if (onSetupPin(pinBuffer, q, a)) {
                                pinBuffer = ""
                                answerInput = ""
                                isChangingPin = false
                                errorText = null
                            } else {
                                errorText = "Invalid PIN"
                            }
                        }
                    } else {
                        if (onUnlockWithPin(pinBuffer)) {
                            pinBuffer = ""
                            errorText = null
                        } else {
                            pinBuffer = ""
                            errorText = "Incorrect PIN"
                        }
                    }
                }
            )
        } else {
            val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(boundaryNestedScroll),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onImportAudio,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("private_add_audio_button")
                        ) {
                            Icon(AbirIcons.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Audio", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onImportVideo,
                            border = BorderStroke(1.dp, palette.glassBorder),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("private_add_video_button")
                        ) {
                            Icon(AbirIcons.VideoFile, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Video", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        }
                    }
                }

                if (items.isEmpty()) {
                    item {
                        EmptyStateGlassCard(
                            icon = AbirIcons.Lock,
                            title = "Private Folder Empty"
                        )
                    }
                } else {
                    items(items, key = { it.uri }) { item ->
                        val isVideo = item.mediaType == "VIDEO"
                        LiquidGlassCard(
                            cornerRadius = 18.dp,
                            onClick = { onPlayItem(item) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.accentGlow),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isVideo) AbirIcons.VideoFile else AbirIcons.AudioFile,
                                        contentDescription = null,
                                        tint = palette.accent
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.durationMs > 0L) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = formatDuration(item.durationMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                                IconButton(onClick = { onShareItem(item) }) {
                                    Icon(
                                        imageVector = AbirIcons.Share,
                                        contentDescription = "Share",
                                        tint = palette.textSecondary
                                    )
                                }
                                IconButton(onClick = { onUnhideItem(item.uri) }) {
                                    Icon(
                                        imageVector = AbirIcons.LockOpen,
                                        contentDescription = "Unhide",
                                        tint = palette.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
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
                    Text("Recover PIN", fontWeight = FontWeight.ExtraBold)
                }
            },
            text = {
                if (securityQuestion.isNullOrBlank()) {
                    Text(
                        text = "No security question was configured for this folder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassCard(cornerRadius = 14.dp) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Security Question",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = securityQuestion,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                        }

                        OutlinedTextField(
                            value = recoveryAnswer,
                            onValueChange = {
                                recoveryAnswer = it
                                recoveryError = null
                            },
                            label = { Text("Your Answer", fontWeight = FontWeight.Bold) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("private_recovery_answer_input")
                        )

                        OutlinedTextField(
                            value = recoveryNewPin,
                            onValueChange = { next ->
                                recoveryNewPin = next.filter { it.isDigit() }.take(6)
                                recoveryError = null
                            },
                            label = { Text("New PIN (4-6 digits)", fontWeight = FontWeight.Bold) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("private_recovery_new_pin_input")
                        )

                        recoveryError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = ErrorCoral
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (!securityQuestion.isNullOrBlank()) {
                    Button(
                        onClick = {
                            val err = onResetPinWithAnswer(recoveryAnswer, recoveryNewPin)
                            if (err == null) {
                                showForgotDialog = false
                                pinBuffer = ""
                            } else {
                                recoveryError = err
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier.testTag("private_recovery_submit_button")
                    ) {
                        Text("Reset PIN", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun PinKeypadGate(
    title: String,
    pinLength: Int,
    errorText: String?,
    isSettingUp: Boolean,
    questionInput: String,
    onQuestionChange: (String) -> Unit,
    answerInput: String,
    onAnswerChange: (String) -> Unit,
    showForgotPin: Boolean,
    onForgotPinClick: () -> Unit,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit
) {
    val palette = LocalAbirPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (isSettingUp) Arrangement.Top else Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(palette.accentGlow),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AbirIcons.Lock,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = palette.textPrimary
        )
        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(6) { index ->
                val filled = index < pinLength
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (filled) palette.accent else palette.glassSurface)
                        .border(
                            1.5.dp,
                            if (filled) palette.accent else palette.glassBorder,
                            CircleShape
                        )
                )
            }
        }

        if (errorText != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = ErrorCoral
            )
        } else {
            Spacer(modifier = Modifier.height(20.dp))
        }

        if (isSettingUp) {
            LiquidGlassCard(
                cornerRadius = 20.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "PIN Recovery Question",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PresetSecurityQuestions) { preset ->
                            LiquidGlassChip(
                                label = preset,
                                selected = questionInput == preset,
                                onClick = { onQuestionChange(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = questionInput,
                        onValueChange = onQuestionChange,
                        label = { Text("Security Question", fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.glassBorder,
                            focusedContainerColor = palette.glassSurface,
                            unfocusedContainerColor = palette.glassSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("private_security_question_input")
                    )
                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = onAnswerChange,
                        label = { Text("Security Answer", fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.glassBorder,
                            focusedContainerColor = palette.glassSurface,
                            unfocusedContainerColor = palette.glassSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("private_security_answer_input")
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    row.forEach { d ->
                        KeypadCircleButton(
                            label = d,
                            onClick = { onDigit(d) },
                            modifier = Modifier.testTag("pin_key_$d")
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Surface(
                    onClick = onBackspace,
                    shape = CircleShape,
                    color = palette.glassSurface,
                    border = BorderStroke(1.dp, palette.glassBorder),
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("pin_key_backspace")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AbirIcons.Backspace,
                            contentDescription = "Backspace",
                            tint = palette.textPrimary
                        )
                    }
                }
                KeypadCircleButton(
                    label = "0",
                    onClick = { onDigit("0") },
                    modifier = Modifier.testTag("pin_key_0")
                )
                Surface(
                    onClick = onSubmit,
                    shape = CircleShape,
                    color = palette.accent,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("pin_key_submit")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AbirIcons.Check,
                            contentDescription = "Unlock",
                            tint = palette.onAccent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        if (showForgotPin) {
            Spacer(modifier = Modifier.height(14.dp))
            TextButton(
                onClick = onForgotPinClick,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("private_forgot_pin_button")
            ) {
                Icon(
                    imageVector = AbirIcons.HelpOutline,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Forgot PIN?",
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
            }
        }
    }
}

@Composable
private fun KeypadCircleButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.glassSurfaceElevated,
        border = BorderStroke(1.dp, palette.glassBorder),
        modifier = modifier.size(72.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary
            )
        }
    }
}

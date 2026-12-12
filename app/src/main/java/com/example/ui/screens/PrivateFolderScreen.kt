package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.PrivateMediaEntity
import com.example.model.PrivateLockType
import com.example.ui.MainViewModel
import com.example.ui.components.AbirIcons
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassSegmentedBar
import com.example.ui.components.LiquidGlassToggle
import com.example.ui.components.accentGlowHalo
import com.example.ui.components.rememberBoundaryVibrationState
import com.example.ui.theme.AbirOptionColors
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatDuration
import kotlin.math.hypot

private val PresetSecurityQuestions = listOf(
    "First pet's name",
    "Birth city",
    "Mother's maiden name",
    "Favorite movie"
)

@Composable
fun PrivateFolderScreen(
    hasLockConfigured: Boolean,
    lockType: PrivateLockType,
    touchLockEnabled: Boolean,
    securityQuestion: String?,
    isUnlocked: Boolean,
    items: List<PrivateMediaEntity>,
    onBack: () -> Unit,
    onSetupLock: (lockType: PrivateLockType, secret: String, question: String, answer: String) -> Boolean,
    onUnlockWithSecret: (String) -> Boolean,
    onUnlockWithBiometric: () -> Unit,
    onToggleTouchLock: (Boolean) -> Unit,
    onResetLockWithAnswer: (answer: String, newLockType: PrivateLockType, newSecret: String) -> String?,
    onLockFolder: () -> Unit,
    onImportAudio: () -> Unit,
    onImportVideo: () -> Unit,
    onPlayItem: (PrivateMediaEntity) -> Unit,
    onShareItem: (PrivateMediaEntity) -> Unit,
    onUnhideItem: (String) -> Unit
) {
    val palette = LocalAbirPalette.current
    var isChangingLock by remember { mutableStateOf(false) }
    var draftLockType by remember(lockType, hasLockConfigured, isChangingLock) {
        mutableStateOf(lockType)
    }
    val activeLockType = if (!hasLockConfigured || isChangingLock) draftLockType else lockType

    var pinBuffer by remember(hasLockConfigured, isUnlocked, activeLockType) { mutableStateOf("") }
    var patternNodes by remember(hasLockConfigured, isUnlocked, activeLockType) { mutableStateOf<List<Int>>(emptyList()) }
    var passwordInput by remember(hasLockConfigured, isUnlocked, activeLockType) { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorText by remember(activeLockType) { mutableStateOf<String?>(null) }

    var questionInput by remember(securityQuestion, isChangingLock) {
        mutableStateOf(securityQuestion?.takeIf { it.isNotBlank() } ?: PresetSecurityQuestions.first())
    }
    var answerInput by remember(isChangingLock) { mutableStateOf("") }

    var showForgotDialog by remember { mutableStateOf(false) }
    var recoveryAnswer by remember { mutableStateOf("") }
    var recoveryLockType by remember(lockType) { mutableStateOf(lockType) }
    var recoveryNewPin by remember { mutableStateOf("") }
    var recoveryPatternNodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var recoveryPassword by remember { mutableStateOf("") }
    var showRecoveryPassword by remember { mutableStateOf(false) }
    var recoveryError by remember { mutableStateOf<String?>(null) }
    var biometricPromptedOnEntry by remember(isUnlocked, isChangingLock) { mutableStateOf(false) }

    val vaultTint = palette.optionTint(AbirOptionColors.VaultTeal, AbirOptionColors.VaultBlue)
    val mediaTint = palette.optionTint(AbirOptionColors.NetworkIndigo, AbirOptionColors.OutputViolet)

    // Automatically surface Touch Lock biometric prompt once when opening locked vault
    LaunchedEffect(hasLockConfigured, isUnlocked, isChangingLock, touchLockEnabled) {
        if (hasLockConfigured && !isUnlocked && !isChangingLock && touchLockEnabled && !biometricPromptedOnEntry) {
            biometricPromptedOnEntry = true
            onUnlockWithBiometric()
        }
    }

    fun submitSetupSecret(secret: String) {
        val validErr = MainViewModel.validateVaultSecret(activeLockType, secret)
        if (validErr != null) {
            errorText = validErr
            return
        }
        if (!hasLockConfigured && (questionInput.isBlank() || answerInput.isBlank())) {
            errorText = "Set a security question & answer"
            return
        }
        if (isChangingLock && answerInput.isNotBlank() && questionInput.isBlank()) {
            errorText = "Enter a security question"
            return
        }
        val q = if (answerInput.isNotBlank()) questionInput else ""
        val a = answerInput
        if (onSetupLock(activeLockType, secret, q, a)) {
            pinBuffer = ""
            patternNodes = emptyList()
            passwordInput = ""
            answerInput = ""
            isChangingLock = false
            errorText = null
        } else {
            errorText = "Unable to save ${activeLockType.label}"
        }
    }

    fun submitUnlockSecret(secret: String) {
        if (onUnlockWithSecret(secret)) {
            pinBuffer = ""
            patternNodes = emptyList()
            passwordInput = ""
            errorText = null
        } else {
            pinBuffer = ""
            patternNodes = emptyList()
            errorText = when (activeLockType) {
                PrivateLockType.PIN -> "Incorrect PIN"
                PrivateLockType.PATTERN -> "Incorrect pattern"
                PrivateLockType.ALPHANUMERIC -> "Incorrect password"
            }
        }
    }

    BackHandler {
        if (isChangingLock) {
            isChangingLock = false
            pinBuffer = ""
            patternNodes = emptyList()
            passwordInput = ""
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
                    if (isChangingLock) {
                        isChangingLock = false
                        pinBuffer = ""
                        patternNodes = emptyList()
                        passwordInput = ""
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
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (isUnlocked && !isChangingLock) {
                IconButton(
                    onClick = {
                        pinBuffer = ""
                        patternNodes = emptyList()
                        passwordInput = ""
                        errorText = null
                        answerInput = ""
                        draftLockType = lockType
                        isChangingLock = true
                    },
                    modifier = Modifier.testTag("private_change_pin_button")
                ) {
                    Icon(
                        imageVector = AbirIcons.Settings,
                        contentDescription = "Change Lock",
                        tint = palette.accent
                    )
                }
                IconButton(
                    onClick = {
                        onLockFolder()
                        pinBuffer = ""
                        patternNodes = emptyList()
                        passwordInput = ""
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

        if (!isUnlocked || isChangingLock) {
            val isSettingUp = !hasLockConfigured || isChangingLock
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (isSettingUp) Arrangement.Top else Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(AbirOptionColors.VaultTeal, AbirOptionColors.VaultBlue)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (activeLockType) {
                            PrivateLockType.PIN -> AbirIcons.Lock
                            PrivateLockType.PATTERN -> AbirIcons.PatternGrid
                            PrivateLockType.ALPHANUMERIC -> AbirIcons.Key
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = when {
                        isChangingLock -> "Set New ${activeLockType.label}"
                        !hasLockConfigured -> "Create Folder Lock"
                        else -> "Unlock with ${activeLockType.label}"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )

                if (isSettingUp) {
                    Spacer(modifier = Modifier.height(14.dp))
                    LiquidGlassSegmentedBar(
                        options = PrivateLockType.entries,
                        selectedOption = draftLockType,
                        labelFor = { it.label },
                        onSelectOption = { mode ->
                            draftLockType = mode
                            pinBuffer = ""
                            patternNodes = emptyList()
                            passwordInput = ""
                            errorText = null
                        },
                        testTagFor = { "private_mode_${it.name.lowercase()}" }
                    )
                }

                if (errorText != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = ErrorCoral
                    )
                } else {
                    Spacer(modifier = Modifier.height(14.dp))
                }

                if (isSettingUp) {
                    SecurityRecoverySetupCard(
                        questionInput = questionInput,
                        onQuestionChange = { questionInput = it },
                        answerInput = answerInput,
                        onAnswerChange = {
                            answerInput = it
                            errorText = null
                        }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                when (activeLockType) {
                    PrivateLockType.PIN -> {
                        PinKeypadBody(
                            pinLength = pinBuffer.length,
                            onDigit = { d ->
                                if (pinBuffer.length < 6) {
                                    pinBuffer += d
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
                                } else if (isSettingUp) {
                                    submitSetupSecret(pinBuffer)
                                } else {
                                    submitUnlockSecret(pinBuffer)
                                }
                            }
                        )
                    }

                    PrivateLockType.PATTERN -> {
                        PatternLockPad(
                            selectedNodes = patternNodes,
                            onNodesChanged = {
                                patternNodes = it
                                errorText = null
                            },
                            onPatternComplete = { nodes ->
                                val secret = MainViewModel.formatPatternNodes(nodes)
                                if (nodes.size < 4) {
                                    errorText = "Connect at least 4 dots"
                                    if (!isSettingUp) patternNodes = emptyList()
                                } else if (!isSettingUp) {
                                    submitUnlockSecret(secret)
                                }
                            },
                            padSize = 252.dp,
                            modifier = Modifier.testTag("private_pattern_pad")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (isSettingUp) {
                                if (patternNodes.size >= 4) "Pattern drawn (${patternNodes.size} dots)"
                                else "Draw a pattern connecting 4+ dots"
                            } else {
                                "Connect dots to unlock"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textSecondary
                        )
                        if (isSettingUp) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        patternNodes = emptyList()
                                        errorText = null
                                    },
                                    border = BorderStroke(1.dp, palette.glassBorder),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("private_pattern_clear_button")
                                ) {
                                    Text("Clear", fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                                }
                                Button(
                                    onClick = {
                                        submitSetupSecret(MainViewModel.formatPatternNodes(patternNodes))
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("private_pattern_save_button")
                                ) {
                                    Icon(AbirIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save Pattern", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    PrivateLockType.ALPHANUMERIC -> {
                        LiquidGlassCard(
                            cornerRadius = 20.dp,
                            gradientColors = vaultTint.gradientColors,
                            borderAccentColor = vaultTint.accent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = passwordInput,
                                    onValueChange = {
                                        passwordInput = it
                                        errorText = null
                                    },
                                    label = {
                                        Text(
                                            if (isSettingUp) "Password (letters & numbers)" else "Enter Password",
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    },
                                    singleLine = true,
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showPassword = !showPassword }) {
                                            Icon(
                                                imageVector = if (showPassword) AbirIcons.VisibilityOff else AbirIcons.Visibility,
                                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                                tint = palette.accent
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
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
                                        .testTag("private_password_input")
                                )
                                Button(
                                    onClick = {
                                        if (isSettingUp) submitSetupSecret(passwordInput)
                                        else submitUnlockSecret(passwordInput)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("private_password_submit_button")
                                ) {
                                    Icon(AbirIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isSettingUp) "Save Password" else "Unlock Vault",
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isSettingUp && touchLockEnabled) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onUnlockWithBiometric,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AbirOptionColors.VaultTeal,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("private_biometric_unlock_button")
                    ) {
                        Icon(AbirIcons.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unlock with Touch Lock", fontWeight = FontWeight.ExtraBold)
                    }
                }

                if (hasLockConfigured && !isChangingLock) {
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(
                        onClick = {
                            recoveryAnswer = ""
                            recoveryLockType = lockType
                            recoveryNewPin = ""
                            recoveryPatternNodes = emptyList()
                            recoveryPassword = ""
                            recoveryError = null
                            showForgotDialog = true
                        },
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
                            text = "Forgot Lock?",
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accent
                        )
                    }
                }
            }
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
                // Touch Lock & Active Lock Type Card
                item {
                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        gradientColors = vaultTint.gradientColors,
                        borderAccentColor = vaultTint.accent
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(AbirOptionColors.VaultTeal, AbirOptionColors.VaultBlue)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AbirIcons.Fingerprint,
                                    contentDescription = "Touch Lock",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Touch Lock",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Active Lock: ${lockType.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = vaultTint.accent
                                )
                            }
                            LiquidGlassToggle(
                                checked = touchLockEnabled,
                                onCheckedChange = onToggleTouchLock,
                                accentColor = vaultTint.accent,
                                modifier = Modifier.testTag("private_touch_lock_switch")
                            )
                        }
                    }
                }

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
                            Text("Add Audio", fontWeight = FontWeight.ExtraBold)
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
                            Text("Add Video", fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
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
                        val rowTint = if (isVideo) {
                            palette.optionTint(AbirOptionColors.VideoBlue, AbirOptionColors.VideoCyan)
                        } else {
                            mediaTint
                        }
                        LiquidGlassCard(
                            cornerRadius = 18.dp,
                            gradientColors = rowTint.gradientColors,
                            borderAccentColor = rowTint.accent,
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
                                        .background(
                                            Brush.linearGradient(
                                                if (isVideo) {
                                                    listOf(AbirOptionColors.VideoBlue, AbirOptionColors.VideoCyan)
                                                } else {
                                                    listOf(AbirOptionColors.NetworkIndigo, AbirOptionColors.OutputViolet)
                                                }
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isVideo) AbirIcons.VideoFile else AbirIcons.AudioFile,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.durationMs > 0L) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = formatDuration(item.durationMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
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
                                        tint = rowTint.accent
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
        val recoveryFieldColors = OutlinedTextFieldDefaults.colors(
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
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = palette.glassSurfaceElevated,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AbirIcons.HelpOutline,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Recover Lock", fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                }
            },
            text = {
                if (securityQuestion.isNullOrBlank()) {
                    Text(
                        text = "No security question was configured for this folder.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    )
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassCard(cornerRadius = 14.dp) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Security Question",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.accent
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = securityQuestion,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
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
                            colors = recoveryFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("private_recovery_answer_input")
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(PrivateLockType.entries) { mode ->
                                LiquidGlassChip(
                                    label = mode.label,
                                    selected = mode == recoveryLockType,
                                    onClick = {
                                        recoveryLockType = mode
                                        recoveryError = null
                                    }
                                )
                            }
                        }

                        when (recoveryLockType) {
                            PrivateLockType.PIN -> {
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
                                    colors = recoveryFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("private_recovery_new_pin_input")
                                )
                            }

                            PrivateLockType.PATTERN -> {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PatternLockPad(
                                        selectedNodes = recoveryPatternNodes,
                                        onNodesChanged = {
                                            recoveryPatternNodes = it
                                            recoveryError = null
                                        },
                                        onPatternComplete = { recoveryPatternNodes = it },
                                        padSize = 188.dp
                                    )
                                }
                            }

                            PrivateLockType.ALPHANUMERIC -> {
                                OutlinedTextField(
                                    value = recoveryPassword,
                                    onValueChange = {
                                        recoveryPassword = it
                                        recoveryError = null
                                    },
                                    label = { Text("New Password (4+ chars)", fontWeight = FontWeight.Bold) },
                                    singleLine = true,
                                    visualTransformation = if (showRecoveryPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showRecoveryPassword = !showRecoveryPassword }) {
                                            Icon(
                                                imageVector = if (showRecoveryPassword) AbirIcons.VisibilityOff else AbirIcons.Visibility,
                                                contentDescription = null,
                                                tint = palette.accent
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = recoveryFieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        recoveryError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.ExtraBold,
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
                            val newSecret = when (recoveryLockType) {
                                PrivateLockType.PIN -> recoveryNewPin
                                PrivateLockType.PATTERN -> MainViewModel.formatPatternNodes(recoveryPatternNodes)
                                PrivateLockType.ALPHANUMERIC -> recoveryPassword
                            }
                            val err = onResetLockWithAnswer(recoveryAnswer, recoveryLockType, newSecret)
                            if (err == null) {
                                showForgotDialog = false
                                pinBuffer = ""
                                patternNodes = emptyList()
                                passwordInput = ""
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
                        Text("Reset Lock", fontWeight = FontWeight.ExtraBold)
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
private fun SecurityRecoverySetupCard(
    questionInput: String,
    onQuestionChange: (String) -> Unit,
    answerInput: String,
    onAnswerChange: (String) -> Unit
) {
    val palette = LocalAbirPalette.current
    LiquidGlassCard(
        cornerRadius = 20.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Lock Recovery Question",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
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
                    .testTag("private_security_question_input")
            )
            OutlinedTextField(
                value = answerInput,
                onValueChange = onAnswerChange,
                label = { Text("Security Answer", fontWeight = FontWeight.Bold) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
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
                    .testTag("private_security_answer_input")
            )
        }
    }
}

@Composable
private fun PatternLockPad(
    selectedNodes: List<Int>,
    onNodesChanged: (List<Int>) -> Unit,
    onPatternComplete: (List<Int>) -> Unit,
    padSize: Dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val haptics = LocalHapticFeedback.current
    var fingerOffset by remember { mutableStateOf<Offset?>(null) }
    val latestNodes by rememberUpdatedState(selectedNodes)
    val latestOnNodesChanged by rememberUpdatedState(onNodesChanged)
    val latestOnComplete by rememberUpdatedState(onPatternComplete)

    LiquidGlassCard(
        cornerRadius = 24.dp,
        modifier = modifier.size(padSize)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    fun nodeCenter(idx: Int): Offset {
                        val row = idx / 3
                        val col = idx % 3
                        val cellW = size.width / 3f
                        val cellH = size.height / 3f
                        return Offset((col + 0.5f) * cellW, (row + 0.5f) * cellH)
                    }

                    fun midpointIfNeeded(from: Int, to: Int): Int? {
                        val r1 = from / 3
                        val c1 = from % 3
                        val r2 = to / 3
                        val c2 = to % 3
                        return if ((r1 + r2) % 2 == 0 && (c1 + c2) % 2 == 0) {
                            ((r1 + r2) / 2) * 3 + ((c1 + c2) / 2)
                        } else null
                    }

                    fun hitNode(pos: Offset): Int? {
                        val hitRadius = (size.width / 3f) * 0.38f
                        return (0 until 9).firstOrNull { idx ->
                            val center = nodeCenter(idx)
                            hypot(pos.x - center.x, pos.y - center.y) <= hitRadius
                        }
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        var activeList = emptyList<Int>()
                        hitNode(down.position)?.let { first ->
                            activeList = listOf(first)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        fingerOffset = down.position
                        latestOnNodesChanged(activeList)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                fingerOffset = null
                                if (activeList.isNotEmpty()) {
                                    latestOnComplete(activeList)
                                }
                                break
                            }
                            change.consume()
                            fingerOffset = change.position
                            val hit = hitNode(change.position)
                            if (hit != null && hit !in activeList) {
                                val nextList = activeList.toMutableList()
                                activeList.lastOrNull()?.let { prev ->
                                    val mid = midpointIfNeeded(prev, hit)
                                    if (mid != null && mid !in nextList) {
                                        nextList += mid
                                    }
                                }
                                nextList += hit
                                activeList = nextList
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestOnNodesChanged(activeList)
                            }
                        }
                    }
                }
        ) {
            val cellW = size.width / 3f
            val cellH = size.height / 3f
            fun centerOf(idx: Int): Offset {
                val r = idx / 3
                val c = idx % 3
                return Offset((c + 0.5f) * cellW, (r + 0.5f) * cellH)
            }

            if (selectedNodes.size >= 2) {
                for (i in 0 until selectedNodes.lastIndex) {
                    val p1 = centerOf(selectedNodes[i])
                    val p2 = centerOf(selectedNodes[i + 1])
                    drawLine(
                        brush = Brush.linearGradient(
                            listOf(palette.accent, AbirOptionColors.VaultTeal)
                        ),
                        start = p1,
                        end = p2,
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            val currentFinger = fingerOffset
            if (currentFinger != null && selectedNodes.isNotEmpty()) {
                drawLine(
                    color = palette.accent.copy(alpha = 0.65f),
                    start = centerOf(selectedNodes.last()),
                    end = currentFinger,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            for (idx in 0 until 9) {
                val center = centerOf(idx)
                val selected = idx in selectedNodes
                if (selected) {
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.25f),
                        radius = 22.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = palette.accent,
                        radius = 10.dp.toPx(),
                        center = center
                    )
                } else {
                    drawCircle(
                        color = palette.glassBorder,
                        radius = 16.dp.toPx(),
                        center = center,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
                    )
                    drawCircle(
                        color = palette.textSecondary.copy(alpha = 0.72f),
                        radius = 6.dp.toPx(),
                        center = center
                    )
                }
            }
        }
    }
}

@Composable
private fun PinKeypadBody(
    pinLength: Int,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit
) {
    val palette = LocalAbirPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
        Spacer(modifier = Modifier.height(18.dp))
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

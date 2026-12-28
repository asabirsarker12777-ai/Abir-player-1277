package com.example.ui.screens

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PrivateMediaEntity
import com.example.model.PrivateLockType
import com.example.ui.MainViewModel
import com.example.ui.components.AbirGlassDefaults
import com.example.ui.components.AbirGlassStrength
import com.example.ui.components.AbirGlassSurface
import com.example.ui.components.AbirIcons
import com.example.ui.components.ArtworkThumbnail
import com.example.ui.components.GlassDialogPillButton
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassDialogFrame
import com.example.ui.components.LiquidGlassSegmentedBar
import com.example.ui.components.LiquidGlassToggle
import com.example.ui.components.abirGlass
import com.example.ui.components.glassDialogSecondaryTextColor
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

private val FieldShape = RoundedCornerShape(16.dp)
private val CardShape = RoundedCornerShape(22.dp)
private val ItemCardShape = RoundedCornerShape(20.dp)
private val PillShape = RoundedCornerShape(50)

@Immutable
private data class PrivateGlassColors(
    val isDark: Boolean,
    val accent: Color,
    val accentContrast: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

@Composable
private fun rememberPrivateGlassColors(): PrivateGlassColors {
    val palette = LocalAbirPalette.current
    return remember(palette.isDark, palette.accent, palette.onAccent, palette.textPrimary) {
        val isDarkMono = palette.isDark && AbirGlassDefaults.isDarkAccent(palette.accent)
        val displayAccent = if (isDarkMono) Color.White else palette.accent
        val contrastAccent = if (palette.isDark) {
            displayAccent
        } else {
            darkenForLightContrast(displayAccent)
        }
        val secondary = if (palette.isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF4A4F5C)
        PrivateGlassColors(
            isDark = palette.isDark,
            accent = displayAccent,
            accentContrast = contrastAccent,
            onAccent = if (isDarkMono) Color(0xFF101319) else palette.onAccent,
            textPrimary = palette.textPrimary,
            textSecondary = secondary
        )
    }
}

private fun darkenForLightContrast(accent: Color): Color {
    var candidate = accent
    var steps = 0
    while (steps < 10) {
        val lum = candidate.luminance()
        val ratio = (0.85f + 0.05f) / (lum + 0.05f)
        if (ratio >= 4.5f) return candidate
        candidate = Color(
            red = (candidate.red * 0.82f).coerceIn(0f, 1f),
            green = (candidate.green * 0.82f).coerceIn(0f, 1f),
            blue = (candidate.blue * 0.82f).coerceIn(0f, 1f),
            alpha = 1f
        )
        steps++
    }
    return candidate
}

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
    val colors = rememberPrivateGlassColors()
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

    val handleBack = {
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

    BackHandler(onBack = handleBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Minimal top navigation bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AbirGlassSurface(
                onClick = handleBack,
                shape = CircleShape,
                strength = AbirGlassStrength.Soft,
                drawShadow = false,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("private_back_button")
            ) {
                Icon(
                    imageVector = AbirIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.accentContrast,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Private Folder",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isUnlocked && !isChangingLock) {
                GlassTextActionButton(
                    label = "Change lock",
                    icon = AbirIcons.Settings,
                    contentColor = colors.accentContrast,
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
                )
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
                LockHeroHeader(
                    activeLockType = activeLockType,
                    subtitle = when {
                        isChangingLock -> "Set up your lock"
                        !hasLockConfigured -> "Set up your lock"
                        activeLockType == PrivateLockType.PIN -> "Enter your PIN"
                        activeLockType == PrivateLockType.PATTERN -> "Draw your pattern"
                        else -> "Enter your password"
                    },
                    colors = colors
                )

                if (isSettingUp) {
                    Spacer(modifier = Modifier.height(18.dp))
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
                        testTagFor = { "private_mode_${it.name.lowercase()}" },
                        modifier = Modifier.widthIn(max = 420.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    SecurityRecoverySetupCard(
                        questionInput = questionInput,
                        onQuestionChange = { questionInput = it },
                        answerInput = answerInput,
                        onAnswerChange = {
                            answerInput = it
                            errorText = null
                        },
                        colors = colors
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                } else {
                    Spacer(modifier = Modifier.height(22.dp))
                }

                when (activeLockType) {
                    PrivateLockType.PIN -> {
                        val showBiometricKey = !isSettingUp && touchLockEnabled && pinBuffer.isEmpty()
                        PinDotsRow(
                            pinLength = pinBuffer.length,
                            colors = colors
                        )
                        if (errorText != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            ErrorGlassChip(text = errorText.orEmpty(), isDark = colors.isDark)
                            Spacer(modifier = Modifier.height(14.dp))
                        } else {
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                        PinKeypadGrid(
                            showBiometricKey = showBiometricKey,
                            colors = colors,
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
                            onBiometric = onUnlockWithBiometric,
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
                            padSize = 264.dp,
                            colors = colors,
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
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary
                        )
                        if (errorText != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            ErrorGlassChip(text = errorText.orEmpty(), isDark = colors.isDark)
                        }
                        if (isSettingUp) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier
                                    .widthIn(max = 420.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AbirGlassSurface(
                                    onClick = {
                                        patternNodes = emptyList()
                                        errorText = null
                                    },
                                    shape = FieldShape,
                                    strength = AbirGlassStrength.Soft,
                                    drawShadow = false,
                                    borderBrighter = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 50.dp)
                                        .testTag("private_pattern_clear_button")
                                ) {
                                    Text(
                                        text = "Clear",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                }
                                AccentGradientButton(
                                    label = "Save Pattern",
                                    icon = AbirIcons.Check,
                                    enabled = patternNodes.size >= 4,
                                    colors = colors,
                                    onClick = {
                                        submitSetupSecret(MainViewModel.formatPatternNodes(patternNodes))
                                    },
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .testTag("private_pattern_save_button")
                                )
                            }
                        }
                    }

                    PrivateLockType.ALPHANUMERIC -> {
                        AbirGlassSurface(
                            shape = CardShape,
                            strength = AbirGlassStrength.Normal,
                            elevated = true,
                            modifier = Modifier
                                .widthIn(max = 420.dp)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    singleLine = true,
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showPassword = !showPassword }) {
                                            Icon(
                                                imageVector = if (showPassword) AbirIcons.VisibilityOff else AbirIcons.Visibility,
                                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                                tint = colors.accentContrast
                                            )
                                        }
                                    },
                                    shape = FieldShape,
                                    colors = glassTextFieldColors(colors),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("private_password_input")
                                )
                                AccentGradientButton(
                                    label = if (isSettingUp) "Save Password" else "Unlock Vault",
                                    icon = AbirIcons.Check,
                                    enabled = passwordInput.isNotBlank(),
                                    colors = colors,
                                    onClick = {
                                        if (isSettingUp) submitSetupSecret(passwordInput)
                                        else submitUnlockSecret(passwordInput)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("private_password_submit_button")
                                )
                            }
                        }
                        if (errorText != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            ErrorGlassChip(text = errorText.orEmpty(), isDark = colors.isDark)
                        }
                    }
                }

                if (!isSettingUp && touchLockEnabled && activeLockType != PrivateLockType.PIN) {
                    Spacer(modifier = Modifier.height(18.dp))
                    AbirGlassSurface(
                        onClick = onUnlockWithBiometric,
                        shape = PillShape,
                        strength = AbirGlassStrength.Normal,
                        drawShadow = false,
                        accentTint = colors.accent,
                        accentFillAlpha = if (colors.isDark) 0.16f else 0.12f,
                        borderTint = colors.accent.copy(alpha = 0.65f),
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("private_biometric_unlock_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        ) {
                            Icon(
                                imageVector = AbirIcons.Fingerprint,
                                contentDescription = null,
                                tint = colors.accentContrast,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Unlock with Touch Lock",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                if (hasLockConfigured && !isChangingLock) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassTextActionButton(
                            label = if (activeLockType == PrivateLockType.PIN) "Forgot PIN" else "Forgot Lock?",
                            icon = AbirIcons.HelpOutline,
                            contentColor = colors.accentContrast,
                            onClick = {
                                recoveryAnswer = ""
                                recoveryLockType = lockType
                                recoveryNewPin = ""
                                recoveryPatternNodes = emptyList()
                                recoveryPassword = ""
                                recoveryError = null
                                showForgotDialog = true
                            },
                            modifier = Modifier.testTag("private_forgot_pin_button")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        } else {
            val (listState, boundaryNestedScroll) = rememberBoundaryVibrationState()
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                        .nestedScroll(boundaryNestedScroll),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Vault glass header card: item count + lock button + Touch Lock toggle
                    item(key = "vault_header") {
                        AbirGlassSurface(
                            shape = CardShape,
                            strength = AbirGlassStrength.Normal,
                            elevated = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .abirGlass(
                                                shape = RoundedCornerShape(14.dp),
                                                strength = AbirGlassStrength.Soft,
                                                isDark = colors.isDark,
                                                drawShadow = false,
                                                accentTint = colors.accent,
                                                accentFillAlpha = if (colors.isDark) 0.18f else 0.14f,
                                                borderTint = colors.accent.copy(alpha = 0.55f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = AbirIcons.LockOpen,
                                            contentDescription = null,
                                            tint = colors.accentContrast,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${items.size} hidden ${if (items.size == 1) "item" else "items"}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "Active Lock: ${lockType.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textSecondary
                                        )
                                    }
                                    AbirGlassSurface(
                                        onClick = {
                                            onLockFolder()
                                            pinBuffer = ""
                                            patternNodes = emptyList()
                                            passwordInput = ""
                                        },
                                        shape = PillShape,
                                        strength = AbirGlassStrength.Soft,
                                        drawShadow = false,
                                        accentTint = colors.accent,
                                        accentFillAlpha = if (colors.isDark) 0.16f else 0.12f,
                                        borderTint = colors.accent.copy(alpha = 0.60f),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("private_lock_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        ) {
                                            Icon(
                                                imageVector = AbirIcons.Lock,
                                                contentDescription = "Lock Folder",
                                                tint = colors.accentContrast,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Lock",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textPrimary
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .abirGlass(
                                            shape = RoundedCornerShape(16.dp),
                                            strength = AbirGlassStrength.Soft,
                                            isDark = colors.isDark,
                                            drawShadow = false
                                        )
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AbirIcons.Fingerprint,
                                        contentDescription = "Touch Lock",
                                        tint = colors.accentContrast,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Touch Lock",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "Unlock with biometric sensor",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    LiquidGlassToggle(
                                        checked = touchLockEnabled,
                                        onCheckedChange = onToggleTouchLock,
                                        accentColor = colors.accent,
                                        modifier = Modifier.testTag("private_touch_lock_switch")
                                    )
                                }
                            }
                        }
                    }

                    // Add Audio & Add Video glass action row
                    item(key = "vault_actions") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AccentGradientButton(
                                label = "Add Audio",
                                icon = AbirIcons.AudioFile,
                                enabled = true,
                                colors = colors,
                                onClick = onImportAudio,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("private_add_audio_button")
                            )
                            AbirGlassSurface(
                                onClick = onImportVideo,
                                shape = FieldShape,
                                strength = AbirGlassStrength.Normal,
                                drawShadow = false,
                                borderBrighter = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 50.dp)
                                    .testTag("private_add_video_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = AbirIcons.VideoFile,
                                        contentDescription = null,
                                        tint = colors.accentContrast,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Add Video",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (items.isEmpty()) {
                        item(key = "vault_empty") {
                            AbirGlassSurface(
                                shape = CardShape,
                                strength = AbirGlassStrength.Normal,
                                elevated = true,
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .abirGlass(
                                                shape = CircleShape,
                                                strength = AbirGlassStrength.Soft,
                                                isDark = colors.isDark,
                                                drawShadow = false,
                                                accentTint = colors.accent,
                                                accentFillAlpha = if (colors.isDark) 0.14f else 0.10f
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = AbirIcons.Lock,
                                            contentDescription = null,
                                            tint = colors.accentContrast,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Nothing hidden yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Add audio or video files above, or hide items from your library.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(items, key = { it.uri }, contentType = { "private_media" }) { item ->
                            PrivateVaultItemCard(
                                item = item,
                                colors = colors,
                                onPlay = { onPlayItem(item) },
                                onShare = { onShareItem(item) },
                                onUnhide = { onUnhideItem(item.uri) }
                            )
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
            cursorColor = colors.accentContrast,
            focusedLabelColor = colors.accentContrast,
            unfocusedLabelColor = glassDialogSecondaryTextColor(palette.isDark),
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = if (palette.isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.78f),
            focusedContainerColor = if (palette.isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.56f),
            unfocusedContainerColor = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.42f)
        )
        LiquidGlassDialogFrame(
            title = "Recover Lock",
            headerIcon = AbirIcons.HelpOutline,
            onDismiss = { showForgotDialog = false },
            bottomButtons = {
                GlassDialogPillButton(
                    text = "Cancel",
                    onClick = { showForgotDialog = false }
                )
                if (!securityQuestion.isNullOrBlank()) {
                    GlassDialogPillButton(
                        text = "Reset Lock",
                        primary = true,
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
                        modifier = Modifier.testTag("private_recovery_submit_button")
                    )
                }
            }
        ) {
            if (securityQuestion.isNullOrBlank()) {
                Text(
                    text = "No security question was configured for this folder.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = glassDialogSecondaryTextColor(palette.isDark)
                )
            } else {
                AbirGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    strength = AbirGlassStrength.Soft,
                    drawShadow = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Security Question",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.accentContrast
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
                    shape = FieldShape,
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
                            shape = FieldShape,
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
                                padSize = 188.dp,
                                colors = colors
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
                                        tint = colors.accentContrast
                                    )
                                }
                            },
                            shape = FieldShape,
                            colors = recoveryFieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                recoveryError?.let { err ->
                    ErrorGlassChip(text = err, isDark = palette.isDark)
                }
            }
        }
    }
}

@Composable
private fun LockHeroHeader(
    activeLockType: PrivateLockType,
    subtitle: String,
    colors: PrivateGlassColors
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(116.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.accent.copy(alpha = if (colors.isDark) 0.28f else 0.22f),
                                colors.accent.copy(alpha = 0f)
                            )
                        ),
                        radius = size.minDimension * 0.52f
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            AbirGlassSurface(
                shape = CircleShape,
                strength = AbirGlassStrength.Normal,
                elevated = true,
                borderBrighter = true,
                accentTint = colors.accent,
                accentFillAlpha = if (colors.isDark) 0.14f else 0.10f,
                borderTint = colors.accent.copy(alpha = 0.55f),
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(96.dp)
            ) {
                Icon(
                    imageVector = when (activeLockType) {
                        PrivateLockType.PIN -> AbirIcons.Lock
                        PrivateLockType.PATTERN -> AbirIcons.PatternGrid
                        PrivateLockType.ALPHANUMERIC -> AbirIcons.Key
                    },
                    contentDescription = null,
                    tint = colors.accentContrast,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Private Folder",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun ErrorGlassChip(
    text: String,
    isDark: Boolean
) {
    AbirGlassSurface(
        shape = PillShape,
        strength = AbirGlassStrength.Soft,
        drawShadow = false,
        accentTint = ErrorCoral,
        accentFillAlpha = if (isDark) 0.22f else 0.14f,
        borderTint = ErrorCoral.copy(alpha = 0.65f),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFFFFB4AB) else Color(0xFFB3261E),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun GlassTextActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AbirGlassSurface(
        onClick = onClick,
        shape = PillShape,
        strength = AbirGlassStrength.Soft,
        drawShadow = false,
        modifier = modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun AccentGradientButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    colors: PrivateGlassColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAbirPalette.current
    val gradientBrush = remember(colors.accent, palette.accentDim, enabled) {
        val alpha = if (enabled) 1f else 0.42f
        Brush.horizontalGradient(
            listOf(
                colors.accent.copy(alpha = alpha),
                palette.accentDim.copy(alpha = alpha)
            )
        )
    }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .clip(FieldShape)
            .background(gradientBrush)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (enabled) 0.40f else 0.16f),
                shape = FieldShape
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                indication = ripple(color = colors.onAccent),
                interactionSource = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onAccent.copy(alpha = if (enabled) 1f else 0.72f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = colors.onAccent.copy(alpha = if (enabled) 1f else 0.72f),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun glassTextFieldColors(colors: PrivateGlassColors) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = colors.textPrimary,
    unfocusedTextColor = colors.textPrimary,
    cursorColor = colors.accentContrast,
    focusedLabelColor = colors.accentContrast,
    unfocusedLabelColor = colors.textSecondary,
    focusedBorderColor = colors.accent,
    unfocusedBorderColor = if (colors.isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.80f),
    focusedContainerColor = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.56f),
    unfocusedContainerColor = if (colors.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.42f)
)

@Composable
private fun PinDotsRow(
    pinLength: Int,
    colors: PrivateGlassColors
) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(6) { index ->
            val filled = index < pinLength
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .then(
                        if (filled) {
                            Modifier
                                .clip(CircleShape)
                                .background(colors.accent)
                                .border(1.5.dp, Color.White.copy(alpha = 0.50f), CircleShape)
                        } else {
                            Modifier.abirGlass(
                                shape = CircleShape,
                                strength = AbirGlassStrength.Soft,
                                isDark = colors.isDark,
                                drawShadow = false,
                                borderBrighter = true
                            )
                        }
                    )
            )
        }
    }
}

@Composable
private fun PinKeypadGrid(
    showBiometricKey: Boolean,
    colors: PrivateGlassColors,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onBiometric: () -> Unit,
    onSubmit: () -> Unit
) {
    val rows = remember {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEach { d ->
                    KeypadCircleGlassButton(
                        label = d,
                        colors = colors,
                        onClick = { onDigit(d) },
                        modifier = Modifier.testTag("pin_key_$d")
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            AbirGlassSurface(
                onClick = onBackspace,
                shape = CircleShape,
                strength = AbirGlassStrength.Soft,
                drawShadow = false,
                modifier = Modifier
                    .size(72.dp)
                    .testTag("pin_key_backspace")
            ) {
                Icon(
                    imageVector = AbirIcons.Backspace,
                    contentDescription = "Backspace",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            KeypadCircleGlassButton(
                label = "0",
                colors = colors,
                onClick = { onDigit("0") },
                modifier = Modifier.testTag("pin_key_0")
            )
            if (showBiometricKey) {
                AbirGlassSurface(
                    onClick = onBiometric,
                    shape = CircleShape,
                    strength = AbirGlassStrength.Normal,
                    drawShadow = false,
                    accentTint = colors.accent,
                    accentFillAlpha = if (colors.isDark) 0.16f else 0.12f,
                    borderTint = colors.accent.copy(alpha = 0.65f),
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("private_biometric_unlock_button")
                ) {
                    Icon(
                        imageVector = AbirIcons.Fingerprint,
                        contentDescription = "Unlock with biometric",
                        tint = colors.accentContrast,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                AbirGlassSurface(
                    onClick = onSubmit,
                    shape = CircleShape,
                    strength = AbirGlassStrength.Normal,
                    drawShadow = false,
                    accentTint = colors.accent,
                    accentFillAlpha = if (colors.isDark) 0.28f else 0.22f,
                    borderTint = colors.accent.copy(alpha = 0.78f),
                    borderWidth = 1.5.dp,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("pin_key_submit")
                ) {
                    Icon(
                        imageVector = AbirIcons.Check,
                        contentDescription = "Unlock",
                        tint = colors.accentContrast,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadCircleGlassButton(
    label: String,
    colors: PrivateGlassColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AbirGlassSurface(
        onClick = onClick,
        shape = CircleShape,
        strength = AbirGlassStrength.Normal,
        drawShadow = false,
        borderBrighter = true,
        modifier = modifier.size(72.dp)
    ) {
        Text(
            text = label,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun PrivateVaultItemCard(
    item: PrivateMediaEntity,
    colors: PrivateGlassColors,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onUnhide: () -> Unit
) {
    val context = LocalContext.current
    val isVideo = item.mediaType == "VIDEO"
    val sizeText = remember(item.sizeBytes, context) {
        if (item.sizeBytes > 0L) Formatter.formatShortFileSize(context, item.sizeBytes) else null
    }
    val durationText = remember(item.durationMs) {
        if (item.durationMs > 0L) formatDuration(item.durationMs) else null
    }

    AbirGlassSurface(
        onClick = onPlay,
        shape = ItemCardShape,
        strength = AbirGlassStrength.Soft,
        drawShadow = false,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!item.artworkUri.isNullOrBlank()) {
                ArtworkThumbnail(
                    artworkUri = item.artworkUri,
                    contentDescription = item.title,
                    cornerRadius = 14.dp,
                    modifier = Modifier.size(50.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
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
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MetadataGlassChip(
                        label = if (isVideo) "Video" else "Audio",
                        colors = colors,
                        accentTinted = true
                    )
                    if (sizeText != null) {
                        MetadataGlassChip(label = sizeText, colors = colors)
                    }
                    if (durationText != null) {
                        MetadataGlassChip(label = durationText, colors = colors)
                    }
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            AbirGlassSurface(
                onClick = onShare,
                shape = CircleShape,
                strength = AbirGlassStrength.Soft,
                drawShadow = false,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = AbirIcons.Share,
                    contentDescription = "Share",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            AbirGlassSurface(
                onClick = onUnhide,
                shape = CircleShape,
                strength = AbirGlassStrength.Soft,
                drawShadow = false,
                accentTint = colors.accent,
                accentFillAlpha = if (colors.isDark) 0.14f else 0.10f,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = AbirIcons.LockOpen,
                    contentDescription = "Restore from Private Folder",
                    tint = colors.accentContrast,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun MetadataGlassChip(
    label: String,
    colors: PrivateGlassColors,
    accentTinted: Boolean = false
) {
    Box(
        modifier = Modifier
            .abirGlass(
                shape = PillShape,
                strength = AbirGlassStrength.Soft,
                isDark = colors.isDark,
                drawShadow = false,
                accentTint = if (accentTinted) colors.accent else null,
                accentFillAlpha = if (accentTinted) (if (colors.isDark) 0.16f else 0.12f) else 0f
            )
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (accentTinted) colors.accentContrast else colors.textSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SecurityRecoverySetupCard(
    questionInput: String,
    onQuestionChange: (String) -> Unit,
    answerInput: String,
    onAnswerChange: (String) -> Unit,
    colors: PrivateGlassColors
) {
    val fieldColors = glassTextFieldColors(colors)
    AbirGlassSurface(
        shape = CardShape,
        strength = AbirGlassStrength.Normal,
        elevated = true,
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Lock Recovery Question",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = colors.accentContrast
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
                label = { Text("Security Question", fontWeight = FontWeight.SemiBold) },
                singleLine = true,
                shape = FieldShape,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("private_security_question_input")
            )
            OutlinedTextField(
                value = answerInput,
                onValueChange = onAnswerChange,
                label = { Text("Security Answer", fontWeight = FontWeight.SemiBold) },
                singleLine = true,
                shape = FieldShape,
                colors = fieldColors,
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
    colors: PrivateGlassColors,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var fingerOffset by remember { mutableStateOf<Offset?>(null) }
    val latestNodes by rememberUpdatedState(selectedNodes)
    val latestOnNodesChanged by rememberUpdatedState(onNodesChanged)
    val latestOnComplete by rememberUpdatedState(onPatternComplete)

    AbirGlassSurface(
        shape = RoundedCornerShape(26.dp),
        strength = AbirGlassStrength.Normal,
        elevated = true,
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
                        color = colors.accent,
                        start = p1,
                        end = p2,
                        strokeWidth = 5.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            val currentFinger = fingerOffset
            if (currentFinger != null && selectedNodes.isNotEmpty()) {
                drawLine(
                    color = colors.accent.copy(alpha = 0.65f),
                    start = centerOf(selectedNodes.last()),
                    end = currentFinger,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val unselectedFill = Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.55f)
            val unselectedBorder = Color.White.copy(alpha = if (colors.isDark) 0.36f else 0.85f)
            val unselectedDot = if (colors.isDark) Color.White.copy(alpha = 0.72f) else Color(0xFF4A4F5C)

            for (idx in 0 until 9) {
                val center = centerOf(idx)
                val selected = idx in selectedNodes
                if (selected) {
                    drawCircle(
                        color = colors.accent.copy(alpha = 0.24f),
                        radius = 22.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = colors.accent.copy(alpha = 0.72f),
                        radius = 22.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = colors.accent,
                        radius = 9.5.dp.toPx(),
                        center = center
                    )
                } else {
                    drawCircle(
                        color = unselectedFill,
                        radius = 17.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = unselectedBorder,
                        radius = 17.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.3.dp.toPx())
                    )
                    drawCircle(
                        color = unselectedDot,
                        radius = 5.5.dp.toPx(),
                        center = center
                    )
                }
            }
        }
    }
}

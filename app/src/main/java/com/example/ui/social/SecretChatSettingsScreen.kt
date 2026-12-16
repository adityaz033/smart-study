package com.example.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.BiometricAuthHelper
import com.example.data.local.BiometricStatus
import com.example.data.local.SecretChatPolicy
import com.example.data.local.SecretChatPrefs
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartErrorBanner
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius
import com.example.ui.theme.SmartSpacing

@Composable
fun SecretChatSettingsScreen(
    prefs: SecretChatPrefs,
    biometricStatusOverride: BiometricStatus? = null,
    onBack: () -> Unit,
    onInitialSetup: (
        secretCalc: String,
        pin: String,
        confirmPin: String,
        enablePin: Boolean,
        enableBiometric: Boolean,
        preferredMethod: String,
        autoLockMillis: Long,
        notificationPrivacy: Boolean,
        recoveryQuestion: String?,
        recoveryAnswer: String?,
        recoveryConfirm: String?,
        onComplete: (Result<String>) -> Unit
    ) -> Unit,
    onSetEnabled: (Boolean, String?, (Result<String>) -> Unit) -> Unit,
    onUpdateSecretCalc: (currentPin: String, newCalc: String, (Result<String>) -> Unit) -> Unit,
    onChangePin: (currentPin: String, newPin: String, confirmPin: String, (Result<String>) -> Unit) -> Unit,
    onUpdateAuthMethods: (pinEnabled: Boolean, biometricEnabled: Boolean, preferredMethod: String, (Result<String>) -> Unit) -> Unit,
    onUpdateAutoLock: (Long) -> Unit,
    onUpdateNotificationPrivacy: (Boolean) -> Unit,
    onConfigureRecovery: (currentPin: String, question: String, answer: String, confirmAnswer: String, (Result<String>) -> Unit) -> Unit,
    onResetConfig: (() -> Unit) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    val biometricStatus = remember(context, biometricStatusOverride) {
        biometricStatusOverride ?: BiometricAuthHelper.checkBiometricStatus(context)
    }

    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var isFeedbackError by remember { mutableStateOf(false) }

    var showDisableConfirmDialog by remember { mutableStateOf(false) }
    var showChangeCalcDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    fun handleResult(res: Result<String>) {
        res.fold(
            onSuccess = { msg ->
                feedbackMsg = msg
                isFeedbackError = false
            },
            onFailure = { err ->
                feedbackMsg = err.message ?: "Action failed"
                isFeedbackError = true
            }
        )
    }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Secret Chat Settings",
                    subtitle = "Calculator-only entry & authentication",
                    onBack = onBack,
                    backTestTag = "secret_settings_back_button"
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .testTag("secret_chat_settings_list"),
                contentPadding = PaddingValues(
                    start = SmartSpacing.lg,
                    end = SmartSpacing.lg,
                    top = SmartSpacing.sm,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(SmartSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (feedbackMsg != null) {
                    item {
                        Box(Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                            if (isFeedbackError) {
                                SmartErrorBanner(feedbackMsg)
                            } else {
                                StatusPill(feedbackMsg.orEmpty(), ext.mintProgress)
                            }
                        }
                    }
                }

                if (!prefs.hasSecretCalculation || !prefs.hasSecretPin) {
                    item {
                        Box(Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                            InitialSecretChatSetupCard(
                                biometricStatus = biometricStatus,
                                onSubmit = { calc, pin, confirmPin, enPin, enBio, prefMethod, autoLock, notifPriv, rq, ra, rc ->
                                    onInitialSetup(calc, pin, confirmPin, enPin, enBio, prefMethod, autoLock, notifPriv, rq, ra, rc) { res ->
                                        handleResult(res)
                                    }
                                }
                            )
                        }
                    }
                } else {
                    // 1. Enable / Disable Secret Chat
                    item {
                        GlassCard(
                            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                            accentBorder = if (prefs.enabled) ext.mintProgress.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Enable Secret Chat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (prefs.enabled) "Active — accessible only via your configured Calculator sequence"
                                        else "Paused — Calculator will evaluate all formulas normally",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = prefs.enabled,
                                    onCheckedChange = { wantEnable ->
                                        if (wantEnable) {
                                            onSetEnabled(true, null) { handleResult(it) }
                                        } else {
                                            showDisableConfirmDialog = true
                                        }
                                    },
                                    modifier = Modifier.testTag("secret_chat_enabled_switch")
                                )
                            }
                        }
                    }

                    // 2. Secret Calculation Sequence (never displayed in plaintext)
                    item {
                        GlassCard(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(Modifier.weight(1f)) {
                                    Text("Secret Calculation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Status: Configured (hidden & cryptographically hashed)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            SmartSecondaryButton(
                                text = "Change Secret Calculation",
                                onClick = { showChangeCalcDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("change_secret_calc_button")
                            )
                        }
                    }

                    // 3. Secret PIN & Biometric Auth Options
                    item {
                        GlassCard(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Key, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Column(Modifier.weight(1f)) {
                                    Text("Secret PIN & Biometric Auth", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Both PIN and Biometric authentication are supported",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            SmartSecondaryButton(
                                text = "Change Secret PIN",
                                onClick = { showChangePinDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("change_secret_pin_button")
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("PIN Authentication", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = prefs.pinAuthEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateAuthMethods(enabled, prefs.biometricAuthEnabled, prefs.preferredAuthMethod) {
                                            handleResult(it)
                                        }
                                    },
                                    modifier = Modifier.testTag("pin_auth_switch")
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Fingerprint / Biometric Auth", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        biometricStatus.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = prefs.biometricAuthEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateAuthMethods(prefs.pinAuthEnabled, enabled, prefs.preferredAuthMethod) {
                                            handleResult(it)
                                        }
                                    },
                                    modifier = Modifier.testTag("biometric_auth_switch")
                                )
                            }
                            if (prefs.biometricAuthEnabled && prefs.pinAuthEnabled) {
                                Spacer(Modifier.height(8.dp))
                                Text("Preferred Authentication Method", style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = prefs.preferredAuthMethod == SecretChatPrefs.AUTH_METHOD_BIOMETRIC,
                                        onClick = {
                                            onUpdateAuthMethods(true, true, SecretChatPrefs.AUTH_METHOD_BIOMETRIC) {
                                                handleResult(it)
                                            }
                                        },
                                        label = { Text("Biometric First") },
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    FilterChip(
                                        selected = prefs.preferredAuthMethod == SecretChatPrefs.AUTH_METHOD_PIN,
                                        onClick = {
                                            onUpdateAuthMethods(true, true, SecretChatPrefs.AUTH_METHOD_PIN) {
                                                handleResult(it)
                                            }
                                        },
                                        label = { Text("Secret PIN First") },
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 4. Auto-Lock Duration
                    item {
                        GlassCard(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Timer, contentDescription = null, tint = ext.lavenderHighlight)
                                Column {
                                    Text("Auto-Lock Duration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Current: ${SecretChatPolicy.formatAutoLockLabel(prefs.autoLockTimeoutMillis)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SecretChatPolicy.AUTO_LOCK_OPTIONS.forEach { (millis, label) ->
                                    FilterChip(
                                        selected = prefs.autoLockTimeoutMillis == millis,
                                        onClick = {
                                            onUpdateAutoLock(millis)
                                            feedbackMsg = "Auto-lock set to $label"
                                            isFeedbackError = false
                                        },
                                        label = { Text(label) },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.testTag("autolock_option_$millis")
                                    )
                                }
                            }
                        }
                    }

                    // 5. Notification Privacy
                    item {
                        GlassCard(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.NotificationsOff, contentDescription = null, tint = ext.coralAccent)
                                    Column {
                                        Text("Notification Privacy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Hide sender names & message previews, and block direct notification shortcuts.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = prefs.notificationPrivacyEnabled,
                                    onCheckedChange = {
                                        onUpdateNotificationPrivacy(it)
                                        feedbackMsg = if (it) "Notification privacy enabled" else "Notification previews unmasked"
                                        isFeedbackError = false
                                    },
                                    modifier = Modifier.testTag("secret_notif_privacy_switch")
                                )
                            }
                        }
                    }

                    // 6. Secure Recovery
                    item {
                        GlassCard(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = ext.mintProgress)
                                Column(Modifier.weight(1f)) {
                                    Text("Secure PIN Recovery", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (prefs.hasRecoveryConfigured) "Recovery question configured (answer hashed)"
                                        else "Not configured — set a recovery question in case you forget your PIN",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            SmartSecondaryButton(
                                text = if (prefs.hasRecoveryConfigured) "Update Recovery Question" else "Configure Recovery Question",
                                onClick = { showRecoveryDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("configure_recovery_button")
                            )
                        }
                    }

                    // 7. Reset Local Secret Lock Configuration
                    item {
                        GlassCard(
                            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                            accentBorder = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Column(Modifier.weight(1f)) {
                                    Text("Reset Secret Chat Configuration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Clears your Secret Calculation, Secret PIN, biometric key, and recovery settings on this device.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { showResetDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
                                shape = RoundedCornerShape(SmartRadius.md),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Reset Secret Chat Lock")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDisableConfirmDialog) {
        var pinInput by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showDisableConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Disable Secret Chat?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Verify your current Secret PIN to disable Secret Chat.")
                    SmartTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) { pinInput = it; err = null } },
                        label = "Current Secret PIN",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    SmartErrorBanner(err)
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Disable",
                    onClick = {
                        onSetEnabled(false, pinInput) { res ->
                            if (res.isSuccess) {
                                handleResult(res)
                                showDisableConfirmDialog = false
                            } else {
                                err = res.exceptionOrNull()?.message ?: "Incorrect PIN"
                            }
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showDisableConfirmDialog = false }) { Text("Cancel") } }
        )
    }

    if (showChangeCalcDialog) {
        var curPin by remember { mutableStateOf("") }
        var newCalc by remember { mutableStateOf("") }
        var confirmNewCalc by remember { mutableStateOf("") }
        var showCalcText by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showChangeCalcDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Change Secret Calculation", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Use a memorable ordinary calculation (5+ characters with numbers & an operator, e.g. 12+34 or 2026+1).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SmartTextField(
                        value = curPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { curPin = it; err = null } },
                        label = "Current Secret PIN",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().testTag("change_calc_pin_input")
                    )
                    SmartTextField(
                        value = newCalc,
                        onValueChange = { newCalc = it; err = null },
                        label = "New Secret Calculation",
                        placeholder = "e.g. 12+34 or 2026+1",
                        trailingIcon = {
                            IconButton(onClick = { showCalcText = !showCalcText }) {
                                Icon(if (showCalcText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle visibility")
                            }
                        },
                        visualTransformation = if (showCalcText) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("change_calc_new_input")
                    )
                    SmartTextField(
                        value = confirmNewCalc,
                        onValueChange = { confirmNewCalc = it; err = null },
                        label = "Confirm New Secret Calculation",
                        visualTransformation = if (showCalcText) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("change_calc_confirm_input")
                    )
                    SmartErrorBanner(err)
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Update",
                    onClick = {
                        if (SecretChatPolicy.normalizeSecretCalculation(newCalc) != SecretChatPolicy.normalizeSecretCalculation(confirmNewCalc)) {
                            err = "Secret calculation and confirmation do not match."
                        } else {
                            onUpdateSecretCalc(curPin, newCalc) { res ->
                                if (res.isSuccess) {
                                    handleResult(res)
                                    showChangeCalcDialog = false
                                } else {
                                    err = res.exceptionOrNull()?.message ?: "Update failed"
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("change_calc_save_button")
                )
            },
            dismissButton = { TextButton(onClick = { showChangeCalcDialog = false }) { Text("Cancel") } }
        )
    }

    if (showChangePinDialog) {
        var curPin by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Change Secret PIN", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmartTextField(
                        value = curPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { curPin = it; err = null } },
                        label = "Current Secret PIN",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().testTag("change_pin_current_input")
                    )
                    SmartTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { newPin = it; err = null } },
                        label = "New Secret PIN (4–6 digits)",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().testTag("change_pin_new_input")
                    )
                    val changePinWarning = remember(newPin) { SecretChatPolicy.evaluatePinWarning(newPin) }
                    if (changePinWarning != null) {
                        StatusPill(
                            text = changePinWarning,
                            color = LocalSmartStudyColors.current.goldAccent,
                            modifier = Modifier.testTag("weak_pin_warning_banner")
                        )
                    }
                    SmartTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { confirmPin = it; err = null } },
                        label = "Confirm New Secret PIN",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().testTag("change_pin_confirm_input")
                    )
                    SmartErrorBanner(err)
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Save PIN",
                    onClick = {
                        onChangePin(curPin, newPin, confirmPin) { res ->
                            if (res.isSuccess) {
                                handleResult(res)
                                showChangePinDialog = false
                            } else {
                                err = res.exceptionOrNull()?.message ?: "PIN update failed"
                            }
                        }
                    },
                    modifier = Modifier.testTag("change_pin_save_button")
                )
            },
            dismissButton = { TextButton(onClick = { showChangePinDialog = false }) { Text("Cancel") } }
        )
    }

    if (showRecoveryDialog) {
        var curPin by remember { mutableStateOf("") }
        var question by remember { mutableStateOf(prefs.recoveryQuestion.ifBlank { SecretChatPolicy.RECOVERY_QUESTIONS.first() }) }
        var answer by remember { mutableStateOf("") }
        var confirmAnswer by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Configure PIN Recovery", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmartTextField(
                        value = curPin,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) { curPin = it; err = null } },
                        label = "Current Secret PIN",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    SmartTextField(
                        value = question,
                        onValueChange = { question = it; err = null },
                        label = "Recovery Question",
                        modifier = Modifier.fillMaxWidth()
                    )
                    SmartTextField(
                        value = answer,
                        onValueChange = { answer = it; err = null },
                        label = "Recovery Answer (min 4 chars)",
                        modifier = Modifier.fillMaxWidth()
                    )
                    SmartTextField(
                        value = confirmAnswer,
                        onValueChange = { confirmAnswer = it; err = null },
                        label = "Confirm Recovery Answer",
                        modifier = Modifier.fillMaxWidth()
                    )
                    SmartErrorBanner(err)
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Save Recovery",
                    onClick = {
                        onConfigureRecovery(curPin, question, answer, confirmAnswer) { res ->
                            if (res.isSuccess) {
                                handleResult(res)
                                showRecoveryDialog = false
                            } else {
                                err = res.exceptionOrNull()?.message ?: "Failed"
                            }
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showRecoveryDialog = false }) { Text("Cancel") } }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Reset Secret Chat Lock?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This clears your Secret Calculation, Secret PIN, biometric key, and recovery question on this device. Your cloud messages remain participant-protected until you re-configure.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetConfig {
                            feedbackMsg = "Secret Chat configuration reset"
                            isFeedbackError = false
                            showResetDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White)
                ) {
                    Text("Reset")
                }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun InitialSecretChatSetupCard(
    biometricStatus: BiometricStatus,
    onSubmit: (
        secretCalc: String,
        pin: String,
        confirmPin: String,
        enablePin: Boolean,
        enableBiometric: Boolean,
        preferredMethod: String,
        autoLockMillis: Long,
        notificationPrivacy: Boolean,
        recoveryQuestion: String?,
        recoveryAnswer: String?,
        recoveryConfirm: String?
    ) -> Unit
) {
    var secretCalc by remember { mutableStateOf("") }
    var confirmSecretCalc by remember { mutableStateOf("") }
    var showCalc by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var enablePin by remember { mutableStateOf(true) }
    var enableBiometric by remember { mutableStateOf(biometricStatus.isUsable) }
    var preferredMethod by remember {
        mutableStateOf(
            if (biometricStatus.isUsable) SecretChatPrefs.AUTH_METHOD_BIOMETRIC else SecretChatPrefs.AUTH_METHOD_PIN
        )
    }
    var autoLockMillis by remember { mutableLongStateOf(0L) }
    var notificationPrivacy by remember { mutableStateOf(true) }
    var recoveryQuestion by remember { mutableStateOf(SecretChatPolicy.RECOVERY_QUESTIONS.first()) }
    var recoveryAnswer by remember { mutableStateOf("") }
    var recoveryConfirm by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    ) {
        Text("Set Up Secret Chat", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Secret Chat has no dashboard icon or chat tab. Only your configured calculation in the Scientific Calculator opens the authentication screen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))

        SmartTextField(
            value = secretCalc,
            onValueChange = { secretCalc = it; localError = null },
            label = "Secret Calculation (5+ chars + operator)",
            placeholder = "e.g. 12+34 or 2026+1",
            trailingIcon = {
                IconButton(onClick = { showCalc = !showCalc }) {
                    Icon(if (showCalc) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle sequence visibility")
                }
            },
            visualTransformation = if (showCalc) VisualTransformation.None else PasswordVisualTransformation(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setup_secret_calc_input")
        )
        Spacer(Modifier.height(10.dp))

        SmartTextField(
            value = confirmSecretCalc,
            onValueChange = { confirmSecretCalc = it; localError = null },
            label = "Confirm Secret Calculation",
            placeholder = "Re-enter your secret calculation",
            visualTransformation = if (showCalc) VisualTransformation.None else PasswordVisualTransformation(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setup_confirm_secret_calc_input")
        )
        Spacer(Modifier.height(10.dp))

        SmartTextField(
            value = pin,
            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pin = it; localError = null } },
            label = "Create Secret PIN (4–6 digits)",
            trailingIcon = {
                IconButton(onClick = { showPin = !showPin }) {
                    Icon(if (showPin) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle PIN visibility")
                }
            },
            visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setup_secret_pin_input")
        )
        val setupPinWarning = remember(pin) { SecretChatPolicy.evaluatePinWarning(pin) }
        if (setupPinWarning != null) {
            Spacer(Modifier.height(6.dp))
            StatusPill(
                text = setupPinWarning,
                color = LocalSmartStudyColors.current.goldAccent,
                modifier = Modifier.testTag("weak_pin_warning_banner")
            )
        }
        Spacer(Modifier.height(10.dp))

        SmartTextField(
            value = confirmPin,
            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { confirmPin = it; localError = null } },
            label = "Confirm Secret PIN",
            visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setup_confirm_pin_input")
        )

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Enable Secret PIN Auth", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(checked = enablePin, onCheckedChange = { enablePin = it })
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("Enable Biometric Auth", style = MaterialTheme.typography.bodyLarge)
                Text(biometricStatus.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = enableBiometric, onCheckedChange = { enableBiometric = it })
        }

        if (enableBiometric && enablePin) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = preferredMethod == SecretChatPrefs.AUTH_METHOD_BIOMETRIC,
                    onClick = { preferredMethod = SecretChatPrefs.AUTH_METHOD_BIOMETRIC },
                    label = { Text("Biometric First") },
                    shape = RoundedCornerShape(999.dp)
                )
                FilterChip(
                    selected = preferredMethod == SecretChatPrefs.AUTH_METHOD_PIN,
                    onClick = { preferredMethod = SecretChatPrefs.AUTH_METHOD_PIN },
                    label = { Text("PIN First") },
                    shape = RoundedCornerShape(999.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Mask Notification Previews", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(checked = notificationPrivacy, onCheckedChange = { notificationPrivacy = it })
        }

        Spacer(Modifier.height(10.dp))
        Text("Auto-Lock Timing", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecretChatPolicy.AUTO_LOCK_OPTIONS.forEach { (ms, label) ->
                FilterChip(
                    selected = autoLockMillis == ms,
                    onClick = { autoLockMillis = ms },
                    label = { Text(label) },
                    shape = RoundedCornerShape(999.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Recovery Question (Optional, Recommended)", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        SmartTextField(
            value = recoveryQuestion,
            onValueChange = { recoveryQuestion = it },
            label = "Recovery Question",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        SmartTextField(
            value = recoveryAnswer,
            onValueChange = { recoveryAnswer = it },
            label = "Recovery Answer",
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setup_recovery_answer_input")
        )
        if (recoveryAnswer.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            SmartTextField(
                value = recoveryConfirm,
                onValueChange = { recoveryConfirm = it },
                label = "Confirm Recovery Answer",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_recovery_confirm_input")
            )
        }

        Spacer(Modifier.height(10.dp))
        SmartErrorBanner(localError)
        Spacer(Modifier.height(8.dp))
        SmartPrimaryButton(
            text = "Save & Enable Secret Chat",
            onClick = {
                if (secretCalc.isBlank() || pin.isBlank()) {
                    localError = "Enter both your Secret Calculation and Secret PIN."
                } else if (SecretChatPolicy.normalizeSecretCalculation(secretCalc) !=
                    SecretChatPolicy.normalizeSecretCalculation(confirmSecretCalc)
                ) {
                    localError = "Secret calculation and confirmation do not match."
                } else {
                    onSubmit(
                        secretCalc,
                        pin,
                        confirmPin,
                        enablePin,
                        enableBiometric,
                        preferredMethod,
                        autoLockMillis,
                        notificationPrivacy,
                        recoveryQuestion.takeIf { recoveryAnswer.isNotBlank() },
                        recoveryAnswer.takeIf { recoveryAnswer.isNotBlank() },
                        recoveryConfirm.takeIf { recoveryAnswer.isNotBlank() }
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("enable_secret_chat_button")
        )
    }
}

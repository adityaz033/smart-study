package com.example.ui.messaging

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.BiometricAuthHelper
import com.example.data.local.BiometricStatus
import com.example.data.local.SecretChatPrefs
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartErrorBanner
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius
import com.example.ui.viewmodel.SecretChatSessionState
import kotlinx.coroutines.delay

@Composable
fun SecretChatAuthScreen(
    currentUserId: String,
    prefs: SecretChatPrefs,
    sessionState: SecretChatSessionState,
    authFeedback: String?,
    biometricStatusOverride: BiometricStatus? = null,
    autoTriggerBiometric: Boolean = true,
    onBack: () -> Unit,
    onVerifyPin: (String) -> Unit,
    onBiometricSuccess: () -> Unit,
    onBiometricFailure: (message: String, isLockout: Boolean) -> Unit,
    onBiometricKeyInvalidated: () -> Unit,
    onRecoverPin: (answer: String, newPin: String, confirmPin: String, onResult: (Result<String>) -> Unit) -> Unit,
    onClearFeedback: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    val biometricStatus = remember(context, biometricStatusOverride) {
        biometricStatusOverride ?: BiometricAuthHelper.checkBiometricStatus(context)
    }

    var pinInput by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(prefs.lockedUntilMillis) {
        nowMillis = System.currentTimeMillis()
        while (prefs.lockedUntilMillis > nowMillis) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val remainingLockSeconds = remember(prefs.lockedUntilMillis, nowMillis) {
        if (prefs.lockedUntilMillis > nowMillis) {
            ((prefs.lockedUntilMillis - nowMillis) / 1000L).coerceAtLeast(1L)
        } else 0L
    }
    val isLockedOut = remainingLockSeconds > 0L

    val canUseBiometricPrompt = prefs.biometricAuthEnabled &&
        !prefs.biometricKeyInvalidated &&
        biometricStatus.isUsable &&
        !isLockedOut

    fun triggerBiometric() {
        if (!canUseBiometricPrompt) return
        BiometricAuthHelper.launchBiometricPrompt(
            context = context,
            uid = currentUserId,
            title = "Unlock Secret Chat",
            subtitle = "Confirm your biometric identity or use Secret PIN",
            negativeButtonText = "Use Secret PIN",
            onSuccess = onBiometricSuccess,
            onErrorOrFailed = { message, isLockout, _ ->
                onBiometricFailure(message, isLockout)
            },
            onKeyInvalidated = onBiometricKeyInvalidated
        )
    }

    LaunchedEffect(
        autoTriggerBiometric,
        prefs.preferredAuthMethod,
        prefs.biometricAuthEnabled,
        prefs.biometricKeyInvalidated,
        biometricStatus.isUsable
    ) {
        if (autoTriggerBiometric &&
            prefs.preferredAuthMethod == SecretChatPrefs.AUTH_METHOD_BIOMETRIC &&
            canUseBiometricPrompt
        ) {
            triggerBiometric()
        }
    }

    SmartAtmosphericBackground(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SmartTopBar(
                title = "Secret Chat Verification",
                subtitle = "Authentication required",
                onBack = onBack,
                backTestTag = "secret_auth_back_button"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .testTag("secret_chat_auth_card"),
                    accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        listOf(ext.softPink, ext.peachAccent.copy(alpha = 0.45f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = "Secret Chat Locked",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Text(
                            "Verify Identity",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            sessionState.lockReason
                                ?: "Enter your Secret PIN or verify with biometrics to continue.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        // Explicit explanation when biometric is unavailable, not enrolled, or invalidated
                        if (prefs.biometricAuthEnabled && (prefs.biometricKeyInvalidated || !biometricStatus.isUsable)) {
                            Surface(
                                color = ext.goldAccent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(SmartRadius.md),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("secret_chat_biometric_notice")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Info,
                                        contentDescription = "Biometric notice",
                                        tint = ext.goldAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (prefs.biometricKeyInvalidated) {
                                            "Device biometrics changed since setup. Enter your Secret PIN to unlock and re-enable biometric verification."
                                        } else {
                                            biometricStatus.explanation
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (isLockedOut) {
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(SmartRadius.md),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("secret_chat_lockout_banner")
                            ) {
                                Text(
                                    "Too many failed attempts. Please wait ${remainingLockSeconds}s before trying again.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        SmartTextField(
                            value = pinInput,
                            onValueChange = {
                                if (it.length <= 6 && it.all(Char::isDigit)) {
                                    pinInput = it
                                    if (authFeedback != null) onClearFeedback()
                                }
                            },
                            label = "Secret PIN (4–6 digits)",
                            leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showPin = !showPin }) {
                                    Icon(
                                        if (showPin) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (showPin) "Hide PIN" else "Show PIN"
                                    )
                                }
                            },
                            visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secret_chat_pin_input")
                        )

                        SmartErrorBanner(authFeedback)

                        SmartPrimaryButton(
                            text = if (isLockedOut) "Locked (${remainingLockSeconds}s)" else "Unlock with Secret PIN",
                            onClick = {
                                val attempt = pinInput
                                pinInput = ""
                                onVerifyPin(attempt)
                            },
                            enabled = !isLockedOut && pinInput.length >= 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secret_chat_unlock_button")
                        )

                        if (prefs.biometricAuthEnabled) {
                            SmartSecondaryButton(
                                text = when {
                                    prefs.biometricKeyInvalidated -> "Biometric Re-verification Needed"
                                    !biometricStatus.isUsable -> "Biometric Unavailable — Use PIN"
                                    else -> "Use Fingerprint / Biometric"
                                },
                                onClick = { triggerBiometric() },
                                enabled = canUseBiometricPrompt,
                                icon = Icons.Filled.Fingerprint,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("secret_chat_biometric_button")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TextButton(
                                onClick = { showForgotDialog = true },
                                modifier = Modifier.testTag("secret_chat_forgot_pin_button")
                            ) {
                                Text("Forgot Secret PIN?")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        ForgotSecretPinDialog(
            prefs = prefs,
            onDismiss = { showForgotDialog = false },
            onRecoverPin = onRecoverPin
        )
    }
}

@Composable
private fun ForgotSecretPinDialog(
    prefs: SecretChatPrefs,
    onDismiss: () -> Unit,
    onRecoverPin: (answer: String, newPin: String, confirmPin: String, onResult: (Result<String>) -> Unit) -> Unit
) {
    var answer by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(SmartRadius.lg),
        title = { Text("Secret PIN Recovery", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.imePadding()) {
                if (!prefs.hasRecoveryConfigured) {
                    Text(
                        "No recovery question was configured for Secret Chat. For security, PIN resets cannot be bypassed without your configured recovery phrase.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "You can reset Secret Chat configuration from Settings -> Secret Chat Settings if you no longer have access to your PIN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        prefs.recoveryQuestion,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    SmartTextField(
                        value = answer,
                        onValueChange = { answer = it; errorMsg = null },
                        label = "Your Recovery Answer",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_answer_input")
                    )
                    SmartTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { newPin = it; errorMsg = null } },
                        label = "New Secret PIN (4–6 digits)",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_new_pin_input")
                    )
                    val recPinWarning = remember(newPin) { com.example.data.local.SecretChatPolicy.evaluatePinWarning(newPin) }
                    if (recPinWarning != null) {
                        com.example.ui.components.StatusPill(
                            text = recPinWarning,
                            color = LocalSmartStudyColors.current.goldAccent,
                            modifier = Modifier.testTag("weak_pin_warning_banner")
                        )
                    }
                    SmartTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { confirmPin = it; errorMsg = null } },
                        label = "Confirm New Secret PIN",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_confirm_pin_input")
                    )
                    SmartErrorBanner(errorMsg)
                    if (successMsg != null) {
                        Text(
                            successMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalSmartStudyColors.current.mintProgress
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (prefs.hasRecoveryConfigured) {
                SmartPrimaryButton(
                    text = "Reset PIN",
                    onClick = {
                        onRecoverPin(answer, newPin, confirmPin) { res ->
                            res.fold(
                                onSuccess = {
                                    successMsg = it
                                    errorMsg = null
                                    onDismiss()
                                },
                                onFailure = { err ->
                                    errorMsg = err.message ?: "Recovery failed"
                                }
                            )
                        }
                    },
                    enabled = answer.isNotBlank() && newPin.length >= 4 && confirmPin.length >= 4,
                    modifier = Modifier.testTag("recovery_submit_button")
                )
            } else {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
        dismissButton = {
            if (prefs.hasRecoveryConfigured) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

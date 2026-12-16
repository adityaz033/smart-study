package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.BiometricAuthHelper
import com.example.data.local.CryptoKeyManager
import com.example.data.local.SecretChatPolicy
import com.example.data.local.SecretChatPrefs
import com.example.data.remote.AuthAndProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SecretChatSessionState(
    val unlockedUid: String? = null,
    val isUnlocked: Boolean = false,
    val calculatorChallengePassed: Boolean = false,
    val unlockedAtMillis: Long = 0L,
    val sessionExpiresAtMillis: Long = 0L,
    val backgroundedAtMillis: Long? = null,
    val lockReason: String? = null
) {
    fun isAuthorizedFor(uid: String, nowMillis: Long = System.currentTimeMillis()): Boolean =
        isUnlocked && unlockedUid == uid && nowMillis < sessionExpiresAtMillis
}

sealed interface SecretAuthResult {
    data object Success : SecretAuthResult
    data class InvalidCredentials(val attempts: Int, val lockoutSeconds: Long, val message: String) : SecretAuthResult
    data class LockedOut(val remainingSeconds: Long, val message: String) : SecretAuthResult
    data class Unavailable(val message: String) : SecretAuthResult
}

class SecretChatController(
    private val appPrefs: AppPreferences,
    val currentUserId: String,
    private val onSecurityEvent: suspend (eventType: String, details: String) -> Unit = { _, _ -> },
    private val onSyncHidePreview: suspend (Boolean) -> Unit = {},
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val _sessionState = MutableStateFlow(SecretChatSessionState())
    val sessionState: StateFlow<SecretChatSessionState> = _sessionState.asStateFlow()

    suspend fun currentPrefs(): SecretChatPrefs = appPrefs.getSecretChatPrefsOnce(currentUserId)

    fun verifySecretCalculation(rawExpr: String, prefs: SecretChatPrefs): Boolean {
        if (!prefs.isConfigured) return false
        val normalized = SecretChatPolicy.normalizeSecretCalculation(rawExpr)
        if (normalized.length < 5) return false
        val matched = CryptoKeyManager.verifySecret(normalized, prefs.secretCalcHash)
        if (matched) {
            _sessionState.value = _sessionState.value.copy(
                calculatorChallengePassed = true,
                lockReason = null
            )
        }
        return matched
    }

    suspend fun authenticateWithPin(pin: String): SecretAuthResult {
        val prefs = currentPrefs()
        val now = clock()
        if (prefs.lockedUntilMillis > now) {
            val sec = ((prefs.lockedUntilMillis - now) / 1000L).coerceAtLeast(1L)
            return SecretAuthResult.LockedOut(sec, "Too many failed attempts. Try again in ${sec}s.")
        }
        if (!prefs.isConfigured) {
            return SecretAuthResult.Unavailable("Secret Chat is not configured.")
        }
        if (CryptoKeyManager.verifySecret(pin.trim(), prefs.secretPinHash)) {
            if (prefs.biometricAuthEnabled) {
                BiometricAuthHelper.resetBiometricKey(currentUserId)
            }
            appPrefs.updateSecretChatPrefs(currentUserId) {
                it.copy(failedAttempts = 0, lockedUntilMillis = 0L, biometricKeyInvalidated = false)
            }
            unlockSession(now)
            return SecretAuthResult.Success
        } else {
            val nextAttempts = prefs.failedAttempts + 1
            val lockoutMs = SecretChatPolicy.computeLockoutDurationMillis(nextAttempts)
            val lockUntil = if (lockoutMs > 0L) now + lockoutMs else 0L
            appPrefs.updateSecretChatPrefs(currentUserId) {
                it.copy(failedAttempts = nextAttempts, lockedUntilMillis = lockUntil)
            }
            onSecurityEvent("SECRET_CHAT_PIN_FAILED", "Failed PIN attempt #$nextAttempts")
            return if (lockoutMs > 0L) {
                val sec = lockoutMs / 1000L
                SecretAuthResult.LockedOut(sec, "Too many failed attempts. Locked for ${sec}s.")
            } else {
                SecretAuthResult.InvalidCredentials(
                    attempts = nextAttempts,
                    lockoutSeconds = 0L,
                    message = "Incorrect Secret PIN ($nextAttempts/5)."
                )
            }
        }
    }

    suspend fun authenticateWithBiometricSuccess(): SecretAuthResult {
        val prefs = currentPrefs()
        val now = clock()
        if (prefs.lockedUntilMillis > now) {
            val sec = ((prefs.lockedUntilMillis - now) / 1000L).coerceAtLeast(1L)
            return SecretAuthResult.LockedOut(sec, "Authentication temporarily locked. Try again in ${sec}s.")
        }
        if (!prefs.isConfigured || !prefs.biometricAuthEnabled || prefs.biometricKeyInvalidated) {
            return SecretAuthResult.Unavailable("Biometric unlock is unavailable. Please use your Secret PIN.")
        }
        appPrefs.updateSecretChatPrefs(currentUserId) {
            it.copy(failedAttempts = 0, lockedUntilMillis = 0L)
        }
        unlockSession(now)
        return SecretAuthResult.Success
    }

    suspend fun recordBiometricFailure(isLockout: Boolean): SecretAuthResult {
        val prefs = currentPrefs()
        val now = clock()
        if (prefs.lockedUntilMillis > now) {
            val sec = ((prefs.lockedUntilMillis - now) / 1000L).coerceAtLeast(1L)
            return SecretAuthResult.LockedOut(sec, "Too many attempts. Try again in ${sec}s.")
        }
        val nextAttempts = if (isLockout) maxOf(prefs.failedAttempts + 1, 5) else prefs.failedAttempts + 1
        val lockoutMs = SecretChatPolicy.computeLockoutDurationMillis(nextAttempts)
        val lockUntil = if (lockoutMs > 0L) now + lockoutMs else 0L
        appPrefs.updateSecretChatPrefs(currentUserId) {
            it.copy(failedAttempts = nextAttempts, lockedUntilMillis = lockUntil)
        }
        onSecurityEvent("SECRET_CHAT_BIO_FAILED", "Biometric verification failure #$nextAttempts (lockout=$isLockout)")
        return if (lockoutMs > 0L) {
            val sec = lockoutMs / 1000L
            SecretAuthResult.LockedOut(sec, "Too many failed attempts. Locked for ${sec}s.")
        } else {
            SecretAuthResult.InvalidCredentials(nextAttempts, 0L, "Biometric verification failed. Use your Secret PIN.")
        }
    }

    suspend fun handleBiometricKeyInvalidated() {
        appPrefs.updateSecretChatPrefs(currentUserId) {
            it.copy(biometricKeyInvalidated = true)
        }
        lockSecretChat("Device biometrics changed. Verify your Secret PIN to re-enable biometric unlock.")
        onSecurityEvent("SECRET_CHAT_BIO_INVALIDATED", "Keystore biometric key invalidated after enrollment change")
    }

    suspend fun recoverPinWithAnswer(answer: String, newPin: String, confirmPin: String): Result<String> {
        val prefs = currentPrefs()
        val now = clock()
        if (prefs.lockedUntilMillis > now) {
            val sec = ((prefs.lockedUntilMillis - now) / 1000L).coerceAtLeast(1L)
            return Result.failure(IllegalStateException("Too many attempts. Try again in ${sec}s."))
        }
        if (!prefs.hasRecoveryConfigured) {
            return Result.failure(IllegalStateException("No recovery question is configured for this account."))
        }
        val normAnswer = SecretChatPolicy.normalizeRecoveryAnswer(answer)
        if (!CryptoKeyManager.verifySecret(normAnswer, prefs.recoveryAnswerHash)) {
            val nextAttempts = prefs.failedAttempts + 1
            val lockoutMs = SecretChatPolicy.computeLockoutDurationMillis(nextAttempts)
            val lockUntil = if (lockoutMs > 0L) now + lockoutMs else 0L
            appPrefs.updateSecretChatPrefs(currentUserId) {
                it.copy(failedAttempts = nextAttempts, lockedUntilMillis = lockUntil)
            }
            onSecurityEvent("SECRET_CHAT_RECOVERY_FAILED", "Failed recovery answer #$nextAttempts")
            val msg = if (lockoutMs > 0L) {
                "Incorrect recovery answer. Locked for ${lockoutMs / 1000L}s."
            } else {
                "Incorrect recovery answer ($nextAttempts/5)."
            }
            return Result.failure(IllegalArgumentException(msg))
        }

        val validPin = SecretChatPolicy.validateSecretPin(newPin).getOrElse { return Result.failure(it) }
        if (validPin != confirmPin.trim()) {
            return Result.failure(IllegalArgumentException("New PIN and confirmation do not match."))
        }
        val newPinHash = CryptoKeyManager.hashSecret(validPin)
        appPrefs.updateSecretChatPrefs(currentUserId) {
            it.copy(
                secretPinHash = newPinHash,
                pinAuthEnabled = true,
                failedAttempts = 0,
                lockedUntilMillis = 0L,
                biometricKeyInvalidated = false
            )
        }
        if (prefs.biometricAuthEnabled) {
            BiometricAuthHelper.resetBiometricKey(currentUserId)
        }
        lockSecretChat("Secret PIN reset via recovery. Sign in with your new PIN.")
        onSecurityEvent("SECRET_CHAT_PIN_RECOVERED", "Secret PIN reset after recovery verification")
        return Result.success("Secret PIN updated. Enter your new PIN to unlock.")
    }

    suspend fun setupInitialSecretChat(
        secretCalculation: String,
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
        confirmSecretCalculation: String = secretCalculation
    ): Result<String> {
        val existing = currentPrefs()
        if (existing.isConfigured) {
            return Result.failure(IllegalStateException("Secret Chat is already configured. Use individual update actions."))
        }
        val validCalc = SecretChatPolicy.validateSecretCalculation(secretCalculation).getOrElse { return Result.failure(it) }
        val normalizedConfirmCalc = SecretChatPolicy.normalizeSecretCalculation(confirmSecretCalculation)
        if (validCalc != normalizedConfirmCalc) {
            return Result.failure(IllegalArgumentException("Secret calculation and confirmation do not match."))
        }
        val validPin = SecretChatPolicy.validateSecretPin(pin).getOrElse { return Result.failure(it) }
        if (validPin != confirmPin.trim()) {
            return Result.failure(IllegalArgumentException("PIN and confirmation do not match."))
        }
        if (!enablePin && !enableBiometric) {
            return Result.failure(IllegalArgumentException("At least one authentication method must be enabled."))
        }

        var rQuestion = ""
        var rAnswerHash = ""
        if (!recoveryAnswer.isNullOrBlank() || !recoveryConfirm.isNullOrBlank()) {
            val (q, normA) = SecretChatPolicy.validateRecoverySetup(
                recoveryQuestion.orEmpty(),
                recoveryAnswer.orEmpty(),
                recoveryConfirm.orEmpty()
            ).getOrElse { return Result.failure(it) }
            rQuestion = q
            rAnswerHash = CryptoKeyManager.hashSecret(normA)
        }

        val calcHash = CryptoKeyManager.hashSecret(validCalc)
        val pinHash = CryptoKeyManager.hashSecret(validPin)
        val resolvedPinEnabled = enablePin || true // PIN backup is always retained securely for fallback
        val resolvedPreferred = if (enableBiometric && preferredMethod == SecretChatPrefs.AUTH_METHOD_BIOMETRIC) {
            SecretChatPrefs.AUTH_METHOD_BIOMETRIC
        } else {
            SecretChatPrefs.AUTH_METHOD_PIN
        }

        appPrefs.updateSecretChatPrefs(currentUserId) {
            it.copy(
                enabled = true,
                secretCalcHash = calcHash,
                secretPinHash = pinHash,
                pinAuthEnabled = resolvedPinEnabled,
                biometricAuthEnabled = enableBiometric,
                preferredAuthMethod = resolvedPreferred,
                autoLockTimeoutMillis = autoLockMillis,
                notificationPrivacyEnabled = notificationPrivacy,
                recoveryQuestion = rQuestion,
                recoveryAnswerHash = rAnswerHash,
                failedAttempts = 0,
                lockedUntilMillis = 0L,
                biometricKeyInvalidated = false,
                calculatorSetupDismissed = false
            )
        }
        if (enableBiometric) {
            BiometricAuthHelper.resetBiometricKey(currentUserId)
        }
        onSyncHidePreview(notificationPrivacy)
        onSecurityEvent("SECRET_CHAT_CONFIGURED", "Secret Chat enabled (biometric=$enableBiometric, recovery=${rAnswerHash.isNotBlank()})")
        return Result.success("Secret Chat configured. Enter your secret calculation in Calculator to open it.")
    }

    suspend fun setSecretChatEnabled(enabled: Boolean, currentPin: String?): Result<String> {
        val prefs = currentPrefs()
        if (enabled == prefs.enabled) return Result.success(if (enabled) "Secret Chat active" else "Secret Chat disabled")
        if (!enabled && prefs.hasSecretPin) {
            val pin = currentPin.orEmpty().trim()
            if (!CryptoKeyManager.verifySecret(pin, prefs.secretPinHash)) {
                return Result.failure(IllegalArgumentException("Enter your current Secret PIN to disable Secret Chat."))
            }
            appPrefs.updateSecretChatPrefs(currentUserId) { it.copy(enabled = false) }
            lockSecretChat("Secret Chat disabled")
            onSecurityEvent("SECRET_CHAT_DISABLED", "Secret Chat disabled by authenticated owner")
            return Result.success("Secret Chat disabled")
        }
        if (enabled && (!prefs.hasSecretCalculation || !prefs.hasSecretPin)) {
            return Result.failure(IllegalStateException("Configure your Secret Calculation and Secret PIN first."))
        }
        appPrefs.updateSecretChatPrefs(currentUserId) { it.copy(enabled = true) }
        onSecurityEvent("SECRET_CHAT_ENABLED", "Secret Chat re-enabled")
        return Result.success("Secret Chat enabled")
    }

    suspend fun updateSecretCalculation(
        currentPin: String,
        newCalc: String,
        confirmNewCalc: String = newCalc
    ): Result<String> {
        val prefs = currentPrefs()
        if (prefs.hasSecretPin && !CryptoKeyManager.verifySecret(currentPin.trim(), prefs.secretPinHash)) {
            return Result.failure(IllegalArgumentException("Current Secret PIN is incorrect."))
        }
        val validCalc = SecretChatPolicy.validateSecretCalculation(newCalc).getOrElse { return Result.failure(it) }
        if (validCalc != SecretChatPolicy.normalizeSecretCalculation(confirmNewCalc)) {
            return Result.failure(IllegalArgumentException("Secret calculation and confirmation do not match."))
        }
        val newHash = CryptoKeyManager.hashSecret(validCalc)
        appPrefs.updateSecretChatPrefs(currentUserId) {
            it.copy(secretCalcHash = newHash)
        }
        lockSecretChat("Secret calculation updated — re-authenticate via Calculator")
        onSecurityEvent("SECRET_CALC_UPDATED", "Secret calculation sequence rotated")
        return Result.success("Secret calculation updated securely.")
    }

    suspend fun dismissCalculatorSetupPrompt() {
        appPrefs.updateSecretChatPrefs(currentUserId) {
            it.copy(calculatorSetupDismissed = true)
        }
    }

    suspend fun toggleFavoriteFilter(filterId: String) {
        val clean = filterId.trim()
        if (clean.isEmpty()) return
        appPrefs.updateSecretChatPrefs(currentUserId) { prefs ->
            val next = if (clean in prefs.favoriteFilterIds) {
                prefs.favoriteFilterIds - clean
            } else {
                prefs.favoriteFilterIds + clean
            }
            prefs.copy(favoriteFilterIds = next)
        }
    }

    suspend fun recordRecentFilter(filterId: String) {
        val clean = filterId.trim()
        if (clean.isEmpty() || clean == "pro_original") return
        appPrefs.updateSecretChatPrefs(currentUserId) { prefs ->
            val updated = (listOf(clean) + prefs.recentFilterIds.filterNot { it == clean }).take(12)
            prefs.copy(recentFilterIds = updated)
        }
    }

    suspend fun updateCameraPreferences(
        showGridDefault: Boolean? = null,
        lightweightMode: Boolean? = null,
        saveOriginalAspect: Boolean? = null
    ) {
        appPrefs.updateSecretChatPrefs(currentUserId) { prefs ->
            prefs.copy(
                cameraShowGridDefault = showGridDefault ?: prefs.cameraShowGridDefault,
                cameraLightweightMode = lightweightMode ?: prefs.cameraLightweightMode,
                cameraSaveOriginalAspect = saveOriginalAspect ?: prefs.cameraSaveOriginalAspect
            )
        }
    }

    suspend fun changeSecretPin(currentPin: String, newPin: String, confirmPin: String): Result<String> {
        val prefs = currentPrefs()
        if (prefs.hasSecretPin && !CryptoKeyManager.verifySecret(currentPin.trim(), prefs.secretPinHash)) {
            return Result.failure(IllegalArgumentException("Current Secret PIN is incorrect."))
        }
        val validPin = SecretChatPolicy.validateSecretPin(newPin).getOrElse { return Result.failure(it) }
        if (validPin != confirmPin.trim()) {
            return Result.failure(IllegalArgumentException("New PIN and confirmation do not match."))
        }
        val newHash = CryptoKeyManager.hashSecret(validPin)
        appPrefs.updateSecretChatPrefs(currentUserId) {
            it.copy(secretPinHash = newHash, pinAuthEnabled = true, failedAttempts = 0, lockedUntilMillis = 0L)
        }
        lockSecretChat("Secret PIN updated — please authenticate with your new PIN")
        onSecurityEvent("SECRET_PIN_UPDATED", "Secret PIN rotated")
        return Result.success("Secret PIN updated securely.")
    }

    suspend fun updateAuthMethods(
        pinEnabled: Boolean,
        biometricEnabled: Boolean,
        preferredMethod: String
    ): Result<String> {
        val prefs = currentPrefs()
        if (!pinEnabled && !biometricEnabled) {
            return Result.failure(IllegalArgumentException("Keep at least one authentication method enabled."))
        }
        if (biometricEnabled && !prefs.hasSecretPin) {
            return Result.failure(IllegalStateException("Set a Secret PIN fallback before enabling biometric authentication."))
        }
        val resolvedPreferred = when {
            biometricEnabled && preferredMethod == SecretChatPrefs.AUTH_METHOD_BIOMETRIC -> SecretChatPrefs.AUTH_METHOD_BIOMETRIC
            pinEnabled && preferredMethod == SecretChatPrefs.AUTH_METHOD_PIN -> SecretChatPrefs.AUTH_METHOD_PIN
            biometricEnabled -> SecretChatPrefs.AUTH_METHOD_BIOMETRIC
            else -> SecretChatPrefs.AUTH_METHOD_PIN
        }
        appPrefs.updateSecretChatPrefs(currentUserId) {
            it.copy(
                pinAuthEnabled = pinEnabled,
                biometricAuthEnabled = biometricEnabled,
                preferredAuthMethod = resolvedPreferred,
                biometricKeyInvalidated = false
            )
        }
        if (biometricEnabled) {
            BiometricAuthHelper.resetBiometricKey(currentUserId)
        } else {
            BiometricAuthHelper.deleteBiometricKey(currentUserId)
        }
        onSecurityEvent("SECRET_CHAT_AUTH_METHODS_UPDATED", "pin=$pinEnabled, biometric=$biometricEnabled, pref=$resolvedPreferred")
        return Result.success("Authentication preferences saved.")
    }

    suspend fun updateAutoLockTimeout(timeoutMillis: Long) {
        appPrefs.updateSecretChatPrefs(currentUserId) {
            it.copy(autoLockTimeoutMillis = timeoutMillis.coerceAtLeast(0L))
        }
    }

    suspend fun updateNotificationPrivacy(enabled: Boolean) {
        appPrefs.updateSecretChatPrefs(currentUserId) {
            it.copy(notificationPrivacyEnabled = enabled)
        }
        onSyncHidePreview(enabled)
    }

    suspend fun configureRecovery(
        currentPin: String,
        question: String,
        answer: String,
        confirmAnswer: String
    ): Result<String> {
        val prefs = currentPrefs()
        if (prefs.hasSecretPin && !CryptoKeyManager.verifySecret(currentPin.trim(), prefs.secretPinHash)) {
            return Result.failure(IllegalArgumentException("Current Secret PIN is incorrect."))
        }
        val (cleanQ, normA) = SecretChatPolicy.validateRecoverySetup(question, answer, confirmAnswer)
            .getOrElse { return Result.failure(it) }
        val answerHash = CryptoKeyManager.hashSecret(normA)
        appPrefs.updateSecretChatPrefs(currentUserId) {
            it.copy(recoveryQuestion = cleanQ, recoveryAnswerHash = answerHash)
        }
        onSecurityEvent("SECRET_CHAT_RECOVERY_UPDATED", "Recovery question configured")
        return Result.success("Recovery question saved securely.")
    }

    suspend fun resetAllSecretChatConfig() {
        appPrefs.clearSecretChatPrefs(currentUserId)
        lockSecretChat("Secret Chat settings reset")
        onSecurityEvent("SECRET_CHAT_RESET", "Secret Chat settings cleared on device")
    }

    fun onAppBackgrounded(autoLockTimeoutMillis: Long) {
        val current = _sessionState.value
        if (!current.isUnlocked) return
        val now = clock()
        if (autoLockTimeoutMillis <= 0L) {
            lockSecretChat("Locked immediately on background")
        } else {
            _sessionState.value = current.copy(backgroundedAtMillis = now)
        }
    }

    fun checkAndEnforceTimeout(autoLockTimeoutMillis: Long): Boolean {
        val current = _sessionState.value
        if (!current.isUnlocked) return false
        val now = clock()
        val maxExpired = now >= current.sessionExpiresAtMillis
        val bgAt = current.backgroundedAtMillis
        val bgExpired = bgAt != null && (now - bgAt >= autoLockTimeoutMillis)
        return if (maxExpired || bgExpired) {
            lockSecretChat("Session expired — please re-authenticate")
            true
        } else {
            if (bgAt != null) {
                _sessionState.value = current.copy(backgroundedAtMillis = null)
            }
            false
        }
    }

    fun lockSecretChat(reason: String? = null) {
        _sessionState.value = SecretChatSessionState(lockReason = reason)
    }

    private fun unlockSession(nowMillis: Long) {
        _sessionState.value = SecretChatSessionState(
            unlockedUid = currentUserId,
            isUnlocked = true,
            calculatorChallengePassed = true,
            unlockedAtMillis = nowMillis,
            sessionExpiresAtMillis = nowMillis + SecretChatPolicy.MAX_SESSION_DURATION_MILLIS,
            backgroundedAtMillis = null,
            lockReason = null
        )
    }
}

class SecretChatViewModel(
    private val appPrefs: AppPreferences,
    private val authRepo: AuthAndProfileRepository,
    val currentUserId: String
) : ViewModel() {

    val secretChatPrefs: StateFlow<SecretChatPrefs> = appPrefs.secretChatPrefsFlow(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SecretChatPrefs())

    private val controller = SecretChatController(
        appPrefs = appPrefs,
        currentUserId = currentUserId,
        onSecurityEvent = { eventType, details ->
            try {
                authRepo.logSecurityEvent(currentUserId, eventType, details)
            } catch (_: Exception) {
            }
        },
        onSyncHidePreview = { hide ->
            try {
                authRepo.updatePrivateSettings(mapOf("notifyHidePreview" to hide))
            } catch (_: Exception) {
            }
        }
    )

    val sessionState: StateFlow<SecretChatSessionState> = controller.sessionState

    private val _authFeedback = MutableStateFlow<String?>(null)
    val authFeedback: StateFlow<String?> = _authFeedback.asStateFlow()

    fun clearFeedback() {
        _authFeedback.value = null
    }

    fun verifySecretCalculation(rawExpr: String): Boolean =
        controller.verifySecretCalculation(rawExpr, secretChatPrefs.value)

    fun authenticateWithPin(pin: String, onResult: (SecretAuthResult) -> Unit) {
        viewModelScope.launch {
            val res = controller.authenticateWithPin(pin)
            if (res !is SecretAuthResult.Success) {
                _authFeedback.value = when (res) {
                    is SecretAuthResult.InvalidCredentials -> res.message
                    is SecretAuthResult.LockedOut -> res.message
                    is SecretAuthResult.Unavailable -> res.message
                    SecretAuthResult.Success -> null
                }
            } else {
                _authFeedback.value = null
            }
            onResult(res)
        }
    }

    fun authenticateWithBiometricSuccess(onResult: (SecretAuthResult) -> Unit) {
        viewModelScope.launch {
            val res = controller.authenticateWithBiometricSuccess()
            if (res !is SecretAuthResult.Success) {
                _authFeedback.value = when (res) {
                    is SecretAuthResult.InvalidCredentials -> res.message
                    is SecretAuthResult.LockedOut -> res.message
                    is SecretAuthResult.Unavailable -> res.message
                    SecretAuthResult.Success -> null
                }
            } else {
                _authFeedback.value = null
            }
            onResult(res)
        }
    }

    fun recordBiometricFailure(message: String, isLockout: Boolean) {
        viewModelScope.launch {
            val res = controller.recordBiometricFailure(isLockout)
            _authFeedback.value = when (res) {
                is SecretAuthResult.LockedOut -> res.message
                is SecretAuthResult.InvalidCredentials -> message
                else -> message
            }
        }
    }

    fun handleBiometricKeyInvalidated() {
        viewModelScope.launch {
            controller.handleBiometricKeyInvalidated()
            _authFeedback.value = "Device biometrics changed. Verify your Secret PIN to re-enable biometric unlock."
        }
    }

    fun recoverPinWithAnswer(
        answer: String,
        newPin: String,
        confirmPin: String,
        onComplete: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            val res = controller.recoverPinWithAnswer(answer, newPin, confirmPin)
            onComplete(res)
        }
    }

    fun setupInitialSecretChat(
        secretCalculation: String,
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
        confirmSecretCalculation: String = secretCalculation,
        onComplete: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            onComplete(
                controller.setupInitialSecretChat(
                    secretCalculation = secretCalculation,
                    pin = pin,
                    confirmPin = confirmPin,
                    enablePin = enablePin,
                    enableBiometric = enableBiometric,
                    preferredMethod = preferredMethod,
                    autoLockMillis = autoLockMillis,
                    notificationPrivacy = notificationPrivacy,
                    recoveryQuestion = recoveryQuestion,
                    recoveryAnswer = recoveryAnswer,
                    recoveryConfirm = recoveryConfirm,
                    confirmSecretCalculation = confirmSecretCalculation
                )
            )
        }
    }

    fun dismissCalculatorSetupPrompt() {
        viewModelScope.launch { controller.dismissCalculatorSetupPrompt() }
    }

    fun toggleFavoriteFilter(filterId: String) {
        viewModelScope.launch { controller.toggleFavoriteFilter(filterId) }
    }

    fun recordRecentFilter(filterId: String) {
        viewModelScope.launch { controller.recordRecentFilter(filterId) }
    }

    fun updateCameraPreferences(
        showGridDefault: Boolean? = null,
        lightweightMode: Boolean? = null,
        saveOriginalAspect: Boolean? = null
    ) {
        viewModelScope.launch {
            controller.updateCameraPreferences(showGridDefault, lightweightMode, saveOriginalAspect)
        }
    }

    fun setSecretChatEnabled(enabled: Boolean, currentPin: String?, onComplete: (Result<String>) -> Unit) {
        viewModelScope.launch { onComplete(controller.setSecretChatEnabled(enabled, currentPin)) }
    }

    fun updateSecretCalculation(
        currentPin: String,
        newCalc: String,
        confirmNewCalc: String = newCalc,
        onComplete: (Result<String>) -> Unit
    ) {
        viewModelScope.launch { onComplete(controller.updateSecretCalculation(currentPin, newCalc, confirmNewCalc)) }
    }

    fun changeSecretPin(currentPin: String, newPin: String, confirmPin: String, onComplete: (Result<String>) -> Unit) {
        viewModelScope.launch { onComplete(controller.changeSecretPin(currentPin, newPin, confirmPin)) }
    }

    fun updateAuthMethods(
        pinEnabled: Boolean,
        biometricEnabled: Boolean,
        preferredMethod: String,
        onComplete: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            onComplete(controller.updateAuthMethods(pinEnabled, biometricEnabled, preferredMethod))
        }
    }

    fun updateAutoLockTimeout(timeoutMillis: Long) {
        viewModelScope.launch { controller.updateAutoLockTimeout(timeoutMillis) }
    }

    fun updateNotificationPrivacy(enabled: Boolean) {
        viewModelScope.launch { controller.updateNotificationPrivacy(enabled) }
    }

    fun configureRecovery(
        currentPin: String,
        question: String,
        answer: String,
        confirmAnswer: String,
        onComplete: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            onComplete(controller.configureRecovery(currentPin, question, answer, confirmAnswer))
        }
    }

    fun resetAllSecretChatConfig(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            controller.resetAllSecretChatConfig()
            onComplete()
        }
    }

    fun onAppBackgrounded() {
        controller.onAppBackgrounded(secretChatPrefs.value.autoLockTimeoutMillis)
    }

    fun onAppForegrounded(): Boolean =
        controller.checkAndEnforceTimeout(secretChatPrefs.value.autoLockTimeoutMillis)

    fun checkAndEnforceTimeout(): Boolean =
        controller.checkAndEnforceTimeout(secretChatPrefs.value.autoLockTimeoutMillis)

    fun lockSecretChat(reason: String? = null) {
        controller.lockSecretChat(reason)
    }

    override fun onCleared() {
        super.onCleared()
        controller.lockSecretChat("ViewModel cleared")
    }
}

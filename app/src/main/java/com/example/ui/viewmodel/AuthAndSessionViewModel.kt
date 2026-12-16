package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.CryptoKeyManager
import com.example.data.local.LocalSecurityPrefs
import com.example.data.model.AppConfig
import com.example.data.model.SecurityLog
import com.example.data.model.UserPrivate
import com.example.data.model.UserProfile
import com.example.data.remote.AuthAndProfileRepository
import com.example.data.remote.UiState
import com.example.data.remote.UserRole
import com.example.data.remote.unwrapFirestoreError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthAndSessionViewModel(
    private val authRepo: AuthAndProfileRepository,
    private val appPrefs: AppPreferences,
    val currentUserId: String
) : ViewModel() {

    val appConfig: StateFlow<AppConfig> = authRepo.observeAppConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppConfig())

    val localPrefs: StateFlow<LocalSecurityPrefs> = appPrefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalSecurityPrefs())

    val myProfileState: StateFlow<UiState<UserProfile?>> = authRepo.observeMyProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fs = unwrapFirestoreError(error)
            if (fs == null && error is CancellationException) throw error
            emit(UiState.Error((fs ?: error).message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myPrivateState: StateFlow<UiState<UserPrivate?>> = authRepo.observeMyPrivate(currentUserId)
        .map<UserPrivate?, UiState<UserPrivate?>> { UiState.Success(it) }
        .catch { error ->
            val fs = unwrapFirestoreError(error)
            if (fs == null && error is CancellationException) throw error
            emit(UiState.Error((fs ?: error).message ?: "Failed to load private settings"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val communityProfiles: StateFlow<List<UserProfile>> = authRepo.observeAllCommunityProfiles()
        .catch { error ->
            val fs = unwrapFirestoreError(error)
            if (fs == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val securityLogs: StateFlow<List<SecurityLog>> = authRepo.observeSecurityLogs(currentUserId)
        .catch { error ->
            val fs = unwrapFirestoreError(error)
            if (fs == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _roleState = MutableStateFlow<UiState<UserRole>>(UiState.Loading)
    val roleState: StateFlow<UiState<UserRole>> = _roleState.asStateFlow()

    private val _userRole = MutableStateFlow(UserRole.NORMAL_USER)
    val userRole: StateFlow<UserRole> = _userRole.asStateFlow()

    val isAdmin: StateFlow<Boolean> = _userRole
        .map { it.isAdminAccessAllowed }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    private val _appUnlocked = MutableStateFlow(false)
    val appUnlocked: StateFlow<Boolean> = _appUnlocked.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    init {
        viewModelScope.launch {
            val resolved = authRepo.resolveUserRole(currentUserId, forceTokenRefresh = true)
            _userRole.value = resolved
            _roleState.value = UiState.Success(resolved)
            authRepo.updatePresence(true)
            authRepo.syncFcmToken()
        }
    }

    fun refreshUserRole(forceTokenRefresh: Boolean = true, onComplete: (UserRole) -> Unit = {}) {
        viewModelScope.launch {
            val resolved = authRepo.resolveUserRole(currentUserId, forceTokenRefresh = forceTokenRefresh)
            _userRole.value = resolved
            _roleState.value = UiState.Success(resolved)
            onComplete(resolved)
        }
    }

    fun logUnauthorizedAdminAttempt(route: String) {
        viewModelScope.launch {
            authRepo.logSecurityEvent(
                uid = currentUserId,
                eventType = "UNAUTHORIZED_ADMIN_ROUTE_ATTEMPT",
                details = "Blocked non-admin navigation attempt to $route (role=${_userRole.value.name})"
            )
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun unlockWithBiometric() {
        _appUnlocked.value = true
        viewModelScope.launch { appPrefs.resetFailedAttempts() }
    }

    fun verifyPinAndUnlock(pin: String): Boolean {
        val prefs = localPrefs.value
        val now = System.currentTimeMillis()
        if (prefs.lockedUntilMillis > now) {
            val sec = ((prefs.lockedUntilMillis - now) / 1000L).coerceAtLeast(1L)
            _statusBanner.value = "Too many attempts. Try again in ${sec}s."
            return false
        }
        if (prefs.appPinHash.isBlank()) {
            _appUnlocked.value = true
            return true
        }
        return if (CryptoKeyManager.verifyPin(pin, prefs.appPinHash)) {
            _appUnlocked.value = true
            viewModelScope.launch { appPrefs.resetFailedAttempts() }
            true
        } else {
            val nextAttempts = prefs.failedAttempts + 1
            val lockUntil = if (nextAttempts >= 5) now + 30_000L else 0L
            viewModelScope.launch {
                appPrefs.recordFailedAttempt(nextAttempts, lockUntil)
                authRepo.logSecurityEvent(currentUserId, "PIN_UNLOCK_FAILED", "Attempt #$nextAttempts failed")
            }
            _statusBanner.value = if (lockUntil > 0L) "5 failed attempts — locked for 30 seconds" else "Incorrect PIN ($nextAttempts/5)"
            false
        }
    }

    fun checkUsername(raw: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val norm = AuthAndProfileRepository.normalizeUsername(raw)
            val res = authRepo.checkUsernameAvailable(norm)
            res.fold(
                onSuccess = { avail ->
                    onResult(avail, if (avail) "@$norm is available" else "@$norm is already taken")
                },
                onFailure = { err ->
                    onResult(false, err.message ?: "Invalid username")
                }
            )
        }
    }

    fun registerAccount(
        username: String,
        displayName: String,
        mobileNumber: String,
        email: String,
        avatarBase64: String,
        privacyConsentAccepted: Boolean,
        optionalAppPin: String
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val pinHash = if (optionalAppPin.length >= 4) {
                appPrefs.setAppPin(optionalAppPin)
                CryptoKeyManager.hashPin(optionalAppPin)
            } else ""

            val res = authRepo.completeRegistration(
                rawUsername = username,
                displayName = displayName,
                mobileNumber = mobileNumber,
                email = email,
                avatarBase64 = avatarBase64,
                privacyConsentAccepted = privacyConsentAccepted,
                pinHash = pinHash
            )
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    _appUnlocked.value = true
                    _statusBanner.value = "Account activated"
                },
                onFailure = { _statusBanner.value = it.message ?: "Registration failed" }
            )
        }
    }

    fun updateProfile(displayName: String, bio: String, avatarBase64: String?) {
        viewModelScope.launch {
            val res = authRepo.updateProfile(displayName, bio, avatarBase64)
            _statusBanner.value = res.fold(
                onSuccess = { "Profile updated" },
                onFailure = { it.message ?: "Failed to update profile" }
            )
        }
    }

    fun updateMobileNumber(newMobile: String) {
        viewModelScope.launch {
            val res = authRepo.updateMobileNumber(newMobile)
            _statusBanner.value = res.fold(
                onSuccess = { "Mobile updated (status reset to Not Verified until verified)" },
                onFailure = { it.message ?: "Failed to update mobile" }
            )
        }
    }

    fun requestMobileOtpCheck(priv: UserPrivate) {
        viewModelScope.launch {
            val res = authRepo.requestOptionalMobileOtpCheck(priv, appConfig.value)
            _statusBanner.value = res.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "OTP request blocked" }
            )
        }
    }

    fun setAppPin(pin: String?) {
        viewModelScope.launch {
            appPrefs.setAppPin(pin)
            val hash = if (pin.isNullOrBlank()) "" else CryptoKeyManager.hashPin(pin)
            authRepo.updatePrivateSettings(mapOf("pinHash" to hash))
            authRepo.logSecurityEvent(currentUserId, "APP_PIN_UPDATED", if (pin.isNullOrBlank()) "PIN removed" else "App PIN configured")
            _statusBanner.value = if (pin.isNullOrBlank()) "App PIN disabled" else "App PIN saved securely"
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.setBiometricEnabled(enabled)
            authRepo.updatePrivateSettings(mapOf("biometricEnabled" to enabled))
        }
    }

    fun setScreenPrivacy(enabled: Boolean) {
        viewModelScope.launch {
            appPrefs.setScreenPrivacy(enabled)
            authRepo.updatePrivateSettings(mapOf("screenPrivacyEnabled" to enabled))
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { appPrefs.setDarkTheme(enabled) }
    }

    fun updateNotificationPref(key: String, value: Boolean) {
        viewModelScope.launch {
            authRepo.updatePrivateSettings(mapOf(key to value))
        }
    }

    fun acceptSocialExperiencePolicy(version: String, onComplete: () -> Unit = {}) {
        val cleanVersion = version.trim().take(32)
        if (cleanVersion.isBlank()) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            _isSubmitting.value = true
            appPrefs.updateSecretChatPrefs(currentUserId) {
                it.copy(
                    acceptedSocialTermsVersion = cleanVersion,
                    acceptedSocialTermsAtMillis = now
                )
            }
            val res = authRepo.acceptSocialExperiencePolicy(cleanVersion, now)
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    _statusBanner.value = "Accepted Social Experience Policy v$cleanVersion"
                    onComplete()
                },
                onFailure = { err ->
                    _statusBanner.value = err.message ?: "Saved locally; cloud policy sync pending"
                    onComplete()
                }
            )
        }
    }

    fun deleteMyAccount(
        username: String,
        onClearLocalData: suspend () -> Unit,
        onComplete: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                onClearLocalData()
            } catch (_: Exception) {}
            try {
                appPrefs.clearAllLocalPrefs()
            } catch (_: Exception) {}
            val res = authRepo.deleteMyAccountAndData(username)
            _isSubmitting.value = false
            onComplete(res)
        }
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch { authRepo.updatePresence(false) }
    }
}

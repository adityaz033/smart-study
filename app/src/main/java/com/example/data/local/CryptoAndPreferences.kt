package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Security
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

private val Context.dataStore by preferencesDataStore(name = "study_circle_prefs")

object CryptoKeyManager {
    private const val KEY_ALIAS = "study_circle_master_aes_v1"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val PBKDF2_ITERATIONS = 12000

    @Volatile
    private var jvmFallbackTestKey: SecretKey? = null

    private fun hasAndroidKeyStore(): Boolean = Security.getProvider(ANDROID_KEYSTORE) != null

    private fun getOrCreateKey(): SecretKey {
        if (!hasAndroidKeyStore()) {
            // Only reachable in pure JVM / Robolectric harnesses where AndroidKeyStore provider is absent.
            val existingTestKey = jvmFallbackTestKey
            if (existingTestKey != null) return existingTestKey
            synchronized(this) {
                val again = jvmFallbackTestKey
                if (again != null) return again
                val gen = KeyGenerator.getInstance("AES")
                gen.init(256)
                val created = gen.generateKey()
                jvmFallbackTestKey = created
                return created
            }
        }
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(spec)
        return generator.generateKey()
    }

    fun encryptText(plain: String): String {
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP)
        } catch (_: Exception) {
            ""
        }
    }

    fun decryptText(payload: String): String? {
        return try {
            val parts = payload.split(":")
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val data = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun hashSecret(secret: String): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return Base64.encodeToString(salt, Base64.NO_WRAP) + "$" + Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    fun verifySecret(secret: String, stored: String): Boolean {
        if (stored.isBlank()) return false
        val parts = stored.split("$")
        if (parts.size != 2) return false
        return try {
            val salt = Base64.decode(parts[0], Base64.NO_WRAP)
            val expected = Base64.decode(parts[1], Base64.NO_WRAP)
            val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val actual = factory.generateSecret(spec).encoded
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    fun hashPin(pin: String): String = hashSecret(pin)

    fun verifyPin(pin: String, stored: String): Boolean = verifySecret(pin, stored)
}

data class LocalSecurityPrefs(
    val darkTheme: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val appPinHash: String = "",
    val biometricEnabled: Boolean = false,
    val screenPrivacyEnabled: Boolean = false,
    val failedAttempts: Int = 0,
    val lockedUntilMillis: Long = 0L,
    val chatLockPinsJson: String = "{}"
)

data class SecretChatPrefs(
    val enabled: Boolean = false,
    val secretCalcHash: String = "",
    val secretPinHash: String = "",
    val pinAuthEnabled: Boolean = true,
    val biometricAuthEnabled: Boolean = false,
    val preferredAuthMethod: String = AUTH_METHOD_BIOMETRIC, // AUTH_METHOD_BIOMETRIC or AUTH_METHOD_PIN
    val autoLockTimeoutMillis: Long = 0L, // 0L = immediate when backgrounded
    val notificationPrivacyEnabled: Boolean = true,
    val recoveryQuestion: String = "",
    val recoveryAnswerHash: String = "",
    val failedAttempts: Int = 0,
    val lockedUntilMillis: Long = 0L,
    val biometricKeyInvalidated: Boolean = false,
    val chatLockPinsJson: String = "{}",
    val acceptedSocialTermsVersion: String = "",
    val acceptedSocialTermsAtMillis: Long = 0L,
    val calculatorSetupDismissed: Boolean = false,
    val favoriteFilterIds: Set<String> = emptySet(),
    val recentFilterIds: List<String> = emptyList(),
    val cameraShowGridDefault: Boolean = false,
    val cameraLightweightMode: Boolean = false,
    val cameraSaveOriginalAspect: Boolean = true
) {
    val hasSecretCalculation: Boolean get() = secretCalcHash.isNotBlank()
    val hasSecretPin: Boolean get() = secretPinHash.isNotBlank()
    val isConfigured: Boolean get() = enabled && hasSecretCalculation && hasSecretPin
    val hasRecoveryConfigured: Boolean get() = recoveryQuestion.isNotBlank() && recoveryAnswerHash.isNotBlank()

    companion object {
        const val AUTH_METHOD_BIOMETRIC = "biometric"
        const val AUTH_METHOD_PIN = "pin"
    }
}

class AppPreferences(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val APP_PIN_HASH = stringPreferencesKey("app_pin_hash_enc")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val SCREEN_PRIVACY = booleanPreferencesKey("screen_privacy")
        val FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        val LOCKED_UNTIL = longPreferencesKey("locked_until")
        val CHAT_LOCK_PINS = stringPreferencesKey("chat_lock_pins_enc")

        fun secretChatKey(uid: String) = stringPreferencesKey("secret_chat_cfg_enc_${uid.take(128)}")
    }

    val prefsFlow: Flow<LocalSecurityPrefs> = context.dataStore.data.map { prefs ->
        val rawEncPin = prefs[Keys.APP_PIN_HASH] ?: ""
        val decPin = if (rawEncPin.isNotBlank()) CryptoKeyManager.decryptText(rawEncPin) ?: "" else ""
        val rawEncChats = prefs[Keys.CHAT_LOCK_PINS] ?: ""
        val decChats = if (rawEncChats.isNotBlank()) CryptoKeyManager.decryptText(rawEncChats) ?: "{}" else "{}"
        LocalSecurityPrefs(
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            appPinHash = decPin,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            screenPrivacyEnabled = prefs[Keys.SCREEN_PRIVACY] ?: false,
            failedAttempts = prefs[Keys.FAILED_ATTEMPTS] ?: 0,
            lockedUntilMillis = prefs[Keys.LOCKED_UNTIL] ?: 0L,
            chatLockPinsJson = decChats
        )
    }

    fun secretChatPrefsFlow(uid: String): Flow<SecretChatPrefs> {
        val key = Keys.secretChatKey(uid)
        return context.dataStore.data.map { prefs ->
            decodeSecretChatPrefs(prefs[key])
        }
    }

    suspend fun getSecretChatPrefsOnce(uid: String): SecretChatPrefs {
        val prefs = context.dataStore.data.first()
        return decodeSecretChatPrefs(prefs[Keys.secretChatKey(uid)])
    }

    suspend fun updateSecretChatPrefs(uid: String, transform: (SecretChatPrefs) -> SecretChatPrefs) {
        if (uid.isBlank()) return
        val key = Keys.secretChatKey(uid)
        context.dataStore.edit { prefs ->
            val current = decodeSecretChatPrefs(prefs[key])
            val updated = transform(current)
            val encoded = CryptoKeyManager.encryptText(encodeSecretChatPrefs(updated))
            if (encoded.isNotBlank()) {
                prefs[key] = encoded
            }
        }
    }

    suspend fun clearSecretChatPrefs(uid: String) {
        if (uid.isBlank()) return
        context.dataStore.edit { it.remove(Keys.secretChatKey(uid)) }
        BiometricAuthHelper.deleteBiometricKey(uid)
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setAppPin(pin: String?) {
        context.dataStore.edit {
            if (pin.isNullOrBlank()) {
                it.remove(Keys.APP_PIN_HASH)
            } else {
                val hash = CryptoKeyManager.hashPin(pin)
                it[Keys.APP_PIN_HASH] = CryptoKeyManager.encryptText(hash)
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setScreenPrivacy(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SCREEN_PRIVACY] = enabled }
    }

    suspend fun recordFailedAttempt(attempts: Int, lockUntilMillis: Long) {
        context.dataStore.edit {
            it[Keys.FAILED_ATTEMPTS] = attempts
            it[Keys.LOCKED_UNTIL] = lockUntilMillis
        }
    }

    suspend fun resetFailedAttempts() {
        context.dataStore.edit {
            it[Keys.FAILED_ATTEMPTS] = 0
            it[Keys.LOCKED_UNTIL] = 0L
        }
    }

    suspend fun saveChatLocksJson(json: String) {
        context.dataStore.edit {
            it[Keys.CHAT_LOCK_PINS] = CryptoKeyManager.encryptText(json)
        }
    }

    suspend fun clearAllLocalPrefs() {
        context.dataStore.edit { it.clear() }
    }

    private fun decodeSecretChatPrefs(rawEncrypted: String?): SecretChatPrefs {
        if (rawEncrypted.isNullOrBlank()) return SecretChatPrefs()
        val decrypted = CryptoKeyManager.decryptText(rawEncrypted) ?: return SecretChatPrefs()
        return try {
            val obj = JSONObject(decrypted)
            SecretChatPrefs(
                enabled = obj.optBoolean("enabled", false),
                secretCalcHash = obj.optString("secretCalcHash", ""),
                secretPinHash = obj.optString("secretPinHash", ""),
                pinAuthEnabled = obj.optBoolean("pinAuthEnabled", true),
                biometricAuthEnabled = obj.optBoolean("biometricAuthEnabled", false),
                preferredAuthMethod = obj.optString("preferredAuthMethod", SecretChatPrefs.AUTH_METHOD_BIOMETRIC),
                autoLockTimeoutMillis = obj.optLong("autoLockTimeoutMillis", 0L),
                notificationPrivacyEnabled = obj.optBoolean("notificationPrivacyEnabled", true),
                recoveryQuestion = obj.optString("recoveryQuestion", ""),
                recoveryAnswerHash = obj.optString("recoveryAnswerHash", ""),
                failedAttempts = obj.optInt("failedAttempts", 0),
                lockedUntilMillis = obj.optLong("lockedUntilMillis", 0L),
                biometricKeyInvalidated = obj.optBoolean("biometricKeyInvalidated", false),
                chatLockPinsJson = obj.optString("chatLockPinsJson", "{}"),
                acceptedSocialTermsVersion = obj.optString("acceptedSocialTermsVersion", ""),
                acceptedSocialTermsAtMillis = obj.optLong("acceptedSocialTermsAtMillis", 0L),
                calculatorSetupDismissed = obj.optBoolean("calculatorSetupDismissed", false),
                favoriteFilterIds = obj.optString("favoriteFilterIds", "")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .toSet(),
                recentFilterIds = obj.optString("recentFilterIds", "")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(12),
                cameraShowGridDefault = obj.optBoolean("cameraShowGridDefault", false),
                cameraLightweightMode = obj.optBoolean("cameraLightweightMode", false),
                cameraSaveOriginalAspect = obj.optBoolean("cameraSaveOriginalAspect", true)
            )
        } catch (_: Exception) {
            SecretChatPrefs()
        }
    }

    private fun encodeSecretChatPrefs(prefs: SecretChatPrefs): String {
        return JSONObject().apply {
            put("enabled", prefs.enabled)
            put("secretCalcHash", prefs.secretCalcHash)
            put("secretPinHash", prefs.secretPinHash)
            put("pinAuthEnabled", prefs.pinAuthEnabled)
            put("biometricAuthEnabled", prefs.biometricAuthEnabled)
            put("preferredAuthMethod", prefs.preferredAuthMethod)
            put("autoLockTimeoutMillis", prefs.autoLockTimeoutMillis)
            put("notificationPrivacyEnabled", prefs.notificationPrivacyEnabled)
            put("recoveryQuestion", prefs.recoveryQuestion)
            put("recoveryAnswerHash", prefs.recoveryAnswerHash)
            put("failedAttempts", prefs.failedAttempts)
            put("lockedUntilMillis", prefs.lockedUntilMillis)
            put("biometricKeyInvalidated", prefs.biometricKeyInvalidated)
            put("chatLockPinsJson", prefs.chatLockPinsJson)
            put("acceptedSocialTermsVersion", prefs.acceptedSocialTermsVersion)
            put("acceptedSocialTermsAtMillis", prefs.acceptedSocialTermsAtMillis)
            put("calculatorSetupDismissed", prefs.calculatorSetupDismissed)
            put("favoriteFilterIds", prefs.favoriteFilterIds.joinToString(","))
            put("recentFilterIds", prefs.recentFilterIds.joinToString(","))
            put("cameraShowGridDefault", prefs.cameraShowGridDefault)
            put("cameraLightweightMode", prefs.cameraLightweightMode)
            put("cameraSaveOriginalAspect", prefs.cameraSaveOriginalAspect)
        }.toString()
    }
}

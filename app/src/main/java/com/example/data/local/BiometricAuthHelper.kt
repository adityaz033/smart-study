package com.example.data.local

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.data.remote.findActivity
import java.security.KeyStore
import java.security.Security
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

enum class BiometricAvailability {
    AVAILABLE,
    NO_HARDWARE,
    TEMPORARILY_UNAVAILABLE,
    NOT_ENROLLED,
    UNAVAILABLE
}

data class BiometricStatus(
    val availability: BiometricAvailability,
    val supportsStrongCrypto: Boolean,
    val explanation: String
) {
    val isUsable: Boolean get() = availability == BiometricAvailability.AVAILABLE
}

sealed interface BiometricCryptoPrepResult {
    data class Ready(val cryptoObject: BiometricPrompt.CryptoObject) : BiometricCryptoPrepResult
    data object KeyInvalidated : BiometricCryptoPrepResult
    data object NoCryptoNeeded : BiometricCryptoPrepResult
    data object HardwareUnavailable : BiometricCryptoPrepResult
}

object BiometricAuthHelper {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val BIO_KEY_PREFIX = "smart_study_secret_chat_bio_v1_"

    fun checkBiometricStatus(context: Context): BiometricStatus {
        val manager = BiometricManager.from(context)
        val strongRes = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        if (strongRes == BiometricManager.BIOMETRIC_SUCCESS) {
            return BiometricStatus(
                availability = BiometricAvailability.AVAILABLE,
                supportsStrongCrypto = true,
                explanation = "Fingerprint / strong biometric authentication is ready."
            )
        }
        val weakRes = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        return when (weakRes) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus(
                availability = BiometricAvailability.AVAILABLE,
                supportsStrongCrypto = false,
                explanation = "Device biometric authentication is ready."
            )
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus(
                availability = BiometricAvailability.NOT_ENROLLED,
                supportsStrongCrypto = false,
                explanation = "No fingerprint or biometric is enrolled on this device. Use your Secret PIN or enroll biometrics in Android Settings."
            )
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricStatus(
                availability = BiometricAvailability.NO_HARDWARE,
                supportsStrongCrypto = false,
                explanation = "This device does not have biometric hardware. Secret PIN authentication is active."
            )
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricStatus(
                availability = BiometricAvailability.TEMPORARILY_UNAVAILABLE,
                supportsStrongCrypto = false,
                explanation = "Biometric sensor is temporarily unavailable. Use your Secret PIN instead."
            )
            else -> BiometricStatus(
                availability = BiometricAvailability.UNAVAILABLE,
                supportsStrongCrypto = false,
                explanation = "Biometric authentication is currently unavailable. Please use your Secret PIN."
            )
        }
    }

    private fun keyAliasForUser(uid: String): String {
        val safeUid = uid.replace(Regex("[^a-zA-Z0-9_]"), "_").take(48).ifBlank { "default" }
        return "$BIO_KEY_PREFIX$safeUid"
    }

    fun prepareCryptoObject(context: Context, uid: String): BiometricCryptoPrepResult {
        val status = checkBiometricStatus(context)
        if (!status.isUsable) return BiometricCryptoPrepResult.HardwareUnavailable
        if (!status.supportsStrongCrypto || Security.getProvider(ANDROID_KEYSTORE) == null) {
            return BiometricCryptoPrepResult.NoCryptoNeeded
        }
        val alias = keyAliasForUser(uid)
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val key = (ks.getKey(alias, null) as? SecretKey) ?: createBiometricKey(alias)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            BiometricCryptoPrepResult.Ready(BiometricPrompt.CryptoObject(cipher))
        } catch (_: KeyPermanentlyInvalidatedException) {
            deleteBiometricKey(uid)
            BiometricCryptoPrepResult.KeyInvalidated
        } catch (_: Exception) {
            // If Keystore biometric key cannot initialize cleanly (e.g. enrollment race or OEM quirk),
            // treat as invalidated when key already existed or unavailable rather than pretending success.
            BiometricCryptoPrepResult.HardwareUnavailable
        }
    }

    fun resetBiometricKey(uid: String): Boolean {
        if (Security.getProvider(ANDROID_KEYSTORE) == null) return false
        return try {
            deleteBiometricKey(uid)
            createBiometricKey(keyAliasForUser(uid))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun deleteBiometricKey(uid: String) {
        if (Security.getProvider(ANDROID_KEYSTORE) == null) return
        try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val alias = keyAliasForUser(uid)
            if (ks.containsAlias(alias)) {
                ks.deleteEntry(alias)
            }
        } catch (_: Exception) {
        }
    }

    private fun createBiometricKey(alias: String): SecretKey {
        val builder = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            @Suppress("DEPRECATION")
            builder.setUserAuthenticationValidityDurationSeconds(-1)
        }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(builder.build())
        return generator.generateKey()
    }

    fun launchBiometricPrompt(
        context: Context,
        uid: String,
        title: String = "Unlock Secret Chat",
        subtitle: String = "Confirm your identity to continue",
        negativeButtonText: String = "Use Secret PIN",
        onSuccess: () -> Unit,
        onErrorOrFailed: (message: String, isLockout: Boolean, shouldFallbackToPin: Boolean) -> Unit,
        onKeyInvalidated: () -> Unit
    ) {
        val activity = context.findActivity() as? FragmentActivity
        if (activity == null) {
            onErrorOrFailed("Biometric prompt requires an active screen. Use your Secret PIN.", false, true)
            return
        }
        val status = checkBiometricStatus(context)
        if (!status.isUsable) {
            onErrorOrFailed(status.explanation, false, true)
            return
        }

        val cryptoPrep = prepareCryptoObject(context, uid)
        if (cryptoPrep is BiometricCryptoPrepResult.KeyInvalidated) {
            onKeyInvalidated()
            return
        }
        if (cryptoPrep is BiometricCryptoPrepResult.HardwareUnavailable) {
            onErrorOrFailed("Biometric security key unavailable. Use your Secret PIN.", false, true)
            return
        }

        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    if (cryptoPrep is BiometricCryptoPrepResult.Ready) {
                        val cipher = result.cryptoObject?.cipher
                        if (cipher == null) {
                            onErrorOrFailed("Biometric cryptographic verification failed. Use your Secret PIN.", false, true)
                            return
                        }
                        try {
                            // Verify the unlocked cipher actually executes cleanly before accepting authentication.
                            cipher.doFinal("smart_study_bio_ok".toByteArray(Charsets.UTF_8))
                        } catch (_: Exception) {
                            onErrorOrFailed("Biometric verification could not be confirmed. Use your Secret PIN.", false, true)
                            return
                        }
                    }
                    onSuccess()
                }

                override fun onAuthenticationFailed() {
                    onErrorOrFailed("Biometric not recognized. Try again or use Secret PIN.", false, false)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val isLockout = errorCode == BiometricPrompt.ERROR_LOCKOUT ||
                        errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT
                    val isCancel = errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    val message = when {
                        isLockout -> "Too many failed biometric attempts. Please authenticate with your Secret PIN."
                        isCancel -> "Switched to Secret PIN authentication."
                        else -> errString.toString().ifBlank { "Biometric unavailable. Use your Secret PIN." }
                    }
                    onErrorOrFailed(message, isLockout, true)
                }
            }
        )

        val authenticators = if (cryptoPrep is BiometricCryptoPrepResult.Ready) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        } else {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
        }

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(authenticators)
            .build()

        when (cryptoPrep) {
            is BiometricCryptoPrepResult.Ready -> prompt.authenticate(info, cryptoPrep.cryptoObject)
            BiometricCryptoPrepResult.NoCryptoNeeded -> prompt.authenticate(info)
            else -> onErrorOrFailed("Biometric unavailable. Use your Secret PIN.", false, true)
        }
    }
}

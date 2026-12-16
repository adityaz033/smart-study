package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.model.AppConfig
import com.example.data.model.SecurityLog
import com.example.data.model.UserPrivate
import com.example.data.model.UserProfile
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val INITIAL_SUPER_ADMIN_EMAIL = "adityagamer1007@gmail.com"

enum class UserRole {
    SUPER_ADMIN,
    ADMIN,
    NORMAL_USER;

    val isAdminAccessAllowed: Boolean
        get() = this == SUPER_ADMIN || this == ADMIN
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val existingUser = try {
        Firebase.auth.currentUser
    } catch (_: IllegalStateException) {
        onUnauthenticated()
        return
    }
    if (existingUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            onUnauthenticated()
        } catch (_: GetCredentialException) {
            onUnauthenticated()
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credentials found on device: ${e.message}", e)
            onAuthError("No Google account available on this device. Please sign in to a Google account in Android Settings first.")
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Credential Manager sign-in error", e)
            onAuthError(e.localizedMessage ?: "Google Sign-In could not be completed")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

class AuthAndProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Authentication required")

    fun observeMyProfile(uid: String): Flow<UserProfile?> =
        db.collection("user_profiles").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val ex = fsErr ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.GET, "user_profiles/$uid")
                }
                throw error
            }

    fun observeMyPrivate(uid: String): Flow<UserPrivate?> =
        db.collection("users_private").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val ex = fsErr ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.GET, "users_private/$uid")
                }
                throw error
            }

    fun observeAppConfig(): Flow<AppConfig> =
        db.collection("app_config").document("main")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: AppConfig()
                } else {
                    AppConfig()
                }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(AppConfig())
            }

    fun observeAllCommunityProfiles(): Flow<List<UserProfile>> =
        db.collection("user_profiles")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val ex = fsErr ?: (error as? Exception)
                if (ex != null && auth.currentUser != null) {
                    handleFirestoreError(ex, OperationType.LIST, "user_profiles")
                }
                throw error
            }

    fun observeSecurityLogs(uid: String): Flow<List<SecurityLog>> =
        db.collection("security_logs")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(SecurityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val ex = fsErr ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, "security_logs")
                }
                throw error
            }

    suspend fun checkUsernameAvailable(rawUsername: String): Result<Boolean> {
        val normalized = normalizeUsername(rawUsername)
        if (!isValidUsernameFormat(normalized)) {
            return Result.failure(IllegalArgumentException("Username must be 3–24 chars (a-z, 0-9, _)"))
        }
        return try {
            val snap = db.collection("usernames").document(normalized).get().await()
            Result.success(!snap.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$normalized")
            Result.failure(e)
        }
    }

    suspend fun completeRegistration(
        rawUsername: String,
        displayName: String,
        mobileNumber: String,
        email: String,
        avatarBase64: String,
        privacyConsentAccepted: Boolean,
        pinHash: String
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val normalized = normalizeUsername(rawUsername)
        if (!isValidUsernameFormat(normalized)) {
            return Result.failure(IllegalArgumentException("Username must be 3–24 lowercase letters, digits, or _"))
        }
        val cleanName = displayName.trim()
        if (cleanName.isEmpty() || cleanName.length > 60) {
            return Result.failure(IllegalArgumentException("Display name must be 1–60 characters"))
        }
        if (!privacyConsentAccepted) {
            return Result.failure(IllegalArgumentException("You must accept the disclosed Privacy & Admin Chat Access policy"))
        }
        val currentUser = auth.currentUser
        val verifiedEmail = currentUser?.isEmailVerified == true
        val cleanEmail = email.trim().ifBlank { currentUser?.email ?: "" }
        if (cleanEmail.length < 3 || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Valid email address is required"))
        }

        return try {
            db.runTransaction { tx ->
                val usernameRef = db.collection("usernames").document(normalized)
                val existingClaim = tx.get(usernameRef)
                if (existingClaim.exists() && existingClaim.getString("uid") != uid) {
                    throw IllegalStateException("Username @$normalized is already taken")
                }

                if (!existingClaim.exists()) {
                    tx.set(
                        usernameRef,
                        mapOf(
                            "username" to normalized,
                            "uid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val profileRef = db.collection("user_profiles").document(uid)
                tx.set(
                    profileRef,
                    mapOf(
                        "userId" to uid,
                        "username" to normalized,
                        "displayName" to cleanName,
                        "bio" to "",
                        "avatarData" to avatarBase64.take(240000),
                        "online" to true,
                        "lastSeenMillis" to System.currentTimeMillis(),
                        "sparkScore" to 0L,
                        "streakCount" to 0L,
                        "lastActiveDayKey" to "",
                        "socialBadges" to emptyList<String>(),
                        "accountStatus" to "active",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val privateRef = db.collection("users_private").document(uid)
                tx.set(
                    privateRef,
                    mapOf(
                        "userId" to uid,
                        "email" to cleanEmail,
                        "emailVerified" to verifiedEmail,
                        "mobileNumber" to mobileNumber.trim().take(20),
                        "mobileStatus" to "not_verified",
                        "privacyConsentAccepted" to true,
                        "privacyConsentAtMillis" to System.currentTimeMillis(),
                        "pinHash" to pinHash,
                        "biometricEnabled" to false,
                        "screenPrivacyEnabled" to false,
                        "notifyMessages" to true,
                        "notifyGroups" to true,
                        "notifyFriends" to true,
                        "notifyStories" to true,
                        "notifyLikes" to true,
                        "notifyComments" to true,
                        "notifyCalls" to true,
                        "notifyAnnouncements" to true,
                        "notifySound" to true,
                        "notifyHidePreview" to false,
                        "passwordResetRequested" to false,
                        "otpRequestCount" to 0L,
                        "lastOtpRequestMillis" to 0L,
                        "socialTermsVersionAccepted" to "",
                        "socialTermsAcceptedAtMillis" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            logSecurityEvent(uid, "ACCOUNT_REGISTERED", "Profile @$normalized activated with privacy consent")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "user_profiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(displayName: String, bio: String, avatarBase64: String?): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = displayName.trim()
        if (cleanName.isEmpty() || cleanName.length > 60) {
            return Result.failure(IllegalArgumentException("Display name must be 1–60 characters"))
        }
        return try {
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "bio" to bio.trim().take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarBase64 != null) {
                updates["avatarData"] = avatarBase64.take(240000)
            }
            db.collection("user_profiles").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "user_profiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun updatePresence(online: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("user_profiles").document(uid)
                .update(
                    mapOf(
                        "online" to online,
                        "lastSeenMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (_: Exception) {
            // Presence is best-effort
        }
    }

    suspend fun updateMobileNumber(newMobileNumber: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val clean = newMobileNumber.trim().take(20)
        if (clean.length < 7) {
            return Result.failure(IllegalArgumentException("Enter a valid mobile number"))
        }
        return try {
            // Changing number always resets verification status to not_verified
            db.collection("users_private").document(uid).update(
                mapOf(
                    "mobileNumber" to clean,
                    "mobileStatus" to "not_verified",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logSecurityEvent(uid, "MOBILE_CHANGED", "Mobile number updated; verification reset to not_verified")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun requestOptionalMobileOtpCheck(currentPrivate: UserPrivate, appConfig: AppConfig): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (currentPrivate.mobileNumber.isBlank()) {
            return Result.failure(IllegalArgumentException("Add a mobile number first before requesting verification"))
        }
        val now = System.currentTimeMillis()
        val elapsed = now - currentPrivate.lastOtpRequestMillis
        if (elapsed < 60_000L) {
            val waitSec = ((60_000L - elapsed) / 1000L).coerceAtLeast(1L)
            return Result.failure(IllegalStateException("Rate limit active. Please wait ${waitSec}s before retrying."))
        }
        return try {
            db.collection("users_private").document(uid).update(
                mapOf(
                    "otpRequestCount" to (currentPrivate.otpRequestCount + 1L),
                    "lastOtpRequestMillis" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logSecurityEvent(uid, "MOBILE_OTP_REQUESTED", "User explicitly requested mobile verification check")
            if (!appConfig.otpProviderConfigured) {
                Result.success(
                    "No SMS/WhatsApp OTP provider is currently configured (₹0 budget mode). " +
                        "Your mobile status remains Not Verified and the app continues working normally. " +
                        "See FIREBASE_SETUP.md to enable Firebase Phone Auth or a WhatsApp/SMS gateway."
                )
            } else {
                Result.success("OTP verification request logged. Follow your configured SMS/WhatsApp provider instructions.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun updatePrivateSettings(updates: Map<String, Any>): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val payload = updates.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users_private").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun acceptSocialExperiencePolicy(version: String, acceptedAtMillis: Long): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanVersion = version.trim().take(32)
        if (cleanVersion.isEmpty()) {
            return Result.failure(IllegalArgumentException("Policy version is required"))
        }
        return try {
            db.collection("users_private").document(uid).update(
                mapOf(
                    "socialTermsVersionAccepted" to cleanVersion,
                    "socialTermsAcceptedAtMillis" to acceptedAtMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logSecurityEvent(uid, "SOCIAL_POLICY_ACCEPTED", "Accepted Social Experience Policy v$cleanVersion")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun resolveUserRole(uid: String, forceTokenRefresh: Boolean = true): UserRole {
        val user = auth.currentUser ?: return UserRole.NORMAL_USER
        if (user.uid != uid) return UserRole.NORMAL_USER

        val claims: Map<String, Any?> = try {
            user.getIdToken(forceTokenRefresh).await()?.claims ?: emptyMap()
        } catch (_: Exception) {
            try {
                user.getIdToken(false).await()?.claims ?: emptyMap()
            } catch (_: Exception) {
                emptyMap()
            }
        }

        val adminDocRole: String? = try {
            val doc = db.collection("admins").document(uid).get().await()
            if (doc.exists()) doc.getString("role") else null
        } catch (_: Exception) {
            null
        }

        return resolveRoleFromTokenAndDoc(
            email = user.email,
            emailVerified = user.isEmailVerified,
            claims = claims,
            adminDocRole = adminDocRole
        )
    }

    suspend fun checkIsAdmin(uid: String): Boolean =
        resolveUserRole(uid, forceTokenRefresh = false).isAdminAccessAllowed

    suspend fun logSecurityEvent(uid: String, eventType: String, details: String) {
        try {
            db.collection("security_logs").document().set(
                mapOf(
                    "userId" to uid,
                    "eventType" to eventType.take(80),
                    "details" to details.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Security log should never crash caller
        }
    }

    suspend fun syncFcmToken() {
        val uid = auth.currentUser?.uid ?: return
        try {
            @Suppress("DEPRECATION")
            val token = FirebaseMessaging.getInstance().token.await()
            if (!token.isNullOrBlank()) {
                db.collection("users_private").document(uid)
                    .update(
                        mapOf(
                            "fcmToken" to token.take(512),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
        } catch (_: Exception) {
            // Best-effort FCM token sync
        }
    }

    suspend fun deleteMyAccountAndData(username: String): Result<String> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        return try {
            logSecurityEvent(uid, "ACCOUNT_DELETION_REQUESTED", "User initiated self-service account deletion")
            val norm = normalizeUsername(username)
            if (norm.isNotBlank()) {
                try {
                    val uSnap = db.collection("usernames").document(norm).get().await()
                    if (uSnap.exists() && uSnap.getString("uid") == uid) {
                        db.collection("usernames").document(norm).delete().await()
                    }
                } catch (_: Exception) {}
            }
            try {
                db.collection("users_private").document(uid).delete().await()
            } catch (_: Exception) {}
            try {
                db.collection("user_profiles").document(uid).delete().await()
            } catch (_: Exception) {}

            var authRevoked = false
            try {
                user.delete().await()
                authRevoked = true
            } catch (_: Exception) {
                // Recent login may be required for FirebaseAuth user deletion; profile/private data already purged
            }
            Result.success(
                if (authRevoked) {
                    "Your Smart Study profile, local study records, and authentication account have been deleted."
                } else {
                    "Your Smart Study profile, private settings, and local study data have been deleted and you have been signed out."
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun normalizeUsername(raw: String): String =
            raw.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")

        fun isValidUsernameFormat(username: String): Boolean =
            username.length in 3..24 && username.matches(Regex("^[a-z0-9_]+$"))

        fun resolveRoleFromTokenAndDoc(
            email: String?,
            emailVerified: Boolean,
            claims: Map<String, Any?>,
            adminDocRole: String?
        ): UserRole {
            if (!emailVerified) return UserRole.NORMAL_USER
            val normalizedEmail = email?.trim()?.lowercase().orEmpty()
            val claimRole = (claims["role"] as? String)?.trim()?.uppercase().orEmpty()
            val isSuperClaim = claims["super_admin"] == true || claimRole == "SUPER_ADMIN"
            val normalizedDocRole = adminDocRole?.trim()?.uppercase().orEmpty()

            return when {
                normalizedEmail == INITIAL_SUPER_ADMIN_EMAIL -> UserRole.SUPER_ADMIN
                isSuperClaim -> UserRole.SUPER_ADMIN
                claimRole == "ADMIN" -> UserRole.ADMIN
                normalizedDocRole == "SUPER_ADMIN" -> UserRole.SUPER_ADMIN
                normalizedDocRole == "ADMIN" -> UserRole.ADMIN
                else -> UserRole.NORMAL_USER
            }
        }
    }
}

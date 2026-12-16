package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AdminLog
import com.example.data.model.CameraFilterConfig
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.MemoryItem
import com.example.data.model.ReportRecord
import com.example.data.model.SecurityLog
import com.example.data.model.UserPrivate
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    )

    private suspend fun requireAdminIdentity(forceTokenRefresh: Boolean = false): Pair<String, String> {
        val user = auth.currentUser ?: throw SecurityException("Admin authentication required")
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
            val doc = db.collection("admins").document(user.uid).get().await()
            if (doc.exists()) doc.getString("role") else null
        } catch (_: Exception) {
            null
        }
        val resolvedRole = AuthAndProfileRepository.resolveRoleFromTokenAndDoc(
            email = user.email,
            emailVerified = user.isEmailVerified,
            claims = claims,
            adminDocRole = adminDocRole
        )
        if (!resolvedRole.isAdminAccessAllowed) {
            throw SecurityException("Unauthorized: Verified Admin or Super Admin role required")
        }
        return user.uid to (user.email ?: "admin@unknown")
    }

    fun observeAllUsersPrivate(): Flow<List<UserPrivate>> =
        db.collection("users_private")
            .snapshots()
            .map { snap -> snap.toObjects(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    fun observeAllConversations(): Flow<List<Conversation>> =
        db.collection("conversations")
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastMessageAtMillis }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    fun observeReports(): Flow<List<ReportRecord>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(ReportRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    fun observeAdminLogs(): Flow<List<AdminLog>> =
        db.collection("admin_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    fun observeAllSecurityLogs(): Flow<List<SecurityLog>> =
        db.collection("security_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(SecurityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    suspend fun inspectConversationMessagesWithAudit(conversationId: String): Result<List<ChatMessage>> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        return try {
            // Mandatory Disclosed Admin Chat Viewer audit log before returning messages
            logAdminAction(
                adminUid = adminUid,
                adminEmail = adminEmail,
                action = "DISCLOSED_CHAT_VIEWER_ACCESS",
                targetType = "conversation",
                targetId = conversationId,
                details = "Authorized Admin opened stored conversation messages after fresh authentication"
            )
            val snap = db.collection("conversations").document(conversationId)
                .collection("messages").get().await()
            val msgs = snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            Result.success(msgs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "admin_chat_viewer/$conversationId")
            Result.failure(e)
        }
    }

    suspend fun inspectMemoriesWithAudit(targetUid: String? = null): Result<List<MemoryItem>> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        val cleanTarget = targetUid?.trim()?.take(128).orEmpty()
        return try {
            logAdminAction(
                adminUid = adminUid,
                adminEmail = adminEmail,
                action = "DISCLOSED_MEMORIES_REVIEW",
                targetType = "memory",
                targetId = cleanTarget.ifBlank { "all_memories" },
                details = if (cleanTarget.isBlank()) {
                    "Authorized Admin opened Disclosed Memories Safety Review"
                } else {
                    "Authorized Admin reviewed stored Memories for user $cleanTarget"
                }
            )
            val snap = if (cleanTarget.isNotBlank()) {
                db.collection("memories").whereEqualTo("ownerId", cleanTarget).get().await()
            } else {
                db.collection("memories").get().await()
            }
            val list = snap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "admin_memories_review")
            Result.failure(e)
        }
    }

    suspend fun moderateMemoryStatus(
        memoryId: String,
        newStatus: String,
        note: String = ""
    ): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        if (newStatus !in listOf("active", "restricted", "removed")) {
            return Result.failure(IllegalArgumentException("Invalid moderation status"))
        }
        val cleanNote = note.trim().take(200)
        return try {
            db.collection("memories").document(memoryId).update(
                mapOf(
                    "moderationStatus" to newStatus,
                    "moderationNote" to cleanNote,
                    "flaggedForReview" to (newStatus != "active"),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(
                adminUid = adminUid,
                adminEmail = adminEmail,
                action = "ADMIN_MODERATE_MEMORY",
                targetType = "memory",
                targetId = memoryId,
                details = "Set status=$newStatus${if (cleanNote.isNotBlank()) " ($cleanNote)" else ""}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "memories/$memoryId")
            Result.failure(e)
        }
    }

    suspend fun setUserAccountStatus(targetUid: String, newStatus: String): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        if (newStatus !in listOf("active", "suspended", "blocked")) {
            return Result.failure(IllegalArgumentException("Invalid status"))
        }
        return try {
            db.collection("user_profiles").document(targetUid)
                .update(mapOf("accountStatus" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            logAdminAction(adminUid, adminEmail, "USER_STATUS_$newStatus", "user", targetUid, "Set accountStatus=$newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "user_profiles/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun initiateAdminPasswordReset(targetUid: String): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users_private").document(targetUid)
                .update(
                    mapOf(
                        "passwordResetRequested" to true,
                        "pinHash" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logAdminAction(adminUid, adminEmail, "ADMIN_ASSISTED_RESET", "user", targetUid, "Cleared local PIN and flagged credential reset")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(reportId: String, status: String, note: String): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to status,
                    "reviewedBy" to adminUid,
                    "resolutionNote" to note.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(adminUid, adminEmail, "REPORT_$status", "report", reportId, note)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    suspend fun publishAnnouncement(title: String, body: String): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        val cleanTitle = title.trim().take(120)
        val cleanBody = body.trim().take(1000)
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) {
            return Result.failure(IllegalArgumentException("Announcement title and message required"))
        }
        val annId = "ann_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        return try {
            db.collection("announcements").document(annId).set(
                mapOf(
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "createdBy" to adminUid,
                    "createdByEmail" to adminEmail.take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(adminUid, adminEmail, "PUBLISH_ANNOUNCEMENT", "announcement", annId, cleanTitle)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "announcements/$annId")
            Result.failure(e)
        }
    }

    suspend fun sendCustomNotificationWithAudit(
        targetUid: String?,
        title: String,
        body: String,
        allUserIds: List<String>
    ): Result<Int> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        val cleanTitle = title.trim().take(120)
        val cleanBody = body.trim().take(300)
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) {
            return Result.failure(IllegalArgumentException("Notification title and body required"))
        }
        val recipients = if (!targetUid.isNullOrBlank()) {
            listOf(targetUid.trim())
        } else {
            allUserIds.filter { it.isNotBlank() }.distinct()
        }
        if (recipients.isEmpty()) {
            return Result.failure(IllegalArgumentException("No matching recipients found"))
        }
        return try {
            recipients.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { recipient ->
                    val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(18)}"
                    batch.set(
                        db.collection("notifications").document(notifId),
                        mapOf(
                            "recipientId" to recipient,
                            "senderId" to adminUid,
                            "category" to "announcements",
                            "title" to cleanTitle,
                            "body" to cleanBody,
                            "targetId" to "admin_push",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            val scopeLabel = if (!targetUid.isNullOrBlank()) "user:$targetUid" else "broadcast:${recipients.size}"
            logAdminAction(
                adminUid = adminUid,
                adminEmail = adminEmail,
                action = "SEND_CUSTOM_NOTIFICATION",
                targetType = "notification",
                targetId = scopeLabel.take(128),
                details = "$cleanTitle -> ${recipients.size} recipient(s)"
            )
            Result.success(recipients.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun updateGroupByAdmin(
        conversationId: String,
        newTitle: String,
        participantUids: List<String>,
        adminUids: List<String>
    ): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        val cleanTitle = newTitle.trim().take(80)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Group title cannot be empty"))
        }
        val cleanParticipants = participantUids.filter { it.isNotBlank() }.distinct()
        if (cleanParticipants.isEmpty()) {
            return Result.failure(IllegalArgumentException("Group must retain at least 1 participant"))
        }
        val cleanAdmins = adminUids.filter { cleanParticipants.contains(it) }.distinct()
            .ifEmpty { listOf(cleanParticipants.first()) }
        return try {
            db.collection("conversations").document(conversationId).update(
                mapOf(
                    "title" to cleanTitle,
                    "participantUids" to cleanParticipants,
                    "adminUids" to cleanAdmins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(
                adminUid = adminUid,
                adminEmail = adminEmail,
                action = "ADMIN_UPDATE_GROUP",
                targetType = "group",
                targetId = conversationId,
                details = "title=$cleanTitle, members=${cleanParticipants.size}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
            Result.failure(e)
        }
    }

    suspend fun deleteGroupWithAudit(conversationId: String, groupTitle: String): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val msgSnap = db.collection("conversations").document(conversationId)
                .collection("messages").get().await()
            msgSnap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            db.collection("conversations").document(conversationId).delete().await()
            logAdminAction(
                adminUid = adminUid,
                adminEmail = adminEmail,
                action = "ADMIN_DELETE_GROUP",
                targetType = "group",
                targetId = conversationId,
                details = "Disbanded group: ${groupTitle.ifBlank { conversationId }}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "conversations/$conversationId")
            Result.failure(e)
        }
    }

    suspend fun updateAppConfig(
        appName: String,
        logoEmoji: String,
        logoData: String,
        maintenanceMode: Boolean,
        maintenanceMessage: String,
        stunUrl: String,
        turnUrl: String,
        latestVersionName: String = "1.0",
        apkDownloadUrl: String = "",
        apkSha256: String = "",
        inviteBaseUrl: String = "",
        requiredTermsVersion: String = "2026.12.1",
        screenshotNotificationsEnabled: Boolean = true
    ): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = appName.trim().take(30).ifBlank { "Smart Study" }
        val cleanTermsVersion = requiredTermsVersion.trim().take(32).ifBlank { "2026.12.1" }
        return try {
            val payload = mutableMapOf<String, Any>(
                "appName" to cleanName,
                "logoEmoji" to logoEmoji.take(16).ifBlank { "📘" },
                "logoData" to logoData.take(240000),
                "maintenanceMode" to maintenanceMode,
                "maintenanceMessage" to maintenanceMessage.trim().take(300),
                "stunUrl" to stunUrl.trim().take(200).ifBlank { "stun:stun.l.google.com:19302" },
                "turnUrl" to turnUrl.trim().take(200),
                "otpProviderConfigured" to false,
                "latestVersionName" to latestVersionName.trim().take(24).ifBlank { "1.0" },
                "apkDownloadUrl" to apkDownloadUrl.trim().take(300),
                "apkSha256" to apkSha256.trim().take(128),
                "inviteBaseUrl" to inviteBaseUrl.trim().take(300),
                "requiredTermsVersion" to cleanTermsVersion,
                "screenshotNotificationsEnabled" to screenshotNotificationsEnabled,
                "updatedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("main").set(payload, SetOptions.merge()).await()
            logAdminAction(
                adminUid,
                adminEmail,
                "UPDATE_APP_CONFIG",
                "app_config",
                "main",
                "Updated appName=$cleanName, maintenance=$maintenanceMode, terms=$cleanTermsVersion, screenshotAlerts=$screenshotNotificationsEnabled"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/main")
            Result.failure(e)
        }
    }

    suspend fun upsertCameraFilter(config: CameraFilterConfig): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        val cleanId = config.id.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
            .ifBlank { "flt_${UUID.randomUUID().toString().replace("-", "").take(14)}" }
        val cleanName = config.name.trim().take(40)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Filter name is required"))
        }
        val cleanCategory = when (config.category.trim().lowercase()) {
            "face_ar", "date_time", "greeting", "frame", "professional" -> config.category.trim().lowercase()
            else -> "professional"
        }
        val payload = mapOf(
            "key" to config.key.trim().take(60).ifBlank { "NATURAL" },
            "name" to cleanName,
            "category" to cleanCategory,
            "iconEmoji" to config.iconEmoji.trim().take(12).ifBlank { "✨" },
            "enabled" to config.enabled,
            "featured" to config.featured,
            "requiresFaceTracking" to config.requiresFaceTracking,
            "supportsIntensity" to config.supportsIntensity,
            "version" to config.version.coerceAtLeast(1L),
            "minApiLevel" to config.minApiLevel.coerceIn(24L, 40L),
            "compatibilityNote" to config.compatibilityNote.trim().take(180),
            "updatedBy" to adminUid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection("camera_filters").document(cleanId).set(payload, SetOptions.merge()).await()
            logAdminAction(
                adminUid = adminUid,
                adminEmail = adminEmail,
                action = "UPSERT_CAMERA_FILTER",
                targetType = "camera_filter",
                targetId = cleanId,
                details = "Saved filter '$cleanName' (cat=$cleanCategory, enabled=${config.enabled}, v${config.version.coerceAtLeast(1L)})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "camera_filters/$cleanId")
            Result.failure(e)
        }
    }

    suspend fun deleteCameraFilter(filterId: String, filterName: String): Result<Unit> {
        val (adminUid, adminEmail) = try { requireAdminIdentity() } catch (e: Exception) { return Result.failure(e) }
        val cleanId = filterId.trim()
        if (cleanId.isEmpty()) return Result.failure(IllegalArgumentException("Invalid filter ID"))
        return try {
            db.collection("camera_filters").document(cleanId).delete().await()
            logAdminAction(
                adminUid = adminUid,
                adminEmail = adminEmail,
                action = "DELETE_CAMERA_FILTER",
                targetType = "camera_filter",
                targetId = cleanId,
                details = "Removed filter override/custom entry: ${filterName.ifBlank { cleanId }}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "camera_filters/$cleanId")
            Result.failure(e)
        }
    }

    private suspend fun logAdminAction(
        adminUid: String,
        adminEmail: String,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        db.collection("admin_logs").document(logId).set(
            mapOf(
                "adminUid" to adminUid,
                "adminEmail" to adminEmail.take(120),
                "action" to action.take(80),
                "targetType" to targetType.take(40),
                "targetId" to targetId.take(128),
                "details" to details.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}

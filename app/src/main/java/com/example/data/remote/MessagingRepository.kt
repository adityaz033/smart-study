package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.UserBlock
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MessagingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    )

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Authentication required")

    fun observeConversations(uid: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastMessageAtMillis }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val ex = fsErr ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, "conversations")
                }
                throw error
            }

    fun observeConversation(conversationId: String): Flow<Conversation?> =
        db.collection("conversations").document(conversationId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    fun observeMessages(conversationId: String, uid: String, limitCount: Long = 60L): Flow<List<ChatMessage>> =
        db.collection("conversations").document(conversationId)
            .collection("messages")
            .whereArrayContains("participantUids", uid)
            .limit(limitCount)
            .snapshots()
            .map { snap ->
                val now = System.currentTimeMillis()
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.expiresAtMillis == 0L || it.expiresAtMillis > now }
                    .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val ex = fsErr ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, "conversations/$conversationId/messages")
                }
                throw error
            }

    fun observeBlockedUsers(uid: String): Flow<List<UserBlock>> =
        db.collection("user_blocks")
            .whereEqualTo("blockerId", uid)
            .snapshots()
            .map { snap -> snap.toObjects(UserBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    suspend fun getOrCreateDirectConversation(otherUid: String, otherName: String): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (uid == otherUid) return Result.failure(IllegalArgumentException("Cannot chat with yourself"))
        val sorted = listOf(uid, otherUid).sorted()
        val convId = "dm_${sorted[0]}_${sorted[1]}".take(120)
        return try {
            val ref = db.collection("conversations").document(convId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "type" to "direct",
                        "title" to otherName.take(80),
                        "participantUids" to sorted,
                        "adminUids" to sorted,
                        "disappearingSeconds" to 0L,
                        "lastMessageText" to "",
                        "lastMessageSenderId" to "",
                        "lastMessageAtMillis" to System.currentTimeMillis(),
                        "typingUids" to emptyList<String>(),
                        "wallpaperTheme" to "warm_cream",
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun createGroupConversation(title: String, memberUids: List<String>, photoData: String = ""): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Group name required"))
        val participants = (memberUids + uid).distinct().take(50)
        val convId = "grp_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        return try {
            val payload = mutableMapOf<String, Any>(
                "type" to "group",
                "title" to cleanTitle,
                "participantUids" to participants,
                "adminUids" to listOf(uid),
                "disappearingSeconds" to 0L,
                "lastMessageText" to "Group created",
                "lastMessageSenderId" to uid,
                "lastMessageAtMillis" to System.currentTimeMillis(),
                "typingUids" to emptyList<String>(),
                "wallpaperTheme" to "warm_cream",
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoData.isNotBlank()) payload["photoData"] = photoData.take(240000)
            db.collection("conversations").document(convId).set(payload).await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        type: String,
        text: String,
        mediaData: String = "",
        mediaMimeType: String = "",
        mediaName: String = "",
        mediaSizeBytes: Long = 0L,
        replyToId: String = "",
        replyToPreview: String = "",
        forwardedFrom: String = ""
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val msgId = "m_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val now = System.currentTimeMillis()
        val expiresAt = if (conversation.disappearingSeconds > 0L) {
            now + conversation.disappearingSeconds * 1000L
        } else 0L

        val previewText = when (type) {
            "image" -> "📷 Photo"
            "audio" -> "🎙 Voice message"
            "document" -> "📄 ${mediaName.ifBlank { "Document" }}"
            "screenshot_notice" -> "📸 ${text.trim().take(120)}"
            else -> text.trim().take(280)
        }

        return try {
            val msgPayload = mutableMapOf<String, Any>(
                "conversationId" to conversation.id,
                "participantUids" to conversation.participantUids,
                "senderId" to uid,
                "senderName" to senderName.take(60).ifBlank { "Member" },
                "type" to type,
                "text" to text.trim().take(4000),
                "edited" to false,
                "deleted" to false,
                "reactions" to emptyMap<String, String>(),
                "deliveredTo" to listOf(uid),
                "seenBy" to listOf(uid),
                "expiresAtMillis" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (mediaData.isNotBlank()) msgPayload["mediaData"] = mediaData.take(440000)
            if (mediaMimeType.isNotBlank()) msgPayload["mediaMimeType"] = mediaMimeType.take(100)
            if (mediaName.isNotBlank()) msgPayload["mediaName"] = mediaName.take(120)
            if (mediaSizeBytes > 0L) msgPayload["mediaSizeBytes"] = mediaSizeBytes
            if (replyToId.isNotBlank()) msgPayload["replyToId"] = replyToId
            if (replyToPreview.isNotBlank()) msgPayload["replyToPreview"] = replyToPreview.take(200)
            if (forwardedFrom.isNotBlank()) msgPayload["forwardedFrom"] = forwardedFrom.take(60)

            val batch = db.batch()
            val msgRef = db.collection("conversations").document(conversation.id).collection("messages").document(msgId)
            val convRef = db.collection("conversations").document(conversation.id)
            batch.set(msgRef, msgPayload)
            batch.update(
                convRef,
                mapOf(
                    "lastMessageText" to previewText,
                    "lastMessageSenderId" to uid,
                    "lastMessageAtMillis" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/${conversation.id}/messages/$msgId")
            Result.failure(e)
        }
    }

    suspend fun editMessage(conversationId: String, messageId: String, newText: String): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to newText.trim().take(4000),
                        "edited" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun deleteMessageForEveryone(conversationId: String, messageId: String): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to "This message was deleted",
                        "deleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(conversationId: String, message: ChatMessage, emoji: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val updated = message.reactions.toMutableMap()
        if (updated[uid] == emoji) updated.remove(uid) else updated[uid] = emoji
        return try {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "reactions" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun markMessagesDeliveredAndSeen(conversationId: String, messages: List<ChatMessage>, uid: String) {
        val unseen = messages.filter { it.senderId != uid && !it.seenBy.contains(uid) }.takeLast(15)
        for (msg in unseen) {
            try {
                db.collection("conversations").document(conversationId)
                    .collection("messages").document(msg.id)
                    .update(
                        mapOf(
                            "deliveredTo" to (msg.deliveredTo + uid).distinct().take(50),
                            "seenBy" to (msg.seenBy + uid).distinct().take(50),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            } catch (_: Exception) {
                // Best effort
            }
        }
    }

    suspend fun setTypingIndicator(conversation: Conversation, isTyping: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        val next = if (isTyping) (conversation.typingUids + uid).distinct() else conversation.typingUids.filter { it != uid }
        if (next == conversation.typingUids) return
        try {
            db.collection("conversations").document(conversation.id)
                .update(mapOf("typingUids" to next.take(20), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        } catch (_: Exception) {}
    }

    suspend fun updateConversationSettings(
        conversationId: String,
        disappearingSeconds: Long? = null,
        pinnedMessageId: String? = null,
        wallpaperTheme: String? = null,
        title: String? = null,
        participantUids: List<String>? = null,
        adminUids: List<String>? = null
    ): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (disappearingSeconds != null) updates["disappearingSeconds"] = disappearingSeconds
        if (pinnedMessageId != null) updates["pinnedMessageId"] = pinnedMessageId
        if (wallpaperTheme != null) updates["wallpaperTheme"] = wallpaperTheme
        if (title != null) updates["title"] = title.trim().take(80)
        if (participantUids != null) updates["participantUids"] = participantUids.distinct().take(50)
        if (adminUids != null) updates["adminUids"] = adminUids.distinct().take(10)
        return try {
            db.collection("conversations").document(conversationId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
            Result.failure(e)
        }
    }

    suspend fun blockUser(targetUid: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val blockId = "${uid}_${targetUid}".take(120)
        return try {
            db.collection("user_blocks").document(blockId).set(
                mapOf(
                    "blockerId" to uid,
                    "blockedId" to targetUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "user_blocks/$blockId")
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockId: String): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("user_blocks").document(blockId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "user_blocks/$blockId")
            Result.failure(e)
        }
    }

    suspend fun submitReport(targetType: String, targetId: String, reason: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanReason = reason.trim().take(500)
        if (cleanReason.length < 3) return Result.failure(IllegalArgumentException("Provide a brief reason (3+ chars)"))
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        return try {
            db.collection("reports").document(reportId).set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "reason" to cleanReason,
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports/$reportId")
            Result.failure(e)
        }
    }
}

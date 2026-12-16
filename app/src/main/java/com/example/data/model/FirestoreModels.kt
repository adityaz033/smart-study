package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarData: String = "",
    val online: Boolean = false,
    val lastSeenMillis: Long = 0L,
    val accountStatus: String = "active",
    val sparkScore: Long = 0L,
    val streakCount: Long = 0L,
    val lastActiveDayKey: String = "",
    val socialBadges: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "username" to username,
        "displayName" to displayName,
        "bio" to bio,
        "avatarData" to avatarData,
        "online" to online,
        "lastSeenMillis" to lastSeenMillis,
        "accountStatus" to accountStatus,
        "sparkScore" to sparkScore,
        "streakCount" to streakCount,
        "lastActiveDayKey" to lastActiveDayKey,
        "socialBadges" to socialBadges,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    val mobileNumber: String = "",
    val mobileStatus: String = "not_verified",
    val privacyConsentAccepted: Boolean = false,
    val privacyConsentAtMillis: Long = 0L,
    val pinHash: String = "",
    val biometricEnabled: Boolean = false,
    val screenPrivacyEnabled: Boolean = false,
    val notifyMessages: Boolean = true,
    val notifyGroups: Boolean = true,
    val notifyFriends: Boolean = true,
    val notifyStories: Boolean = true,
    val notifyLikes: Boolean = true,
    val notifyComments: Boolean = true,
    val notifyCalls: Boolean = true,
    val notifyAnnouncements: Boolean = true,
    val notifySound: Boolean = true,
    val notifyHidePreview: Boolean = false,
    val passwordResetRequested: Boolean = false,
    val otpRequestCount: Long = 0L,
    val lastOtpRequestMillis: Long = 0L,
    val fcmToken: String = "",
    val socialTermsVersionAccepted: String = "",
    val socialTermsAcceptedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val appName: String = "Smart Study",
    val logoEmoji: String = "📘",
    val logoData: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val stunUrl: String = "stun:stun.l.google.com:19302",
    val turnUrl: String = "",
    val otpProviderConfigured: Boolean = false,
    val latestVersionName: String = "1.0",
    val apkDownloadUrl: String = "",
    val apkSha256: String = "",
    val inviteBaseUrl: String = "",
    val requiredTermsVersion: String = "2026.12.1",
    val screenshotNotificationsEnabled: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyNoteRemote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val folder: String = "General",
    val category: String = "Study",
    val pinned: Boolean = false,
    val bookmarked: Boolean = false,
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyTaskRemote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val priority: String = "medium",
    val dueDate: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TimetableSlotRemote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayOfWeek: Long = 1L,
    val subject: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val room: String = "",
    val reminderEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FlashcardRemote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val front: String = "",
    val back: String = "",
    val category: String = "General",
    val mastery: String = "new",
    val reviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val type: String = "direct",
    val title: String = "",
    val photoData: String = "",
    val participantUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val disappearingSeconds: Long = 0L,
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageAtMillis: Long = 0L,
    val pinnedMessageId: String = "",
    val typingUids: List<String> = emptyList(),
    val wallpaperTheme: String = "warm_cream",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val participantUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val type: String = "text",
    val text: String = "",
    val mediaData: String = "",
    val mediaMimeType: String = "",
    val mediaName: String = "",
    val mediaSizeBytes: Long = 0L,
    val replyToId: String = "",
    val replyToPreview: String = "",
    val forwardedFrom: String = "",
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val reactions: Map<String, String> = emptyMap(),
    val deliveredTo: List<String> = emptyList(),
    val seenBy: List<String> = emptyList(),
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocialPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatar: String = "",
    val caption: String = "",
    val mediaType: String = "text",
    val mediaData: String = "",
    val visibility: String = "friends",
    val visibleToUids: List<String> = emptyList(),
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val mediaType: String = "text",
    val mediaData: String = "",
    val caption: String = "",
    val visibility: String = "friends",
    val visibleToUids: List<String> = emptyList(),
    val viewerUids: List<String> = emptyList(),
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CollectionBoard(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val description: String = "",
    val visibility: String = "private",
    val postIds: List<String> = emptyList(),
    val coverData: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val fromName: String = "",
    val fromUsername: String = "",
    val toName: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val userIds: List<String> = emptyList(),
    val closeFriendUids: List<String> = emptyList(),
    val streakCount: Long = 0L,
    val lastInteractionDayKey: String = "",
    val lastInteractedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBlock(
    @DocumentId val id: String = "",
    val blockerId: String = "",
    val blockedId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val category: String = "announcements",
    val title: String = "",
    val body: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportRecord(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "user",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "open",
    val reviewedBy: String = "",
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SecurityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventType: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "ringing",
    val offerSdp: String = "",
    val answerSdp: String = "",
    val durationSeconds: Long = 0L,
    val startedAtMillis: Long = 0L,
    val endedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IceCandidateRecord(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val participantUids: List<String> = emptyList(),
    val sdpMid: String = "",
    val sdpMLineIndex: Long = 0L,
    val candidate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowRelation(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedPostRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val createdBy: String = "",
    val createdByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerUsername: String = "",
    val ownerDisplayName: String = "",
    val title: String = "",
    val caption: String = "",
    val mediaType: String = "image",
    val mediaData: String = "",
    val collectionName: String = "Personal",
    val moderationStatus: String = "active",
    val moderationNote: String = "",
    val flaggedForReview: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CameraFilterConfig(
    @DocumentId val id: String = "",
    val key: String = "",
    val name: String = "",
    val category: String = "professional",
    val iconEmoji: String = "✨",
    val enabled: Boolean = true,
    val featured: Boolean = false,
    val requiresFaceTracking: Boolean = false,
    val supportsIntensity: Boolean = true,
    val version: Long = 1L,
    val minApiLevel: Long = 24L,
    val compatibilityNote: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

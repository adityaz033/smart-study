package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.CameraFilterConfig
import com.example.data.model.CollectionBoard
import com.example.data.model.FollowRelation
import com.example.data.model.FriendRequest
import com.example.data.model.Friendship
import com.example.data.model.MemoryItem
import com.example.data.model.PostComment
import com.example.data.model.SavedPostRecord
import com.example.data.model.SocialPost
import com.example.data.model.Story
import com.example.data.model.UserProfile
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    )

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Authentication required")

    fun observeFeedPosts(uid: String): Flow<List<SocialPost>> =
        db.collection("posts")
            .whereArrayContains("visibleToUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(SocialPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val ex = fsErr ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, "posts_feed")
                }
                throw error
            }

    fun observeExplorePublicPosts(uid: String): Flow<List<SocialPost>> =
        db.collection("posts")
            .whereEqualTo("visibility", "public")
            .snapshots()
            .map { snap ->
                snap.toObjects(SocialPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val ex = fsErr ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, "posts_explore")
                }
                throw error
            }

    fun observeStories(uid: String): Flow<List<Story>> =
        db.collection("stories")
            .whereArrayContains("visibleToUids", uid)
            .snapshots()
            .map { snap ->
                val now = System.currentTimeMillis()
                snap.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.expiresAtMillis > now }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val ex = fsErr ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, "stories")
                }
                throw error
            }

    fun observeMyCollections(uid: String): Flow<List<CollectionBoard>> =
        db.collection("collections")
            .whereEqualTo("ownerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CollectionBoard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    fun observeExplorePublicCollections(uid: String): Flow<List<CollectionBoard>> =
        db.collection("collections")
            .whereEqualTo("visibility", "public")
            .snapshots()
            .map { snap ->
                snap.toObjects(CollectionBoard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    fun observeFriendRequests(uid: String): Flow<List<FriendRequest>> =
        db.collection("friend_requests")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    fun observeFriendships(uid: String): Flow<List<Friendship>> =
        db.collection("friendships")
            .whereArrayContains("userIds", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Friendship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    fun observePostComments(postId: String): Flow<List<PostComment>> =
        db.collection("posts").document(postId).collection("comments")
            .snapshots()
            .map { snap ->
                snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereEqualTo("recipientId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("notifications").document(notificationId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(unreadIds: List<String>): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (unreadIds.isEmpty()) return Result.success(Unit)
        return try {
            val batch = db.batch()
            unreadIds.take(50).forEach { id ->
                batch.update(db.collection("notifications").document(id), "read", true)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "notifications/batch_read")
            Result.failure(e)
        }
    }

    suspend fun createPost(
        author: UserProfile,
        caption: String,
        mediaType: String,
        mediaData: String,
        visibility: String,
        friendUids: List<String>,
        closeFriendUids: List<String>
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val visibleList = when (visibility) {
            "close_friends" -> (closeFriendUids + uid).distinct().take(50)
            "friends" -> (friendUids + uid).distinct().take(50)
            else -> (friendUids + uid).distinct().take(50)
        }
        val postId = "post_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        return try {
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to author.displayName.take(60),
                "authorUsername" to author.username.take(24),
                "caption" to caption.trim().take(2000),
                "mediaType" to mediaType,
                "visibility" to visibility,
                "visibleToUids" to visibleList,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (author.avatarData.isNotBlank()) payload["authorAvatar"] = author.avatarData.take(240000)
            if (mediaData.isNotBlank()) payload["mediaData"] = mediaData.take(440000)

            db.collection("posts").document(postId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts/$postId")
            Result.failure(e)
        }
    }

    suspend fun togglePostLike(post: SocialPost): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val likeRef = db.collection("posts").document(post.id).collection("likes").document(uid)
            val postRef = db.collection("posts").document(post.id)
            val snap = likeRef.get().await()
            val batch = db.batch()
            if (snap.exists()) {
                batch.delete(likeRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to (post.likesCount - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(likeRef, mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to (post.likesCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "posts/${post.id}/likes/$uid")
            Result.failure(e)
        }
    }

    suspend fun addComment(post: SocialPost, author: UserProfile, text: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val clean = text.trim().take(1000)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty"))
        val commentId = "c_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        return try {
            val commentRef = db.collection("posts").document(post.id).collection("comments").document(commentId)
            val postRef = db.collection("posts").document(post.id)
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to post.id,
                    "authorId" to uid,
                    "authorName" to author.displayName.take(60),
                    "authorUsername" to author.username.take(24),
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to (post.commentsCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts/${post.id}/comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun createStory(
        author: UserProfile,
        caption: String,
        mediaType: String,
        mediaData: String,
        visibility: String,
        audienceUids: List<String>
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val storyId = "st_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val expiresAt = System.currentTimeMillis() + 86_400_000L // 24 hours
        val visibleList = (audienceUids + uid).distinct().take(50)
        return try {
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to author.displayName.take(60),
                "authorUsername" to author.username.take(24),
                "mediaType" to mediaType,
                "caption" to caption.trim().take(500),
                "visibility" to visibility,
                "visibleToUids" to visibleList,
                "viewerUids" to listOf(uid),
                "expiresAtMillis" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (mediaData.isNotBlank()) payload["mediaData"] = mediaData.take(440000)
            db.collection("stories").document(storyId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "stories/$storyId")
            Result.failure(e)
        }
    }

    suspend fun markStoryViewed(story: Story) {
        val uid = auth.currentUser?.uid ?: return
        if (story.viewerUids.contains(uid)) return
        try {
            db.collection("stories").document(story.id)
                .update("viewerUids", (story.viewerUids + uid).distinct().take(50))
                .await()
        } catch (_: Exception) {}
    }

    suspend fun deleteStory(storyId: String): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("stories").document(storyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "stories/$storyId")
            Result.failure(e)
        }
    }

    suspend fun createCollection(owner: UserProfile, title: String, description: String, visibility: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Collection title required"))
        val colId = "col_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        return try {
            db.collection("collections").document(colId).set(
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to owner.displayName.take(60),
                    "title" to cleanTitle,
                    "description" to description.trim().take(300),
                    "visibility" to visibility,
                    "postIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "collections/$colId")
            Result.failure(e)
        }
    }

    suspend fun togglePostInCollection(board: CollectionBoard, postId: String): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val updated = if (board.postIds.contains(postId)) {
            board.postIds.filter { it != postId }
        } else {
            (board.postIds + postId).take(100)
        }
        return try {
            db.collection("collections").document(board.id)
                .update(mapOf("postIds" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "collections/${board.id}")
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequest(me: UserProfile, target: UserProfile): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val sorted = listOf(uid, target.userId).sorted()
        val reqId = "fr_${sorted[0]}_${sorted[1]}".take(120)
        return try {
            db.collection("friend_requests").document(reqId).set(
                mapOf(
                    "fromUid" to uid,
                    "toUid" to target.userId,
                    "fromName" to me.displayName.take(60),
                    "fromUsername" to me.username.take(24),
                    "toName" to target.displayName.take(60),
                    "participantUids" to sorted,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friend_requests/$reqId")
            Result.failure(e)
        }
    }

    suspend fun respondFriendRequest(request: FriendRequest, accept: Boolean): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val status = if (accept) "accepted" else "rejected"
        val sorted = listOf(request.fromUid, request.toUid).sorted()
        val friendshipId = "fs_${sorted[0]}_${sorted[1]}".take(120)
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("friend_requests").document(request.id),
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            )
            if (accept) {
                batch.set(
                    db.collection("friendships").document(friendshipId),
                    mapOf(
                        "userIds" to sorted,
                        "closeFriendUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friend_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleCloseFriend(friendship: Friendship, uid: String): Result<Unit> {
        val next = if (friendship.closeFriendUids.contains(uid)) {
            friendship.closeFriendUids.filter { it != uid }
        } else {
            (friendship.closeFriendUids + uid).distinct().take(2)
        }
        return try {
            db.collection("friendships").document(friendship.id)
                .update(mapOf("closeFriendUids" to next, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friendships/${friendship.id}")
            Result.failure(e)
        }
    }

    fun observeMyFollows(uid: String): Flow<List<FollowRelation>> =
        db.collection("follows")
            .whereEqualTo("followerId", uid)
            .snapshots()
            .map { snap -> snap.toObjects(FollowRelation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    suspend fun toggleFollow(targetUid: String): Result<Boolean> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (uid == targetUid) return Result.failure(IllegalArgumentException("Cannot follow yourself"))
        val docId = "${uid}_${targetUid}".take(120)
        return try {
            val ref = db.collection("follows").document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.delete().await()
                Result.success(false)
            } else {
                ref.set(
                    mapOf(
                        "followerId" to uid,
                        "targetId" to targetUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "follows/$docId")
            Result.failure(e)
        }
    }

    fun observeSavedPosts(uid: String): Flow<List<SavedPostRecord>> =
        db.collection("users").document(uid).collection("saved_posts")
            .snapshots()
            .map { snap -> snap.toObjects(SavedPostRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    suspend fun toggleSavedPost(postId: String): Result<Boolean> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val ref = db.collection("users").document(uid).collection("saved_posts").document(postId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.delete().await()
                Result.success(false)
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/saved_posts/$postId")
            Result.failure(e)
        }
    }

    fun observeAnnouncements(): Flow<List<Announcement>> =
        db.collection("announcements")
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun observeCameraFilters(): Flow<List<CameraFilterConfig>> =
        db.collection("camera_filters")
            .snapshots()
            .map { snap ->
                snap.toObjects(CameraFilterConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name.lowercase() }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun observeMyMemories(uid: String): Flow<List<MemoryItem>> =
        db.collection("memories")
            .whereEqualTo("ownerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val ex = fsErr ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, "memories")
                }
                throw error
            }

    suspend fun saveMemory(
        owner: UserProfile,
        title: String,
        caption: String,
        mediaType: String,
        mediaData: String,
        collectionName: String
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanTitle = title.trim().take(80).ifBlank { "Memory Snapshot" }
        val cleanCollection = collectionName.trim().take(40).ifBlank { "Personal" }
        val cleanType = when (mediaType) {
            "note" -> "note"
            "video" -> "video"
            else -> "image"
        }
        if ((cleanType == "image" || cleanType == "video") && mediaData.isBlank()) {
            return Result.failure(IllegalArgumentException("Select or capture media for your Memory"))
        }
        val memId = "mem_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        return try {
            val payload = mutableMapOf<String, Any>(
                "ownerId" to uid,
                "ownerUsername" to owner.username.take(24).ifBlank { "member" },
                "ownerDisplayName" to owner.displayName.take(60).ifBlank { "Member" },
                "title" to cleanTitle,
                "caption" to caption.trim().take(500),
                "mediaType" to cleanType,
                "collectionName" to cleanCollection,
                "moderationStatus" to "active",
                "moderationNote" to "",
                "flaggedForReview" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (mediaData.isNotBlank()) {
                payload["mediaData"] = mediaData.take(440000)
            }
            db.collection("memories").document(memId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "memories/$memId")
            Result.failure(e)
        }
    }

    suspend fun updateMemoryCollection(memoryId: String, collectionName: String): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val cleanCollection = collectionName.trim().take(40).ifBlank { "Personal" }
        return try {
            db.collection("memories").document(memoryId)
                .update(
                    mapOf(
                        "collectionName" to cleanCollection,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "memories/$memoryId")
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("memories").document(memoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "memories/$memoryId")
            Result.failure(e)
        }
    }

    suspend fun recordUserSocialSparkAndStreak(profile: UserProfile, points: Long): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (uid != profile.userId) return Result.failure(IllegalArgumentException("Owner mismatch"))
        val next = computeNextUserSparkAndStreak(profile, points)
        return try {
            db.collection("user_profiles").document(uid)
                .update(
                    mapOf(
                        "sparkScore" to next.sparkScore,
                        "streakCount" to next.streakCount,
                        "lastActiveDayKey" to next.lastActiveDayKey,
                        "socialBadges" to next.socialBadges,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Best-effort engagement metric
            Result.failure(e)
        }
    }

    suspend fun recordFriendshipInteraction(friendship: Friendship): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (!friendship.userIds.contains(uid) || friendship.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid friendship"))
        }
        val next = computeNextFriendshipStreak(friendship, uid)
        return try {
            db.collection("friendships").document(friendship.id)
                .update(
                    mapOf(
                        "streakCount" to next.streakCount,
                        "lastInteractionDayKey" to next.lastInteractionDayKey,
                        "lastInteractedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    data class SparkStreakUpdate(
        val sparkScore: Long,
        val streakCount: Long,
        val lastActiveDayKey: String,
        val socialBadges: List<String>
    )

    data class FriendStreakUpdate(
        val streakCount: Long,
        val lastInteractionDayKey: String
    )

    companion object {
        fun dayKeyForOffsetDays(offsetDays: Int = 0, nowMillis: Long = System.currentTimeMillis()): String {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, offsetDays)
            }
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            return fmt.format(cal.time)
        }

        fun computeNextUserSparkAndStreak(
            profile: UserProfile,
            points: Long,
            nowMillis: Long = System.currentTimeMillis()
        ): SparkStreakUpdate {
            val today = dayKeyForOffsetDays(0, nowMillis)
            val yesterday = dayKeyForOffsetDays(-1, nowMillis)
            val nextScore = (profile.sparkScore + points.coerceAtLeast(0L)).coerceAtLeast(0L)
            val nextStreak = when (profile.lastActiveDayKey) {
                today -> maxOf(1L, profile.streakCount)
                yesterday -> profile.streakCount + 1L
                else -> 1L
            }
            val badges = buildList {
                addAll(profile.socialBadges)
                if (nextScore >= 10L) add("First Spark")
                if (nextScore >= 50L) add("Studio Creator")
                if (nextScore >= 150L) add("Community Star")
                if (nextStreak >= 3L) add("3-Day Streak")
                if (nextStreak >= 7L) add("7-Day Streak")
            }.distinct().take(20)
            return SparkStreakUpdate(nextScore, nextStreak, today, badges)
        }

        fun computeNextFriendshipStreak(
            friendship: Friendship,
            actorUid: String,
            nowMillis: Long = System.currentTimeMillis()
        ): FriendStreakUpdate {
            val today = dayKeyForOffsetDays(0, nowMillis)
            val yesterday = dayKeyForOffsetDays(-1, nowMillis)
            val nextStreak = when (friendship.lastInteractionDayKey) {
                today -> {
                    if (friendship.lastInteractedBy.isNotBlank() && friendship.lastInteractedBy != actorUid) {
                        maxOf(1L, friendship.streakCount)
                    } else {
                        maxOf(1L, friendship.streakCount)
                    }
                }
                yesterday -> friendship.streakCount + 1L
                else -> 1L
            }
            return FriendStreakUpdate(nextStreak, today)
        }
    }
}

package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.CryptoKeyManager
import com.example.data.model.AdminLog
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.CallSession
import com.example.data.model.CameraFilterConfig
import com.example.data.model.ChatMessage
import com.example.data.model.CollectionBoard
import com.example.data.model.Conversation
import com.example.data.model.FollowRelation
import com.example.data.model.FriendRequest
import com.example.data.model.Friendship
import com.example.data.model.MemoryItem
import com.example.data.model.PostComment
import com.example.data.model.ReportRecord
import com.example.data.model.SavedPostRecord
import com.example.data.model.SocialPost
import com.example.data.model.Story
import com.example.data.model.UserBlock
import com.example.data.model.UserPrivate
import com.example.data.model.UserProfile
import com.example.data.remote.AdminRepository
import com.example.data.remote.CallRepository
import com.example.data.remote.CompressedMediaResult
import com.example.data.remote.MediaCompressionHelper
import com.example.data.remote.MessagingRepository
import com.example.data.remote.SocialRepository
import com.example.data.remote.unwrapFirestoreError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject

class CommunityViewModel(
    private val messagingRepo: MessagingRepository,
    private val socialRepo: SocialRepository,
    private val callRepo: CallRepository,
    private val adminRepo: AdminRepository,
    private val appPrefs: AppPreferences,
    val currentUserId: String
) : ViewModel() {

    val conversations: StateFlow<List<Conversation>> = messagingRepo.observeConversations(currentUserId)
        .catch { err ->
            val fs = unwrapFirestoreError(err)
            if (fs == null && err is CancellationException) throw err
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val blockedUsers: StateFlow<List<UserBlock>> = messagingRepo.observeBlockedUsers(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val feedPosts: StateFlow<List<SocialPost>> = socialRepo.observeFeedPosts(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val explorePosts: StateFlow<List<SocialPost>> = socialRepo.observeExplorePublicPosts(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val stories: StateFlow<List<Story>> = socialRepo.observeStories(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myCollections: StateFlow<List<CollectionBoard>> = socialRepo.observeMyCollections(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val exploreCollections: StateFlow<List<CollectionBoard>> = socialRepo.observeExplorePublicCollections(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val friendRequests: StateFlow<List<FriendRequest>> = socialRepo.observeFriendRequests(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val friendships: StateFlow<List<Friendship>> = socialRepo.observeFriendships(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val follows: StateFlow<List<FollowRelation>> = socialRepo.observeMyFollows(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedPosts: StateFlow<List<SavedPostRecord>> = socialRepo.observeSavedPosts(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val announcements: StateFlow<List<Announcement>> = socialRepo.observeAnnouncements()
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<AppNotification>> = socialRepo.observeNotifications(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val callHistory: StateFlow<List<CallSession>> = callRepo.observeMyCalls(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myMemories: StateFlow<List<MemoryItem>> = socialRepo.observeMyMemories(currentUserId)
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cameraFilters: StateFlow<List<CameraFilterConfig>> = socialRepo.observeCameraFilters()
        .catch { err -> if (err is CancellationException && unwrapFirestoreError(err) == null) throw err; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chatLocksMap: StateFlow<Map<String, String>> = appPrefs.secretChatPrefsFlow(currentUserId)
        .map { prefs ->
            val map = mutableMapOf<String, String>()
            try {
                val obj = JSONObject(prefs.chatLockPinsJson)
                obj.keys().forEach { k -> map[k] = obj.optString(k) }
            } catch (_: Exception) {}
            map.toMap()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val _uploadProgress = MutableStateFlow<Float?>(null)
    val uploadProgress: StateFlow<Float?> = _uploadProgress.asStateFlow()

    fun clearFeedback() { _feedback.value = null }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch { socialRepo.markNotificationRead(notificationId) }
    }

    fun markAllNotificationsRead() {
        val unread = notifications.value.filter { !it.read }.map { it.id }
        if (unread.isEmpty()) return
        viewModelScope.launch { socialRepo.markAllNotificationsRead(unread) }
    }

    fun observeMessages(conversationId: String, limitCount: Long = 60L): Flow<List<ChatMessage>> =
        messagingRepo.observeMessages(conversationId, currentUserId, limitCount)

    fun observeConversation(conversationId: String): Flow<Conversation?> =
        messagingRepo.observeConversation(conversationId)

    fun observeComments(postId: String): Flow<List<PostComment>> =
        socialRepo.observePostComments(postId)

    // --- MESSAGING ---
    fun openDirectChat(otherUid: String, otherName: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val res = messagingRepo.getOrCreateDirectConversation(otherUid, otherName)
            res.fold(
                onSuccess = { onReady(it) },
                onFailure = { _feedback.value = it.message ?: "Unable to open chat" }
            )
        }
    }

    fun createGroup(title: String, memberUids: List<String>, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val res = messagingRepo.createGroupConversation(title, memberUids)
            res.fold(
                onSuccess = { onReady(it) },
                onFailure = { _feedback.value = it.message ?: "Group creation failed" }
            )
        }
    }

    fun sendTextMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        replyToId: String = "",
        replyToPreview: String = "",
        forwardedFrom: String = ""
    ) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val res = messagingRepo.sendMessage(
                conversation = conversation,
                senderName = senderName,
                type = "text",
                text = text,
                replyToId = replyToId,
                replyToPreview = replyToPreview,
                forwardedFrom = forwardedFrom
            )
            if (res.isFailure) _feedback.value = res.exceptionOrNull()?.message ?: "Send failed"
        }
    }

    fun sendScreenshotNotice(conversation: Conversation, senderName: String, noticeText: String) {
        if (noticeText.isBlank()) return
        viewModelScope.launch {
            messagingRepo.sendMessage(
                conversation = conversation,
                senderName = senderName,
                type = "screenshot_notice",
                text = noticeText
            )
        }
    }

    fun sendImageMessage(context: Context, conversation: Conversation, senderName: String, uri: Uri, caption: String) {
        viewModelScope.launch {
            _uploadProgress.value = 0.25f
            val comp = MediaCompressionHelper.compressImageToBase64(context, uri)
            comp.fold(
                onSuccess = { media ->
                    _uploadProgress.value = 0.7f
                    val res = messagingRepo.sendMessage(
                        conversation = conversation,
                        senderName = senderName,
                        type = "image",
                        text = caption,
                        mediaData = media.base64Data,
                        mediaMimeType = media.mimeType,
                        mediaName = media.fileName,
                        mediaSizeBytes = media.sizeBytes
                    )
                    _uploadProgress.value = null
                    if (res.isFailure) _feedback.value = res.exceptionOrNull()?.message ?: "Photo upload failed"
                },
                onFailure = {
                    _uploadProgress.value = null
                    _feedback.value = it.message ?: "Image compression failed"
                }
            )
        }
    }

    fun sendMediaBytesMessage(
        conversation: Conversation,
        senderName: String,
        media: CompressedMediaResult,
        caption: String
    ) {
        viewModelScope.launch {
            _uploadProgress.value = 0.65f
            val type = if (media.mimeType.startsWith("video/")) "video" else "image"
            val res = messagingRepo.sendMessage(
                conversation = conversation,
                senderName = senderName,
                type = type,
                text = caption,
                mediaData = media.base64Data,
                mediaMimeType = media.mimeType,
                mediaName = media.fileName,
                mediaSizeBytes = media.sizeBytes
            )
            _uploadProgress.value = null
            if (res.isFailure) _feedback.value = res.exceptionOrNull()?.message ?: "Media upload failed"
        }
    }

    fun sendSnapToFriend(
        senderProfile: UserProfile,
        targetProfile: UserProfile,
        media: CompressedMediaResult,
        caption: String,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uploadProgress.value = 0.35f
            val convRes = messagingRepo.getOrCreateDirectConversation(targetProfile.userId, targetProfile.displayName)
            convRes.fold(
                onSuccess = { convId ->
                    val existingConv = conversations.value.firstOrNull { it.id == convId }
                        ?: Conversation(
                            id = convId,
                            type = "direct",
                            title = targetProfile.displayName,
                            participantUids = listOf(currentUserId, targetProfile.userId).sorted(),
                            adminUids = listOf(currentUserId, targetProfile.userId).sorted()
                        )
                    val msgType = if (media.mimeType.startsWith("video/")) "video" else "image"
                    val sendRes = messagingRepo.sendMessage(
                        conversation = existingConv,
                        senderName = senderProfile.displayName,
                        type = msgType,
                        text = caption.ifBlank { "Shared from Social Studio" },
                        mediaData = media.base64Data,
                        mediaMimeType = media.mimeType,
                        mediaName = media.fileName,
                        mediaSizeBytes = media.sizeBytes
                    )
                    _uploadProgress.value = null
                    if (sendRes.isSuccess) {
                        socialRepo.recordUserSocialSparkAndStreak(senderProfile, 10L)
                        friendshipWith(targetProfile.userId)?.let { fs ->
                            socialRepo.recordFriendshipInteraction(fs)
                        }
                        _feedback.value = "Snap sent to ${targetProfile.displayName} (+10 Spark)"
                        onSent()
                    } else {
                        _feedback.value = sendRes.exceptionOrNull()?.message ?: "Failed to send Snap"
                    }
                },
                onFailure = {
                    _uploadProgress.value = null
                    _feedback.value = it.message ?: "Unable to open direct chat"
                }
            )
        }
    }

    fun sendDocumentOrAudioMessage(
        context: Context,
        conversation: Conversation,
        senderName: String,
        uri: Uri,
        type: String,
        allowedPrefixes: List<String>
    ) {
        viewModelScope.launch {
            _uploadProgress.value = 0.3f
            val fileRes = MediaCompressionHelper.readSmallFileToBase64(context, uri, allowedPrefixes)
            fileRes.fold(
                onSuccess = { media ->
                    _uploadProgress.value = 0.75f
                    val res = messagingRepo.sendMessage(
                        conversation = conversation,
                        senderName = senderName,
                        type = type,
                        text = media.fileName,
                        mediaData = media.base64Data,
                        mediaMimeType = media.mimeType,
                        mediaName = media.fileName,
                        mediaSizeBytes = media.sizeBytes
                    )
                    _uploadProgress.value = null
                    if (res.isFailure) _feedback.value = res.exceptionOrNull()?.message ?: "Upload failed"
                },
                onFailure = {
                    _uploadProgress.value = null
                    _feedback.value = it.message ?: "File validation failed"
                }
            )
        }
    }

    fun sendRecordedAudioBytes(
        conversation: Conversation,
        senderName: String,
        base64Audio: String,
        sizeBytes: Long
    ) {
        viewModelScope.launch {
            val res = messagingRepo.sendMessage(
                conversation = conversation,
                senderName = senderName,
                type = "audio",
                text = "Voice note",
                mediaData = base64Audio,
                mediaMimeType = "audio/mp4",
                mediaName = "voice_note.m4a",
                mediaSizeBytes = sizeBytes
            )
            if (res.isFailure) _feedback.value = res.exceptionOrNull()?.message ?: "Voice note failed"
        }
    }

    fun editMessage(convId: String, msgId: String, newText: String) {
        viewModelScope.launch { messagingRepo.editMessage(convId, msgId, newText) }
    }

    fun deleteMessage(convId: String, msgId: String) {
        viewModelScope.launch { messagingRepo.deleteMessageForEveryone(convId, msgId) }
    }

    fun toggleReaction(convId: String, msg: ChatMessage, emoji: String) {
        viewModelScope.launch { messagingRepo.toggleReaction(convId, msg, emoji) }
    }

    fun markSeen(convId: String, msgs: List<ChatMessage>) {
        viewModelScope.launch { messagingRepo.markMessagesDeliveredAndSeen(convId, msgs, currentUserId) }
    }

    fun setTyping(conversation: Conversation, typing: Boolean) {
        viewModelScope.launch { messagingRepo.setTypingIndicator(conversation, typing) }
    }

    fun updateDisappearing(convId: String, seconds: Long) {
        viewModelScope.launch {
            messagingRepo.updateConversationSettings(convId, disappearingSeconds = seconds)
            _feedback.value = if (seconds == 0L) "Disappearing messages turned off" else "Disappearing timer updated"
        }
    }

    fun pinMessage(convId: String, msgId: String) {
        viewModelScope.launch { messagingRepo.updateConversationSettings(convId, pinnedMessageId = msgId) }
    }

    fun updateWallpaper(convId: String, theme: String) {
        viewModelScope.launch { messagingRepo.updateConversationSettings(convId, wallpaperTheme = theme) }
    }

    fun updateGroupDetails(convId: String, title: String?, participants: List<String>?, admins: List<String>?) {
        viewModelScope.launch {
            val res = messagingRepo.updateConversationSettings(convId, title = title, participantUids = participants, adminUids = admins)
            _feedback.value = res.fold(onSuccess = { "Group updated" }, onFailure = { it.message ?: "Update failed" })
        }
    }

    fun setChatLockPin(convId: String, pin: String?) {
        viewModelScope.launch {
            val current = chatLocksMap.value.toMutableMap()
            if (pin.isNullOrBlank()) current.remove(convId) else current[convId] = CryptoKeyManager.hashPin(pin)
            val obj = JSONObject()
            current.forEach { (k, v) -> obj.put(k, v) }
            val json = obj.toString()
            appPrefs.updateSecretChatPrefs(currentUserId) { it.copy(chatLockPinsJson = json) }
            _feedback.value = if (pin.isNullOrBlank()) "Chat lock removed" else "Chat lock enabled"
        }
    }

    fun verifyChatLockPin(convId: String, pin: String): Boolean {
        val hash = chatLocksMap.value[convId] ?: return true
        return CryptoKeyManager.verifyPin(pin, hash)
    }

    fun blockUser(targetUid: String) {
        viewModelScope.launch {
            messagingRepo.blockUser(targetUid)
            _feedback.value = "User blocked"
        }
    }

    fun unblockUser(blockId: String) {
        viewModelScope.launch {
            messagingRepo.unblockUser(blockId)
            _feedback.value = "User unblocked"
        }
    }

    fun reportContent(targetType: String, targetId: String, reason: String) {
        viewModelScope.launch {
            val res = messagingRepo.submitReport(targetType, targetId, reason)
            _feedback.value = res.fold(onSuccess = { "Report submitted to moderators" }, onFailure = { it.message ?: "Report failed" })
        }
    }

    // --- SOCIAL ---
    fun friendUidsList(): List<String> =
        friendships.value.flatMap { it.userIds }.filter { it != currentUserId }.distinct()

    fun closeFriendUidsList(): List<String> =
        friendships.value.filter { it.closeFriendUids.contains(currentUserId) }
            .flatMap { it.userIds }
            .filter { it != currentUserId }
            .distinct()

    fun friendshipWith(otherUid: String): Friendship? =
        friendships.value.firstOrNull { it.userIds.contains(otherUid) }

    fun createPost(
        author: UserProfile,
        caption: String,
        visibility: String,
        imageBase64: String,
        mediaTypeOverride: String? = null
    ) {
        viewModelScope.launch {
            val type = mediaTypeOverride ?: if (imageBase64.isNotBlank()) "image" else "text"
            val res = socialRepo.createPost(
                author = author,
                caption = caption,
                mediaType = type,
                mediaData = imageBase64,
                visibility = visibility,
                friendUids = friendUidsList(),
                closeFriendUids = closeFriendUidsList()
            )
            if (res.isSuccess) {
                socialRepo.recordUserSocialSparkAndStreak(author, 8L)
                _feedback.value = "Post shared (+8 Spark)"
            } else {
                _feedback.value = res.exceptionOrNull()?.message ?: "Post failed"
            }
        }
    }

    fun toggleLike(post: SocialPost) {
        viewModelScope.launch { socialRepo.togglePostLike(post) }
    }

    fun addComment(post: SocialPost, author: UserProfile, text: String) {
        viewModelScope.launch {
            val res = socialRepo.addComment(post, author, text)
            if (res.isSuccess) socialRepo.recordUserSocialSparkAndStreak(author, 2L)
        }
    }

    fun createStory(
        author: UserProfile,
        caption: String,
        visibility: String,
        imageBase64: String,
        mediaTypeOverride: String? = null
    ) {
        viewModelScope.launch {
            val audience = if (visibility == "close_friends") closeFriendUidsList() else friendUidsList()
            val type = mediaTypeOverride ?: if (imageBase64.isNotBlank()) "image" else "text"
            val res = socialRepo.createStory(author, caption, type, imageBase64, visibility, audience)
            if (res.isSuccess) {
                socialRepo.recordUserSocialSparkAndStreak(author, 6L)
                _feedback.value = "24h Story posted (+6 Spark)"
            } else {
                _feedback.value = res.exceptionOrNull()?.message ?: "Story failed"
            }
        }
    }

    fun markStoryViewed(story: Story) {
        viewModelScope.launch { socialRepo.markStoryViewed(story) }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch { socialRepo.deleteStory(storyId) }
    }

    fun createCollection(owner: UserProfile, title: String, desc: String, visibility: String) {
        viewModelScope.launch {
            val res = socialRepo.createCollection(owner, title, desc, visibility)
            _feedback.value = res.fold(onSuccess = { "Collection created" }, onFailure = { it.message ?: "Failed" })
        }
    }

    fun toggleSavePostToCollection(board: CollectionBoard, postId: String) {
        viewModelScope.launch {
            socialRepo.togglePostInCollection(board, postId)
            _feedback.value = "Updated collection ${board.title}"
        }
    }

    fun sendFriendRequest(me: UserProfile, target: UserProfile) {
        viewModelScope.launch {
            val res = socialRepo.sendFriendRequest(me, target)
            _feedback.value = res.fold(onSuccess = { "Friend request sent to @${target.username}" }, onFailure = { it.message ?: "Failed" })
        }
    }

    fun respondFriendRequest(req: FriendRequest, accept: Boolean) {
        viewModelScope.launch { socialRepo.respondFriendRequest(req, accept) }
    }

    fun toggleCloseFriend(friendship: Friendship) {
        viewModelScope.launch { socialRepo.toggleCloseFriend(friendship, currentUserId) }
    }

    fun toggleFollow(targetUid: String) {
        viewModelScope.launch {
            val res = socialRepo.toggleFollow(targetUid)
            if (res.isSuccess) {
                _feedback.value = if (res.getOrNull() == true) "Following user" else "Unfollowed user"
            } else {
                _feedback.value = res.exceptionOrNull()?.message ?: "Follow action failed"
            }
        }
    }

    fun toggleSavedPost(postId: String) {
        viewModelScope.launch {
            val res = socialRepo.toggleSavedPost(postId)
            if (res.isSuccess) {
                _feedback.value = if (res.getOrNull() == true) "Post saved to bookmarks" else "Removed from saved posts"
            } else {
                _feedback.value = res.exceptionOrNull()?.message ?: "Bookmark failed"
            }
        }
    }

    // --- MEMORIES ---
    fun saveMemory(
        context: Context,
        owner: UserProfile,
        title: String,
        caption: String,
        collectionName: String,
        imageUri: Uri?
    ) {
        viewModelScope.launch {
            _uploadProgress.value = 0.25f
            val detectedMime = imageUri?.let { context.contentResolver.getType(it) }.orEmpty()
            val isVideo = detectedMime.startsWith("video/")
            val mediaType = when {
                imageUri == null -> "note"
                isVideo -> "video"
                else -> "image"
            }
            val mediaB64 = if (imageUri != null) {
                val res = if (isVideo) {
                    MediaCompressionHelper.readSmallFileToBase64(context, imageUri, listOf("video/"))
                } else {
                    MediaCompressionHelper.compressImageToBase64(context, imageUri)
                }
                if (res.isFailure) {
                    _uploadProgress.value = null
                    _feedback.value = res.exceptionOrNull()?.message ?: "Could not process Memory media"
                    return@launch
                }
                res.getOrThrow().base64Data
            } else {
                ""
            }
            _uploadProgress.value = 0.7f
            val res = socialRepo.saveMemory(
                owner = owner,
                title = title,
                caption = caption,
                mediaType = mediaType,
                mediaData = mediaB64,
                collectionName = collectionName
            )
            _uploadProgress.value = null
            if (res.isSuccess) {
                socialRepo.recordUserSocialSparkAndStreak(owner, 5L)
                _feedback.value = "Saved to Memories (+5 Spark)"
            } else {
                _feedback.value = res.exceptionOrNull()?.message ?: "Could not save Memory"
            }
        }
    }

    fun saveMemoryDirect(
        owner: UserProfile,
        title: String,
        caption: String,
        collectionName: String,
        mediaType: String,
        mediaBase64: String
    ) {
        viewModelScope.launch {
            _uploadProgress.value = 0.65f
            val res = socialRepo.saveMemory(
                owner = owner,
                title = title,
                caption = caption,
                mediaType = mediaType,
                mediaData = mediaBase64,
                collectionName = collectionName
            )
            _uploadProgress.value = null
            if (res.isSuccess) {
                socialRepo.recordUserSocialSparkAndStreak(owner, 5L)
                _feedback.value = "Saved to Memories (+5 Spark)"
            } else {
                _feedback.value = res.exceptionOrNull()?.message ?: "Could not save Memory"
            }
        }
    }

    fun toggleMemoryFavorite(memory: MemoryItem) {
        val nextCol = if (memory.collectionName.equals("Favorites", ignoreCase = true)) "Personal" else "Favorites"
        viewModelScope.launch {
            val res = socialRepo.updateMemoryCollection(memory.id, nextCol)
            _feedback.value = res.fold(
                onSuccess = { if (nextCol == "Favorites") "Added to Favorites" else "Removed from Favorites" },
                onFailure = { it.message ?: "Favorite update failed" }
            )
        }
    }

    fun restoreMemory(owner: UserProfile, memory: MemoryItem) {
        viewModelScope.launch {
            val res = socialRepo.saveMemory(
                owner = owner,
                title = memory.title,
                caption = memory.caption,
                mediaType = memory.mediaType,
                mediaData = memory.mediaData,
                collectionName = memory.collectionName.ifBlank { "Personal" }
            )
            _feedback.value = res.fold(
                onSuccess = { "Memory restored to ${memory.collectionName.ifBlank { "Personal" }}" },
                onFailure = { it.message ?: "Could not restore Memory" }
            )
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            val res = socialRepo.deleteMemory(memoryId)
            _feedback.value = res.fold(
                onSuccess = { "Memory deleted" },
                onFailure = { it.message ?: "Delete failed" }
            )
        }
    }

    // --- ADMIN ---
    fun observeAdminUsersPrivate(): Flow<List<UserPrivate>> = adminRepo.observeAllUsersPrivate()
    fun observeAdminConversations(): Flow<List<Conversation>> = adminRepo.observeAllConversations()
    fun observeAdminReports(): Flow<List<ReportRecord>> = adminRepo.observeReports()
    fun observeAdminLogs(): Flow<List<AdminLog>> = adminRepo.observeAdminLogs()
    fun observeAllSecurityLogs(): Flow<List<com.example.data.model.SecurityLog>> = adminRepo.observeAllSecurityLogs()

    fun adminInspectMessages(convId: String, onLoaded: (List<ChatMessage>) -> Unit) {
        viewModelScope.launch {
            val res = adminRepo.inspectConversationMessagesWithAudit(convId)
            res.fold(
                onSuccess = { onLoaded(it) },
                onFailure = { _feedback.value = it.message ?: "Audit/Viewer failed" }
            )
        }
    }

    fun adminInspectMemories(targetUid: String? = null, onLoaded: (List<MemoryItem>) -> Unit) {
        viewModelScope.launch {
            val res = adminRepo.inspectMemoriesWithAudit(targetUid)
            res.fold(
                onSuccess = { onLoaded(it) },
                onFailure = { _feedback.value = it.message ?: "Memories safety review failed" }
            )
        }
    }

    fun adminModerateMemory(memoryId: String, newStatus: String, note: String = "", onUpdated: () -> Unit = {}) {
        viewModelScope.launch {
            val res = adminRepo.moderateMemoryStatus(memoryId, newStatus, note)
            res.fold(
                onSuccess = {
                    _feedback.value = "Memory status set to $newStatus & logged"
                    onUpdated()
                },
                onFailure = { _feedback.value = it.message ?: "Moderation failed" }
            )
        }
    }

    fun adminSetUserStatus(targetUid: String, status: String) {
        viewModelScope.launch {
            val res = adminRepo.setUserAccountStatus(targetUid, status)
            _feedback.value = res.fold(onSuccess = { "Updated status to $status" }, onFailure = { it.message ?: "Failed" })
        }
    }

    fun adminResetUserCredential(targetUid: String) {
        viewModelScope.launch {
            val res = adminRepo.initiateAdminPasswordReset(targetUid)
            _feedback.value = res.fold(onSuccess = { "Admin-assisted reset initiated & logged" }, onFailure = { it.message ?: "Failed" })
        }
    }

    fun adminUpdateReport(reportId: String, status: String, note: String) {
        viewModelScope.launch {
            val res = adminRepo.updateReportStatus(reportId, status, note)
            _feedback.value = res.fold(onSuccess = { "Report $status" }, onFailure = { it.message ?: "Failed" })
        }
    }

    fun adminPublishAnnouncement(title: String, body: String) {
        viewModelScope.launch {
            val res = adminRepo.publishAnnouncement(title, body)
            _feedback.value = res.fold(onSuccess = { "Announcement published" }, onFailure = { it.message ?: "Failed" })
        }
    }

    fun adminSendNotification(targetUid: String?, title: String, body: String, allUserIds: List<String>) {
        viewModelScope.launch {
            val res = adminRepo.sendCustomNotificationWithAudit(targetUid, title, body, allUserIds)
            _feedback.value = res.fold(
                onSuccess = { count -> "Notification sent to $count user(s)" },
                onFailure = { it.message ?: "Notification dispatch failed" }
            )
        }
    }

    fun adminUpdateGroup(conversationId: String, title: String, participantUids: List<String>, adminUids: List<String>) {
        viewModelScope.launch {
            val res = adminRepo.updateGroupByAdmin(conversationId, title, participantUids, adminUids)
            _feedback.value = res.fold(onSuccess = { "Group updated & logged" }, onFailure = { it.message ?: "Failed" })
        }
    }

    fun adminDeleteGroup(conversationId: String, groupTitle: String) {
        viewModelScope.launch {
            val res = adminRepo.deleteGroupWithAudit(conversationId, groupTitle)
            _feedback.value = res.fold(onSuccess = { "Group deleted & logged" }, onFailure = { it.message ?: "Failed" })
        }
    }

    fun adminSaveAppConfig(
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
    ) {
        viewModelScope.launch {
            val res = adminRepo.updateAppConfig(
                appName = appName,
                logoEmoji = logoEmoji,
                logoData = logoData,
                maintenanceMode = maintenanceMode,
                maintenanceMessage = maintenanceMessage,
                stunUrl = stunUrl,
                turnUrl = turnUrl,
                latestVersionName = latestVersionName,
                apkDownloadUrl = apkDownloadUrl,
                apkSha256 = apkSha256,
                inviteBaseUrl = inviteBaseUrl,
                requiredTermsVersion = requiredTermsVersion,
                screenshotNotificationsEnabled = screenshotNotificationsEnabled
            )
            _feedback.value = res.fold(onSuccess = { "App configuration saved" }, onFailure = { it.message ?: "Failed" })
        }
    }

    fun adminSaveCameraFilter(config: CameraFilterConfig) {
        viewModelScope.launch {
            val res = adminRepo.upsertCameraFilter(config)
            _feedback.value = res.fold(
                onSuccess = { "Filter '${config.name}' updated" },
                onFailure = { it.message ?: "Filter save failed" }
            )
        }
    }

    fun adminDeleteCameraFilter(filterId: String, filterName: String) {
        viewModelScope.launch {
            val res = adminRepo.deleteCameraFilter(filterId, filterName)
            _feedback.value = res.fold(
                onSuccess = { "Filter removed" },
                onFailure = { it.message ?: "Filter delete failed" }
            )
        }
    }
}

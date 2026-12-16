package com.example.ui.navigation

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.LocalSecurityPrefs
import com.example.data.model.AppConfig
import com.example.data.model.UserPrivate
import com.example.data.model.UserProfile
import com.example.ui.messaging.ChatListScreen
import com.example.ui.messaging.ChatRoomScreen
import com.example.ui.messaging.GroupInfoScreen
import com.example.ui.social.CameraFilterLibrary
import com.example.ui.social.CapturedMediaDraft
import com.example.ui.social.CollectionsScreen
import com.example.ui.social.ExploreScreen
import com.example.ui.social.FullScreenCameraScreen
import com.example.ui.social.MediaPreviewEditorScreen
import com.example.ui.social.ProfileAndFriendsScreen
import com.example.ui.social.SecretChatSettingsScreen
import com.example.ui.social.SocialExperiencePolicyScreen
import com.example.ui.social.SocialFeedScreen
import com.example.ui.social.SocialMembersScreen
import com.example.ui.social.SocialMemoriesScreen
import com.example.ui.social.SocialSettingsScreen
import com.example.ui.social.SocialStoriesScreen
import com.example.ui.social.effectiveRequiredPolicyVersion
import com.example.ui.social.hasAcceptedSocialPolicy
import com.example.ui.theme.CoralRed
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.PeachAccent
import com.example.ui.theme.SocialTheme
import com.example.ui.viewmodel.AuthAndSessionViewModel
import com.example.ui.viewmodel.CommunityViewModel
import com.example.ui.viewmodel.SecretChatViewModel
import com.example.ui.viewmodel.StudyViewModel
import com.example.ui.viewmodel.VoiceCallViewModel
import kotlinx.serialization.Serializable

@Serializable object SocialCameraHomeRoute
@Serializable object MediaPreviewEditorRoute
@Serializable object SocialFeedRoute
@Serializable object SocialExploreRoute
@Serializable object SocialMembersRoute
@Serializable object SocialChatsRoute
@Serializable data class SocialChatRoomRoute(val conversationId: String)
@Serializable data class SocialGroupInfoRoute(val conversationId: String)
@Serializable object SocialStoriesRoute
@Serializable object SocialProfileRoute
@Serializable object SocialCollectionsRoute
@Serializable object SocialMemoriesRoute
@Serializable object SocialNotificationsRoute
@Serializable object SocialSettingsRoute
@Serializable object SocialPolicyViewerRoute
@Serializable object SocialSecuritySettingsRoute

enum class SocialMainTab {
    HOME,
    FRIENDS,
    CAMERA,
    CHATS,
    PROFILE
}

/**
 * Isolated Secret Social Experience (Experience B).
 * Reachable ONLY when [SecretChatAccessGate] confirms an active unlocked session
 * AND [SocialExperiencePolicyScreen] consent is satisfied.
 * Hosts its own distinct bright warm [SocialTheme], separate NavController,
 * 5-tab bar with prominent center Camera button (`Home | Friends | Camera | Chats | Profile`),
 * full-screen Camera (`SocialCameraHomeRoute`) and Media Preview Editor (`MediaPreviewEditorRoute`).
 */
@Composable
fun SocialNavigationGraph(
    appConfig: AppConfig,
    myProfile: UserProfile,
    myPrivate: UserPrivate?,
    localPrefs: LocalSecurityPrefs,
    snackbarHostState: SnackbarHostState,
    authVm: AuthAndSessionViewModel,
    studyVm: StudyViewModel,
    communityVm: CommunityViewModel,
    voiceVm: VoiceCallViewModel,
    secretVm: SecretChatViewModel,
    onExitToStudy: () -> Unit
) {
    val context: Context = LocalContext.current
    val secretChatPrefs by secretVm.secretChatPrefs.collectAsStateWithLifecycle()
    val secretSession by secretVm.sessionState.collectAsStateWithLifecycle()
    val isAuthSubmitting by authVm.isSubmitting.collectAsStateWithLifecycle()

    SocialTheme {
        SecretChatAccessGate(
            currentUserId = myProfile.userId,
            sessionState = secretSession,
            onLockedOrExpired = onExitToStudy
        ) {
            val requiredPolicyVer = effectiveRequiredPolicyVersion(appConfig)
            val policyAccepted = hasAcceptedSocialPolicy(
                localAcceptedVersion = secretChatPrefs.acceptedSocialTermsVersion,
                userPrivate = myPrivate,
                requiredVersion = requiredPolicyVer
            )
            if (!policyAccepted) {
                BackHandler {
                    secretVm.lockSecretChat("Policy consent declined")
                    onExitToStudy()
                }
                SocialExperiencePolicyScreen(
                    requiredVersion = requiredPolicyVer,
                    requiresConsent = true,
                    previouslyAcceptedVersion = secretChatPrefs.acceptedSocialTermsVersion
                        .ifBlank { myPrivate?.socialTermsVersionAccepted.orEmpty() },
                    acceptedAtMillis = maxOf(
                        secretChatPrefs.acceptedSocialTermsAtMillis,
                        myPrivate?.socialTermsAcceptedAtMillis ?: 0L
                    ),
                    screenshotNotificationsEnabled = appConfig.screenshotNotificationsEnabled,
                    isSubmitting = isAuthSubmitting,
                    onAgree = { authVm.acceptSocialExperiencePolicy(requiredPolicyVer) },
                    onDeclineOrBack = {
                        secretVm.lockSecretChat("Policy consent declined")
                        onExitToStudy()
                    }
                )
            } else {
                SocialExperienceWorkspace(
                    appConfig = appConfig,
                    myProfile = myProfile,
                    myPrivate = myPrivate,
                    localPrefs = localPrefs,
                    snackbarHostState = snackbarHostState,
                    authVm = authVm,
                    studyVm = studyVm,
                    communityVm = communityVm,
                    voiceVm = voiceVm,
                    secretVm = secretVm,
                    context = context,
                    onExitToStudy = onExitToStudy
                )
            }
        }
    }
}

@Composable
private fun SocialExperienceWorkspace(
    appConfig: AppConfig,
    myProfile: UserProfile,
    myPrivate: UserPrivate?,
    localPrefs: LocalSecurityPrefs,
    snackbarHostState: SnackbarHostState,
    authVm: AuthAndSessionViewModel,
    studyVm: StudyViewModel,
    communityVm: CommunityViewModel,
    voiceVm: VoiceCallViewModel,
    secretVm: SecretChatViewModel,
    context: Context,
    onExitToStudy: () -> Unit
) {
    val navController = rememberNavController()
    val communityProfiles by authVm.communityProfiles.collectAsStateWithLifecycle()
    val secretChatPrefs by secretVm.secretChatPrefs.collectAsStateWithLifecycle()
    val isAuthSubmitting by authVm.isSubmitting.collectAsStateWithLifecycle()

    val conversations by communityVm.conversations.collectAsStateWithLifecycle()
    val blockedUsers by communityVm.blockedUsers.collectAsStateWithLifecycle()
    val feedPosts by communityVm.feedPosts.collectAsStateWithLifecycle()
    val explorePosts by communityVm.explorePosts.collectAsStateWithLifecycle()
    val stories by communityVm.stories.collectAsStateWithLifecycle()
    val myCollections by communityVm.myCollections.collectAsStateWithLifecycle()
    val exploreCollections by communityVm.exploreCollections.collectAsStateWithLifecycle()
    val friendRequests by communityVm.friendRequests.collectAsStateWithLifecycle()
    val friendships by communityVm.friendships.collectAsStateWithLifecycle()
    val follows by communityVm.follows.collectAsStateWithLifecycle()
    val savedPosts by communityVm.savedPosts.collectAsStateWithLifecycle()
    val announcements by communityVm.announcements.collectAsStateWithLifecycle()
    val notifications by communityVm.notifications.collectAsStateWithLifecycle()
    val callHistory by communityVm.callHistory.collectAsStateWithLifecycle()
    val myMemories by communityVm.myMemories.collectAsStateWithLifecycle()
    val chatLocksMap by communityVm.chatLocksMap.collectAsStateWithLifecycle()
    val uploadProgress by communityVm.uploadProgress.collectAsStateWithLifecycle()
    val remoteCameraFilters by communityVm.cameraFilters.collectAsStateWithLifecycle()

    val mergedCameraFilters = remember(remoteCameraFilters) {
        CameraFilterLibrary.mergeWithRemoteConfigs(remoteCameraFilters)
    }

    var pendingMediaDraft by remember { mutableStateOf<CapturedMediaDraft?>(null) }

    val followingUids = remember(follows) { follows.map { it.targetId }.toSet() }
    val savedPostIds = remember(savedPosts) { savedPosts.map { it.postId }.toSet() }
    val resolvedSavedPosts = remember(feedPosts, explorePosts, savedPostIds) {
        (feedPosts + explorePosts).distinctBy { it.id }.filter { savedPostIds.contains(it.id) }
    }
    val friendsList = remember(communityProfiles, friendships, myProfile.userId) {
        val fUids = friendships.flatMap { it.userIds }.filter { it != myProfile.userId }.toSet()
        communityProfiles.filter { fUids.contains(it.userId) }
    }
    val unreadSocialNotifs = remember(notifications) { notifications.count { !it.read } }

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentDest = navBackStack?.destination

    val isFullScreenCameraOrEditor = currentDest?.hasRoute(SocialCameraHomeRoute::class) == true ||
        currentDest?.hasRoute(MediaPreviewEditorRoute::class) == true

    val activeTab = when {
        currentDest?.hasRoute(SocialFeedRoute::class) == true -> SocialMainTab.HOME
        currentDest?.hasRoute(SocialMembersRoute::class) == true -> SocialMainTab.FRIENDS
        currentDest?.hasRoute(SocialCameraHomeRoute::class) == true -> SocialMainTab.CAMERA
        currentDest?.hasRoute(SocialChatsRoute::class) == true -> SocialMainTab.CHATS
        currentDest?.hasRoute(SocialProfileRoute::class) == true -> SocialMainTab.PROFILE
        else -> null
    }

    val showBottomBar = !isFullScreenCameraOrEditor && (
        activeTab == SocialMainTab.HOME ||
            activeTab == SocialMainTab.FRIENDS ||
            activeTab == SocialMainTab.CHATS ||
            activeTab == SocialMainTab.PROFILE
        )

    // Pressing system back from Social Home locks the Secret Social session and returns to Study.
    BackHandler(enabled = currentDest?.hasRoute(SocialFeedRoute::class) == true) {
        secretVm.lockSecretChat("Exited Social Experience")
        onExitToStudy()
    }

    fun navigateTopTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("social_experience_shell"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = if (isFullScreenCameraOrEditor) WindowInsets(0, 0, 0, 0) else WindowInsets.navigationBars,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                SocialBottomNavigationBar(
                    activeTab = activeTab ?: SocialMainTab.HOME,
                    onSelectTab = { tab ->
                        when (tab) {
                            SocialMainTab.HOME -> navigateTopTab(SocialFeedRoute)
                            SocialMainTab.FRIENDS -> navigateTopTab(SocialMembersRoute)
                            SocialMainTab.CAMERA -> {
                                navController.navigate(SocialCameraHomeRoute) {
                                    launchSingleTop = true
                                }
                            }
                            SocialMainTab.CHATS -> navigateTopTab(SocialChatsRoute)
                            SocialMainTab.PROFILE -> navigateTopTab(SocialProfileRoute)
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        val contentPadding = if (isFullScreenCameraOrEditor) PaddingValues(0.dp) else innerPadding
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
            NavHost(
                navController = navController,
                startDestination = SocialFeedRoute,
                modifier = Modifier.fillMaxSize()
            ) {
                composable<SocialFeedRoute> {
                    SocialFeedScreen(
                        myProfile = myProfile,
                        posts = feedPosts,
                        stories = stories,
                        myCollections = myCollections,
                        savedPostIds = savedPostIds,
                        announcements = announcements,
                        unreadSocialNotifications = unreadSocialNotifs,
                        observeComments = communityVm::observeComments,
                        onCreatePost = { cap, vis, img -> communityVm.createPost(myProfile, cap, vis, img) },
                        onToggleLike = communityVm::toggleLike,
                        onAddComment = { post, txt -> communityVm.addComment(post, myProfile, txt) },
                        onCreateStory = { cap, vis, img -> communityVm.createStory(myProfile, cap, vis, img) },
                        onViewStory = communityVm::markStoryViewed,
                        onDeleteStory = communityVm::deleteStory,
                        onSavePostToCollection = communityVm::toggleSavePostToCollection,
                        onToggleSaveBookmark = { post -> communityVm.toggleSavedPost(post.id) },
                        onReport = communityVm::reportContent,
                        onOpenExplore = { navController.navigate(SocialExploreRoute) },
                        onOpenMemories = { navController.navigate(SocialMemoriesRoute) },
                        onOpenStories = { navController.navigate(SocialStoriesRoute) },
                        onOpenNotifications = { navController.navigate(SocialNotificationsRoute) },
                        onOpenSocialSettings = { navController.navigate(SocialSettingsRoute) },
                        onLockAndExit = {
                            secretVm.lockSecretChat("Exited Social Experience")
                            onExitToStudy()
                        }
                    )
                }

                composable<SocialCameraHomeRoute> {
                    FullScreenCameraScreen(
                        availableFilters = mergedCameraFilters,
                        favoriteFilterIds = secretChatPrefs.favoriteFilterIds,
                        onToggleFavoriteFilter = secretVm::toggleFavoriteFilter,
                        onClose = {
                            if (!navController.popBackStack()) {
                                navController.navigate(SocialFeedRoute) { launchSingleTop = true }
                            }
                        },
                        onMediaReadyForEditor = { draft ->
                            pendingMediaDraft = draft
                            navController.navigate(MediaPreviewEditorRoute) {
                                launchSingleTop = true
                            }
                        },
                        myProfile = myProfile,
                        recentFilterIds = secretChatPrefs.recentFilterIds,
                        onRecordRecentFilter = secretVm::recordRecentFilter,
                        initialShowGrid = secretChatPrefs.cameraShowGridDefault,
                        initialLightweightMode = secretChatPrefs.cameraLightweightMode,
                        onSaveCameraPrefs = { grid, light ->
                            secretVm.updateCameraPreferences(showGridDefault = grid, lightweightMode = light)
                        }
                    )
                }

                composable<MediaPreviewEditorRoute> {
                    val draft = pendingMediaDraft
                    if (draft == null) {
                        navController.popBackStack()
                    } else {
                        MediaPreviewEditorScreen(
                            draft = draft,
                            friends = friendsList,
                            onDiscardBack = {
                                pendingMediaDraft = null
                                navController.popBackStack()
                            },
                            onSendSnap = { friend, media, cap ->
                                communityVm.sendSnapToFriend(myProfile, friend, media, cap) {
                                    pendingMediaDraft = null
                                    navController.navigate(SocialFeedRoute) {
                                        popUpTo(SocialFeedRoute) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onPostStory = { cap, vis, media ->
                                val type = if (media.mimeType.startsWith("video/")) "video" else "image"
                                communityVm.createStory(myProfile, cap, vis, media.base64Data, mediaTypeOverride = type)
                                pendingMediaDraft = null
                                navController.navigate(SocialFeedRoute) {
                                    popUpTo(SocialFeedRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            onSaveMemory = { title, cap, col, media ->
                                val type = if (media.mimeType.startsWith("video/")) "video" else "image"
                                communityVm.saveMemoryDirect(myProfile, title, cap, col, type, media.base64Data)
                                pendingMediaDraft = null
                                navController.navigate(SocialMemoriesRoute) {
                                    popUpTo(SocialFeedRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            onPostFeed = { cap, vis, media ->
                                val type = if (media.mimeType.startsWith("video/")) "video" else "image"
                                communityVm.createPost(myProfile, cap, vis, media.base64Data, mediaTypeOverride = type)
                                pendingMediaDraft = null
                                navController.navigate(SocialFeedRoute) {
                                    popUpTo(SocialFeedRoute) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }

                composable<SocialExploreRoute> {
                    ExploreScreen(
                        currentUserId = myProfile.userId,
                        publicPosts = explorePosts,
                        publicCollections = exploreCollections,
                        communityProfiles = communityProfiles,
                        friendUids = communityVm.friendUidsList(),
                        followingUids = followingUids,
                        savedPostIds = savedPostIds,
                        onToggleLike = communityVm::toggleLike,
                        onSendFriendRequest = { target -> communityVm.sendFriendRequest(myProfile, target) },
                        onToggleFollow = { target -> communityVm.toggleFollow(target.userId) },
                        onToggleSaveBookmark = { post -> communityVm.toggleSavedPost(post.id) },
                        onSaveToCollection = { post ->
                            val firstCol = myCollections.firstOrNull()
                            if (firstCol != null) communityVm.toggleSavePostToCollection(firstCol, post.id)
                            else navController.navigate(SocialCollectionsRoute)
                        },
                        onReportPost = { post -> communityVm.reportContent("post", post.id, "Reported from Explore") }
                    )
                }

                composable<SocialMembersRoute> {
                    SocialMembersScreen(
                        currentUserId = myProfile.userId,
                        communityProfiles = communityProfiles,
                        friendRequests = friendRequests,
                        friendships = friendships,
                        blockedUsers = blockedUsers,
                        followingUids = followingUids,
                        onRespondFriendRequest = communityVm::respondFriendRequest,
                        onSendFriendRequest = { target -> communityVm.sendFriendRequest(myProfile, target) },
                        onToggleCloseFriend = communityVm::toggleCloseFriend,
                        onToggleFollow = { target -> communityVm.toggleFollow(target.userId) },
                        onOpenChatWith = { target ->
                            communityVm.openDirectChat(target.userId, target.displayName) { cid ->
                                navController.navigate(SocialChatRoomRoute(cid))
                            }
                        },
                        onStartVoiceCall = { target ->
                            voiceVm.startOutgoingCall(context, appConfig, myProfile.displayName, target.userId, target.displayName)
                        },
                        onUnblockUser = communityVm::unblockUser
                    )
                }

                composable<SocialChatsRoute> {
                    ChatListScreen(
                        currentUserId = myProfile.userId,
                        conversations = conversations,
                        communityProfiles = communityProfiles,
                        callHistory = callHistory,
                        blockedUsers = blockedUsers,
                        chatLocksMap = chatLocksMap,
                        onVerifyChatPin = communityVm::verifyChatLockPin,
                        onBack = { navController.popBackStack() },
                        onOpenConversation = { cid -> navController.navigate(SocialChatRoomRoute(cid)) },
                        onStartDirectChat = { otherUid, otherName ->
                            communityVm.openDirectChat(otherUid, otherName) { cid ->
                                navController.navigate(SocialChatRoomRoute(cid))
                            }
                        },
                        onCreateGroup = { title, members ->
                            communityVm.createGroup(title, members) { cid ->
                                navController.navigate(SocialChatRoomRoute(cid))
                            }
                        },
                        onStartVoiceCall = { peerId, peerName ->
                            voiceVm.startOutgoingCall(context, appConfig, myProfile.displayName, peerId, peerName)
                        },
                        memories = myMemories,
                        onSaveMemory = { title, caption, col, uri ->
                            communityVm.saveMemory(context, myProfile, title, caption, col, uri)
                        },
                        onDeleteMemory = communityVm::deleteMemory
                    )
                }

                composable<SocialChatRoomRoute> { entry ->
                    val route = entry.toRoute<SocialChatRoomRoute>()
                    var messageLimit by remember(route.conversationId) { mutableLongStateOf(60L) }
                    val conv by remember(route.conversationId) {
                        communityVm.observeConversation(route.conversationId)
                    }.collectAsStateWithLifecycle(initialValue = conversations.firstOrNull { it.id == route.conversationId })
                    val msgs by remember(route.conversationId, messageLimit) {
                        communityVm.observeMessages(route.conversationId, messageLimit)
                    }.collectAsStateWithLifecycle(initialValue = emptyList())

                    ChatRoomScreen(
                        conversation = conv,
                        messages = msgs,
                        allConversations = conversations,
                        currentUserId = myProfile.userId,
                        myDisplayName = myProfile.displayName,
                        communityProfiles = communityProfiles,
                        uploadProgress = uploadProgress,
                        isChatLocked = chatLocksMap.containsKey(route.conversationId),
                        isOnline = studyVm.isOnline(),
                        onLoadMoreMessages = { messageLimit += 60L },
                        onBack = { navController.popBackStack() },
                        onOpenGroupInfo = { navController.navigate(SocialGroupInfoRoute(route.conversationId)) },
                        onStartVoiceCall = { peerId, peerName ->
                            voiceVm.startOutgoingCall(context, appConfig, myProfile.displayName, peerId, peerName)
                        },
                        onSendText = { c, senderName, text, repId, repPrev ->
                            communityVm.sendTextMessage(c, senderName, text, repId, repPrev)
                        },
                        onSendImage = { c, uri, cap ->
                            communityVm.sendImageMessage(context, c, myProfile.displayName, uri, cap)
                        },
                        onSendDocument = { c, uri ->
                            communityVm.sendDocumentOrAudioMessage(
                                context, c, myProfile.displayName, uri, "document", listOf("application/pdf", "text/")
                            )
                        },
                        onSendVoiceBytes = { c, b64, size ->
                            communityVm.sendRecordedAudioBytes(c, myProfile.displayName, b64, size)
                        },
                        onEditMessage = { msgId, newText -> communityVm.editMessage(route.conversationId, msgId, newText) },
                        onDeleteMessage = { msgId -> communityVm.deleteMessage(route.conversationId, msgId) },
                        onToggleReaction = { msg, emoji -> communityVm.toggleReaction(route.conversationId, msg, emoji) },
                        onMarkSeen = { list -> communityVm.markSeen(route.conversationId, list) },
                        onSetTyping = communityVm::setTyping,
                        onUpdateDisappearing = { sec -> communityVm.updateDisappearing(route.conversationId, sec) },
                        onPinMessage = { msgId -> communityVm.pinMessage(route.conversationId, msgId) },
                        onUpdateWallpaper = { theme -> communityVm.updateWallpaper(route.conversationId, theme) },
                        onSetChatLockPin = { pin -> communityVm.setChatLockPin(route.conversationId, pin) },
                        onBlockUser = { targetUid ->
                            communityVm.blockUser(targetUid)
                            navController.popBackStack()
                        },
                        onReport = communityVm::reportContent,
                        onForwardToConv = { targetConv, origMsg ->
                            communityVm.sendTextMessage(
                                conversation = targetConv,
                                senderName = myProfile.displayName,
                                text = origMsg.text.ifBlank { origMsg.mediaName },
                                forwardedFrom = origMsg.senderName
                            )
                        },
                        myUsername = myProfile.username,
                        screenshotNotificationsEnabled = appConfig.screenshotNotificationsEnabled,
                        isScreenPrivacyBlockingCapture = localPrefs.screenPrivacyEnabled,
                        onSendScreenshotNotice = { targetConv, noticeText ->
                            communityVm.sendScreenshotNotice(targetConv, myProfile.displayName, noticeText)
                        }
                    )
                }

                composable<SocialGroupInfoRoute> { entry ->
                    val route = entry.toRoute<SocialGroupInfoRoute>()
                    val conv by remember(route.conversationId) {
                        communityVm.observeConversation(route.conversationId)
                    }.collectAsStateWithLifecycle(initialValue = conversations.firstOrNull { it.id == route.conversationId })
                    GroupInfoScreen(
                        conversation = conv,
                        currentUserId = myProfile.userId,
                        communityProfiles = communityProfiles,
                        onBack = { navController.popBackStack() },
                        onUpdateGroup = { title, participants, admins ->
                            communityVm.updateGroupDetails(route.conversationId, title, participants, admins)
                        }
                    )
                }

                composable<SocialStoriesRoute> {
                    SocialStoriesScreen(
                        myProfile = myProfile,
                        stories = stories,
                        onCreateStory = { cap, vis, media, type ->
                            communityVm.createStory(myProfile, cap, vis, media, mediaTypeOverride = type)
                        },
                        onViewStory = communityVm::markStoryViewed,
                        onDeleteStory = communityVm::deleteStory
                    )
                }

                composable<SocialProfileRoute> {
                    ProfileAndFriendsScreen(
                        myProfile = myProfile,
                        myPrivate = myPrivate,
                        communityProfiles = communityProfiles,
                        friendRequests = friendRequests,
                        friendships = friendships,
                        blockedUsers = blockedUsers,
                        followingCount = followingUids.size,
                        savedPosts = resolvedSavedPosts,
                        onUnsavePost = { postId -> communityVm.toggleSavedPost(postId) },
                        onUpdateProfile = authVm::updateProfile,
                        onRespondFriendRequest = communityVm::respondFriendRequest,
                        onToggleCloseFriend = communityVm::toggleCloseFriend,
                        onUnblockUser = communityVm::unblockUser,
                        onOpenCollections = { navController.navigate(SocialCollectionsRoute) },
                        onOpenSettings = { navController.navigate(SocialSettingsRoute) }
                    )
                }

                composable<SocialCollectionsRoute> {
                    CollectionsScreen(
                        collections = myCollections,
                        onBack = { navController.popBackStack() },
                        onCreateCollection = { t, d, v -> communityVm.createCollection(myProfile, t, d, v) }
                    )
                }

                composable<SocialMemoriesRoute> {
                    SocialMemoriesScreen(
                        memories = myMemories,
                        onBack = { navController.popBackStack() },
                        onSaveMemory = { title, cap, col, uri ->
                            communityVm.saveMemory(context, myProfile, title, cap, col, uri)
                        },
                        onDeleteMemory = communityVm::deleteMemory,
                        onToggleFavorite = communityVm::toggleMemoryFavorite,
                        onRestoreMemory = { mem -> communityVm.restoreMemory(myProfile, mem) },
                        onOpenCamera = {
                            navController.navigate(SocialCameraHomeRoute) { launchSingleTop = true }
                        }
                    )
                }

                composable<SocialNotificationsRoute> {
                    NotificationsScreen(
                        notifications = notifications,
                        maskSecretNotifications = false,
                        onBack = { navController.popBackStack() },
                        onMarkRead = communityVm::markNotificationRead,
                        onMarkAllRead = communityVm::markAllNotificationsRead,
                        onOpenItem = { notif ->
                            if (!notif.read) communityVm.markNotificationRead(notif.id)
                            when (notif.category) {
                                "messages", "groups", "calls" -> navController.navigate(SocialChatsRoute)
                                "friends" -> navController.navigate(SocialMembersRoute)
                                "stories" -> navController.navigate(SocialStoriesRoute)
                                "likes", "comments" -> navController.navigate(SocialFeedRoute)
                                else -> {}
                            }
                        }
                    )
                }

                composable<SocialSettingsRoute> {
                    SocialSettingsScreen(
                        appConfig = appConfig,
                        myPrivate = myPrivate,
                        secretChatPrefs = secretChatPrefs,
                        onBack = { navController.popBackStack() },
                        onUpdateNotifyPref = authVm::updateNotificationPref,
                        onOpenSecretChatSecurity = { navController.navigate(SocialSecuritySettingsRoute) },
                        onOpenSocialPolicy = { navController.navigate(SocialPolicyViewerRoute) },
                        onLockAndExitToStudy = {
                            secretVm.lockSecretChat("Locked from Social Settings")
                            onExitToStudy()
                        },
                        onUpdateCameraPrefs = { grid, light, aspect ->
                            secretVm.updateCameraPreferences(grid, light, aspect)
                        },
                        onOpenMemories = { navController.navigate(SocialMemoriesRoute) }
                    )
                }

                composable<SocialPolicyViewerRoute> {
                    val requiredPolicyVer = effectiveRequiredPolicyVersion(appConfig)
                    SocialExperiencePolicyScreen(
                        requiredVersion = requiredPolicyVer,
                        requiresConsent = false,
                        previouslyAcceptedVersion = secretChatPrefs.acceptedSocialTermsVersion
                            .ifBlank { myPrivate?.socialTermsVersionAccepted.orEmpty() },
                        acceptedAtMillis = maxOf(
                            secretChatPrefs.acceptedSocialTermsAtMillis,
                            myPrivate?.socialTermsAcceptedAtMillis ?: 0L
                        ),
                        screenshotNotificationsEnabled = appConfig.screenshotNotificationsEnabled,
                        isSubmitting = isAuthSubmitting,
                        onAgree = { authVm.acceptSocialExperiencePolicy(requiredPolicyVer) },
                        onDeclineOrBack = { navController.popBackStack() }
                    )
                }

                composable<SocialSecuritySettingsRoute> {
                    SecretChatSettingsScreen(
                        prefs = secretChatPrefs,
                        onBack = { navController.popBackStack() },
                        onInitialSetup = { calc, pin, confirmPin, enablePin, enableBio, prefMethod, autoLock, notifPriv, recQ, recA, recConfirm, cb ->
                            secretVm.setupInitialSecretChat(
                                secretCalculation = calc,
                                pin = pin,
                                confirmPin = confirmPin,
                                enablePin = enablePin,
                                enableBiometric = enableBio,
                                preferredMethod = prefMethod,
                                autoLockMillis = autoLock,
                                notificationPrivacy = notifPriv,
                                recoveryQuestion = recQ,
                                recoveryAnswer = recA,
                                recoveryConfirm = recConfirm,
                                onComplete = cb
                            )
                        },
                        onSetEnabled = secretVm::setSecretChatEnabled,
                        onUpdateSecretCalc = { curPin, newCalc, cb ->
                            secretVm.updateSecretCalculation(curPin, newCalc, onComplete = cb)
                        },
                        onChangePin = secretVm::changeSecretPin,
                        onUpdateAuthMethods = secretVm::updateAuthMethods,
                        onUpdateAutoLock = secretVm::updateAutoLockTimeout,
                        onUpdateNotificationPrivacy = secretVm::updateNotificationPrivacy,
                        onConfigureRecovery = secretVm::configureRecovery,
                        onResetConfig = { onDone ->
                            secretVm.resetAllSecretChatConfig {
                                onDone()
                                onExitToStudy()
                            }
                        }
                    )
                }
            }
        }
    }
}

/**
 * 5-item Social Navigation Bar with Camera strictly centered:
 * `[Home]  [Friends]  [ (Camera) ]  [Chats]  [Profile]`
 */
@Composable
fun SocialBottomNavigationBar(
    activeTab: SocialMainTab,
    onSelectTab: (SocialMainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val extSocial = LocalSmartStudyColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("social_bottom_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SocialNavTabItem(
                label = "Home",
                icon = Icons.Filled.Home,
                selected = activeTab == SocialMainTab.HOME,
                softHighlight = extSocial.softPink,
                onClick = { onSelectTab(SocialMainTab.HOME) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("social_tab_home")
            )
            SocialNavTabItem(
                label = "Friends",
                icon = Icons.Filled.Group,
                selected = activeTab == SocialMainTab.FRIENDS,
                softHighlight = extSocial.softPink,
                onClick = { onSelectTab(SocialMainTab.FRIENDS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("social_tab_friends")
            )

            // Prominent Exact-Center Camera Action Button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .testTag("social_tab_camera"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(CoralRed, PeachAccent)))
                        .border(2.5.dp, Color.White, CircleShape)
                        .clickable { onSelectTab(SocialMainTab.CAMERA) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = "Open Camera",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            SocialNavTabItem(
                label = "Chats",
                icon = Icons.Filled.ChatBubble,
                selected = activeTab == SocialMainTab.CHATS,
                softHighlight = extSocial.softPink,
                onClick = { onSelectTab(SocialMainTab.CHATS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("social_tab_chats")
            )
            SocialNavTabItem(
                label = "Profile",
                icon = Icons.Filled.Person,
                selected = activeTab == SocialMainTab.PROFILE,
                softHighlight = extSocial.softPink,
                onClick = { onSelectTab(SocialMainTab.PROFILE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("social_tab_profile")
            )
        }
    }
}

@Composable
private fun SocialNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    softHighlight: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) softHighlight else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

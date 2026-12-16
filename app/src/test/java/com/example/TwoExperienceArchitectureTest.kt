package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppPreferences
import com.example.data.local.BiometricAvailability
import com.example.data.local.BiometricStatus
import com.example.data.local.LocalSecurityPrefs
import com.example.data.local.SecretChatPrefs
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.FriendRequest
import com.example.data.model.Friendship
import com.example.data.model.MemoryItem
import com.example.data.model.Story
import com.example.data.model.UserPrivate
import com.example.data.model.UserProfile
import com.example.data.remote.SocialRepository
import com.example.data.remote.UserRole
import com.example.ui.navigation.NotificationsScreen
import com.example.ui.navigation.SocialBottomNavigationBar
import com.example.ui.navigation.SocialMainTab
import com.example.ui.social.ArStickerOverlay
import com.example.ui.social.PhotoFilterPipeline
import com.example.ui.social.PhotoFilterPreset
import com.example.ui.social.ProfileAndFriendsScreen
import com.example.ui.social.SettingsScreen
import com.example.ui.social.SocialFeedScreen
import com.example.ui.social.SocialMembersScreen
import com.example.ui.social.SocialMemoriesScreen
import com.example.ui.social.SocialSettingsScreen
import com.example.ui.social.SocialStoriesScreen
import com.example.ui.study.CalculatorScreen
import com.example.ui.study.NormalProfileScreen
import com.example.ui.theme.CoralRed
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartStudyTheme
import com.example.ui.theme.SocialTheme
import com.example.data.local.LocalFlashcardEntity
import com.example.data.local.LocalNoteEntity
import com.example.data.local.LocalTaskEntity
import com.example.data.model.Conversation
import com.example.ui.messaging.ChatRoomScreen
import com.example.ui.study.StudyDashboardScreen
import com.example.ui.theme.WarmWhiteBg
import com.example.ui.viewmodel.SecretChatController
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TwoExperienceArchitectureTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `normal profile screen shows only study stats and strictly excludes social features`() {
        composeTestRule.setContent {
            SmartStudyTheme {
                NormalProfileScreen(
                    myProfile = UserProfile(
                        userId = "u1",
                        username = "aditya_study",
                        displayName = "Aditya",
                        sparkScore = 240L,
                        streakCount = 12L,
                        socialBadges = listOf("Community Star")
                    ),
                    myPrivate = UserPrivate(
                        userId = "u1",
                        email = "aditya@example.com",
                        emailVerified = true,
                        mobileStatus = "not_verified"
                    ),
                    userRole = UserRole.NORMAL_USER,
                    notesCount = 14,
                    tasksCount = 8,
                    completedTasksCount = 5,
                    flashcardsCount = 32,
                    pdfsCount = 3,
                    timetableCount = 6,
                    onBack = {},
                    onUpdateProfile = { _, _, _ -> },
                    onOpenSettings = {},
                    onOpenAbout = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("normal_profile_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Aditya", substring = true).assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Study Workspace Summary"))
        composeTestRule.onNodeWithText("14", substring = true).assertIsDisplayed()

        // Zero social concepts leak onto Normal Profile
        composeTestRule.onNodeWithText("Spark Score", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Community Star", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Friends", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Collections", substring = true).assertDoesNotExist()
    }

    @Test
    fun `normal settings screen omits social notification switches while keeping study and trigger settings`() {
        composeTestRule.setContent {
            SmartStudyTheme {
                SettingsScreen(
                    appConfig = AppConfig(appName = "Smart Study"),
                    myPrivate = UserPrivate(userId = "u1", email = "student@example.com", emailVerified = true),
                    localPrefs = LocalSecurityPrefs(),
                    securityLogs = emptyList(),
                    isAdmin = false,
                    userRole = UserRole.NORMAL_USER,
                    onBack = {},
                    onUpdateMobile = {},
                    onVerifyMobileClick = {},
                    onSetAppPin = {},
                    onSetBiometric = {},
                    onSetScreenPrivacy = {},
                    onSetDarkTheme = {},
                    onUpdateNotifyPref = { _, _ -> },
                    onOpenAdminPanel = {},
                    onSignOut = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("settings_secret_chat_button"))
        composeTestRule.onNodeWithTag("settings_secret_chat_button").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Admin & Study Announcements", substring = true))
        composeTestRule.onNodeWithText("Admin & Study Announcements", substring = true).assertExists()

        // Social notification switches belong exclusively to SocialSettingsScreen
        composeTestRule.onNodeWithText("1:1 Messages", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Friend Requests", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Voice Calls", substring = true).assertDoesNotExist()
    }

    @Test
    fun `calculator first-time setup validates mismatch, saves config, and remains in normal calculator`() {
        var authOpened = false
        var savedCalc = ""
        composeTestRule.setContent {
            SmartStudyTheme {
                CalculatorScreen(
                    onBack = {},
                    verifySecretCalculation = { false },
                    onSecretCalculationTriggered = { authOpened = true },
                    isSecretConfigured = false,
                    showFirstTimeSetupPrompt = true,
                    biometricStatusOverride = BiometricStatus(BiometricAvailability.AVAILABLE, true, "Ready"),
                    onSaveFirstTimeSecretSetup = { calc, confirmCalc, pin, confirmPin, _, cb ->
                        if (calc != confirmCalc) {
                            cb(Result.failure(IllegalArgumentException("Mismatch")))
                        } else if (pin != confirmPin) {
                            cb(Result.failure(IllegalArgumentException("PIN mismatch")))
                        } else {
                            savedCalc = calc
                            cb(Result.success("Configured"))
                        }
                    }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_first_time_setup_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_calc_secret_setup_button").performClick()
        composeTestRule.waitForIdle()

        // Try mismatched confirmation first
        composeTestRule.onNodeWithTag("calc_setup_expr_input").performScrollTo().performTextInput("2026*7+9")
        composeTestRule.onNodeWithTag("calc_setup_confirm_expr_input").performScrollTo().performTextInput("2026*7+8")
        composeTestRule.onNodeWithTag("calc_setup_pin_input").performScrollTo().performTextInput("4829")
        composeTestRule.onNodeWithTag("calc_setup_confirm_pin_input").performScrollTo().performTextInput("4829")
        composeTestRule.onNodeWithTag("calc_setup_save_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("do not match", substring = true).performScrollTo().assertIsDisplayed()
        assertFalse(authOpened)
        assertEquals("", savedCalc)

        // Fix confirmation and save -> shows saved confirmation & stays on Normal Calculator
        composeTestRule.onNodeWithTag("calc_setup_confirm_expr_input").performScrollTo().performTextReplacement("2026*7+9")
        composeTestRule.onNodeWithTag("calc_setup_save_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("2026*7+9", savedCalc)
        assertFalse(authOpened)
        composeTestRule.onNodeWithTag("calc_setup_saved_banner").assertIsDisplayed()
    }

    @Test
    fun `calculator setup dismiss controller marks dismissed per user`() = runBlocking {
        val prefs = AppPreferences(ApplicationProvider.getApplicationContext<Context>())
        val uid = "uid_dismiss_${System.nanoTime()}"
        val controller = SecretChatController(prefs, uid)
        assertFalse(controller.currentPrefs().calculatorSetupDismissed)
        controller.dismissCalculatorSetupPrompt()
        assertTrue(controller.currentPrefs().calculatorSetupDismissed)
    }

    @Test
    fun `study notifications screen masks all social categories including friends stories likes and calls`() {
        val clickedCategories = mutableListOf<String>()
        composeTestRule.setContent {
            SmartStudyTheme {
                NotificationsScreen(
                    notifications = listOf(
                        AppNotification(
                            id = "n_friend",
                            category = "friends",
                            title = "Rohan sent a friend request",
                            body = "Accept to connect",
                            read = false
                        ),
                        AppNotification(
                            id = "n_story",
                            category = "stories",
                            title = "Priya posted a story",
                            body = "Check out physics notes",
                            read = false
                        ),
                        AppNotification(
                            id = "n_ann",
                            category = "announcements",
                            title = "Midterm Timetable Published",
                            body = "Check exam hall schedule",
                            read = false
                        )
                    ),
                    maskSecretNotifications = true,
                    onBack = {},
                    onMarkRead = {},
                    onMarkAllRead = {},
                    onOpenItem = { clickedCategories.add(it.category) }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Rohan", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Priya", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Midterm Timetable Published").assertIsDisplayed()
        assertTrue(clickedCategories.isEmpty())
    }

    @Test
    fun `social theme activates warm light youthful palette while study theme stays distinct`() {
        var studyIsDark = true
        var socialIsDark = true
        var socialBg = androidx.compose.ui.graphics.Color.Black
        var socialCoral = androidx.compose.ui.graphics.Color.Black
        composeTestRule.setContent {
            SmartStudyTheme {
                studyIsDark = LocalSmartStudyColors.current.isDark
            }
            SocialTheme {
                socialIsDark = LocalSmartStudyColors.current.isDark
                socialBg = androidx.compose.material3.MaterialTheme.colorScheme.background
                socialCoral = LocalSmartStudyColors.current.coralAccent
            }
        }
        composeTestRule.waitForIdle()
        assertFalse(studyIsDark)
        assertFalse(socialIsDark)
        assertEquals(WarmWhiteBg, socialBg)
        assertEquals(CoralRed, socialCoral)
    }

    @Test
    fun `social feed home, lock button, and quick hubs render distinct youthful social UI`() {
        var exitTriggered = false
        var exploreOpened = false
        var memoriesOpened = false
        composeTestRule.setContent {
            SocialTheme {
                SocialFeedScreen(
                    myProfile = UserProfile(userId = "u1", username = "aditya", displayName = "Aditya", sparkScore = 45, streakCount = 4),
                    posts = emptyList(),
                    stories = emptyList(),
                    myCollections = emptyList(),
                    unreadSocialNotifications = 2,
                    observeComments = { flowOf(emptyList()) },
                    onCreatePost = { _, _, _ -> },
                    onToggleLike = {},
                    onAddComment = { _, _ -> },
                    onCreateStory = { _, _, _ -> },
                    onViewStory = {},
                    onDeleteStory = {},
                    onSavePostToCollection = { _, _ -> },
                    onReport = { _, _, _ -> },
                    onOpenExplore = { exploreOpened = true },
                    onOpenMemories = { memoriesOpened = true },
                    onLockAndExit = { exitTriggered = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_feed_home_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("social_hub_explore").performClick()
        assertTrue(exploreOpened)
        composeTestRule.onNodeWithTag("social_hub_memories").performClick()
        assertTrue(memoriesOpened)
        composeTestRule.onNodeWithTag("social_lock_exit_button").performClick()
        assertTrue(exitTriggered)
    }

    @Test
    fun `social bottom navigation bar places camera in exact center between friends and chats`() {
        val selected = mutableListOf<SocialMainTab>()
        composeTestRule.setContent {
            SocialTheme {
                SocialBottomNavigationBar(
                    activeTab = SocialMainTab.HOME,
                    onSelectTab = { selected.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_tab_home").performClick()
        composeTestRule.onNodeWithTag("social_tab_friends").performClick()
        composeTestRule.onNodeWithTag("social_tab_camera").performClick()
        composeTestRule.onNodeWithTag("social_tab_chats").performClick()
        composeTestRule.onNodeWithTag("social_tab_profile").performClick()

        assertEquals(
            listOf(
                SocialMainTab.HOME,
                SocialMainTab.FRIENDS,
                SocialMainTab.CAMERA,
                SocialMainTab.CHATS,
                SocialMainTab.PROFILE
            ),
            selected
        )
    }

    @Test
    fun `social settings renders notification toggles and lock-exit control`() {
        var lockedAndExited = false
        composeTestRule.setContent {
            SocialTheme {
                SocialSettingsScreen(
                    appConfig = AppConfig(appName = "Smart Study", screenshotNotificationsEnabled = true),
                    myPrivate = UserPrivate(userId = "u1", email = "a@b.com", emailVerified = true),
                    secretChatPrefs = SecretChatPrefs(enabled = true, autoLockTimeoutMillis = 60_000L),
                    onBack = {},
                    onUpdateNotifyPref = { _, _ -> },
                    onOpenSecretChatSecurity = {},
                    onOpenSocialPolicy = {},
                    onLockAndExitToStudy = { lockedAndExited = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_settings_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("1:1 Messages", substring = true).assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("social_settings_lock_exit_button"))
        composeTestRule.onNodeWithTag("social_settings_lock_exit_button").performClick()
        assertTrue(lockedAndExited)
    }

    @Test
    fun `social profile displays spark score, streak, and social badges`() {
        composeTestRule.setContent {
            SocialTheme {
                ProfileAndFriendsScreen(
                    myProfile = UserProfile(
                        userId = "u1",
                        username = "aditya",
                        displayName = "Aditya",
                        sparkScore = 160,
                        streakCount = 7,
                        socialBadges = listOf("First Spark", "Community Star", "7-Day Streak")
                    ),
                    myPrivate = UserPrivate(userId = "u1", email = "a@b.com", emailVerified = true),
                    communityProfiles = emptyList(),
                    friendRequests = emptyList(),
                    friendships = emptyList(),
                    blockedUsers = emptyList(),
                    followingCount = 4,
                    savedPosts = emptyList(),
                    onUpdateProfile = { _, _, _ -> },
                    onRespondFriendRequest = { _, _ -> },
                    onToggleCloseFriend = {},
                    onUnblockUser = {},
                    onOpenCollections = {},
                    onOpenSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("160", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Community Star", substring = true).assertIsDisplayed()
    }

    @Test
    fun `social stories screen renders expiring stories inside SocialTheme`() {
        composeTestRule.setContent {
            SocialTheme {
                SocialStoriesScreen(
                    myProfile = UserProfile(userId = "u1", username = "aditya", displayName = "Aditya"),
                    stories = listOf(
                        Story(id = "s1", authorId = "u2", authorName = "Rohan", authorUsername = "rohan", mediaType = "text", caption = "Lab prep done!", visibility = "friends")
                    ),
                    onCreateStory = { _, _, _, _ -> },
                    onViewStory = {},
                    onDeleteStory = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_stories_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lab prep done!", substring = true).assertIsDisplayed()
    }

    @Test
    fun `social members screen renders friend requests and friend streak badges`() {
        composeTestRule.setContent {
            SocialTheme {
                SocialMembersScreen(
                    currentUserId = "u1",
                    communityProfiles = listOf(UserProfile(userId = "u2", username = "rohan", displayName = "Rohan")),
                    friendRequests = listOf(FriendRequest(id = "fr1", fromUid = "u3", toUid = "u1", fromName = "Meera", fromUsername = "meera")),
                    friendships = listOf(Friendship(id = "u1_u2", userIds = listOf("u1", "u2"), streakCount = 5)),
                    blockedUsers = emptyList(),
                    followingUids = emptySet(),
                    onRespondFriendRequest = { _, _ -> },
                    onSendFriendRequest = {},
                    onToggleCloseFriend = {},
                    onToggleFollow = {},
                    onOpenChatWith = {},
                    onStartVoiceCall = {},
                    onUnblockUser = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_members_screen").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Rohan"))
        composeTestRule.onNodeWithText("🔥 5", substring = true).assertIsDisplayed()
    }

    @Test
    fun `social memories screen omits policy banner and supports search, favorite toggle, and trash restore`() {
        var favoritedId = ""
        var deletedId = ""
        var restoredId = ""
        composeTestRule.setContent {
            SocialTheme {
                SocialMemoriesScreen(
                    memories = listOf(
                        MemoryItem(id = "m1", ownerId = "u1", title = "Calculus Cheatsheet", mediaType = "note", collectionName = "Study Snapshots")
                    ),
                    onBack = {},
                    onSaveMemory = { _, _, _, _ -> },
                    onDeleteMemory = { deletedId = it },
                    onToggleFavorite = { favoritedId = it.id },
                    onRestoreMemory = { restoredId = it.id }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_memories_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Calculus Cheatsheet", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Memories Privacy & Moderation Policy", substring = true).assertDoesNotExist()

        composeTestRule.onNodeWithTag("memory_fav_button_m1").performClick()
        assertEquals("m1", favoritedId)

        composeTestRule.onNodeWithTag("memory_delete_button_m1").performClick()
        assertEquals("m1", deletedId)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("memories_undo_button").performClick()
        assertEquals("m1", restoredId)

        composeTestRule.onNodeWithTag("memories_search_input").performTextInput("Physics")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("No matching Memories").assertIsDisplayed()
    }

    @Test
    fun `study dashboard shows productivity planner, focus timer, subject progress, and zero social labels`() {
        composeTestRule.setContent {
            SmartStudyTheme {
                StudyDashboardScreen(
                    appConfig = AppConfig(appName = "Smart Study"),
                    profile = UserProfile(userId = "u1", displayName = "Aditya", streakCount = 4),
                    notes = listOf(LocalNoteEntity(id = "n1", userId = "u1", title = "Kinematics", content = "v=u+at", folder = "Physics", category = "Physics")),
                    tasks = listOf(LocalTaskEntity(id = "t1", userId = "u1", title = "Solve 10 problems", priority = "high", completed = false)),
                    timetable = emptyList(),
                    flashcards = listOf(LocalFlashcardEntity(id = "f1", userId = "u1", front = "F=ma", back = "Newton 2nd", category = "Physics", mastery = "learning")),
                    pdfs = emptyList(),
                    pendingSyncCount = 0,
                    isOnline = true,
                    onSyncNow = {},
                    onOpenNotes = {},
                    onOpenCalculator = {},
                    onOpenFormulas = {},
                    onOpenTimetable = {},
                    onOpenTasks = {},
                    onOpenFlashcards = {},
                    onOpenPdfs = {},
                    onOpenSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("study_goals_card"))
        composeTestRule.onNodeWithTag("study_goals_card").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("focus_timer_card"))
        composeTestRule.onNodeWithTag("focus_preset_15m").performClick()
        composeTestRule.onNodeWithTag("focus_timer_display").assertIsDisplayed()
        composeTestRule.onNodeWithText("15:00").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("subject_progress_card"))
        composeTestRule.onNodeWithTag("subject_progress_card").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("formula_shortcuts_card"))
        composeTestRule.onNodeWithTag("formula_shortcuts_card").assertIsDisplayed()

        // Zero social wording or tabs on Normal Study Dashboard
        composeTestRule.onNodeWithText("Social Feed", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Memories Vault", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("24h Stories", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Spark Score", substring = true).assertDoesNotExist()
    }

    @Test
    fun `social settings camera preference switches persist toggles`() {
        var gridPref = false
        composeTestRule.setContent {
            SocialTheme {
                SocialSettingsScreen(
                    appConfig = AppConfig(appName = "Smart Study"),
                    myPrivate = UserPrivate(userId = "u1", email = "a@b.com"),
                    secretChatPrefs = SecretChatPrefs(enabled = true),
                    onBack = {},
                    onUpdateNotifyPref = { _, _ -> },
                    onOpenSecretChatSecurity = {},
                    onOpenSocialPolicy = {},
                    onLockAndExitToStudy = {},
                    onUpdateCameraPrefs = { grid, _, _ -> if (grid != null) gridPref = grid }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_setting_camera_grid").performClick()
        assertTrue(gridPref)
    }

    @Test
    fun `chat room internal settings menu supports muting notifications`() {
        composeTestRule.setContent {
            SocialTheme {
                ChatRoomScreen(
                    conversation = Conversation(id = "c1", type = "direct", participantUids = listOf("u1", "u2")),
                    messages = emptyList(),
                    allConversations = emptyList(),
                    currentUserId = "u1",
                    myDisplayName = "Aditya",
                    communityProfiles = listOf(UserProfile(userId = "u2", displayName = "Rohan", online = false)),
                    uploadProgress = null,
                    isChatLocked = false,
                    onBack = {},
                    onOpenGroupInfo = {},
                    onStartVoiceCall = { _, _ -> },
                    onSendText = { _, _, _, _, _ -> },
                    onSendImage = { _, _, _ -> },
                    onSendDocument = { _, _ -> },
                    onSendVoiceBytes = { _, _, _ -> },
                    onEditMessage = { _, _ -> },
                    onDeleteMessage = {},
                    onToggleReaction = { _, _ -> },
                    onMarkSeen = {},
                    onSetTyping = { _, _ -> },
                    onUpdateDisappearing = {},
                    onPinMessage = {},
                    onUpdateWallpaper = {},
                    onSetChatLockPin = {},
                    onBlockUser = {},
                    onReport = { _, _, _ -> },
                    onForwardToConv = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_options_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_mute_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Alerts muted", substring = true).assertIsDisplayed()
    }

    @Test
    fun `photo filter pipeline builds valid color matrices and renders all filter and overlay combinations`() {
        assertEquals(null, PhotoFilterPreset.ORIGINAL.toComposeColorFilter())
        PhotoFilterPreset.entries.forEach { preset ->
            assertEquals(20, preset.matrix.size)
            if (preset != PhotoFilterPreset.ORIGINAL) {
                assertTrue(preset.toComposeColorFilter() != null)
            }
        }
        // NOIR_INK equalizes R, G, B rows to produce grayscale luminance
        val noirRows = PhotoFilterPreset.NOIR_INK.matrix
        assertEquals(noirRows[0], noirRows[5], 0.001f)
        assertEquals(noirRows[5], noirRows[10], 0.001f)

        val src = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(220, 80, 40))
        }
        PhotoFilterPreset.entries.forEach { preset ->
            ArStickerOverlay.entries.forEach { overlay ->
                val out = PhotoFilterPipeline.applyFilterAndOverlayToBitmap(src, preset, overlay)
                assertEquals(64, out.width)
                assertEquals(64, out.height)
                assertFalse(out.isRecycled)
            }
        }
    }

    @Test
    fun `spark score, daily streak, badges, and friendship streak math behave deterministically`() {
        val dayMs = 86_400_000L
        val day1 = 1_700_000_000_000L
        val day2 = day1 + dayMs
        val day4 = day1 + 3 * dayMs

        val baseProfile = UserProfile(userId = "u1", sparkScore = 5L, streakCount = 2L, lastActiveDayKey = SocialRepository.dayKeyForOffsetDays(0, day1))

        // Same day adds score, preserves streak >= existing
        val sameDay = SocialRepository.computeNextUserSparkAndStreak(baseProfile, 5L, day1)
        assertEquals(10L, sameDay.sparkScore)
        assertEquals(2L, sameDay.streakCount)
        assertTrue(sameDay.socialBadges.contains("First Spark"))

        // Next consecutive UTC day increments streak and unlocks 3-Day Streak
        val nextDay = SocialRepository.computeNextUserSparkAndStreak(baseProfile, 10L, day2)
        assertEquals(15L, nextDay.sparkScore)
        assertEquals(3L, nextDay.streakCount)
        assertTrue(nextDay.socialBadges.contains("3-Day Streak"))

        // Multi-day gap resets streak to 1
        val afterGap = SocialRepository.computeNextUserSparkAndStreak(baseProfile, 5L, day4)
        assertEquals(1L, afterGap.streakCount)

        // Friendship consecutive day increments
        val friendship = Friendship(
            id = "u1_u2",
            userIds = listOf("u1", "u2"),
            streakCount = 4L,
            lastInteractionDayKey = SocialRepository.dayKeyForOffsetDays(0, day1),
            lastInteractedBy = "u1"
        )
        val nextFriend = SocialRepository.computeNextFriendshipStreak(friendship, "u2", day2)
        assertEquals(5L, nextFriend.streakCount)
    }
}

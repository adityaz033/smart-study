package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalSecurityPrefs
import com.example.data.model.AppConfig
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.MemoryItem
import com.example.data.model.UserPrivate
import com.example.data.model.UserProfile
import com.example.data.remote.INITIAL_SUPER_ADMIN_EMAIL
import com.example.data.remote.UserRole
import com.example.ui.admin.AdminPanelScreen
import com.example.ui.auth.AuthGateScreen
import com.example.ui.auth.CommunityRegistrationScreen
import com.example.ui.messaging.ChatRoomScreen
import com.example.ui.messaging.formatScreenshotNotice
import com.example.ui.navigation.AdminRouteAccessGate
import com.example.ui.social.AboutSmartStudyScreen
import com.example.ui.social.InviteFriendsScreen
import com.example.ui.social.SOCIAL_EXPERIENCE_POLICY_SECTIONS
import com.example.ui.social.SOCIAL_EXPERIENCE_POLICY_VERSION
import com.example.ui.social.SettingsScreen
import com.example.ui.social.SocialExperiencePolicyScreen
import com.example.ui.social.hasAcceptedSocialPolicy
import com.example.ui.study.CalculatorScreen
import com.example.ui.study.StudyDashboardScreen
import com.example.ui.theme.SmartStudyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name string matches Smart Study and defaults to light mode`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Smart Study", appName)
        assertEquals(false, LocalSecurityPrefs().darkTheme)
    }

    @Test
    fun `auth gate navigates through Welcome, Login, and Recovery stages`() {
        composeTestRule.setContent {
            SmartStudyTheme {
                AuthGateScreen(
                    appConfig = AppConfig(appName = "Smart Study"),
                    onAuthSuccess = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("welcome_create_account_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_sign_in_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("login_username_hint_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("forgot_password_info_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("recovery_return_login_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `registration consent checkbox starts unchecked and gates activation`() {
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                CommunityRegistrationScreen(
                    appConfig = AppConfig(appName = "Smart Study"),
                    isSubmitting = false,
                    bannerMessage = null,
                    onCheckUsername = { _, cb -> cb(true, "Available") },
                    onRegister = { _, _, _, _, _, _, _ -> },
                    onSignOut = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("privacy_consent_checkbox").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("activate_account_button").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun `study dashboard exposes notifications bell and hides all Secret Chat or Vault shortcuts`() {
        var notificationsOpened = false
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                StudyDashboardScreen(
                    appConfig = AppConfig(appName = "Smart Study"),
                    profile = UserProfile(userId = "u1", displayName = "Aditya"),
                    notes = emptyList(),
                    tasks = emptyList(),
                    timetable = emptyList(),
                    flashcards = emptyList(),
                    pdfs = emptyList(),
                    pendingSyncCount = 0,
                    isOnline = true,
                    unreadNotificationsCount = 3,
                    onSyncNow = {},
                    onOpenNotifications = { notificationsOpened = true },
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
        composeTestRule.onNodeWithTag("dashboard_notifications_button").performClick()
        assertTrue(notificationsOpened)
        composeTestRule.onNodeWithTag("tile_vault_messaging").assertDoesNotExist()
        composeTestRule.onNodeWithText("Study Vault", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Secret Chat", substring = true).assertDoesNotExist()
    }

    @Test
    fun `calculator screen evaluates expression, renders result, and records history`() {
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                CalculatorScreen(
                    onBack = {},
                    verifySecretCalculation = { false },
                    onSecretCalculationTriggered = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_vault_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("sci_expr_input").performTextInput("2+3*4")
        composeTestRule.onNodeWithTag("sci_eval_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("math_result_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("math_result_text", useUnmergedTree = true).assertTextContains("14", substring = true)
        composeTestRule.onNodeWithTag("calc_history_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `about screen displays official creator credit and clickable Instagram link`() {
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                AboutSmartStudyScreen(
                    appConfig = AppConfig(appName = "CustomName"),
                    onBack = {},
                    onOpenInvite = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Aditya Zingade", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("creator_instagram_link").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("@its_adi_x03", substring = true).assertIsDisplayed()
    }

    @Test
    fun `invite screen displays share sheet, whatsapp, copy link, and apk actions`() {
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                InviteFriendsScreen(
                    appConfig = AppConfig(appName = "Smart Study"),
                    username = "aditya_z",
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("invite_share_sheet_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("invite_whatsapp_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("invite_copy_link_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("invite_list").performScrollToNode(hasTestTag("share_local_apk_button"))
        composeTestRule.onNodeWithTag("share_local_apk_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `unauthorized normal user navigating to AdminRouteAccessGate is blocked and redirected`() {
        var unauthorizedTriggered = false
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                AdminRouteAccessGate(
                    userRole = UserRole.NORMAL_USER,
                    onUnauthorizedAttempt = { unauthorizedTriggered = true }
                ) {
                    AdminPanelScreen(
                        appConfig = AppConfig(appName = "Smart Study"),
                        profiles = emptyList(),
                        usersPrivate = emptyList(),
                        conversations = emptyList(),
                        reports = emptyList(),
                        adminLogs = emptyList(),
                        securityLogs = emptyList(),
                        onBack = {},
                        onInspectConversation = { _, _ -> },
                        onSetUserStatus = { _, _ -> },
                        onInitiateUserReset = {},
                        onUpdateReport = { _, _, _ -> },
                        onSaveConfig = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        assertTrue(unauthorizedTriggered)
        composeTestRule.onNodeWithTag("unauthorized_admin_access_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_dashboard_root").assertDoesNotExist()
    }

    @Test
    fun `verified Super Admin renders AdminPanelScreen with Groups, Users, and Notifications tabs`() {
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                AdminRouteAccessGate(
                    userRole = UserRole.SUPER_ADMIN,
                    onUnauthorizedAttempt = {}
                ) {
                    AdminPanelScreen(
                        appConfig = AppConfig(appName = "Smart Study", latestVersionName = "1.0"),
                        profiles = listOf(
                            UserProfile(userId = "u1", username = "aditya", displayName = "Aditya", accountStatus = "active"),
                            UserProfile(userId = "u2", username = "student_b", displayName = "Student B", accountStatus = "active")
                        ),
                        usersPrivate = listOf(
                            UserPrivate(userId = "u1", email = INITIAL_SUPER_ADMIN_EMAIL, emailVerified = true, privacyConsentAccepted = true)
                        ),
                        conversations = listOf(
                            Conversation(id = "grp_1", type = "group", title = "Physics Doubt Group", participantUids = listOf("u1", "u2"), adminUids = listOf("u1"))
                        ),
                        reports = emptyList(),
                        adminLogs = emptyList(),
                        securityLogs = emptyList(),
                        userRole = UserRole.SUPER_ADMIN,
                        adminEmail = INITIAL_SUPER_ADMIN_EMAIL,
                        onBack = {},
                        onInspectConversation = { _, _ -> },
                        onSetUserStatus = { _, _ -> },
                        onInitiateUserReset = {},
                        onUpdateReport = { _, _, _ -> },
                        onSaveConfig = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_dashboard_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_role_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("Verified Super Admin", substring = true).assertIsDisplayed()

        // Switch to Users tab and verify search input
        composeTestRule.onNodeWithTag("admin_tab_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_user_search_input").assertIsDisplayed()

        // Switch to Groups tab and verify group appears
        composeTestRule.onNodeWithTag("admin_tab_2").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Physics Doubt Group", substring = true).assertIsDisplayed()

        // Switch to Notifications tab (index 6) and verify custom notification inputs
        composeTestRule.onNodeWithTag("admin_tabs_row").performScrollToIndex(6)
        composeTestRule.onNodeWithTag("admin_tab_6").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_custom_notif_title_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_send_notif_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `settings screen hides Admin Panel entry for NORMAL_USER`() {
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                SettingsScreen(
                    appConfig = AppConfig(appName = "Smart Study"),
                    myPrivate = UserPrivate(userId = "u2", email = "second@gmail.com", emailVerified = true),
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
        composeTestRule.onNodeWithTag("open_admin_panel_card").assertDoesNotExist()
        composeTestRule.onNodeWithText("NORMAL_USER", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_social_policy_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `social experience policy covers all 14 sections and requires renewed consent on version bump`() {
        assertEquals(14, SOCIAL_EXPERIENCE_POLICY_SECTIONS.size)
        assertEquals((1..14).toList(), SOCIAL_EXPERIENCE_POLICY_SECTIONS.map { it.number })

        val acceptedOld = UserPrivate(
            userId = "u1",
            socialTermsVersionAccepted = "2026.12.0",
            socialTermsAcceptedAtMillis = 1_700_000_000_000L
        )
        assertFalse(hasAcceptedSocialPolicy("2026.12.0", acceptedOld, SOCIAL_EXPERIENCE_POLICY_VERSION))
        assertTrue(hasAcceptedSocialPolicy(SOCIAL_EXPERIENCE_POLICY_VERSION, acceptedOld, SOCIAL_EXPERIENCE_POLICY_VERSION))
        assertTrue(
            hasAcceptedSocialPolicy(
                "",
                acceptedOld.copy(socialTermsVersionAccepted = SOCIAL_EXPERIENCE_POLICY_VERSION),
                SOCIAL_EXPERIENCE_POLICY_VERSION
            )
        )

        var agreed = false
        var declined = false
        composeTestRule.setContent {
            SmartStudyTheme {
                SocialExperiencePolicyScreen(
                    requiredVersion = "2026.12.2",
                    requiresConsent = true,
                    previouslyAcceptedVersion = "2026.12.0",
                    screenshotNotificationsEnabled = true,
                    onAgree = { agreed = true },
                    onDeclineOrBack = { declined = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("social_policy_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("social_policy_section_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("social_policy_decline_button").performClick()
        assertTrue(declined)
        composeTestRule.onNodeWithTag("social_policy_agree_button").performClick()
        assertTrue(agreed)
    }

    @Test
    fun `screenshot notice formatting and chat room system alert pill render transparently`() {
        assertEquals("@aditya_z took a screenshot.", formatScreenshotNotice("aditya_z", "Aditya"))
        assertEquals("Aditya took a screenshot.", formatScreenshotNotice("", "Aditya"))

        composeTestRule.setContent {
            SmartStudyTheme {
                ChatRoomScreen(
                    conversation = Conversation(
                        id = "conv_1",
                        type = "direct",
                        participantUids = listOf("u1", "u2"),
                        wallpaperTheme = "warm_cream"
                    ),
                    messages = listOf(
                        ChatMessage(
                            id = "m_ss",
                            conversationId = "conv_1",
                            participantUids = listOf("u1", "u2"),
                            senderId = "u2",
                            senderName = "Rohan",
                            type = "screenshot_notice",
                            text = "@rohan took a screenshot."
                        )
                    ),
                    allConversations = emptyList(),
                    currentUserId = "u1",
                    myDisplayName = "Aditya",
                    myUsername = "aditya_z",
                    communityProfiles = listOf(UserProfile(userId = "u2", username = "rohan", displayName = "Rohan")),
                    uploadProgress = null,
                    isChatLocked = false,
                    screenshotNotificationsEnabled = true,
                    isScreenPrivacyBlockingCapture = false,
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
        composeTestRule.onNodeWithTag("chat_screenshot_policy_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("@rohan took a screenshot.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `super admin panel exposes Memories Review tab and Screenshot Notifications config toggle`() {
        var inspectTriggered = false
        composeTestRule.setContent {
            SmartStudyTheme {
                AdminPanelScreen(
                    appConfig = AppConfig(appName = "Smart Study", requiredTermsVersion = SOCIAL_EXPERIENCE_POLICY_VERSION, screenshotNotificationsEnabled = true),
                    profiles = listOf(UserProfile(userId = "u1", username = "aditya", displayName = "Aditya")),
                    usersPrivate = emptyList(),
                    conversations = emptyList(),
                    reports = emptyList(),
                    adminLogs = emptyList(),
                    securityLogs = emptyList(),
                    userRole = UserRole.SUPER_ADMIN,
                    adminEmail = INITIAL_SUPER_ADMIN_EMAIL,
                    onBack = {},
                    onInspectConversation = { _, _ -> },
                    onInspectMemories = { _, cb ->
                        inspectTriggered = true
                        cb(listOf(MemoryItem(id = "mem1", ownerId = "u2", ownerUsername = "rohan", ownerDisplayName = "Rohan", title = "Study Board", mediaType = "note", collectionName = "Personal", moderationStatus = "active")))
                    },
                    onSetUserStatus = { _, _ -> },
                    onInitiateUserReset = {},
                    onUpdateReport = { _, _, _ -> },
                    onSaveConfig = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_tabs_row").performScrollToIndex(4)
        composeTestRule.onNodeWithTag("admin_tab_4").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_inspect_memories_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(inspectTriggered)
        composeTestRule.onNodeWithText("Study Board", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("admin_tabs_row").performScrollToIndex(8)
        composeTestRule.onNodeWithTag("admin_tab_8").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_screenshot_alerts_switch").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_terms_version_input").performScrollTo().assertIsDisplayed()
    }
}


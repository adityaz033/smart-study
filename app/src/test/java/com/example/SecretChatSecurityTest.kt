package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppPreferences
import com.example.data.local.BiometricAvailability
import com.example.data.local.BiometricStatus
import com.example.data.local.CryptoKeyManager
import com.example.data.local.SecretChatPolicy
import com.example.data.local.SecretChatPrefs
import com.example.data.model.AppNotification
import com.example.data.model.CallSession
import com.example.data.model.Conversation
import com.example.data.model.MemoryItem
import com.example.data.model.UserProfile
import com.example.notifications.NotificationPrivacyFormatter
import com.example.ui.messaging.ChatListScreen
import com.example.ui.messaging.SecretChatAuthScreen
import com.example.ui.navigation.NotificationsScreen
import com.example.ui.navigation.SecretChatAccessGate
import com.example.ui.social.SecretChatSettingsScreen
import com.example.ui.study.CalculatorScreen
import com.example.ui.study.NotesScreen
import com.example.ui.theme.SmartStudyTheme
import com.example.ui.viewmodel.SecretAuthResult
import com.example.ui.viewmodel.SecretChatController
import com.example.ui.viewmodel.SecretChatSessionState
import kotlinx.coroutines.runBlocking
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
class SecretChatSecurityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun newPrefs(): AppPreferences =
        AppPreferences(ApplicationProvider.getApplicationContext<Context>())

    // Scenario 1, 2, 3, 4: Normal calculator operations, Valid & Invalid secret calculations, Accidental activation prevention
    @Test
    fun `scenario 1-4 calculator normal math vs deliberate secret trigger vs accidental prevention`() = runBlocking {
        val prefsStore = newPrefs()
        val uid = "user_calc_${System.nanoTime()}"
        var now = 1_000_000L
        val controller = SecretChatController(prefsStore, uid, clock = { now })

        // Scenario 4: Accidental activation prevention rejects tiny/trivial sums & plain numbers while allowing ordinary math expressions
        assertTrue(SecretChatPolicy.validateSecretCalculation("1+1").isFailure)
        assertTrue(SecretChatPolicy.validateSecretCalculation("2+2").isFailure)
        assertTrue(SecretChatPolicy.validateSecretCalculation("10*5").isFailure)
        assertTrue(SecretChatPolicy.validateSecretCalculation("111111").isFailure)
        assertTrue(SecretChatPolicy.validateSecretCalculation("12+34").isSuccess)
        assertTrue(SecretChatPolicy.validateSecretCalculation("2026+1").isSuccess)
        assertTrue(SecretChatPolicy.validateSecretCalculation("2026*7+9").isSuccess)

        // 4-6 digit PIN validation + non-blocking weak PIN warnings
        assertTrue(SecretChatPolicy.validateSecretPin("123").isFailure)
        assertTrue(SecretChatPolicy.validateSecretPin("0000").isSuccess)
        assertTrue(SecretChatPolicy.validateSecretPin("482910").isSuccess)
        assertTrue(SecretChatPolicy.evaluatePinWarning("0000") != null)
        assertTrue(SecretChatPolicy.evaluatePinWarning("1234") != null)
        assertEquals(null, SecretChatPolicy.evaluatePinWarning("4829"))

        val setup = controller.setupInitialSecretChat(
            secretCalculation = "2026 * 7 + 9",
            pin = "4829",
            confirmPin = "4829",
            enablePin = true,
            enableBiometric = true,
            preferredMethod = SecretChatPrefs.AUTH_METHOD_BIOMETRIC,
            autoLockMillis = 0L,
            notificationPrivacy = true,
            recoveryQuestion = SecretChatPolicy.RECOVERY_QUESTIONS.first(),
            recoveryAnswer = "Euler",
            recoveryConfirm = "Euler"
        )
        assertTrue(setup.isSuccess)
        val savedPrefs = controller.currentPrefs()
        assertFalse(savedPrefs.secretCalcHash.contains("2026"))

        var authTriggeredCount = 0
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                CalculatorScreen(
                    onBack = {},
                    verifySecretCalculation = { expr -> controller.verifySecretCalculation(expr, savedPrefs) },
                    onSecretCalculationTriggered = { authTriggeredCount++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Scenario 1 & 4: Ordinary calculation works normally and does not trigger Secret Chat
        composeTestRule.onNodeWithTag("sci_expr_input").performTextInput("sin(30)+10")
        composeTestRule.onNodeWithTag("sci_eval_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("math_result_text", useUnmergedTree = true).assertTextContains("10.5", substring = true)
        composeTestRule.onNodeWithTag("calc_history_card").performScrollTo().assertIsDisplayed()
        assertEquals(0, authTriggeredCount)

        // Scenario 3: Invalid secret calculation evaluates normally without leaking hints or opening auth
        composeTestRule.onNodeWithTag("clear_calc_history_button").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Clear").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("sci_expr_input").performTextInput("2026*7+8")
        composeTestRule.onNodeWithTag("sci_eval_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("math_result_text", useUnmergedTree = true).assertTextContains("14190", substring = true)
        assertEquals(0, authTriggeredCount)

        // Scenario 2: Valid secret calculation opens auth flow, clears input, and keeps formula out of history
        composeTestRule.onNodeWithTag("clear_calc_history_button").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Clear").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("sci_expr_input").performTextInput("2026*7+9")
        composeTestRule.onNodeWithTag("sci_eval_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, authTriggeredCount)
        assertTrue(controller.sessionState.value.calculatorChallengePassed)
        assertFalse(controller.sessionState.value.isUnlocked) // Never skips authentication!
        composeTestRule.onNodeWithTag("calc_history_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("math_result_card").assertDoesNotExist()
    }

    // Scenario 5 & 6: Secret PIN auth, change PIN, recovery, incorrect PIN rate limiting & lockout
    @Test
    fun `scenario 5-6 pin auth, rate limit lockout, change pin, and recovery flow`() = runBlocking {
        val prefsStore = newPrefs()
        val uid = "user_pin_${System.nanoTime()}"
        var now = 2_000_000L
        val controller = SecretChatController(prefsStore, uid, clock = { now })

        controller.setupInitialSecretChat(
            secretCalculation = "99*88+7",
            pin = "7391",
            confirmPin = "7391",
            enablePin = true,
            enableBiometric = true,
            preferredMethod = SecretChatPrefs.AUTH_METHOD_PIN,
            autoLockMillis = 30_000L,
            notificationPrivacy = true,
            recoveryQuestion = "Favorite subject?",
            recoveryAnswer = "Quantum Physics",
            recoveryConfirm = "quantum physics"
        ).getOrThrow()

        // Wrong attempts 1..4
        for (i in 1..4) {
            val res = controller.authenticateWithPin("0000")
            assertTrue(res is SecretAuthResult.InvalidCredentials)
            assertFalse(controller.sessionState.value.isUnlocked)
        }
        // 5th wrong attempt triggers 30s lockout
        val lockoutRes = controller.authenticateWithPin("0000")
        assertTrue(lockoutRes is SecretAuthResult.LockedOut)
        assertEquals(30L, (lockoutRes as SecretAuthResult.LockedOut).remainingSeconds)

        // Even the correct PIN is rejected during active lockout
        val duringLockout = controller.authenticateWithPin("7391")
        assertTrue(duringLockout is SecretAuthResult.LockedOut)
        assertFalse(controller.sessionState.value.isUnlocked)

        // Advance clock past 30s lockout and unlock with valid PIN
        now += 31_000L
        val successRes = controller.authenticateWithPin("7391")
        assertEquals(SecretAuthResult.Success, successRes)
        assertTrue(controller.sessionState.value.isAuthorizedFor(uid, now))

        // Change PIN requires current PIN
        assertTrue(controller.changeSecretPin("9999", "2468", "2468").isFailure)
        assertTrue(controller.changeSecretPin("7391", "2468", "2468").isSuccess)
        assertFalse(controller.sessionState.value.isUnlocked) // Relocked on PIN rotation
        assertEquals(SecretAuthResult.Success, controller.authenticateWithPin("2468"))

        // Recovery with wrong answer fails; correct answer resets PIN
        assertTrue(controller.recoverPinWithAnswer("Biology", "5678", "5678").isFailure)
        assertTrue(controller.recoverPinWithAnswer("Quantum Physics", "5678", "5678").isSuccess)
        assertFalse(controller.sessionState.value.isUnlocked)
        assertEquals(SecretAuthResult.Success, controller.authenticateWithPin("5678"))
    }

    // Scenario 6 UI & Scenario 7-8: Biometric unavailable / invalidated fallback to Secret PIN
    @Test
    fun `scenario 7-8 biometric unavailable or invalidated displays explanation and unlocks via PIN fallback`() {
        val uid = "user_bio_ui"
        val prefs = SecretChatPrefs(
            enabled = true,
            secretCalcHash = CryptoKeyManager.hashSecret("2026*7+9"),
            secretPinHash = CryptoKeyManager.hashSecret("4829"),
            pinAuthEnabled = true,
            biometricAuthEnabled = true,
            preferredAuthMethod = SecretChatPrefs.AUTH_METHOD_BIOMETRIC,
            recoveryQuestion = "First book?",
            recoveryAnswerHash = CryptoKeyManager.hashSecret("cosmos")
        )
        var verifiedPin = ""
        val notEnrolledStatus = BiometricStatus(
            availability = BiometricAvailability.NOT_ENROLLED,
            supportsStrongCrypto = false,
            explanation = "No fingerprint or biometric is enrolled on this device. Use your Secret PIN or enroll biometrics in Android Settings."
        )

        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                SecretChatAuthScreen(
                    currentUserId = uid,
                    prefs = prefs,
                    sessionState = SecretChatSessionState(calculatorChallengePassed = true),
                    authFeedback = null,
                    biometricStatusOverride = notEnrolledStatus,
                    autoTriggerBiometric = false,
                    onBack = {},
                    onVerifyPin = { verifiedPin = it },
                    onBiometricSuccess = {},
                    onBiometricFailure = { _, _ -> },
                    onBiometricKeyInvalidated = {},
                    onRecoverPin = { _, _, _, cb -> cb(Result.success("OK")) },
                    onClearFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("secret_chat_biometric_notice").assertIsDisplayed()
        composeTestRule.onNodeWithText("No fingerprint or biometric is enrolled", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("secret_chat_biometric_button").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("secret_chat_pin_input").performTextInput("4829")
        composeTestRule.onNodeWithTag("secret_chat_unlock_button").assertIsEnabled().performClick()
        assertEquals("4829", verifiedPin)
    }

    @Test
    fun `scenario 7 biometric key invalidation locks session and requires PIN verification`() = runBlocking {
        val prefsStore = newPrefs()
        val uid = "user_bio_inv_${System.nanoTime()}"
        var now = 3_000_000L
        val controller = SecretChatController(prefsStore, uid, clock = { now })

        controller.setupInitialSecretChat(
            secretCalculation = "2026*7+9",
            pin = "4829",
            confirmPin = "4829",
            enablePin = true,
            enableBiometric = true,
            preferredMethod = SecretChatPrefs.AUTH_METHOD_BIOMETRIC,
            autoLockMillis = 0L,
            notificationPrivacy = true,
            recoveryQuestion = null,
            recoveryAnswer = null,
            recoveryConfirm = null
        ).getOrThrow()

        assertEquals(SecretAuthResult.Success, controller.authenticateWithBiometricSuccess())
        assertTrue(controller.sessionState.value.isUnlocked)

        // Biometric enrollment change invalidates Keystore key
        controller.handleBiometricKeyInvalidated()
        assertFalse(controller.sessionState.value.isUnlocked)
        assertTrue(controller.currentPrefs().biometricKeyInvalidated)
        assertTrue(controller.authenticateWithBiometricSuccess() is SecretAuthResult.Unavailable)

        // PIN authentication succeeds and clears invalidation state
        assertEquals(SecretAuthResult.Success, controller.authenticateWithPin("4829"))
        assertFalse(controller.currentPrefs().biometricKeyInvalidated)
    }

    // Scenario 9 & 10: Auto-lock, max session expiry, and app restart
    @Test
    fun `scenario 9-10 background auto-lock, 15m session expiration, and cold restart always locked`() = runBlocking {
        val prefsStore = newPrefs()
        val uid = "user_lifecycle_${System.nanoTime()}"
        var now = 10_000_000L
        val controller = SecretChatController(prefsStore, uid, clock = { now })

        controller.setupInitialSecretChat(
            secretCalculation = "2026*7+9",
            pin = "4829",
            confirmPin = "4829",
            enablePin = true,
            enableBiometric = false,
            preferredMethod = SecretChatPrefs.AUTH_METHOD_PIN,
            autoLockMillis = 0L,
            notificationPrivacy = true,
            recoveryQuestion = null,
            recoveryAnswer = null,
            recoveryConfirm = null
        ).getOrThrow()

        // Immediate auto-lock on background
        controller.authenticateWithPin("4829")
        assertTrue(controller.sessionState.value.isUnlocked)
        controller.onAppBackgrounded(0L)
        assertFalse(controller.sessionState.value.isUnlocked)

        // 30s timed auto-lock
        controller.updateAutoLockTimeout(30_000L)
        controller.authenticateWithPin("4829")
        controller.onAppBackgrounded(30_000L)
        now += 10_000L
        assertFalse(controller.checkAndEnforceTimeout(30_000L))
        assertTrue(controller.sessionState.value.isUnlocked)
        controller.onAppBackgrounded(30_000L)
        now += 30_000L
        assertTrue(controller.checkAndEnforceTimeout(30_000L))
        assertFalse(controller.sessionState.value.isUnlocked)

        // Max active session expiration (15 minutes)
        controller.authenticateWithPin("4829")
        now += SecretChatPolicy.MAX_SESSION_DURATION_MILLIS + 1L
        assertFalse(controller.sessionState.value.isAuthorizedFor(uid, now))
        assertTrue(controller.checkAndEnforceTimeout(30_000L))
        assertFalse(controller.sessionState.value.isUnlocked)

        // Scenario 10: Simulated app restart creates fresh controller with locked in-memory session, while config persists
        controller.authenticateWithPin("4829")
        assertTrue(controller.sessionState.value.isUnlocked)
        val restartedController = SecretChatController(prefsStore, uid, clock = { now })
        assertFalse(restartedController.sessionState.value.isUnlocked)
        assertFalse(restartedController.sessionState.value.calculatorChallengePassed)
        assertTrue(restartedController.currentPrefs().isConfigured)
    }

    // Scenario 11 & 12: Logout, account switching isolation, and direct route access gate
    @Test
    fun `scenario 11-12 logout, multi-user isolation, and SecretChatAccessGate blocks unauthorized routes`() = runBlocking {
        val prefsStore = newPrefs()
        val uidA = "uid_alpha_${System.nanoTime()}"
        val uidB = "uid_beta_${System.nanoTime()}"
        val ctrlA = SecretChatController(prefsStore, uidA)
        val ctrlB = SecretChatController(prefsStore, uidB)

        ctrlA.setupInitialSecretChat(
            secretCalculation = "2026*7+9",
            pin = "4829",
            confirmPin = "4829",
            enablePin = true,
            enableBiometric = false,
            preferredMethod = SecretChatPrefs.AUTH_METHOD_PIN,
            autoLockMillis = 0L,
            notificationPrivacy = true,
            recoveryQuestion = null,
            recoveryAnswer = null,
            recoveryConfirm = null
        ).getOrThrow()

        ctrlA.authenticateWithPin("4829")
        assertTrue(ctrlA.sessionState.value.isAuthorizedFor(uidA))

        // Account switch: User B does not inherit User A's config or unlocked session
        assertFalse(ctrlB.currentPrefs().isConfigured)
        assertFalse(ctrlB.sessionState.value.isUnlocked)
        assertFalse(ctrlA.sessionState.value.isAuthorizedFor(uidB))

        // Sign out clears session
        ctrlA.lockSecretChat("Signed out")
        assertFalse(ctrlA.sessionState.value.isUnlocked)

        // Direct route access gate blocks locked or wrong-UID sessions without rendering ChatListScreen
        var redirectCalled = false
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                SecretChatAccessGate(
                    currentUserId = uidB,
                    sessionState = SecretChatSessionState(unlockedUid = uidA, isUnlocked = true, sessionExpiresAtMillis = Long.MAX_VALUE),
                    onLockedOrExpired = { redirectCalled = true }
                ) {
                    ChatListScreen(
                        currentUserId = uidB,
                        conversations = emptyList(),
                        communityProfiles = emptyList(),
                        callHistory = emptyList(),
                        blockedUsers = emptyList(),
                        chatLocksMap = emptyMap(),
                        onVerifyChatPin = { _, _ -> false },
                        onBack = {},
                        onOpenConversation = {},
                        onStartDirectChat = { _, _ -> },
                        onCreateGroup = { _, _ -> },
                        onStartVoiceCall = { _, _ -> }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        assertTrue(redirectCalled)
        composeTestRule.onNodeWithTag("secret_chat_locked_gate_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("new_chat_fab").assertDoesNotExist()
    }

    // Scenario 13: Notification privacy masking & no deep-link shortcuts
    @Test
    fun `scenario 13 notification privacy masks sender and body and never deep-links to chat`() {
        val activePrivacyPrefs = SecretChatPrefs(enabled = true, notificationPrivacyEnabled = true)
        val payload = NotificationPrivacyFormatter.formatNotification(
            appName = "Smart Study",
            category = "messages",
            rawTitle = "New message from Rohan",
            rawBody = "Meet at library at 6 PM",
            remoteHidePreview = false,
            secretPrefs = activePrivacyPrefs
        )
        assertEquals("Smart Study", payload.title)
        assertFalse(payload.body.contains("Rohan"))
        assertFalse(payload.body.contains("library"))
        assertFalse(payload.allowConversationDeepLink)

        // Verify in-app NotificationsScreen also masks secret message/call items when privacy is enabled
        var clickedOpenedChat = false
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                NotificationsScreen(
                    notifications = listOf(
                        AppNotification(
                            id = "n1",
                            category = "messages",
                            title = "Rohan sent a secret message",
                            body = "Private notes attached",
                            read = false
                        )
                    ),
                    maskSecretNotifications = true,
                    onBack = {},
                    onMarkRead = {},
                    onMarkAllRead = {},
                    onOpenItem = { notif ->
                        if (notif.category == "messages") {
                            // Allowed only to mark read, never open chat route
                            clickedOpenedChat = false
                        }
                    }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Smart Study Update").assertIsDisplayed()
        composeTestRule.onNodeWithText("Activity details hidden by privacy settings").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rohan", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Private notes attached", substring = true).assertDoesNotExist()
        assertFalse(clickedOpenedChat)
    }

    // Scenario 14a: Absence of Notes lock button
    @Test
    fun `scenario 14a notes screen has no vault or secret chat button`() {
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                NotesScreen(
                    notes = emptyList(),
                    isOnline = true,
                    onBack = {},
                    onSaveNote = { _, _, _, _, _, _, _ -> },
                    onDeleteNote = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notes_vault_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("Secret Chat", substring = true).assertDoesNotExist()
    }

    // Scenario 14b: Secret Chat UI when unlocked
    @Test
    fun `scenario 14b secret chat list renders cleanly when authorized`() {
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                ChatListScreen(
                    currentUserId = "u1",
                    conversations = listOf(
                        Conversation(
                            id = "c1",
                            type = "direct",
                            participantUids = listOf("u1", "u2"),
                            lastMessageText = "Ready for calculus?"
                        )
                    ),
                    communityProfiles = listOf(UserProfile(userId = "u2", displayName = "Rohan", username = "rohan")),
                    callHistory = listOf(CallSession(id = "call1", callerId = "u1", calleeId = "u2", calleeName = "Rohan", status = "ended", durationSeconds = 42)),
                    blockedUsers = emptyList(),
                    chatLocksMap = emptyMap(),
                    onVerifyChatPin = { _, _ -> false },
                    onBack = {},
                    onOpenConversation = {},
                    onStartDirectChat = { _, _ -> },
                    onCreateGroup = { _, _ -> },
                    onStartVoiceCall = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Secret Chat").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rohan").assertIsDisplayed()
        composeTestRule.onNodeWithTag("new_chat_fab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_group_button").assertIsDisplayed()
    }

    @Test
    fun `secret chat settings renders initial setup and prevents plain text secret exposure when configured`() {
        composeTestRule.setContent {
            SmartStudyTheme(darkTheme = true) {
                SecretChatSettingsScreen(
                    prefs = SecretChatPrefs(),
                    biometricStatusOverride = BiometricStatus(BiometricAvailability.AVAILABLE, true, "Ready"),
                    onBack = {},
                    onInitialSetup = { _, _, _, _, _, _, _, _, _, _, _, cb -> cb(Result.success("Configured")) },
                    onSetEnabled = { _, _, cb -> cb(Result.success("Updated")) },
                    onUpdateSecretCalc = { _, _, cb -> cb(Result.success("Updated")) },
                    onChangePin = { _, _, _, cb -> cb(Result.success("Updated")) },
                    onUpdateAuthMethods = { _, _, _, cb -> cb(Result.success("Updated")) },
                    onUpdateAutoLock = {},
                    onUpdateNotificationPrivacy = {},
                    onConfigureRecovery = { _, _, _, _, cb -> cb(Result.success("Saved")) },
                    onResetConfig = { it() }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("setup_secret_calc_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("setup_secret_pin_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("enable_secret_chat_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `secret chat memories tab displays owner memories and moderation restriction notices`() {
        composeTestRule.setContent {
            SmartStudyTheme {
                ChatListScreen(
                    currentUserId = "u1",
                    conversations = emptyList(),
                    communityProfiles = emptyList(),
                    callHistory = emptyList(),
                    blockedUsers = emptyList(),
                    chatLocksMap = emptyMap(),
                    onVerifyChatPin = { _, _ -> false },
                    onBack = {},
                    onOpenConversation = {},
                    onStartDirectChat = { _, _ -> },
                    onCreateGroup = { _, _ -> },
                    onStartVoiceCall = { _, _ -> },
                    memories = listOf(
                        MemoryItem(
                            id = "mem_active",
                            ownerId = "u1",
                            title = "Physics Lab Snapshot",
                            caption = "Circuit diagram notes",
                            mediaType = "note",
                            collectionName = "Study Snapshots",
                            moderationStatus = "active"
                        ),
                        MemoryItem(
                            id = "mem_restricted",
                            ownerId = "u1",
                            title = "Flagged Item",
                            mediaType = "note",
                            collectionName = "Personal",
                            moderationStatus = "restricted",
                            moderationNote = "Under safety review"
                        )
                    )
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("secret_tab_memories").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Physics Lab Snapshot", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("memory_item_mem_restricted").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("RESTRICTED", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Under safety review", substring = true).assertIsDisplayed()
    }
}


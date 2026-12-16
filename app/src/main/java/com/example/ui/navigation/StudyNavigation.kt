package com.example.ui.navigation

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.local.LocalSecurityPrefs
import com.example.data.local.SecretChatPrefs
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.UserPrivate
import com.example.data.model.UserProfile
import com.example.data.remote.UserRole
import com.example.ui.admin.AdminPanelScreen
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartTopBar
import com.example.ui.messaging.SecretChatAuthScreen
import com.example.ui.social.AboutSmartStudyScreen
import com.example.ui.social.InviteFriendsScreen
import com.example.ui.social.SecretChatSettingsScreen
import com.example.ui.social.SettingsScreen
import com.example.ui.social.SocialExperiencePolicyScreen
import com.example.ui.social.effectiveRequiredPolicyVersion
import com.example.ui.social.hasAcceptedSocialPolicy
import com.example.ui.study.CalculatorScreen
import com.example.ui.study.FlashcardsScreen
import com.example.ui.study.FormulaBookScreen
import com.example.ui.study.NormalProfileScreen
import com.example.ui.study.NotesScreen
import com.example.ui.study.PdfViewerScreen
import com.example.ui.study.StudyDashboardScreen
import com.example.ui.study.TasksScreen
import com.example.ui.study.TimetableScreen
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.viewmodel.AuthAndSessionViewModel
import com.example.ui.viewmodel.CommunityViewModel
import com.example.ui.viewmodel.SecretAuthResult
import com.example.ui.viewmodel.SecretChatViewModel
import com.example.ui.viewmodel.StudyViewModel
import kotlinx.serialization.Serializable

@Serializable object StudyRoute
@Serializable object NotesRoute
@Serializable object CalculatorRoute
@Serializable object FormulasRoute
@Serializable object TimetableRoute
@Serializable object TasksRoute
@Serializable object FlashcardsRoute
@Serializable object PdfRoute
@Serializable object NormalProfileRoute
@Serializable object NotificationsRoute
@Serializable object SettingsRoute
@Serializable object SecretChatSettingsRoute
@Serializable object AboutSmartStudyRoute
@Serializable object SocialPolicyRoute
@Serializable object InviteFriendsRoute
@Serializable object SecretChatAuthRoute
@Serializable object AdminPanelRoute

fun resolveStartDestinationForRole(userRole: UserRole): Any =
    if (userRole.isAdminAccessAllowed) AdminPanelRoute else StudyRoute

/**
 * Isolated Normal Smart Study Navigation Graph (Experience A).
 * Contains strictly study tools, normal account profile, masked study notifications,
 * settings, legal policy view, calculator secret challenge, and verified admin console.
 * Zero social tabs, zero feed/explore/stories/friends/chats routes, zero social bottom bar.
 */
@Composable
fun StudyNavigationGraph(
    appConfig: AppConfig,
    myProfile: UserProfile,
    myPrivate: UserPrivate?,
    localPrefs: LocalSecurityPrefs,
    userRole: UserRole,
    currentUserEmail: String,
    snackbarHostState: SnackbarHostState,
    authVm: AuthAndSessionViewModel,
    studyVm: StudyViewModel,
    communityVm: CommunityViewModel,
    secretVm: SecretChatViewModel,
    onSignOut: () -> Unit
) {
    val context: Context = LocalContext.current
    val navController = rememberNavController()
    val startDestination: Any = remember(myProfile.userId, userRole) {
        resolveStartDestinationForRole(userRole)
    }

    val notes by studyVm.notes.collectAsStateWithLifecycle()
    val tasks by studyVm.tasks.collectAsStateWithLifecycle()
    val timetable by studyVm.timetable.collectAsStateWithLifecycle()
    val flashcards by studyVm.flashcards.collectAsStateWithLifecycle()
    val pdfs by studyVm.pdfs.collectAsStateWithLifecycle()
    val formulaBookmarks by studyVm.formulaBookmarks.collectAsStateWithLifecycle()
    val pendingSync by studyVm.pendingSyncCount.collectAsStateWithLifecycle()

    val communityProfiles by authVm.communityProfiles.collectAsStateWithLifecycle()
    val securityLogs by authVm.securityLogs.collectAsStateWithLifecycle()
    val isAuthSubmitting by authVm.isSubmitting.collectAsStateWithLifecycle()

    val secretChatPrefs by secretVm.secretChatPrefs.collectAsStateWithLifecycle()
    val secretSession by secretVm.sessionState.collectAsStateWithLifecycle()
    val secretAuthFeedback by secretVm.authFeedback.collectAsStateWithLifecycle()

    val announcements by communityVm.announcements.collectAsStateWithLifecycle()
    val notifications by communityVm.notifications.collectAsStateWithLifecycle()
    val unreadStudyNotifications = remember(notifications) {
        notifications.count { !it.read && it.category !in SOCIAL_MASKED_CATEGORIES }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("study_experience_shell"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.fillMaxSize()
            ) {
                composable<StudyRoute> {
                    StudyDashboardScreen(
                        appConfig = appConfig,
                        profile = myProfile,
                        notes = notes,
                        tasks = tasks,
                        timetable = timetable,
                        flashcards = flashcards,
                        pdfs = pdfs,
                        pendingSyncCount = pendingSync,
                        isOnline = studyVm.isOnline(),
                        unreadNotificationsCount = unreadStudyNotifications,
                        announcements = announcements,
                        onSyncNow = studyVm::syncAll,
                        onOpenNotifications = { navController.navigate(NotificationsRoute) },
                        onOpenProfile = { navController.navigate(NormalProfileRoute) { launchSingleTop = true } },
                        onOpenNotes = { navController.navigate(NotesRoute) },
                        onOpenCalculator = { navController.navigate(CalculatorRoute) },
                        onOpenFormulas = { navController.navigate(FormulasRoute) },
                        onOpenTimetable = { navController.navigate(TimetableRoute) },
                        onOpenTasks = { navController.navigate(TasksRoute) },
                        onOpenFlashcards = { navController.navigate(FlashcardsRoute) },
                        onOpenPdfs = { navController.navigate(PdfRoute) },
                        onOpenSettings = { navController.navigate(SettingsRoute) },
                        isAdmin = userRole.isAdminAccessAllowed,
                        onOpenAdminPanel = {
                            if (userRole.isAdminAccessAllowed) {
                                navController.navigate(AdminPanelRoute) { launchSingleTop = true }
                            } else {
                                authVm.logUnauthorizedAdminAttempt("StudyDashboard->AdminPanelRoute")
                            }
                        },
                        onOpenInvite = { navController.navigate(InviteFriendsRoute) },
                        onOpenAbout = { navController.navigate(AboutSmartStudyRoute) }
                    )
                }

                composable<NormalProfileRoute> {
                    NormalProfileScreen(
                        myProfile = myProfile,
                        myPrivate = myPrivate,
                        userRole = userRole,
                        notesCount = notes.size,
                        tasksCount = tasks.size,
                        completedTasksCount = tasks.count { it.completed },
                        flashcardsCount = flashcards.size,
                        pdfsCount = pdfs.size,
                        timetableCount = timetable.size,
                        onBack = { navController.popBackStack() },
                        onUpdateProfile = authVm::updateProfile,
                        onOpenSettings = { navController.navigate(SettingsRoute) },
                        onOpenAbout = { navController.navigate(AboutSmartStudyRoute) }
                    )
                }

                composable<NotificationsRoute> {
                    NotificationsScreen(
                        notifications = notifications,
                        maskSecretNotifications = true,
                        onBack = { navController.popBackStack() },
                        onMarkRead = communityVm::markNotificationRead,
                        onMarkAllRead = communityVm::markAllNotificationsRead,
                        onOpenItem = { notif ->
                            if (!notif.read) communityVm.markNotificationRead(notif.id)
                        }
                    )
                }

                composable<NotesRoute> {
                    NotesScreen(
                        notes = notes,
                        isOnline = studyVm.isOnline(),
                        onBack = { navController.popBackStack() },
                        onSaveNote = studyVm::saveNote,
                        onDeleteNote = studyVm::deleteNote
                    )
                }

                composable<CalculatorRoute> {
                    CalculatorScreen(
                        onBack = { navController.popBackStack() },
                        verifySecretCalculation = secretVm::verifySecretCalculation,
                        onSecretCalculationTriggered = {
                            navController.navigate(SecretChatAuthRoute) { launchSingleTop = true }
                        },
                        isSecretConfigured = secretChatPrefs.isConfigured,
                        showFirstTimeSetupPrompt = !secretChatPrefs.isConfigured && !secretChatPrefs.calculatorSetupDismissed,
                        onSaveFirstTimeSecretSetup = { calc, confirmCalc, pin, confirmPin, bio, cb ->
                            secretVm.setupInitialSecretChat(
                                secretCalculation = calc,
                                pin = pin,
                                confirmPin = confirmPin,
                                enablePin = true,
                                enableBiometric = bio,
                                preferredMethod = if (bio) SecretChatPrefs.AUTH_METHOD_BIOMETRIC else SecretChatPrefs.AUTH_METHOD_PIN,
                                autoLockMillis = 120_000L,
                                notificationPrivacy = true,
                                recoveryQuestion = null,
                                recoveryAnswer = null,
                                recoveryConfirm = null,
                                confirmSecretCalculation = confirmCalc,
                                onComplete = cb
                            )
                        },
                        onDismissFirstTimeSetup = secretVm::dismissCalculatorSetupPrompt
                    )
                }

                composable<FormulasRoute> {
                    FormulaBookScreen(
                        bookmarkedIds = formulaBookmarks,
                        onBack = { navController.popBackStack() },
                        onToggleBookmark = studyVm::toggleFormulaBookmark
                    )
                }

                composable<TimetableRoute> {
                    TimetableScreen(
                        slots = timetable,
                        onBack = { navController.popBackStack() },
                        onSaveSlot = studyVm::saveTimetableSlot,
                        onDeleteSlot = studyVm::deleteTimetableSlot
                    )
                }

                composable<TasksRoute> {
                    TasksScreen(
                        tasks = tasks,
                        onBack = { navController.popBackStack() },
                        onSaveTask = studyVm::saveTask,
                        onDeleteTask = studyVm::deleteTask
                    )
                }

                composable<FlashcardsRoute> {
                    FlashcardsScreen(
                        flashcards = flashcards,
                        onBack = { navController.popBackStack() },
                        onSaveFlashcard = studyVm::saveFlashcard,
                        onDeleteFlashcard = studyVm::deleteFlashcard
                    )
                }

                composable<PdfRoute> {
                    PdfViewerScreen(
                        pdfs = pdfs,
                        observeBookmarks = studyVm::observePdfBookmarks,
                        onImportPdf = { uri, count -> studyVm.importPdf(context, uri, count) },
                        onDeletePdf = studyVm::deletePdf,
                        onAddBookmark = studyVm::addPdfBookmark,
                        onRemoveBookmark = studyVm::removePdfBookmark,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<SecretChatAuthRoute> {
                    if (!secretSession.calculatorChallengePassed) {
                        LaunchedEffect(Unit) { navController.popBackStack() }
                    } else {
                        SecretChatAuthScreen(
                            currentUserId = myProfile.userId,
                            prefs = secretChatPrefs,
                            sessionState = secretSession,
                            authFeedback = secretAuthFeedback,
                            onBack = {
                                secretVm.lockSecretChat()
                                navController.popBackStack()
                            },
                            onVerifyPin = { pin ->
                                secretVm.authenticateWithPin(pin) { res ->
                                    if (res is SecretAuthResult.Success) {
                                        navController.popBackStack(StudyRoute, inclusive = false)
                                    }
                                }
                            },
                            onBiometricSuccess = {
                                secretVm.authenticateWithBiometricSuccess { res ->
                                    if (res is SecretAuthResult.Success) {
                                        navController.popBackStack(StudyRoute, inclusive = false)
                                    }
                                }
                            },
                            onBiometricFailure = secretVm::recordBiometricFailure,
                            onBiometricKeyInvalidated = secretVm::handleBiometricKeyInvalidated,
                            onRecoverPin = secretVm::recoverPinWithAnswer,
                            onClearFeedback = secretVm::clearFeedback
                        )
                    }
                }

                composable<SettingsRoute> {
                    SettingsScreen(
                        appConfig = appConfig,
                        myPrivate = myPrivate,
                        localPrefs = localPrefs,
                        securityLogs = securityLogs,
                        isAdmin = userRole.isAdminAccessAllowed,
                        userRole = userRole,
                        onBack = { navController.popBackStack() },
                        onUpdateMobile = authVm::updateMobileNumber,
                        onVerifyMobileClick = authVm::requestMobileOtpCheck,
                        onSetAppPin = authVm::setAppPin,
                        onSetBiometric = authVm::setBiometricEnabled,
                        onSetScreenPrivacy = authVm::setScreenPrivacy,
                        onSetDarkTheme = authVm::setDarkTheme,
                        onUpdateNotifyPref = authVm::updateNotificationPref,
                        secretChatEnabled = secretChatPrefs.isConfigured,
                        onOpenSecretChatSettings = { navController.navigate(SecretChatSettingsRoute) },
                        onOpenAdminPanel = {
                            if (userRole.isAdminAccessAllowed) {
                                navController.navigate(AdminPanelRoute) { launchSingleTop = true }
                            } else {
                                authVm.logUnauthorizedAdminAttempt("Settings->AdminPanelRoute")
                                authVm.showBanner("Unauthorized: Admin access denied")
                            }
                        },
                        onRefreshRole = {
                            authVm.refreshUserRole(forceTokenRefresh = true) { refreshed ->
                                authVm.showBanner("Verified role: ${refreshed.name}")
                                if (refreshed.isAdminAccessAllowed) {
                                    navController.navigate(AdminPanelRoute) { launchSingleTop = true }
                                }
                            }
                        },
                        onOpenAbout = { navController.navigate(AboutSmartStudyRoute) },
                        onOpenInvite = { navController.navigate(InviteFriendsRoute) },
                        onOpenSocialPolicy = { navController.navigate(SocialPolicyRoute) },
                        onDeleteAccount = {
                            secretVm.lockSecretChat("Account deleted")
                            authVm.deleteMyAccount(
                                username = myProfile.username,
                                onClearLocalData = { studyVm.clearLocalUserData() },
                                onComplete = { res ->
                                    res.onSuccess { msg ->
                                        authVm.showBanner(msg)
                                        onSignOut()
                                    }.onFailure { err ->
                                        authVm.showBanner(err.message ?: "Account deletion failed")
                                    }
                                }
                            )
                        },
                        onSignOut = onSignOut
                    )
                }

                composable<SecretChatSettingsRoute> {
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
                        onResetConfig = secretVm::resetAllSecretChatConfig
                    )
                }

                composable<AboutSmartStudyRoute> {
                    AboutSmartStudyScreen(
                        appConfig = appConfig,
                        onBack = { navController.popBackStack() },
                        onOpenInvite = { navController.navigate(InviteFriendsRoute) },
                        onOpenSocialPolicy = { navController.navigate(SocialPolicyRoute) }
                    )
                }

                composable<SocialPolicyRoute> {
                    val requiredPolicyVer = effectiveRequiredPolicyVersion(appConfig)
                    val policyAccepted = hasAcceptedSocialPolicy(
                        localAcceptedVersion = secretChatPrefs.acceptedSocialTermsVersion,
                        userPrivate = myPrivate,
                        requiredVersion = requiredPolicyVer
                    )
                    SocialExperiencePolicyScreen(
                        requiredVersion = requiredPolicyVer,
                        requiresConsent = !policyAccepted,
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

                composable<InviteFriendsRoute> {
                    InviteFriendsScreen(
                        appConfig = appConfig,
                        username = myProfile.username,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<AdminPanelRoute> {
                    AdminRouteAccessGate(
                        userRole = userRole,
                        onUnauthorizedAttempt = {
                            authVm.logUnauthorizedAdminAttempt("AdminPanelRoute")
                            authVm.showBanner("Unauthorized: Super Admin or Admin role required.")
                            navController.navigate(StudyRoute) {
                                popUpTo<AdminPanelRoute> { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    ) {
                        val adminUsersPriv by remember(myProfile.userId, userRole) {
                            communityVm.observeAdminUsersPrivate()
                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                        val adminConvs by remember(myProfile.userId, userRole) {
                            communityVm.observeAdminConversations()
                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                        val adminReports by remember(myProfile.userId, userRole) {
                            communityVm.observeAdminReports()
                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                        val adminLogs by remember(myProfile.userId, userRole) {
                            communityVm.observeAdminLogs()
                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                        val allSecLogs by remember(myProfile.userId, userRole) {
                            communityVm.observeAllSecurityLogs()
                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                        val adminCameraFilters by communityVm.cameraFilters.collectAsStateWithLifecycle()

                        AdminPanelScreen(
                            appConfig = appConfig,
                            profiles = communityProfiles,
                            usersPrivate = adminUsersPriv,
                            conversations = adminConvs,
                            reports = adminReports,
                            adminLogs = adminLogs,
                            securityLogs = allSecLogs,
                            announcements = announcements,
                            cameraFilters = adminCameraFilters,
                            userRole = userRole,
                            adminEmail = currentUserEmail,
                            onBack = {
                                if (navController.previousBackStackEntry != null) {
                                    navController.popBackStack()
                                } else {
                                    navController.navigate(StudyRoute) { launchSingleTop = true }
                                }
                            },
                            onOpenStudyView = {
                                navController.navigate(StudyRoute) { launchSingleTop = true }
                            },
                            onRefreshRole = {
                                authVm.refreshUserRole(forceTokenRefresh = true) { newRole ->
                                    authVm.showBanner("Verified role: ${newRole.name}")
                                    if (!newRole.isAdminAccessAllowed) {
                                        navController.navigate(StudyRoute) {
                                            popUpTo<AdminPanelRoute> { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            },
                            onSignOut = onSignOut,
                            onInspectConversation = communityVm::adminInspectMessages,
                            onInspectMemories = communityVm::adminInspectMemories,
                            onModerateMemory = communityVm::adminModerateMemory,
                            onSetUserStatus = communityVm::adminSetUserStatus,
                            onInitiateUserReset = communityVm::adminResetUserCredential,
                            onUpdateGroup = communityVm::adminUpdateGroup,
                            onDeleteGroup = communityVm::adminDeleteGroup,
                            onUpdateReport = communityVm::adminUpdateReport,
                            onPublishAnnouncement = communityVm::adminPublishAnnouncement,
                            onSendCustomNotification = { targetUid, title, body ->
                                communityVm.adminSendNotification(
                                    targetUid = targetUid,
                                    title = title,
                                    body = body,
                                    allUserIds = communityProfiles.map { it.userId }
                                )
                            },
                            onSaveCameraFilter = communityVm::adminSaveCameraFilter,
                            onDeleteCameraFilter = communityVm::adminDeleteCameraFilter,
                            onSaveConfig = communityVm::adminSaveAppConfig
                        )
                    }
                }
            }
        }
    }
}

private val SOCIAL_MASKED_CATEGORIES = setOf("messages", "groups", "calls", "friends", "stories", "likes", "comments")

@Composable
internal fun NotificationsScreen(
    notifications: List<AppNotification>,
    maskSecretNotifications: Boolean,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenItem: (AppNotification) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    val unreadCount = notifications.count { !it.read }

    SmartAtmosphericBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            SmartTopBar(
                title = "Notifications",
                subtitle = if (unreadCount > 0) "$unreadCount unread" else "All caught up",
                onBack = onBack,
                actions = {
                    if (unreadCount > 0) {
                        TextButton(onClick = onMarkAllRead) { Text("Mark all") }
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (notifications.isEmpty()) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 680.dp)) {
                            EmptyStateCard(
                                title = "No notifications yet",
                                subtitle = "Updates and announcements will appear here.",
                                icon = Icons.Filled.NotificationsNone
                            )
                        }
                    }
                } else {
                    items(notifications, key = { it.id }) { notif ->
                        val isSecretCat = notif.category in SOCIAL_MASKED_CATEGORIES
                        val shouldMask = maskSecretNotifications && isSecretCat
                        val (icon, tint) = when {
                            shouldMask -> Icons.Filled.NotificationsNone to MaterialTheme.colorScheme.primary
                            notif.category == "messages" -> Icons.Filled.ChatBubble to ext.goldAccent
                            notif.category == "groups" -> Icons.Filled.Groups to MaterialTheme.colorScheme.primary
                            notif.category == "friends" -> Icons.Filled.PersonAdd to ext.mintProgress
                            notif.category == "stories" -> Icons.Filled.AutoAwesome to ext.coralAccent
                            notif.category in setOf("likes", "comments") -> Icons.Filled.Favorite to ext.pinkAccent
                            notif.category == "calls" -> Icons.Filled.Call to ext.mintProgress
                            else -> Icons.Filled.Campaign to ext.goldAccent
                        }
                        GlassCard(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth(),
                            accentBorder = if (!notif.read) tint.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            onClick = { onOpenItem(notif) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = notif.category, tint = tint, modifier = Modifier.size(20.dp))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        if (shouldMask) "Smart Study Update" else notif.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        if (shouldMask) "Activity details hidden by privacy settings" else notif.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!notif.read) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(ext.coralAccent)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.navigation

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.LocalSecurityPrefs
import com.example.data.model.AppConfig
import com.example.data.model.UserPrivate
import com.example.data.model.UserProfile
import com.example.data.remote.UserRole
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.messaging.IncomingCallBanner
import com.example.ui.messaging.VoiceCallScreen
import com.example.ui.viewmodel.AuthAndSessionViewModel
import com.example.ui.viewmodel.CommunityViewModel
import com.example.ui.viewmodel.SecretChatSessionState
import com.example.ui.viewmodel.SecretChatViewModel
import com.example.ui.viewmodel.StudyViewModel
import com.example.ui.viewmodel.VoiceCallViewModel
import kotlinx.coroutines.delay

/**
 * Top-level experience coordinator.
 * Keeps Experience A (Normal Smart Study) and Experience B (Secret Social Experience)
 * in completely separate navigation graphs, themes, and backstacks.
 */
@Composable
fun SmartStudyMainShell(
    appConfig: AppConfig,
    myProfile: UserProfile,
    myPrivate: UserPrivate?,
    localPrefs: LocalSecurityPrefs,
    userRole: UserRole = UserRole.NORMAL_USER,
    currentUserEmail: String = myPrivate?.email ?: "",
    isAdmin: Boolean = userRole.isAdminAccessAllowed,
    authVm: AuthAndSessionViewModel,
    studyVm: StudyViewModel,
    communityVm: CommunityViewModel,
    voiceVm: VoiceCallViewModel,
    secretVm: SecretChatViewModel,
    onSignOut: () -> Unit
) {
    val context: Context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val syncStatus by studyVm.syncStatus.collectAsStateWithLifecycle()
    val authBanner by authVm.statusBanner.collectAsStateWithLifecycle()
    val feedback by communityVm.feedback.collectAsStateWithLifecycle()
    val callHistory by communityVm.callHistory.collectAsStateWithLifecycle()
    val secretSession by secretVm.sessionState.collectAsStateWithLifecycle()
    val activeCall by voiceVm.activeCall.collectAsStateWithLifecycle()

    LaunchedEffect(secretSession.isUnlocked) {
        while (secretSession.isUnlocked) {
            delay(5000L)
            secretVm.checkAndEnforceTimeout()
        }
    }

    LaunchedEffect(authBanner) {
        if (authBanner != null) {
            snackbarHostState.showSnackbar(authBanner ?: "")
            authVm.clearBanner()
        }
    }
    LaunchedEffect(syncStatus) {
        if (syncStatus != null) {
            snackbarHostState.showSnackbar(syncStatus ?: "")
            studyVm.clearSyncStatus()
        }
    }
    LaunchedEffect(feedback) {
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback ?: "")
            communityVm.clearFeedback()
        }
    }

    val isSocialUnlocked = secretSession.isAuthorizedFor(myProfile.userId)
    val incomingRinging = remember(callHistory, activeCall.session, isSocialUnlocked) {
        if (!isSocialUnlocked || activeCall.session != null) null
        else callHistory.firstOrNull { it.calleeId == myProfile.userId && it.status == "ringing" }
    }

    if (activeCall.session != null || activeCall.connectionState != "IDLE" || activeCall.error != null) {
        VoiceCallScreen(
            callState = activeCall,
            currentUserId = myProfile.userId,
            onToggleMute = voiceVm::toggleMute,
            onToggleSpeaker = voiceVm::toggleSpeaker,
            onEndCall = voiceVm::endActiveCall,
            onDismissError = voiceVm::dismissError
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (isSocialUnlocked) {
            SocialNavigationGraph(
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
                onExitToStudy = { secretVm.lockSecretChat("Returned to Smart Study") }
            )
        } else {
            StudyNavigationGraph(
                appConfig = appConfig,
                myProfile = myProfile,
                myPrivate = myPrivate,
                localPrefs = localPrefs,
                userRole = userRole,
                currentUserEmail = currentUserEmail,
                snackbarHostState = snackbarHostState,
                authVm = authVm,
                studyVm = studyVm,
                communityVm = communityVm,
                secretVm = secretVm,
                onSignOut = onSignOut
            )
        }

        if (incomingRinging != null) {
            IncomingCallBanner(
                incomingCall = incomingRinging,
                onAccept = { voiceVm.acceptIncomingCall(context, appConfig, incomingRinging) },
                onReject = { voiceVm.rejectIncomingCall(incomingRinging.id) }
            )
        }
    }
}

@Composable
fun SecretChatAccessGate(
    currentUserId: String,
    sessionState: SecretChatSessionState,
    onLockedOrExpired: () -> Unit,
    authorizedContent: @Composable () -> Unit
) {
    if (!sessionState.isAuthorizedFor(currentUserId)) {
        LaunchedEffect(sessionState.isUnlocked, currentUserId) {
            onLockedOrExpired()
        }
        SmartAtmosphericBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .testTag("secret_chat_locked_gate_screen"),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier.widthIn(max = 460.dp),
                    accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Authentication Required",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            sessionState.lockReason ?: "Enter your secret calculation in Calculator and authenticate to open Secret Social Experience.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    } else {
        authorizedContent()
    }
}

@Composable
fun AdminRouteAccessGate(
    userRole: UserRole,
    onUnauthorizedAttempt: () -> Unit,
    authorizedContent: @Composable () -> Unit
) {
    if (!userRole.isAdminAccessAllowed) {
        LaunchedEffect(userRole) {
            onUnauthorizedAttempt()
        }
        SmartAtmosphericBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .testTag("unauthorized_admin_access_screen"),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier.widthIn(max = 460.dp),
                    accentBorder = MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Access Restricted",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            "Admin Console routes are protected by verified role claims and Firestore security rules. Redirecting to your Study Dashboard.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    } else {
        authorizedContent()
    }
}

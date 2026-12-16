package com.example.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.data.model.AdminLog
import com.example.data.model.Announcement
import com.example.data.model.AppConfig
import com.example.data.model.CameraFilterConfig
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.MemoryItem
import com.example.data.model.ReportRecord
import com.example.data.model.SecurityLog
import com.example.data.model.UserPrivate
import com.example.data.model.UserProfile
import com.example.data.remote.INITIAL_SUPER_ADMIN_EMAIL
import com.example.data.remote.MediaCompressionHelper
import com.example.data.remote.UserRole
import com.example.data.remote.onGoogleSignInClicked
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartErrorBanner
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartSectionHeader
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius
import com.example.ui.theme.SmartSpacing

@Composable
fun AdminPanelScreen(
    appConfig: AppConfig,
    profiles: List<UserProfile>,
    usersPrivate: List<UserPrivate>,
    conversations: List<Conversation>,
    reports: List<ReportRecord>,
    adminLogs: List<AdminLog>,
    securityLogs: List<SecurityLog>,
    announcements: List<Announcement> = emptyList(),
    cameraFilters: List<CameraFilterConfig> = emptyList(),
    userRole: UserRole = UserRole.SUPER_ADMIN,
    adminEmail: String = INITIAL_SUPER_ADMIN_EMAIL,
    requireFreshReauth: Boolean = false,
    onBack: () -> Unit,
    onOpenStudyView: () -> Unit = onBack,
    onRefreshRole: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onInspectConversation: (String, (List<ChatMessage>) -> Unit) -> Unit,
    onInspectMemories: (String?, (List<MemoryItem>) -> Unit) -> Unit = { _, _ -> },
    onModerateMemory: (String, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
    onSetUserStatus: (String, String) -> Unit,
    onInitiateUserReset: (String) -> Unit,
    onUpdateGroup: (conversationId: String, title: String, participantUids: List<String>, adminUids: List<String>) -> Unit = { _, _, _, _ -> },
    onDeleteGroup: (conversationId: String, groupTitle: String) -> Unit = { _, _ -> },
    onUpdateReport: (String, String, String) -> Unit,
    onPublishAnnouncement: (String, String) -> Unit = { _, _ -> },
    onSendCustomNotification: (targetUid: String?, title: String, body: String) -> Unit = { _, _, _ -> },
    onSaveCameraFilter: (CameraFilterConfig) -> Unit = {},
    onDeleteCameraFilter: (filterId: String, filterName: String) -> Unit = { _, _ -> },
    onSaveConfig: (
        appName: String,
        logoEmoji: String,
        logoData: String,
        maintenanceMode: Boolean,
        maintenanceMessage: String,
        stunUrl: String,
        turnUrl: String,
        latestVersionName: String,
        apkDownloadUrl: String,
        apkSha256: String,
        inviteBaseUrl: String,
        requiredTermsVersion: String,
        screenshotNotificationsEnabled: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var freshVerified by remember(requireFreshReauth) { mutableStateOf(!requireFreshReauth) }
    var authError by remember { mutableStateOf<String?>(null) }

    if (!freshVerified) {
        SmartAtmosphericBackground {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding(),
                containerColor = Color.Transparent,
                topBar = {
                    SmartTopBar(
                        title = "Admin Re-Authentication",
                        subtitle = "Fresh identity check required",
                        onBack = onBack
                    )
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val extAuth = LocalSmartStudyColors.current
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp),
                        accentBorder = extAuth.peachAccent.copy(alpha = 0.75f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(extAuth.softPink),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("Separate Admin Security Gate", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Opening the Admin Panel and Disclosed Chat Viewer requires fresh Google Sign-In verification. Every inspection is recorded in immutable audit logs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (authError != null) {
                            Spacer(Modifier.height(10.dp))
                            SmartErrorBanner(authError)
                        }
                        Spacer(Modifier.height(18.dp))
                        SmartPrimaryButton(
                            text = "Verify Admin Identity with Google",
                            onClick = {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = { freshVerified = true },
                                    onAuthError = { authError = it },
                                    scope = scope
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_reauth_button")
                        )
                    }
                }
            }
        }
        return
    }

    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Overview",
        "Users",
        "Groups",
        "Chat Viewer",
        "Memories Review",
        "Reports",
        "Notifications",
        "Logs",
        "Config & Release",
        "Filters"
    )
    var inspectedTitle by remember { mutableStateOf<String?>(null) }
    var inspectedMessages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .testTag("admin_dashboard_root"),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = if (userRole == UserRole.SUPER_ADMIN) "Super Admin Dashboard" else "Admin Control Panel",
                    subtitle = adminEmail.ifBlank { "Audit-logged administration" },
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = onRefreshRole,
                            modifier = Modifier.testTag("admin_refresh_claims_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh Admin Token Claims")
                        }
                        IconButton(
                            onClick = onOpenStudyView,
                            modifier = Modifier.testTag("admin_open_study_view_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Open Study View")
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("admin_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                LazyRow(
                    modifier = Modifier.testTag("admin_tabs_row"),
                    contentPadding = PaddingValues(horizontal = SmartSpacing.lg, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(tabs) { idx, label ->
                        val selected = tab == idx
                        Surface(
                            onClick = { tab = idx },
                            shape = RoundedCornerShape(SmartRadius.pill),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.testTag("admin_tab_$idx")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                when (tab) {
                    0 -> AdminOverviewTab(
                        appConfig = appConfig,
                        userRole = userRole,
                        adminEmail = adminEmail,
                        profiles = profiles,
                        usersPrivate = usersPrivate,
                        conversations = conversations,
                        reports = reports,
                        adminLogs = adminLogs,
                        securityLogs = securityLogs,
                        announcements = announcements,
                        onOpenStudyView = onOpenStudyView,
                        onRefreshRole = onRefreshRole
                    )
                    1 -> AdminUsersTab(profiles, usersPrivate, onSetUserStatus, onInitiateUserReset)
                    2 -> AdminGroupsTab(
                        conversations = conversations,
                        profiles = profiles,
                        onUpdateGroup = onUpdateGroup,
                        onDeleteGroup = onDeleteGroup
                    )
                    3 -> AdminChatViewerTab(conversations, profiles) { conv, label ->
                        onInspectConversation(conv.id) { msgs ->
                            inspectedTitle = label
                            inspectedMessages = msgs
                        }
                    }
                    4 -> AdminMemoriesViewerTab(
                        profiles = profiles,
                        onInspectMemories = onInspectMemories,
                        onModerateMemory = onModerateMemory
                    )
                    5 -> AdminReportsTab(reports, onUpdateReport)
                    6 -> AdminNotificationsAndAnnouncementsTab(
                        profiles = profiles,
                        announcements = announcements,
                        onPublishAnnouncement = onPublishAnnouncement,
                        onSendCustomNotification = onSendCustomNotification
                    )
                    7 -> AdminLogsTab(adminLogs, securityLogs)
                    8 -> AdminConfigTab(appConfig, onSaveConfig)
                    9 -> AdminFilterManagementTab(
                        remoteConfigs = cameraFilters,
                        onSaveFilter = onSaveCameraFilter,
                        onDeleteFilter = onDeleteCameraFilter
                    )
                }
            }
        }
    }

    if (inspectedTitle != null) {
        AlertDialog(
            onDismissRequest = { inspectedTitle = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Disclosed Audit View: $inspectedTitle", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill("Audit Log Recorded", LocalSmartStudyColors.current.goldAccent)
                    if (inspectedMessages.isEmpty()) Text("No messages in this conversation.")
                    else {
                        LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(inspectedMessages, key = { it.id }) { m ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("${m.senderName} (${m.type})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Text(m.text.ifBlank { m.mediaName.ifBlank { "[media]" } }, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { inspectedTitle = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun AdminOverviewTab(
    appConfig: AppConfig,
    userRole: UserRole,
    adminEmail: String,
    profiles: List<UserProfile>,
    usersPrivate: List<UserPrivate>,
    conversations: List<Conversation>,
    reports: List<ReportRecord>,
    adminLogs: List<AdminLog>,
    securityLogs: List<SecurityLog>,
    announcements: List<Announcement>,
    onOpenStudyView: () -> Unit,
    onRefreshRole: () -> Unit
) {
    val ext = LocalSmartStudyColors.current
    val activeUsers = profiles.count { it.accountStatus == "active" }
    val suspendedUsers = profiles.count { it.accountStatus == "suspended" }
    val blockedUsers = profiles.count { it.accountStatus == "blocked" }
    val onlineUsers = profiles.count { it.online }
    val groupCount = conversations.count { it.type == "group" }
    val directCount = conversations.count { it.type == "direct" }
    val openReports = reports.count { it.status == "open" }
    val profileMediaKb = profiles.sumOf { it.avatarData.length } / 1024.0
    val groupMediaKb = conversations.sumOf { it.photoData.length } / 1024.0
    val logoMediaKb = appConfig.logoData.length / 1024.0
    val totalInlineKb = profileMediaKb + groupMediaKb + logoMediaKb
    val sparkLimitKb = 1024.0 * 1024.0 // 1 GiB Spark storage
    val quotaProgress = (totalInlineKb / sparkLimitKb).toFloat().coerceIn(0.002f, 1f)

    LazyColumn(
        contentPadding = PaddingValues(SmartSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(SmartSpacing.md)
    ) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = ext.peachAccent.copy(alpha = 0.75f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = ext.mintProgress)
                        Column {
                            Text(
                                text = if (userRole == UserRole.SUPER_ADMIN) "Verified Super Admin" else "Verified Admin",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(adminEmail.ifBlank { INITIAL_SUPER_ADMIN_EMAIL }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Box(modifier = Modifier.testTag("admin_role_badge")) {
                        StatusPill(userRole.name, ext.goldAccent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Zero-trust role enforcement is active: /admins client writes are denied by Firestore rules, and all admin operations are audit-logged.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SmartSecondaryButton(
                        text = "Refresh Claims",
                        onClick = onRefreshRole,
                        icon = Icons.Filled.Refresh,
                        modifier = Modifier.weight(1f)
                    )
                    SmartPrimaryButton(
                        text = "Open Study View",
                        onClick = onOpenStudyView,
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            ) {
                Text("Community & Moderation Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text("Users: ${profiles.size} total • $activeUsers active • $onlineUsers online")
                Text("Account Restrictions: $suspendedUsers suspended • $blockedUsers blocked")
                Text("Conversations: ${conversations.size} ($groupCount groups, $directCount 1:1 chats)")
                Text("Reports: $openReports open / ${reports.size} total")
                Text("Announcements: ${announcements.size} • Audit Logs: ${adminLogs.size} • Security Logs: ${securityLogs.size}")
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Storage, contentDescription = null, tint = ext.mintProgress)
                    Text("Storage & Database Usage (Spark Free Tier)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Text("Private User Records: ${usersPrivate.size} docs")
                Text("Profile Avatars: ${"%.1f".format(profileMediaKb)} KB • Group Icons: ${"%.1f".format(groupMediaKb)} KB")
                Text("App Branding Media: ${"%.1f".format(logoMediaKb)} KB • Total Inline Media: ${"%.1f".format(totalInlineKb)} KB")
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { quotaProgress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = ext.mintProgress
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Spark Quota: 1 GiB Firestore storage, 50K reads/day, 20K writes/day. Maintenance Mode: ${if (appConfig.maintenanceMode) "ON" else "OFF"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("App Version & Release Information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Installed Version: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
                Text("Package ID: ${BuildConfig.APPLICATION_ID}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Configured Latest Release: v${appConfig.latestVersionName}")
                if (appConfig.apkDownloadUrl.isNotBlank()) {
                    Text("APK URL: ${appConfig.apkDownloadUrl}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                if (appConfig.apkSha256.isNotBlank()) {
                    Text("SHA-256: ${appConfig.apkSha256}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AdminUsersTab(
    profiles: List<UserProfile>,
    usersPrivate: List<UserPrivate>,
    onSetUserStatus: (String, String) -> Unit,
    onInitiateUserReset: (String) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    var search by remember { mutableStateOf("") }
    var selectedUserForDetails by remember { mutableStateOf<UserProfile?>(null) }
    val privById = remember(usersPrivate) { usersPrivate.associateBy { it.userId } }
    val filtered = remember(profiles, privById, search) {
        profiles.filter { u ->
            val priv = privById[u.userId]
            search.isBlank() ||
                u.username.contains(search, ignoreCase = true) ||
                u.displayName.contains(search, ignoreCase = true) ||
                u.userId.contains(search, ignoreCase = true) ||
                (priv?.email?.contains(search, ignoreCase = true) == true)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(SmartSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SmartTextField(
            value = search,
            onValueChange = { search = it },
            label = "Search by name, @username, email, or UID...",
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_user_search_input")
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.userId }) { u ->
                val priv = privById[u.userId]
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { selectedUserForDetails = u }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${u.displayName} (@${u.username})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Email: ${priv?.email ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Consent: ${if (priv?.privacyConsentAccepted == true) "Accepted" else "Missing"} • Mobile: ${priv?.mobileStatus ?: "-"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            u.accountStatus.uppercase(),
                            if (u.accountStatus == "active") ext.mintProgress else MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSetUserStatus(u.userId, if (u.accountStatus == "active") "suspended" else "active") },
                            shape = RoundedCornerShape(SmartRadius.pill)
                        ) {
                            Text(if (u.accountStatus == "active") "Suspend" else "Restore")
                        }
                        OutlinedButton(
                            onClick = { onSetUserStatus(u.userId, "blocked") },
                            shape = RoundedCornerShape(SmartRadius.pill)
                        ) {
                            Text("Block")
                        }
                        TextButton(onClick = { selectedUserForDetails = u }) {
                            Text("Details")
                        }
                    }
                }
            }
        }
    }

    val detailUser = selectedUserForDetails
    if (detailUser != null) {
        val priv = privById[detailUser.userId]
        AlertDialog(
            onDismissRequest = { selectedUserForDetails = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("${detailUser.displayName} (@${detailUser.username})", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("UID: ${detailUser.userId}", style = MaterialTheme.typography.bodySmall)
                    Text("Email: ${priv?.email ?: "Hidden / Unavailable"}")
                    Text("Email Verified: ${priv?.emailVerified == true}")
                    Text("Mobile: ${priv?.mobileNumber?.ifBlank { "Not set" } ?: "Not set"} (${priv?.mobileStatus ?: "unknown"})")
                    Text("Privacy Consent: ${if (priv?.privacyConsentAccepted == true) "Accepted" else "Not recorded"}")
                    Text("Account Status: ${detailUser.accountStatus.uppercase()}")
                    Text("Online: ${detailUser.online}")
                    if (detailUser.bio.isNotBlank()) {
                        Text("Bio: ${detailUser.bio}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onSetUserStatus(detailUser.userId, if (detailUser.accountStatus == "active") "suspended" else "active")
                                selectedUserForDetails = null
                            }
                        ) {
                            Text(if (detailUser.accountStatus == "active") "Suspend" else "Restore")
                        }
                        OutlinedButton(
                            onClick = {
                                onInitiateUserReset(detailUser.userId)
                                selectedUserForDetails = null
                            }
                        ) {
                            Text("Reset PIN")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedUserForDetails = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun AdminGroupsTab(
    conversations: List<Conversation>,
    profiles: List<UserProfile>,
    onUpdateGroup: (String, String, List<String>, List<String>) -> Unit,
    onDeleteGroup: (String, String) -> Unit
) {
    val groups = remember(conversations) { conversations.filter { it.type == "group" } }
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }
    var editingGroup by remember { mutableStateOf<Conversation?>(null) }
    var confirmDeleteGroup by remember { mutableStateOf<Conversation?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(SmartSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SmartSectionHeader(title = "Group Management (${groups.size} groups)")
        }
        if (groups.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No active study groups yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(groups, key = { it.id }) { grp ->
                val memberLabels = grp.participantUids.map { uid ->
                    profileById[uid]?.username?.let { "@$it" } ?: uid.take(10)
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(grp.title.ifBlank { "Untitled Group" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${grp.participantUids.size} members • ${grp.adminUids.size} group admin(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill("GROUP", MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Members: ${memberLabels.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { editingGroup = grp },
                            shape = RoundedCornerShape(SmartRadius.pill)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Manage")
                        }
                        OutlinedButton(
                            onClick = { confirmDeleteGroup = grp },
                            shape = RoundedCornerShape(SmartRadius.pill),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Disband")
                        }
                    }
                }
            }
        }
    }

    val grpEdit = editingGroup
    if (grpEdit != null) {
        var titleInput by remember(grpEdit.id) { mutableStateOf(grpEdit.title) }
        var participants by remember(grpEdit.id) { mutableStateOf(grpEdit.participantUids) }
        var admins by remember(grpEdit.id) { mutableStateOf(grpEdit.adminUids) }

        AlertDialog(
            onDismissRequest = { editingGroup = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Manage Group", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmartTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = "Group Name",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Members (${participants.size}):", style = MaterialTheme.typography.labelLarge)
                    LazyColumn(modifier = Modifier.height(180.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(participants) { uid ->
                            val label = profileById[uid]?.let { "${it.displayName} (@${it.username})" } ?: uid.take(12)
                            val isGrpAdmin = admins.contains(uid)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    admins = if (isGrpAdmin && admins.size > 1) admins - uid else (admins + uid).distinct()
                                }) {
                                    Text(if (isGrpAdmin) "Admin ✓" else "Make Admin")
                                }
                                if (participants.size > 1) {
                                    TextButton(onClick = {
                                        participants = participants - uid
                                        admins = admins - uid
                                    }) {
                                        Text("Remove", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Save Group",
                    onClick = {
                        onUpdateGroup(grpEdit.id, titleInput, participants, admins)
                        editingGroup = null
                    }
                )
            },
            dismissButton = { TextButton(onClick = { editingGroup = null }) { Text("Cancel") } }
        )
    }

    val grpDel = confirmDeleteGroup
    if (grpDel != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteGroup = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Disband Group?", fontWeight = FontWeight.Bold) },
            text = { Text("This deletes \"${grpDel.title.ifBlank { grpDel.id }}\" and its stored message history, and records an immutable audit log entry.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGroup(grpDel.id, grpDel.title)
                        confirmDeleteGroup = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White)
                ) { Text("Disband Group") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteGroup = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminChatViewerTab(
    conversations: List<Conversation>,
    profiles: List<UserProfile>,
    onInspect: (Conversation, String) -> Unit
) {
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }
    LazyColumn(contentPadding = PaddingValues(SmartSpacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            StatusPill("Disclosed Admin Chat Viewer: every inspection logs an audit entry", LocalSmartStudyColors.current.goldAccent)
        }
        items(conversations, key = { it.id }) { conv ->
            val names = conv.participantUids.mapNotNull { profileById[it]?.username?.let { u -> "@$u" } }.joinToString(", ")
            val label = conv.title.ifBlank { names.ifBlank { conv.id } }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${conv.type.uppercase()} • ${conv.participantUids.size} participants",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { onInspect(conv, label) },
                        shape = RoundedCornerShape(SmartRadius.pill)
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Inspect")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMemoriesViewerTab(
    profiles: List<UserProfile>,
    onInspectMemories: (String?, (List<MemoryItem>) -> Unit) -> Unit,
    onModerateMemory: (String, String, String, () -> Unit) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    var targetFilter by remember { mutableStateOf("") }
    var loadedMemories by remember { mutableStateOf<List<MemoryItem>?>(null) }
    val matchedProfile = remember(profiles, targetFilter) {
        val q = targetFilter.trim().removePrefix("@")
        if (q.isBlank()) null else profiles.firstOrNull {
            it.username.equals(q, ignoreCase = true) || it.userId == q
        }
    }

    LazyColumn(contentPadding = PaddingValues(SmartSpacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), accentBorder = ext.goldAccent.copy(alpha = 0.6f)) {
                Text("Disclosed Memories Safety Review", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "As disclosed in Social Experience Policy Sections 2 & 9, authorized Admin inspections of stored Memories record an immutable DISCLOSED_MEMORIES_REVIEW entry in admin_logs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                SmartTextField(
                    value = targetFilter,
                    onValueChange = { targetFilter = it },
                    label = "Filter by @username or UID (blank = review all)",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                SmartPrimaryButton(
                    text = "Inspect Stored Memories (Logs Audit)",
                    onClick = {
                        val uid = if (targetFilter.isBlank()) null else (matchedProfile?.userId ?: targetFilter.trim())
                        onInspectMemories(uid) { loadedMemories = it }
                    },
                    icon = Icons.Filled.Visibility,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_inspect_memories_button")
                )
            }
        }
        val items = loadedMemories
        if (items != null) {
            if (items.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No stored Memories matched this safety query.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(items, key = { it.id }) { mem ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentBorder = if (mem.moderationStatus != "active") MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(mem.title.ifBlank { "Memory" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Owner: ${mem.ownerDisplayName} (@${mem.ownerUsername}) • ${mem.collectionName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                mem.moderationStatus.uppercase(),
                                if (mem.moderationStatus == "active") ext.mintProgress else MaterialTheme.colorScheme.error
                            )
                        }
                        if (mem.mediaData.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Base64ImagePreview(
                                base64Data = mem.mediaData,
                                contentDescription = "Admin safety review Memory",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        if (mem.caption.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(mem.caption, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onModerateMemory(mem.id, "restricted", "Restricted during Admin content safety review") {
                                        val uid = if (targetFilter.isBlank()) null else (matchedProfile?.userId ?: targetFilter.trim())
                                        onInspectMemories(uid) { loadedMemories = it }
                                    }
                                },
                                shape = RoundedCornerShape(SmartRadius.pill)
                            ) { Text("Restrict") }
                            OutlinedButton(
                                onClick = {
                                    onModerateMemory(mem.id, "removed", "Removed under Content Safety Policy") {
                                        val uid = if (targetFilter.isBlank()) null else (matchedProfile?.userId ?: targetFilter.trim())
                                        onInspectMemories(uid) { loadedMemories = it }
                                    }
                                },
                                shape = RoundedCornerShape(SmartRadius.pill),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) { Text("Remove") }
                            if (mem.moderationStatus != "active") {
                                TextButton(
                                    onClick = {
                                        onModerateMemory(mem.id, "active", "") {
                                            val uid = if (targetFilter.isBlank()) null else (matchedProfile?.userId ?: targetFilter.trim())
                                            onInspectMemories(uid) { loadedMemories = it }
                                        }
                                    }
                                ) { Text("Restore") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminReportsTab(
    reports: List<ReportRecord>,
    onUpdateReport: (String, String, String) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    LazyColumn(contentPadding = PaddingValues(SmartSpacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(reports, key = { it.id }) { r ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("${r.targetType.uppercase()} • ${r.targetId.take(16)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    StatusPill(r.status.uppercase(), if (r.status == "open") MaterialTheme.colorScheme.error else ext.mintProgress)
                }
                Spacer(Modifier.height(6.dp))
                Text(r.reason, style = MaterialTheme.typography.bodyMedium)
                if (r.resolutionNote.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Resolution: ${r.resolutionNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (r.status == "open") {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onUpdateReport(r.id, "resolved", "Reviewed & actioned by Super Admin") },
                            shape = RoundedCornerShape(SmartRadius.pill)
                        ) { Text("Resolve") }
                        OutlinedButton(
                            onClick = { onUpdateReport(r.id, "dismissed", "No policy violation found") },
                            shape = RoundedCornerShape(SmartRadius.pill)
                        ) { Text("Dismiss") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminLogsTab(adminLogs: List<AdminLog>, securityLogs: List<SecurityLog>) {
    LazyColumn(contentPadding = PaddingValues(SmartSpacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SmartSectionHeader(title = "Admin Activity History (${adminLogs.size})") }
        items(adminLogs.take(40), key = { it.id }) { log ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("${log.action} • ${log.targetType}:${log.targetId.take(18)}", style = MaterialTheme.typography.labelLarge, color = LocalSmartStudyColors.current.goldAccent)
                Spacer(Modifier.height(2.dp))
                Text("${log.adminEmail}: ${log.details}", style = MaterialTheme.typography.bodyMedium)
            }
        }
        item { Spacer(Modifier.height(6.dp)); SmartSectionHeader(title = "Security Logs (${securityLogs.size})") }
        items(securityLogs.take(40), key = { it.id }) { log ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("${log.eventType} • user:${log.userId.take(12)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(2.dp))
                Text(log.details, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AdminNotificationsAndAnnouncementsTab(
    profiles: List<UserProfile>,
    announcements: List<Announcement>,
    onPublishAnnouncement: (String, String) -> Unit,
    onSendCustomNotification: (targetUid: String?, title: String, body: String) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }

    var notifTitle by remember { mutableStateOf("") }
    var notifBody by remember { mutableStateOf("") }
    var targetUsernameFilter by remember { mutableStateOf("") }

    val matchedTargetUser = remember(profiles, targetUsernameFilter) {
        val q = targetUsernameFilter.trim().removePrefix("@")
        if (q.isBlank()) null
        else profiles.firstOrNull {
            it.username.equals(q, ignoreCase = true) || it.userId == q
        }
    }

    LazyColumn(contentPadding = PaddingValues(SmartSpacing.lg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Custom Push & In-App Notification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Delivers instant in-app notifications to users (or targeted @username / UID) and records an Admin audit entry. Background device push delivery requires Cloud Functions FCM HTTP v1 on Blaze tier.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                SmartTextField(
                    value = targetUsernameFilter,
                    onValueChange = { targetUsernameFilter = it },
                    label = "Target @username or UID (leave blank for all ${profiles.size} users)",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (targetUsernameFilter.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (matchedTargetUser != null) "Target: ${matchedTargetUser.displayName} (@${matchedTargetUser.username})" else "No user matched yet",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (matchedTargetUser != null) ext.mintProgress else MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(8.dp))
                SmartTextField(
                    value = notifTitle,
                    onValueChange = { notifTitle = it },
                    label = "Notification Title",
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_custom_notif_title_input")
                )
                Spacer(Modifier.height(8.dp))
                SmartTextField(
                    value = notifBody,
                    onValueChange = { notifBody = it },
                    label = "Notification Message (max 300 chars)",
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_custom_notif_body_input")
                )
                Spacer(Modifier.height(12.dp))
                SmartPrimaryButton(
                    text = if (matchedTargetUser != null) "Send to @${matchedTargetUser.username}" else "Send to All Registered Users (${profiles.size})",
                    onClick = {
                        val targetUid = if (targetUsernameFilter.isBlank()) null else matchedTargetUser?.userId
                        if (targetUsernameFilter.isBlank() || targetUid != null) {
                            onSendCustomNotification(targetUid, notifTitle, notifBody)
                            notifTitle = ""
                            notifBody = ""
                        }
                    },
                    enabled = notifTitle.isNotBlank() && notifBody.isNotBlank() && (targetUsernameFilter.isBlank() || matchedTargetUser != null),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_send_notif_button")
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = ext.goldAccent)
                    Text("Broadcast System Announcement", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                SmartTextField(
                    value = annTitle,
                    onValueChange = { annTitle = it },
                    label = "Announcement Title",
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_announcement_title_input")
                )
                Spacer(Modifier.height(8.dp))
                SmartTextField(
                    value = annBody,
                    onValueChange = { annBody = it },
                    label = "Message body",
                    singleLine = false,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_announcement_body_input")
                )
                Spacer(Modifier.height(12.dp))
                SmartPrimaryButton(
                    text = "Publish Announcement",
                    onClick = {
                        if (annTitle.isNotBlank() && annBody.isNotBlank()) {
                            onPublishAnnouncement(annTitle, annBody)
                            annTitle = ""
                            annBody = ""
                        }
                    },
                    enabled = annTitle.isNotBlank() && annBody.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_publish_announcement_button")
                )
            }
        }
        items(announcements, key = { it.id }) { ann ->
            GlassCard(modifier = Modifier.fillMaxWidth(), accentBorder = ext.goldAccent.copy(alpha = 0.4f)) {
                Text(ann.title, style = MaterialTheme.typography.titleSmall, color = ext.goldAccent, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(ann.body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AdminConfigTab(
    appConfig: AppConfig,
    onSaveConfig: (
        String,
        String,
        String,
        Boolean,
        String,
        String,
        String,
        String,
        String,
        String,
        String,
        String,
        Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var name by remember(appConfig.appName) { mutableStateOf(appConfig.appName) }
    var emoji by remember(appConfig.logoEmoji) { mutableStateOf(appConfig.logoEmoji) }
    var logoB64 by remember(appConfig.logoData) { mutableStateOf(appConfig.logoData) }
    var maint by remember(appConfig.maintenanceMode) { mutableStateOf(appConfig.maintenanceMode) }
    var maintMsg by remember(appConfig.maintenanceMessage) { mutableStateOf(appConfig.maintenanceMessage) }
    var stun by remember(appConfig.stunUrl) { mutableStateOf(appConfig.stunUrl) }
    var turn by remember(appConfig.turnUrl) { mutableStateOf(appConfig.turnUrl) }
    var latestVer by remember(appConfig.latestVersionName) { mutableStateOf(appConfig.latestVersionName) }
    var apkUrl by remember(appConfig.apkDownloadUrl) { mutableStateOf(appConfig.apkDownloadUrl) }
    var apkSha by remember(appConfig.apkSha256) { mutableStateOf(appConfig.apkSha256) }
    var inviteUrl by remember(appConfig.inviteBaseUrl) { mutableStateOf(appConfig.inviteBaseUrl) }
    var requiredTermsVer by remember(appConfig.requiredTermsVersion) { mutableStateOf(appConfig.requiredTermsVersion) }
    var screenshotAlerts by remember(appConfig.screenshotNotificationsEnabled) { mutableStateOf(appConfig.screenshotNotificationsEnabled) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            MediaCompressionHelper.compressImageToBase64(context, uri, maxDim = 256, maxBytes = 80_000)
                .onSuccess { logoB64 = it.base64Data }
        }
    }

    LazyColumn(contentPadding = PaddingValues(SmartSpacing.lg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Dynamic App Name & Logo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                SmartTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "App Display Name (max 30 chars)",
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_app_name_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SmartTextField(
                        value = emoji,
                        onValueChange = { emoji = it },
                        label = "Fallback Emoji",
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    SmartSecondaryButton(
                        text = if (logoB64.isBlank()) "Upload Logo" else "Logo Ready ✓",
                        onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        icon = Icons.Filled.PhotoLibrary
                    )
                }
                if (logoB64.isNotBlank()) {
                    TextButton(onClick = { logoB64 = "" }) { Text("Clear Uploaded Logo") }
                }
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Maintenance Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Switch(checked = maint, onCheckedChange = { maint = it })
                }
                Spacer(Modifier.height(6.dp))
                SmartTextField(value = maintMsg, onValueChange = { maintMsg = it }, label = "Maintenance Banner Message", modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Screenshot Notifications", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Transparently notifies chat participants on supported Android 14+ capture events.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = screenshotAlerts,
                        onCheckedChange = { screenshotAlerts = it },
                        modifier = Modifier.testTag("admin_screenshot_alerts_switch")
                    )
                }
                Spacer(Modifier.height(8.dp))
                SmartTextField(
                    value = requiredTermsVer,
                    onValueChange = { requiredTermsVer = it },
                    label = "Social Policy Version (bump to require renewed I Agree)",
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_terms_version_input")
                )
                Spacer(Modifier.height(8.dp))
                SmartTextField(value = stun, onValueChange = { stun = it }, label = "WebRTC STUN URL", singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                SmartTextField(value = turn, onValueChange = { turn = it }, label = "WebRTC TURN URL (Optional)", singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                SmartTextField(value = latestVer, onValueChange = { latestVer = it }, label = "Latest Release Version (e.g. 1.0)", singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                SmartTextField(value = apkUrl, onValueChange = { apkUrl = it }, label = "Official APK Download URL", singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                SmartTextField(value = apkSha, onValueChange = { apkSha = it }, label = "Official APK SHA-256 Checksum", singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                SmartTextField(value = inviteUrl, onValueChange = { inviteUrl = it }, label = "Invite Share Base URL", singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(14.dp))
                SmartPrimaryButton(
                    text = "Save System Configuration",
                    onClick = {
                        onSaveConfig(
                            name,
                            emoji,
                            logoB64,
                            maint,
                            maintMsg,
                            stun,
                            turn,
                            latestVer,
                            apkUrl,
                            apkSha,
                            inviteUrl,
                            requiredTermsVer,
                            screenshotAlerts
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_save_config_button")
                )
            }
        }
    }
}

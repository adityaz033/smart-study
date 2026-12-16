package com.example.ui.social

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.LocalSecurityPrefs
import com.example.data.model.AppConfig
import com.example.data.model.FriendRequest
import com.example.data.model.Friendship
import com.example.data.model.SecurityLog
import com.example.data.model.SocialPost
import com.example.data.model.UserBlock
import com.example.data.model.UserPrivate
import com.example.data.model.UserProfile
import com.example.data.remote.MediaCompressionHelper
import com.example.data.remote.UserRole
import com.example.ui.auth.PRIVACY_DISCLOSURE_TEXT
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.OFFICIAL_APP_NAME
import com.example.ui.components.OFFICIAL_CREATOR_INSTAGRAM_HANDLE
import com.example.ui.components.OFFICIAL_CREATOR_NAME
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartSectionHeader
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius
import com.example.ui.theme.SmartSpacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAndFriendsScreen(
    myProfile: UserProfile?,
    myPrivate: UserPrivate?,
    communityProfiles: List<UserProfile>,
    friendRequests: List<FriendRequest>,
    friendships: List<Friendship>,
    blockedUsers: List<UserBlock>,
    followingCount: Int = 0,
    savedPosts: List<SocialPost> = emptyList(),
    onUnsavePost: (String) -> Unit = {},
    onUpdateProfile: (String, String, String?) -> Unit,
    onRespondFriendRequest: (FriendRequest, Boolean) -> Unit,
    onToggleCloseFriend: (Friendship) -> Unit,
    onUnblockUser: (String) -> Unit,
    onOpenCollections: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    val currentUid = myProfile?.userId ?: ""
    val profileById = remember(communityProfiles) { communityProfiles.associateBy { it.userId } }
    val pendingIncoming = remember(friendRequests, currentUid) {
        friendRequests.filter { it.toUid == currentUid && it.status == "pending" }
    }
    var showEdit by remember { mutableStateOf(false) }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Profile & Friends",
                    subtitle = "@${myProfile?.username ?: "member"}",
                    actions = {
                        IconButton(
                            onClick = onOpenCollections,
                            modifier = Modifier.testTag("open_collections_button")
                        ) {
                            Icon(Icons.Filled.Bookmark, contentDescription = "Saved Collections")
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("profile_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(
                    start = SmartSpacing.lg,
                    end = SmartSpacing.lg,
                    top = SmartSpacing.sm,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(SmartSpacing.md)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(SmartRadius.lg),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.peachAccent.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ext.heroGradient)
                                    .padding(SmartSpacing.lg)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    UserAvatar(
                                        displayName = myProfile?.displayName ?: "Member",
                                        avatarBase64 = myProfile?.avatarData ?: "",
                                        size = 70.dp,
                                        online = true
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = myProfile?.displayName ?: "Smart Study Member",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "@${myProfile?.username ?: "username"}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                        if (!myProfile?.bio.isNullOrBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = myProfile.bio,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showEdit = true },
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.24f))
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Edit profile",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(SmartSpacing.md),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill(
                                    "⚡ ${myProfile?.sparkScore ?: 0L} Spark",
                                    ext.goldAccent,
                                )
                                StatusPill(
                                    "🔥 ${myProfile?.streakCount ?: 0L}d Streak",
                                    ext.coralAccent
                                )
                                StatusPill("$followingCount Following", MaterialTheme.colorScheme.primary)
                                StatusPill("${friendships.size} Friends", ext.mintProgress)
                                myProfile?.socialBadges.orEmpty().forEach { badge ->
                                    StatusPill(badge, ext.lavenderHighlight)
                                }
                                VerificationBadge(myPrivate?.emailVerified == true, "Email")
                                VerificationBadge(myPrivate?.mobileStatus == "verified", "Mobile")
                            }
                        }
                    }
                }

                item {
                    SmartSecondaryButton(
                        text = "Manage Pinterest-Style Collections",
                        onClick = onOpenCollections,
                        icon = Icons.Filled.Bookmark,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (savedPosts.isNotEmpty()) {
                    item { SmartSectionHeader(title = "Saved Bookmarks (${savedPosts.size})") }
                    items(savedPosts, key = { "saved_${it.id}" }) { post ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${post.authorName} (@${post.authorUsername})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        post.caption.ifBlank { "[Media Post]" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { onUnsavePost(post.id) }) { Text("Remove") }
                            }
                        }
                    }
                }

                if (pendingIncoming.isNotEmpty()) {
                    item { SmartSectionHeader(title = "Friend Requests (${pendingIncoming.size})") }
                    items(pendingIncoming, key = { it.id }) { req ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(req.fromName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("@${req.fromUsername}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onRespondFriendRequest(req, false) },
                                        shape = RoundedCornerShape(SmartRadius.pill)
                                    ) { Text("Decline") }
                                    Button(
                                        onClick = { onRespondFriendRequest(req, true) },
                                        shape = RoundedCornerShape(SmartRadius.pill)
                                    ) { Text("Accept") }
                                }
                            }
                        }
                    }
                }

                item { SmartSectionHeader(title = "Friends & Close Friends (${friendships.size})") }
                if (friendships.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No friends added yet",
                            subtitle = "Visit Explore -> Members to follow people and send friend requests.",
                            icon = Icons.Filled.Star
                        )
                    }
                } else {
                    items(friendships, key = { it.id }) { fs ->
                        val otherUid = fs.userIds.firstOrNull { it != currentUid }
                        val friend = otherUid?.let { profileById[it] }
                        val isClose = fs.closeFriendUids.contains(currentUid)
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    UserAvatar(
                                        displayName = friend?.displayName ?: "Friend",
                                        avatarBase64 = friend?.avatarData ?: "",
                                        size = 44.dp,
                                        online = friend?.online
                                    )
                                    Column {
                                        Text(
                                            friend?.displayName ?: "Friend",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "@${friend?.username ?: ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (isClose) {
                                        StatusPill("Close", ext.goldAccent)
                                    }
                                    IconButton(onClick = { onToggleCloseFriend(fs) }) {
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = "Toggle Close Friend",
                                            tint = if (isClose) ext.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (blockedUsers.isNotEmpty()) {
                    item { SmartSectionHeader(title = "Blocked Users (${blockedUsers.size})") }
                    items(blockedUsers, key = { it.id }) { blk ->
                        val bProf = profileById[blk.blockedId]
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "${bProf?.displayName ?: blk.blockedId.take(10)} (@${bProf?.username ?: "user"})",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                TextButton(onClick = { onUnblockUser(blk.id) }) { Text("Unblock") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEdit && myProfile != null) {
        var name by remember { mutableStateOf(myProfile.displayName) }
        var bio by remember { mutableStateOf(myProfile.bio) }
        var avatar by remember { mutableStateOf<String?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                MediaCompressionHelper.compressImageToBase64(context, uri, maxDim = 320, maxBytes = 120_000)
                    .onSuccess { avatar = it.base64Data }
            }
        }
        AlertDialog(
            onDismissRequest = { showEdit = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmartTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Display Name",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SmartTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = "Bio",
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SmartSecondaryButton(
                        text = if (avatar == null) "Change Profile Photo" else "New Photo Selected ✓",
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        icon = Icons.Filled.PhotoLibrary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Save",
                    onClick = { onUpdateProfile(name, bio, avatar); showEdit = false }
                )
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SettingsScreen(
    appConfig: AppConfig,
    myPrivate: UserPrivate?,
    localPrefs: LocalSecurityPrefs,
    securityLogs: List<SecurityLog>,
    isAdmin: Boolean,
    userRole: UserRole = if (isAdmin) UserRole.SUPER_ADMIN else UserRole.NORMAL_USER,
    onBack: () -> Unit,
    onUpdateMobile: (String) -> Unit,
    onVerifyMobileClick: (UserPrivate) -> Unit,
    onSetAppPin: (String?) -> Unit,
    onSetBiometric: (Boolean) -> Unit,
    onSetScreenPrivacy: (Boolean) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onUpdateNotifyPref: (String, Boolean) -> Unit,
    secretChatEnabled: Boolean = false,
    onOpenSecretChatSettings: () -> Unit = {},
    onOpenAdminPanel: () -> Unit,
    onRefreshRole: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenInvite: () -> Unit = {},
    onOpenSocialPolicy: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    var mobileInput by remember(myPrivate?.mobileNumber) { mutableStateOf(myPrivate?.mobileNumber ?: "") }
    var showPinDialog by remember { mutableStateOf(false) }
    var showDisclosure by remember { mutableStateOf(false) }
    var showLogs by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val notifyPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Settings & Security",
                    subtitle = appConfig.appName,
                    onBack = onBack
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(
                    start = SmartSpacing.lg,
                    end = SmartSpacing.lg,
                    top = SmartSpacing.sm,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(SmartSpacing.md)
            ) {
                if (userRole.isAdminAccessAllowed) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_admin_panel_card"),
                            accentBorder = ext.peachAccent.copy(alpha = 0.85f),
                            onClick = onOpenAdminPanel
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ext.goldAccent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = ext.goldAccent
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text("Admin Control Panel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Server-verified RBAC • Audit logged",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    if (userRole == UserRole.SUPER_ADMIN) "SUPER ADMIN" else "ADMIN",
                                    ext.goldAccent
                                )
                            }
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Account & Verification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Email: ${myPrivate?.email ?: "-"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            VerificationBadge(myPrivate?.emailVerified == true, "Email")
                            VerificationBadge(myPrivate?.mobileStatus == "verified", "Mobile")
                            StatusPill(
                                text = when (userRole) {
                                    UserRole.SUPER_ADMIN -> "SUPER_ADMIN"
                                    UserRole.ADMIN -> "ADMIN"
                                    UserRole.NORMAL_USER -> "NORMAL_USER"
                                },
                                color = if (userRole.isAdminAccessAllowed) ext.goldAccent else MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = onRefreshRole,
                            modifier = Modifier.testTag("settings_refresh_role_button")
                        ) {
                            Text("Refresh Security Token & Role")
                        }
                        Spacer(Modifier.height(12.dp))
                        SmartTextField(
                            value = mobileInput,
                            onValueChange = { mobileInput = it },
                            label = "Mobile Number",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmartSecondaryButton(
                                text = "Save Number",
                                onClick = { onUpdateMobile(mobileInput) },
                                modifier = Modifier.weight(1f)
                            )
                            if (myPrivate != null) {
                                SmartPrimaryButton(
                                    text = "Verify Mobile",
                                    onClick = { onVerifyMobileClick(myPrivate) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("verify_mobile_button")
                                )
                            }
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Security & Privacy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("App Lock PIN", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(
                                    if (localPrefs.appPinHash.isNotBlank()) "Enabled (5-attempt lockout active)" else "Not set",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SmartSecondaryButton(
                                text = if (localPrefs.appPinHash.isNotBlank()) "Change" else "Set PIN",
                                onClick = { showPinDialog = true },
                                modifier = Modifier.testTag("configure_app_pin_button")
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        SettingSwitchRow("Biometric Unlock", localPrefs.biometricEnabled, onSetBiometric)
                        SettingSwitchRow("Screen Privacy (FLAG_SECURE)", localPrefs.screenPrivacyEnabled, onSetScreenPrivacy)
                        SettingSwitchRow("Dark Mode (Optional)", localPrefs.darkTheme, onSetDarkTheme)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Secret Chat & Calculator Trigger", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(
                                    if (secretChatEnabled) "Configured (Calculator entry only)" else "Configure secret calculation, PIN & biometrics",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SmartSecondaryButton(
                                text = "Configure",
                                onClick = onOpenSecretChatSettings,
                                modifier = Modifier.testTag("settings_secret_chat_button")
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmartSecondaryButton(
                                text = "Privacy Policy",
                                onClick = { showDisclosure = true },
                                icon = Icons.Filled.Shield,
                                modifier = Modifier.weight(1f)
                            )
                            SmartSecondaryButton(
                                text = "Logs (${securityLogs.size})",
                                onClick = { showLogs = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        SmartSecondaryButton(
                            text = "Social Experience Terms & Safety Policy",
                            onClick = onOpenSocialPolicy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_social_policy_button")
                        )
                    }
                }

                if (myPrivate != null) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        Icons.Filled.Notifications,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text("Study & System Notifications", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                if (Build.VERSION.SDK_INT >= 33 &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    TextButton(onClick = { notifyPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                        Text("Allow Permission")
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            SettingSwitchRow("Admin & Study Announcements", myPrivate.notifyAnnouncements) { onUpdateNotifyPref("notifyAnnouncements", it) }
                            SettingSwitchRow("Notification Sound", myPrivate.notifySound) { onUpdateNotifyPref("notifySound", it) }
                            SettingSwitchRow("Hide Sensitive Notification Previews", myPrivate.notifyHidePreview) { onUpdateNotifyPref("notifyHidePreview", it) }
                        }
                    }
                }

                // Settings -> About Smart Study & App Sharing
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_about_card"),
                        onClick = onOpenAbout
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("About $OFFICIAL_APP_NAME", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Created by $OFFICIAL_CREATOR_NAME ($OFFICIAL_CREATOR_INSTAGRAM_HANDLE)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_help_card"),
                        onClick = { showHelpDialog = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ext.mintProgress.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Help, contentDescription = null, tint = ext.mintProgress)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Help & Study Workspace Guide", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Offline sync, PDF reader, focus timer & calculator tips",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_invite_card"),
                        onClick = onOpenInvite
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ext.coralAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = ext.coralAccent)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Invite Friends & Share App", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Share invite link, WhatsApp message, or official APK",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        shape = RoundedCornerShape(SmartRadius.md),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("delete_account_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Delete Account & Local Data", fontWeight = FontWeight.SemiBold)
                    }
                }

                item {
                    Button(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(SmartRadius.md),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Delete Smart Study Account?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This permanently deletes your public profile, private settings, username claim, and offline local study data on this device. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("Delete Account")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Configure App Lock PIN", fontWeight = FontWeight.Bold) },
            text = {
                SmartTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                    label = "4–8 digits (blank disables PIN)",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Save",
                    onClick = {
                        if (pin.isBlank() || pin.length >= 4) {
                            onSetAppPin(pin.ifBlank { null })
                            showPinDialog = false
                        }
                    },
                    enabled = pin.isBlank() || pin.length >= 4
                )
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDisclosure) {
        AlertDialog(
            onDismissRequest = { showDisclosure = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Privacy & Admin Access Disclosure", fontWeight = FontWeight.Bold) },
            text = { Text(PRIVACY_DISCLOSURE_TEXT, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { showDisclosure = false }) { Text("Close") } }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Smart Study Help & Guide", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "• Offline Sync: Notes, Tasks, Timetable, Flashcards, and PDFs work offline and queue automatic cloud sync when online.\n" +
                        "• Focus Timer & Goals: Set your daily study target and start 25m/15m focus sessions directly on the Study Dashboard.\n" +
                        "• Security & Privacy: App Lock PIN, Biometric Unlock, and Screen Privacy (FLAG_SECURE) protect your study data on-device.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = { TextButton(onClick = { showHelpDialog = false }) { Text("Got it") } }
        )
    }

    if (showLogs) {
        AlertDialog(
            onDismissRequest = { showLogs = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Security Activity Logs", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(securityLogs, key = { it.id }) { log ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(log.eventType, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(log.details, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLogs = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

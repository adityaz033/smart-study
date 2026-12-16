package com.example.ui.study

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import com.example.data.model.UserPrivate
import com.example.data.model.UserProfile
import com.example.data.remote.MediaCompressionHelper
import com.example.data.remote.UserRole
import com.example.ui.components.GlassCard
import com.example.ui.components.OFFICIAL_APP_NAME
import com.example.ui.components.OFFICIAL_TAGLINE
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

/**
 * Clean Study-only Account Profile for the Normal Smart Study experience.
 * Intentionally excludes social friends, followers, collections, feed, stories, streaks, and scores.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NormalProfileScreen(
    myProfile: UserProfile?,
    myPrivate: UserPrivate?,
    userRole: UserRole,
    notesCount: Int,
    tasksCount: Int,
    completedTasksCount: Int,
    flashcardsCount: Int,
    pdfsCount: Int,
    timetableCount: Int,
    onBack: () -> Unit,
    onUpdateProfile: (String, String, String?) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    var showEdit by remember { mutableStateOf(false) }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .testTag("normal_profile_screen"),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Study Profile",
                    subtitle = "$OFFICIAL_APP_NAME • $OFFICIAL_TAGLINE",
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("normal_profile_settings_button")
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
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(SmartSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(SmartRadius.lg),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.peachAccent.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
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
                                        displayName = myProfile?.displayName ?: "Student",
                                        avatarBase64 = myProfile?.avatarData ?: "",
                                        size = 68.dp,
                                        online = true
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = myProfile?.displayName ?: "Smart Study Learner",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "@${myProfile?.username ?: "student"}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.88f)
                                        )
                                        if (!myProfile?.bio.isNullOrBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = myProfile.bio,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.88f)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showEdit = true },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.24f))
                                            .testTag("normal_profile_edit_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Edit study profile",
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
                                VerificationBadge(myPrivate?.emailVerified == true, "Email")
                                VerificationBadge(myPrivate?.mobileStatus == "verified", "Mobile")
                                StatusPill(
                                    text = when (userRole) {
                                        UserRole.SUPER_ADMIN -> "Super Admin"
                                        UserRole.ADMIN -> "Admin"
                                        UserRole.NORMAL_USER -> "Student Account"
                                    },
                                    color = if (userRole.isAdminAccessAllowed) ext.goldAccent else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                item {
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                    ) {
                        SmartSectionHeader(title = "Account Details")
                        Spacer(Modifier.height(8.dp))
                        AccountDetailRow("Email", myPrivate?.email?.ifBlank { "Not available" } ?: "Not available")
                        AccountDetailRow(
                            "Mobile",
                            myPrivate?.mobileNumber?.ifBlank { "Not added" } ?: "Not added"
                        )
                        AccountDetailRow(
                            "Account Status",
                            (myProfile?.accountStatus ?: "active").replaceFirstChar { it.uppercase() }
                        )
                    }
                }

                item {
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                    ) {
                        SmartSectionHeader(title = "Study Workspace Summary")
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StudyMetricChip("$notesCount", "Notes", Modifier.weight(1f))
                            StudyMetricChip("$completedTasksCount/$tasksCount", "Tasks", Modifier.weight(1f))
                            StudyMetricChip("$flashcardsCount", "Cards", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StudyMetricChip("$pdfsCount", "PDFs", Modifier.weight(1f))
                            StudyMetricChip("$timetableCount", "Classes", Modifier.weight(1f))
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmartSecondaryButton(
                            text = "App Settings & Security",
                            onClick = onOpenSettings,
                            icon = Icons.Filled.Shield,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("normal_profile_open_settings_cta")
                        )
                        SmartSecondaryButton(
                            text = "About $OFFICIAL_APP_NAME",
                            onClick = onOpenAbout,
                            icon = Icons.Filled.Info,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("normal_profile_open_about_cta")
                        )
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
            title = { Text("Edit Study Profile", fontWeight = FontWeight.Bold) },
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
                        label = "Study Focus / Goal",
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
                    onClick = {
                        onUpdateProfile(name, bio, avatar)
                        showEdit = false
                    },
                    enabled = name.isNotBlank()
                )
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AccountDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun StudyMetricChip(value: String, label: String, modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

package com.example.ui.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SecretChatPrefs
import com.example.data.model.AppConfig
import com.example.data.model.UserPrivate
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartSpacing

@Composable
fun SocialSettingsScreen(
    appConfig: AppConfig,
    myPrivate: UserPrivate?,
    secretChatPrefs: SecretChatPrefs,
    onBack: () -> Unit,
    onUpdateNotifyPref: (String, Boolean) -> Unit,
    onOpenSecretChatSecurity: () -> Unit,
    onOpenSocialPolicy: () -> Unit,
    onLockAndExitToStudy: () -> Unit,
    onUpdateCameraPrefs: (Boolean?, Boolean?, Boolean?) -> Unit = { _, _, _ -> },
    onOpenMemories: (() -> Unit)? = null
) {
    val ext = LocalSmartStudyColors.current
    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("social_settings_screen"),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Social Settings",
                    subtitle = "Camera, messaging, safety & session controls",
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("social_settings_camera_card"),
                        accentBorder = ext.coralAccent.copy(alpha = 0.35f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = ext.coralAccent)
                            Text("Camera & Lens Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        SocialToggleRow(
                            label = "Show 3x3 Rule-of-Thirds Grid",
                            checked = secretChatPrefs.cameraShowGridDefault,
                            testTag = "social_setting_camera_grid"
                        ) { onUpdateCameraPrefs(it, null, null) }
                        SocialToggleRow(
                            label = "Lightweight Lens Mode (Battery Saver)",
                            checked = secretChatPrefs.cameraLightweightMode,
                            testTag = "social_setting_camera_lightweight"
                        ) { onUpdateCameraPrefs(null, it, null) }
                        SocialToggleRow(
                            label = "Preserve Full Original Media Aspect Ratio",
                            checked = secretChatPrefs.cameraSaveOriginalAspect,
                            testTag = "social_setting_camera_aspect"
                        ) { onUpdateCameraPrefs(null, null, it) }
                        if (onOpenMemories != null) {
                            Spacer(Modifier.height(8.dp))
                            SmartSecondaryButton(
                                text = "Open Memories Vault",
                                onClick = onOpenMemories,
                                icon = Icons.Filled.PhotoLibrary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("social_settings_memories_button")
                            )
                        }
                    }
                }

                if (myPrivate != null) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Social & Chat Notification Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(6.dp))
                            SocialToggleRow("1:1 Messages", myPrivate.notifyMessages) { onUpdateNotifyPref("notifyMessages", it) }
                            SocialToggleRow("Group Chats", myPrivate.notifyGroups) { onUpdateNotifyPref("notifyGroups", it) }
                            SocialToggleRow("Friend Requests", myPrivate.notifyFriends) { onUpdateNotifyPref("notifyFriends", it) }
                            SocialToggleRow("24h Stories", myPrivate.notifyStories) { onUpdateNotifyPref("notifyStories", it) }
                            SocialToggleRow("Likes & Comments", myPrivate.notifyLikes) {
                                onUpdateNotifyPref("notifyLikes", it)
                                onUpdateNotifyPref("notifyComments", it)
                            }
                            SocialToggleRow("Voice Calls", myPrivate.notifyCalls) { onUpdateNotifyPref("notifyCalls", it) }
                            SocialToggleRow("Hide Social Previews Outside Studio", myPrivate.notifyHidePreview) {
                                onUpdateNotifyPref("notifyHidePreview", it)
                            }
                        }
                    }
                }

                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentBorder = ext.mintProgress.copy(alpha = 0.4f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = ext.mintProgress)
                            Text("Privacy & Screenshot Transparency", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        StatusPill(
                            text = if (appConfig.screenshotNotificationsEnabled) "Screenshot Notices Active (Android 14+ OS)" else "Screenshot Notices Paused by Admin",
                            color = if (appConfig.screenshotNotificationsEnabled) ext.mintProgress else ext.goldAccent
                        )
                        Spacer(Modifier.height(6.dp))
                        val autoLockLabel = if (secretChatPrefs.autoLockTimeoutMillis <= 0L) "Immediate" else "${secretChatPrefs.autoLockTimeoutMillis / 1000L}s"
                        Text(
                            "Auto-lock timeout: $autoLockLabel • Policy v${effectiveRequiredPolicyVersion(appConfig)}\nWallpaper, Disappearing Messages, Mute & Chat Lock PIN live inside each Chat's menu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        SmartSecondaryButton(
                            text = "Social Terms & Safety Policy",
                            onClick = onOpenSocialPolicy,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        SmartSecondaryButton(
                            text = "Calculator Trigger & PIN Security",
                            onClick = onOpenSecretChatSecurity,
                            icon = Icons.Filled.Security,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("social_settings_security_button")
                        )
                    }
                }

                item {
                    SmartPrimaryButton(
                        text = "Lock & Exit to Smart Study",
                        onClick = onLockAndExitToStudy,
                        icon = Icons.Filled.Lock,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("social_settings_lock_exit_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun SocialToggleRow(
    label: String,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

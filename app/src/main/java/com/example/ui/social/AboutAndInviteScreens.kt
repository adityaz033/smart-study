package com.example.ui.social

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.BuildConfig
import com.example.data.model.AppConfig
import com.example.ui.auth.PRIVACY_DISCLOSURE_TEXT
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.CreatorCreditFooter
import com.example.ui.components.GlassCard
import com.example.ui.components.OFFICIAL_APP_NAME
import com.example.ui.components.OFFICIAL_CREATOR_INSTAGRAM_HANDLE
import com.example.ui.components.OFFICIAL_CREATOR_NAME
import com.example.ui.components.OFFICIAL_TAGLINE
import com.example.ui.components.OfficialCreatorCreditCard
import com.example.ui.components.SimplifiedIconBadge
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius
import com.example.ui.theme.SmartSpacing
import java.io.File
import java.io.FileOutputStream

@Composable
fun AboutSmartStudyScreen(
    appConfig: AppConfig,
    onBack: () -> Unit,
    onOpenInvite: () -> Unit,
    onOpenSocialPolicy: () -> Unit = {}
) {
    val ext = LocalSmartStudyColors.current
    var activeLegalTitle by remember { mutableStateOf<String?>(null) }
    var activeLegalBody by remember { mutableStateOf("") }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "About $OFFICIAL_APP_NAME",
                    subtitle = OFFICIAL_TAGLINE,
                    onBack = onBack,
                    backTestTag = "about_back_button"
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
                item {
                    Card(
                        shape = RoundedCornerShape(SmartRadius.lg),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.peachAccent.copy(alpha = 0.75f)),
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
                                    BrandLogoBadge(appConfig = appConfig, size = 66.dp)
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            OFFICIAL_APP_NAME,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            OFFICIAL_TAGLINE,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill("v${BuildConfig.VERSION_NAME}", Color.White)
                                            SimplifiedIconBadge(size = 24.dp)
                                        }
                                    }
                                }
                            }
                            Text(
                                "Smart Study unifies offline-first study productivity tools (Notes, 5-in-1 Math Suite, Formula Book, Timetable, Tasks, Flashcards, Offline PDF Viewer) with private messaging, WebRTC 1:1 voice calling, Stories, Posts, Collections, and transparent Admin moderation.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(SmartSpacing.lg)
                            )
                        }
                    }
                }

                // Official Creator Credit — always visible regardless of Admin branding configuration
                item {
                    OfficialCreatorCreditCard()
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("App Information & Policies", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        SmartSecondaryButton(
                            text = "Privacy Policy",
                            onClick = {
                                activeLegalTitle = "Privacy Policy & Admin Access Disclosure"
                                activeLegalBody = SMART_STUDY_PRIVACY_POLICY_TEXT
                            },
                            icon = Icons.Filled.Shield,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("about_privacy_button")
                        )
                        Spacer(Modifier.height(8.dp))
                        SmartSecondaryButton(
                            text = "Terms of Service",
                            onClick = {
                                activeLegalTitle = "Terms of Service"
                                activeLegalBody = SMART_STUDY_TERMS_TEXT
                            },
                            icon = Icons.Filled.Gavel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("about_terms_button")
                        )
                        Spacer(Modifier.height(8.dp))
                        SmartSecondaryButton(
                            text = "Social Experience Terms & Safety Policy",
                            onClick = onOpenSocialPolicy,
                            icon = Icons.Filled.Shield,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("about_social_policy_button")
                        )
                        Spacer(Modifier.height(8.dp))
                        SmartSecondaryButton(
                            text = "Open Source Notices",
                            onClick = {
                                activeLegalTitle = "Open Source Notices"
                                activeLegalBody = OPEN_SOURCE_NOTICES_TEXT
                            },
                            icon = Icons.Filled.Description,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        SmartPrimaryButton(
                            text = "Invite Friends & Share Smart Study",
                            onClick = onOpenInvite,
                            icon = Icons.Filled.Share,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("about_invite_button")
                        )
                    }
                }

                item {
                    CreatorCreditFooter()
                }
            }
        }
    }

    val legalTitle = activeLegalTitle
    if (legalTitle != null) {
        AlertDialog(
            onDismissRequest = { activeLegalTitle = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text(legalTitle, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    item { Text(activeLegalBody, style = MaterialTheme.typography.bodyMedium) }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeLegalTitle = null }) { Text("Close") }
            }
        )
    }
}

@Composable
fun InviteFriendsScreen(
    appConfig: AppConfig,
    username: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    val shareLink = appConfig.apkDownloadUrl.ifBlank {
        appConfig.inviteBaseUrl.ifBlank { "https://github.com/adityazingade/smart-study/releases" }
    }
    val inviteMessage = buildString {
        append("Join me on $OFFICIAL_APP_NAME ($OFFICIAL_TAGLINE)!\n")
        append("Add me using @$username after signing in.\n")
        append("Download / Releases: $shareLink")
    }

    val apkFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            shareLocalApkViaFileProvider(context, uri)
        }
    }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Invite & Share App",
                    subtitle = OFFICIAL_APP_NAME,
                    onBack = onBack,
                    backTestTag = "invite_back_button"
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .testTag("invite_list"),
                contentPadding = PaddingValues(
                    start = SmartSpacing.lg,
                    end = SmartSpacing.lg,
                    top = SmartSpacing.sm,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(SmartSpacing.md)
            ) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            BrandLogoBadge(appConfig = appConfig, size = 54.dp)
                            Column(Modifier.weight(1f)) {
                                Text(OFFICIAL_APP_NAME, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(OFFICIAL_TAGLINE, style = MaterialTheme.typography.bodyMedium, color = ext.goldAccent)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                inviteMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Share Options", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))

                        SmartPrimaryButton(
                            text = "Share Invite Message",
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Join $OFFICIAL_APP_NAME")
                                    putExtra(Intent.EXTRA_TEXT, inviteMessage)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share $OFFICIAL_APP_NAME Invite"))
                            },
                            icon = Icons.Filled.Share,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("invite_share_sheet_button")
                        )

                        Spacer(Modifier.height(8.dp))
                        SmartSecondaryButton(
                            text = "Share via WhatsApp",
                            onClick = {
                                val waIntent = Intent(Intent.ACTION_VIEW, ("https://wa.me/?text=" + Uri.encode(inviteMessage)).toUri())
                                runCatching { context.startActivity(waIntent) }.onFailure {
                                    val fallback = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, inviteMessage)
                                    }
                                    context.startActivity(Intent.createChooser(fallback, "Share via WhatsApp"))
                                }
                            },
                            icon = Icons.Filled.Campaign,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("invite_whatsapp_button")
                        )

                        Spacer(Modifier.height(8.dp))
                        SmartSecondaryButton(
                            text = "Copy Invite Message & Link",
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Smart Study Invite", inviteMessage))
                                Toast.makeText(context, "Invite link & message copied", Toast.LENGTH_SHORT).show()
                            },
                            icon = Icons.Filled.ContentCopy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("invite_copy_link_button")
                        )
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = ext.goldAccent)
                            Text("APK Sharing & App Updates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Installed version: v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Latest configured version: v${appConfig.latestVersionName.ifBlank { BuildConfig.VERSION_NAME }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (appConfig.latestVersionName.isNotBlank() && appConfig.latestVersionName != BuildConfig.VERSION_NAME) {
                                ext.mintProgress
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        if (appConfig.apkSha256.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Official APK SHA-256: ${appConfig.apkSha256}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Update Instructions: Open the official APK link configured by your Admin, enable 'Install unknown apps' for your browser when prompted by Android, verify the SHA-256 checksum if provided, and install the update.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmartSecondaryButton(
                                text = "Open Link",
                                onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, shareLink.toUri())) }
                                        .onFailure { Toast.makeText(context, "No browser found for $shareLink", Toast.LENGTH_SHORT).show() }
                                },
                                icon = Icons.Filled.Download,
                                modifier = Modifier.weight(1f)
                            )
                            SmartSecondaryButton(
                                text = "Share APK",
                                onClick = { apkFilePicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                                icon = Icons.Filled.Share,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_local_apk_button")
                            )
                        }
                    }
                }

                item {
                    CreatorCreditFooter()
                }
            }
        }
    }
}

private fun shareLocalApkViaFileProvider(context: Context, uri: Uri) {
    try {
        val outFile = File(context.cacheDir, "SmartStudy-shared.apk")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output -> input.copyTo(output) }
        }
        val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Smart Study APK"))
    } catch (e: Exception) {
        Toast.makeText(context, "Unable to share APK: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

val SMART_STUDY_PRIVACY_POLICY_TEXT =
    PRIVACY_DISCLOSURE_TEXT + "\n\n" +
        "5. Data Stored: Public community profiles contain no PII. Private email, optional mobile number, verification status, security logs, and notification preferences are stored in owner/Admin-restricted documents.\n\n" +
        "6. Permissions: Camera and microphone permissions are requested only when taking photos or using voice/call features. Media picking uses zero-permission Android Photo Picker.\n\n" +
        "7. Self-Service Account Deletion: You may delete your Smart Study account profile, private record, username claim, and local offline cache anytime from Settings."

val SMART_STUDY_TERMS_TEXT =
    "Smart Study ($OFFICIAL_TAGLINE)\n\n" +
        "1. Acceptable Community Conduct: Zero tolerance for illegal content, CSAM/CSAE, non-consensual intimate media, harassment, threats, impersonation, malware, or spam. Reported content may be reviewed by authorized Admins.\n\n" +
        "2. Transparent Moderation: Admin access to stored conversations and Memories is disclosed to all members and generates an immutable audit log.\n\n" +
        "3. Policy Updates & Acceptance: Material Social Experience policy updates require reviewing and accepting the new version via \"I Agree\".\n\n" +
        "4. Offline Study Content: You retain ownership of your Notes, Tasks, Flashcards, and Timetable schedules.\n\n" +
        "Created by $OFFICIAL_CREATOR_NAME ($OFFICIAL_CREATOR_INSTAGRAM_HANDLE)."

val OPEN_SOURCE_NOTICES_TEXT =
    "Smart Study uses open-source libraries including:\n" +
        "• Jetpack Compose & Material 3 (Apache 2.0)\n" +
        "• AndroidX Room, DataStore, Credentials, Biometric, Navigation (Apache 2.0)\n" +
        "• Firebase Android SDKs: Auth, Firestore, Messaging (Apache 2.0)\n" +
        "• Stream WebRTC Android (MIT / WebRTC BSD)\n" +
        "• Coil Image Loading (Apache 2.0)\n" +
        "• Kotlin Coroutines & Serialization (Apache 2.0)"

package com.example.ui.social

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppConfig
import com.example.data.model.UserPrivate
import com.example.ui.components.CreatorCreditFooter
import com.example.ui.components.GlassCard
import com.example.ui.components.OFFICIAL_APP_NAME
import com.example.ui.components.OFFICIAL_CREATOR_INSTAGRAM_HANDLE
import com.example.ui.components.OFFICIAL_CREATOR_NAME
import com.example.ui.components.OFFICIAL_TAGLINE
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius
import com.example.ui.theme.SmartSpacing

const val SOCIAL_EXPERIENCE_POLICY_VERSION = "2026.12.1"

data class SocialPolicySection(
    val number: Int,
    val title: String,
    val points: List<String>
)

val SOCIAL_EXPERIENCE_POLICY_SECTIONS: List<SocialPolicySection> = listOf(
    SocialPolicySection(
        number = 1,
        title = "About the Social Experience",
        points = listOf(
            "Smart Study includes a dedicated Social Experience accessible through the authorized Calculator Secret Entry and authentication system alongside community Feed, Stories, Explore, Profiles, and Friends.",
            "It provides private 1:1 and group messaging, photo and voice sharing, 24-hour Stories, Memories, Profiles, Friends, and moderation safety controls."
        )
    ),
    SocialPolicySection(
        number = 2,
        title = "Memories – Photos & Personal Collections",
        points = listOf(
            "Users can save their own photos, personal notes, and custom collections inside Memories for private organization and owner access.",
            "Authorized Admins may access stored Memories for content safety, harmful-content review, reported-content investigation, or platform moderation, as disclosed in this policy.",
            "Admin access to Memories requires fresh authentication, verified Admin authorization, a legitimate safety purpose, and records an immutable entry in Admin Audit Logs.",
            "Users must never upload illegal, harmful, abusive, exploitative, or prohibited content. Content may be restricted or removed under law and platform rules."
        )
    ),
    SocialPolicySection(
        number = 3,
        title = "Private Chats & Messaging",
        points = listOf(
            "Users can exchange private messages, photos, voice notes, and supported study documents, with message replies, reactions, editing, deletion, disappearing timers, delivery/read indicators, and per-chat wallpapers.",
            "Harassment, threats, illegal sharing, scams, and abusive content are strictly prohibited in private and group conversations.",
            "Disappearing timers hide expired messages from chat views but cannot guarantee recipients did not save or photograph content before expiry. Stored chats are accessible to authorized Admins for moderation with immutable audit logging."
        )
    ),
    SocialPolicySection(
        number = 4,
        title = "Screenshot Notifications",
        points = listOf(
            "When enabled in platform settings and supported by your Android OS version and device capabilities (Android 14+ capture detection when Screen Privacy FLAG_SECURE is off), capturing a screenshot in an active chat posts a visible alert such as \"[Username] took a screenshot.\"",
            "Smart Study cannot guarantee screenshot detection on all Android versions or against external cameras, other devices, or modified operating systems.",
            "Admin controls for Screenshot Notifications are applied transparently so users can see when alerts are active or disabled."
        )
    ),
    SocialPolicySection(
        number = 5,
        title = "Chat Wallpapers & Personalization",
        points = listOf(
            "Users can customize individual conversation themes and wallpapers inside their chats.",
            "Wallpaper themes personalize chat presentation cleanly without exposing private content outside authorized participants."
        )
    ),
    SocialPolicySection(
        number = 6,
        title = "Profiles & Friends",
        points = listOf(
            "Users create profiles with a unique username, display name, optional bio, and optional avatar image.",
            "Users may send, accept, or reject friend requests, follow members, manage Close Friends, block users, and submit reports for moderation.",
            "Impersonation, fake identities, or misleading profiles are prohibited."
        )
    ),
    SocialPolicySection(
        number = 7,
        title = "Stories & Social Features",
        points = listOf(
            "Users can share 24-hour Stories and choose audience visibility (Friends or Close Friends).",
            "Do not redistribute private or Close Friends content without the creator's permission."
        )
    ),
    SocialPolicySection(
        number = 8,
        title = "Camera, Gallery & Permissions",
        points = listOf(
            "Camera and microphone permissions are requested at runtime only when you choose to take a photo or record voice/call audio.",
            "Gallery photo selection uses the zero-permission Android Photo Picker without requesting broad device storage permissions.",
            "Photo sharing, captions, and chat wallpaper themes operate strictly according to supported device and OS capabilities."
        )
    ),
    SocialPolicySection(
        number = 9,
        title = "Admin Rights & Content Moderation",
        points = listOf(
            "Authorized Admins enforce safety through the Admin Control Panel, including user status moderation, group management, report resolution, Disclosed Chat Viewer, and Disclosed Memories Safety Review.",
            "Every Admin inspection of private chats or Memories requires verified Admin credentials and writes an immutable entry to admin_logs.",
            "Personal misuse of Admin inspection tools outside disclosed safety, moderation, or user-requested support is strictly prohibited. Users may submit appeals or safety inquiries via in-app reports or official creator contact channels."
        )
    ),
    SocialPolicySection(
        number = 10,
        title = "Content Safety",
        points = listOf(
            "Smart Study enforces zero tolerance for illegal content, child sexual abuse material or exploitation (CSAM/CSAE), non-consensual intimate imagery, violent threats, harassment, hate speech, malware, phishing, and scams.",
            "Report harmful content or accounts immediately from Feed, Chats, Memories, or Profiles so authorized moderators can investigate."
        )
    ),
    SocialPolicySection(
        number = 11,
        title = "Data & Privacy",
        points = listOf(
            "Data is protected via HTTPS/TLS in transit, Google Sign-In authentication, owner/Admin Firestore Security Rules, and audit logs.",
            "Smart Study explicitly discloses that stored messages, Memories, and social media are NOT end-to-end encrypted (E2EE) so server-side moderation and safety review remain possible.",
            "You can permanently delete your profile, private records, username claim, and local cached data anytime from Settings → Delete Account & Local Data."
        )
    ),
    SocialPolicySection(
        number = 12,
        title = "User Responsibility",
        points = listOf(
            "You are responsible for the content you upload, save in Memories, share in Stories/Feed, or send in chats, and for obeying applicable laws and platform rules.",
            "Report suspicious, abusive, or unsafe activity promptly."
        )
    ),
    SocialPolicySection(
        number = 13,
        title = "Policy Updates",
        points = listOf(
            "Smart Study versions these Terms & Conditions and Safety Policies (current release: v$SOCIAL_EXPERIENCE_POLICY_VERSION).",
            "When important terms or safety disclosures change, Smart Study will prompt you to review the updated policy and confirm \"I Agree\" again before continuing in the Social Experience."
        )
    ),
    SocialPolicySection(
        number = 14,
        title = "Acceptance",
        points = listOf(
            "By tapping \"I Agree\", you confirm that you have read, understood, and accepted the Smart Study Social Experience Terms & Conditions, Privacy & Safety Policy, including disclosed Admin moderation access to chats and Memories."
        )
    )
)

fun effectiveRequiredPolicyVersion(config: AppConfig): String =
    config.requiredTermsVersion.trim().ifBlank { SOCIAL_EXPERIENCE_POLICY_VERSION }

fun hasAcceptedSocialPolicy(
    localAcceptedVersion: String,
    userPrivate: UserPrivate?,
    requiredVersion: String
): Boolean {
    if (requiredVersion.isBlank()) return true
    val localMatch = localAcceptedVersion.trim() == requiredVersion.trim()
    val remoteMatch = userPrivate?.socialTermsVersionAccepted?.trim() == requiredVersion.trim() &&
        userPrivate.socialTermsAcceptedAtMillis > 0L
    return localMatch || remoteMatch
}

val SOCIAL_EXPERIENCE_FULL_POLICY_TEXT: String by lazy {
    buildString {
        append("$OFFICIAL_APP_NAME – SOCIAL EXPERIENCE\n")
        append("Terms & Conditions, Privacy & Safety Policy (v$SOCIAL_EXPERIENCE_POLICY_VERSION)\n\n")
        SOCIAL_EXPERIENCE_POLICY_SECTIONS.forEach { section ->
            append("${section.number}. ${section.title}\n")
            section.points.forEach { bullet ->
                append("• $bullet\n")
            }
            append("\n")
        }
        append("$OFFICIAL_APP_NAME – $OFFICIAL_TAGLINE\n")
        append("Created by $OFFICIAL_CREATOR_NAME ($OFFICIAL_CREATOR_INSTAGRAM_HANDLE)")
    }
}

@Composable
fun SocialExperiencePolicyScreen(
    requiredVersion: String,
    requiresConsent: Boolean,
    previouslyAcceptedVersion: String = "",
    acceptedAtMillis: Long = 0L,
    screenshotNotificationsEnabled: Boolean = true,
    isSubmitting: Boolean = false,
    onAgree: (() -> Unit)? = null,
    onDeclineOrBack: () -> Unit
) {
    val ext = LocalSmartStudyColors.current
    val isPolicyUpdateReconsent = requiresConsent &&
        previouslyAcceptedVersion.isNotBlank() &&
        previouslyAcceptedVersion != requiredVersion

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .testTag("social_policy_screen"),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Social Experience Policy",
                    subtitle = "Terms, Privacy & Safety • v$requiredVersion",
                    onBack = onDeclineOrBack,
                    backTestTag = "social_policy_back_button"
                )
            },
            bottomBar = {
                if (requiresConsent && onAgree != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        shadowElevation = 8.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SmartSpacing.lg, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                if (isPolicyUpdateReconsent) {
                                    "Our Terms & Safety Policy updated from v$previouslyAcceptedVersion to v$requiredVersion. Please review and tap \"I Agree\" to continue."
                                } else {
                                    "By tapping \"I Agree\", you accept all 14 sections of the Social Experience Terms, Privacy & Disclosed Safety Moderation Policy."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SmartSecondaryButton(
                                    text = "Decline",
                                    onClick = onDeclineOrBack,
                                    enabled = !isSubmitting,
                                    modifier = Modifier
                                        .weight(0.4f)
                                        .testTag("social_policy_decline_button")
                                )
                                SmartPrimaryButton(
                                    text = "I Agree",
                                    onClick = onAgree,
                                    loading = isSubmitting,
                                    icon = Icons.Filled.CheckCircle,
                                    modifier = Modifier
                                        .weight(0.6f)
                                        .testTag("social_policy_agree_button")
                                )
                            }
                        }
                    }
                }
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
                    bottom = if (requiresConsent) 24.dp else 36.dp
                ),
                verticalArrangement = Arrangement.spacedBy(SmartSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        accentBorder = ext.coralAccent.copy(alpha = 0.45f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ext.softPink),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Gavel,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "$OFFICIAL_APP_NAME – Social Experience",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Terms & Conditions, Privacy & Safety Policy",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill("Version $requiredVersion", MaterialTheme.colorScheme.primary)
                            if (isPolicyUpdateReconsent) {
                                StatusPill("Updated Terms", ext.coralAccent)
                            } else if (!requiresConsent && previouslyAcceptedVersion == requiredVersion) {
                                StatusPill(
                                    text = "Agreed",
                                    color = ext.mintProgress,
                                    icon = Icons.Filled.VerifiedUser
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(SmartRadius.md),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = if (screenshotNotificationsEnabled) ext.mintProgress else ext.goldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (screenshotNotificationsEnabled) {
                                        "Live Transparency Status: Chat Screenshot Notifications are ENABLED by Admin (subject to Android 14+ OS capability and Screen Privacy toggle)."
                                    } else {
                                        "Live Transparency Status: Chat Screenshot Notifications are currently DISABLED in Admin Configuration."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!requiresConsent && acceptedAtMillis > 0L && previouslyAcceptedVersion.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Info, contentDescription = null, tint = ext.mintProgress, modifier = Modifier.size(16.dp))
                                Text(
                                    "You accepted policy v$previouslyAcceptedVersion.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.mintProgress
                                )
                            }
                        }
                    }
                }

                items(SOCIAL_EXPERIENCE_POLICY_SECTIONS, key = { it.number }) { section ->
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .testTag("social_policy_section_${section.number}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(ext.softPink),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = section.number.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            section.points.forEach { point ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "•",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.coralAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = point,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                    ) {
                        CreatorCreditFooter()
                    }
                }
            }
        }
    }
}

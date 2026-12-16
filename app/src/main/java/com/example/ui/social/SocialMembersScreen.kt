package com.example.ui.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FriendRequest
import com.example.data.model.Friendship
import com.example.data.model.UserBlock
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartSectionHeader
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius
import com.example.ui.theme.SmartSpacing

@Composable
fun SocialMembersScreen(
    currentUserId: String,
    communityProfiles: List<UserProfile>,
    friendRequests: List<FriendRequest>,
    friendships: List<Friendship>,
    blockedUsers: List<UserBlock>,
    followingUids: Set<String>,
    onRespondFriendRequest: (FriendRequest, Boolean) -> Unit,
    onSendFriendRequest: (UserProfile) -> Unit,
    onToggleCloseFriend: (Friendship) -> Unit,
    onToggleFollow: (UserProfile) -> Unit,
    onOpenChatWith: (UserProfile) -> Unit,
    onStartVoiceCall: (UserProfile) -> Unit,
    onUnblockUser: (String) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    var search by remember { mutableStateOf("") }
    val profileById = remember(communityProfiles) { communityProfiles.associateBy { it.userId } }
    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedId }.toSet() }
    val friendUids = remember(friendships, currentUserId) {
        friendships.flatMap { it.userIds }.filter { it != currentUserId }.toSet()
    }
    val incomingRequests = remember(friendRequests, currentUserId) {
        friendRequests.filter { it.toUid == currentUserId && it.status == "pending" }
    }
    val discoverPeople = remember(communityProfiles, search, currentUserId, friendUids, blockedIds) {
        communityProfiles.filter {
            it.userId != currentUserId &&
                it.accountStatus == "active" &&
                !blockedIds.contains(it.userId) &&
                !friendUids.contains(it.userId) &&
                (search.isBlank() || it.displayName.contains(search, ignoreCase = true) || it.username.contains(search, ignoreCase = true))
        }
    }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("social_members_screen"),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Members & Friends",
                    subtitle = "${friendships.size} friends • ${incomingRequests.size} requests"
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SmartTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = "Find members by name or @username...",
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("members_search_input")
                    )
                }

                if (incomingRequests.isNotEmpty()) {
                    item { SmartSectionHeader(title = "Friend Requests (${incomingRequests.size})") }
                    items(incomingRequests, key = { it.id }) { req ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(req.fromName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("@${req.fromUsername}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onRespondFriendRequest(req, false) }, shape = RoundedCornerShape(SmartRadius.pill)) {
                                        Text("Decline")
                                    }
                                    Button(onClick = { onRespondFriendRequest(req, true) }, shape = RoundedCornerShape(SmartRadius.pill)) {
                                        Text("Accept")
                                    }
                                }
                            }
                        }
                    }
                }

                item { SmartSectionHeader(title = "Your Friends & Streaks (${friendships.size})") }
                if (friendships.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No friends added yet",
                            subtitle = "Use Quick Add below to connect with fellow learners.",
                            icon = Icons.Filled.Group
                        )
                    }
                } else {
                    items(friendships, key = { it.id }) { fs ->
                        val otherUid = fs.userIds.firstOrNull { it != currentUserId }
                        val friend = otherUid?.let { profileById[it] } ?: return@items
                        val isClose = fs.closeFriendUids.contains(currentUserId)
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    UserAvatar(friend.displayName, friend.avatarData, size = 44.dp, online = friend.online)
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(friend.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            if (fs.streakCount > 0L) {
                                                StatusPill("🔥 ${fs.streakCount}", ext.goldAccent)
                                            }
                                            if (isClose) {
                                                StatusPill("Close", ext.mintProgress)
                                            }
                                        }
                                        Text("@${friend.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onToggleCloseFriend(fs) }) {
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = "Toggle Close Friend",
                                            tint = if (isClose) ext.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onOpenChatWith(friend) }) {
                                        Icon(Icons.Filled.ChatBubbleOutline, contentDescription = "Open chat", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onStartVoiceCall(friend) }) {
                                        Icon(Icons.Filled.Call, contentDescription = "Voice call", tint = ext.mintProgress)
                                    }
                                }
                            }
                        }
                    }
                }

                item { SmartSectionHeader(title = "Quick Add Members (${discoverPeople.size})") }
                if (discoverPeople.isEmpty()) {
                    item {
                        Text(
                            "No other matching members right now.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(discoverPeople, key = { it.userId }) { person ->
                        val isFollowing = followingUids.contains(person.userId)
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    UserAvatar(person.displayName, person.avatarData, size = 42.dp, online = person.online)
                                    Column {
                                        Text(person.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "@${person.username} • ⚡ ${person.sparkScore}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { onToggleFollow(person) }, shape = RoundedCornerShape(SmartRadius.pill)) {
                                        Text(if (isFollowing) "Following" else "Follow")
                                    }
                                    Button(onClick = { onSendFriendRequest(person) }, shape = RoundedCornerShape(SmartRadius.pill)) {
                                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add")
                                    }
                                }
                            }
                        }
                    }
                }

                if (blockedUsers.isNotEmpty()) {
                    item { SmartSectionHeader(title = "Blocked Users (${blockedUsers.size})") }
                    items(blockedUsers, key = { it.id }) { blk ->
                        val prof = profileById[blk.blockedId]
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(prof?.displayName ?: blk.blockedId)
                                TextButton(onClick = { onUnblockUser(blk.id) }) { Text("Unblock") }
                            }
                        }
                    }
                }
            }
        }
    }
}

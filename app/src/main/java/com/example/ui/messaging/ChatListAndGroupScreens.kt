package com.example.ui.messaging

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.automirrored.filled.PhoneMissed
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.model.CallSession
import com.example.data.model.Conversation
import com.example.data.model.MemoryItem
import com.example.data.model.UserBlock
import com.example.data.model.UserProfile
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalSmartStudyColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatListScreen(
    currentUserId: String,
    conversations: List<Conversation>,
    communityProfiles: List<UserProfile>,
    callHistory: List<CallSession>,
    blockedUsers: List<UserBlock>,
    chatLocksMap: Map<String, String>,
    onVerifyChatPin: (String, String) -> Boolean,
    onBack: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onStartDirectChat: (String, String) -> Unit,
    onCreateGroup: (String, List<String>) -> Unit,
    onStartVoiceCall: (String, String) -> Unit,
    memories: List<MemoryItem> = emptyList(),
    onSaveMemory: (title: String, caption: String, collectionName: String, imageUri: Uri?) -> Unit = { _, _, _, _ -> },
    onDeleteMemory: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    var tab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var memoryCollectionFilter by remember { mutableStateOf("All") }
    var showNewDirect by remember { mutableStateOf(false) }
    var showNewGroup by remember { mutableStateOf(false) }
    var showAddMemory by remember { mutableStateOf(false) }
    var lockedTarget by remember { mutableStateOf<Conversation?>(null) }
    var pinAttempt by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedId }.toSet() }
    val profileById = remember(communityProfiles) { communityProfiles.associateBy { it.userId } }

    val filteredChats = remember(conversations, search, profileById) {
        conversations.filter { conv ->
            val displayName = resolveConvDisplayName(conv, currentUserId, profileById)
            search.isBlank() || displayName.contains(search, ignoreCase = true) ||
                conv.lastMessageText.contains(search, ignoreCase = true)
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
                    title = "Secret Chat",
                    subtitle = "${conversations.size} private conversations",
                    onBack = onBack,
                    backTestTag = "secret_chat_back_button",
                    actions = {
                        IconButton(
                            onClick = { showNewGroup = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("create_group_button")
                        ) {
                            Icon(Icons.Filled.GroupAdd, contentDescription = "Create group")
                        }
                    }
                )
            },
            floatingActionButton = {
                if (tab == 0 || tab == 2) {
                    FloatingActionButton(
                        onClick = { if (tab == 0) showNewDirect = true else showAddMemory = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag(if (tab == 0) "new_chat_fab" else "add_memory_fab")
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = if (tab == 0) "New private chat" else "Save Memory"
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        label = { Text("Chats (${conversations.size})") },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        label = { Text("Voice Calls (${callHistory.size})") },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = tab == 2,
                        onClick = { tab = 2 },
                        label = { Text("Memories (${memories.size})") },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("secret_tab_memories")
                    )
                }

                if (tab == 0) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmartTextField(
                            value = search,
                            onValueChange = { search = it },
                            label = "Search messages or people...",
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_search_input")
                        )

                        if (filteredChats.isEmpty()) {
                            EmptyStateCard(
                                title = "No private chats yet",
                                subtitle = "Tap + to start a 1:1 conversation or create a group with friends.",
                                icon = Icons.Filled.ChatBubbleOutline
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 88.dp)
                            ) {
                                items(filteredChats, key = { it.id }) { conv ->
                                    val otherUid = conv.participantUids.firstOrNull { it != currentUserId }
                                    val otherProfile = otherUid?.let { profileById[it] }
                                    val title = resolveConvDisplayName(conv, currentUserId, profileById)
                                    val isLocked = chatLocksMap.containsKey(conv.id)
                                    val isBlocked = otherUid != null && blockedIds.contains(otherUid)

                                    GlassCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("conv_item_${conv.id}"),
                                        accentBorder = if (isLocked) ext.goldAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.75f),
                                        onClick = {
                                            if (isLocked) {
                                                pinAttempt = ""
                                                pinError = null
                                                lockedTarget = conv
                                            } else {
                                                onOpenConversation(conv.id)
                                            }
                                        }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            UserAvatar(
                                                displayName = title,
                                                avatarBase64 = if (conv.type == "direct") otherProfile?.avatarData ?: "" else conv.photoData,
                                                size = 48.dp,
                                                online = if (conv.type == "direct") otherProfile?.online else null
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        title,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (isLocked) {
                                                        Icon(
                                                            Icons.Filled.Lock,
                                                            contentDescription = "Locked chat",
                                                            tint = ext.goldAccent,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                    if (isBlocked) {
                                                        StatusPill("Blocked", MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                                Text(
                                                    text = if (isLocked) "Locked conversation — tap to unlock"
                                                    else conv.lastMessageText.ifBlank { "Tap to start chatting" },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (conv.type == "direct" && otherProfile != null && !isBlocked) {
                                                IconButton(onClick = { onStartVoiceCall(otherProfile.userId, otherProfile.displayName) }) {
                                                    Icon(Icons.Filled.Call, contentDescription = "Voice call", tint = ext.mintProgress)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (tab == 1) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        if (callHistory.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No voice calls yet",
                                    subtitle = "1:1 WebRTC voice call history will appear here.",
                                    icon = Icons.Filled.Call
                                )
                            }
                        } else {
                            items(callHistory, key = { it.id }) { call ->
                                val isOutgoing = call.callerId == currentUserId
                                val peerName = if (isOutgoing) call.calleeName else call.callerName
                                val peerId = if (isOutgoing) call.calleeId else call.callerId
                                val missed = call.status in listOf("missed", "rejected")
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
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background((if (missed) ext.coralAccent else ext.mintProgress).copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    if (missed) Icons.AutoMirrored.Filled.PhoneMissed else Icons.AutoMirrored.Filled.PhoneCallback,
                                                    contentDescription = null,
                                                    tint = if (missed) ext.coralAccent else ext.mintProgress
                                                )
                                            }
                                            Column {
                                                Text(peerName.ifBlank { "Smart Study Member" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                val timeStr = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                                                    .format(Date(if (call.startedAtMillis > 0) call.startedAtMillis else System.currentTimeMillis()))
                                                Text(
                                                    "${if (isOutgoing) "Outgoing" else "Incoming"} • ${call.status} • ${call.durationSeconds}s • $timeStr",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onStartVoiceCall(peerId, peerName) }) {
                                            Icon(Icons.Filled.Call, contentDescription = "Call again", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val collectionNames = listOf("All", "Personal", "Study Snapshots", "Favorites")
                    val visibleMemories = remember(memories, memoryCollectionFilter) {
                        if (memoryCollectionFilter == "All") memories
                        else memories.filter { it.collectionName.equals(memoryCollectionFilter, ignoreCase = true) }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 92.dp)
                    ) {
                        item {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                accentBorder = ext.goldAccent.copy(alpha = 0.55f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.Shield, contentDescription = null, tint = ext.goldAccent)
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "Private Memories & Safety Notice",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Memories belong to your account for personal organization. Authorized Admins may access stored Memories for content safety moderation with mandatory audit logging.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                collectionNames.forEach { col ->
                                    FilterChip(
                                        selected = memoryCollectionFilter == col,
                                        onClick = { memoryCollectionFilter = col },
                                        label = { Text(col) },
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                }
                            }
                        }
                        if (visibleMemories.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Memories saved yet",
                                    subtitle = "Tap + to save a photo from gallery or capture with Camera into your private Memories.",
                                    icon = Icons.Filled.PhotoLibrary
                                )
                            }
                        } else {
                            items(visibleMemories, key = { it.id }) { mem ->
                                GlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("memory_item_${mem.id}"),
                                    accentBorder = if (mem.moderationStatus != "active") MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(mem.title.ifBlank { "Memory Snapshot" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                StatusPill(mem.collectionName.ifBlank { "Personal" }, MaterialTheme.colorScheme.primary)
                                                if (mem.moderationStatus != "active") {
                                                    StatusPill(mem.moderationStatus.uppercase(), MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                        IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete Memory", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    if (mem.moderationStatus != "active") {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            mem.moderationNote.ifBlank { "This Memory has been restricted or removed under Smart Study Content Safety policy." },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    } else {
                                        if (mem.mediaData.isNotBlank()) {
                                            Spacer(Modifier.height(8.dp))
                                            Base64ImagePreview(
                                                base64Data = mem.mediaData,
                                                contentDescription = mem.title.ifBlank { "Memory photo" },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(190.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                            )
                                        }
                                        if (mem.caption.isNotBlank()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(mem.caption, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewDirect) {
        val others = communityProfiles.filter { it.userId != currentUserId && !blockedIds.contains(it.userId) && it.accountStatus == "active" }
        AlertDialog(
            onDismissRequest = { showNewDirect = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Start 1:1 Private Chat", style = MaterialTheme.typography.headlineSmall) },
            text = {
                if (others.isEmpty()) {
                    Text("No other active members found yet.")
                } else {
                    LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(others, key = { it.userId }) { person ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        showNewDirect = false
                                        onStartDirectChat(person.userId, person.displayName)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                            ) {
                                UserAvatar(person.displayName, person.avatarData, size = 40.dp, online = person.online)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(person.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text("@${person.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showNewDirect = false }) { Text("Close") } }
        )
    }

    if (showNewGroup) {
        var groupTitle by remember { mutableStateOf("") }
        val selected = remember { mutableStateListOf<String>() }
        val others = communityProfiles.filter { it.userId != currentUserId && !blockedIds.contains(it.userId) && it.accountStatus == "active" }
        AlertDialog(
            onDismissRequest = { showNewGroup = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Create Study Group", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.imePadding()) {
                    SmartTextField(
                        value = groupTitle,
                        onValueChange = { groupTitle = it },
                        label = "Group Name *",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Select Members (${selected.size})", style = MaterialTheme.typography.labelLarge)
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(others, key = { it.userId }) { person ->
                            val checked = selected.contains(person.userId)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selected.remove(person.userId) else selected.add(person.userId)
                                    }
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    if (it) selected.add(person.userId) else selected.remove(person.userId)
                                })
                                Text("${person.displayName} (@${person.username})")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Create",
                    onClick = {
                        if (groupTitle.isNotBlank()) {
                            onCreateGroup(groupTitle, selected.toList())
                            showNewGroup = false
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showNewGroup = false }) { Text("Cancel") } }
        )
    }

    val locked = lockedTarget
    if (locked != null) {
        AlertDialog(
            onDismissRequest = { lockedTarget = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Locked Conversation", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.imePadding()) {
                    Text("Enter this chat's lock PIN to view messages.", style = MaterialTheme.typography.bodyMedium)
                    SmartTextField(
                        value = pinAttempt,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinAttempt = it },
                        label = "Chat PIN",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError != null) {
                        Text(pinError ?: "", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Unlock",
                    onClick = {
                        if (onVerifyChatPin(locked.id, pinAttempt)) {
                            val id = locked.id
                            lockedTarget = null
                            onOpenConversation(id)
                        } else {
                            pinError = "Incorrect chat PIN"
                            pinAttempt = ""
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { lockedTarget = null }) { Text("Cancel") } }
        )
    }

    if (showAddMemory) {
        var memTitle by remember { mutableStateOf("") }
        var memCaption by remember { mutableStateOf("") }
        var memCollection by remember { mutableStateOf("Personal") }
        var selectedUri by remember { mutableStateOf<Uri?>(null) }
        var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

        val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) selectedUri = uri
        }
        val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
            if (saved) selectedUri = pendingCameraUri
        }
        fun launchCameraCapture() {
            val file = File(context.cacheDir, "memory_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }
        val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) launchCameraCapture()
        }

        AlertDialog(
            onDismissRequest = { showAddMemory = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Save to Memories", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.imePadding()) {
                    SmartTextField(
                        value = memTitle,
                        onValueChange = { memTitle = it },
                        label = "Memory Title *",
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_title_input")
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Personal", "Study Snapshots", "Favorites").forEach { col ->
                            FilterChip(
                                selected = memCollection == col,
                                onClick = { memCollection = col },
                                label = { Text(col) }
                            )
                        }
                    }
                    SmartTextField(
                        value = memCaption,
                        onValueChange = { memCaption = it },
                        label = "Caption / Notes (Optional)",
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SmartSecondaryButton(
                            text = "Photo Picker",
                            onClick = { galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            icon = Icons.Filled.PhotoLibrary,
                            modifier = Modifier.weight(1f)
                        )
                        SmartSecondaryButton(
                            text = "Camera",
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchCameraCapture() else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                            },
                            icon = Icons.Filled.CameraAlt,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (selectedUri != null) {
                        StatusPill("Photo attached ✓", ext.mintProgress)
                    }
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Save Memory",
                    onClick = {
                        onSaveMemory(memTitle.ifBlank { "Memory Snapshot" }, memCaption, memCollection, selectedUri)
                        showAddMemory = false
                    },
                    enabled = selectedUri != null || memTitle.isNotBlank() || memCaption.isNotBlank(),
                    modifier = Modifier.testTag("save_memory_confirm_button")
                )
            },
            dismissButton = { TextButton(onClick = { showAddMemory = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun GroupInfoScreen(
    conversation: Conversation?,
    currentUserId: String,
    communityProfiles: List<UserProfile>,
    onBack: () -> Unit,
    onUpdateGroup: (title: String?, participants: List<String>?, admins: List<String>?) -> Unit
) {
    if (conversation == null) return
    val isAdmin = conversation.adminUids.contains(currentUserId)
    val profileById = remember(communityProfiles) { communityProfiles.associateBy { it.userId } }
    var renameText by remember(conversation.title) { mutableStateOf(conversation.title) }
    var showAddMember by remember { mutableStateOf(false) }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Group Info",
                    subtitle = "${conversation.participantUids.size} members",
                    onBack = onBack
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (isAdmin) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Group Name", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                SmartTextField(
                                    value = renameText,
                                    onValueChange = { renameText = it },
                                    label = "Title",
                                    modifier = Modifier.weight(1f)
                                )
                                SmartPrimaryButton(text = "Save", onClick = { onUpdateGroup(renameText, null, null) })
                            }
                        }
                    } else {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(conversation.title, style = MaterialTheme.typography.headlineSmall)
                            Text("${conversation.participantUids.size} members", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Members (${conversation.participantUids.size})", style = MaterialTheme.typography.titleMedium)
                        if (isAdmin) {
                            SmartSecondaryButton(text = "Add Member", onClick = { showAddMember = true })
                        }
                    }

                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(conversation.participantUids, key = { it }) { uid ->
                            val member = profileById[uid]
                            val memberIsAdmin = conversation.adminUids.contains(uid)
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
                                        UserAvatar(member?.displayName ?: "Member", member?.avatarData ?: "", size = 40.dp)
                                        Column {
                                            Text(member?.displayName ?: uid.take(10), style = MaterialTheme.typography.titleSmall)
                                            Text("@${member?.username ?: "member"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (memberIsAdmin) {
                                        StatusPill("Admin", MaterialTheme.colorScheme.primary)
                                    }
                                    if (isAdmin && uid != currentUserId) {
                                        Row {
                                            TextButton(onClick = {
                                                val nextAdmins = if (memberIsAdmin) conversation.adminUids - uid else conversation.adminUids + uid
                                                onUpdateGroup(null, null, nextAdmins)
                                            }) {
                                                Text(if (memberIsAdmin) "Demote" else "Make Admin")
                                            }
                                            TextButton(onClick = {
                                                onUpdateGroup(null, conversation.participantUids - uid, conversation.adminUids - uid)
                                            }) {
                                                Text("Remove", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SmartSecondaryButton(
                        text = "Leave Group",
                        onClick = {
                            onUpdateGroup(null, conversation.participantUids - currentUserId, conversation.adminUids - currentUserId)
                            onBack()
                        },
                        contentColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showAddMember) {
        val candidates = communityProfiles.filter { !conversation.participantUids.contains(it.userId) && it.accountStatus == "active" }
        AlertDialog(
            onDismissRequest = { showAddMember = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add Group Member") },
            text = {
                if (candidates.isEmpty()) Text("Everyone in the community is already in this group.")
                else {
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(candidates, key = { it.userId }) { c ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateGroup(null, conversation.participantUids + c.userId, null)
                                        showAddMember = false
                                    }
                                    .padding(10.dp)
                            ) {
                                Text("${c.displayName} (@${c.username})")
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddMember = false }) { Text("Close") } }
        )
    }
}

fun resolveConvDisplayName(conv: Conversation, currentUserId: String, profileById: Map<String, UserProfile>): String {
    if (conv.type == "group") return conv.title.ifBlank { "Study Group" }
    val otherUid = conv.participantUids.firstOrNull { it != currentUserId }
    return otherUid?.let { profileById[it]?.displayName } ?: conv.title.ifBlank { "Private Chat" }
}

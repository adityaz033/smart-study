package com.example.ui.messaging

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.UserProfile
import com.example.data.remote.MediaCompressionHelper
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartTextField
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalSmartStudyColors
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    conversation: Conversation?,
    messages: List<ChatMessage>,
    allConversations: List<Conversation>,
    currentUserId: String,
    myDisplayName: String,
    communityProfiles: List<UserProfile>,
    uploadProgress: Float?,
    isChatLocked: Boolean,
    isOnline: Boolean = true,
    onLoadMoreMessages: () -> Unit = {},
    onBack: () -> Unit,
    onOpenGroupInfo: () -> Unit,
    onStartVoiceCall: (String, String) -> Unit,
    onSendText: (Conversation, String, String, String, String) -> Unit,
    onSendImage: (Conversation, android.net.Uri, String) -> Unit,
    onSendDocument: (Conversation, android.net.Uri) -> Unit,
    onSendVoiceBytes: (Conversation, String, Long) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit,
    onMarkSeen: (List<ChatMessage>) -> Unit,
    onSetTyping: (Conversation, Boolean) -> Unit,
    onUpdateDisappearing: (Long) -> Unit,
    onPinMessage: (String) -> Unit,
    onUpdateWallpaper: (String) -> Unit,
    onSetChatLockPin: (String?) -> Unit,
    onBlockUser: (String) -> Unit,
    onReport: (String, String, String) -> Unit,
    onForwardToConv: (Conversation, ChatMessage) -> Unit,
    myUsername: String = "",
    screenshotNotificationsEnabled: Boolean = true,
    isScreenPrivacyBlockingCapture: Boolean = false,
    onSendScreenshotNotice: (Conversation, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    val profileById = remember(communityProfiles) { communityProfiles.associateBy { it.userId } }
    if (conversation == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Loading conversation...") }
        return
    }

    val title = resolveConvDisplayName(conversation, currentUserId, profileById)
    val otherUid = conversation.participantUids.firstOrNull { it != currentUserId }
    val otherProfile = otherUid?.let { profileById[it] }
    val typingOthers = conversation.typingUids.filter { it != currentUserId }

    var inputText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editingTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMsgForMenu by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var searchMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showTopMenu by remember { mutableStateOf(false) }
    var isMuted by remember(conversation.id) { mutableStateOf(false) }
    var showDisappearingDialog by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    // Audio recording state
    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordedFile by remember { mutableStateOf<File?>(null) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun startRecording() {
        try {
            val outFile = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(32000)
            r.setAudioSamplingRate(16000)
            r.setOutputFile(outFile.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            recordedFile = outFile
            isRecording = true
        } catch (_: Exception) {
            isRecording = false
        }
    }

    fun stopAndSendRecording() {
        try {
            recorder?.stop()
            recorder?.release()
        } catch (_: Exception) {}
        recorder = null
        isRecording = false
        val f = recordedFile
        if (f != null && f.exists()) {
            val bytes = f.readBytes()
            if (bytes.size <= MediaCompressionHelper.MAX_INLINE_BYTES && bytes.isNotEmpty()) {
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                onSendVoiceBytes(conversation, b64, bytes.size.toLong())
            }
            f.delete()
        }
        recordedFile = null
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording()
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onSendImage(conversation, uri, inputText)
    }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onSendDocument(conversation, uri)
    }

    LaunchedEffect(messages.size) {
        onMarkSeen(messages)
    }

    LaunchedEffect(conversation.id, screenshotNotificationsEnabled, isScreenPrivacyBlockingCapture) {
        ScreenCaptureEventBus.events.collect { capturedAtMillis ->
            val isFreshCapture = System.currentTimeMillis() - capturedAtMillis <= 5_000L
            if (isFreshCapture && screenshotNotificationsEnabled && !isScreenPrivacyBlockingCapture) {
                onSendScreenshotNotice(conversation, formatScreenshotNotice(myUsername, myDisplayName))
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onSetTyping(conversation, false)
            try { recorder?.release() } catch (_: Exception) {}
            try { activePlayer?.release() } catch (_: Exception) {}
        }
    }

    val bgBrush = when (conversation.wallpaperTheme) {
        "peach_bloom" -> if (ext.isDark) {
            Brush.verticalGradient(listOf(ext.canvasTop, Color(0xFF2E211C)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFFFF8F3), Color(0xFFFFE8DA)))
        }
        "blush_rose" -> if (ext.isDark) {
            Brush.verticalGradient(listOf(ext.canvasTop, Color(0xFF2D1F26)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFFFF8FA), Color(0xFFFFE4EC)))
        }
        "sunny_mint" -> if (ext.isDark) {
            Brush.verticalGradient(listOf(ext.canvasTop, Color(0xFF1A2923)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFF7FFF9), Color(0xFFE4F8EF)))
        }
        else -> Brush.verticalGradient(listOf(ext.canvasTop, ext.canvasBottom))
    }

    val visibleMessages = remember(messages, searchQuery) {
        if (searchQuery.isBlank()) messages else messages.filter { it.text.contains(searchQuery, ignoreCase = true) }
    }
    val pinnedMessage = remember(messages, conversation.pinnedMessageId) {
        messages.firstOrNull { it.id == conversation.pinnedMessageId && !it.deleted }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UserAvatar(
                            displayName = title,
                            avatarBase64 = if (conversation.type == "direct") otherProfile?.avatarData ?: "" else conversation.photoData,
                            size = 38.dp,
                            online = if (conversation.type == "direct") otherProfile?.online else null
                        )
                        Column {
                            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val sub = when {
                                typingOthers.isNotEmpty() -> "typing..."
                                isMuted -> "Alerts muted"
                                conversation.type == "direct" && otherProfile?.online == true -> "Online"
                                conversation.type == "group" -> "${conversation.participantUids.size} members"
                                else -> "HTTPS/TLS (Admin moderation disclosed)"
                            }
                            Text(
                                sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (typingOthers.isNotEmpty() || otherProfile?.online == true) ext.mintProgress else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { searchMode = !searchMode }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search in chat")
                    }
                    if (conversation.type == "direct" && otherProfile != null) {
                        IconButton(
                            onClick = { onStartVoiceCall(otherProfile.userId, otherProfile.displayName) },
                            modifier = Modifier.testTag("chat_voice_call_button")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = "Start 1:1 voice call", tint = ext.mintProgress)
                        }
                    } else if (conversation.type == "group") {
                        IconButton(onClick = onOpenGroupInfo) {
                            Icon(Icons.Filled.Info, contentDescription = "Group info")
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { showTopMenu = true },
                            modifier = Modifier.testTag("chat_options_menu_button")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Chat options")
                        }
                        DropdownMenu(expanded = showTopMenu, onDismissRequest = { showTopMenu = false }) {
                            DropdownMenuItem(text = { Text("Disappearing messages") }, onClick = { showTopMenu = false; showDisappearingDialog = true })
                            DropdownMenuItem(text = { Text("Chat wallpaper") }, onClick = { showTopMenu = false; showWallpaperDialog = true })
                            DropdownMenuItem(
                                text = { Text(if (isMuted) "Unmute notifications" else "Mute notifications") },
                                onClick = { showTopMenu = false; isMuted = !isMuted },
                                modifier = Modifier.testTag("chat_mute_toggle")
                            )
                            DropdownMenuItem(text = { Text(if (isChatLocked) "Update/Remove Chat Lock" else "Set Chat Lock PIN") }, onClick = { showTopMenu = false; showPinDialog = true })
                            if (otherUid != null && conversation.type == "direct") {
                                DropdownMenuItem(text = { Text("Block User") }, onClick = { showTopMenu = false; onBlockUser(otherUid) })
                            }
                            DropdownMenuItem(text = { Text("Report Conversation") }, onClick = { showTopMenu = false; showReportDialog = true })
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(bgBrush)) {
            if (searchMode) {
                SmartTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "Search messages...",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            if (pinnedMessage != null) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f), modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        Icon(Icons.Filled.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Pinned: ${pinnedMessage.text}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (conversation.disappearingSeconds > 0L) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Disappearing messages (${conversation.disappearingSeconds}s). Recipients can still capture content.",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
            Surface(
                color = if (screenshotNotificationsEnabled) ext.softPink.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chat_screenshot_policy_banner")
            ) {
                Text(
                    text = when {
                        !screenshotNotificationsEnabled -> "Screenshot alerts are turned off by Admin configuration."
                        isScreenPrivacyBlockingCapture -> "Screen Privacy (FLAG_SECURE) is ON — screenshots are blocked on your device."
                        else -> "Screenshot notifications active (Android 14+ OS-dependent; external cameras cannot be detected)."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            if (!isOnline) {
                Surface(color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Offline — viewing cached messages; outgoing messages will sync when online.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
            if (uploadProgress != null) {
                LinearProgressIndicator(progress = { uploadProgress }, modifier = Modifier.fillMaxWidth())
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.size >= 60) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(
                                onClick = onLoadMoreMessages,
                                modifier = Modifier.testTag("load_older_messages_button")
                            ) {
                                Text("Load older messages")
                            }
                        }
                    }
                }
                items(visibleMessages, key = { it.id }) { msg ->
                    if (msg.type == "screenshot_notice" && !msg.deleted) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = ext.softPink,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, ext.coralAccent.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "📸 ${msg.text}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                        return@items
                    }
                    val isMine = msg.senderId == currentUserId
                    val bubbleShape = if (isMine) {
                        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
                    } else {
                        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 310.dp)
                                .clip(bubbleShape)
                                .then(
                                    if (isMine) {
                                        Modifier.background(ext.primaryButtonGradient, bubbleShape)
                                    } else {
                                        Modifier
                                            .background(MaterialTheme.colorScheme.surface, bubbleShape)
                                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), bubbleShape)
                                    }
                                )
                                .clickable { selectedMsgForMenu = msg }
                                .padding(12.dp)
                        ) {
                            val bubbleTextColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                            val bubbleSubColor = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (!isMine && conversation.type == "group") {
                                    Text(msg.senderName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                if (msg.forwardedFrom.isNotBlank()) {
                                    Text("Forwarded from ${msg.forwardedFrom}", style = MaterialTheme.typography.labelSmall, color = bubbleSubColor)
                                }
                                if (msg.replyToPreview.isNotBlank()) {
                                    Surface(
                                        color = if (isMine) Color.White.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            "↩ ${msg.replyToPreview}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = bubbleTextColor,
                                            modifier = Modifier.padding(8.dp),
                                            maxLines = 2
                                        )
                                    }
                                }
                                if (msg.type == "image" && msg.mediaData.isNotBlank() && !msg.deleted) {
                                    Base64ImagePreview(
                                        base64Data = msg.mediaData,
                                        contentDescription = "Shared photo",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                if (msg.type == "audio" && msg.mediaData.isNotBlank() && !msg.deleted) {
                                    Surface(
                                        onClick = {
                                            try {
                                                activePlayer?.release()
                                                val bytes = Base64.decode(msg.mediaData, Base64.NO_WRAP)
                                                val temp = File(context.cacheDir, "play_${msg.id}.m4a")
                                                FileOutputStream(temp).use { it.write(bytes) }
                                                activePlayer = MediaPlayer().apply {
                                                    setDataSource(temp.absolutePath)
                                                    prepare()
                                                    start()
                                                }
                                            } catch (_: Exception) {}
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isMine) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play voice message", tint = bubbleTextColor)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Play Voice Note (${msg.mediaSizeBytes / 1024} KB)", color = bubbleTextColor, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                                if (msg.type == "video" && !msg.deleted) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isMine) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Icon(Icons.Filled.Videocam, contentDescription = "Video attachment", tint = bubbleTextColor)
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                "Video Clip • ${msg.mediaName.ifBlank { "clip.mp4" }} (${(msg.mediaSizeBytes / 1024).coerceAtLeast(1)} KB)",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = bubbleTextColor
                                            )
                                        }
                                    }
                                }
                                if (msg.type == "document" && !msg.deleted) {
                                    Text(
                                        "📄 ${msg.mediaName} (${msg.mediaSizeBytes / 1024} KB)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = bubbleTextColor
                                    )
                                }
                                if (msg.text.isNotBlank()) {
                                    Text(msg.text, style = MaterialTheme.typography.bodyLarge, color = bubbleTextColor)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (msg.edited && !msg.deleted) {
                                        Text("edited", style = MaterialTheme.typography.labelSmall, color = bubbleSubColor)
                                    }
                                    if (isMine && !msg.deleted) {
                                        val seenCount = msg.seenBy.count { it != currentUserId }
                                        Icon(
                                            Icons.Filled.DoneAll,
                                            contentDescription = if (seenCount > 0) "Seen" else "Delivered",
                                            tint = if (seenCount > 0) ext.yellowAccent else bubbleSubColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                if (msg.reactions.isNotEmpty()) {
                                    Text(msg.reactions.values.joinToString(" "), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            if (replyTarget != null || editingTarget != null) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            if (editingTarget != null) "Editing: ${editingTarget?.text}" else "Replying to: ${replyTarget?.text}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { replyTarget = null; editingTarget = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancel")
                        }
                    }
                }
            }

            // Modern Rounded Composer Bar
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    IconButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Filled.Photo, contentDescription = "Send photo", tint = ext.coralAccent)
                    }
                    IconButton(onClick = { docPicker.launch(arrayOf("application/pdf", "text/plain")) }) {
                        Icon(Icons.Filled.AttachFile, contentDescription = "Send document", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    SmartTextField(
                        value = inputText,
                        onValueChange = {
                            inputText = it
                            onSetTyping(conversation, it.isNotBlank())
                        },
                        label = "Message...",
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )
                    IconButton(onClick = {
                        if (isRecording) {
                            stopAndSendRecording()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) startRecording() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }) {
                        Icon(
                            if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = if (isRecording) "Stop and send voice note" else "Record voice note",
                            tint = if (isRecording) ext.coralAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ext.primaryButtonGradient)
                            .clickable {
                                val edit = editingTarget
                                if (edit != null) {
                                    onEditMessage(edit.id, inputText)
                                    editingTarget = null
                                    inputText = ""
                                } else if (inputText.isNotBlank()) {
                                    val rep = replyTarget
                                    onSendText(conversation, myDisplayName, inputText, rep?.id ?: "", rep?.text ?: "")
                                    replyTarget = null
                                    inputText = ""
                                    onSetTyping(conversation, false)
                                }
                            }
                            .testTag("chat_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }

    val menuMsg = selectedMsgForMenu
    if (menuMsg != null) {
        AlertDialog(
            onDismissRequest = { selectedMsgForMenu = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Message Actions") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("👍", "❤️", "😂", "🔥", "🎯").forEach { emoji ->
                            FilterChip(
                                selected = menuMsg.reactions[currentUserId] == emoji,
                                onClick = { onToggleReaction(menuMsg, emoji); selectedMsgForMenu = null },
                                label = { Text(emoji) },
                                shape = RoundedCornerShape(999.dp)
                            )
                        }
                    }
                    TextButton(onClick = { replyTarget = menuMsg; selectedMsgForMenu = null }) { Text("Reply") }
                    TextButton(onClick = { forwardTarget = menuMsg; selectedMsgForMenu = null }) { Text("Forward") }
                    TextButton(onClick = { onPinMessage(menuMsg.id); selectedMsgForMenu = null }) { Text("Pin Message") }
                    if (menuMsg.senderId == currentUserId && !menuMsg.deleted) {
                        if (menuMsg.type == "text") {
                            TextButton(onClick = {
                                editingTarget = menuMsg
                                inputText = menuMsg.text
                                selectedMsgForMenu = null
                            }) { Text("Edit") }
                        }
                        TextButton(onClick = { onDeleteMessage(menuMsg.id); selectedMsgForMenu = null }) {
                            Text("Delete for Everyone", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedMsgForMenu = null }) { Text("Close") } }
        )
    }

    val fwd = forwardTarget
    if (fwd != null) {
        AlertDialog(
            onDismissRequest = { forwardTarget = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Forward to Chat") },
            text = {
                LazyColumn(modifier = Modifier.height(220.dp)) {
                    items(allConversations, key = { it.id }) { targetConv ->
                        TextButton(onClick = {
                            onForwardToConv(targetConv, fwd)
                            forwardTarget = null
                        }) {
                            Text(resolveConvDisplayName(targetConv, currentUserId, profileById))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { forwardTarget = null }) { Text("Cancel") } }
        )
    }

    if (showDisappearingDialog) {
        AlertDialog(
            onDismissRequest = { showDisappearingDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Disappearing Messages") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Warning: Recipients can still screenshot or capture messages before expiry.", style = MaterialTheme.typography.bodyMedium)
                    listOf(0L to "Off", 30L to "30 seconds", 3600L to "1 hour", 86400L to "24 hours").forEach { (sec, label) ->
                        SmartSecondaryButton(
                            text = label,
                            onClick = { onUpdateDisappearing(sec); showDisappearingDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDisappearingDialog = false }) { Text("Close") } }
        )
    }

    if (showWallpaperDialog) {
        AlertDialog(
            onDismissRequest = { showWallpaperDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Chat Wallpaper") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "warm_cream" to "Warm Cream",
                        "peach_bloom" to "Peach Bloom",
                        "blush_rose" to "Blush Rose",
                        "sunny_mint" to "Sunny Mint"
                    ).forEach { (id, label) ->
                        SmartSecondaryButton(
                            text = label,
                            onClick = { onUpdateWallpaper(id); showWallpaperDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showWallpaperDialog = false }) { Text("Close") } }
        )
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Individual Chat Lock") },
            text = {
                SmartTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPin = it },
                    label = "4–8 digit PIN (blank removes)",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Save",
                    onClick = {
                        if (newPin.isBlank() || newPin.length >= 4) {
                            onSetChatLockPin(newPin.ifBlank { null })
                            showPinDialog = false
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Report Conversation") },
            text = {
                SmartTextField(value = reason, onValueChange = { reason = it }, label = "Describe issue", modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Submit",
                    onClick = {
                        if (reason.trim().length >= 3) {
                            onReport("conversation", conversation.id, reason)
                            showReportDialog = false
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text("Cancel") } }
        )
    }
}

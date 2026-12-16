package com.example.ui.social

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PhotoSizeSelectActual
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.CollectionBoard
import com.example.data.model.PostComment
import com.example.data.model.SocialPost
import com.example.data.model.Story
import com.example.data.model.UserProfile
import com.example.data.remote.MediaCompressionHelper
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartErrorBanner
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartSectionHeader
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius
import com.example.ui.theme.SmartSpacing
import kotlinx.coroutines.flow.Flow
import java.io.File

@Composable
fun SocialFeedScreen(
    myProfile: UserProfile?,
    posts: List<SocialPost>,
    stories: List<Story>,
    myCollections: List<CollectionBoard>,
    savedPostIds: Set<String> = emptySet(),
    announcements: List<Announcement> = emptyList(),
    unreadSocialNotifications: Int = 0,
    observeComments: (String) -> Flow<List<PostComment>>,
    onCreatePost: (caption: String, visibility: String, imageBase64: String) -> Unit,
    onToggleLike: (SocialPost) -> Unit,
    onAddComment: (SocialPost, String) -> Unit,
    onCreateStory: (caption: String, visibility: String, imageBase64: String) -> Unit,
    onViewStory: (Story) -> Unit,
    onDeleteStory: (String) -> Unit,
    onSavePostToCollection: (CollectionBoard, String) -> Unit,
    onToggleSaveBookmark: (SocialPost) -> Unit = {},
    onReport: (String, String, String) -> Unit,
    onOpenExplore: () -> Unit = {},
    onOpenMemories: () -> Unit = {},
    onOpenStories: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenSocialSettings: () -> Unit = {},
    onLockAndExit: () -> Unit = {}
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    var showCreatePost by remember { mutableStateOf(false) }
    var showCreateStory by remember { mutableStateOf(false) }
    var activeStory by remember { mutableStateOf<Story?>(null) }
    var commentsTarget by remember { mutableStateOf<SocialPost?>(null) }
    var saveCollectionTarget by remember { mutableStateOf<SocialPost?>(null) }
    var reportTarget by remember { mutableStateOf<SocialPost?>(null) }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("social_feed_home_screen"),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Social Home",
                    subtitle = if (myProfile != null) "⚡ ${myProfile.sparkScore} Spark • 🔥 ${myProfile.streakCount}d" else "Stories & Moments",
                    actions = {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("social_top_notifications_button")
                        ) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = "Social notifications ($unreadSocialNotifications unread)",
                                tint = if (unreadSocialNotifications > 0) ext.coralAccent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onOpenSocialSettings,
                            modifier = Modifier.testTag("social_top_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Social settings")
                        }
                        Surface(
                            onClick = onLockAndExit,
                            shape = RoundedCornerShape(SmartRadius.pill),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("social_lock_exit_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = "Exit to Smart Study",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    "Study",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showCreatePost = true },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("create_post_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Create post")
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
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(SmartSpacing.md)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = onOpenExplore,
                            leadingIcon = { Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Explore") },
                            modifier = Modifier.testTag("social_hub_explore")
                        )
                        FilterChip(
                            selected = false,
                            onClick = onOpenMemories,
                            leadingIcon = { Icon(Icons.Filled.PhotoSizeSelectActual, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Memories") },
                            modifier = Modifier.testTag("social_hub_memories")
                        )
                        FilterChip(
                            selected = false,
                            onClick = onOpenStories,
                            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Stories Hub") },
                            modifier = Modifier.testTag("social_hub_stories")
                        )
                    }
                }
                if (announcements.isNotEmpty()) {
                    item {
                        val latest = announcements.first()
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentBorder = ext.yellowAccent
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ext.yellowAccent.copy(alpha = 0.28f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.Campaign,
                                        contentDescription = null,
                                        tint = ext.goldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Announcement • ${latest.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        latest.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SmartSectionHeader(
                            title = "24h Stories",
                            actionLabel = if (stories.isEmpty()) "Share Story" else "${stories.size} Active",
                            onActionClick = { showCreateStory = true }
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            item {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(72.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { showCreateStory = true }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        ext.softPink,
                                                        ext.peachAccent.copy(alpha = 0.45f)
                                                    )
                                                )
                                            )
                                            .border(
                                                2.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Add,
                                            contentDescription = "Add story",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        "Your Story",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            items(stories, key = { it.id }) { st ->
                                val avatarData = if (st.authorId == myProfile?.userId) myProfile.avatarData else ""
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(74.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onViewStory(st)
                                            activeStory = st
                                        }
                                        .padding(vertical = 4.dp)
                                ) {
                                    UserAvatar(
                                        displayName = st.authorName,
                                        avatarBase64 = avatarData,
                                        size = 56.dp,
                                        hasStoryRing = true
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        st.authorName,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (st.visibility == "close_friends") {
                                        Text(
                                            "Close",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.mintProgress
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    SmartSectionHeader(title = "Latest Moments")
                }

                if (posts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Your social feed is quiet",
                            subtitle = "Share study progress, notes snapshots, or moments with friends and Close Friends.",
                            drawableRes = R.drawable.img_empty_social_bright
                        )
                    }
                } else {
                    items(posts, key = { it.id }) { post ->
                        SocialPostCard(
                            post = post,
                            isSaved = savedPostIds.contains(post.id),
                            onLike = { onToggleLike(post) },
                            onComment = { commentsTarget = post },
                            onToggleSave = { onToggleSaveBookmark(post) },
                            onSaveToCollection = { saveCollectionTarget = post },
                            onReport = { reportTarget = post }
                        )
                    }
                }
            }
        }
    }

    if (showCreatePost) {
        var caption by remember { mutableStateOf("") }
        var visibility by remember { mutableStateOf("friends") }
        var imgB64 by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        var pendingCamUri by remember { mutableStateOf<Uri?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                MediaCompressionHelper.compressImageToBase64(context, uri)
                    .onSuccess { imgB64 = it.base64Data; err = null }
                    .onFailure { err = it.message }
            }
        }
        val takePic = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
            val uri = pendingCamUri
            if (saved && uri != null) {
                MediaCompressionHelper.compressImageToBase64(context, uri)
                    .onSuccess { imgB64 = it.base64Data; err = null }
                    .onFailure { err = it.message }
            }
        }
        fun launchCam() {
            val file = File(context.cacheDir, "post_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCamUri = uri
            takePic.launch(uri)
        }
        val camPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) launchCam()
        }
        AlertDialog(
            onDismissRequest = { showCreatePost = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Create Post", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmartTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = "Share an update or study tip...",
                        singleLine = false,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_caption_input")
                    )
                    Text("Audience", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("public" to "Public", "friends" to "Friends", "close_friends" to "Close Friends").forEach { (k, label) ->
                            FilterChip(selected = visibility == k, onClick = { visibility = k }, label = { Text(label) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SmartSecondaryButton(
                            text = if (imgB64.isBlank()) "Photo" else "Photo ✓",
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            icon = Icons.Filled.PhotoLibrary,
                            modifier = Modifier.weight(1f)
                        )
                        SmartSecondaryButton(
                            text = "Camera",
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchCam() else camPerm.launch(Manifest.permission.CAMERA)
                            },
                            icon = Icons.Filled.CameraAlt,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (imgB64.isNotBlank()) {
                        Base64ImagePreview(
                            base64Data = imgB64,
                            contentDescription = "Selected post photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    SmartErrorBanner(err)
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Publish",
                    onClick = {
                        if (caption.isNotBlank() || imgB64.isNotBlank()) {
                            onCreatePost(caption, visibility, imgB64)
                            showCreatePost = false
                        }
                    },
                    enabled = caption.isNotBlank() || imgB64.isNotBlank(),
                    modifier = Modifier.testTag("publish_post_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreatePost = false }) { Text("Cancel") }
            }
        )
    }

    if (showCreateStory) {
        var caption by remember { mutableStateOf("") }
        var visibility by remember { mutableStateOf("friends") }
        var imgB64 by remember { mutableStateOf("") }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                MediaCompressionHelper.compressImageToBase64(context, uri).onSuccess { imgB64 = it.base64Data }
            }
        }
        AlertDialog(
            onDismissRequest = { showCreateStory = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("New 24h Story", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmartTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = "Story caption",
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = visibility == "friends", onClick = { visibility = "friends" }, label = { Text("Friends") })
                        FilterChip(selected = visibility == "close_friends", onClick = { visibility = "close_friends" }, label = { Text("Close Friends") })
                    }
                    SmartSecondaryButton(
                        text = if (imgB64.isBlank()) "Add Image (Optional)" else "Image Attached ✓",
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        icon = Icons.Filled.PhotoLibrary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Share 24h",
                    onClick = {
                        if (caption.isNotBlank() || imgB64.isNotBlank()) {
                            onCreateStory(caption, visibility, imgB64)
                            showCreateStory = false
                        }
                    },
                    enabled = caption.isNotBlank() || imgB64.isNotBlank()
                )
            },
            dismissButton = { TextButton(onClick = { showCreateStory = false }) { Text("Cancel") } }
        )
    }

    val story = activeStory
    if (story != null) {
        AlertDialog(
            onDismissRequest = { activeStory = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UserAvatar(
                        displayName = story.authorName,
                        avatarBase64 = if (story.authorId == myProfile?.userId) myProfile.avatarData else "",
                        size = 40.dp,
                        hasStoryRing = true
                    )
                    Column {
                        Text(story.authorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("@${story.authorUsername}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatusPill(
                        text = if (story.visibility == "close_friends") "Close Friends Story" else "Friends Story",
                        color = if (story.visibility == "close_friends") ext.mintProgress else MaterialTheme.colorScheme.secondary
                    )
                    if (story.mediaData.isNotBlank()) {
                        Base64ImagePreview(
                            base64Data = story.mediaData,
                            contentDescription = "Story media",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                    if (story.caption.isNotBlank()) {
                        Text(story.caption, style = MaterialTheme.typography.bodyLarge)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "${story.viewerUids.size} views",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (story.authorId == myProfile?.userId) {
                        IconButton(onClick = { onDeleteStory(story.id); activeStory = null }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete story", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { activeStory = null }) { Text("Close") }
                }
            }
        )
    }

    val cTarget = commentsTarget
    if (cTarget != null) {
        val comments by remember(cTarget.id) { observeComments(cTarget.id) }.collectAsState(initial = emptyList())
        var newComment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { commentsTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Comments (${comments.size})", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (comments.isEmpty()) {
                        Text(
                            "No comments yet. Start the conversation!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(210.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(comments, key = { it.id }) { c ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            "${c.authorName} (@${c.authorUsername})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(c.text, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                    SmartTextField(
                        value = newComment,
                        onValueChange = { newComment = it },
                        label = "Write a comment...",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Post",
                    onClick = {
                        if (newComment.isNotBlank()) {
                            onAddComment(cTarget, newComment)
                            newComment = ""
                        }
                    },
                    enabled = newComment.isNotBlank()
                )
            },
            dismissButton = { TextButton(onClick = { commentsTarget = null }) { Text("Close") } }
        )
    }

    val colTarget = saveCollectionTarget
    if (colTarget != null) {
        AlertDialog(
            onDismissRequest = { saveCollectionTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Save to Collection Board", fontWeight = FontWeight.Bold) },
            text = {
                if (myCollections.isEmpty()) {
                    Text(
                        "Create a Collection board in Profile -> Collections first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        myCollections.forEach { board ->
                            val saved = board.postIds.contains(colTarget.id)
                            SmartSecondaryButton(
                                text = "${board.title} (${board.visibility}) ${if (saved) "✓ Saved" else ""}",
                                onClick = { onSavePostToCollection(board, colTarget.id); saveCollectionTarget = null },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { saveCollectionTarget = null }) { Text("Close") } }
        )
    }

    val rTarget = reportTarget
    if (rTarget != null) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Report Post", fontWeight = FontWeight.Bold) },
            text = {
                SmartTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = "Reason for moderation review",
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Submit",
                    onClick = {
                        if (reason.trim().length >= 3) {
                            onReport("post", rTarget.id, reason)
                            reportTarget = null
                        }
                    },
                    enabled = reason.trim().length >= 3
                )
            },
            dismissButton = { TextButton(onClick = { reportTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SocialPostCard(
    post: SocialPost,
    isSaved: Boolean = false,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onToggleSave: () -> Unit = {},
    onSaveToCollection: () -> Unit,
    onReport: () -> Unit
) {
    val ext = LocalSmartStudyColors.current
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
                UserAvatar(post.authorName, post.authorAvatar, size = 42.dp)
                Column {
                    Text(post.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "@${post.authorUsername}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            StatusPill(
                text = post.visibility.replace("_", " ").replaceFirstChar { it.uppercase() },
                color = when (post.visibility) {
                    "public" -> MaterialTheme.colorScheme.primary
                    "close_friends" -> ext.mintProgress
                    else -> ext.goldAccent
                }
            )
        }
        if (post.caption.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(post.caption, style = MaterialTheme.typography.bodyLarge)
        }
        if (post.mediaType == "video" && post.mediaData.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            StatusPill("Short Video Clip Attached", ext.mintProgress, icon = Icons.Filled.Videocam)
        } else if (post.mediaData.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Base64ImagePreview(
                base64Data = post.mediaData,
                contentDescription = "Post image",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onLike) {
                    Icon(Icons.Filled.Favorite, contentDescription = "Like", tint = ext.coralAccent)
                }
                Text("${post.likesCount}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = onComment) {
                    Icon(Icons.AutoMirrored.Filled.Comment, contentDescription = "Comments", tint = ext.goldAccent)
                }
                Text("${post.commentsCount}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
            Row {
                IconButton(onClick = onToggleSave) {
                    Icon(
                        if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove saved post" else "Bookmark post",
                        tint = if (isSaved) ext.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onSaveToCollection) {
                    Icon(
                        Icons.Filled.BookmarkAdd,
                        contentDescription = "Save to Collection",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onReport) {
                    Icon(
                        Icons.Filled.Flag,
                        contentDescription = "Report post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

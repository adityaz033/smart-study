package com.example.ui.social

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import com.example.data.model.Story
import com.example.data.model.UserProfile
import com.example.data.remote.MediaCompressionHelper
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
import com.example.ui.theme.SmartRadius
import com.example.ui.theme.SmartSpacing

@Composable
fun SocialStoriesScreen(
    myProfile: UserProfile?,
    stories: List<Story>,
    onCreateStory: (caption: String, visibility: String, mediaData: String, mediaType: String) -> Unit,
    onViewStory: (Story) -> Unit,
    onDeleteStory: (String) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    var filterCloseOnly by remember { mutableStateOf(false) }
    var activeStory by remember { mutableStateOf<Story?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    val displayed = remember(stories, filterCloseOnly) {
        if (filterCloseOnly) stories.filter { it.visibility == "close_friends" } else stories
    }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("social_stories_screen"),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Stories",
                    subtitle = "${stories.size} active 24h updates"
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showCreate = true },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("stories_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Post Story")
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SmartSpacing.lg, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !filterCloseOnly,
                        onClick = { filterCloseOnly = false },
                        label = { Text("All Friends (${stories.size})") }
                    )
                    FilterChip(
                        selected = filterCloseOnly,
                        onClick = { filterCloseOnly = true },
                        label = { Text("Close Friends") }
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = SmartSpacing.lg,
                        end = SmartSpacing.lg,
                        top = 6.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (displayed.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No active 24h Stories",
                                subtitle = "Share a moment, study milestone, or Close Friends update.",
                                icon = Icons.Filled.AutoAwesome
                            )
                        }
                    } else {
                        items(displayed, key = { it.id }) { st ->
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("story_card_${st.id}"),
                                accentBorder = if (st.visibility == "close_friends") ext.mintProgress.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                onClick = {
                                    onViewStory(st)
                                    activeStory = st
                                }
                            ) {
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
                                        UserAvatar(
                                            displayName = st.authorName,
                                            avatarBase64 = if (st.authorId == myProfile?.userId) myProfile.avatarData else "",
                                            size = 48.dp,
                                            hasStoryRing = true
                                        )
                                        Column {
                                            Text(st.authorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                st.caption.ifBlank { if (st.mediaType == "video") "Video Story" else "Photo Story" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(
                                            if (st.visibility == "close_friends") "Close" else "Friends",
                                            if (st.visibility == "close_friends") ext.mintProgress else MaterialTheme.colorScheme.primary
                                        )
                                        Text("${st.viewerUids.size} views", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var caption by remember { mutableStateOf("") }
        var visibility by remember { mutableStateOf("friends") }
        var mediaData by remember { mutableStateOf("") }
        var mediaType by remember { mutableStateOf("text") }
        var err by remember { mutableStateOf<String?>(null) }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            if (uri != null) {
                val mime = context.contentResolver.getType(uri).orEmpty()
                if (mime.startsWith("video/")) {
                    MediaCompressionHelper.readSmallFileToBase64(context, uri, listOf("video/"))
                        .onSuccess { mediaData = it.base64Data; mediaType = "video"; err = null }
                        .onFailure { err = it.message }
                } else {
                    MediaCompressionHelper.compressImageToBase64(context, uri)
                        .onSuccess { mediaData = it.base64Data; mediaType = "image"; err = null }
                        .onFailure { err = it.message }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("Create 24h Story", fontWeight = FontWeight.Bold) },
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
                        text = if (mediaData.isBlank()) "Attach Photo / Short Video" else "${mediaType.uppercase()} Ready ✓",
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                        icon = Icons.Filled.PhotoLibrary,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) {
                        Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Share 24h",
                    onClick = {
                        if (caption.isNotBlank() || mediaData.isNotBlank()) {
                            onCreateStory(caption, visibility, mediaData, mediaType)
                            showCreate = false
                        }
                    },
                    enabled = caption.isNotBlank() || mediaData.isNotBlank()
                )
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    val story = activeStory
    if (story != null) {
        AlertDialog(
            onDismissRequest = { activeStory = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("${story.authorName} (@${story.authorUsername})", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatusPill(
                        if (story.visibility == "close_friends") "Close Friends Story" else "Friends Story",
                        if (story.visibility == "close_friends") ext.mintProgress else MaterialTheme.colorScheme.primary
                    )
                    if (story.mediaType == "video" && story.mediaData.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Videocam, contentDescription = null, tint = ext.mintProgress)
                            Text("Short Video Story Clip", style = MaterialTheme.typography.titleSmall)
                        }
                    } else if (story.mediaData.isNotBlank()) {
                        Base64ImagePreview(
                            base64Data = story.mediaData,
                            contentDescription = "Story photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                    if (story.caption.isNotBlank()) {
                        Text(story.caption, style = MaterialTheme.typography.bodyLarge)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("${story.viewerUids.size} views", style = MaterialTheme.typography.labelMedium)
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
}

package com.example.ui.social

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CollectionBoard
import com.example.data.model.SocialPost
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius
import com.example.ui.theme.SmartSpacing

@Composable
fun ExploreScreen(
    currentUserId: String,
    publicPosts: List<SocialPost>,
    publicCollections: List<CollectionBoard>,
    communityProfiles: List<UserProfile>,
    friendUids: List<String>,
    followingUids: Set<String> = emptySet(),
    savedPostIds: Set<String> = emptySet(),
    onToggleLike: (SocialPost) -> Unit,
    onSendFriendRequest: (UserProfile) -> Unit,
    onToggleFollow: (UserProfile) -> Unit = {},
    onToggleSaveBookmark: (SocialPost) -> Unit = {},
    onSaveToCollection: (SocialPost) -> Unit,
    onReportPost: (SocialPost) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    var tab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }

    // Enforce client-side defense-in-depth in addition to Firestore rules: never render non-public items in Explore
    val safePosts = remember(publicPosts, search) {
        publicPosts.filter {
            it.visibility == "public" &&
                (search.isBlank() || it.caption.contains(search, ignoreCase = true) || it.authorName.contains(search, ignoreCase = true))
        }
    }
    val safeCollections = remember(publicCollections, search) {
        publicCollections.filter {
            it.visibility == "public" &&
                (search.isBlank() || it.title.contains(search, ignoreCase = true))
        }
    }
    val people = remember(communityProfiles, search, currentUserId) {
        communityProfiles.filter {
            it.userId != currentUserId &&
                it.accountStatus == "active" &&
                (search.isBlank() || it.displayName.contains(search, ignoreCase = true) || it.username.contains(search, ignoreCase = true))
        }
    }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Explore Public",
                    subtitle = "Discover public posts, boards & members"
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                SmartTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = "Search public posts, boards & members...",
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SmartSpacing.lg, vertical = 6.dp)
                        .testTag("explore_search_input")
                )

                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(SmartRadius.pill),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SmartSpacing.lg, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Posts", "Collections", "Members").forEachIndexed { idx, label ->
                            val selected = tab == idx
                            val bgColor by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                label = "explore_tab_bg"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(SmartRadius.pill))
                                    .background(bgColor)
                                    .clickable { tab = idx },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = SmartSpacing.lg,
                        end = SmartSpacing.lg,
                        top = SmartSpacing.sm,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(SmartSpacing.md)
                ) {
                    when (tab) {
                        0 -> {
                            if (safePosts.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "No public posts yet",
                                        subtitle = "Only posts explicitly marked Public appear here. Private & Close Friends content is never exposed.",
                                        drawableRes = R.drawable.img_empty_social_bright
                                    )
                                }
                            } else {
                                items(safePosts, key = { it.id }) { post ->
                                    SocialPostCard(
                                        post = post,
                                        isSaved = savedPostIds.contains(post.id),
                                        onLike = { onToggleLike(post) },
                                        onComment = {},
                                        onToggleSave = { onToggleSaveBookmark(post) },
                                        onSaveToCollection = { onSaveToCollection(post) },
                                        onReport = { onReportPost(post) }
                                    )
                                }
                            }
                        }
                        1 -> {
                            if (safeCollections.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "No public collections",
                                        subtitle = "Public Pinterest-style study & inspiration boards appear here.",
                                        icon = Icons.Filled.Bookmark
                                    )
                                }
                            } else {
                                items(safeCollections, key = { it.id }) { board ->
                                    CollectionBoardCard(board)
                                }
                            }
                        }
                        else -> {
                            if (people.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "No matching members",
                                        subtitle = "Try another name or @username.",
                                        icon = Icons.Filled.PersonAdd
                                    )
                                }
                            } else {
                                items(people, key = { it.userId }) { person ->
                                    val isFriend = friendUids.contains(person.userId)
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
                                                UserAvatar(
                                                    displayName = person.displayName,
                                                    avatarBase64 = person.avatarData,
                                                    size = 44.dp,
                                                    online = person.online
                                                )
                                                Column {
                                                    Text(
                                                        person.displayName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        "@${person.username}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    onClick = { onToggleFollow(person) },
                                                    shape = RoundedCornerShape(SmartRadius.pill),
                                                    color = if (isFollowing) {
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceVariant
                                                    },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isFollowing) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                                        else MaterialTheme.colorScheme.outline
                                                    ),
                                                    modifier = Modifier
                                                        .height(36.dp)
                                                        .testTag("follow_button_${person.username}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        if (isFollowing) {
                                                            Icon(
                                                                Icons.Filled.Check,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = if (isFollowing) "Following" else "Follow",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (isFollowing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                                if (isFriend) {
                                                    StatusPill("Friends", ext.mintProgress)
                                                } else {
                                                    Surface(
                                                        onClick = { onSendFriendRequest(person) },
                                                        shape = RoundedCornerShape(SmartRadius.pill),
                                                        color = ext.softPink,
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                                        modifier = Modifier.height(36.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Filled.PersonAdd,
                                                                contentDescription = "Add friend",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Text(
                                                                "Add",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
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
                }
            }
        }
    }
}

@Composable
fun CollectionsScreen(
    collections: List<CollectionBoard>,
    onBack: () -> Unit,
    onCreateCollection: (title: String, desc: String, visibility: String) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Saved Collections",
                    subtitle = "Pinterest-style study boards",
                    onBack = onBack
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showCreate = true },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("create_collection_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Create collection board")
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = SmartSpacing.lg)
            ) {
                if (collections.isEmpty()) {
                    EmptyStateCard(
                        title = "No collections yet",
                        subtitle = "Organize saved study posts and inspiration into Public or Private boards.",
                        icon = Icons.Filled.Bookmark
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(SmartSpacing.md),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 88.dp)
                    ) {
                        items(collections, key = { it.id }) { board ->
                            CollectionBoardCard(board)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var visibility by remember { mutableStateOf("private") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(SmartRadius.lg),
            title = { Text("New Collection Board", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmartTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "Board Title *",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SmartTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = "Description",
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = visibility == "private", onClick = { visibility = "private" }, label = { Text("Private") })
                        FilterChip(selected = visibility == "public", onClick = { visibility = "public" }, label = { Text("Public") })
                    }
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Create",
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateCollection(title, desc, visibility)
                            showCreate = false
                        }
                    },
                    enabled = title.isNotBlank()
                )
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CollectionBoardCard(board: CollectionBoard) {
    val ext = LocalSmartStudyColors.current
    val accent = if (board.visibility == "public") MaterialTheme.colorScheme.primary else ext.goldAccent
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = accent.copy(alpha = 0.35f)
    ) {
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
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    if (board.visibility == "public") ext.softPink else ext.yellowAccent.copy(alpha = 0.35f),
                                    ext.peachAccent.copy(alpha = 0.35f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Bookmark, contentDescription = null, tint = accent)
                }
                Column {
                    Text(board.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "by ${board.ownerName} • ${board.postIds.size} saved items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            StatusPill(
                text = if (board.visibility == "public") "Public" else "Private",
                color = accent,
                icon = if (board.visibility == "public") Icons.Filled.Public else Icons.Filled.Lock
            )
        }
        if (board.description.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                board.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

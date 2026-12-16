package com.example.ui.social

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.model.MemoryItem
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartSpacing
import java.io.File

private enum class MemoriesSectionTab(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    FAVORITES("Favorites"),
    ALBUMS("Albums"),
    TRASH("Trash")
}

@Composable
fun SocialMemoriesScreen(
    memories: List<MemoryItem>,
    onBack: () -> Unit,
    onSaveMemory: (title: String, caption: String, collectionName: String, mediaUri: Uri?) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onToggleFavorite: (MemoryItem) -> Unit = {},
    onRestoreMemory: (MemoryItem) -> Unit = {},
    onOpenCamera: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(MemoriesSectionTab.ALL) }
    var albumFilter by remember { mutableStateOf("All") }
    var showAdd by remember { mutableStateOf(false) }
    var prefillMediaUri by remember { mutableStateOf<Uri?>(null) }
    val recentlyDeleted = remember { mutableStateListOf<MemoryItem>() }

    val quickImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            prefillMediaUri = uri
            showAdd = true
        }
    }

    val albumNames = remember(memories) {
        val dynamicAlbums = memories.mapNotNull { it.collectionName.trim().takeIf { c -> c.isNotBlank() } }
        (listOf("All", "Personal", "Study Snapshots", "Favorites") + dynamicAlbums).distinct()
    }

    val visibleMemories = remember(memories, searchQuery, activeTab, albumFilter) {
        val q = searchQuery.trim().lowercase()
        memories.filter { mem ->
            val matchesQuery = q.isEmpty() ||
                mem.title.lowercase().contains(q) ||
                mem.caption.lowercase().contains(q) ||
                mem.collectionName.lowercase().contains(q)
            val matchesTab = when (activeTab) {
                MemoriesSectionTab.ALL -> true
                MemoriesSectionTab.PHOTOS -> mem.mediaType == "image"
                MemoriesSectionTab.VIDEOS -> mem.mediaType == "video"
                MemoriesSectionTab.FAVORITES -> mem.collectionName.equals("Favorites", ignoreCase = true)
                MemoriesSectionTab.ALBUMS -> albumFilter == "All" || mem.collectionName.equals(albumFilter, ignoreCase = true)
                MemoriesSectionTab.TRASH -> false
            }
            matchesQuery && matchesTab
        }
    }

    val visibleTrash = remember(recentlyDeleted.size, searchQuery) {
        val q = searchQuery.trim().lowercase()
        recentlyDeleted.filter { mem ->
            q.isEmpty() || mem.title.lowercase().contains(q) || mem.caption.lowercase().contains(q)
        }
    }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("social_memories_screen"),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Memories Vault",
                    subtitle = "${memories.size} saved photos, videos & notes",
                    onBack = onBack
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        prefillMediaUri = null
                        showAdd = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("memories_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Save Memory")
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
                    bottom = 92.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Search Bar & Quick Actions
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SmartTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = "Search memories by title, caption, or album",
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("memories_search_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SmartSecondaryButton(
                                text = "Import Gallery",
                                onClick = {
                                    quickImportPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                },
                                icon = Icons.Filled.PhotoLibrary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("memories_import_gallery_button")
                            )
                            SmartSecondaryButton(
                                text = "Camera Snap",
                                onClick = {
                                    if (onOpenCamera != null) {
                                        onOpenCamera()
                                    } else {
                                        prefillMediaUri = null
                                        showAdd = true
                                    }
                                },
                                icon = Icons.Filled.CameraAlt,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("memories_quick_camera_button")
                            )
                        }
                    }
                }

                // Undo Banner when an item was just deleted
                if (recentlyDeleted.isNotEmpty() && activeTab != MemoriesSectionTab.TRASH) {
                    val lastDeleted = recentlyDeleted.last()
                    item {
                        Surface(
                            color = ext.softPink.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("memories_undo_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Deleted \"${lastDeleted.title.ifBlank { "Memory" }}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        recentlyDeleted.remove(lastDeleted)
                                        onRestoreMemory(lastDeleted)
                                    },
                                    modifier = Modifier.testTag("memories_undo_button")
                                ) {
                                    Text("Restore", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Category & Album Filter Tabs
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MemoriesSectionTab.entries.forEach { tab ->
                                val badgeSuffix = if (tab == MemoriesSectionTab.TRASH && recentlyDeleted.isNotEmpty()) {
                                    " (${recentlyDeleted.size})"
                                } else {
                                    ""
                                }
                                FilterChip(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    label = { Text("${tab.label}$badgeSuffix") },
                                    modifier = Modifier.testTag("memories_tab_${tab.name.lowercase()}")
                                )
                            }
                        }

                        if (activeTab == MemoriesSectionTab.ALBUMS) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                albumNames.forEach { col ->
                                    FilterChip(
                                        selected = albumFilter == col,
                                        onClick = { albumFilter = col },
                                        label = { Text(col) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeTab == MemoriesSectionTab.TRASH) {
                    if (visibleTrash.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Trash is empty",
                                subtitle = "Recently removed Memories appear here during your session so you can restore them anytime.",
                                icon = Icons.Filled.RestoreFromTrash
                            )
                        }
                    } else {
                        items(visibleTrash, key = { "trash_${it.id}" }) { deleted ->
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("memories_trash_item_${deleted.id}"),
                                accentBorder = ext.goldAccent.copy(alpha = 0.55f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            deleted.title.ifBlank { "Memory Snapshot" },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            deleted.collectionName.ifBlank { "Personal" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TextButton(
                                            onClick = {
                                                recentlyDeleted.remove(deleted)
                                                onRestoreMemory(deleted)
                                            },
                                            modifier = Modifier.testTag("memory_restore_button_${deleted.id}")
                                        ) {
                                            Text("Restore")
                                        }
                                        TextButton(onClick = { recentlyDeleted.remove(deleted) }) {
                                            Text("Dismiss", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (visibleMemories.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (searchQuery.isNotBlank()) "No matching Memories" else "No Memories saved yet",
                            subtitle = "Save photos, short video clips (<= 280 KB), or quick personal notes.",
                            icon = Icons.Filled.PhotoLibrary
                        )
                    }
                } else {
                    items(visibleMemories, key = { it.id }) { mem ->
                        val isFav = mem.collectionName.equals("Favorites", ignoreCase = true)
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("social_memory_item_${mem.id}"),
                            accentBorder = if (mem.moderationStatus != "active") MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        mem.title.ifBlank { "Memory Snapshot" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(mem.collectionName.ifBlank { "Personal" }, MaterialTheme.colorScheme.primary)
                                        if (mem.mediaType == "video") {
                                            StatusPill("VIDEO", ext.mintProgress)
                                        }
                                        if (mem.moderationStatus != "active") {
                                            StatusPill(mem.moderationStatus.uppercase(), MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onToggleFavorite(mem) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("memory_fav_button_${mem.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = if (isFav) "Remove from Favorites" else "Add to Favorites",
                                            tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            recentlyDeleted.add(mem)
                                            onDeleteMemory(mem.id)
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("memory_delete_button_${mem.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Delete Memory",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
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
                                if (mem.mediaType == "video" && mem.mediaData.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.Videocam, contentDescription = null, tint = ext.mintProgress, modifier = Modifier.size(20.dp))
                                        Text("Saved short video clip (${mem.mediaData.length * 3 / 4096} KB)", style = MaterialTheme.typography.bodySmall)
                                    }
                                } else if (mem.mediaData.isNotBlank()) {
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

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var caption by remember { mutableStateOf("") }
        var collection by remember { mutableStateOf("Personal") }
        var selectedUri by remember(prefillMediaUri) { mutableStateOf(prefillMediaUri) }
        var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) selectedUri = uri
        }
        val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
            if (ok) selectedUri = pendingCameraUri
        }
        fun launchCamera() {
            val file = File(context.cacheDir, "mem_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            takePicture.launch(uri)
        }
        val camPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            if (ok) launchCamera()
        }

        AlertDialog(
            onDismissRequest = {
                showAdd = false
                prefillMediaUri = null
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Save to Memories", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.imePadding()) {
                    SmartTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "Memory Title *",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Personal", "Study Snapshots", "Favorites").forEach { col ->
                            FilterChip(selected = collection == col, onClick = { collection = col }, label = { Text(col) })
                        }
                    }
                    SmartTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = "Caption / Notes (Optional)",
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SmartSecondaryButton(
                            text = "Photo/Video",
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                            icon = Icons.Filled.PhotoLibrary,
                            modifier = Modifier.weight(1f)
                        )
                        SmartSecondaryButton(
                            text = "Camera",
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchCamera() else camPerm.launch(Manifest.permission.CAMERA)
                            },
                            icon = Icons.Filled.CameraAlt,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (selectedUri != null) {
                        StatusPill("Media selected ✓", ext.mintProgress)
                    }
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Save",
                    onClick = {
                        onSaveMemory(title.ifBlank { "Memory Snapshot" }, caption, collection, selectedUri)
                        showAdd = false
                        prefillMediaUri = null
                    },
                    enabled = selectedUri != null || title.isNotBlank() || caption.isNotBlank()
                )
            },
            dismissButton = {
                TextButton(onClick = {
                    showAdd = false
                    prefillMediaUri = null
                }) { Text("Cancel") }
            }
        )
    }
}

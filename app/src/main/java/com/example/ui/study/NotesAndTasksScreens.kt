package com.example.ui.study

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LocalNoteEntity
import com.example.data.local.LocalTaskEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartProgressRing
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSmartStudyColors

@Composable
fun NotesScreen(
    notes: List<LocalNoteEntity>,
    isOnline: Boolean,
    onBack: () -> Unit,
    onSaveNote: (id: String?, title: String, content: String, folder: String, category: String, pinned: Boolean, bookmarked: Boolean) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    var search by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All") }
    var showBookmarkedOnly by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<LocalNoteEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val folders = remember(notes) {
        listOf("All") + notes.map { it.folder.ifBlank { "General" } }.distinct().sorted()
    }
    val filtered = remember(notes, search, selectedFolder, showBookmarkedOnly) {
        notes.filter { note ->
            val matchSearch = search.isBlank() ||
                note.title.contains(search, ignoreCase = true) ||
                note.content.contains(search, ignoreCase = true)
            val matchFolder = selectedFolder == "All" || note.folder.equals(selectedFolder, ignoreCase = true)
            val matchBookmark = !showBookmarkedOnly || note.bookmarked
            matchSearch && matchFolder && matchBookmark
        }.sortedWith(compareByDescending<LocalNoteEntity> { it.pinned }.thenByDescending { it.updatedAtMillis })
    }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Study Notes",
                    subtitle = "${notes.size} saved • ${if (isOnline) "Synced" else "Offline"}",
                    onBack = onBack,
                    backTestTag = "notes_back_button"
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { editingNote = null; showEditor = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("add_note_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Create note")
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    SmartTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = "Search notes, topics, keywords...",
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notes_search_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = showBookmarkedOnly,
                            onClick = { showBookmarkedOnly = !showBookmarkedOnly },
                            label = { Text("Bookmarked") },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        folders.forEach { folder ->
                            FilterChip(
                                selected = selectedFolder == folder,
                                onClick = { selectedFolder = folder },
                                label = { Text(folder) },
                                shape = RoundedCornerShape(999.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                                    selectedLabelColor = MaterialTheme.colorScheme.secondary
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        EmptyStateCard(
                            title = "No notes yet",
                            subtitle = "Tap + to save offline-first notes with folders, pins & automatic cloud sync.",
                            icon = Icons.Filled.NoteAlt
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(filtered, key = { it.id }) { note ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                accentBorder = if (note.pinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                                onClick = { editingNote = note; showEditor = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            note.title.ifBlank { "Untitled" },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(note.folder.ifBlank { "General" }, ext.lavenderHighlight)
                                            StatusPill(
                                                if (note.synced) "Synced" else if (isOnline) "Syncing" else "Offline",
                                                if (note.synced) ext.mintProgress else MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                onSaveNote(note.id, note.title, note.content, note.folder, note.category, !note.pinned, note.bookmarked)
                                            }
                                        ) {
                                            Icon(
                                                if (note.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = "Pin note",
                                                tint = if (note.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                onSaveNote(note.id, note.title, note.content, note.folder, note.category, note.pinned, !note.bookmarked)
                                            }
                                        ) {
                                            Icon(
                                                if (note.bookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                                contentDescription = "Bookmark note",
                                                tint = if (note.bookmarked) ext.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteNote(note.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete note", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                if (note.content.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        note.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        NoteEditorDialog(
            initial = editingNote,
            onDismiss = { showEditor = false },
            onSave = { title, content, folder, category, pinned, bookmarked ->
                onSaveNote(editingNote?.id, title, content, folder, category, pinned, bookmarked)
                showEditor = false
            }
        )
    }
}

@Composable
private fun NoteEditorDialog(
    initial: LocalNoteEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Boolean, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var folder by remember { mutableStateOf(initial?.folder ?: "General") }
    var category by remember { mutableStateOf(initial?.category ?: "Study") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (initial == null) "New Note" else "Edit Note", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.imePadding()) {
                SmartTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmartTextField(
                        value = folder,
                        onValueChange = { folder = it },
                        label = "Folder",
                        modifier = Modifier.weight(1f)
                    )
                    SmartTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = "Category",
                        modifier = Modifier.weight(1f)
                    )
                }
                SmartTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = "Content",
                    singleLine = false,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_content_input")
                )
            }
        },
        confirmButton = {
            SmartPrimaryButton(
                text = "Save",
                onClick = {
                    if (title.isNotBlank() || content.isNotBlank()) {
                        onSave(title, content, folder, category, initial?.pinned ?: false, initial?.bookmarked ?: false)
                    }
                },
                modifier = Modifier.testTag("save_note_button")
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun TasksScreen(
    tasks: List<LocalTaskEntity>,
    onBack: () -> Unit,
    onSaveTask: (id: String?, title: String, priority: String, dueDate: String, completed: Boolean) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    var showCreate by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newDue by remember { mutableStateOf("") }
    var newPriority by remember { mutableStateOf("medium") }

    val completedCount = tasks.count { it.completed }
    val progress = if (tasks.isEmpty()) 0f else completedCount.toFloat() / tasks.size.toFloat()

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Daily Tasks",
                    subtitle = "$completedCount of ${tasks.size} completed",
                    onBack = onBack
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showCreate = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("add_task_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add task")
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    accentBorder = ext.mintProgress.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Daily Completion", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                if (tasks.isEmpty()) "Add your first study goal below"
                                else "$completedCount done • ${tasks.size - completedCount} remaining",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                color = ext.mintProgress,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                        Spacer(Modifier.size(16.dp))
                        SmartProgressRing(
                            progress = progress,
                            size = 56.dp,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            progressColor = ext.mintProgress,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            label = "${(progress * 100).toInt()}%"
                        )
                    }
                }

                if (tasks.isEmpty()) {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        EmptyStateCard(
                            title = "No tasks added",
                            subtitle = "Track assignments, exam prep, and daily study goals.",
                            icon = Icons.Filled.Checklist
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(tasks, key = { it.id }) { task ->
                            val priorityColor = when (task.priority) {
                                "high" -> ext.coralAccent
                                "low" -> ext.mintProgress
                                else -> ext.goldAccent
                            }
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                accentBorder = priorityColor.copy(alpha = if (task.completed) 0.15f else 0.35f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Checkbox(
                                        checked = task.completed,
                                        onCheckedChange = { checked ->
                                            onSaveTask(task.id, task.title, task.priority, task.dueDate, checked)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = ext.mintProgress)
                                    )
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            task.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            StatusPill(task.priority.uppercase(), priorityColor)
                                            if (task.dueDate.isNotBlank()) {
                                                Text(
                                                    "Due: ${task.dueDate}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    IconButton(onClick = { onDeleteTask(task.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.error)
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
        AlertDialog(
            onDismissRequest = { showCreate = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("New Task", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.imePadding()) {
                    SmartTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = "Task title *",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_title_input")
                    )
                    SmartTextField(
                        value = newDue,
                        onValueChange = { newDue = it },
                        label = "Due date (e.g. Tomorrow 6 PM)",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("low", "medium", "high").forEach { p ->
                            FilterChip(
                                selected = newPriority == p,
                                onClick = { newPriority = p },
                                label = { Text(p.replaceFirstChar { it.uppercase() }) },
                                shape = RoundedCornerShape(999.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Add Task",
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            onSaveTask(null, newTitle, newPriority, newDue, false)
                            newTitle = ""
                            newDue = ""
                            showCreate = false
                        }
                    },
                    modifier = Modifier.testTag("save_task_button")
                )
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

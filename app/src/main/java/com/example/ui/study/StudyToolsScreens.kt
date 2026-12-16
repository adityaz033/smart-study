package com.example.ui.study

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.example.data.local.LocalFlashcardEntity
import com.example.data.local.LocalPdfBookmarkEntity
import com.example.data.local.LocalPdfEntity
import com.example.data.local.LocalTimetableEntity
import com.example.data.model.FormulaCatalog
import com.example.data.model.FormulaItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.LocalSmartStudyColors
import kotlinx.coroutines.flow.Flow
import java.io.File

@Composable
fun FormulaBookScreen(
    bookmarkedIds: Set<String>,
    onBack: () -> Unit,
    onToggleBookmark: (FormulaItem) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    var search by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("All") }
    var bookmarkedOnly by remember { mutableStateOf(false) }

    val items = remember(search, selectedSubject, bookmarkedOnly, bookmarkedIds) {
        FormulaCatalog.allFormulas.filter { f ->
            val matchSub = selectedSubject == "All" || f.subject == selectedSubject
            val matchSearch = search.isBlank() ||
                f.title.contains(search, ignoreCase = true) ||
                f.expression.contains(search, ignoreCase = true) ||
                f.category.contains(search, ignoreCase = true)
            val matchSaved = !bookmarkedOnly || bookmarkedIds.contains(f.id)
            matchSub && matchSearch && matchSaved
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
                    title = "Formula Book",
                    subtitle = "${items.size} formulas",
                    onBack = onBack
                )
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
                        label = "Search formula, variable, topic...",
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = bookmarkedOnly,
                            onClick = { bookmarkedOnly = !bookmarkedOnly },
                            label = { Text("Saved") },
                            shape = RoundedCornerShape(999.dp)
                        )
                        FormulaCatalog.subjects.forEach { subj ->
                            FilterChip(
                                selected = selectedSubject == subj,
                                onClick = { selectedSubject = subj },
                                label = { Text(subj) },
                                shape = RoundedCornerShape(999.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (items.isEmpty()) {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        EmptyStateCard(
                            title = "No matching formulas",
                            subtitle = "Try another keyword or subject filter.",
                            icon = Icons.AutoMirrored.Filled.MenuBook
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        items(items, key = { it.id }) { f ->
                            val saved = bookmarkedIds.contains(f.id)
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                accentBorder = if (saved) ext.goldAccent.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(f.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        StatusPill("${f.subject} • ${f.category}", MaterialTheme.colorScheme.secondary)
                                    }
                                    IconButton(onClick = { onToggleBookmark(f) }) {
                                        Icon(
                                            if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = "Bookmark formula",
                                            tint = if (saved) ext.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        f.expression,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFont),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(f.variablesExplanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Text("Example: ${f.example}", style = MaterialTheme.typography.bodyMedium, color = ext.mintProgress, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimetableScreen(
    slots: List<LocalTimetableEntity>,
    onBack: () -> Unit,
    onSaveSlot: (id: String?, dayOfWeek: Int, subject: String, startTime: String, endTime: String, room: String, reminder: Boolean) -> Unit,
    onDeleteSlot: (String) -> Unit
) {
    val days = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
    var selectedDay by remember { mutableIntStateOf(1) }
    var showAdd by remember { mutableStateOf(false) }

    val daySlots = remember(slots, selectedDay) {
        slots.filter { it.dayOfWeek == selectedDay }.sortedBy { it.startTime }
    }

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Weekly Timetable",
                    subtitle = "${days.first { it.first == selectedDay }.second} • ${daySlots.size} classes",
                    onBack = onBack
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showAdd = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("add_timetable_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add class slot")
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
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    days.forEach { (d, label) ->
                        FilterChip(
                            selected = selectedDay == d,
                            onClick = { selectedDay = d },
                            label = { Text(label) },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (daySlots.isEmpty()) {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        EmptyStateCard(
                            title = "No classes on ${days.first { it.first == selectedDay }.second}",
                            subtitle = "Tap + to schedule lectures or study blocks.",
                            icon = Icons.Filled.Schedule
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(daySlots, key = { it.id }) { slot ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(slot.subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${slot.startTime} – ${slot.endTime}${if (slot.room.isNotBlank()) " • ${slot.room}" else ""}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = slot.reminderEnabled,
                                            onCheckedChange = { enabled ->
                                                onSaveSlot(slot.id, slot.dayOfWeek, slot.subject, slot.startTime, slot.endTime, slot.room, enabled)
                                            }
                                        )
                                        IconButton(onClick = { onDeleteSlot(slot.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete slot", tint = MaterialTheme.colorScheme.error)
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

    if (showAdd) {
        var subject by remember { mutableStateOf("") }
        var start by remember { mutableStateOf("09:00") }
        var end by remember { mutableStateOf("10:00") }
        var room by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add Timetable Slot", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.imePadding()) {
                    SmartTextField(value = subject, onValueChange = { subject = it }, label = "Subject *", modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmartTextField(value = start, onValueChange = { start = it }, label = "Start", modifier = Modifier.weight(1f))
                        SmartTextField(value = end, onValueChange = { end = it }, label = "End", modifier = Modifier.weight(1f))
                    }
                    SmartTextField(value = room, onValueChange = { room = it }, label = "Room / Link", modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Save",
                    onClick = {
                        if (subject.isNotBlank()) {
                            onSaveSlot(null, selectedDay, subject, start, end, room, true)
                            showAdd = false
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun FlashcardsScreen(
    flashcards: List<LocalFlashcardEntity>,
    onBack: () -> Unit,
    onSaveFlashcard: (id: String?, front: String, back: String, category: String, mastery: String, reviewCount: Int) -> Unit,
    onDeleteFlashcard: (String) -> Unit
) {
    val ext = LocalSmartStudyColors.current
    var showCreate by remember { mutableStateOf(false) }
    var reviewIndex by remember { mutableIntStateOf(-1) }
    var flipped by remember { mutableStateOf(false) }

    val flipRotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "flashcard_flip"
    )

    SmartAtmosphericBackground {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            containerColor = Color.Transparent,
            topBar = {
                SmartTopBar(
                    title = "Flashcards",
                    subtitle = if (reviewIndex >= 0 && flashcards.isNotEmpty()) {
                        "Card ${(reviewIndex % flashcards.size) + 1} of ${flashcards.size}"
                    } else "${flashcards.size} cards",
                    onBack = onBack,
                    actions = {
                        if (flashcards.isNotEmpty() && reviewIndex < 0) {
                            TextButton(onClick = { reviewIndex = 0; flipped = false }) { Text("Study Mode") }
                        } else if (reviewIndex >= 0) {
                            TextButton(onClick = { reviewIndex = -1 }) { Text("Exit") }
                        }
                    }
                )
            },
            floatingActionButton = {
                if (reviewIndex < 0) {
                    FloatingActionButton(
                        onClick = { showCreate = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("add_flashcard_fab")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add flashcard")
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    if (reviewIndex >= 0 && flashcards.isNotEmpty()) {
                        val card = flashcards[reviewIndex % flashcards.size]
                        val showBack = flipRotation > 90f
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .graphicsLayer {
                                    rotationY = flipRotation
                                    cameraDistance = 12f * density
                                }
                                .clickable { flipped = !flipped },
                            accentBorder = if (showBack) ext.mintProgress.copy(alpha = 0.6f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (showBack) rotationY = 180f
                                    },
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                StatusPill(
                                    "${card.category} • ${if (showBack) "ANSWER" else "QUESTION"} (tap to flip)",
                                    if (showBack) ext.mintProgress else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (showBack) card.back else card.front,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    "Reviewed ${card.reviewCount} times • ${card.mastery}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            SmartSecondaryButton(
                                text = "Needs Practice",
                                onClick = {
                                    onSaveFlashcard(card.id, card.front, card.back, card.category, "difficult", card.reviewCount + 1)
                                    flipped = false
                                    reviewIndex = (reviewIndex + 1) % flashcards.size
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SmartPrimaryButton(
                                text = "Got It",
                                onClick = {
                                    onSaveFlashcard(card.id, card.front, card.back, card.category, "known", card.reviewCount + 1)
                                    flipped = false
                                    reviewIndex = (reviewIndex + 1) % flashcards.size
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else if (flashcards.isEmpty()) {
                        EmptyStateCard(
                            title = "No flashcards yet",
                            subtitle = "Create front/back cards for quick active-recall review.",
                            icon = Icons.Filled.Style
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(flashcards, key = { it.id }) { card ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(card.front, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Text(card.back, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(Modifier.height(2.dp))
                                            StatusPill(
                                                "${card.category} • ${card.mastery}",
                                                if (card.mastery == "known") ext.mintProgress else MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        IconButton(onClick = { onDeleteFlashcard(card.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete flashcard", tint = MaterialTheme.colorScheme.error)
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

    if (showCreate) {
        var front by remember { mutableStateOf("") }
        var back by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("General") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Create Flashcard", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.imePadding()) {
                    SmartTextField(value = front, onValueChange = { front = it }, label = "Front / Question *", singleLine = false, modifier = Modifier.fillMaxWidth())
                    SmartTextField(value = back, onValueChange = { back = it }, label = "Back / Answer *", singleLine = false, modifier = Modifier.fillMaxWidth())
                    SmartTextField(value = cat, onValueChange = { cat = it }, label = "Category", modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                SmartPrimaryButton(
                    text = "Save",
                    onClick = {
                        if (front.isNotBlank() && back.isNotBlank()) {
                            onSaveFlashcard(null, front, back, cat, "new", 0)
                            showCreate = false
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun PdfViewerScreen(
    pdfs: List<LocalPdfEntity>,
    observeBookmarks: (String) -> Flow<List<LocalPdfBookmarkEntity>>,
    onImportPdf: (android.net.Uri, Int) -> Unit,
    onDeletePdf: (String) -> Unit,
    onAddBookmark: (String, Int, String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    var activePdf by remember { mutableStateOf<LocalPdfEntity?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var count = 0
            try {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    PdfRenderer(pfd).use { r -> count = r.pageCount }
                }
            } catch (_: Exception) {}
            onImportPdf(uri, count)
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
                    title = activePdf?.title ?: "Offline PDF Notes",
                    subtitle = activePdf?.let { "${it.pageCount} pages" } ?: "${pdfs.size} saved",
                    onBack = { if (activePdf != null) activePdf = null else onBack() }
                )
            },
            floatingActionButton = {
                if (activePdf == null) {
                    FloatingActionButton(
                        onClick = { picker.launch(arrayOf("application/pdf")) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("import_pdf_fab")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Import PDF")
                    }
                }
            }
        ) { padding ->
            val current = activePdf
            if (current == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                        if (pdfs.isEmpty()) {
                            EmptyStateCard(
                                title = "No offline PDFs saved",
                                subtitle = "Tap + to pick a PDF from your device via Android SAF and read it offline anytime.",
                                icon = Icons.Filled.PictureAsPdf
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 88.dp)
                            ) {
                                items(pdfs, key = { it.id }) { pdf ->
                                    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { activePdf = pdf }) {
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
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                                }
                                                Column {
                                                    Text(pdf.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                    Text("${pdf.pageCount} pages • Saved offline", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            IconButton(onClick = { onDeletePdf(pdf.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete PDF", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val bookmarks by remember(current.id) { observeBookmarks(current.id) }.collectAsState(initial = emptyList())
                var pageIndex by remember(current.id) { mutableIntStateOf(0) }
                var totalPages by remember(current.id) { mutableIntStateOf(current.pageCount) }
                var renderedBitmap by remember(current.id, pageIndex) { mutableStateOf<Bitmap?>(null) }

                DisposableEffect(current.localFilePath, pageIndex) {
                    var pfd: ParcelFileDescriptor? = null
                    var renderer: PdfRenderer? = null
                    try {
                        val file = File(current.localFilePath)
                        if (file.exists()) {
                            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                            renderer = PdfRenderer(pfd)
                            totalPages = renderer.pageCount
                            if (renderer.pageCount > 0) {
                                val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
                                renderer.openPage(safeIndex).use { page ->
                                    val bmp = createBitmap(page.width * 2, page.height * 2)
                                    bmp.eraseColor(android.graphics.Color.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    renderedBitmap = bmp
                                }
                            }
                        }
                    } catch (_: Exception) {}
                    onDispose {
                        try { renderer?.close() } catch (_: Exception) {}
                        try { pfd?.close() } catch (_: Exception) {}
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GlassCard(
                        modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                                Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "Previous page")
                            }
                            Text(
                                "Page ${pageIndex + 1} / ${totalPages.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFont)
                            )
                            Row {
                                IconButton(onClick = { onAddBookmark(current.id, pageIndex, "Page ${pageIndex + 1}") }) {
                                    Icon(Icons.Filled.Bookmark, contentDescription = "Bookmark this page", tint = ext.goldAccent)
                                }
                                IconButton(onClick = { if (pageIndex + 1 < totalPages) pageIndex++ }, enabled = pageIndex + 1 < totalPages) {
                                    Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "Next page")
                                }
                            }
                        }
                    }

                    if (bookmarks.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            bookmarks.forEach { bm ->
                                FilterChip(
                                    selected = pageIndex == bm.pageIndex,
                                    onClick = { pageIndex = bm.pageIndex },
                                    label = { Text(bm.label) },
                                    shape = RoundedCornerShape(999.dp),
                                    trailingIcon = {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Remove bookmark",
                                            modifier = Modifier.clickable { onRemoveBookmark(bm.id) }
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = renderedBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "PDF Page ${pageIndex + 1}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Text("Unable to render PDF file", color = Color.DarkGray)
                        }
                    }
                }
            }
        }
    }
}

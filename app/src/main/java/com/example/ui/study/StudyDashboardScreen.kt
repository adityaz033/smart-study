package com.example.ui.study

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LocalFlashcardEntity
import com.example.data.local.LocalNoteEntity
import com.example.data.local.LocalPdfEntity
import com.example.data.local.LocalTaskEntity
import com.example.data.local.LocalTimetableEntity
import com.example.data.model.Announcement
import com.example.data.model.AppConfig
import com.example.data.model.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.OFFICIAL_APP_NAME
import com.example.ui.components.OFFICIAL_TAGLINE
import com.example.ui.components.OfflineBanner
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartNotificationBadge
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartProgressRing
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartSectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

private data class SubjectProgressSummary(
    val subject: String,
    val notesCount: Int,
    val cardsCount: Int,
    val masteredCardsCount: Int,
    val progress: Float
)

@Composable
fun StudyDashboardScreen(
    appConfig: AppConfig,
    profile: UserProfile?,
    notes: List<LocalNoteEntity>,
    tasks: List<LocalTaskEntity>,
    timetable: List<LocalTimetableEntity>,
    flashcards: List<LocalFlashcardEntity>,
    pdfs: List<LocalPdfEntity>,
    pendingSyncCount: Int,
    isOnline: Boolean,
    unreadNotificationsCount: Int = 0,
    announcements: List<Announcement> = emptyList(),
    onSyncNow: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenNotes: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenFormulas: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenPdfs: () -> Unit,
    onOpenSettings: () -> Unit,
    isAdmin: Boolean = false,
    onOpenAdminPanel: () -> Unit = {},
    onOpenInvite: () -> Unit = {},
    onOpenAbout: () -> Unit = {}
) {
    val ext = LocalSmartStudyColors.current
    val openTasksCount = tasks.count { !it.completed }
    val completedTasksCount = tasks.count { it.completed }
    val masteredCardsCount = remember(flashcards) { flashcards.count { it.mastery.equals("mastered", ignoreCase = true) } }
    val dueCardsCount = remember(flashcards) { flashcards.count { !it.mastery.equals("mastered", ignoreCase = true) } }
    val taskProgress = if (tasks.isEmpty()) 1f else completedTasksCount.toFloat() / tasks.size.toFloat()
    val progressPercentLabel = if (tasks.isEmpty()) "Ready" else "${(taskProgress * 100).toInt()}%"

    var dailyGoalTarget by remember { mutableIntStateOf(5) }
    val dailyCompletedUnits = completedTasksCount + masteredCardsCount + notes.size.coerceAtMost(2)
    val dailyGoalProgress = (dailyCompletedUnits.toFloat() / dailyGoalTarget.toFloat()).coerceIn(0f, 1f)

    // Focus timer state (Pomodoro: 25m Study, 15m Sprint, 5m Break)
    var focusDurationMins by remember { mutableIntStateOf(25) }
    var focusSecondsLeft by remember { mutableIntStateOf(25 * 60) }
    var focusRunning by remember { mutableStateOf(false) }

    LaunchedEffect(focusRunning) {
        while (focusRunning && focusSecondsLeft > 0) {
            delay(1000L)
            focusSecondsLeft -= 1
            if (focusSecondsLeft <= 0) {
                focusRunning = false
            }
        }
    }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val todayIndex = remember {
        when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            else -> 7
        }
    }
    val todaySlots = remember(timetable, todayIndex) {
        timetable.filter { it.dayOfWeek == todayIndex }.sortedBy { it.startTime }
    }
    val upcomingTasks = remember(tasks) {
        tasks.filter { !it.completed }.sortedBy {
            when (it.priority.lowercase()) {
                "high" -> 0
                "medium" -> 1
                else -> 2
            }
        }.take(3)
    }
    val revisionCards = remember(flashcards) {
        flashcards.filter { !it.mastery.equals("mastered", ignoreCase = true) }.take(3)
    }
    val recentNotes = remember(notes) { notes.sortedByDescending { it.updatedAtMillis }.take(2) }

    val subjectSummaries = remember(notes, flashcards) {
        val groupedNames = (notes.map { it.folder.ifBlank { "General" } } +
            flashcards.map { it.category.ifBlank { "General" } }).distinct()
        groupedNames.map { subj ->
            val nCount = notes.count { it.folder.ifBlank { "General" }.equals(subj, ignoreCase = true) }
            val subjectCards = flashcards.filter { it.category.ifBlank { "General" }.equals(subj, ignoreCase = true) }
            val mastered = subjectCards.count { it.mastery.equals("mastered", ignoreCase = true) }
            val ratio = when {
                subjectCards.isNotEmpty() -> mastered.toFloat() / subjectCards.size.toFloat()
                nCount > 0 -> 0.55f
                else -> 0f
            }
            SubjectProgressSummary(
                subject = subj,
                notesCount = nCount,
                cardsCount = subjectCards.size,
                masteredCardsCount = mastered,
                progress = ratio.coerceIn(0f, 1f)
            )
        }.take(4)
    }

    val studyStreakDays = remember(notes, tasks, flashcards, profile) {
        val activeSignals = (notes.size + completedTasksCount + masteredCardsCount)
        if (activeSignals == 0) 0 else maxOf(1L, profile?.streakCount ?: 1L)
    }

    SmartAtmosphericBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("study_dashboard_root"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Consumer Header
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenProfile)
                            .padding(vertical = 4.dp)
                    ) {
                        UserAvatar(
                            displayName = profile?.displayName?.ifBlank { "S" } ?: "S",
                            avatarBase64 = profile?.avatarData ?: "",
                            size = 44.dp,
                            online = true
                        )
                        Column {
                            Text(
                                text = "$greeting, ${profile?.displayName?.ifBlank { "Scholar" } ?: "Scholar"}",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${appConfig.appName.ifBlank { OFFICIAL_APP_NAME }} • $OFFICIAL_TAGLINE",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.coralAccent,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dashboard_notifications_button")
                            ) {
                                Icon(
                                    Icons.Filled.Notifications,
                                    contentDescription = "Notifications",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            SmartNotificationBadge(
                                count = unreadNotificationsCount,
                                modifier = Modifier.padding(top = 6.dp, end = 6.dp)
                            )
                        }
                        IconButton(
                            onClick = onSyncNow,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("study_sync_button")
                        ) {
                            Icon(
                                Icons.Filled.Sync,
                                contentDescription = "Sync workspace",
                                tint = if (pendingSyncCount > 0) ext.orangeAccent else MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("open_settings_button")
                        ) {
                            Icon(
                                Icons.Filled.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    OfflineBanner(visible = !isOnline)
                }
            }

            // Bright Joyful Hero Study Overview Card
            item {
                GlassCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    accentBorder = ext.peachAccent.copy(alpha = 0.8f),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_study_bright),
                            contentDescription = "Study workspace banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.94f),
                                shape = RoundedCornerShape(SmartRadius.pill)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)) {
                                    StatusPill(
                                        text = if (isOnline) "Cloud Synced" else "Offline Ready",
                                        color = if (isOnline) ext.mintProgress else ext.goldAccent
                                    )
                                }
                            }
                            if (pendingSyncCount > 0) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.94f),
                                    shape = RoundedCornerShape(SmartRadius.pill)
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)) {
                                        StatusPill(
                                            text = "$pendingSyncCount queued",
                                            color = ext.coralAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ext.heroGradient)
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        "Your Study Flow",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        if (tasks.isEmpty()) "Organize classes, notes & flashcards effortlessly."
                                        else "$completedTasksCount of ${tasks.size} tasks finished today",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                SmartProgressRing(
                                    progress = taskProgress,
                                    size = 68.dp,
                                    trackColor = Color.White.copy(alpha = 0.30f),
                                    progressColor = ext.yellowAccent,
                                    labelColor = Color.White,
                                    label = progressPercentLabel
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HeroStatChip("${notes.size}", "Notes", Modifier.weight(1f), onOpenNotes)
                                HeroStatChip("$openTasksCount", "Tasks", Modifier.weight(1f), onOpenTasks)
                                HeroStatChip("${flashcards.size}", "Cards", Modifier.weight(1f), onOpenFlashcards)
                                HeroStatChip("${pdfs.size}", "PDFs", Modifier.weight(1f), onOpenPdfs)
                            }
                        }
                    }
                }
            }

            // Daily Study Streak & Daily Goals Card
            item {
                GlassCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .testTag("study_goals_card"),
                    accentBorder = ext.goldAccent.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = ext.orangeAccent)
                            Column {
                                Text("Daily Goals & Study Streak", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "$studyStreakDays day study streak • $dailyCompletedUnits / $dailyGoalTarget units today",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill("${(dailyGoalProgress * 100).toInt()}%", ext.mintProgress)
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { dailyGoalProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = ext.mintProgress,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily target:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf(3, 5, 8).forEach { target ->
                            FilterChip(
                                selected = dailyGoalTarget == target,
                                onClick = { dailyGoalTarget = target },
                                label = { Text("$target items") },
                                modifier = Modifier.testTag("daily_goal_chip_$target")
                            )
                        }
                    }
                }
            }

            // Interactive Focus Timer (Pomodoro) Card
            item {
                GlassCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .testTag("focus_timer_card"),
                    accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Column {
                                Text("Focus Timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${focusDurationMins}m Pomodoro Study Session",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        val mins = focusSecondsLeft / 60
                        val secs = focusSecondsLeft % 60
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", mins, secs),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("focus_timer_display")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(25 to "Deep 25m", 15 to "Sprint 15m", 5 to "Break 5m").forEach { (minsVal, label) ->
                            FilterChip(
                                selected = focusDurationMins == minsVal,
                                onClick = {
                                    focusRunning = false
                                    focusDurationMins = minsVal
                                    focusSecondsLeft = minsVal * 60
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("focus_preset_${minsVal}m")
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmartPrimaryButton(
                            text = if (focusRunning) "Pause" else "Start Focus",
                            onClick = { focusRunning = !focusRunning },
                            icon = if (focusRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("focus_timer_toggle_button")
                        )
                        SmartSecondaryButton(
                            text = "Reset",
                            onClick = {
                                focusRunning = false
                                focusSecondsLeft = focusDurationMins * 60
                            },
                            icon = Icons.Filled.Refresh,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("focus_timer_reset_button")
                        )
                    }
                }
            }

            if (announcements.isNotEmpty()) {
                item {
                    val latest = announcements.first()
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .testTag("dashboard_announcement_card"),
                        accentBorder = ext.mintProgress.copy(alpha = 0.4f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ext.mintProgress.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Campaign, contentDescription = null, tint = ext.mintProgress, modifier = Modifier.size(18.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(latest.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(latest.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Today's Study Plan & Revision Planner
            item {
                GlassCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .testTag("study_plan_card"),
                    accentBorder = ext.peachAccent.copy(alpha = 0.5f)
                ) {
                    SmartSectionHeader(
                        title = "Today's Study Plan & Revision",
                        actionLabel = "Flashcards",
                        onActionClick = onOpenFlashcards
                    )
                    Spacer(Modifier.height(6.dp))
                    if (todaySlots.isEmpty() && upcomingTasks.isEmpty() && revisionCards.isEmpty()) {
                        Text(
                            "Add timetable classes, study tasks, or flashcards to auto-build your daily study plan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        todaySlots.take(2).forEach { slot ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenTimetable)
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Class: ${slot.subject}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                StatusPill("${slot.startTime}-${slot.endTime}", MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (dueCardsCount > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenFlashcards)
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Revision Queue: $dueCardsCount flashcards due", style = MaterialTheme.typography.bodyMedium)
                                StatusPill("Review", ext.coralAccent)
                            }
                        }
                    }
                }
            }

            // Subject-wise Progress Card
            if (subjectSummaries.isNotEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .testTag("subject_progress_card")
                    ) {
                        SmartSectionHeader(
                            title = "Subject Progress",
                            actionLabel = "Notes",
                            onActionClick = onOpenNotes
                        )
                        Spacer(Modifier.height(8.dp))
                        subjectSummaries.forEach { subj ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(subj.subject, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${subj.notesCount} notes • ${subj.masteredCardsCount}/${subj.cardsCount} mastered",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { subj.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = ext.coralAccent,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Formula Book Shortcuts
            item {
                GlassCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .testTag("formula_shortcuts_card")
                ) {
                    SmartSectionHeader(
                        title = "Formula Book Shortcuts",
                        actionLabel = "Open All",
                        onActionClick = onOpenFormulas
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Mathematics", "Physics", "Computer Science", "Trigonometry").forEach { topic ->
                            AssistChip(
                                onClick = onOpenFormulas,
                                label = { Text(topic) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = ext.mintProgress
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Study Tools Grid
            item {
                SmartSectionHeader(
                    title = "Workspace Tools",
                    modifier = Modifier.widthIn(max = 760.dp)
                )
            }

            item {
                Column(
                    modifier = Modifier.widthIn(max = 760.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StudyToolTile(
                            title = "Notes",
                            subtitle = "${notes.size} saved",
                            icon = Icons.Filled.NoteAlt,
                            accent = MaterialTheme.colorScheme.primary,
                            tag = "tile_notes",
                            onClick = onOpenNotes,
                            modifier = Modifier.weight(1f)
                        )
                        StudyToolTile(
                            title = "Math Suite",
                            subtitle = "5 calculators",
                            icon = Icons.Filled.Calculate,
                            accent = ext.orangeAccent,
                            tag = "tile_calculator",
                            onClick = onOpenCalculator,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StudyToolTile(
                            title = "Formulas",
                            subtitle = "Math, Phys, CS",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            accent = ext.mintProgress,
                            tag = "tile_formulas",
                            onClick = onOpenFormulas,
                            modifier = Modifier.weight(1f)
                        )
                        StudyToolTile(
                            title = "Timetable",
                            subtitle = "${todaySlots.size} today",
                            icon = Icons.Filled.Schedule,
                            accent = ext.goldAccent,
                            tag = "tile_timetable",
                            onClick = onOpenTimetable,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StudyToolTile(
                            title = "Daily Tasks",
                            subtitle = "$openTasksCount remaining",
                            icon = Icons.Filled.Checklist,
                            accent = ext.coralAccent,
                            tag = "tile_tasks",
                            onClick = onOpenTasks,
                            modifier = Modifier.weight(1f)
                        )
                        StudyToolTile(
                            title = "Flashcards",
                            subtitle = "${flashcards.size} cards",
                            icon = Icons.Filled.Style,
                            accent = ext.pinkAccent,
                            tag = "tile_flashcards",
                            onClick = onOpenFlashcards,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    StudyToolTile(
                        title = "PDF Reader",
                        subtitle = "${pdfs.size} offline study documents",
                        icon = Icons.Filled.PictureAsPdf,
                        accent = ext.goldAccent,
                        tag = "tile_pdfs",
                        onClick = onOpenPdfs,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (upcomingTasks.isNotEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        onClick = onOpenTasks
                    ) {
                        SmartSectionHeader(
                            title = "Focus Tasks",
                            actionLabel = "Manage",
                            onActionClick = onOpenTasks
                        )
                        Spacer(Modifier.height(4.dp))
                        upcomingTasks.forEach { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                StatusPill(
                                    text = task.priority.replaceFirstChar { it.uppercase() },
                                    color = when (task.priority) {
                                        "high" -> ext.coralAccent
                                        "medium" -> ext.goldAccent
                                        else -> ext.mintProgress
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (recentNotes.isNotEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                        onClick = onOpenNotes
                    ) {
                        SmartSectionHeader(
                            title = "Recent Notes",
                            actionLabel = "Open Notes",
                            onActionClick = onOpenNotes
                        )
                        Spacer(Modifier.height(6.dp))
                        recentNotes.forEach { note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(note.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        note.content.ifBlank { note.folder },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusPill(note.folder, ext.lavenderHighlight)
                            }
                        }
                    }
                }
            }

            if (isAdmin) {
                item {
                    SmartSecondaryButton(
                        text = "Return to Super Admin Dashboard",
                        onClick = onOpenAdminPanel,
                        icon = Icons.Filled.AdminPanelSettings,
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .testTag("dashboard_admin_button")
                    )
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                ) {
                    SmartSecondaryButton(
                        text = "Invite Friends",
                        onClick = onOpenInvite,
                        icon = Icons.Filled.Share,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_invite_button")
                    )
                    SmartSecondaryButton(
                        text = "About App",
                        onClick = onOpenAbout,
                        icon = Icons.Filled.Info,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_about_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatChip(
    count: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.White.copy(alpha = 0.24f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(count, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.92f), maxLines = 1)
        }
    }
}

@Composable
private fun StudyToolTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.testTag(tag),
        accentBorder = accent.copy(alpha = 0.25f),
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

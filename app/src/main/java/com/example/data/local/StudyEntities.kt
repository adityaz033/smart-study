package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_notes")
data class LocalNoteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val content: String,
    val folder: String,
    val category: String,
    val pinned: Boolean = false,
    val bookmarked: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val pendingDelete: Boolean = false
)

@Entity(tableName = "local_tasks")
data class LocalTaskEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val priority: String = "medium",
    val dueDate: String = "",
    val completed: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val pendingDelete: Boolean = false
)

@Entity(tableName = "local_timetable")
data class LocalTimetableEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dayOfWeek: Int,
    val subject: String,
    val startTime: String,
    val endTime: String,
    val room: String = "",
    val reminderEnabled: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val pendingDelete: Boolean = false
)

@Entity(tableName = "local_flashcards")
data class LocalFlashcardEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val front: String,
    val back: String,
    val category: String,
    val mastery: String = "new",
    val reviewCount: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val pendingDelete: Boolean = false
)

@Entity(tableName = "local_pdfs")
data class LocalPdfEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val localFilePath: String,
    val pageCount: Int = 0,
    val lastPage: Int = 0,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_pdf_bookmarks")
data class LocalPdfBookmarkEntity(
    @PrimaryKey val id: String,
    val pdfId: String,
    val userId: String,
    val pageIndex: Int,
    val label: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_formula_bookmarks")
data class LocalFormulaBookmarkEntity(
    @PrimaryKey val formulaId: String,
    val userId: String,
    val subject: String,
    val title: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val queueId: Long = 0,
    val userId: String,
    val entityType: String, // "note", "task", "timetable", "flashcard", "formula"
    val entityId: String,
    val operation: String, // "upsert", "delete"
    val createdAtMillis: Long = System.currentTimeMillis()
)

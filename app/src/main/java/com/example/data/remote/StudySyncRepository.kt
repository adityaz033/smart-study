package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.R
import com.example.data.local.LocalFlashcardEntity
import com.example.data.local.LocalFormulaBookmarkEntity
import com.example.data.local.LocalNoteEntity
import com.example.data.local.LocalPdfBookmarkEntity
import com.example.data.local.LocalPdfEntity
import com.example.data.local.LocalTaskEntity
import com.example.data.local.LocalTimetableEntity
import com.example.data.local.StudyDao
import com.example.data.local.SyncQueueEntity
import com.example.data.model.FormulaItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StudySyncRepository(
    private val dao: StudyDao,
    private val db: FirebaseFirestore,
    private val context: Context,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(dao: StudyDao, context: Context) : this(
        dao = dao,
        db = FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id)),
        context = context.applicationContext
    )

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun observeNotes(uid: String): Flow<List<LocalNoteEntity>> = dao.observeNotes(uid)
    fun observeTasks(uid: String): Flow<List<LocalTaskEntity>> = dao.observeTasks(uid)
    fun observeTimetable(uid: String): Flow<List<LocalTimetableEntity>> = dao.observeTimetable(uid)
    fun observeFlashcards(uid: String): Flow<List<LocalFlashcardEntity>> = dao.observeFlashcards(uid)
    fun observePdfs(uid: String): Flow<List<LocalPdfEntity>> = dao.observePdfs(uid)
    fun observePdfBookmarks(uid: String, pdfId: String): Flow<List<LocalPdfBookmarkEntity>> = dao.observePdfBookmarks(uid, pdfId)
    fun observeFormulaBookmarks(uid: String): Flow<List<LocalFormulaBookmarkEntity>> = dao.observeFormulaBookmarks(uid)
    fun observePendingSyncCount(uid: String): Flow<List<SyncQueueEntity>> = dao.observeSyncQueue(uid)

    // --- NOTES ---
    suspend fun saveNote(
        uid: String,
        existingId: String?,
        title: String,
        content: String,
        folder: String,
        category: String,
        pinned: Boolean,
        bookmarked: Boolean
    ): Result<Unit> {
        val cleanTitle = title.trim().ifBlank { "Untitled Note" }.take(200)
        val noteId = existingId ?: UUID.randomUUID().toString().replace("-", "").take(20)
        val now = System.currentTimeMillis()
        val entity = LocalNoteEntity(
            id = noteId,
            userId = uid,
            title = cleanTitle,
            content = content.take(50000),
            folder = folder.trim().ifBlank { "General" }.take(60),
            category = category.trim().ifBlank { "Study" }.take(60),
            pinned = pinned,
            bookmarked = bookmarked,
            updatedAtMillis = now,
            synced = false
        )
        dao.upsertNote(entity)
        dao.enqueueSync(SyncQueueEntity(userId = uid, entityType = "note", entityId = noteId, operation = "upsert"))
        return flushSyncQueue(uid)
    }

    suspend fun deleteNote(uid: String, noteId: String): Result<Unit> {
        val existing = dao.getNoteById(uid, noteId)
        if (existing != null) {
            dao.upsertNote(existing.copy(pendingDelete = true, synced = false))
        }
        dao.enqueueSync(SyncQueueEntity(userId = uid, entityType = "note", entityId = noteId, operation = "delete"))
        return flushSyncQueue(uid)
    }

    // --- TASKS ---
    suspend fun saveTask(
        uid: String,
        existingId: String?,
        title: String,
        priority: String,
        dueDate: String,
        completed: Boolean
    ): Result<Unit> {
        val taskId = existingId ?: UUID.randomUUID().toString().replace("-", "").take(20)
        val entity = LocalTaskEntity(
            id = taskId,
            userId = uid,
            title = title.trim().take(200),
            priority = priority.lowercase().takeIf { it in listOf("low", "medium", "high") } ?: "medium",
            dueDate = dueDate.trim().take(40),
            completed = completed,
            updatedAtMillis = System.currentTimeMillis(),
            synced = false
        )
        dao.upsertTask(entity)
        dao.enqueueSync(SyncQueueEntity(userId = uid, entityType = "task", entityId = taskId, operation = "upsert"))
        return flushSyncQueue(uid)
    }

    suspend fun deleteTask(uid: String, taskId: String): Result<Unit> {
        val existing = dao.getTaskById(uid, taskId)
        if (existing != null) dao.upsertTask(existing.copy(pendingDelete = true))
        dao.enqueueSync(SyncQueueEntity(userId = uid, entityType = "task", entityId = taskId, operation = "delete"))
        return flushSyncQueue(uid)
    }

    // --- TIMETABLE ---
    suspend fun saveTimetableSlot(
        uid: String,
        existingId: String?,
        dayOfWeek: Int,
        subject: String,
        startTime: String,
        endTime: String,
        room: String,
        reminderEnabled: Boolean
    ): Result<Unit> {
        val slotId = existingId ?: UUID.randomUUID().toString().replace("-", "").take(20)
        val entity = LocalTimetableEntity(
            id = slotId,
            userId = uid,
            dayOfWeek = dayOfWeek.coerceIn(1, 7),
            subject = subject.trim().take(100),
            startTime = startTime.trim().take(20),
            endTime = endTime.trim().take(20),
            room = room.trim().take(60),
            reminderEnabled = reminderEnabled,
            updatedAtMillis = System.currentTimeMillis(),
            synced = false
        )
        dao.upsertTimetable(entity)
        dao.enqueueSync(SyncQueueEntity(userId = uid, entityType = "timetable", entityId = slotId, operation = "upsert"))
        return flushSyncQueue(uid)
    }

    suspend fun deleteTimetableSlot(uid: String, slotId: String): Result<Unit> {
        val existing = dao.getTimetableById(uid, slotId)
        if (existing != null) dao.upsertTimetable(existing.copy(pendingDelete = true))
        dao.enqueueSync(SyncQueueEntity(userId = uid, entityType = "timetable", entityId = slotId, operation = "delete"))
        return flushSyncQueue(uid)
    }

    // --- FLASHCARDS ---
    suspend fun saveFlashcard(
        uid: String,
        existingId: String?,
        front: String,
        back: String,
        category: String,
        mastery: String,
        reviewCount: Int
    ): Result<Unit> {
        val cardId = existingId ?: UUID.randomUUID().toString().replace("-", "").take(20)
        val entity = LocalFlashcardEntity(
            id = cardId,
            userId = uid,
            front = front.trim().take(500),
            back = back.trim().take(1000),
            category = category.trim().ifBlank { "General" }.take(60),
            mastery = mastery.takeIf { it in listOf("new", "learning", "known", "difficult") } ?: "new",
            reviewCount = reviewCount.coerceAtLeast(0),
            updatedAtMillis = System.currentTimeMillis(),
            synced = false
        )
        dao.upsertFlashcard(entity)
        dao.enqueueSync(SyncQueueEntity(userId = uid, entityType = "flashcard", entityId = cardId, operation = "upsert"))
        return flushSyncQueue(uid)
    }

    suspend fun deleteFlashcard(uid: String, cardId: String): Result<Unit> {
        val existing = dao.getFlashcardById(uid, cardId)
        if (existing != null) dao.upsertFlashcard(existing.copy(pendingDelete = true))
        dao.enqueueSync(SyncQueueEntity(userId = uid, entityType = "flashcard", entityId = cardId, operation = "delete"))
        return flushSyncQueue(uid)
    }

    // --- FORMULA BOOKMARKS ---
    suspend fun toggleFormulaBookmark(uid: String, formula: FormulaItem, currentlySaved: Boolean): Result<Unit> {
        if (currentlySaved) {
            dao.deleteFormulaBookmark(uid, formula.id)
            dao.enqueueSync(SyncQueueEntity(userId = uid, entityType = "formula", entityId = formula.id, operation = "delete"))
        } else {
            dao.upsertFormulaBookmark(
                LocalFormulaBookmarkEntity(
                    formulaId = formula.id,
                    userId = uid,
                    subject = formula.subject,
                    title = formula.title
                )
            )
            dao.enqueueSync(SyncQueueEntity(userId = uid, entityType = "formula", entityId = formula.id, operation = "upsert"))
        }
        return flushSyncQueue(uid)
    }

    // --- LOCAL PDFs & BOOKMARKS ---
    suspend fun saveLocalPdf(pdf: LocalPdfEntity) = dao.upsertPdf(pdf)
    suspend fun deleteLocalPdf(uid: String, pdfId: String) = dao.deletePdf(uid, pdfId)
    suspend fun addPdfBookmark(uid: String, pdfId: String, pageIndex: Int, label: String) {
        dao.upsertPdfBookmark(
            LocalPdfBookmarkEntity(
                id = UUID.randomUUID().toString().replace("-", "").take(20),
                pdfId = pdfId,
                userId = uid,
                pageIndex = pageIndex,
                label = label.ifBlank { "Page ${pageIndex + 1}" }
            )
        )
    }
    suspend fun removePdfBookmark(uid: String, bookmarkId: String) = dao.deletePdfBookmark(uid, bookmarkId)

    suspend fun clearLocalUserData(uid: String) {
        dao.deleteAllNotesForUser(uid)
        dao.deleteAllTasksForUser(uid)
        dao.deleteAllTimetableForUser(uid)
        dao.deleteAllFlashcardsForUser(uid)
        dao.deleteAllPdfsForUser(uid)
        dao.deleteAllPdfBookmarksForUser(uid)
        dao.deleteAllFormulaBookmarksForUser(uid)
        dao.deleteAllSyncQueueForUser(uid)
    }

    // --- SYNC QUEUE FLUSH & REMOTE PULL ---
    suspend fun flushSyncQueue(uid: String): Result<Unit> {
        if (auth.currentUser?.uid != uid || !isOnline()) {
            return Result.success(Unit) // Saved safely offline in Room
        }
        val queue = dao.getSyncQueueOnce(uid)
        for (item in queue) {
            try {
                when (item.entityType) {
                    "note" -> syncNoteItem(uid, item)
                    "task" -> syncTaskItem(uid, item)
                    "timetable" -> syncTimetableItem(uid, item)
                    "flashcard" -> syncFlashcardItem(uid, item)
                    "formula" -> syncFormulaItem(uid, item)
                }
                dao.removeSyncItem(item.queueId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "users/$uid/${item.entityType}/${item.entityId}")
                return Result.failure(e)
            }
        }
        return Result.success(Unit)
    }

    suspend fun pullFromCloud(uid: String): Result<Unit> {
        if (auth.currentUser?.uid != uid || !isOnline()) return Result.success(Unit)
        return try {
            val notesSnap = db.collection("users").document(uid).collection("notes").get().await()
            for (doc in notesSnap.documents) {
                val local = dao.getNoteById(uid, doc.id)
                val remoteMillis = doc.getLong("updatedAtMillis") ?: 0L
                if (local == null || (local.synced && remoteMillis > local.updatedAtMillis)) {
                    dao.upsertNote(
                        LocalNoteEntity(
                            id = doc.id,
                            userId = uid,
                            title = doc.getString("title") ?: "Untitled",
                            content = doc.getString("content") ?: "",
                            folder = doc.getString("folder") ?: "General",
                            category = doc.getString("category") ?: "Study",
                            pinned = doc.getBoolean("pinned") ?: false,
                            bookmarked = doc.getBoolean("bookmarked") ?: false,
                            updatedAtMillis = remoteMillis,
                            synced = true
                        )
                    )
                }
            }
            val tasksSnap = db.collection("users").document(uid).collection("tasks").get().await()
            for (doc in tasksSnap.documents) {
                if (dao.getTaskById(uid, doc.id) == null) {
                    dao.upsertTask(
                        LocalTaskEntity(
                            id = doc.id,
                            userId = uid,
                            title = doc.getString("title") ?: "",
                            priority = doc.getString("priority") ?: "medium",
                            dueDate = doc.getString("dueDate") ?: "",
                            completed = doc.getBoolean("completed") ?: false,
                            synced = true
                        )
                    )
                }
            }
            val ttSnap = db.collection("users").document(uid).collection("timetable").get().await()
            for (doc in ttSnap.documents) {
                if (dao.getTimetableById(uid, doc.id) == null) {
                    dao.upsertTimetable(
                        LocalTimetableEntity(
                            id = doc.id,
                            userId = uid,
                            dayOfWeek = (doc.getLong("dayOfWeek") ?: 1L).toInt(),
                            subject = doc.getString("subject") ?: "",
                            startTime = doc.getString("startTime") ?: "",
                            endTime = doc.getString("endTime") ?: "",
                            room = doc.getString("room") ?: "",
                            reminderEnabled = doc.getBoolean("reminderEnabled") ?: false,
                            synced = true
                        )
                    )
                }
            }
            val fcSnap = db.collection("users").document(uid).collection("flashcards").get().await()
            for (doc in fcSnap.documents) {
                if (dao.getFlashcardById(uid, doc.id) == null) {
                    dao.upsertFlashcard(
                        LocalFlashcardEntity(
                            id = doc.id,
                            userId = uid,
                            front = doc.getString("front") ?: "",
                            back = doc.getString("back") ?: "",
                            category = doc.getString("category") ?: "General",
                            mastery = doc.getString("mastery") ?: "new",
                            reviewCount = (doc.getLong("reviewCount") ?: 0L).toInt(),
                            synced = true
                        )
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$uid/study_pull")
            Result.failure(e)
        }
    }

    private suspend fun syncNoteItem(uid: String, item: SyncQueueEntity) {
        val ref = db.collection("users").document(uid).collection("notes").document(item.entityId)
        if (item.operation == "delete") {
            ref.delete().await()
            dao.hardDeleteNote(uid, item.entityId)
        } else {
            val local = dao.getNoteById(uid, item.entityId) ?: return
            val existingSnap = ref.get().await()
            if (existingSnap.exists()) {
                ref.update(
                    mapOf(
                        "title" to local.title,
                        "content" to local.content,
                        "folder" to local.folder,
                        "category" to local.category,
                        "pinned" to local.pinned,
                        "bookmarked" to local.bookmarked,
                        "updatedAtMillis" to local.updatedAtMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to local.title,
                        "content" to local.content,
                        "folder" to local.folder,
                        "category" to local.category,
                        "pinned" to local.pinned,
                        "bookmarked" to local.bookmarked,
                        "updatedAtMillis" to local.updatedAtMillis,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            dao.upsertNote(local.copy(synced = true))
        }
    }

    private suspend fun syncTaskItem(uid: String, item: SyncQueueEntity) {
        val ref = db.collection("users").document(uid).collection("tasks").document(item.entityId)
        if (item.operation == "delete") {
            ref.delete().await()
            dao.hardDeleteTask(uid, item.entityId)
        } else {
            val local = dao.getTaskById(uid, item.entityId) ?: return
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "title" to local.title,
                        "priority" to local.priority,
                        "dueDate" to local.dueDate,
                        "completed" to local.completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to local.title,
                        "priority" to local.priority,
                        "dueDate" to local.dueDate,
                        "completed" to local.completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            dao.upsertTask(local.copy(synced = true))
        }
    }

    private suspend fun syncTimetableItem(uid: String, item: SyncQueueEntity) {
        val ref = db.collection("users").document(uid).collection("timetable").document(item.entityId)
        if (item.operation == "delete") {
            ref.delete().await()
            dao.hardDeleteTimetable(uid, item.entityId)
        } else {
            val local = dao.getTimetableById(uid, item.entityId) ?: return
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "dayOfWeek" to local.dayOfWeek,
                        "subject" to local.subject,
                        "startTime" to local.startTime,
                        "endTime" to local.endTime,
                        "room" to local.room,
                        "reminderEnabled" to local.reminderEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "dayOfWeek" to local.dayOfWeek,
                        "subject" to local.subject,
                        "startTime" to local.startTime,
                        "endTime" to local.endTime,
                        "room" to local.room,
                        "reminderEnabled" to local.reminderEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            dao.upsertTimetable(local.copy(synced = true))
        }
    }

    private suspend fun syncFlashcardItem(uid: String, item: SyncQueueEntity) {
        val ref = db.collection("users").document(uid).collection("flashcards").document(item.entityId)
        if (item.operation == "delete") {
            ref.delete().await()
            dao.hardDeleteFlashcard(uid, item.entityId)
        } else {
            val local = dao.getFlashcardById(uid, item.entityId) ?: return
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "front" to local.front,
                        "back" to local.back,
                        "category" to local.category,
                        "mastery" to local.mastery,
                        "reviewCount" to local.reviewCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "front" to local.front,
                        "back" to local.back,
                        "category" to local.category,
                        "mastery" to local.mastery,
                        "reviewCount" to local.reviewCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            dao.upsertFlashcard(local.copy(synced = true))
        }
    }

    private suspend fun syncFormulaItem(uid: String, item: SyncQueueEntity) {
        val ref = db.collection("users").document(uid).collection("saved_formulas").document(item.entityId)
        if (item.operation == "delete") {
            ref.delete().await()
        } else {
            val formula = com.example.data.model.FormulaCatalog.allFormulas.firstOrNull { it.id == item.entityId } ?: return
            ref.set(
                mapOf(
                    "userId" to uid,
                    "formulaId" to formula.id,
                    "subject" to formula.subject,
                    "title" to formula.title,
                    "createdAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }
    }
}

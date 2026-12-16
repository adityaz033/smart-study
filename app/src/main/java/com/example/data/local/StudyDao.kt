package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {
    // Notes
    @Query("SELECT * FROM local_notes WHERE userId = :userId AND pendingDelete = 0 ORDER BY pinned DESC, updatedAtMillis DESC")
    fun observeNotes(userId: String): Flow<List<LocalNoteEntity>>

    @Query("SELECT * FROM local_notes WHERE userId = :userId AND id = :noteId LIMIT 1")
    suspend fun getNoteById(userId: String, noteId: String): LocalNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: LocalNoteEntity)

    @Query("DELETE FROM local_notes WHERE userId = :userId AND id = :noteId")
    suspend fun hardDeleteNote(userId: String, noteId: String)

    // Tasks
    @Query("SELECT * FROM local_tasks WHERE userId = :userId AND pendingDelete = 0 ORDER BY completed ASC, updatedAtMillis DESC")
    fun observeTasks(userId: String): Flow<List<LocalTaskEntity>>

    @Query("SELECT * FROM local_tasks WHERE userId = :userId AND id = :taskId LIMIT 1")
    suspend fun getTaskById(userId: String, taskId: String): LocalTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: LocalTaskEntity)

    @Query("DELETE FROM local_tasks WHERE userId = :userId AND id = :taskId")
    suspend fun hardDeleteTask(userId: String, taskId: String)

    // Timetable
    @Query("SELECT * FROM local_timetable WHERE userId = :userId AND pendingDelete = 0 ORDER BY dayOfWeek ASC, startTime ASC")
    fun observeTimetable(userId: String): Flow<List<LocalTimetableEntity>>

    @Query("SELECT * FROM local_timetable WHERE userId = :userId AND id = :slotId LIMIT 1")
    suspend fun getTimetableById(userId: String, slotId: String): LocalTimetableEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimetable(slot: LocalTimetableEntity)

    @Query("DELETE FROM local_timetable WHERE userId = :userId AND id = :slotId")
    suspend fun hardDeleteTimetable(userId: String, slotId: String)

    // Flashcards
    @Query("SELECT * FROM local_flashcards WHERE userId = :userId AND pendingDelete = 0 ORDER BY updatedAtMillis DESC")
    fun observeFlashcards(userId: String): Flow<List<LocalFlashcardEntity>>

    @Query("SELECT * FROM local_flashcards WHERE userId = :userId AND id = :cardId LIMIT 1")
    suspend fun getFlashcardById(userId: String, cardId: String): LocalFlashcardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcard(card: LocalFlashcardEntity)

    @Query("DELETE FROM local_flashcards WHERE userId = :userId AND id = :cardId")
    suspend fun hardDeleteFlashcard(userId: String, cardId: String)

    // PDFs & Bookmarks
    @Query("SELECT * FROM local_pdfs WHERE userId = :userId ORDER BY addedAtMillis DESC")
    fun observePdfs(userId: String): Flow<List<LocalPdfEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPdf(pdf: LocalPdfEntity)

    @Query("DELETE FROM local_pdfs WHERE userId = :userId AND id = :pdfId")
    suspend fun deletePdf(userId: String, pdfId: String)

    @Query("SELECT * FROM local_pdf_bookmarks WHERE userId = :userId AND pdfId = :pdfId ORDER BY pageIndex ASC")
    fun observePdfBookmarks(userId: String, pdfId: String): Flow<List<LocalPdfBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPdfBookmark(bookmark: LocalPdfBookmarkEntity)

    @Query("DELETE FROM local_pdf_bookmarks WHERE userId = :userId AND id = :bookmarkId")
    suspend fun deletePdfBookmark(userId: String, bookmarkId: String)

    // Formula Bookmarks
    @Query("SELECT * FROM local_formula_bookmarks WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeFormulaBookmarks(userId: String): Flow<List<LocalFormulaBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFormulaBookmark(bookmark: LocalFormulaBookmarkEntity)

    @Query("DELETE FROM local_formula_bookmarks WHERE userId = :userId AND formulaId = :formulaId")
    suspend fun deleteFormulaBookmark(userId: String, formulaId: String)

    // Sync Queue
    @Query("SELECT * FROM sync_queue WHERE userId = :userId ORDER BY createdAtMillis ASC")
    fun observeSyncQueue(userId: String): Flow<List<SyncQueueEntity>>

    @Query("SELECT * FROM sync_queue WHERE userId = :userId ORDER BY createdAtMillis ASC")
    suspend fun getSyncQueueOnce(userId: String): List<SyncQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSync(item: SyncQueueEntity)

    @Query("DELETE FROM sync_queue WHERE queueId = :queueId")
    suspend fun removeSyncItem(queueId: Long)

    @Query("DELETE FROM sync_queue WHERE userId = :userId AND entityType = :entityType AND entityId = :entityId")
    suspend fun clearSyncItemsForEntity(userId: String, entityType: String, entityId: String)

    @Query("DELETE FROM local_notes WHERE userId = :userId")
    suspend fun deleteAllNotesForUser(userId: String)

    @Query("DELETE FROM local_tasks WHERE userId = :userId")
    suspend fun deleteAllTasksForUser(userId: String)

    @Query("DELETE FROM local_timetable WHERE userId = :userId")
    suspend fun deleteAllTimetableForUser(userId: String)

    @Query("DELETE FROM local_flashcards WHERE userId = :userId")
    suspend fun deleteAllFlashcardsForUser(userId: String)

    @Query("DELETE FROM local_pdfs WHERE userId = :userId")
    suspend fun deleteAllPdfsForUser(userId: String)

    @Query("DELETE FROM local_pdf_bookmarks WHERE userId = :userId")
    suspend fun deleteAllPdfBookmarksForUser(userId: String)

    @Query("DELETE FROM local_formula_bookmarks WHERE userId = :userId")
    suspend fun deleteAllFormulaBookmarksForUser(userId: String)

    @Query("DELETE FROM sync_queue WHERE userId = :userId")
    suspend fun deleteAllSyncQueueForUser(userId: String)
}

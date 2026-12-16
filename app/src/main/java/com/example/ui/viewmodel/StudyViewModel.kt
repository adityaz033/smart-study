package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalFlashcardEntity
import com.example.data.local.LocalFormulaBookmarkEntity
import com.example.data.local.LocalNoteEntity
import com.example.data.local.LocalPdfBookmarkEntity
import com.example.data.local.LocalPdfEntity
import com.example.data.local.LocalTaskEntity
import com.example.data.local.LocalTimetableEntity
import com.example.data.model.FormulaItem
import com.example.data.remote.MediaCompressionHelper
import com.example.data.remote.StudySyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class StudyViewModel(
    private val studyRepo: StudySyncRepository,
    val currentUserId: String
) : ViewModel() {

    val notes: StateFlow<List<LocalNoteEntity>> = studyRepo.observeNotes(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tasks: StateFlow<List<LocalTaskEntity>> = studyRepo.observeTasks(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val timetable: StateFlow<List<LocalTimetableEntity>> = studyRepo.observeTimetable(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val flashcards: StateFlow<List<LocalFlashcardEntity>> = studyRepo.observeFlashcards(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pdfs: StateFlow<List<LocalPdfEntity>> = studyRepo.observePdfs(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val formulaBookmarks: StateFlow<Set<String>> = studyRepo.observeFormulaBookmarks(currentUserId)
        .map { list -> list.map { it.formulaId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val pendingSyncCount: StateFlow<Int> = studyRepo.observePendingSyncCount(currentUserId)
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    private val _syncStatus = MutableStateFlow<String?>(null)
    val syncStatus: StateFlow<String?> = _syncStatus.asStateFlow()

    init {
        syncAll()
    }

    fun isOnline(): Boolean = studyRepo.isOnline()

    fun syncAll() {
        viewModelScope.launch {
            studyRepo.flushSyncQueue(currentUserId)
            studyRepo.pullFromCloud(currentUserId)
        }
    }

    fun clearSyncStatus() {
        _syncStatus.value = null
    }

    fun saveNote(id: String?, title: String, content: String, folder: String, category: String, pinned: Boolean, bookmarked: Boolean) {
        viewModelScope.launch {
            val res = studyRepo.saveNote(currentUserId, id, title, content, folder, category, pinned, bookmarked)
            _syncStatus.value = if (res.isSuccess) {
                if (studyRepo.isOnline()) "Note saved & synced" else "Saved offline (queued for sync)"
            } else {
                res.exceptionOrNull()?.message ?: "Saved locally; sync pending"
            }
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch { studyRepo.deleteNote(currentUserId, id) }
    }

    fun saveTask(id: String?, title: String, priority: String, dueDate: String, completed: Boolean) {
        viewModelScope.launch { studyRepo.saveTask(currentUserId, id, title, priority, dueDate, completed) }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch { studyRepo.deleteTask(currentUserId, id) }
    }

    fun saveTimetableSlot(id: String?, dayOfWeek: Int, subject: String, startTime: String, endTime: String, room: String, reminder: Boolean) {
        viewModelScope.launch { studyRepo.saveTimetableSlot(currentUserId, id, dayOfWeek, subject, startTime, endTime, room, reminder) }
    }

    fun deleteTimetableSlot(id: String) {
        viewModelScope.launch { studyRepo.deleteTimetableSlot(currentUserId, id) }
    }

    fun saveFlashcard(id: String?, front: String, back: String, category: String, mastery: String, reviewCount: Int) {
        viewModelScope.launch { studyRepo.saveFlashcard(currentUserId, id, front, back, category, mastery, reviewCount) }
    }

    fun deleteFlashcard(id: String) {
        viewModelScope.launch { studyRepo.deleteFlashcard(currentUserId, id) }
    }

    fun toggleFormulaBookmark(formula: FormulaItem) {
        viewModelScope.launch {
            val saved = formulaBookmarks.value.contains(formula.id)
            studyRepo.toggleFormulaBookmark(currentUserId, formula, saved)
        }
    }

    fun importPdf(context: Context, uri: Uri, pageCount: Int) {
        viewModelScope.launch {
            val pdfId = "pdf_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val res = MediaCompressionHelper.copyPdfToPrivateStorage(context, uri, pdfId)
            res.fold(
                onSuccess = { (name, path) ->
                    studyRepo.saveLocalPdf(
                        LocalPdfEntity(
                            id = pdfId,
                            userId = currentUserId,
                            title = name,
                            localFilePath = path,
                            pageCount = pageCount
                        )
                    )
                    _syncStatus.value = "PDF saved offline: $name"
                },
                onFailure = { _syncStatus.value = it.message ?: "PDF import failed" }
            )
        }
    }

    fun deletePdf(pdfId: String) {
        viewModelScope.launch { studyRepo.deleteLocalPdf(currentUserId, pdfId) }
    }

    fun observePdfBookmarks(pdfId: String): Flow<List<LocalPdfBookmarkEntity>> =
        studyRepo.observePdfBookmarks(currentUserId, pdfId)

    fun addPdfBookmark(pdfId: String, pageIndex: Int, label: String) {
        viewModelScope.launch { studyRepo.addPdfBookmark(currentUserId, pdfId, pageIndex, label) }
    }

    fun removePdfBookmark(bookmarkId: String) {
        viewModelScope.launch { studyRepo.removePdfBookmark(currentUserId, bookmarkId) }
    }

    suspend fun clearLocalUserData() {
        studyRepo.clearLocalUserData(currentUserId)
    }
}

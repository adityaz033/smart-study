package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.CryptoKeyManager
import com.example.data.local.LocalNoteEntity
import com.example.data.local.LocalTaskEntity
import com.example.data.local.SyncQueueEntity
import com.example.data.remote.AuthAndProfileRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudyAndSecurityUnitTest {

    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `username normalization and format validation enforce strict rules`() {
        assertEquals("aarav_07", AuthAndProfileRepository.normalizeUsername("  Aarav_07! "))
        assertTrue(AuthAndProfileRepository.isValidUsernameFormat("aarav_07"))
        assertFalse(AuthAndProfileRepository.isValidUsernameFormat("ab"))
    }

    @Test
    fun `PBKDF2 PIN hashing verifies matching PIN and rejects wrong PIN`() {
        val hash1 = CryptoKeyManager.hashPin("4829")
        val hash2 = CryptoKeyManager.hashPin("4829")
        assertNotEquals(hash1, hash2) // Random per-PIN salt
        assertTrue(CryptoKeyManager.verifyPin("4829", hash1))
        assertFalse(CryptoKeyManager.verifyPin("0000", hash1))
    }

    @Test
    fun `Room StudyDao stores offline notes tasks and sync queue entries`() = runTest {
        val dao = db.studyDao()
        dao.upsertNote(
            LocalNoteEntity(
                id = "n1",
                userId = "u1",
                title = "Physics Chapter 3",
                content = "F = ma",
                folder = "Physics",
                category = "Mechanics",
                pinned = true,
                synced = false
            )
        )
        dao.upsertTask(
            LocalTaskEntity(
                id = "t1",
                userId = "u1",
                title = "Solve 10 problems",
                priority = "high",
                dueDate = "Friday"
            )
        )
        dao.enqueueSync(SyncQueueEntity(userId = "u1", entityType = "note", entityId = "n1", operation = "upsert"))

        val notes = dao.observeNotes("u1").first()
        val tasks = dao.observeTasks("u1").first()
        val queue = dao.getSyncQueueOnce("u1")

        assertEquals(1, notes.size)
        assertEquals("Physics Chapter 3", notes[0].title)
        assertEquals(1, tasks.size)
        assertEquals("high", tasks[0].priority)
        assertEquals(1, queue.size)
    }
}

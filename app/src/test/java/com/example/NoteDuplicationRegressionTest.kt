package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.TasheelDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NoteDuplicationRegressionTest {
    private lateinit var db: TasheelDatabase
    private val ownerId = "test_user"

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TasheelDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun repeatedEditsAndAutosavesPreserveStableNoteIdAndNeverDuplicate() = runTest {
        val noteDao = db.noteDao()
        val stableId = "note_stable_001"
        val initialBlocks = listOf(NoteBlockDraft(id = "blk_1", type = NoteBlockType.TEXT, content = "Draft 1"))

        val created = noteDao.saveNoteWithBlocksIdempotent(
            ownerId = ownerId,
            noteId = stableId,
            title = "Initial Title",
            category = "work",
            pinned = false,
            archived = false,
            blocks = initialBlocks,
            nowMs = 1_000L,
        )

        // Identical autosave must be strictly idempotent (no new note, no updatedAt bump)
        val sameAutosave = noteDao.saveNoteWithBlocksIdempotent(
            ownerId = ownerId,
            noteId = stableId,
            title = "Initial Title",
            category = "work",
            pinned = false,
            archived = false,
            blocks = initialBlocks,
            nowMs = 2_000L,
        )
        assertEquals(created.id, sameAutosave.id)
        assertEquals(1_000L, sameAutosave.createdAtMs)
        assertEquals(1_000L, sameAutosave.updatedAtMs)

        // Real edit updates content and updatedAtMs while keeping ID and createdAtMs unchanged
        val editedBlocks = listOf(
            NoteBlockDraft(id = "blk_1", type = NoteBlockType.TEXT, content = "Updated body"),
            NoteBlockDraft(id = "blk_2", type = NoteBlockType.CHECKLIST, content = "Verify tests"),
        )
        val edited = noteDao.saveNoteWithBlocksIdempotent(
            ownerId = ownerId,
            noteId = stableId,
            title = "Edited Title",
            category = "work",
            pinned = true,
            archived = false,
            blocks = editedBlocks,
            nowMs = 5_000L,
        )

        val allNotes = noteDao.observeAll(ownerId).first()
        assertEquals(1, allNotes.size)
        assertEquals(stableId, edited.id)
        assertEquals(1_000L, edited.createdAtMs)
        assertEquals(5_000L, edited.updatedAtMs)
        assertEquals("Edited Title", allNotes.first().title)
        assertTrue(allNotes.first().pinned)
        assertEquals(2, noteDao.getBlocks(ownerId, stableId).size)
    }
}

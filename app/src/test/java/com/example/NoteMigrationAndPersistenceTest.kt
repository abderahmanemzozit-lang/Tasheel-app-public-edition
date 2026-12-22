package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.entitlement.EntitlementManager
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.TasheelDatabase
import com.example.data.notes.BuiltInNoteTemplates
import com.example.data.repository.OfflineFirstTasheelRepository
import com.example.data.sync.TasheelSyncEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NoteMigrationAndPersistenceTest {
    private lateinit var context: Context
    private lateinit var db: TasheelDatabase
    private lateinit var entitlementManager: EntitlementManager
    private lateinit var repo: OfflineFirstTasheelRepository
    private val ownerId = "migration_user"

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, TasheelDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        entitlementManager = EntitlementManager(db.prefsDao(), ownerId, debugBuildOverride = true)
        repo = OfflineFirstTasheelRepository(
            db = db,
            syncEngine = TasheelSyncEngine(db, null, ownerId),
            reminderScheduler = null,
            entitlementManager = entitlementManager,
            ownerId = ownerId,
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun migration1To2PreservesExistingNotesBlocksAndEntitlements() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null) // in-memory SQLite
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                """
                                CREATE TABLE notes (
                                    id TEXT NOT NULL PRIMARY KEY,
                                    ownerId TEXT NOT NULL,
                                    title TEXT NOT NULL,
                                    category TEXT NOT NULL,
                                    previewText TEXT NOT NULL,
                                    pinned INTEGER NOT NULL,
                                    archived INTEGER NOT NULL,
                                    contentHash TEXT NOT NULL,
                                    createdAtMs INTEGER NOT NULL,
                                    updatedAtMs INTEGER NOT NULL,
                                    deletedAtMs INTEGER,
                                    syncState TEXT NOT NULL
                                )
                                """.trimIndent(),
                            )
                            db.execSQL(
                                """
                                CREATE TABLE entitlements (
                                    ownerId TEXT NOT NULL PRIMARY KEY,
                                    tier TEXT NOT NULL,
                                    source TEXT NOT NULL,
                                    expiresAtMs INTEGER,
                                    updatedAtMs INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )
                            db.execSQL(
                                "INSERT INTO notes VALUES ('n1', 'u1', 'Legacy Note', 'work', 'Saved text', 1, 0, 'abc', 1000, 2000, NULL, 'synced')",
                            )
                            db.execSQL(
                                "INSERT INTO entitlements VALUES ('u1', 'plus', 'debug_code', 9999999999, 1000)",
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    },
                )
                .build(),
        )
        val supportDb = helper.writableDatabase
        TasheelDatabase.MIGRATION_1_2.migrate(supportDb)

        supportDb.query("SELECT id, ownerId, title, createdAtMs, folderId, docType, favorite, trashedAtMs FROM notes WHERE id='n1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("n1", c.getString(0))
            assertEquals("u1", c.getString(1))
            assertEquals("Legacy Note", c.getString(2))
            assertEquals(1000L, c.getLong(3))
            assertTrue(c.isNull(4))
            assertEquals("document", c.getString(5))
            assertEquals(0, c.getInt(6))
            assertTrue(c.isNull(7))
        }

        supportDb.query("SELECT tier, status, autoRenew, lastVerifiedAtMs FROM entitlements WHERE ownerId='u1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("plus", c.getString(0))
            assertEquals("active", c.getString(1))
            assertEquals(0, c.getInt(2))
        }

        listOf("note_folders", "note_templates", "note_versions", "usage_counters").forEach { tbl ->
            supportDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$tbl'").use { c ->
                assertTrue("Expected table $tbl after MIGRATION_1_2", c.moveToFirst())
            }
        }
        helper.close()
    }

    @Test
    fun foldersFavoritesArchiveTrashRestoreAndPermanentDeleteWorkCleanly() = runTest {
        val folder = repo.createNoteFolder("Projects")!!
        val note = repo.createNewNote(title = "Roadmap", folderId = folder.id)
        repo.setNoteFavorite(note.id, true)
        repo.setNotePinned(note.id, true)
        repo.setNoteArchived(note.id, true)

        val active = repo.observeNotes().first()
        assertEquals(1, active.size)
        assertEquals(folder.id, active.first().folderId)
        assertTrue(active.first().favorite)
        assertTrue(active.first().pinned)
        assertTrue(active.first().archived)

        // Move to trash excludes from active list, puts in trash list
        repo.moveNoteToTrash(note.id)
        assertTrue(repo.observeNotes().first().isEmpty())
        assertEquals(1, repo.observeTrashedNotes().first().size)

        // Restore returns note to active list intact
        repo.restoreNoteFromTrash(note.id)
        assertEquals(1, repo.observeNotes().first().size)
        assertTrue(repo.observeTrashedNotes().first().isEmpty())

        // Deleting folder clears folderId without deleting the note
        repo.deleteNoteFolder(folder.id)
        assertNull(db.noteDao().getById(ownerId, note.id)?.folderId)

        // Permanent delete marks tombstone for cloud sync and hides from active + trash lists
        repo.deleteNotePermanently(note.id)
        val tombstoned = db.noteDao().getById(ownerId, note.id)
        assertNotNull(tombstoned?.deletedAtMs)
        assertEquals("pending_delete", tombstoned?.syncState)
        assertTrue(repo.observeNotes().first().isEmpty())
        assertTrue(repo.observeTrashedNotes().first().isEmpty())
    }

    @Test
    fun fullTextSearchFindsContentInsideBlocksAndTemplatesRespectPlusGate() = runTest {
        val note = repo.createNewNote(
            title = "Weekly Sync",
            initialBlocks = listOf(NoteBlockDraft(type = NoteBlockType.TEXT, content = "Confirm Morocco launch checklist")),
        )
        assertEquals(setOf(note.id), repo.searchNotesFullText("morocco"))
        assertEquals(setOf(note.id), repo.searchNotesFullText("weekly"))
        assertTrue(repo.searchNotesFullText("nonexistent_token_xyz").isEmpty())

        val freeTemplate = BuiltInNoteTemplates.all(isArabic = false).first { !it.isPlus }
        val plusTemplate = BuiltInNoteTemplates.all(isArabic = false).first { it.isPlus }

        // Free user can use Free template but not Plus template
        assertNotNull(repo.createNoteFromTemplate(freeTemplate))
        assertNull(repo.createNoteFromTemplate(plusTemplate))

        // Unlock Plus in debug build -> Plus template works & version snapshots save
        entitlementManager.redeemDebugTestCode("expo2000")
        val createdFromPlus = repo.createNoteFromTemplate(plusTemplate)
        assertNotNull(createdFromPlus)
        assertFalse(db.noteDao().getBlocks(ownerId, createdFromPlus!!.id).isEmpty())

        val snap = repo.saveVersionSnapshot(
            noteId = createdFromPlus.id,
            title = createdFromPlus.title,
            blocks = db.noteDao().getBlocks(ownerId, createdFromPlus.id).map { b ->
                NoteBlockDraft(id = b.id, type = NoteBlockType.fromKey(b.blockType), content = b.content, payloadJson = b.payloadJson)
            },
            label = "v1",
        )
        assertNotNull(snap)
        assertEquals(1, repo.observeNoteVersions(createdFromPlus.id).first().size)
    }
}

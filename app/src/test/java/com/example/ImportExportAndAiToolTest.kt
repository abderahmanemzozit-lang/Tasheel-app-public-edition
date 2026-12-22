package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiActionExecutor
import com.example.data.ai.AiProposedAction
import com.example.data.ai.TasheelAiClient
import com.example.data.entitlement.EntitlementManager
import com.example.data.export.ImportResult
import com.example.data.export.TasheelImportExport
import com.example.data.local.db.TasheelDatabase
import com.example.data.repository.OfflineFirstTasheelRepository
import com.example.data.sync.TasheelSyncEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImportExportAndAiToolTest {
    private lateinit var db: TasheelDatabase
    private lateinit var repo: OfflineFirstTasheelRepository
    private val ownerId = "owner_backup_test"

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TasheelDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = OfflineFirstTasheelRepository(
            db = db,
            syncEngine = TasheelSyncEngine(db, null, ownerId),
            reminderScheduler = null,
            entitlementManager = EntitlementManager(db.prefsDao(), ownerId, debugBuildOverride = true),
            ownerId = ownerId,
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun exportAndNonDestructiveImportPreserveNewerLocalRecords() = runTest {
        val task = repo.createTask(title = "Original task", priority = "high")!!
        repo.createGoal(title = "Read 10 books")
        repo.createNewNote(title = "Architecture Note")

        val json = TasheelImportExport.exportJson(db, ownerId)
        assertTrue(json.contains("\"schemaVersion\": 2"))
        assertFalse(json.contains("apiKey"))

        // Update local task so it is newer than backup
        repo.updateTask(task.copy(title = "Newer local title"))

        // Import backup — must NOT overwrite newer local task
        val res = TasheelImportExport.importJson(db, ownerId, json)
        assertTrue(res is ImportResult.Success)
        assertEquals("Newer local title", db.taskDao().getById(ownerId, task.id)!!.title)

        // Importing into a fresh owner restores all records cleanly
        val restored = TasheelImportExport.importJson(db, "fresh_owner", json)
        assertTrue(restored is ImportResult.Success)
        val summary = (restored as ImportResult.Success).summary
        assertEquals(1, summary.tasksImported)
        assertEquals(1, summary.goalsImported)
        assertEquals(1, summary.notesImported)
    }

    @Test
    fun aiToolParserAndExecutorEnforceConfirmationAndAuditLog() = runTest {
        val raw = """
            Done, I'll add that task for you.
            <tasheel_action>{"tool":"create_task","summary":"Create task Buy milk","args":{"title":"Buy milk","priority":"low"}}</tasheel_action>
        """.trimIndent()
        val parsed = TasheelAiClient.extractProposedAction(raw)
        assertNotNull(parsed)
        assertEquals("create_task", parsed!!.toolName)
        assertFalse(parsed.requiresConfirmation)
        assertEquals("Done, I'll add that task for you.", TasheelAiClient.stripActionBlock(raw))

        val executor = AiActionExecutor(db, repo)
        val exec = executor.execute(parsed, conversationId = "conv_1", userConfirmed = true)
        assertTrue(exec.success)
        assertEquals(1, repo.observeTasks().first().size)

        // Destructive action requires explicit confirmation
        val deleteAction = AiProposedAction(
            toolName = "delete_task",
            summary = "Delete Buy milk",
            argsJson = """{"title":"Buy milk"}""",
            requiresConfirmation = true,
        )
        val denied = executor.execute(deleteAction, "conv_1", userConfirmed = false)
        assertFalse(denied.success)
        assertEquals(1, repo.observeTasks().first().size)

        val confirmed = executor.execute(deleteAction, "conv_1", userConfirmed = true)
        assertTrue(confirmed.success)
        assertTrue(repo.observeTasks().first().isEmpty())
        assertEquals(2, db.aiDao().observeActionLogs(ownerId).first().size)
    }
}

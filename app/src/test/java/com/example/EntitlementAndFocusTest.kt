package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.entitlement.DevCodeResult
import com.example.data.entitlement.EntitlementManager
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.TasheelDatabase
import com.example.data.repository.OfflineFirstTasheelRepository
import com.example.data.sync.TasheelSyncEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EntitlementAndFocusTest {
    private lateinit var db: TasheelDatabase
    private val ownerId = "test_owner"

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
    fun debugTestCodeOnlyWorksInDebugAndExistingPlusContentStaysReadable() = runTest {
        val releaseManager = EntitlementManager(db.prefsDao(), ownerId, debugBuildOverride = false)
        assertEquals(DevCodeResult.NotAvailableInRelease, releaseManager.redeemDebugTestCode("expo2000"))
        assertFalse(releaseManager.getEntitlement().isPlusActive)
        // Basic tables (<=4x6) are now Free; Charts and File attachments remain Plus-gated
        assertTrue(releaseManager.getEntitlement().canAddBlockType(NoteBlockType.TABLE))
        assertFalse(releaseManager.getEntitlement().canAddBlockType(NoteBlockType.CHART))
        assertFalse(releaseManager.getEntitlement().canAddBlockType(NoteBlockType.FILE))
        assertTrue(releaseManager.getEntitlement().canViewExistingAdvancedContent())

        val debugManager = EntitlementManager(db.prefsDao(), ownerId, debugBuildOverride = true)
        assertEquals(DevCodeResult.InvalidCode, debugManager.redeemDebugTestCode("wrong"))
        assertEquals(DevCodeResult.Unlocked, debugManager.redeemDebugTestCode("expo2000"))
        assertTrue(debugManager.getEntitlement().isPlusActive)
        assertTrue(debugManager.getEntitlement().canAddBlockType(NoteBlockType.CHART))

        debugManager.resetToFree()
        assertFalse(debugManager.getEntitlement().isPlusActive)
        assertTrue(debugManager.getEntitlement().canViewExistingAdvancedContent())
    }

    @Test
    fun focusRecordsOnlyActualDurationAndGoalProgressComputesFromMilestones() = runTest {
        val manager = EntitlementManager(db.prefsDao(), ownerId, debugBuildOverride = true)
        val repo = OfflineFirstTasheelRepository(
            db = db,
            syncEngine = TasheelSyncEngine(db, null, ownerId),
            reminderScheduler = null,
            entitlementManager = manager,
            ownerId = ownerId,
        )

        val partial = repo.recordFocusSession(
            mode = "focus",
            plannedSeconds = 1500,
            actualSeconds = 320,
            completed = false,
            startedAtMs = 10_000L,
            endedAtMs = 330_000L,
        )
        assertEquals(320, partial.actualSeconds)
        assertFalse(partial.completed)

        val goal = repo.createGoal(title = "Launch Tasheel", milestones = listOf("Schema", "Editor"))!!
        val ms = db.goalMilestoneDao().getByGoal(ownerId, goal.id)
        assertEquals(2, ms.size)
        repo.toggleMilestone(ms.first(), true)
        val refreshedGoal = db.goalDao().getById(ownerId, goal.id)!!
        assertEquals(50, refreshedGoal.progressPercent)
        assertFalse(refreshedGoal.completed)
        repo.toggleMilestone(ms.last(), true)
        assertEquals(100, db.goalDao().getById(ownerId, goal.id)!!.progressPercent)
        assertEquals(1, repo.observeFocusSessions().first().size)
    }
}

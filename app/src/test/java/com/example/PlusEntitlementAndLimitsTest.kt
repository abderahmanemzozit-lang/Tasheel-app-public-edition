package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.entitlement.BillingActionResult
import com.example.data.entitlement.DevCodeResult
import com.example.data.entitlement.EntitlementManager
import com.example.data.entitlement.EntitlementState
import com.example.data.entitlement.PlanLimitsConfig
import com.example.data.entitlement.PlusFeature
import com.example.data.entitlement.QuotaCheckResult
import com.example.data.entitlement.SubscriptionStatus
import com.example.data.entitlement.SubscriptionTier
import com.example.data.entitlement.UsageLimitService
import com.example.data.local.db.TasheelDatabase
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
class PlusEntitlementAndLimitsTest {
    private lateinit var db: TasheelDatabase
    private val ownerId = "plus_test_user"
    private val fixedNow = 1_750_000_000_000L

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
    fun allTenFeatureIdsMatchExactContractAndSubscriptionStates() {
        val expectedIds = setOf(
            "notes.advanced_tables",
            "notes.advanced_charts",
            "notes.advanced_templates",
            "notes.advanced_pdf_export",
            "notes.ai_full_document_review",
            "notes.ai_advanced_generation",
            "notes.ai_extended_usage",
            "notes.version_history",
            "notes.document_insights",
            "notes.advanced_storage",
        )
        assertEquals(expectedIds, PlusFeature.entries.map { it.id }.toSet())

        val free = EntitlementState(SubscriptionTier.FREE, SubscriptionStatus.FREE)
        val active = EntitlementState(SubscriptionTier.PLUS, SubscriptionStatus.ACTIVE, expiresAtMs = fixedNow + 10_000L)
        val trial = EntitlementState(SubscriptionTier.PLUS, SubscriptionStatus.TRIAL, expiresAtMs = fixedNow + 10_000L)
        val canceledActive = EntitlementState(SubscriptionTier.PLUS, SubscriptionStatus.CANCELED_ACTIVE, expiresAtMs = fixedNow + 10_000L)
        val expired = EntitlementState(SubscriptionTier.PLUS, SubscriptionStatus.EXPIRED, expiresAtMs = fixedNow - 10_000L)
        val pending = EntitlementState(SubscriptionTier.PLUS, SubscriptionStatus.PENDING_BILLING)
        val error = EntitlementState(SubscriptionTier.PLUS, SubscriptionStatus.ERROR)

        PlusFeature.entries.forEach { feature ->
            assertFalse(free.hasFeature(feature, fixedNow))
            assertTrue(active.hasFeature(feature, fixedNow))
            assertTrue(trial.hasFeature(feature, fixedNow))
            assertTrue(canceledActive.hasFeature(feature, fixedNow))
            assertFalse(expired.hasFeature(feature, fixedNow))
            assertFalse(pending.hasFeature(feature, fixedNow))
            assertFalse(error.hasFeature(feature, fixedNow))
        }

        // Downgrade safety: existing advanced content ALWAYS remains viewable
        assertTrue(free.canViewExistingAdvancedContent())
        assertTrue(expired.canViewExistingAdvancedContent())
    }

    @Test
    fun expo2000StrictlyBlockedInReleaseAndRestoreReportsUnconfiguredBilling() = runTest {
        val releaseMgr = EntitlementManager(db.prefsDao(), ownerId, debugBuildOverride = false, clockMs = { fixedNow })
        assertEquals(DevCodeResult.NotAvailableInRelease, releaseMgr.redeemDebugTestCode("expo2000"))
        assertFalse(releaseMgr.getEntitlement().isPlusActiveAt(fixedNow))
        assertEquals(BillingActionResult.PlayBillingNotConfigured, releaseMgr.restorePurchases())

        val debugMgr = EntitlementManager(db.prefsDao(), ownerId, debugBuildOverride = true, clockMs = { fixedNow })
        assertEquals(DevCodeResult.Unlocked, debugMgr.redeemDebugTestCode("EXPO2000"))
        assertTrue(debugMgr.getEntitlement().isPlusActiveAt(fixedNow))
    }

    @Test
    fun usageLimitServiceEnforcesDailyAiReviewAndStorageQuotas() = runTest {
        val mgr = EntitlementManager(db.prefsDao(), ownerId, debugBuildOverride = true, clockMs = { fixedNow })
        val limits = UsageLimitService(db.usageCounterDao(), mgr, ownerId, clockMs = { fixedNow })

        // Free user blocked from full-document review & files > 5MB
        val freeReview = limits.checkFullDocumentReview(fixedNow)
        assertTrue(freeReview is QuotaCheckResult.Denied)
        assertEquals(PlusFeature.AI_FULL_DOCUMENT_REVIEW, (freeReview as QuotaCheckResult.Denied).feature)

        val bigFile = limits.checkAttachmentSize(fileSizeBytes = 10L * 1024L * 1024L, currentTotalBytes = 0L, nowMs = fixedNow)
        assertTrue(bigFile is QuotaCheckResult.Denied)
        assertEquals(PlusFeature.ADVANCED_STORAGE, (bigFile as QuotaCheckResult.Denied).feature)

        // Exhaust Free daily AI request count
        repeat(PlanLimitsConfig.FREE_AI_REQUESTS_PER_DAY) {
            limits.recordAiUsage(tokensUsed = 100, isFullReview = false, nowMs = fixedNow)
        }
        val exhausted = limits.checkAiRequest(estimatedTokens = 100, nowMs = fixedNow)
        assertTrue(exhausted is QuotaCheckResult.Denied)
        assertEquals(PlusFeature.AI_EXTENDED_USAGE, (exhausted as QuotaCheckResult.Denied).feature)

        // Upgrade to Plus -> higher quotas immediately allow requests, reviews, and 10MB file
        mgr.redeemDebugTestCode("expo2000")
        assertEquals(QuotaCheckResult.Allowed, limits.checkAiRequest(estimatedTokens = 100, nowMs = fixedNow))
        assertEquals(QuotaCheckResult.Allowed, limits.checkFullDocumentReview(fixedNow))
        assertEquals(
            QuotaCheckResult.Allowed,
            limits.checkAttachmentSize(fileSizeBytes = 10L * 1024L * 1024L, currentTotalBytes = 0L, nowMs = fixedNow),
        )
    }
}

package com.example.data.entitlement

import com.example.data.local.db.UsageCounterDao
import com.example.data.local.db.UsageCounterEntity
import java.util.Calendar
import java.util.Locale

sealed interface QuotaCheckResult {
    data object Allowed : QuotaCheckResult
    data class Denied(val feature: PlusFeature, val reason: String) : QuotaCheckResult
}

/**
 * Local business-logic enforcement of daily/weekly usage limits backed by Room `usage_counters`.
 * Keeps quota checks deterministic, inspectable, and testable.
 */
class UsageLimitService(
    private val usageDao: UsageCounterDao,
    private val entitlementManager: EntitlementManager,
    private val ownerId: String,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    fun dayPeriodKey(nowMs: Long = clockMs()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return String.format(
            Locale.US,
            "day_%04d_%02d_%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun weekPeriodKey(nowMs: Long = clockMs()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return String.format(
            Locale.US,
            "week_%04d_%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.WEEK_OF_YEAR),
        )
    }

    private fun counterId(periodKey: String) = "${ownerId}_${periodKey}"

    suspend fun getTodayUsage(nowMs: Long = clockMs()): UsageCounterEntity {
        val key = dayPeriodKey(nowMs)
        return usageDao.getById(counterId(key))
            ?: UsageCounterEntity(id = counterId(key), ownerId = ownerId, periodKey = key, updatedAtMs = nowMs)
    }

    suspend fun getWeekUsage(nowMs: Long = clockMs()): UsageCounterEntity {
        val key = weekPeriodKey(nowMs)
        return usageDao.getById(counterId(key))
            ?: UsageCounterEntity(id = counterId(key), ownerId = ownerId, periodKey = key, updatedAtMs = nowMs)
    }

    suspend fun checkAiRequest(estimatedTokens: Int = 400, nowMs: Long = clockMs()): QuotaCheckResult {
        val ent = entitlementManager.getEntitlement()
        val usage = getTodayUsage(nowMs)
        if (usage.aiRequestsCount >= ent.maxAiRequestsPerDay(nowMs)) {
            return QuotaCheckResult.Denied(
                feature = PlusFeature.AI_EXTENDED_USAGE,
                reason = "Daily AI request limit reached (${ent.maxAiRequestsPerDay(nowMs)}).",
            )
        }
        if (usage.aiTokensCount + estimatedTokens > ent.maxAiTokensPerDay(nowMs)) {
            return QuotaCheckResult.Denied(
                feature = PlusFeature.AI_EXTENDED_USAGE,
                reason = "Daily AI token allowance reached.",
            )
        }
        return QuotaCheckResult.Allowed
    }

    suspend fun checkFullDocumentReview(nowMs: Long = clockMs()): QuotaCheckResult {
        val ent = entitlementManager.getEntitlement()
        if (!ent.hasFeature(PlusFeature.AI_FULL_DOCUMENT_REVIEW, nowMs)) {
            return QuotaCheckResult.Denied(
                feature = PlusFeature.AI_FULL_DOCUMENT_REVIEW,
                reason = "Full-document AI review requires Tasheel Plus.",
            )
        }
        val usage = getWeekUsage(nowMs)
        if (usage.aiReviewsCount >= ent.maxAiReviewsPerWeek(nowMs)) {
            return QuotaCheckResult.Denied(
                feature = PlusFeature.AI_EXTENDED_USAGE,
                reason = "Weekly review limit reached (${ent.maxAiReviewsPerWeek(nowMs)}).",
            )
        }
        return QuotaCheckResult.Allowed
    }

    suspend fun checkAttachmentSize(
        fileSizeBytes: Long,
        currentTotalBytes: Long,
        nowMs: Long = clockMs(),
    ): QuotaCheckResult {
        val ent = entitlementManager.getEntitlement()
        val singleLimit = ent.maxSingleAttachmentBytes(nowMs)
        val totalLimit = ent.maxTotalStorageBytes(nowMs)
        if (fileSizeBytes > singleLimit) {
            return QuotaCheckResult.Denied(
                feature = PlusFeature.ADVANCED_STORAGE,
                reason = "File exceeds ${singleLimit / (1024 * 1024)} MB limit on current plan.",
            )
        }
        if (currentTotalBytes + fileSizeBytes > totalLimit) {
            return QuotaCheckResult.Denied(
                feature = PlusFeature.ADVANCED_STORAGE,
                reason = "Attachment storage limit (${totalLimit / (1024 * 1024)} MB) reached.",
            )
        }
        return QuotaCheckResult.Allowed
    }

    suspend fun recordAiUsage(tokensUsed: Int, isFullReview: Boolean = false, nowMs: Long = clockMs()) {
        val day = getTodayUsage(nowMs)
        usageDao.upsert(
            day.copy(
                aiRequestsCount = day.aiRequestsCount + 1,
                aiTokensCount = day.aiTokensCount + tokensUsed.coerceAtLeast(1),
                updatedAtMs = nowMs,
            ),
        )
        if (isFullReview) {
            val week = getWeekUsage(nowMs)
            usageDao.upsert(
                week.copy(
                    aiReviewsCount = week.aiReviewsCount + 1,
                    updatedAtMs = nowMs,
                ),
            )
        }
    }

    suspend fun recordAdvancedExport(nowMs: Long = clockMs()) {
        val week = getWeekUsage(nowMs)
        usageDao.upsert(
            week.copy(
                advancedExportsCount = week.advancedExportsCount + 1,
                updatedAtMs = nowMs,
            ),
        )
    }
}

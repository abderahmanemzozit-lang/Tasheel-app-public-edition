package com.example.data.entitlement

import com.example.BuildConfig
import com.example.data.local.db.EntitlementEntity
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.PrefsAndEntitlementDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class SubscriptionTier(val key: String) {
    FREE("free"),
    PLUS("plus");

    companion object {
        fun fromKey(raw: String?): SubscriptionTier =
            entries.firstOrNull { it.key == raw } ?: FREE
    }
}

enum class SubscriptionStatus(val key: String) {
    FREE("free"),
    ACTIVE("active"),
    TRIAL("trial"),
    EXPIRED("expired"),
    CANCELED_ACTIVE("canceled_active"), // canceled but still inside paid window
    PENDING_BILLING("pending_billing"),
    ERROR("error");

    companion object {
        fun fromKey(raw: String?, tier: SubscriptionTier): SubscriptionStatus =
            entries.firstOrNull { it.key == raw }
                ?: if (tier == SubscriptionTier.PLUS) ACTIVE else FREE
    }
}

/**
 * Stable feature IDs enforced in business logic (never only in UI buttons).
 */
enum class PlusFeature(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val summaryEn: String,
    val summaryAr: String,
) {
    ADVANCED_TABLES(
        id = "notes.advanced_tables",
        titleEn = "Advanced Tables",
        titleAr = "الجداول المتقدمة",
        summaryEn = "Resize columns, set cell alignment, copy/paste TSV tables, and exceed 4×6 tables.",
        summaryAr = "تغيير عرض الأعمدة ومحاذاة الخلايا ونسخ/لصق الجداول وتجاوز حد 4×6.",
    ),
    ADVANCED_CHARTS(
        id = "notes.advanced_charts",
        titleEn = "Charts & Visual Data",
        titleAr = "الرسوم البيانية",
        summaryEn = "Embed editable bar, line, donut, and pie charts linked to real Tasheel metrics.",
        summaryAr = "إدراج رسوم بيانية قابلة للتعديل ومرتبطة ببيانات تسهيل الحقيقية.",
    ),
    ADVANCED_TEMPLATES(
        id = "notes.advanced_templates",
        titleEn = "Pro Templates",
        titleAr = "القوالب الاحترافية",
        summaryEn = "Access project proposals, business reports, and structured planning templates.",
        summaryAr = "الوصول إلى قوالب مقترحات المشاريع وتقارير الأعمال والتخطيط المنظم.",
    ),
    ADVANCED_PDF_EXPORT(
        id = "notes.advanced_pdf_export",
        titleEn = "Advanced PDF Export",
        titleAr = "تصدير PDF المتقدم",
        summaryEn = "Customize paper size, orientation, margins, headers, footers, and page numbers.",
        summaryAr = "تخصيص حجم الصفحة والاتجاه والهوامش والترويسة والتذييل وأرقام الصفحات.",
    ),
    AI_FULL_DOCUMENT_REVIEW(
        id = "notes.ai_full_document_review",
        titleEn = "AI Full-Document Review",
        titleAr = "مراجعة المستند الكامل بالذكاء",
        summaryEn = "Run comprehensive clarity, grammar, tone, and structure reviews across whole notes.",
        summaryAr = "مراجعة شاملة للوضوح والقواعد والأسلوب والبنية في كامل المستند.",
    ),
    AI_ADVANCED_GENERATION(
        id = "notes.ai_advanced_generation",
        titleEn = "AI Document Organize",
        titleAr = "تنظيم المستندات بالذكاء",
        summaryEn = "Restructure notes into outlines, tables, and executive summaries inside the editor.",
        summaryAr = "إعادة تنظيم الملاحظات إلى عناوين وجداول وملخصات تنفيذية داخل المحرر.",
    ),
    AI_EXTENDED_USAGE(
        id = "notes.ai_extended_usage",
        titleEn = "Extended AI Quotas",
        titleAr = "حصة استخدام ذكاء موسّعة",
        summaryEn = "Higher daily AI requests, token allowance, and weekly full-document reviews.",
        summaryAr = "حد يومي أعلى لطلبات الذكاء والرموز ومراجعات المستندات الأسبوعية.",
    ),
    VERSION_HISTORY(
        id = "notes.version_history",
        titleEn = "Version History",
        titleAr = "سجل الإصدارات",
        summaryEn = "Save named snapshots, compare revisions, and restore earlier versions anytime.",
        summaryAr = "حفظ لقطات مسماة ومقارنة النسخ واستعادة الإصدارات السابقة في أي وقت.",
    ),
    DOCUMENT_INSIGHTS(
        id = "notes.document_insights",
        titleEn = "Document Insights",
        titleAr = "تحليلات المستند",
        summaryEn = "Inspect word count, reading time, structure balance, and checklist completion.",
        summaryAr = "عرض عدد الكلمات ووقت القراءة وتوازن البنية ونسبة إنجاز القوائم.",
    ),
    ADVANCED_STORAGE(
        id = "notes.advanced_storage",
        titleEn = "Extended Attachments",
        titleAr = "مرفقات بمساحة موسّعة",
        summaryEn = "Attach larger files and keep up to 500 MB of local document attachments.",
        summaryAr = "إرفاق ملفات أكبر والاحتفاظ حتى 500 ميجابايت من المرفقات المحلية.",
    );

    companion object {
        fun fromId(id: String): PlusFeature? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Centralized configurable usage limits for Free vs Plus plans.
 */
object PlanLimitsConfig {
    // Table limits
    const val FREE_MAX_TABLE_COLS = 4
    const val FREE_MAX_TABLE_ROWS = 6
    const val PLUS_MAX_TABLE_COLS = 16
    const val PLUS_MAX_TABLE_ROWS = 100

    // AI quotas (local policy counters applied before provider call)
    const val FREE_AI_REQUESTS_PER_DAY = 15
    const val PLUS_AI_REQUESTS_PER_DAY = 200
    const val FREE_AI_TOKENS_PER_DAY = 18_000
    const val PLUS_AI_TOKENS_PER_DAY = 250_000
    const val FREE_AI_REVIEWS_PER_WEEK = 0
    const val PLUS_AI_REVIEWS_PER_WEEK = 40

    // Export quotas
    const val FREE_ADVANCED_EXPORTS_PER_WEEK = 0
    const val PLUS_ADVANCED_EXPORTS_PER_WEEK = 200

    // Attachment storage limits (bytes)
    const val FREE_MAX_SINGLE_ATTACHMENT_BYTES = 5L * 1024L * 1024L       // 5 MB
    const val PLUS_MAX_SINGLE_ATTACHMENT_BYTES = 50L * 1024L * 1024L      // 50 MB
    const val FREE_MAX_TOTAL_STORAGE_BYTES = 25L * 1024L * 1024L          // 25 MB
    const val PLUS_MAX_TOTAL_STORAGE_BYTES = 500L * 1024L * 1024L         // 500 MB

    // Version history retention
    const val FREE_MAX_VERSION_SNAPSHOTS = 0
    const val PLUS_MAX_VERSION_SNAPSHOTS = 40
}

data class EntitlementState(
    val tier: SubscriptionTier = SubscriptionTier.FREE,
    val status: SubscriptionStatus = SubscriptionStatus.FREE,
    val source: String = "default",
    val autoRenew: Boolean = false,
    val expiresAtMs: Long? = null,
    val lastVerifiedAtMs: Long? = null,
) {
    fun isPlusActiveAt(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (tier != SubscriptionTier.PLUS) return false
        val statusGrantsAccess = status in setOf(
            SubscriptionStatus.ACTIVE,
            SubscriptionStatus.TRIAL,
            SubscriptionStatus.CANCELED_ACTIVE,
        )
        if (!statusGrantsAccess) return false
        return expiresAtMs == null || expiresAtMs > nowMs
    }

    val isPlusActive: Boolean
        get() = isPlusActiveAt()

    val isExpiredPlus: Boolean
        get() = tier == SubscriptionTier.PLUS && (
            status == SubscriptionStatus.EXPIRED ||
                (expiresAtMs != null && expiresAtMs <= System.currentTimeMillis())
            )

    val effectiveStatus: SubscriptionStatus
        get() = when {
            status == SubscriptionStatus.PENDING_BILLING -> SubscriptionStatus.PENDING_BILLING
            status == SubscriptionStatus.ERROR -> SubscriptionStatus.ERROR
            isPlusActive -> status
            isExpiredPlus -> SubscriptionStatus.EXPIRED
            else -> SubscriptionStatus.FREE
        }

    fun hasFeature(feature: PlusFeature, nowMs: Long = System.currentTimeMillis()): Boolean =
        isPlusActiveAt(nowMs)

    fun canAddBlockType(type: NoteBlockType, nowMs: Long = System.currentTimeMillis()): Boolean =
        !type.requiresPlus || isPlusActiveAt(nowMs)

    fun maxTableCols(nowMs: Long = System.currentTimeMillis()): Int =
        if (hasFeature(PlusFeature.ADVANCED_TABLES, nowMs)) PlanLimitsConfig.PLUS_MAX_TABLE_COLS else PlanLimitsConfig.FREE_MAX_TABLE_COLS

    fun maxTableRows(nowMs: Long = System.currentTimeMillis()): Int =
        if (hasFeature(PlusFeature.ADVANCED_TABLES, nowMs)) PlanLimitsConfig.PLUS_MAX_TABLE_ROWS else PlanLimitsConfig.FREE_MAX_TABLE_ROWS

    fun maxAiRequestsPerDay(nowMs: Long = System.currentTimeMillis()): Int =
        if (hasFeature(PlusFeature.AI_EXTENDED_USAGE, nowMs)) PlanLimitsConfig.PLUS_AI_REQUESTS_PER_DAY else PlanLimitsConfig.FREE_AI_REQUESTS_PER_DAY

    fun maxAiTokensPerDay(nowMs: Long = System.currentTimeMillis()): Int =
        if (hasFeature(PlusFeature.AI_EXTENDED_USAGE, nowMs)) PlanLimitsConfig.PLUS_AI_TOKENS_PER_DAY else PlanLimitsConfig.FREE_AI_TOKENS_PER_DAY

    fun maxAiReviewsPerWeek(nowMs: Long = System.currentTimeMillis()): Int =
        if (hasFeature(PlusFeature.AI_FULL_DOCUMENT_REVIEW, nowMs)) PlanLimitsConfig.PLUS_AI_REVIEWS_PER_WEEK else PlanLimitsConfig.FREE_AI_REVIEWS_PER_WEEK

    fun maxSingleAttachmentBytes(nowMs: Long = System.currentTimeMillis()): Long =
        if (hasFeature(PlusFeature.ADVANCED_STORAGE, nowMs)) PlanLimitsConfig.PLUS_MAX_SINGLE_ATTACHMENT_BYTES else PlanLimitsConfig.FREE_MAX_SINGLE_ATTACHMENT_BYTES

    fun maxTotalStorageBytes(nowMs: Long = System.currentTimeMillis()): Long =
        if (hasFeature(PlusFeature.ADVANCED_STORAGE, nowMs)) PlanLimitsConfig.PLUS_MAX_TOTAL_STORAGE_BYTES else PlanLimitsConfig.FREE_MAX_TOTAL_STORAGE_BYTES

    /**
     * Downgrade safety guarantee: existing Plus document content ALWAYS stays readable
     * and never gets deleted, hidden, or locked when a subscription expires.
     */
    fun canViewExistingAdvancedContent(): Boolean = true
}

sealed interface DevCodeResult {
    data object Unlocked : DevCodeResult
    data object NotAvailableInRelease : DevCodeResult
    data object InvalidCode : DevCodeResult
}

sealed interface BillingActionResult {
    data object PlayBillingNotConfigured : BillingActionResult
    data class Restored(val status: SubscriptionStatus) : BillingActionResult
    data class Failed(val reason: String) : BillingActionResult
}

/**
 * Centralized entitlement manager.
 * - Real Google Play Billing SDK is NOT configured in this project/Play Console, so no fake
 *   purchases are simulated. Restore/Subscribe honestly report PlayBillingNotConfigured.
 * - The "expo2000" test code is STRICTLY gated behind BuildConfig.DEBUG so release builds
 *   never ship a bypass.
 */
class EntitlementManager(
    private val dao: PrefsAndEntitlementDao,
    private val ownerId: String,
    private val debugBuildOverride: Boolean = BuildConfig.DEBUG,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    fun observeEntitlement(): Flow<EntitlementState> = dao.observeEntitlement(ownerId).map { it.toState() }

    suspend fun getEntitlement(): EntitlementState = dao.getEntitlement(ownerId).toState()

    suspend fun requireFeature(feature: PlusFeature): Boolean =
        getEntitlement().hasFeature(feature, clockMs())

    suspend fun redeemDebugTestCode(rawCode: String): DevCodeResult {
        if (!debugBuildOverride) return DevCodeResult.NotAvailableInRelease
        val normalized = rawCode.trim()
        if (!normalized.equals("expo2000", ignoreCase = true)) {
            return DevCodeResult.InvalidCode
        }
        val now = clockMs()
        val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L
        dao.upsertEntitlement(
            EntitlementEntity(
                ownerId = ownerId,
                tier = SubscriptionTier.PLUS.key,
                status = SubscriptionStatus.ACTIVE.key,
                source = "debug_code",
                autoRenew = false,
                expiresAtMs = now + thirtyDaysMs,
                lastVerifiedAtMs = now,
                updatedAtMs = now,
            ),
        )
        return DevCodeResult.Unlocked
    }

    suspend fun resetToFree() {
        val now = clockMs()
        dao.upsertEntitlement(
            EntitlementEntity(
                ownerId = ownerId,
                tier = SubscriptionTier.FREE.key,
                status = SubscriptionStatus.FREE.key,
                source = "default",
                autoRenew = false,
                expiresAtMs = null,
                lastVerifiedAtMs = now,
                updatedAtMs = now,
            ),
        )
    }

    /**
     * Honest hook for Google Play Billing verification/restore.
     * Since billing-ktx and Play Console product IDs are not provisioned in this build,
     * this does NOT fake an active subscription.
     */
    suspend fun restorePurchases(): BillingActionResult = BillingActionResult.PlayBillingNotConfigured

    private fun EntitlementEntity?.toState(): EntitlementState {
        if (this == null) return EntitlementState()
        val parsedTier = SubscriptionTier.fromKey(tier)
        val parsedStatus = SubscriptionStatus.fromKey(status, parsedTier)
        return EntitlementState(
            tier = parsedTier,
            status = parsedStatus,
            source = source,
            autoRenew = autoRenew,
            expiresAtMs = expiresAtMs,
            lastVerifiedAtMs = lastVerifiedAtMs,
        )
    }
}

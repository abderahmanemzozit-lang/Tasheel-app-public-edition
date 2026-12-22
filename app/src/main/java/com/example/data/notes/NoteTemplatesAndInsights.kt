package com.example.data.notes

import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.NoteChartData
import com.example.data.local.db.NoteSerialization
import com.example.data.local.db.NoteTableData
import com.example.data.local.db.NoteTemplateEntity

/**
 * Real document metrics calculated solely from the user's actual blocks and text.
 */
data class DocumentInsights(
    val wordCount: Int,
    val charCount: Int,
    val blockCount: Int,
    val readingTimeMinutes: Int,
    val headingCount: Int,
    val checklistTotal: Int,
    val checklistDone: Int,
    val tableCount: Int,
    val imageCount: Int,
    val codeBlockCount: Int,
    val chartCount: Int,
    val attachmentCount: Int,
    val linkCount: Int,
    val structureScore: Int, // 0..100 heuristic based on headings, body length, lists/tables
)

object DocumentInsightsCalculator {
    fun compute(title: String, blocks: List<NoteBlockDraft>): DocumentInsights {
        val textParts = mutableListOf<String>()
        if (title.isNotBlank()) textParts += title
        var headings = 0
        var checkTotal = 0
        var checkDone = 0
        var tables = 0
        var images = 0
        var codes = 0
        var charts = 0
        var attachments = 0
        var links = 0

        blocks.forEach { b ->
            when (b.type) {
                NoteBlockType.HEADING -> {
                    headings++
                    if (b.content.isNotBlank()) textParts += b.content
                }
                NoteBlockType.CHECKLIST -> {
                    checkTotal++
                    if (b.isChecked()) checkDone++
                    if (b.content.isNotBlank()) textParts += b.content
                }
                NoteBlockType.TABLE -> {
                    tables++
                    val t = b.toTableData()
                    textParts += t.headers
                    t.rows.forEach { textParts.addAll(it) }
                }
                NoteBlockType.IMAGE -> {
                    images++
                    if (b.getAltText().isNotBlank()) textParts += b.getAltText()
                }
                NoteBlockType.CODE -> {
                    codes++
                    if (b.content.isNotBlank()) textParts += b.content
                }
                NoteBlockType.CHART -> {
                    charts++
                    textParts += b.toChartData().title
                }
                NoteBlockType.FILE -> attachments++
                NoteBlockType.LINK -> {
                    links++
                    if (b.content.isNotBlank()) textParts += b.content
                }
                NoteBlockType.DIVIDER -> Unit
                else -> if (b.content.isNotBlank()) textParts += b.content
            }
        }

        val joined = textParts.joinToString(" ").trim()
        val words = if (joined.isBlank()) 0 else joined.split(Regex("""\s+""")).count { it.isNotBlank() }
        val chars = joined.length
        val readMins = if (words == 0) 0 else ((words + 199) / 200).coerceAtLeast(1)

        var score = 0
        if (title.isNotBlank() && !title.equals("Untitled", ignoreCase = true)) score += 20
        if (words >= 30) score += 25 else if (words > 0) score += 10
        if (headings > 0) score += 20
        if (blocks.size >= 3) score += 15
        if (checkTotal > 0 || tables > 0 || charts > 0 || codes > 0) score += 20

        return DocumentInsights(
            wordCount = words,
            charCount = chars,
            blockCount = blocks.size,
            readingTimeMinutes = readMins,
            headingCount = headings,
            checklistTotal = checkTotal,
            checklistDone = checkDone,
            tableCount = tables,
            imageCount = images,
            codeBlockCount = codes,
            chartCount = charts,
            attachmentCount = attachments,
            linkCount = links,
            structureScore = score.coerceIn(0, 100),
        )
    }
}

object BuiltInNoteTemplates {
    fun all(isArabic: Boolean): List<NoteTemplateEntity> {
        val now = 0L
        return listOf(
            // Free basic templates
            NoteTemplateEntity(
                id = "tpl_meeting_notes",
                ownerId = "builtin",
                title = if (isArabic) "محضر اجتماع" else "Meeting Notes",
                description = if (isArabic) "جدول أعمال، قرارات، ومهام للمتابعة" else "Agenda, key decisions, and action items",
                category = "meeting",
                docType = "meeting",
                blocksJson = NoteSerialization.encodeBlocksJson(
                    listOf(
                        NoteBlockDraft("tpl_m_1", NoteBlockType.HEADING, if (isArabic) "تفاصيل الاجتماع" else "Meeting Details"),
                        NoteBlockDraft("tpl_m_2", NoteBlockType.TEXT, if (isArabic) "التاريخ: \nالمشاركون: " else "Date: \nAttendees: "),
                        NoteBlockDraft("tpl_m_3", NoteBlockType.HEADING, if (isArabic) "جدول الأعمال" else "Agenda"),
                        NoteBlockDraft("tpl_m_4", NoteBlockType.BULLET, if (isArabic) "مراجعة التقدم" else "Review progress"),
                        NoteBlockDraft("tpl_m_5", NoteBlockType.BULLET, if (isArabic) "الموضوع الرئيسي" else "Main topic"),
                        NoteBlockDraft("tpl_m_6", NoteBlockType.HEADING, if (isArabic) "خطوات المتابعة" else "Action Items"),
                        NoteBlockDraft("tpl_m_7", NoteBlockType.CHECKLIST, if (isArabic) "إرسال الملخص للفريق" else "Share summary with team"),
                    ),
                ),
                isPlus = false,
                isBuiltIn = true,
                createdAtMs = now,
                updatedAtMs = now,
            ),
            NoteTemplateEntity(
                id = "tpl_study_notes",
                ownerId = "builtin",
                title = if (isArabic) "ملاحظات دراسة" else "Study Notes",
                description = if (isArabic) "المفاهيم الرئيسية، ملخص، وأسئلة مراجعة" else "Core concepts, summary, and review prompts",
                category = "study",
                docType = "study",
                blocksJson = NoteSerialization.encodeBlocksJson(
                    listOf(
                        NoteBlockDraft("tpl_s_1", NoteBlockType.HEADING, if (isArabic) "الفكرة الأساسية" else "Key Concepts"),
                        NoteBlockDraft("tpl_s_2", NoteBlockType.TEXT, ""),
                        NoteBlockDraft("tpl_s_3", NoteBlockType.HEADING, if (isArabic) "ملخص سريع" else "Summary"),
                        NoteBlockDraft("tpl_s_4", NoteBlockType.QUOTE, ""),
                        NoteBlockDraft("tpl_s_5", NoteBlockType.HEADING, if (isArabic) "أسئلة للمراجعة" else "Review Questions"),
                        NoteBlockDraft("tpl_s_6", NoteBlockType.CHECKLIST, if (isArabic) "اشرح الفكرة بكلماتك" else "Explain the concept in your own words"),
                    ),
                ),
                isPlus = false,
                isBuiltIn = true,
                createdAtMs = now,
                updatedAtMs = now,
            ),
            NoteTemplateEntity(
                id = "tpl_weekly_planner",
                ownerId = "builtin",
                title = if (isArabic) "مخطط أسبوعي" else "Weekly Planner",
                description = if (isArabic) "أولويات الأسبوع ومراجعة يومية" else "Top priorities and simple weekly review",
                category = "planning",
                docType = "checklist",
                blocksJson = NoteSerialization.encodeBlocksJson(
                    listOf(
                        NoteBlockDraft("tpl_w_1", NoteBlockType.HEADING, if (isArabic) "أولويات الأسبوع" else "Top 3 Priorities"),
                        NoteBlockDraft("tpl_w_2", NoteBlockType.CHECKLIST, ""),
                        NoteBlockDraft("tpl_w_3", NoteBlockType.CHECKLIST, ""),
                        NoteBlockDraft("tpl_w_4", NoteBlockType.CHECKLIST, ""),
                        NoteBlockDraft("tpl_w_5", NoteBlockType.DIVIDER),
                        NoteBlockDraft("tpl_w_6", NoteBlockType.HEADING, if (isArabic) "ملاحظات المراجعة" else "Weekly Reflection"),
                        NoteBlockDraft("tpl_w_7", NoteBlockType.TEXT, ""),
                    ),
                ),
                isPlus = false,
                isBuiltIn = true,
                createdAtMs = now,
                updatedAtMs = now,
            ),
            // Plus professional templates
            NoteTemplateEntity(
                id = "tpl_project_proposal",
                ownerId = "builtin",
                title = if (isArabic) "مقترح مشروع" else "Project Proposal",
                description = if (isArabic) "الأهداف والنطاق والجدول الزمني والمخاطر" else "Goals, scope, milestone table, and risks",
                category = "business",
                docType = "report",
                blocksJson = NoteSerialization.encodeBlocksJson(
                    listOf(
                        NoteBlockDraft("tpl_p_1", NoteBlockType.HEADING, if (isArabic) "الملخص التنفيذي" else "Executive Summary"),
                        NoteBlockDraft("tpl_p_2", NoteBlockType.TEXT, ""),
                        NoteBlockDraft("tpl_p_3", NoteBlockType.HEADING, if (isArabic) "الجدول الزمني" else "Timeline & Milestones"),
                        NoteBlockDraft(
                            "tpl_p_4",
                            NoteBlockType.TABLE,
                            payloadJson = NoteTableData(
                                headers = if (isArabic) listOf("المرحلة", "المخرج", "الموعد") else listOf("Phase", "Deliverable", "Target Date"),
                                rows = listOf(listOf("", "", ""), listOf("", "", ""), listOf("", "", "")),
                            ).toJsonString(),
                        ),
                        NoteBlockDraft("tpl_p_5", NoteBlockType.HEADING, if (isArabic) "المخاطر والتخفيف" else "Risks & Mitigation"),
                        NoteBlockDraft("tpl_p_6", NoteBlockType.BULLET, ""),
                    ),
                ),
                isPlus = true,
                isBuiltIn = true,
                createdAtMs = now,
                updatedAtMs = now,
            ),
            NoteTemplateEntity(
                id = "tpl_business_report",
                ownerId = "builtin",
                title = if (isArabic) "تقرير أعمال" else "Business Report",
                description = if (isArabic) "مؤشرات الأداء، رسم بياني، وتوصيات" else "KPIs table, embedded chart, and recommendations",
                category = "report",
                docType = "report",
                blocksJson = NoteSerialization.encodeBlocksJson(
                    listOf(
                        NoteBlockDraft("tpl_b_1", NoteBlockType.HEADING, if (isArabic) "نظرة عامة" else "Overview"),
                        NoteBlockDraft("tpl_b_2", NoteBlockType.TEXT, ""),
                        NoteBlockDraft(
                            "tpl_b_3",
                            NoteBlockType.CHART,
                            payloadJson = NoteChartData(
                                title = if (isArabic) "ملخص الأداء" else "Performance Snapshot",
                                dataSource = "tasks_weekly",
                            ).toJsonString(),
                        ),
                        NoteBlockDraft("tpl_b_4", NoteBlockType.HEADING, if (isArabic) "التوصيات" else "Recommendations"),
                        NoteBlockDraft("tpl_b_5", NoteBlockType.NUMBERED, ""),
                    ),
                ),
                isPlus = true,
                isBuiltIn = true,
                createdAtMs = now,
                updatedAtMs = now,
            ),
            NoteTemplateEntity(
                id = "tpl_personal_planning",
                ownerId = "builtin",
                title = if (isArabic) "تخطيط شخصي ربع سنوي" else "Quarterly Personal Plan",
                description = if (isArabic) "مراجعة الأهداف والمهارات والعادات" else "Structured goals, habits, and milestone tracking",
                category = "planning",
                docType = "report",
                blocksJson = NoteSerialization.encodeBlocksJson(
                    listOf(
                        NoteBlockDraft("tpl_q_1", NoteBlockType.HEADING, if (isArabic) "رؤية الربع القادم" else "Quarter Focus"),
                        NoteBlockDraft("tpl_q_2", NoteBlockType.QUOTE, ""),
                        NoteBlockDraft(
                            "tpl_q_3",
                            NoteBlockType.TABLE,
                            payloadJson = NoteTableData(
                                headers = if (isArabic) listOf("المجال", "الهدف", "مقياس النجاح") else listOf("Area", "Objective", "Success Metric"),
                                rows = listOf(listOf("", "", ""), listOf("", "", "")),
                            ).toJsonString(),
                        ),
                        NoteBlockDraft("tpl_q_4", NoteBlockType.HEADING, if (isArabic) "الخطوات الأولى" else "First Steps"),
                        NoteBlockDraft("tpl_q_5", NoteBlockType.CHECKLIST, ""),
                    ),
                ),
                isPlus = true,
                isBuiltIn = true,
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
    }
}

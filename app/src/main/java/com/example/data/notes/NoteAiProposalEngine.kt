package com.example.data.notes

import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.NoteSerialization
import com.example.data.local.db.NoteTableData
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class NoteAiMode(val key: String, val labelEn: String, val labelAr: String) {
    ASK("ask", "Ask", "اسأل"),
    EDIT("edit", "Edit", "تعديل"),
    CREATE("create", "Create", "إنشاء"),
    REVIEW("review", "Review", "مراجعة"),
    ORGANIZE("organize", "Organize", "تنظيم");
}

enum class SelectionAiAction(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val instruction: String,
) {
    REWRITE("rewrite", "Rewrite", "إعادة صياغة", "Rewrite clearly and concisely while keeping meaning and language."),
    GRAMMAR("grammar", "Fix grammar", "تصحيح لغوي", "Correct spelling, grammar, and punctuation only."),
    EXPAND("expand", "Expand", "توسيع", "Expand with useful detail and examples in the same language."),
    SHORTEN("shorten", "Shorten", "اختصار", "Shorten to the essential message in the same language."),
    TRANSLATE("translate", "Translate", "ترجمة", "Translate Arabic to English or English to Arabic accurately."),
    EXPLAIN("explain", "Explain", "شرح", "Explain clearly in simple language."),
    SUMMARIZE("summarize", "Summarize", "تلخيص", "Summarize the core points concisely."),
    TO_BULLETS("to_bullets", "To bullets", "نقاط", "Convert into concise bullet points."),
    TO_TABLE("to_table", "To table", "جدول", "Convert into a structured JSON table block."),
}

enum class ProposalDecision {
    PENDING,
    ACCEPTED,
    REJECTED,
}

data class NoteAiChangeItem(
    val id: String = "chg_${UUID.randomUUID().toString().take(8)}",
    val targetBlockId: String?, // null = insert new block
    val operation: String, // replace_text | replace_block | insert_block | delete_block
    val originalText: String,
    val suggestedText: String,
    val suggestedBlockType: NoteBlockType = NoteBlockType.TEXT,
    val suggestedPayloadJson: String = "{}",
    val reason: String = "",
    val decision: ProposalDecision = ProposalDecision.PENDING,
)

/**
 * Structured AI editing proposal bound to the exact document contentHash at request time.
 * If the user keeps editing while the AI responds, [isStale] catches the conflict before apply.
 */
data class NoteAiProposal(
    val id: String = "prop_${UUID.randomUUID().toString().take(8)}",
    val mode: NoteAiMode,
    val baseContentHash: String,
    val summary: String,
    val items: List<NoteAiChangeItem>,
    val createdAtMs: Long = System.currentTimeMillis(),
) {
    fun isStale(currentContentHash: String): Boolean =
        baseContentHash.isNotBlank() && baseContentHash != currentContentHash

    fun withItemDecision(itemId: String, decision: ProposalDecision): NoteAiProposal =
        copy(items = items.map { if (it.id == itemId) it.copy(decision = decision) else it })

    fun acceptAll(): NoteAiProposal =
        copy(items = items.map { it.copy(decision = ProposalDecision.ACCEPTED) })

    fun rejectAll(): NoteAiProposal =
        copy(items = items.map { it.copy(decision = ProposalDecision.REJECTED) })

    val acceptedCount: Int get() = items.count { it.decision == ProposalDecision.ACCEPTED }
    val pendingCount: Int get() = items.count { it.decision == ProposalDecision.PENDING }
}

sealed interface ApplyProposalResult {
    data class Applied(val updatedBlocks: List<NoteBlockDraft>, val appliedCount: Int) : ApplyProposalResult
    data class StaleConflict(val message: String) : ApplyProposalResult
    data object NothingAccepted : ApplyProposalResult
}

object NoteAiProposalEngine {
    fun buildDocumentContext(title: String, blocks: List<NoteBlockDraft>, maxChars: Int = 6000): String {
        return buildString {
            appendLine("Document Title: ${title.ifBlank { "Untitled" }}")
            appendLine("Blocks:")
            blocks.forEachIndexed { idx, b ->
                append("[${idx + 1}] id=${b.id} type=${b.type.key}: ")
                when (b.type) {
                    NoteBlockType.TABLE -> appendLine(b.toTableData().toTsv().replace("\n", " | "))
                    NoteBlockType.CHART -> appendLine("Chart '${b.toChartData().title}'")
                    NoteBlockType.DIVIDER -> appendLine("---")
                    else -> appendLine(b.content.take(600))
                }
            }
        }.take(maxChars)
    }

    fun buildSystemPrompt(mode: NoteAiMode, docContext: String, isArabicUi: Boolean): String {
        val langHint = if (isArabicUi) "Match the user's message language (Arabic or English)." else "Match the user's message language."
        val modeRules = when (mode) {
            NoteAiMode.ASK -> "Answer questions accurately using the document. Do NOT output edit JSON."
            NoteAiMode.REVIEW -> "Review the full document for clarity, grammar, tone, and structure. Propose specific improvements inside a <tasheel_proposal> JSON block."
            NoteAiMode.ORGANIZE -> "Reorganize the document into clear headings, bullet lists, checklists, or tables. Output changes inside a <tasheel_proposal> JSON block."
            NoteAiMode.CREATE -> "Draft new content blocks to insert into the document. Output inside a <tasheel_proposal> JSON block."
            NoteAiMode.EDIT -> "Edit only the requested block or selection. Output changes inside a <tasheel_proposal> JSON block."
        }
        return """
You are the embedded document assistant inside Tasheel Notes.
$langHint
$modeRules
When proposing edits, wrap valid JSON strictly inside <tasheel_proposal>{...}</tasheel_proposal> with schema:
{"summary":"short summary","changes":[{"targetBlockId":"id or null for insert","operation":"replace_text|replace_block|insert_block|delete_block","suggestedBlockType":"text|heading|bullet|numbered|checklist|quote|code|table","suggestedText":"text or TSV table","reason":"why"}]}
Only reference block IDs that exist in the document context.

--- DOCUMENT CONTEXT ---
$docContext
""".trim()
    }

    private val PROPOSAL_REGEX = Regex("""<tasheel_proposal>\s*(\{.*?\})\s*</tasheel_proposal>""", RegexOption.DOT_MATCHES_ALL)

    fun extractProposal(
        rawResponse: String,
        mode: NoteAiMode,
        baseContentHash: String,
        currentBlocks: List<NoteBlockDraft>,
        fallbackTargetBlockId: String? = null,
        selectionRange: IntRange? = null,
    ): Pair<String, NoteAiProposal?> {
        val blockMap = currentBlocks.associateBy { it.id }
        val match = PROPOSAL_REGEX.find(rawResponse)
        val cleanText = PROPOSAL_REGEX.replace(rawResponse, "").trim()

        if (match != null) {
            val parsed = parseProposalJson(match.groupValues[1], mode, baseContentHash, blockMap)
            if (parsed != null && parsed.items.isNotEmpty()) {
                return cleanText.ifBlank { parsed.summary } to parsed
            }
        }

        // For Ask mode, never auto-synthesize a mutating proposal
        if (mode == NoteAiMode.ASK || cleanText.isBlank()) {
            return cleanText to null
        }

        // Graceful fallback for plain-text Edit/Create/Review responses targeting a selected block
        if (fallbackTargetBlockId != null && blockMap.containsKey(fallbackTargetBlockId)) {
            val target = blockMap.getValue(fallbackTargetBlockId)
            val orig = if (selectionRange != null && selectionRange.first >= 0 && selectionRange.last < target.content.length) {
                target.content.substring(selectionRange)
            } else {
                target.content
            }
            val suggested = if (selectionRange != null && selectionRange.first >= 0 && selectionRange.last < target.content.length) {
                target.content.replaceRange(selectionRange, cleanText)
            } else {
                cleanText
            }
            return cleanText to NoteAiProposal(
                mode = mode,
                baseContentHash = baseContentHash,
                summary = "Suggested ${mode.labelEn.lowercase()} change",
                items = listOf(
                    NoteAiChangeItem(
                        targetBlockId = target.id,
                        operation = "replace_text",
                        originalText = orig,
                        suggestedText = if (selectionRange != null) cleanText else suggested,
                        suggestedBlockType = target.type,
                        reason = "Review before applying",
                    ),
                ),
            )
        }

        // Create mode without explicit JSON inserts a new text block proposal
        if (mode == NoteAiMode.CREATE) {
            return cleanText to NoteAiProposal(
                mode = mode,
                baseContentHash = baseContentHash,
                summary = "Insert generated section",
                items = listOf(
                    NoteAiChangeItem(
                        targetBlockId = null,
                        operation = "insert_block",
                        originalText = "",
                        suggestedText = cleanText,
                        suggestedBlockType = NoteBlockType.TEXT,
                        reason = "New generated content",
                    ),
                ),
            )
        }

        return cleanText to null
    }

    private fun parseProposalJson(
        rawJson: String,
        mode: NoteAiMode,
        baseContentHash: String,
        blockMap: Map<String, NoteBlockDraft>,
    ): NoteAiProposal? = runCatching {
        val obj = JSONObject(rawJson)
        val summary = obj.optString("summary", "Suggested edits")
        val arr = obj.optJSONArray("changes") ?: JSONArray()
        val items = buildList {
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                val op = c.optString("operation", "replace_text")
                val targetId = c.optString("targetBlockId").takeIf { it.isNotBlank() && it != "null" }
                val existing = targetId?.let { blockMap[it] }
                val blockType = NoteBlockType.fromKey(c.optString("suggestedBlockType", existing?.type?.key ?: "text"))
                val suggestedText = c.optString("suggestedText", "")
                val payloadJson = if (blockType == NoteBlockType.TABLE) {
                    val tsvTable = NoteTableData.fromTsv(suggestedText.replace(" | ", "\n")) ?: NoteTableData()
                    tsvTable.toJsonString()
                } else {
                    "{}"
                }
                add(
                    NoteAiChangeItem(
                        targetBlockId = existing?.id,
                        operation = if (existing == null && op != "insert_block") "insert_block" else op,
                        originalText = when {
                            existing == null -> ""
                            existing.type == NoteBlockType.TABLE -> existing.toTableData().toTsv()
                            else -> existing.content
                        },
                        suggestedText = suggestedText,
                        suggestedBlockType = blockType,
                        suggestedPayloadJson = payloadJson,
                        reason = c.optString("reason", ""),
                    ),
                )
            }
        }
        NoteAiProposal(
            mode = mode,
            baseContentHash = baseContentHash,
            summary = summary,
            items = items,
        )
    }.getOrNull()

    fun applyProposal(
        proposal: NoteAiProposal,
        currentBlocks: List<NoteBlockDraft>,
        currentContentHash: String,
        ignoreStaleCheck: Boolean = false,
        selectionOverride: Pair<String, IntRange>? = null,
    ): ApplyProposalResult {
        if (!ignoreStaleCheck && proposal.isStale(currentContentHash)) {
            return ApplyProposalResult.StaleConflict(
                "Document changed since this suggestion was generated. Refresh or confirm overwrite.",
            )
        }
        val accepted = proposal.items.filter { it.decision == ProposalDecision.ACCEPTED }
        if (accepted.isEmpty()) return ApplyProposalResult.NothingAccepted

        val updated = currentBlocks.toMutableList()
        var appliedCount = 0

        accepted.forEach { change ->
            when (change.operation) {
                "delete_block" -> {
                    val idx = updated.indexOfFirst { it.id == change.targetBlockId }
                    if (idx >= 0) {
                        updated.removeAt(idx)
                        appliedCount++
                    }
                }
                "insert_block" -> {
                    val newBlock = if (change.suggestedBlockType == NoteBlockType.TABLE) {
                        NoteBlockDraft(
                            type = NoteBlockType.TABLE,
                            content = "",
                            payloadJson = change.suggestedPayloadJson.takeIf { it != "{}" } ?: NoteTableData().toJsonString(),
                        )
                    } else {
                        NoteBlockDraft(
                            type = change.suggestedBlockType,
                            content = change.suggestedText,
                            payloadJson = change.suggestedPayloadJson,
                        )
                    }
                    updated.add(newBlock)
                    appliedCount++
                }
                "replace_block" -> {
                    val idx = updated.indexOfFirst { it.id == change.targetBlockId }
                    if (idx >= 0) {
                        val old = updated[idx]
                        updated[idx] = if (change.suggestedBlockType == NoteBlockType.TABLE) {
                            old.copy(
                                type = NoteBlockType.TABLE,
                                content = "",
                                payloadJson = change.suggestedPayloadJson.takeIf { it != "{}" } ?: NoteTableData().toJsonString(),
                            )
                        } else {
                            old.copy(
                                type = change.suggestedBlockType,
                                content = change.suggestedText,
                                payloadJson = change.suggestedPayloadJson.takeIf { it != "{}" } ?: old.payloadJson,
                            )
                        }
                        appliedCount++
                    }
                }
                else -> { // replace_text
                    val idx = updated.indexOfFirst { it.id == change.targetBlockId }
                    if (idx >= 0) {
                        val old = updated[idx]
                        val nextText = if (
                            selectionOverride != null &&
                            selectionOverride.first == old.id &&
                            selectionOverride.second.first >= 0 &&
                            selectionOverride.second.last < old.content.length &&
                            old.content.substring(selectionOverride.second) == change.originalText
                        ) {
                            old.content.replaceRange(selectionOverride.second, change.suggestedText)
                        } else {
                            change.suggestedText
                        }
                        updated[idx] = old.withTextPreservingSpans(nextText)
                        appliedCount++
                    }
                }
            }
        }

        if (updated.isEmpty()) {
            updated.add(NoteBlockDraft(type = NoteBlockType.TEXT, content = ""))
        }
        return ApplyProposalResult.Applied(updated, appliedCount)
    }
}

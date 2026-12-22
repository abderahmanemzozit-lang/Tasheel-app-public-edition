package com.example

import com.example.data.local.db.EditorHistoryStack
import com.example.data.local.db.EditorSnapshot
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.NoteSerialization
import com.example.data.notes.ApplyProposalResult
import com.example.data.notes.NoteAiMode
import com.example.data.notes.NoteAiProposalEngine
import com.example.data.notes.ProposalDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NoteAiProposalTest {

    @Test
    fun askModeNeverProducesMutatingProposal() {
        val blocks = listOf(NoteBlockDraft(id = "b1", type = NoteBlockType.TEXT, content = "Budget is 500 MAD"))
        val hash = NoteSerialization.computeContentHash("Budget", "general", false, blocks)
        val (reply, proposal) = NoteAiProposalEngine.extractProposal(
            rawResponse = "Your budget is 500 MAD.",
            mode = NoteAiMode.ASK,
            baseContentHash = hash,
            currentBlocks = blocks,
            fallbackTargetBlockId = "b1",
        )
        assertEquals("Your budget is 500 MAD.", reply)
        assertNull(proposal)
    }

    @Test
    fun structuredProposalSupportsSelectiveApplyUndoAndStaleConflictDetection() {
        val blocks = listOf(
            NoteBlockDraft(id = "b1", type = NoteBlockType.TEXT, content = "Old intro text"),
            NoteBlockDraft(id = "b2", type = NoteBlockType.TEXT, content = "Keep this unchanged"),
        )
        val baseHash = NoteSerialization.computeContentHash("Doc", "general", false, blocks)
        val raw = """
            Here are two suggestions.
            <tasheel_proposal>
            {
              "summary": "Polish intro and add checklist",
              "changes": [
                {"targetBlockId": "b1", "operation": "replace_text", "suggestedBlockType": "text", "suggestedText": "Refined intro text", "reason": "Clarity"},
                {"targetBlockId": "b2", "operation": "replace_text", "suggestedBlockType": "text", "suggestedText": "Should stay rejected", "reason": "Optional"}
              ]
            }
            </tasheel_proposal>
        """.trimIndent()

        val (cleanReply, parsed) = NoteAiProposalEngine.extractProposal(
            rawResponse = raw,
            mode = NoteAiMode.REVIEW,
            baseContentHash = baseHash,
            currentBlocks = blocks,
        )
        assertEquals("Here are two suggestions.", cleanReply)
        assertTrue(parsed != null && parsed.items.size == 2)

        // Accept only first change, reject second
        val selective = parsed!!
            .withItemDecision(parsed.items[0].id, ProposalDecision.ACCEPTED)
            .withItemDecision(parsed.items[1].id, ProposalDecision.REJECTED)

        // Simulate user editing doc after AI request -> stale hash conflict detected
        val modifiedBlocks = listOf(
            blocks[0].copy(content = "User edited while waiting"),
            blocks[1],
        )
        val modifiedHash = NoteSerialization.computeContentHash("Doc", "general", false, modifiedBlocks)
        val conflict = NoteAiProposalEngine.applyProposal(selective, modifiedBlocks, modifiedHash)
        assertTrue(conflict is ApplyProposalResult.StaleConflict)

        // Applying on unchanged doc succeeds selectively & Undo restores original
        val history = EditorHistoryStack()
        val before = EditorSnapshot("Doc", "notes", "{}", blocks)
        val applied = NoteAiProposalEngine.applyProposal(selective, blocks, baseHash)
        assertTrue(applied is ApplyProposalResult.Applied)
        val nextBlocks = (applied as ApplyProposalResult.Applied).updatedBlocks
        assertEquals("Refined intro text", nextBlocks[0].content)
        assertEquals("Keep this unchanged", nextBlocks[1].content)

        val after = before.copy(blocks = nextBlocks)
        history.recordBeforeChange(before, after)
        assertEquals(before, history.undo(after))
    }
}

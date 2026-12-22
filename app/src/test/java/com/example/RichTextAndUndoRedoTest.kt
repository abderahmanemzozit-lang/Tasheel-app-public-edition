package com.example

import com.example.data.local.db.EditorHistoryStack
import com.example.data.local.db.EditorSnapshot
import com.example.data.local.db.InlineFormatAction
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.NoteTableData
import com.example.data.local.db.RichSpan
import com.example.data.local.db.RichTextSpanEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RichTextAndUndoRedoTest {

    @Test
    fun inlineSpanToggleSplitMergeAndShiftPreserveFormatting() {
        val text = "Hello Tasheel Docs"
        // Bold "Tasheel" (6..13)
        var spans = RichTextSpanEngine.toggleInlineStyle(emptyList(), text.length, 6, 13, InlineFormatAction.BOLD)
        assertEquals(listOf(RichSpan(start = 6, end = 13, bold = true)), spans)
        assertTrue(RichTextSpanEngine.isFullyFormatted(spans, 6, 13, InlineFormatAction.BOLD))

        // Italicize overlapping "el D" (11..15) -> splits cleanly into 3 disjoint spans
        spans = RichTextSpanEngine.toggleInlineStyle(spans, text.length, 11, 15, InlineFormatAction.ITALIC)
        assertEquals(3, spans.size)
        assertTrue(spans[0].bold && !spans[0].italic)
        assertTrue(spans[1].bold && spans[1].italic)
        assertTrue(!spans[2].bold && spans[2].italic)

        // Toggle bold OFF on "Tasheel" keeps italic on overlap
        spans = RichTextSpanEngine.toggleInlineStyle(spans, text.length, 6, 13, InlineFormatAction.BOLD)
        assertTrue(spans.none { it.bold })
        assertTrue(spans.any { it.italic })

        // Shift spans after inserting prefix "Hi! "
        val shifted = RichTextSpanEngine.shiftSpansForTextEdit(text, "Hi! $text", spans)
        assertEquals(spans.first().start + 4, shifted.first().start)
        assertEquals(spans.first().end + 4, shifted.first().end)

        // Color, highlight, and link serialize cleanly
        val styled = RichTextSpanEngine.applyColor(emptyList(), text.length, 0, 5, "blue")
            .let { RichTextSpanEngine.applyHighlight(it, text.length, 0, 5, "yellow") }
            .let { RichTextSpanEngine.applyLink(it, text.length, 0, 5, "https://tasheel.app") }
        val roundTripped = RichTextSpanEngine.decodeSpans(RichTextSpanEngine.encodeSpans(styled))
        assertEquals("blue", roundTripped.first().colorKey)
        assertEquals("yellow", roundTripped.first().highlightKey)
        assertEquals("https://tasheel.app", roundTripped.first().linkUrl)
        assertTrue(roundTripped.first().underline)
    }

    @Test
    fun editorHistoryStackSupportsUndoRedoAndDeduplicatesIdenticalSnapshots() {
        val stack = EditorHistoryStack(maxEntries = 10)
        val s0 = EditorSnapshot("T0", "notes", "{}", listOf(NoteBlockDraft(id = "b1", type = NoteBlockType.TEXT, content = "A")))
        val s1 = s0.copy(blocks = listOf(NoteBlockDraft(id = "b1", type = NoteBlockType.TEXT, content = "AB")))
        val s2 = s1.copy(blocks = listOf(NoteBlockDraft(id = "b1", type = NoteBlockType.TEXT, content = "ABC")))

        assertFalse(stack.canUndo)
        stack.recordBeforeChange(s0, s0) // ignored identical
        assertFalse(stack.canUndo)

        stack.recordBeforeChange(s0, s1)
        stack.recordBeforeChange(s1, s2)
        assertEquals(2, stack.undoDepth)

        val undo1 = stack.undo(s2)
        assertEquals(s1, undo1)
        assertTrue(stack.canRedo)

        val undo2 = stack.undo(s1)
        assertEquals(s0, undo2)
        assertNull(stack.undo(s0))

        val redo1 = stack.redo(s0)
        assertEquals(s1, redo1)

        // New edit clears redo branch
        val s3 = s1.copy(title = "Branched")
        stack.recordBeforeChange(s1, s3)
        assertFalse(stack.canRedo)
    }

    @Test
    fun tableOperationsAdvancedDetectionAndTsvRoundTripWork() {
        val basic = NoteTableData(
            headers = listOf("Task", "Owner"),
            rows = listOf(
                listOf("Design", "Salma"),
            ),
            hasHeaderRow = true,
        )
        assertFalse(basic.usesAdvancedFeatures())

        // Adding columns/rows & TSV round-trip
        val withColAndRow = basic.addColumn("Status").addRow()
        val updatedRows = withColAndRow.rows.toMutableList().apply {
            this[1] = listOf("QA", "Omar", "Done")
        }
        val expanded = withColAndRow.copy(rows = updatedRows)
        assertEquals(2, expanded.rows.size)
        assertEquals(3, expanded.headers.size)
        assertEquals("Done", expanded.rows[1][2])

        val tsv = expanded.toTsv()
        val parsed = NoteTableData.fromTsv(tsv)
        assertNotNull(parsed)
        assertEquals(expanded.headers, parsed!!.headers)
        assertEquals(expanded.rows, parsed.rows)

        // Resizing / changing alignment / exceeding 4x6 flags advanced table features (Plus)
        val aligned = basic.copy(colAlignments = listOf("start", "end"))
        assertTrue(aligned.usesAdvancedFeatures())
        val resized = basic.copy(colWidthsDp = listOf(180, 120))
        assertTrue(resized.usesAdvancedFeatures())
        var big = basic
        repeat(6) { big = big.addRow() } // 7 rows > FREE_MAX_TABLE_ROWS (6)
        assertTrue(big.usesAdvancedFeatures())
        assertEquals(6, big.removeRow(6).rows.size)
        assertEquals(1, big.removeColumn(1).headers.size)
    }
}

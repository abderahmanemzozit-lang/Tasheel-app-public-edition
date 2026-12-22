package com.example

import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.NoteTableData
import com.example.data.notes.BuiltInNoteTemplates
import com.example.data.notes.DocumentInsightsCalculator
import com.example.data.notes.NotePdfExporter
import com.example.data.notes.PdfExportOptions
import com.example.data.notes.PdfOrientation
import com.example.data.notes.PdfPaperSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric tests for PDF export options, pagination dimensions, Arabic RTL detection,
 * document insights, and built-in templates.
 * Note: Android's native Skia PdfDocument.startPage() throws "document is closed!" under
 * Robolectric's JVM stub, so rendered PDF output verification requires a real Android runtime/emulator.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotePdfExporterTest {

    @Test
    fun paperDimensionsOrientationAndAdvancedGatingAreAccurate() {
        val defaultA4 = PdfExportOptions()
        assertEquals(595, defaultA4.pageWidthPt())
        assertEquals(842, defaultA4.pageHeightPt())
        assertFalse(defaultA4.usesAdvancedOptions())

        val landscapeLetter = PdfExportOptions(
            paperSize = PdfPaperSize.LETTER,
            orientation = PdfOrientation.LANDSCAPE,
            marginPt = 36,
            includeHeader = true,
            headerText = "Tasheel Report",
            includeFooter = true,
            footerText = "Confidential",
        )
        assertEquals(792, landscapeLetter.pageWidthPt())
        assertEquals(612, landscapeLetter.pageHeightPt())
        assertTrue(landscapeLetter.usesAdvancedOptions())
    }

    @Test
    fun arabicDetectionTemplatesAndDocumentInsightsWorkForEnglishAndArabic() {
        assertTrue(NotePdfExporter.hasArabic("تقرير تسهيل الربع السنوي"))
        assertFalse(NotePdfExporter.hasArabic("Tasheel Quarterly Report 2026"))
        assertTrue(NotePdfExporter.hasArabic("Mixed English and العربية"))

        val table = NoteTableData(
            headers = listOf("Item", "Status"),
            rows = listOf(listOf("PDF", "Ready"), listOf("تصدير", "جاهز")),
            hasHeaderRow = true,
        )
        val blocks = listOf(
            NoteBlockDraft(type = NoteBlockType.HEADING, content = "Quarterly Plan"),
            NoteBlockDraft(type = NoteBlockType.TEXT, content = "Focus on clarity, structure, and calm execution across tasks."),
            NoteBlockDraft(type = NoteBlockType.CHECKLIST, content = "Verify Arabic RTL"),
            NoteBlockDraft(type = NoteBlockType.TABLE, content = "", payloadJson = table.toJsonString()),
        )

        val insights = DocumentInsightsCalculator.compute("Quarterly Plan", blocks)
        assertEquals(1, insights.headingCount)
        assertEquals(1, insights.tableCount)
        assertEquals(1, insights.checklistTotal)
        assertEquals(0, insights.checklistDone)
        assertTrue(insights.wordCount >= 10)
        assertTrue(insights.structureScore in 1..100)

        val enTemplates = BuiltInNoteTemplates.all(isArabic = false)
        val arTemplates = BuiltInNoteTemplates.all(isArabic = true)
        assertEquals(6, enTemplates.size)
        assertEquals(6, arTemplates.size)
        assertEquals(3, enTemplates.count { !it.isPlus })
        assertEquals(3, enTemplates.count { it.isPlus })
    }
}

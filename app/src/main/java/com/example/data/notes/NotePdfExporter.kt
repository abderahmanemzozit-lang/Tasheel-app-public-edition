package com.example.data.notes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.NoteTableData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

enum class PdfPaperSize(val key: String, val label: String, val widthPt: Int, val heightPt: Int) {
    A4("a4", "A4", 595, 842),
    LETTER("letter", "Letter", 612, 792);
}

enum class PdfOrientation(val key: String, val labelEn: String, val labelAr: String) {
    PORTRAIT("portrait", "Portrait", "عمودي"),
    LANDSCAPE("landscape", "Landscape", "أفقي");
}

data class PdfExportOptions(
    val paperSize: PdfPaperSize = PdfPaperSize.A4,
    val orientation: PdfOrientation = PdfOrientation.PORTRAIT,
    val marginPt: Int = 44, // 24..72
    val includeHeader: Boolean = false,
    val headerText: String = "",
    val includeFooter: Boolean = false,
    val footerText: String = "",
    val includePageNumbers: Boolean = true,
) {
    fun pageWidthPt(): Int = if (orientation == PdfOrientation.PORTRAIT) paperSize.widthPt else paperSize.heightPt
    fun pageHeightPt(): Int = if (orientation == PdfOrientation.PORTRAIT) paperSize.heightPt else paperSize.widthPt

    fun usesAdvancedOptions(): Boolean =
        paperSize != PdfPaperSize.A4 ||
            orientation != PdfOrientation.PORTRAIT ||
            marginPt != 44 ||
            includeHeader ||
            includeFooter ||
            !includePageNumbers
}

data class GeneratedPdfResult(
    val file: File,
    val pageCount: Int,
)

/**
 * Pure Android PdfDocument exporter (V1 PDF only — zero WebView, zero external risky deps).
 * Uses StaticLayout + bundled Inter / IBM Plex Sans Arabic typefaces for crisp AR RTL & EN LTR pagination.
 */
object NotePdfExporter {
    private val ARABIC_REGEX = Regex("""[\u0600-\u06FF\u0750-\u077F\u08A0-\u08FF]""")

    fun hasArabic(text: String): Boolean = ARABIC_REGEX.containsMatchIn(text)

    suspend fun exportToPdf(
        context: Context,
        noteId: String,
        title: String,
        blocks: List<NoteBlockDraft>,
        options: PdfExportOptions = PdfExportOptions(),
    ): GeneratedPdfResult = withContext(Dispatchers.IO) {
        val pageW = options.pageWidthPt()
        val pageH = options.pageHeightPt()
        val margin = options.marginPt.coerceIn(24, 72).toFloat()
        val contentW = (pageW - margin * 2f).toInt().coerceAtLeast(120)
        val headerReserve = if (options.includeHeader) 24f else 0f
        val footerReserve = if (options.includeFooter || options.includePageNumbers) 28f else 0f
        val maxY = pageH - margin - footerReserve

        val latinTypeface = runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull() ?: Typeface.SANS_SERIF
        val arabicTypeface = runCatching { ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic) }.getOrNull() ?: latinTypeface
        val monoTypeface = Typeface.MONOSPACE

        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas = page.canvas
        var y = margin + headerReserve

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5E5E5")
            strokeWidth = 1f
        }
        val boxFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5F5F5")
            style = Paint.Style.FILL
        }
        val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            strokeWidth = 2.5f
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#737373")
            textSize = 8.5f
            typeface = latinTypeface
        }

        fun drawHeaderAndFooter(c: Canvas, pNum: Int) {
            if (options.includeHeader) {
                val hText = options.headerText.ifBlank { title }.take(80)
                metaPaint.typeface = if (hasArabic(hText)) arabicTypeface else latinTypeface
                c.drawText(hText, margin, margin + 8f, metaPaint)
                c.drawLine(margin, margin + 14f, pageW - margin, margin + 14f, linePaint)
            }
            if (options.includeFooter || options.includePageNumbers) {
                c.drawLine(margin, pageH - margin - 16f, pageW - margin, pageH - margin - 16f, linePaint)
                if (options.includeFooter && options.footerText.isNotBlank()) {
                    val fText = options.footerText.take(80)
                    metaPaint.typeface = if (hasArabic(fText)) arabicTypeface else latinTypeface
                    c.drawText(fText, margin, pageH - margin - 4f, metaPaint)
                }
                if (options.includePageNumbers) {
                    val numStr = "$pNum"
                    val numW = metaPaint.measureText(numStr)
                    c.drawText(numStr, pageW - margin - numW, pageH - margin - 4f, metaPaint)
                }
            }
        }

        fun startNewPage() {
            drawHeaderAndFooter(canvas, pageNum)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            canvas = page.canvas
            y = margin + headerReserve
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > maxY && y > margin + headerReserve + 4f) {
                startNewPage()
            }
        }

        fun buildStaticLayout(
            text: String,
            width: Int,
            sizeSp: Float,
            colorHex: Int = Color.parseColor("#111111"),
            bold: Boolean = false,
            italic: Boolean = false,
            mono: Boolean = false,
        ): StaticLayout {
            val useArabic = hasArabic(text)
            val baseTf = when {
                mono -> monoTypeface
                useArabic -> arabicTypeface
                else -> latinTypeface
            }
            val style = when {
                bold && italic -> Typeface.BOLD_ITALIC
                bold -> Typeface.BOLD
                italic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorHex
                textSize = sizeSp
                typeface = Typeface.create(baseTf, style)
            }
            val dir = if (useArabic) TextDirectionHeuristics.RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR
            return StaticLayout.Builder.obtain(text, 0, text.length, tp, max(width, 40))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(dir)
                .setLineSpacing(2f, 1.25f)
                .build()
        }

        fun drawTextPaginated(
            text: String,
            sizeSp: Float,
            colorHex: Int = Color.parseColor("#111111"),
            bold: Boolean = false,
            italic: Boolean = false,
            mono: Boolean = false,
            indent: Float = 0f,
            extraAfter: Float = 8f,
        ) {
            if (text.isBlank()) return
            val paragraphs = text.split("\n")
            paragraphs.forEach { para ->
                val layout = buildStaticLayout(para, (contentW - indent).toInt(), sizeSp, colorHex, bold, italic, mono)
                ensureSpace(layout.height.toFloat().coerceAtMost(maxY - margin - headerReserve))
                canvas.save()
                canvas.translate(margin + indent, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 3f
            }
            y += extraAfter
        }

        // Document title
        drawTextPaginated(title.ifBlank { "Untitled" }, sizeSp = 22f, bold = true, extraAfter = 6f)
        canvas.drawLine(margin, y, pageW - margin, y, linePaint)
        y += 14f

        // Render blocks
        var numberedCounter = 0
        blocks.forEach { b ->
            if (b.type == NoteBlockType.NUMBERED) numberedCounter++ else numberedCounter = 0

            when (b.type) {
                NoteBlockType.DIVIDER -> {
                    ensureSpace(18f)
                    y += 6f
                    canvas.drawLine(margin, y, pageW - margin, y, linePaint)
                    y += 12f
                }
                NoteBlockType.HEADING -> {
                    val lvl = b.getParagraphFormat().headingLevel
                    val hSize = when (lvl) {
                        1 -> 17f
                        2 -> 14.5f
                        else -> 12.5f
                    }
                    y += 4f
                    drawTextPaginated(b.content, sizeSp = hSize, bold = true, extraAfter = 6f)
                }
                NoteBlockType.TEXT -> {
                    drawTextPaginated(b.content, sizeSp = 11f, extraAfter = 7f)
                }
                NoteBlockType.BULLET -> {
                    drawTextPaginated("•  ${b.content}", sizeSp = 11f, indent = 8f, extraAfter = 4f)
                }
                NoteBlockType.NUMBERED -> {
                    drawTextPaginated("$numberedCounter.  ${b.content}", sizeSp = 11f, indent = 8f, extraAfter = 4f)
                }
                NoteBlockType.CHECKLIST -> {
                    val mark = if (b.isChecked()) "☑" else "☐"
                    drawTextPaginated(
                        "$mark  ${b.content}",
                        sizeSp = 11f,
                        colorHex = if (b.isChecked()) Color.parseColor("#737373") else Color.parseColor("#111111"),
                        indent = 8f,
                        extraAfter = 4f,
                    )
                }
                NoteBlockType.QUOTE -> {
                    val layout = buildStaticLayout(b.content, (contentW - 18).toInt(), 11f, Color.parseColor("#404040"), italic = true)
                    ensureSpace(layout.height + 12f)
                    canvas.drawLine(margin + 3f, y, margin + 3f, y + layout.height + 2f, darkPaint)
                    canvas.save()
                    canvas.translate(margin + 14f, y)
                    layout.draw(canvas)
                    canvas.restore()
                    y += layout.height + 10f
                }
                NoteBlockType.CODE -> {
                    val codeText = b.content.ifBlank { "" }
                    if (codeText.isNotBlank()) {
                        val layout = buildStaticLayout(codeText, (contentW - 16).toInt(), 9.2f, Color.parseColor("#111111"), mono = true)
                        ensureSpace(layout.height + 18f)
                        val rect = RectF(margin, y, pageW - margin, y + layout.height + 14f)
                        canvas.drawRoundRect(rect, 4f, 4f, boxFillPaint)
                        canvas.save()
                        canvas.translate(margin + 8f, y + 7f)
                        layout.draw(canvas)
                        canvas.restore()
                        y += layout.height + 22f
                    }
                }
                NoteBlockType.LINK -> {
                    val label = b.content.ifBlank { b.getUrl() }
                    val url = b.getUrl()
                    drawTextPaginated(
                        if (url.isNotBlank() && label != url) "$label ($url)" else label,
                        sizeSp = 10.5f,
                        colorHex = Color.parseColor("#1E3A8A"),
                        extraAfter = 6f,
                    )
                }
                NoteBlockType.FILE -> {
                    drawTextPaginated("📎 ${b.getFileName().ifBlank { "Attachment" }}", sizeSp = 10.5f, colorHex = Color.parseColor("#404040"), extraAfter = 6f)
                }
                NoteBlockType.IMAGE -> {
                    val uriStr = b.getUri()
                    val bmp = loadScaledBitmap(context, uriStr, contentW)
                    if (bmp != null) {
                        val targetW = (contentW * b.getImageWidthFraction()).toInt().coerceAtLeast(100)
                        val aspect = bmp.height.toFloat() / max(bmp.width, 1).toFloat()
                        val targetH = min(targetW * aspect, (maxY - margin - headerReserve) * 0.65f)
                        val drawW = if (targetH < targetW * aspect) targetH / aspect else targetW.toFloat()
                        ensureSpace(targetH + 22f)
                        canvas.drawBitmap(bmp, null, RectF(margin, y, margin + drawW, y + targetH), null)
                        y += targetH + 4f
                        bmp.recycle()
                        val alt = b.getAltText()
                        if (alt.isNotBlank()) drawTextPaginated(alt, sizeSp = 8.5f, colorHex = Color.parseColor("#737373"), italic = true, extraAfter = 6f)
                        else y += 6f
                    } else {
                        val caption = b.getAltText().ifBlank { b.getFileName().ifBlank { "[Image]" } }
                        drawTextPaginated("[Image: $caption]", sizeSp = 9.5f, colorHex = Color.parseColor("#737373"), italic = true, extraAfter = 6f)
                    }
                }
                NoteBlockType.TABLE -> {
                    drawTable(b.toTableData(), margin, contentW.toFloat(), linePaint, boxFillPaint, { needed ->
                        if (y + needed > maxY && y > margin + headerReserve + 4f) startNewPage()
                    }, { text, width, bold ->
                        buildStaticLayout(text, width, 9.5f, Color.parseColor("#111111"), bold = bold)
                    }, { canvas }, { y }, { y = it })
                }
                NoteBlockType.CHART -> {
                    val chart = b.toChartData()
                    ensureSpace(120f)
                    drawTextPaginated(chart.title, sizeSp = 11f, bold = true, extraAfter = 4f)
                    val maxVal = chart.points.maxOfOrNull { it.value }?.coerceAtLeast(1f) ?: 1f
                    val barAreaH = 74f
                    val barCount = max(chart.points.size, 1)
                    val slotW = contentW.toFloat() / barCount
                    val barW = slotW * 0.55f
                    val chartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1F1F1F") }
                    chart.points.forEachIndexed { idx, pt ->
                        val h = (pt.value.coerceAtLeast(0f) / maxVal) * (barAreaH - 16f)
                        val bx = margin + idx * slotW + (slotW - barW) / 2f
                        canvas.drawRect(bx, y + barAreaH - 16f - h, bx + barW, y + barAreaH - 16f, chartPaint)
                        val lbl = pt.label.take(8)
                        canvas.drawText(lbl, bx, y + barAreaH - 3f, metaPaint)
                    }
                    canvas.drawLine(margin, y + barAreaH - 16f, pageW - margin, y + barAreaH - 16f, linePaint)
                    y += barAreaH + 10f
                }
            }
        }

        drawHeaderAndFooter(canvas, pageNum)
        doc.finishPage(page)

        val outDir = File(context.cacheDir, "pdf_exports").apply { mkdirs() }
        val safeName = title.replace(Regex("""[^a-zA-Z0-9\u0600-\u06FF_-]"""), "_").take(32).ifBlank { "tasheel_note" }
        val outFile = File(outDir, "${safeName}_${noteId.take(8)}.pdf")
        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
        doc.close()

        GeneratedPdfResult(file = outFile, pageCount = pageNum)
    }

    private fun drawTable(
        table: NoteTableData,
        margin: Float,
        contentW: Float,
        borderPaint: Paint,
        headerFill: Paint,
        ensureSpace: (Float) -> Unit,
        layoutFn: (String, Int, Boolean) -> StaticLayout,
        canvasProvider: () -> Canvas,
        getY: () -> Float,
        setY: (Float) -> Unit,
    ) {
        val cols = max(table.headers.size, 1)
        val colW = contentW / cols
        val pad = 5f

        fun drawRow(cells: List<String>, isHeader: Boolean) {
            val layouts = List(cols) { c -> layoutFn(cells.getOrNull(c).orEmpty(), (colW - pad * 2).toInt(), isHeader) }
            val rowH = (layouts.maxOfOrNull { it.height } ?: 14) + pad * 2
            ensureSpace(rowH)
            val c = canvasProvider()
            val y = getY()
            if (isHeader) {
                c.drawRect(margin, y, margin + contentW, y + rowH, headerFill)
            }
            for (i in 0 until cols) {
                val x = margin + i * colW
                c.drawRect(x, y, x + colW, y + rowH, borderPaint.apply { style = Paint.Style.STROKE })
                c.save()
                c.translate(x + pad, y + pad)
                layouts[i].draw(c)
                c.restore()
            }
            setY(y + rowH)
        }

        if (table.hasHeaderRow) drawRow(table.headers, isHeader = true)
        table.rows.forEach { row -> drawRow(row, isHeader = false) }
        setY(getY() + 10f)
    }

    private fun loadScaledBitmap(context: Context, uriStr: String, maxWidthPx: Int): Bitmap? {
        if (uriStr.isBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriStr)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val raw = BitmapFactory.decodeStream(stream) ?: return null
                if (raw.width <= maxWidthPx * 2) return raw
                val scale = (maxWidthPx * 2f) / raw.width
                Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
            }
        }.getOrNull()
    }

    suspend fun renderPreviewPages(pdfFile: File, maxPages: Int = 6, maxWidthPx: Int = 720): List<Bitmap> =
        withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                    PdfRenderer(fd).use { renderer ->
                        val count = min(renderer.pageCount, maxPages)
                        List(count) { idx ->
                            renderer.openPage(idx).use { page ->
                                val scale = maxWidthPx.toFloat() / max(page.width, 1)
                                val bmp = Bitmap.createBitmap(
                                    maxWidthPx,
                                    (page.height * scale).toInt().coerceAtLeast(1),
                                    Bitmap.Config.ARGB_8888,
                                )
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bmp
                            }
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }
}

package com.example.data.local.db

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

enum class NoteBlockType(val key: String, val requiresPlus: Boolean) {
    TEXT("text", false),
    HEADING("heading", false),
    BULLET("bullet", false),
    NUMBERED("numbered", false),
    CHECKLIST("checklist", false),
    QUOTE("quote", false),
    DIVIDER("divider", false),
    CODE("code", false),
    LINK("link", false),
    IMAGE("image", false),
    TABLE("table", false), // Basic table free; advanced formatting/operations & large size require Plus
    CHART("chart", true),
    FILE("file", true);

    companion object {
        fun fromKey(raw: String): NoteBlockType =
            entries.firstOrNull { it.key == raw } ?: TEXT
    }
}

enum class ChartKind(val key: String) {
    BAR("bar"),
    LINE("line"),
    DONUT("donut"),
    PIE("pie");

    companion object {
        fun fromKey(raw: String?): ChartKind =
            entries.firstOrNull { it.key == raw } ?: BAR
    }
}

data class NoteTableData(
    val headers: List<String> = listOf("Column 1", "Column 2"),
    val rows: List<List<String>> = listOf(listOf("", ""), listOf("", "")),
    val colWidthsDp: List<Int> = emptyList(),
    val colAlignments: List<String> = emptyList(), // start | center | end
    val hasHeaderRow: Boolean = true,
) {
    fun widthForColumn(colIdx: Int): Int =
        colWidthsDp.getOrNull(colIdx)?.coerceIn(88, 320) ?: 132

    fun alignmentForColumn(colIdx: Int): ParagraphAlignment =
        ParagraphAlignment.fromKey(colAlignments.getOrNull(colIdx))

    fun withColumnWidth(colIdx: Int, widthDp: Int): NoteTableData {
        val widths = MutableList(headers.size) { widthForColumn(it) }
        if (colIdx in widths.indices) widths[colIdx] = widthDp.coerceIn(88, 320)
        return copy(colWidthsDp = widths)
    }

    fun withColumnAlignment(colIdx: Int, align: ParagraphAlignment): NoteTableData {
        val aligns = MutableList(headers.size) { alignmentForColumn(it).key }
        if (colIdx in aligns.indices) aligns[colIdx] = align.key
        return copy(colAlignments = aligns)
    }

    fun addRow(): NoteTableData = copy(rows = rows + listOf(List(headers.size) { "" }))

    fun removeRow(index: Int): NoteTableData =
        if (rows.size > 1 && index in rows.indices) copy(rows = rows.filterIndexed { i, _ -> i != index }) else this

    fun addColumn(label: String = "Col ${headers.size + 1}"): NoteTableData = copy(
        headers = headers + label,
        rows = rows.map { it + "" },
        colWidthsDp = if (colWidthsDp.isEmpty()) emptyList() else colWidthsDp + 132,
        colAlignments = if (colAlignments.isEmpty()) emptyList() else colAlignments + ParagraphAlignment.START.key,
    )

    fun removeColumn(index: Int): NoteTableData {
        if (headers.size <= 1 || index !in headers.indices) return this
        return copy(
            headers = headers.filterIndexed { i, _ -> i != index },
            rows = rows.map { r -> r.filterIndexed { i, _ -> i != index } },
            colWidthsDp = colWidthsDp.filterIndexed { i, _ -> i != index },
            colAlignments = colAlignments.filterIndexed { i, _ -> i != index },
        )
    }

    fun usesAdvancedFeatures(freeMaxCols: Int = 4, freeMaxRows: Int = 6): Boolean =
        headers.size > freeMaxCols ||
            rows.size > freeMaxRows ||
            colWidthsDp.any { it != 132 } ||
            colAlignments.any { it != ParagraphAlignment.START.key } ||
            !hasHeaderRow

    fun toTsv(): String = buildString {
        if (hasHeaderRow) appendLine(headers.joinToString("\t"))
        rows.forEachIndexed { idx, row ->
            append(row.joinToString("\t"))
            if (idx < rows.lastIndex) appendLine()
        }
    }

    fun toJsonString(): String = JSONObject().apply {
        put("headers", JSONArray(headers))
        put("rows", JSONArray().apply {
            rows.forEach { row -> put(JSONArray(row)) }
        })
        if (colWidthsDp.isNotEmpty()) put("colWidthsDp", JSONArray(colWidthsDp))
        if (colAlignments.isNotEmpty()) put("colAlignments", JSONArray(colAlignments))
        put("hasHeaderRow", hasHeaderRow)
    }.toString()

    companion object {
        fun fromTsv(tsv: String): NoteTableData? {
            val lines = tsv.lines().filter { it.isNotEmpty() }
            if (lines.isEmpty()) return null
            val parsed = lines.map { it.split('\t') }
            val cols = parsed.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: return null
            val headers = List(cols) { c -> parsed.first().getOrNull(c)?.ifBlank { "Col ${c + 1}" } ?: "Col ${c + 1}" }
            val dataRows = parsed.drop(1).map { r -> List(cols) { c -> r.getOrNull(c).orEmpty() } }
                .ifEmpty { listOf(List(cols) { "" }) }
            return NoteTableData(headers = headers, rows = dataRows)
        }

        fun fromJson(raw: String): NoteTableData = runCatching {
            val obj = JSONObject(raw)
            val headersArr = obj.optJSONArray("headers") ?: return NoteTableData()
            val headers = List(headersArr.length()) { headersArr.optString(it) }
            val rowsArr = obj.optJSONArray("rows") ?: JSONArray()
            val rows = List(rowsArr.length()) { r ->
                val rowArr = rowsArr.optJSONArray(r) ?: JSONArray()
                List(headers.size) { c -> rowArr.optString(c) }
            }
            val widthsArr = obj.optJSONArray("colWidthsDp")
            val widths = if (widthsArr != null) List(widthsArr.length()) { widthsArr.optInt(it, 132) } else emptyList()
            val alignArr = obj.optJSONArray("colAlignments")
            val aligns = if (alignArr != null) List(alignArr.length()) { alignArr.optString(it, "start") } else emptyList()
            val hasHeader = obj.optBoolean("hasHeaderRow", true)
            if (headers.isEmpty()) NoteTableData() else NoteTableData(headers, rows, widths, aligns, hasHeader)
        }.getOrDefault(NoteTableData())
    }
}

data class ChartDataPoint(
    val label: String,
    val value: Float,
)

data class NoteChartData(
    val title: String = "Progress Chart",
    val kind: ChartKind = ChartKind.BAR,
    val dataSource: String = "custom", // custom | tasks_weekly | focus_weekly | goals_progress
    val points: List<ChartDataPoint> = listOf(
        ChartDataPoint("Mon", 3f),
        ChartDataPoint("Tue", 5f),
        ChartDataPoint("Wed", 4f),
        ChartDataPoint("Thu", 6f),
    ),
) {
    fun toJsonString(): String = JSONObject().apply {
        put("title", title)
        put("kind", kind.key)
        put("dataSource", dataSource)
        put("points", JSONArray().apply {
            points.forEach { p ->
                put(JSONObject().apply {
                    put("label", p.label)
                    put("value", p.value.toDouble())
                })
            }
        })
    }.toString()

    companion object {
        fun fromJson(raw: String): NoteChartData = runCatching {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("points") ?: JSONArray()
            val points = List(arr.length()) { i ->
                val item = arr.getJSONObject(i)
                ChartDataPoint(
                    label = item.optString("label", "P${i + 1}"),
                    value = item.optDouble("value", 0.0).toFloat(),
                )
            }
            NoteChartData(
                title = obj.optString("title", "Progress Chart"),
                kind = ChartKind.fromKey(obj.optString("kind")),
                dataSource = obj.optString("dataSource", "custom"),
                points = points.ifEmpty { NoteChartData().points },
            )
        }.getOrDefault(NoteChartData())
    }
}

data class NoteBlockDraft(
    val id: String = "blk_${UUID.randomUUID()}",
    val type: NoteBlockType = NoteBlockType.TEXT,
    val content: String = "",
    val payloadJson: String = "{}",
) {
    private fun payloadObj(): JSONObject =
        runCatching { JSONObject(payloadJson.ifBlank { "{}" }) }.getOrDefault(JSONObject())

    fun isChecked(): Boolean = payloadObj().optBoolean("checked", false)

    fun withChecked(checked: Boolean): NoteBlockDraft {
        val obj = payloadObj().put("checked", checked)
        return copy(payloadJson = obj.toString())
    }

    fun getUrl(): String = payloadObj().optString("url", "")

    fun withUrl(url: String): NoteBlockDraft {
        val obj = payloadObj().put("url", url.trim())
        return copy(payloadJson = obj.toString())
    }

    fun getUri(): String = payloadObj().optString("uri", "")

    fun getFileName(): String = payloadObj().optString("fileName", content)

    fun getMimeType(): String = payloadObj().optString("mimeType", "*/*")

    fun getSizeBytes(): Long = payloadObj().optLong("sizeBytes", 0L)

    fun getAltText(): String = payloadObj().optString("altText", "")

    fun withAltText(altText: String): NoteBlockDraft {
        val obj = payloadObj().put("altText", altText.take(240))
        return copy(payloadJson = obj.toString())
    }

    fun getImageWidthFraction(): Float =
        payloadObj().optDouble("widthFraction", 1.0).toFloat().coerceIn(0.35f, 1.0f)

    fun withImageWidthFraction(fraction: Float): NoteBlockDraft {
        val obj = payloadObj().put("widthFraction", fraction.coerceIn(0.35f, 1.0f).toDouble())
        return copy(payloadJson = obj.toString())
    }

    fun clearAttachment(): NoteBlockDraft {
        val obj = payloadObj().apply {
            remove("uri")
            remove("fileName")
            remove("mimeType")
            remove("sizeBytes")
        }
        return copy(content = "", payloadJson = obj.toString())
    }

    fun withAttachment(uri: String, fileName: String, mimeType: String, sizeBytes: Long): NoteBlockDraft {
        val obj = payloadObj().apply {
            put("uri", uri)
            put("fileName", fileName)
            put("mimeType", mimeType)
            put("sizeBytes", sizeBytes)
        }
        return copy(content = fileName, payloadJson = obj.toString())
    }

    fun getCodeLanguage(): String = payloadObj().optString("language", "plain")

    fun withCodeLanguage(language: String): NoteBlockDraft {
        val obj = payloadObj().put("language", language.trim().ifBlank { "plain" })
        return copy(payloadJson = obj.toString())
    }

    fun getRichSpans(): List<RichSpan> =
        RichTextSpanEngine.decodeSpans(payloadObj().optJSONArray("spans"))

    fun withRichSpans(spans: List<RichSpan>): NoteBlockDraft {
        val obj = payloadObj()
        val normalized = RichTextSpanEngine.normalize(spans, content.length)
        if (normalized.isEmpty()) obj.remove("spans") else obj.put("spans", RichTextSpanEngine.encodeSpans(normalized))
        return copy(payloadJson = obj.toString())
    }

    fun withTextPreservingSpans(newContent: String): NoteBlockDraft {
        if (newContent == content) return this
        val currentSpans = getRichSpans()
        if (currentSpans.isEmpty()) return copy(content = newContent)
        val shifted = RichTextSpanEngine.shiftSpansForTextEdit(content, newContent, currentSpans)
        val obj = payloadObj()
        if (shifted.isEmpty()) obj.remove("spans") else obj.put("spans", RichTextSpanEngine.encodeSpans(shifted))
        return copy(content = newContent, payloadJson = obj.toString())
    }

    fun getParagraphFormat(): ParagraphFormat =
        ParagraphFormat.fromJson(payloadObj().optJSONObject("fmt"))

    fun withParagraphFormat(format: ParagraphFormat): NoteBlockDraft {
        val obj = payloadObj().put("fmt", format.toJson())
        return copy(payloadJson = obj.toString())
    }

    fun toTableData(): NoteTableData = NoteTableData.fromJson(payloadJson)
    fun toChartData(): NoteChartData = NoteChartData.fromJson(payloadJson)

    fun usesPlusCapabilities(): Boolean = when (type) {
        NoteBlockType.CHART, NoteBlockType.FILE -> true
        NoteBlockType.TABLE -> toTableData().usesAdvancedFeatures()
        else -> false
    }
}

object NoteSerialization {
    fun computeContentHash(
        title: String,
        category: String,
        pinned: Boolean,
        blocks: List<NoteBlockDraft>,
        favorite: Boolean = false,
        folderId: String? = null,
        styleJson: String = "{}",
    ): String {
        val normalized = buildString {
            append(title.trim())
            append('\u0001')
            append(category.trim())
            append('\u0001')
            append(pinned)
            append('\u0001')
            append(favorite)
            append('\u0001')
            append(folderId.orEmpty())
            append('\u0001')
            append(styleJson)
            blocks.forEach { b ->
                append('\u0002')
                append(b.id)
                append(':')
                append(b.type.key)
                append(':')
                append(b.content)
                append(':')
                append(b.payloadJson)
            }
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun buildPreviewText(blocks: List<NoteBlockDraft>): String {
        val text = blocks.mapNotNull { b ->
            when (b.type) {
                NoteBlockType.DIVIDER -> null
                NoteBlockType.TABLE -> {
                    val t = b.toTableData()
                    "[Table ${t.headers.size}×${t.rows.size}]"
                }
                NoteBlockType.CHART -> "[Chart: ${b.toChartData().title}]"
                NoteBlockType.CODE -> b.content.lines().firstOrNull()?.take(48)?.let { "<code> $it" }
                NoteBlockType.IMAGE -> b.getAltText().ifBlank { b.content }.ifBlank { "[Image]" }
                NoteBlockType.FILE -> b.getFileName().ifBlank { "[File]" }
                NoteBlockType.LINK -> b.content.ifBlank { b.getUrl() }.ifBlank { null }
                else -> b.content.trim().takeIf { it.isNotEmpty() }
            }
        }.joinToString(" • ")
        return text.take(180)
    }

    fun encodeBlocksJson(blocks: List<NoteBlockDraft>): String = JSONArray().apply {
        blocks.forEachIndexed { index, b ->
            put(JSONObject().apply {
                put("id", b.id)
                put("type", b.type.key)
                put("content", b.content)
                put("payloadJson", b.payloadJson)
                put("sortOrder", index)
            })
        }
    }.toString()

    fun decodeBlocksJson(raw: String): List<NoteBlockDraft> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            NoteBlockDraft(
                id = obj.optString("id").ifBlank { "blk_${UUID.randomUUID()}" },
                type = NoteBlockType.fromKey(obj.optString("type")),
                content = obj.optString("content", ""),
                payloadJson = obj.optString("payloadJson", "{}"),
            )
        }
    }.getOrDefault(emptyList())
}

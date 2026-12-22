package com.example.data.local.db

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

/**
 * Inline rich-text formatting span stored inside a block's payloadJson ("spans").
 * Supports arbitrary character selections inside paragraphs (not just whole blocks).
 */
data class RichSpan(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val fontSizeSp: Int? = null,
    val colorKey: String? = null,      // ink | muted | red | blue | green | amber
    val highlightKey: String? = null,  // yellow | gray | green | blue | pink
    val linkUrl: String? = null,
) {
    fun hasAnyStyle(): Boolean =
        bold || italic || underline || strikethrough ||
            fontSizeSp != null || !colorKey.isNullOrBlank() ||
            !highlightKey.isNullOrBlank() || !linkUrl.isNullOrBlank()

    fun toJson(): JSONObject = JSONObject().apply {
        put("s", start)
        put("e", end)
        if (bold) put("b", true)
        if (italic) put("i", true)
        if (underline) put("u", true)
        if (strikethrough) put("st", true)
        fontSizeSp?.let { put("fs", it) }
        colorKey?.takeIf { it.isNotBlank() }?.let { put("c", it) }
        highlightKey?.takeIf { it.isNotBlank() }?.let { put("h", it) }
        linkUrl?.takeIf { it.isNotBlank() }?.let { put("l", it) }
    }

    companion object {
        fun fromJson(obj: JSONObject): RichSpan? {
            val s = obj.optInt("s", -1)
            val e = obj.optInt("e", -1)
            if (s < 0 || e <= s) return null
            return RichSpan(
                start = s,
                end = e,
                bold = obj.optBoolean("b", false),
                italic = obj.optBoolean("i", false),
                underline = obj.optBoolean("u", false),
                strikethrough = obj.optBoolean("st", false),
                fontSizeSp = if (obj.has("fs")) obj.optInt("fs") else null,
                colorKey = obj.optString("c").takeIf { it.isNotBlank() },
                highlightKey = obj.optString("h").takeIf { it.isNotBlank() },
                linkUrl = obj.optString("l").takeIf { it.isNotBlank() },
            ).takeIf { it.hasAnyStyle() }
        }
    }
}

enum class RichColorPalette(val key: String, val label: String, val lightArgb: Long, val darkArgb: Long) {
    DEFAULT("default", "Default", 0xFF111111, 0xFFF2F2F2),
    MUTED("muted", "Muted", 0xFF6B7280, 0xFFA1A1AA),
    RED("red", "Crimson", 0xFF991B1B, 0xFFF87171),
    BLUE("blue", "Slate Blue", 0xFF1E3A8A, 0xFF93C5FD),
    GREEN("green", "Forest", 0xFF166534, 0xFF86EFAC),
    AMBER("amber", "Ochre", 0xFF92400E, 0xFFFCD34D);

    fun color(isDark: Boolean): Color = Color(if (isDark) darkArgb else lightArgb)

    companion object {
        fun fromKey(key: String?): RichColorPalette? =
            entries.firstOrNull { it.key == key }
    }
}

enum class RichHighlightPalette(val key: String, val label: String, val lightArgb: Long, val darkArgb: Long) {
    NONE("none", "None", 0x00000000, 0x00000000),
    GRAY("gray", "Paper", 0xFFE5E7EB, 0xFF3F3F46),
    YELLOW("yellow", "Warm", 0xFFFEF08A, 0xFF524317),
    GREEN("green", "Sage", 0xFFDCFCE7, 0xFF1B3A29),
    BLUE("blue", "Mist", 0xFFDBEAFE, 0xFF1E304F),
    PINK("pink", "Rose", 0xFFFCE7F3, 0xFF472133);

    fun color(isDark: Boolean): Color = Color(if (isDark) darkArgb else lightArgb)

    companion object {
        fun fromKey(key: String?): RichHighlightPalette? =
            entries.firstOrNull { it.key == key }
    }
}

enum class ParagraphAlignment(val key: String) {
    START("start"),
    CENTER("center"),
    END("end"),
    JUSTIFY("justify");

    companion object {
        fun fromKey(raw: String?): ParagraphAlignment =
            entries.firstOrNull { it.key == raw } ?: START
    }
}

enum class DocFontFamily(val key: String, val label: String) {
    SANS("sans", "Sans"),
    SERIF("serif", "Serif"),
    MONO("mono", "Mono");

    companion object {
        fun fromKey(raw: String?): DocFontFamily =
            entries.firstOrNull { it.key == raw } ?: SANS
    }
}

data class ParagraphFormat(
    val align: ParagraphAlignment = ParagraphAlignment.START,
    val lineSpacingMultiplier: Float = 1.35f,
    val spaceAfterDp: Int = 6,
    val indentLevel: Int = 0, // 0..4
    val headingLevel: Int = 1, // 1..3 for HEADING blocks
    val fontFamily: DocFontFamily = DocFontFamily.SANS,
    val fontSizeSp: Int? = null,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("align", align.key)
        put("lineSpacing", lineSpacingMultiplier.toDouble())
        put("spaceAfter", spaceAfterDp)
        put("indent", indentLevel.coerceIn(0, 4))
        put("headingLevel", headingLevel.coerceIn(1, 3))
        put("fontFamily", fontFamily.key)
        fontSizeSp?.let { put("fontSizeSp", it.coerceIn(12, 32)) }
    }

    companion object {
        fun fromJson(obj: JSONObject?): ParagraphFormat {
            if (obj == null) return ParagraphFormat()
            return ParagraphFormat(
                align = ParagraphAlignment.fromKey(obj.optString("align")),
                lineSpacingMultiplier = obj.optDouble("lineSpacing", 1.35).toFloat().coerceIn(1.0f, 2.2f),
                spaceAfterDp = obj.optInt("spaceAfter", 6).coerceIn(0, 32),
                indentLevel = obj.optInt("indent", 0).coerceIn(0, 4),
                headingLevel = obj.optInt("headingLevel", 1).coerceIn(1, 3),
                fontFamily = DocFontFamily.fromKey(obj.optString("fontFamily")),
                fontSizeSp = if (obj.has("fontSizeSp")) obj.optInt("fontSizeSp").coerceIn(12, 32) else null,
            )
        }
    }
}

data class NoteDocumentStyle(
    val defaultFontFamily: DocFontFamily = DocFontFamily.SANS,
    val defaultFontSizeSp: Int = 16,
    val defaultLineSpacing: Float = 1.4f,
    val paragraphSpacingDp: Int = 8,
    val docDirection: String = "auto", // auto | ltr | rtl
) {
    fun toJsonString(): String = JSONObject().apply {
        put("fontFamily", defaultFontFamily.key)
        put("fontSizeSp", defaultFontSizeSp.coerceIn(13, 24))
        put("lineSpacing", defaultLineSpacing.toDouble())
        put("paragraphSpacingDp", paragraphSpacingDp.coerceIn(2, 24))
        put("docDirection", docDirection)
    }.toString()

    companion object {
        fun fromJson(raw: String?): NoteDocumentStyle = runCatching {
            val obj = JSONObject(raw.orEmpty().ifBlank { "{}" })
            NoteDocumentStyle(
                defaultFontFamily = DocFontFamily.fromKey(obj.optString("fontFamily")),
                defaultFontSizeSp = obj.optInt("fontSizeSp", 16).coerceIn(13, 24),
                defaultLineSpacing = obj.optDouble("lineSpacing", 1.4).toFloat().coerceIn(1.1f, 2.2f),
                paragraphSpacingDp = obj.optInt("paragraphSpacingDp", 8).coerceIn(2, 24),
                docDirection = obj.optString("docDirection", "auto"),
            )
        }.getOrDefault(NoteDocumentStyle())
    }
}

enum class InlineFormatAction {
    BOLD, ITALIC, UNDERLINE, STRIKETHROUGH
}

/**
 * Pure, unit-tested span manipulation engine:
 * - Toggles inline formatting over arbitrary selections without clobbering sibling styles.
 * - Adjusts/shifts/trims spans accurately when text is inserted or deleted.
 * - Builds Compose AnnotatedString cleanly with Light/Dark theme awareness.
 */
object RichTextSpanEngine {
    fun encodeSpans(spans: List<RichSpan>): JSONArray = JSONArray().apply {
        normalize(spans, Int.MAX_VALUE).forEach { put(it.toJson()) }
    }

    fun decodeSpans(arr: JSONArray?): List<RichSpan> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                RichSpan.fromJson(obj)?.let(::add)
            }
        }
    }

    fun normalize(spans: List<RichSpan>, textLength: Int): List<RichSpan> {
        if (textLength <= 0) return emptyList()
        val clamped = spans.mapNotNull { s ->
            val a = s.start.coerceIn(0, textLength)
            val b = s.end.coerceIn(0, textLength)
            if (b > a && s.hasAnyStyle()) s.copy(start = a, end = b) else null
        }.sortedWith(compareBy<RichSpan> { it.start }.thenBy { it.end })

        // Split on all boundary points so output spans are strictly disjoint & cleanly mergeable
        val points = clamped.flatMap { listOf(it.start, it.end) }.distinct().sorted()
        if (points.size < 2) return emptyList()

        val merged = mutableListOf<RichSpan>()
        for (i in 0 until points.size - 1) {
            val segStart = points[i]
            val segEnd = points[i + 1]
            if (segEnd <= segStart) continue
            val covering = clamped.filter { it.start <= segStart && it.end >= segEnd }
            if (covering.isEmpty()) continue
            val combined = RichSpan(
                start = segStart,
                end = segEnd,
                bold = covering.any { it.bold },
                italic = covering.any { it.italic },
                underline = covering.any { it.underline },
                strikethrough = covering.any { it.strikethrough },
                fontSizeSp = covering.lastOrNull { it.fontSizeSp != null }?.fontSizeSp,
                colorKey = covering.lastOrNull { !it.colorKey.isNullOrBlank() }?.colorKey,
                highlightKey = covering.lastOrNull { !it.highlightKey.isNullOrBlank() }?.highlightKey,
                linkUrl = covering.lastOrNull { !it.linkUrl.isNullOrBlank() }?.linkUrl,
            )
            if (!combined.hasAnyStyle()) continue
            val prev = merged.lastOrNull()
            if (prev != null && prev.end == combined.start && hasSameStyle(prev, combined)) {
                merged[merged.lastIndex] = prev.copy(end = combined.end)
            } else {
                merged += combined
            }
        }
        return merged
    }

    private fun hasSameStyle(a: RichSpan, b: RichSpan): Boolean =
        a.bold == b.bold &&
            a.italic == b.italic &&
            a.underline == b.underline &&
            a.strikethrough == b.strikethrough &&
            a.fontSizeSp == b.fontSizeSp &&
            a.colorKey == b.colorKey &&
            a.highlightKey == b.highlightKey &&
            a.linkUrl == b.linkUrl

    fun isFullyFormatted(spans: List<RichSpan>, selStart: Int, selEnd: Int, action: InlineFormatAction): Boolean {
        val a = minOf(selStart, selEnd)
        val b = maxOf(selStart, selEnd)
        if (b <= a) return false
        val norm = normalize(spans, maxOf(b, spans.maxOfOrNull { it.end } ?: 0))
        var covered = a
        for (s in norm) {
            if (s.end <= covered) continue
            if (s.start > covered) return false
            val matches = when (action) {
                InlineFormatAction.BOLD -> s.bold
                InlineFormatAction.ITALIC -> s.italic
                InlineFormatAction.UNDERLINE -> s.underline
                InlineFormatAction.STRIKETHROUGH -> s.strikethrough
            }
            if (!matches) return false
            covered = minOf(b, s.end)
            if (covered >= b) return true
        }
        return covered >= b
    }

    fun toggleInlineStyle(
        spans: List<RichSpan>,
        textLength: Int,
        selStart: Int,
        selEnd: Int,
        action: InlineFormatAction,
    ): List<RichSpan> {
        val a = minOf(selStart, selEnd).coerceIn(0, textLength)
        val b = maxOf(selStart, selEnd).coerceIn(0, textLength)
        if (b <= a) return normalize(spans, textLength)

        val turnOff = isFullyFormatted(spans, a, b, action)
        return transformRange(spans, textLength, a, b) { seg ->
            when (action) {
                InlineFormatAction.BOLD -> seg.copy(bold = !turnOff)
                InlineFormatAction.ITALIC -> seg.copy(italic = !turnOff)
                InlineFormatAction.UNDERLINE -> seg.copy(underline = !turnOff)
                InlineFormatAction.STRIKETHROUGH -> seg.copy(strikethrough = !turnOff)
            }
        }
    }

    fun applyColor(
        spans: List<RichSpan>,
        textLength: Int,
        selStart: Int,
        selEnd: Int,
        colorKey: String?,
    ): List<RichSpan> = transformRange(spans, textLength, selStart, selEnd) {
        it.copy(colorKey = colorKey?.takeIf { k -> k != "default" && k.isNotBlank() })
    }

    fun applyHighlight(
        spans: List<RichSpan>,
        textLength: Int,
        selStart: Int,
        selEnd: Int,
        highlightKey: String?,
    ): List<RichSpan> = transformRange(spans, textLength, selStart, selEnd) {
        it.copy(highlightKey = highlightKey?.takeIf { k -> k != "none" && k.isNotBlank() })
    }

    fun applyFontSize(
        spans: List<RichSpan>,
        textLength: Int,
        selStart: Int,
        selEnd: Int,
        sizeSp: Int?,
    ): List<RichSpan> = transformRange(spans, textLength, selStart, selEnd) {
        it.copy(fontSizeSp = sizeSp?.coerceIn(12, 32))
    }

    fun applyLink(
        spans: List<RichSpan>,
        textLength: Int,
        selStart: Int,
        selEnd: Int,
        url: String?,
    ): List<RichSpan> = transformRange(spans, textLength, selStart, selEnd) {
        val cleaned = url?.trim()?.takeIf { it.isNotBlank() }
        it.copy(linkUrl = cleaned, underline = if (cleaned != null) true else it.underline)
    }

    fun clearFormatting(
        spans: List<RichSpan>,
        textLength: Int,
        selStart: Int,
        selEnd: Int,
    ): List<RichSpan> = transformRange(spans, textLength, selStart, selEnd) {
        RichSpan(start = it.start, end = it.end)
    }

    private fun transformRange(
        spans: List<RichSpan>,
        textLength: Int,
        selStart: Int,
        selEnd: Int,
        transform: (RichSpan) -> RichSpan,
    ): List<RichSpan> {
        val a = minOf(selStart, selEnd).coerceIn(0, textLength)
        val b = maxOf(selStart, selEnd).coerceIn(0, textLength)
        if (b <= a) return normalize(spans, textLength)

        val base = normalize(spans, textLength)
        val points = (base.flatMap { listOf(it.start, it.end) } + listOf(a, b)).distinct().sorted()
        val out = mutableListOf<RichSpan>()
        for (i in 0 until points.size - 1) {
            val segStart = points[i]
            val segEnd = points[i + 1]
            if (segEnd <= segStart) continue
            val existing = base.firstOrNull { it.start <= segStart && it.end >= segEnd }
                ?: RichSpan(start = segStart, end = segEnd)
            val slice = existing.copy(start = segStart, end = segEnd)
            val updated = if (segStart >= a && segEnd <= b) transform(slice) else slice
            if (updated.hasAnyStyle()) out += updated
        }
        return normalize(out, textLength)
    }

    /**
     * Shifts existing spans when plain text changes from [oldText] to [newText].
     * Uses common prefix/suffix diffing so insertions/deletions mid-paragraph preserve formatting.
     */
    fun shiftSpansForTextEdit(oldText: String, newText: String, spans: List<RichSpan>): List<RichSpan> {
        if (oldText == newText || spans.isEmpty()) return normalize(spans, newText.length)
        var prefix = 0
        val minLen = minOf(oldText.length, newText.length)
        while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++

        var suffix = 0
        while (
            suffix < (minLen - prefix) &&
            oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
        ) suffix++

        val oldEditEnd = oldText.length - suffix
        val delta = newText.length - oldText.length

        val adjusted = spans.mapNotNull { s ->
            val newStart = when {
                s.start <= prefix -> s.start
                s.start >= oldEditEnd -> s.start + delta
                else -> prefix
            }
            val newEnd = when {
                s.end <= prefix -> s.end
                s.end >= oldEditEnd -> s.end + delta
                else -> if (delta > 0) (newText.length - suffix) else prefix
            }
            if (newEnd > newStart) s.copy(start = newStart, end = newEnd) else null
        }
        return normalize(adjusted, newText.length)
    }

    fun toAnnotatedString(
        text: String,
        spans: List<RichSpan>,
        isDark: Boolean,
        defaultFontFamily: FontFamily? = null,
    ): AnnotatedString {
        if (text.isEmpty() || spans.isEmpty()) return AnnotatedString(text)
        return AnnotatedString.Builder(text).apply {
            normalize(spans, text.length).forEach { s ->
                val decorations = buildList {
                    if (s.underline || !s.linkUrl.isNullOrBlank()) add(TextDecoration.Underline)
                    if (s.strikethrough) add(TextDecoration.LineThrough)
                }
                val textDec = if (decorations.isEmpty()) null else TextDecoration.combine(decorations)
                val fg = RichColorPalette.fromKey(s.colorKey)?.color(isDark)
                    ?: if (!s.linkUrl.isNullOrBlank()) RichColorPalette.BLUE.color(isDark) else Color.Unspecified
                val bg = RichHighlightPalette.fromKey(s.highlightKey)?.color(isDark) ?: Color.Unspecified
                addStyle(
                    style = SpanStyle(
                        fontWeight = if (s.bold) FontWeight.Bold else null,
                        fontStyle = if (s.italic) FontStyle.Italic else null,
                        textDecoration = textDec,
                        color = fg,
                        background = bg,
                        fontSize = s.fontSizeSp?.sp ?: androidx.compose.ui.unit.TextUnit.Unspecified,
                        fontFamily = defaultFontFamily,
                    ),
                    start = s.start,
                    end = s.end,
                )
            }
        }.toAnnotatedString()
    }
}

/**
 * Pure Kotlin Undo/Redo history stack for the document editor.
 * Deduplicates consecutive identical snapshots and bounds memory usage.
 */
data class EditorSnapshot(
    val title: String,
    val category: String,
    val docStyleJson: String,
    val blocks: List<NoteBlockDraft>,
)

class EditorHistoryStack(private val maxEntries: Int = 60) {
    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoDepth: Int get() = undoStack.size
    val redoDepth: Int get() = redoStack.size

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    fun recordBeforeChange(previous: EditorSnapshot, next: EditorSnapshot) {
        if (previous == next) return
        if (undoStack.lastOrNull() != previous) {
            undoStack.addLast(previous)
            while (undoStack.size > maxEntries) undoStack.removeFirst()
        }
        redoStack.clear()
    }

    fun undo(current: EditorSnapshot): EditorSnapshot? {
        val prev = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(current)
        while (redoStack.size > maxEntries) redoStack.removeFirst()
        return prev
    }

    fun redo(current: EditorSnapshot): EditorSnapshot? {
        val next = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(current)
        while (undoStack.size > maxEntries) undoStack.removeFirst()
        return next
    }
}

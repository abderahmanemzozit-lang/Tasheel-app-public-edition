package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.rounded.FormatIndentIncrease
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatClear
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.StrikethroughS
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.entitlement.EntitlementState
import com.example.data.local.db.DocFontFamily
import com.example.data.local.db.InlineFormatAction
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.ParagraphAlignment
import com.example.data.local.db.ParagraphFormat
import com.example.data.local.db.RichColorPalette
import com.example.data.local.db.RichHighlightPalette
import com.example.data.local.db.RichTextSpanEngine
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelThemeTokens

/**
 * Contextual formatting & block-insertion toolbar for the native document editor.
 * - Shows inline rich-text controls when text is selected inside a paragraph.
 * - Shows paragraph alignment/indent/font controls when a text block is focused.
 * - Shows block insertion strip otherwise (or toggled via "+").
 */
@Composable
fun EditorContextualToolbar(
    focusedBlock: NoteBlockDraft?,
    hasTextSelection: Boolean,
    selectionStart: Int,
    selectionEnd: Int,
    entitlement: EntitlementState,
    onToggleInline: (InlineFormatAction) -> Unit,
    onApplyColor: (String?) -> Unit,
    onApplyHighlight: (String?) -> Unit,
    onClearInline: () -> Unit,
    onUpdateParagraphFormat: (ParagraphFormat) -> Unit,
    onInsertBlock: (NoteBlockType) -> Unit,
    onShowPlusBlockNotice: (NoteBlockType) -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    var showInsertRow by remember { mutableStateOf(true) }
    var showColorsRow by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().background(palette.glassFillStrong)) {
        HorizontalDivider(color = palette.border, thickness = 1.dp)

        // Contextual Inline Text Formatting Row when text is selected
        if (hasTextSelection && focusedBlock != null) {
            val spans = focusedBlock.getRichSpans()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                FormatIconToggle(
                    icon = Icons.Rounded.FormatBold,
                    contentDesc = "Bold",
                    active = RichTextSpanEngine.isFullyFormatted(spans, selectionStart, selectionEnd, InlineFormatAction.BOLD),
                    onClick = { onToggleInline(InlineFormatAction.BOLD) },
                    testTag = "fmt_bold",
                )
                FormatIconToggle(
                    icon = Icons.Rounded.FormatItalic,
                    contentDesc = "Italic",
                    active = RichTextSpanEngine.isFullyFormatted(spans, selectionStart, selectionEnd, InlineFormatAction.ITALIC),
                    onClick = { onToggleInline(InlineFormatAction.ITALIC) },
                    testTag = "fmt_italic",
                )
                FormatIconToggle(
                    icon = Icons.Rounded.FormatUnderlined,
                    contentDesc = "Underline",
                    active = RichTextSpanEngine.isFullyFormatted(spans, selectionStart, selectionEnd, InlineFormatAction.UNDERLINE),
                    onClick = { onToggleInline(InlineFormatAction.UNDERLINE) },
                    testTag = "fmt_underline",
                )
                FormatIconToggle(
                    icon = Icons.Rounded.StrikethroughS,
                    contentDesc = "Strikethrough",
                    active = RichTextSpanEngine.isFullyFormatted(spans, selectionStart, selectionEnd, InlineFormatAction.STRIKETHROUGH),
                    onClick = { onToggleInline(InlineFormatAction.STRIKETHROUGH) },
                    testTag = "fmt_strike",
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (showColorsRow) palette.surfaceSecondary else palette.background)
                        .clickable { showColorsRow = !showColorsRow }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "A",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (showColorsRow) palette.textPrimary else palette.textSecondary,
                    )
                }
                FormatIconToggle(
                    icon = Icons.Rounded.FormatClear,
                    contentDesc = "Clear formatting",
                    active = false,
                    onClick = onClearInline,
                    testTag = "fmt_clear",
                )
            }

            if (showColorsRow) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Ink", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    RichColorPalette.entries.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(swatch.color(palette.isDark))
                                .clickable { onApplyColor(swatch.key) },
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("HL", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    RichHighlightPalette.entries.forEach { hl ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (hl == RichHighlightPalette.NONE) palette.surfaceSecondary else hl.color(palette.isDark))
                                .clickable { onApplyHighlight(hl.key) },
                        )
                    }
                }
            }
        } else if (focusedBlock != null && focusedBlock.type in setOf(NoteBlockType.TEXT, NoteBlockType.HEADING, NoteBlockType.BULLET, NoteBlockType.NUMBERED, NoteBlockType.QUOTE, NoteBlockType.CHECKLIST)) {
            // Paragraph-level quick controls
            val fmt = focusedBlock.getParagraphFormat()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(onClick = { showInsertRow = !showInsertRow }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Insert block", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                }
                FormatIconToggle(
                    icon = Icons.AutoMirrored.Rounded.FormatAlignLeft,
                    contentDesc = "Align start",
                    active = fmt.align == ParagraphAlignment.START,
                    onClick = { onUpdateParagraphFormat(fmt.copy(align = ParagraphAlignment.START)) },
                    testTag = "para_align_start",
                )
                FormatIconToggle(
                    icon = Icons.Rounded.FormatAlignCenter,
                    contentDesc = "Align center",
                    active = fmt.align == ParagraphAlignment.CENTER,
                    onClick = { onUpdateParagraphFormat(fmt.copy(align = ParagraphAlignment.CENTER)) },
                    testTag = "para_align_center",
                )
                FormatIconToggle(
                    icon = Icons.AutoMirrored.Rounded.FormatAlignRight,
                    contentDesc = "Align end",
                    active = fmt.align == ParagraphAlignment.END,
                    onClick = { onUpdateParagraphFormat(fmt.copy(align = ParagraphAlignment.END)) },
                    testTag = "para_align_end",
                )
                FormatIconToggle(
                    icon = Icons.AutoMirrored.Rounded.FormatIndentDecrease,
                    contentDesc = "Outdent",
                    active = false,
                    onClick = { onUpdateParagraphFormat(fmt.copy(indentLevel = (fmt.indentLevel - 1).coerceAtLeast(0))) },
                    testTag = "para_outdent",
                )
                FormatIconToggle(
                    icon = Icons.AutoMirrored.Rounded.FormatIndentIncrease,
                    contentDesc = "Indent",
                    active = false,
                    onClick = { onUpdateParagraphFormat(fmt.copy(indentLevel = (fmt.indentLevel + 1).coerceAtMost(4))) },
                    testTag = "para_indent",
                )
                if (focusedBlock.type == NoteBlockType.HEADING) {
                    listOf(1, 2, 3).forEach { lvl ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (fmt.headingLevel == lvl) palette.surfaceSecondary else palette.background)
                                .clickable { onUpdateParagraphFormat(fmt.copy(headingLevel = lvl)) }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "H$lvl",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (fmt.headingLevel == lvl) FontWeight.Bold else FontWeight.Normal,
                                color = if (fmt.headingLevel == lvl) palette.textPrimary else palette.textMuted,
                            )
                        }
                    }
                }
                DocFontFamily.entries.forEach { fam ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (fmt.fontFamily == fam) palette.surfaceSecondary else palette.background)
                            .clickable { onUpdateParagraphFormat(fmt.copy(fontFamily = fam)) }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = fam.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (fmt.fontFamily == fam) palette.textPrimary else palette.textMuted,
                            fontWeight = if (fmt.fontFamily == fam) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }

        // Block insertion strip
        if (showInsertRow || !hasTextSelection) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NoteBlockType.entries.forEach { blockType ->
                    val allowed = entitlement.canAddBlockType(blockType)
                    AssistChip(
                        onClick = {
                            if (!allowed) onShowPlusBlockNotice(blockType)
                            else onInsertBlock(blockType)
                        },
                        label = {
                            Text(blockType.key.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall)
                        },
                        shape = RoundedCornerShape(TasheelRadius.compact),
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = palette.surfaceSecondary,
                            labelColor = if (allowed) palette.textPrimary else palette.textMuted,
                        ),
                        border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = palette.border),
                        leadingIcon = if (!allowed) {
                            { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(13.dp), tint = palette.textMuted) }
                        } else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatIconToggle(
    icon: ImageVector,
    contentDesc: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = TasheelThemeTokens.palette
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) palette.surfaceSecondary else palette.background)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (active) palette.textPrimary else palette.textSecondary,
            modifier = Modifier.size(18.dp),
        )
    }
}

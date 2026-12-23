package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entitlement.EntitlementState
import com.example.data.entitlement.PlusFeature
import com.example.data.local.db.ChartDataPoint
import com.example.data.local.db.ChartKind
import com.example.data.local.db.DocFontFamily
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.NoteDocumentStyle
import com.example.data.local.db.NoteTableData
import com.example.data.local.db.ParagraphAlignment
import com.example.data.local.db.RichTextSpanEngine
import com.example.data.repository.ProgressAnalytics
import com.example.ui.components.TasheelChartCanvas
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun NoteBlockCard(
    block: NoteBlockDraft,
    index: Int,
    totalCount: Int,
    isFocused: Boolean,
    docStyle: NoteDocumentStyle,
    analytics: ProgressAnalytics,
    entitlement: EntitlementState,
    selectionForBlock: TextRange?,
    onFocus: () -> Unit,
    onSelectionChange: (TextRange) -> Unit,
    onUpdate: (NoteBlockDraft) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    onRequirePlus: (PlusFeature) -> Unit,
) {
    val context = LocalContext.current
    val palette = TasheelThemeTokens.palette
    val readOnlyPlus = block.type.requiresPlus && !entitlement.isPlusActive
    val fmt = block.getParagraphFormat()
    var showBlockMenu by remember { mutableStateOf(false) }

    val baseFontFamily = when (if (fmt.fontFamily == DocFontFamily.SANS && docStyle.defaultFontFamily != DocFontFamily.SANS) docStyle.defaultFontFamily else fmt.fontFamily) {
        DocFontFamily.SERIF -> FontFamily.Serif
        DocFontFamily.MONO -> FontFamily.Monospace
        DocFontFamily.SANS -> MaterialTheme.typography.bodyLarge.fontFamily
    }
    val textAlign = when (fmt.align) {
        ParagraphAlignment.CENTER -> TextAlign.Center
        ParagraphAlignment.END -> TextAlign.End
        ParagraphAlignment.JUSTIFY -> TextAlign.Justify
        ParagraphAlignment.START -> TextAlign.Start
    }
    val indentDp = (fmt.indentLevel * 18).dp
    val bottomGap = (if (fmt.spaceAfterDp > 6) fmt.spaceAfterDp else docStyle.paragraphSpacingDp).dp

    // Continuous-document styling: clean borderless blocks when idle; subtle hairline highlight when focused
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TasheelRadius.compact))
            .background(if (isFocused) palette.surfaceSecondary.copy(alpha = 0.55f) else palette.background)
            .clickable(onClick = onFocus)
            .padding(start = indentDp + 4.dp, end = 4.dp, top = 2.dp, bottom = bottomGap),
    ) {
        if (isFocused) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = block.type.key.replaceFirstChar(Char::uppercase) + if (readOnlyPlus) stringResource(R.string.notes_read_only_suffix) else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onMoveUp, enabled = index > 0) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = stringResource(R.string.notes_cd_move_up), modifier = Modifier.size(16.dp), tint = palette.textSecondary)
                    }
                    IconButton(onClick = onMoveDown, enabled = index < totalCount - 1) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = stringResource(R.string.notes_cd_move_down), modifier = Modifier.size(16.dp), tint = palette.textSecondary)
                    }
                    Box {
                        IconButton(onClick = { showBlockMenu = true }) {
                            Icon(Icons.Rounded.MoreHoriz, contentDescription = stringResource(R.string.nav_more), modifier = Modifier.size(16.dp), tint = palette.textSecondary)
                        }
                        DropdownMenu(expanded = showBlockMenu, onDismissRequest = { showBlockMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.cd_delete)) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                onClick = { showBlockMenu = false; onDelete() },
                            )
                        }
                    }
                }
            }
        }

        when (block.type) {
            NoteBlockType.DIVIDER -> HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 10.dp))

            NoteBlockType.HEADING -> {
                val headingSp = when (fmt.headingLevel) {
                    1 -> 24
                    2 -> 20
                    else -> 17
                }
                RichTextBlockField(
                    block = block,
                    placeholder = stringResource(R.string.block_heading_hint),
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = (fmt.fontSizeSp ?: headingSp).sp,
                        fontFamily = baseFontFamily,
                        textAlign = textAlign,
                        lineHeight = ((fmt.fontSizeSp ?: headingSp) * fmt.lineSpacingMultiplier).sp,
                    ),
                    isDark = palette.isDark,
                    fontFamily = baseFontFamily,
                    selectionOverride = selectionForBlock,
                    onFocus = onFocus,
                    onSelectionChange = onSelectionChange,
                    onUpdate = onUpdate,
                )
            }

            NoteBlockType.TEXT -> {
                val baseSp = fmt.fontSizeSp ?: docStyle.defaultFontSizeSp
                RichTextBlockField(
                    block = block,
                    placeholder = stringResource(R.string.block_text_hint),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = palette.textPrimary,
                        fontSize = baseSp.sp,
                        fontFamily = baseFontFamily,
                        textAlign = textAlign,
                        lineHeight = (baseSp * maxOf(fmt.lineSpacingMultiplier, docStyle.defaultLineSpacing - 0.1f)).sp,
                    ),
                    isDark = palette.isDark,
                    fontFamily = baseFontFamily,
                    selectionOverride = selectionForBlock,
                    onFocus = onFocus,
                    onSelectionChange = onSelectionChange,
                    onUpdate = onUpdate,
                )
            }

            NoteBlockType.BULLET, NoteBlockType.NUMBERED -> {
                val baseSp = fmt.fontSizeSp ?: docStyle.defaultFontSizeSp
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (block.type == NoteBlockType.BULLET) "•" else "${index + 1}.",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(end = 8.dp, top = 2.dp),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        RichTextBlockField(
                            block = block,
                            placeholder = stringResource(R.string.block_list_hint),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = palette.textPrimary,
                                fontSize = baseSp.sp,
                                fontFamily = baseFontFamily,
                                textAlign = textAlign,
                                lineHeight = (baseSp * fmt.lineSpacingMultiplier).sp,
                            ),
                            isDark = palette.isDark,
                            fontFamily = baseFontFamily,
                            selectionOverride = selectionForBlock,
                            onFocus = onFocus,
                            onSelectionChange = onSelectionChange,
                            onUpdate = onUpdate,
                        )
                    }
                }
            }

            NoteBlockType.CHECKLIST -> {
                val checked = block.isChecked()
                val baseSp = fmt.fontSizeSp ?: docStyle.defaultFontSizeSp
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = { onFocus(); onUpdate(block.withChecked(!checked)) }) {
                        Icon(
                            if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = stringResource(R.string.cd_toggle_checklist),
                            tint = if (checked) palette.textPrimary else palette.textMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(modifier = Modifier.weight(1f).padding(top = 12.dp)) {
                        RichTextBlockField(
                            block = block,
                            placeholder = stringResource(R.string.block_checklist_hint),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = if (checked) palette.textMuted else palette.textPrimary,
                                fontSize = baseSp.sp,
                                fontFamily = baseFontFamily,
                                textAlign = textAlign,
                                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            isDark = palette.isDark,
                            fontFamily = baseFontFamily,
                            selectionOverride = selectionForBlock,
                            onFocus = onFocus,
                            onSelectionChange = onSelectionChange,
                            onUpdate = onUpdate,
                        )
                    }
                }
            }

            NoteBlockType.QUOTE -> {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(40.dp)
                            .background(palette.accent, RoundedCornerShape(2.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        RichTextBlockField(
                            block = block,
                            placeholder = stringResource(R.string.block_quote_hint),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = palette.textSecondary,
                                fontStyle = FontStyle.Italic,
                                fontFamily = baseFontFamily,
                                textAlign = textAlign,
                            ),
                            isDark = palette.isDark,
                            fontFamily = baseFontFamily,
                            selectionOverride = selectionForBlock,
                            onFocus = onFocus,
                            onSelectionChange = onSelectionChange,
                            onUpdate = onUpdate,
                        )
                    }
                }
            }

            NoteBlockType.CODE -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(TasheelRadius.compact))
                        .background(palette.surfaceSecondary)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isFocused) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf("plain", "kotlin", "json", "sql", "python").forEach { lang ->
                                FilterChip(
                                    selected = block.getCodeLanguage() == lang,
                                    onClick = { onUpdate(block.withCodeLanguage(lang)) },
                                    label = { Text(lang, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                    } else {
                        Text(block.getCodeLanguage(), style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    }
                    BasicTextField(
                        value = block.content,
                        onValueChange = { onUpdate(block.copy(content = it)) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            color = palette.textPrimary,
                            lineHeight = 20.sp,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) onFocus() },
                        decorationBox = { inner ->
                            if (block.content.isEmpty()) Text("// code...", fontFamily = FontFamily.Monospace, color = palette.textMuted)
                            inner()
                        },
                    )
                }
            }

            NoteBlockType.LINK -> {
                val url = block.getUrl()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = block.content,
                        onValueChange = { onUpdate(block.copy(content = it)) },
                        label = { Text(stringResource(R.string.link_label_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) onFocus() },
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { onUpdate(block.withUrl(it)) },
                        label = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) onFocus() },
                    )
                    if (url.startsWith("https://") || url.startsWith("http://")) {
                        OutlinedButton(onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_open_link))
                        }
                    }
                }
            }

            NoteBlockType.IMAGE -> {
                ImageBlockContent(
                    block = block,
                    isFocused = isFocused,
                    onPickImage = onPickImage,
                    onUpdate = onUpdate,
                )
            }

            NoteBlockType.FILE -> {
                val uri = block.getUri()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (uri.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = palette.textPrimary)
                            Text(block.getFileName(), style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.parse(uri), block.getMimeType())
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(intent)
                                }
                            }) { Text(stringResource(R.string.action_open)) }
                        }
                    }
                    if (!readOnlyPlus) {
                        OutlinedButton(onClick = onPickFile) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_attach_file))
                        }
                    }
                    Text(
                        text = stringResource(R.string.note_local_storage_notice),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                    )
                }
            }

            NoteBlockType.TABLE -> {
                TableBlockContent(
                    block = block,
                    isFocused = isFocused,
                    entitlement = entitlement,
                    onUpdate = onUpdate,
                    onRequirePlus = onRequirePlus,
                )
            }

            NoteBlockType.CHART -> {
                val chart = block.toChartData()
                val resolvedPoints = when (chart.dataSource) {
                    "tasks_weekly" -> analytics.weeklyTasksSeries.map { ChartDataPoint(it.dayLabel, it.value.toFloat()) }
                    "focus_weekly" -> analytics.weeklyFocusSeries.map { ChartDataPoint(it.dayLabel, it.value.toFloat()) }
                    else -> chart.points
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = chart.title,
                        onValueChange = { if (!readOnlyPlus) onUpdate(block.copy(payloadJson = chart.copy(title = it).toJsonString())) },
                        enabled = !readOnlyPlus,
                        label = { Text(stringResource(R.string.chart_title_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) onFocus() },
                    )
                    if (!readOnlyPlus && isFocused) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ChartKind.entries.forEach { k ->
                                FilterChip(
                                    selected = chart.kind == k,
                                    onClick = { onUpdate(block.copy(payloadJson = chart.copy(kind = k).toJsonString())) },
                                    label = { Text(k.key.uppercase()) },
                                )
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("custom" to "Custom", "tasks_weekly" to "Tasks", "focus_weekly" to "Focus").forEach { (src, lbl) ->
                                FilterChip(
                                    selected = chart.dataSource == src,
                                    onClick = { onUpdate(block.copy(payloadJson = chart.copy(dataSource = src).toJsonString())) },
                                    label = { Text(lbl) },
                                )
                            }
                        }
                    }
                    TasheelChartCanvas(kind = chart.kind, points = resolvedPoints)
                    if (!readOnlyPlus && isFocused && chart.dataSource == "custom") {
                        chart.points.forEachIndexed { pIdx, pt ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = pt.label,
                                    onValueChange = { lbl ->
                                        val updated = chart.points.toMutableList().apply { set(pIdx, pt.copy(label = lbl)) }
                                        onUpdate(block.copy(payloadJson = chart.copy(points = updated).toJsonString()))
                                    },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = pt.value.toInt().toString(),
                                    onValueChange = { v ->
                                        val num = v.filter(Char::isDigit).toFloatOrNull() ?: 0f
                                        val updated = chart.points.toMutableList().apply { set(pIdx, pt.copy(value = num)) }
                                        onUpdate(block.copy(payloadJson = chart.copy(points = updated).toJsonString()))
                                    },
                                    singleLine = true,
                                    modifier = Modifier.width(80.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RichTextBlockField(
    block: NoteBlockDraft,
    placeholder: String,
    textStyle: androidx.compose.ui.text.TextStyle,
    isDark: Boolean,
    fontFamily: FontFamily?,
    selectionOverride: TextRange?,
    onFocus: () -> Unit,
    onSelectionChange: (TextRange) -> Unit,
    onUpdate: (NoteBlockDraft) -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    val spans = remember(block.payloadJson) { block.getRichSpans() }
    val annotated = remember(block.content, spans, isDark, fontFamily) {
        RichTextSpanEngine.toAnnotatedString(block.content, spans, isDark, fontFamily)
    }

    var fieldSelection by remember(block.id) { mutableStateOf(TextRange(block.content.length)) }
    LaunchedEffect(selectionOverride) {
        if (selectionOverride != null) fieldSelection = selectionOverride
    }
    val safeSel = TextRange(
        fieldSelection.start.coerceIn(0, block.content.length),
        fieldSelection.end.coerceIn(0, block.content.length),
    )

    BasicTextField(
        value = TextFieldValue(annotatedString = annotated, selection = safeSel),
        onValueChange = { next ->
            fieldSelection = next.selection
            onSelectionChange(next.selection)
            if (next.text != block.content) {
                onUpdate(block.withTextPreservingSpans(next.text))
            }
        },
        textStyle = textStyle,
        cursorBrush = SolidColor(palette.accent),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .onFocusChanged { if (it.isFocused) onFocus() },
        decorationBox = { inner ->
            if (block.content.isEmpty()) {
                Text(placeholder, style = textStyle.copy(color = palette.textMuted))
            }
            inner()
        },
    )
}

@Composable
private fun ImageBlockContent(
    block: NoteBlockDraft,
    isFocused: Boolean,
    onPickImage: () -> Unit,
    onUpdate: (NoteBlockDraft) -> Unit,
) {
    val context = LocalContext.current
    val palette = TasheelThemeTokens.palette
    val uriStr = block.getUri()
    val widthFraction = block.getImageWidthFraction()
    var previewBmp by remember(uriStr) { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(uriStr) {
        if (uriStr.isBlank()) {
            previewBmp = null
            return@LaunchedEffect
        }
        previewBmp = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val bmp = previewBmp
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = block.getAltText().ifBlank { block.getFileName().ifBlank { "Document image" } },
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth(widthFraction)
                    .clip(RoundedCornerShape(TasheelRadius.compact)),
            )
        } else if (uriStr.isNotBlank()) {
            Text(
                text = block.getFileName().ifBlank { uriStr.takeLast(28) },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
        }

        if (isFocused || uriStr.isBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPickImage) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (uriStr.isBlank()) stringResource(R.string.action_pick_image) else stringResource(R.string.action_replace_image))
                }
                if (uriStr.isNotBlank()) {
                    OutlinedButton(onClick = { onUpdate(block.clearAttachment()) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.notes_remove_image))
                    }
                }
            }
            if (uriStr.isNotBlank()) {
                Text(
                    text = "${stringResource(R.string.notes_image_width)}: ${(widthFraction * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
                Slider(
                    value = widthFraction,
                    onValueChange = { onUpdate(block.withImageWidthFraction(it)) },
                    valueRange = 0.35f..1.0f,
                )
                OutlinedTextField(
                    value = block.getAltText(),
                    onValueChange = { onUpdate(block.withAltText(it)) },
                    label = { Text(stringResource(R.string.notes_image_alt_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = stringResource(R.string.note_local_storage_notice),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
            )
        }
    }
}

@Composable
private fun TableBlockContent(
    block: NoteBlockDraft,
    isFocused: Boolean,
    entitlement: EntitlementState,
    onUpdate: (NoteBlockDraft) -> Unit,
    onRequirePlus: (PlusFeature) -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    val clipboard = LocalClipboardManager.current
    val table = block.toTableData()
    val hasAdvanced = entitlement.hasFeature(PlusFeature.ADVANCED_TABLES)
    val maxCols = entitlement.maxTableCols()
    val maxRows = entitlement.maxTableRows()
    val scrollState = rememberScrollState()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(modifier = Modifier.horizontalScroll(scrollState)) {
            if (table.hasHeaderRow) {
                Row(
                    modifier = Modifier.background(palette.surfaceSecondary),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    table.headers.forEachIndexed { colIdx, h ->
                        val w = table.widthForColumn(colIdx).dp
                        val align = when (table.alignmentForColumn(colIdx)) {
                            ParagraphAlignment.CENTER -> TextAlign.Center
                            ParagraphAlignment.END -> TextAlign.End
                            else -> TextAlign.Start
                        }
                        BasicTextField(
                            value = h,
                            onValueChange = { next ->
                                val newHeaders = table.headers.toMutableList().apply { set(colIdx, next) }
                                onUpdate(block.copy(payloadJson = table.copy(headers = newHeaders).toJsonString()))
                            },
                            textStyle = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                textAlign = align,
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier
                                .width(w)
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                        )
                    }
                }
                HorizontalDivider(color = palette.borderStrong)
            }

            table.rows.forEachIndexed { rIdx, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    row.forEachIndexed { cIdx, cell ->
                        val w = table.widthForColumn(cIdx).dp
                        val align = when (table.alignmentForColumn(cIdx)) {
                            ParagraphAlignment.CENTER -> TextAlign.Center
                            ParagraphAlignment.END -> TextAlign.End
                            else -> TextAlign.Start
                        }
                        BasicTextField(
                            value = cell,
                            onValueChange = { next ->
                                val newRows = table.rows.mapIndexed { ri, r ->
                                    if (ri == rIdx) r.toMutableList().apply { set(cIdx, next) } else r
                                }
                                onUpdate(block.copy(payloadJson = table.copy(rows = newRows).toJsonString()))
                            },
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                color = palette.textPrimary,
                                textAlign = align,
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier
                                .width(w)
                                .padding(horizontal = 8.dp, vertical = 9.dp),
                            decorationBox = { inner ->
                                if (cell.isEmpty()) Text("—", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                inner()
                            },
                        )
                    }
                }
                HorizontalDivider(color = palette.border)
            }
        }

        if (isFocused) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(onClick = {
                    if (table.rows.size >= maxRows) onRequirePlus(PlusFeature.ADVANCED_TABLES)
                    else onUpdate(block.copy(payloadJson = table.addRow().toJsonString()))
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Text(stringResource(R.string.notes_table_row))
                }
                OutlinedButton(onClick = {
                    if (table.headers.size >= maxCols) onRequirePlus(PlusFeature.ADVANCED_TABLES)
                    else onUpdate(block.copy(payloadJson = table.addColumn().toJsonString()))
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Text(stringResource(R.string.notes_table_col))
                }
                if (table.rows.size > 1) {
                    OutlinedButton(onClick = {
                        onUpdate(block.copy(payloadJson = table.removeRow(table.rows.lastIndex).toJsonString()))
                    }) {
                        Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text(stringResource(R.string.notes_table_row))
                    }
                }
                if (table.headers.size > 1) {
                    OutlinedButton(onClick = {
                        onUpdate(block.copy(payloadJson = table.removeColumn(table.headers.lastIndex).toJsonString()))
                    }) {
                        Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text(stringResource(R.string.notes_table_col))
                    }
                }
                // Advanced table operations (Plus)
                OutlinedButton(onClick = {
                    if (!hasAdvanced) onRequirePlus(PlusFeature.ADVANCED_TABLES)
                    else onUpdate(block.copy(payloadJson = table.copy(hasHeaderRow = !table.hasHeaderRow).toJsonString()))
                }) { Text(if (table.hasHeaderRow) stringResource(R.string.notes_table_hide_header) else stringResource(R.string.notes_table_show_header)) }

                OutlinedButton(onClick = {
                    if (!hasAdvanced) onRequirePlus(PlusFeature.ADVANCED_TABLES)
                    else {
                        val nextAlign = when (table.alignmentForColumn(0)) {
                            ParagraphAlignment.START -> ParagraphAlignment.CENTER
                            ParagraphAlignment.CENTER -> ParagraphAlignment.END
                            else -> ParagraphAlignment.START
                        }
                        val nextAligns = List(table.headers.size) { nextAlign.key }
                        onUpdate(block.copy(payloadJson = table.copy(colAlignments = nextAligns).toJsonString()))
                    }
                }) { Text(stringResource(R.string.notes_table_align)) }

                OutlinedButton(onClick = {
                    if (!hasAdvanced) onRequirePlus(PlusFeature.ADVANCED_TABLES)
                    else {
                        val nextW = if (table.widthForColumn(0) >= 180) 112 else table.widthForColumn(0) + 28
                        val nextWidths = List(table.headers.size) { nextW }
                        onUpdate(block.copy(payloadJson = table.copy(colWidthsDp = nextWidths).toJsonString()))
                    }
                }) { Text(stringResource(R.string.notes_table_col_width)) }

                OutlinedButton(onClick = {
                    clipboard.setText(AnnotatedString(table.toTsv()))
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy TSV", modifier = Modifier.size(15.dp))
                }
                OutlinedButton(onClick = {
                    if (!hasAdvanced) {
                        onRequirePlus(PlusFeature.ADVANCED_TABLES)
                    } else {
                        val raw = clipboard.getText()?.text.orEmpty()
                        NoteTableData.fromTsv(raw)?.let { imported ->
                            onUpdate(block.copy(payloadJson = imported.toJsonString()))
                        }
                    }
                }) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste TSV", modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

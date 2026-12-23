package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.entitlement.EntitlementState
import com.example.data.entitlement.PlusFeature
import com.example.data.local.db.NoteBlockDraft
import com.example.data.notes.NotePdfExporter
import com.example.data.notes.PdfExportOptions
import com.example.data.notes.PdfOrientation
import com.example.data.notes.PdfPaperSize
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelThemeTokens
import kotlinx.coroutines.launch
import java.io.File

/**
 * V1 PDF Export sheet (PDF ONLY — no DOCX).
 * Free users get basic A4 portrait PDF export with share & preview.
 * Plus unlocks custom paper size, orientation, margins, headers, footers, and page numbering toggles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfExportSheet(
    noteId: String,
    title: String,
    blocks: List<NoteBlockDraft>,
    entitlement: EntitlementState,
    isArabic: Boolean,
    onRequirePlus: (PlusFeature) -> Unit,
    onExported: (isAdvanced: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = TasheelThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val canCustomize = entitlement.hasFeature(PlusFeature.ADVANCED_PDF_EXPORT)

    var options by remember { mutableStateOf(PdfExportOptions(headerText = title)) }
    var generating by remember { mutableStateOf(false) }
    var previewPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var exportedFile by remember { mutableStateOf<File?>(null) }
    var pageCount by remember { mutableStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun regenerate() {
        scope.launch {
            generating = true
            errorMsg = null
            runCatching {
                val res = NotePdfExporter.exportToPdf(context, noteId, title, blocks, options)
                val pages = NotePdfExporter.renderPreviewPages(res.file, maxPages = 4)
                exportedFile = res.file
                pageCount = res.pageCount
                previewPages = pages
                onExported(options.usesAdvancedOptions())
            }.onFailure {
                errorMsg = it.message ?: "PDF export failed"
            }
            generating = false
        }
    }

    LaunchedEffect(Unit) { regenerate() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = palette.textPrimary)
                Text(
                    text = stringResource(R.string.notes_pdf_export_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
            }

            // Preview Area
            if (generating) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = palette.textPrimary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(stringResource(R.string.notes_pdf_generating), style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            } else if (errorMsg != null) {
                Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            } else if (previewPages.isNotEmpty()) {
                Text(
                    text = if (pageCount == 1) {
                        stringResource(R.string.notes_pdf_pages_one, stringResource(R.string.notes_pdf_preview))
                    } else {
                        stringResource(R.string.notes_pdf_pages_many, stringResource(R.string.notes_pdf_preview), pageCount)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
                Image(
                    bitmap = previewPages.first().asImageBitmap(),
                    contentDescription = "PDF preview page 1",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .border(1.dp, palette.border)
                        .background(androidx.compose.ui.graphics.Color.White),
                )
            }

            HorizontalDivider(color = palette.border)

            // Paper Size & Orientation (Plus for custom options)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.notes_pdf_paper), style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, modifier = Modifier.weight(1f))
                PdfPaperSize.entries.forEach { size ->
                    val locked = size != PdfPaperSize.A4 && !canCustomize
                    FilterChip(
                        selected = options.paperSize == size,
                        onClick = {
                            if (locked) onRequirePlus(PlusFeature.ADVANCED_PDF_EXPORT)
                            else { options = options.copy(paperSize = size); regenerate() }
                        },
                        label = { Text(size.label) },
                        leadingIcon = if (locked) ({ Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(13.dp)) }) else null,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.notes_pdf_orientation), style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, modifier = Modifier.weight(1f))
                PdfOrientation.entries.forEach { ori ->
                    val locked = ori != PdfOrientation.PORTRAIT && !canCustomize
                    FilterChip(
                        selected = options.orientation == ori,
                        onClick = {
                            if (locked) onRequirePlus(PlusFeature.ADVANCED_PDF_EXPORT)
                            else { options = options.copy(orientation = ori); regenerate() }
                        },
                        label = { Text(if (isArabic) ori.labelAr else ori.labelEn) },
                        leadingIcon = if (locked) ({ Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(13.dp)) }) else null,
                    )
                }
            }

            // Margins Slider (Plus)
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.notes_pdf_margins), style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                    Text(stringResource(R.string.notes_pdf_margin_pt_fmt, options.marginPt), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                Slider(
                    value = options.marginPt.toFloat(),
                    onValueChange = {
                        if (!canCustomize) onRequirePlus(PlusFeature.ADVANCED_PDF_EXPORT)
                        else options = options.copy(marginPt = it.toInt())
                    },
                    onValueChangeFinished = { if (canCustomize) regenerate() },
                    valueRange = 24f..72f,
                )
            }

            // Header / Footer / Page Numbers (Plus)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.notes_pdf_page_numbers), style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                Switch(
                    checked = options.includePageNumbers,
                    onCheckedChange = {
                        if (!canCustomize) onRequirePlus(PlusFeature.ADVANCED_PDF_EXPORT)
                        else { options = options.copy(includePageNumbers = it); regenerate() }
                    },
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.notes_pdf_header), style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                Switch(
                    checked = options.includeHeader,
                    onCheckedChange = {
                        if (!canCustomize) onRequirePlus(PlusFeature.ADVANCED_PDF_EXPORT)
                        else { options = options.copy(includeHeader = it); regenerate() }
                    },
                )
            }
            if (options.includeHeader && canCustomize) {
                OutlinedTextField(
                    value = options.headerText,
                    onValueChange = { options = options.copy(headerText = it) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.notes_pdf_footer), style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                Switch(
                    checked = options.includeFooter,
                    onCheckedChange = {
                        if (!canCustomize) onRequirePlus(PlusFeature.ADVANCED_PDF_EXPORT)
                        else { options = options.copy(includeFooter = it); regenerate() }
                    },
                )
            }
            if (options.includeFooter && canCustomize) {
                OutlinedTextField(
                    value = options.footerText,
                    onValueChange = { options = options.copy(footerText = it) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Action Buttons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { regenerate() },
                    enabled = !generating,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.notes_pdf_refresh))
                }
                Button(
                    onClick = {
                        val file = exportedFile ?: return@Button
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, title)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(shareIntent, title))
                        }
                    },
                    enabled = exportedFile != null && !generating,
                    shape = RoundedCornerShape(TasheelRadius.compact),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.weight(1f).testTag("pdf_share_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.notes_pdf_share))
                }
            }
        }
    }
}

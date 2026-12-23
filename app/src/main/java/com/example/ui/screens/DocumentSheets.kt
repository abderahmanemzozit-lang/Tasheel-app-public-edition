package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.db.NoteSerialization
import com.example.data.local.db.NoteVersionEntity
import com.example.data.notes.DocumentInsights
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentHistorySheet(
    versions: List<NoteVersionEntity>,
    currentWordCount: Int,
    onCreateSnapshot: (String) -> Unit,
    onRestoreVersion: (NoteVersionEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var snapshotLabel by remember { mutableStateOf("") }
    var compareTarget by remember { mutableStateOf<NoteVersionEntity?>(null) }
    val fmt = remember { SimpleDateFormat("d MMM · HH:mm", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.notes_history_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = snapshotLabel,
                    onValueChange = { if (it.length <= 60) snapshotLabel = it },
                    label = { Text(stringResource(R.string.notes_history_label_hint)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                val defaultSnapshot = stringResource(R.string.notes_snapshot_default)
                Button(
                    onClick = {
                        onCreateSnapshot(snapshotLabel.ifBlank { defaultSnapshot })
                        snapshotLabel = ""
                    },
                    shape = RoundedCornerShape(TasheelRadius.compact),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) {
                    Text(stringResource(R.string.notes_history_save_snapshot))
                }
            }
            HorizontalDivider(color = palette.border)

            if (compareTarget != null) {
                val target = compareTarget!!
                val oldBlocks = remember(target.id) { NoteSerialization.decodeBlocksJson(target.blocksJson) }
                val oldWords = remember(oldBlocks) {
                    oldBlocks.sumOf { it.content.split(Regex("""\s+""")).count(String::isNotBlank) }
                }
                Text(
                    text = stringResource(
                        R.string.notes_history_compare_fmt,
                        target.label.ifBlank { target.title },
                        oldWords,
                        currentWordCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
                Text(
                    text = oldBlocks.joinToString("\n") { it.content }.take(360).ifBlank { stringResource(R.string.notes_history_empty_snapshot) },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onRestoreVersion(target)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(TasheelRadius.compact),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    ) { Text(stringResource(R.string.notes_restore)) }
                    TextButton(onClick = { compareTarget = null }) { Text(stringResource(R.string.action_back), color = palette.textSecondary) }
                }
            } else if (versions.isEmpty()) {
                Text(
                    text = stringResource(R.string.notes_history_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    itemsIndexed(versions, key = { _, v -> v.id }) { idx, v ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = v.label.ifBlank {
                                            if (v.isSnapshot) stringResource(R.string.notes_snapshot_default) else stringResource(R.string.notes_checkpoint_default)
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = "${v.title} · ${fmt.format(Date(v.createdAtMs))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted,
                                    )
                                }
                                OutlinedButton(onClick = { compareTarget = v }) {
                                    Text(stringResource(R.string.notes_history_compare))
                                }
                            }
                            if (idx < versions.lastIndex) HorizontalDivider(color = palette.border)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentInsightsDialog(
    insights: DocumentInsights,
    onDismiss: () -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text(stringResource(R.string.notes_insights_title), color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InsightStatRow(stringResource(R.string.notes_insight_words), "${insights.wordCount}")
                InsightStatRow(stringResource(R.string.notes_insight_chars), "${insights.charCount}")
                InsightStatRow(stringResource(R.string.notes_insight_read_time), stringResource(R.string.notes_read_time_fmt, insights.readingTimeMinutes))
                InsightStatRow(stringResource(R.string.notes_insight_blocks), "${insights.blockCount}")
                InsightStatRow(stringResource(R.string.notes_insight_headings), "${insights.headingCount}")
                if (insights.checklistTotal > 0) {
                    InsightStatRow(stringResource(R.string.notes_insight_checklists), "${insights.checklistDone}/${insights.checklistTotal}")
                }
                if (insights.tableCount > 0) InsightStatRow(stringResource(R.string.notes_insight_tables), "${insights.tableCount}")
                if (insights.chartCount > 0) InsightStatRow(stringResource(R.string.notes_insight_charts), "${insights.chartCount}")
                if (insights.imageCount > 0) InsightStatRow(stringResource(R.string.notes_insight_images), "${insights.imageCount}")
                HorizontalDivider(color = palette.border)
                InsightStatRow(stringResource(R.string.notes_insight_structure), "${insights.structureScore}/100")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = palette.textPrimary)
            }
        },
    )
}

@Composable
private fun InsightStatRow(label: String, value: String) {
    val palette = TasheelThemeTokens.palette
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
    }
}

@Composable
fun SaveAsTemplateDialog(
    initialTitle: String,
    onConfirm: (title: String, description: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    val defaultTemplateTitle = stringResource(R.string.notes_template_default)
    var tplTitle by remember { mutableStateOf(initialTitle.ifBlank { defaultTemplateTitle }) }
    var tplDesc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(TasheelRadius.panel),
        title = { Text(stringResource(R.string.notes_save_as_template), color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = tplTitle,
                    onValueChange = { if (it.length <= 60) tplTitle = it },
                    label = { Text(stringResource(R.string.note_title_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tplDesc,
                    onValueChange = { if (it.length <= 120) tplDesc = it },
                    label = { Text(stringResource(R.string.notes_template_desc_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(tplTitle.ifBlank { defaultTemplateTitle }, tplDesc); onDismiss() },
                shape = RoundedCornerShape(TasheelRadius.compact),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = palette.textSecondary) }
        },
    )
}

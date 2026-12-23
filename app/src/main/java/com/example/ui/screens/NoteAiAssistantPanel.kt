package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entitlement.EntitlementState
import com.example.data.entitlement.PlusFeature
import com.example.data.notes.NoteAiChangeItem
import com.example.data.notes.NoteAiMode
import com.example.data.notes.NoteAiProposal
import com.example.data.notes.ProposalDecision
import com.example.data.notes.SelectionAiAction
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelThemeTokens

data class InEditorAiMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val proposal: NoteAiProposal? = null,
)

/**
 * Expandable/collapsible AI Assistant panel rendered INSIDE the document editor.
 * Never navigates away; preserves cursor, selection, document state, and conversation history.
 */
@Composable
fun NoteAiAssistantPanel(
    selectedMode: NoteAiMode,
    onSelectMode: (NoteAiMode) -> Unit,
    messages: List<InEditorAiMessage>,
    activeProposal: NoteAiProposal?,
    currentContentHash: String,
    selectedTextPreview: String,
    busy: Boolean,
    entitlement: EntitlementState,
    isArabic: Boolean,
    onSendPrompt: (String) -> Unit,
    onRunSelectionAction: (SelectionAiAction) -> Unit,
    onProposalDecision: (itemId: String, decision: ProposalDecision) -> Unit,
    onAcceptAll: () -> Unit,
    onRejectAll: () -> Unit,
    onApplyProposal: (ignoreStale: Boolean) -> Unit,
    onRequirePlus: (PlusFeature) -> Unit,
    onCollapse: () -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    var input by remember { mutableStateOf("") }
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.glassFillStrong)
            .border(1.dp, palette.violet.copy(alpha = 0.24f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("note_ai_panel"),
    ) {
        // Panel Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.violetStrong)
                Text(
                    text = stringResource(R.string.notes_ai_panel_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
            }
            IconButton(onClick = onCollapse, modifier = Modifier.testTag("note_ai_panel_close")) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
        }

        // Modes Strip (Ask, Edit, Create, Review[Plus], Organize[Plus])
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            NoteAiMode.entries.forEach { mode ->
                val locked = (mode == NoteAiMode.REVIEW && !entitlement.hasFeature(PlusFeature.AI_FULL_DOCUMENT_REVIEW)) ||
                    (mode == NoteAiMode.ORGANIZE && !entitlement.hasFeature(PlusFeature.AI_ADVANCED_GENERATION))
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = {
                        if (locked) {
                            onRequirePlus(
                                if (mode == NoteAiMode.REVIEW) PlusFeature.AI_FULL_DOCUMENT_REVIEW
                                else PlusFeature.AI_ADVANCED_GENERATION,
                            )
                        } else {
                            onSelectMode(mode)
                        }
                    },
                    label = { Text(if (isArabic) mode.labelAr else mode.labelEn, style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = if (locked) {
                        { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(13.dp)) }
                    } else null,
                    shape = RoundedCornerShape(TasheelRadius.pill),
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                        containerColor = palette.surfaceSecondary,
                        labelColor = palette.textSecondary,
                        selectedContainerColor = palette.violetSoft,
                        selectedLabelColor = palette.violetStrong,
                    ),
                    modifier = Modifier.testTag("ai_mode_${mode.key}"),
                )
            }
        }

        // Selected Text Quick Actions
        if (selectedTextPreview.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${stringResource(R.string.notes_ai_selection_label)}: \"${selectedTextPreview.take(44)}\"",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SelectionAiAction.entries.forEach { act ->
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(TasheelRadius.compact))
                            .background(palette.surfaceSecondary)
                            .clickable(enabled = !busy) { onRunSelectionAction(act) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("ai_sel_${act.key}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isArabic) act.labelAr else act.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = palette.border)

        // History + Active Proposal Diff Review
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp, max = 220.dp)
                .verticalScroll(scroll)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (messages.isEmpty() && activeProposal == null) {
                Text(
                    text = stringResource(R.string.notes_ai_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                )
            }
            messages.takeLast(6).forEach { msg ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(TasheelRadius.compact))
                        .background(if (msg.isUser) palette.surfaceSecondary else palette.background)
                        .padding(8.dp),
                ) {
                    Text(
                        text = if (msg.isUser) stringResource(R.string.notes_ai_role_you) else stringResource(R.string.notes_ai_role_assistant),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                    )
                    Text(text = msg.text, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                }
            }

            if (activeProposal != null) {
                ProposalDiffCard(
                    proposal = activeProposal,
                    isStale = activeProposal.isStale(currentContentHash),
                    onDecision = onProposalDecision,
                    onAcceptAll = onAcceptAll,
                    onRejectAll = onRejectAll,
                    onApply = onApplyProposal,
                )
            }
        }

        // Composer Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(stringResource(R.string.notes_ai_prompt_hint), style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                enabled = !busy,
                modifier = Modifier.weight(1f).testTag("note_ai_prompt_input"),
            )
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = palette.textPrimary)
            } else {
                IconButton(
                    onClick = {
                        val trimmed = input.trim()
                        if (trimmed.isNotEmpty()) {
                            onSendPrompt(trimmed)
                            input = ""
                        }
                    },
                    modifier = Modifier.testTag("note_ai_send_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.action_send), tint = palette.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun ProposalDiffCard(
    proposal: NoteAiProposal,
    isStale: Boolean,
    onDecision: (String, ProposalDecision) -> Unit,
    onAcceptAll: () -> Unit,
    onRejectAll: () -> Unit,
    onApply: (Boolean) -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TasheelRadius.compact))
            .border(1.dp, palette.borderStrong, RoundedCornerShape(TasheelRadius.compact))
            .background(palette.surfaceSecondary)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = proposal.summary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
        )
        if (isStale) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.textPrimary)
                Text(
                    text = stringResource(R.string.notes_ai_stale_warning),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textPrimary,
                )
            }
        }

        proposal.items.forEach { item ->
            ProposalChangeRow(item = item, onDecision = onDecision)
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TextButton(onClick = onAcceptAll) { Text(stringResource(R.string.notes_ai_accept_all), color = palette.textPrimary) }
            TextButton(onClick = onRejectAll) { Text(stringResource(R.string.notes_ai_reject_all), color = palette.textSecondary) }
            Spacer(modifier = Modifier.width(4.dp))
            Button(
                onClick = { onApply(isStale) },
                enabled = proposal.acceptedCount > 0,
                shape = RoundedCornerShape(TasheelRadius.compact),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                modifier = Modifier.testTag("note_ai_apply_button"),
            ) {
                Text(if (isStale) stringResource(R.string.notes_ai_apply_anyway) else stringResource(R.string.notes_ai_apply_changes, proposal.acceptedCount))
            }
        }
    }
}

@Composable
private fun ProposalChangeRow(
    item: NoteAiChangeItem,
    onDecision: (String, ProposalDecision) -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.background)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (item.originalText.isNotBlank()) {
            Text(
                text = "− ${item.originalText.take(140)}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
            )
        }
        Text(
            text = "+ ${item.suggestedText.take(200)}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
        )
        if (item.reason.isNotBlank()) {
            Text(text = item.reason, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { onDecision(item.id, ProposalDecision.ACCEPTED) }) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    if (item.decision == ProposalDecision.ACCEPTED) stringResource(R.string.notes_ai_accepted) else stringResource(R.string.notes_ai_accept),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            OutlinedButton(onClick = { onDecision(item.id, ProposalDecision.REJECTED) }) {
                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    if (item.decision == ProposalDecision.REJECTED) stringResource(R.string.notes_ai_rejected) else stringResource(R.string.notes_ai_reject),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

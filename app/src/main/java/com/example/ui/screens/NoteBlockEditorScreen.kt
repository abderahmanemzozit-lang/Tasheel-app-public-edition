package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.AiChatTurn
import com.example.data.entitlement.EntitlementState
import com.example.data.entitlement.PlusFeature
import com.example.data.entitlement.QuotaCheckResult
import com.example.data.local.db.EditorHistoryStack
import com.example.data.local.db.EditorSnapshot
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.NoteChartData
import com.example.data.local.db.NoteDocumentStyle
import com.example.data.local.db.NoteSerialization
import com.example.data.local.db.NoteTableData
import com.example.data.local.db.NoteVersionEntity
import com.example.data.local.db.RichTextSpanEngine
import com.example.data.notes.ApplyProposalResult
import com.example.data.notes.DocumentInsightsCalculator
import com.example.data.notes.NoteAiMode
import com.example.data.notes.NoteAiProposal
import com.example.data.notes.NoteAiProposalEngine
import com.example.data.notes.ProposalDecision
import com.example.data.notes.SelectionAiAction
import com.example.data.repository.OfflineFirstTasheelRepository
import com.example.data.repository.ProgressAnalytics
import com.example.ui.state.NoteAiCallOutcome
import com.example.ui.theme.TasheelThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Upgraded 100% native Compose continuous-scrolling document editor (ZERO WebView/HTML/CSS/JS).
 * Preserves the single stable `noteId` across autosaves, Undo/Redo, AI edits, version restores,
 * and Back navigation.
 */
@Composable
fun NoteBlockEditorScreen(
    noteId: String,
    initialOpenAi: Boolean = false,
    repository: OfflineFirstTasheelRepository,
    entitlement: EntitlementState,
    analytics: ProgressAnalytics,
    isArabic: Boolean,
    onSave: (noteId: String, title: String, category: String, pinned: Boolean, archived: Boolean, blocks: List<NoteBlockDraft>, favorite: Boolean?, docType: String?, styleJson: String?) -> Unit,
    onSaveAsTemplate: (title: String, desc: String, category: String, docType: String, blocks: List<NoteBlockDraft>) -> Unit,
    onRunAi: suspend (mode: NoteAiMode, prompt: String, title: String, blocks: List<NoteBlockDraft>, history: List<AiChatTurn>, isArabic: Boolean, targetBlockId: String?, selRange: IntRange?) -> NoteAiCallOutcome,
    onRequirePlus: (PlusFeature, String?) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val palette = TasheelThemeTokens.palette
    val history = remember(noteId) { EditorHistoryStack(maxEntries = 60) }

    var loaded by remember(noteId) { mutableStateOf(false) }
    var title by remember(noteId) { mutableStateOf("") }
    var category by remember(noteId) { mutableStateOf("general") }
    var docType by remember(noteId) { mutableStateOf("document") }
    var docStyle by remember(noteId) { mutableStateOf(NoteDocumentStyle()) }
    var pinned by remember(noteId) { mutableStateOf(false) }
    var favorite by remember(noteId) { mutableStateOf(false) }
    var archived by remember(noteId) { mutableStateOf(false) }
    val savedLabel = stringResource(R.string.notes_status_saved)
    val savingLabel = stringResource(R.string.notes_status_saving)
    val untitledLabel = stringResource(R.string.notes_untitled)
    val acceptFirstLabel = stringResource(R.string.notes_accept_change_first)
    var blocks by remember(noteId) { mutableStateOf<List<NoteBlockDraft>>(emptyList()) }
    var statusText by remember(noteId) { mutableStateOf(savedLabel) }

    var focusedBlockId by remember(noteId) { mutableStateOf<String?>(null) }
    var activeSelection by remember(noteId) { mutableStateOf(TextRange.Zero) }
    var activePickerBlockId by remember(noteId) { mutableStateOf<String?>(null) }

    // Panel / Sheet state
    var showMoreMenu by remember { mutableStateOf(false) }
    var showAiPanel by remember(noteId) { mutableStateOf(initialOpenAi) }
    var showPdfSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showInsightsDialog by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var versionsList by remember(noteId) { mutableStateOf<List<NoteVersionEntity>>(emptyList()) }

    // In-editor AI state (preserved while editing / collapsing panel)
    var aiMode by remember(noteId) { mutableStateOf(NoteAiMode.ASK) }
    var aiMessages by remember(noteId) { mutableStateOf<List<InEditorAiMessage>>(emptyList()) }
    var activeProposal by remember(noteId) { mutableStateOf<NoteAiProposal?>(null) }
    var aiBusy by remember(noteId) { mutableStateOf(false) }
    var undoAvailable by remember(noteId) { mutableStateOf(false) }
    var redoAvailable by remember(noteId) { mutableStateOf(false) }

    fun currentSnapshot() = EditorSnapshot(
        title = title,
        category = category,
        docStyleJson = docStyle.toJsonString(),
        blocks = blocks,
    )

    fun refreshHistoryFlags() {
        undoAvailable = history.canUndo
        redoAvailable = history.canRedo
    }

    fun applyChangeWithUndo(nextBlocks: List<NoteBlockDraft>, nextTitle: String = title, nextStyle: NoteDocumentStyle = docStyle) {
        val prev = currentSnapshot()
        val next = EditorSnapshot(nextTitle, category, nextStyle.toJsonString(), nextBlocks)
        history.recordBeforeChange(prev, next)
        title = nextTitle
        docStyle = nextStyle
        blocks = nextBlocks
        refreshHistoryFlags()
    }

    LaunchedEffect(noteId) {
        val note = repository.getNoteById(noteId)
        val existingBlocks = repository.getNoteBlocks(noteId)
        title = note?.title ?: ""
        category = note?.category ?: "general"
        docType = note?.docType ?: "document"
        docStyle = NoteDocumentStyle.fromJson(note?.styleJson)
        pinned = note?.pinned ?: false
        favorite = note?.favorite ?: false
        archived = note?.archived ?: false
        blocks = existingBlocks.ifEmpty { listOf(NoteBlockDraft(type = NoteBlockType.TEXT, content = "")) }
        focusedBlockId = blocks.firstOrNull()?.id
        loaded = true
    }

    // Debounced idempotent autosave
    LaunchedEffect(loaded, title, category, pinned, favorite, archived, docType, docStyle, blocks) {
        if (!loaded) return@LaunchedEffect
        statusText = savingLabel
        delay(500L)
        onSave(noteId, title.ifBlank { untitledLabel }, category, pinned, archived, blocks, favorite, docType, docStyle.toJsonString())
        statusText = savedLabel
    }

    val flushAndExit = {
        if (loaded) {
            onSave(noteId, title.ifBlank { untitledLabel }, category, pinned, archived, blocks, favorite, docType, docStyle.toJsonString())
        }
        onBack()
    }

    BackHandler {
        if (showAiPanel) showAiPanel = false else flushAndExit()
    }

    DisposableEffect(noteId) {
        onDispose {
            if (loaded) {
                onSave(noteId, title.ifBlank { untitledLabel }, category, pinned, archived, blocks, favorite, docType, docStyle.toJsonString())
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val targetId = activePickerBlockId ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val sizeBytes = runCatching {
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
                }.getOrDefault(0L).coerceAtLeast(0L)
                val usedBytes = repository.getTotalAttachmentBytes()
                val check = repository.usageLimitService.checkAttachmentSize(sizeBytes, usedBytes)
                if (check is QuotaCheckResult.Denied) {
                    onRequirePlus(check.feature, check.reason)
                } else {
                    val name = uri.lastPathSegment ?: "Image"
                    repository.saveAttachmentMetadata(noteId, targetId, name, "image/*", uri.toString(), sizeBytes)
                    applyChangeWithUndo(blocks.map { b -> if (b.id == targetId) b.withAttachment(uri.toString(), name, "image/*", sizeBytes) else b })
                }
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val targetId = activePickerBlockId ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val sizeBytes = runCatching {
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
                }.getOrDefault(0L).coerceAtLeast(0L)
                val usedBytes = repository.getTotalAttachmentBytes()
                val check = repository.usageLimitService.checkAttachmentSize(sizeBytes, usedBytes)
                if (check is QuotaCheckResult.Denied) {
                    onRequirePlus(check.feature, check.reason)
                } else {
                    val mime = context.contentResolver.getType(uri) ?: "*/*"
                    val name = uri.lastPathSegment ?: "Attachment"
                    repository.saveAttachmentMetadata(noteId, targetId, name, mime, uri.toString(), sizeBytes)
                    applyChangeWithUndo(blocks.map { b -> if (b.id == targetId) b.withAttachment(uri.toString(), name, mime, sizeBytes) else b })
                }
            }
        }
    }

    val focusedBlock = remember(blocks, focusedBlockId) { blocks.firstOrNull { it.id == focusedBlockId } }
    val selStart = minOf(activeSelection.start, activeSelection.end)
    val selEnd = maxOf(activeSelection.start, activeSelection.end)
    val hasSelection = focusedBlock != null && selEnd > selStart && selEnd <= focusedBlock.content.length
    val selectedTextPreview = if (hasSelection && focusedBlock != null) focusedBlock.content.substring(selStart, selEnd) else ""
    val currentHash = remember(title, blocks) { NoteSerialization.computeContentHash(title, "general", false, blocks) }

    fun sendToAi(mode: NoteAiMode, prompt: String, selRange: IntRange? = null) {
        scope.launch {
            aiBusy = true
            aiMessages = aiMessages + InEditorAiMessage(UUID.randomUUID().toString(), true, prompt)
            val historyTurns = aiMessages.dropLast(1).takeLast(6).map {
                AiChatTurn(if (it.isUser) "user" else "assistant", it.text)
            }
            when (
                val outcome = onRunAi(
                    mode, prompt, title, blocks, historyTurns, isArabic,
                    focusedBlock?.id, selRange,
                )
            ) {
                is NoteAiCallOutcome.Success -> {
                    aiMessages = aiMessages + InEditorAiMessage(
                        UUID.randomUUID().toString(), false, outcome.replyText, outcome.proposal,
                    )
                    if (outcome.proposal != null) activeProposal = outcome.proposal
                }
                is NoteAiCallOutcome.RequiresPlus -> {
                    onRequirePlus(outcome.feature, outcome.customReason)
                }
                is NoteAiCallOutcome.Error -> {
                    aiMessages = aiMessages + InEditorAiMessage(
                        UUID.randomUUID().toString(), false, outcome.message,
                    )
                }
            }
            aiBusy = false
        }
    }

    if (showPdfSheet) {
        PdfExportSheet(
            noteId = noteId,
            title = title.ifBlank { "Untitled" },
            blocks = blocks,
            entitlement = entitlement,
            isArabic = isArabic,
            onRequirePlus = { feat -> onRequirePlus(feat, null) },
            onExported = { isAdv ->
                if (isAdv) scope.launch { repository.usageLimitService.recordAdvancedExport() }
            },
            onDismiss = { showPdfSheet = false },
        )
    }

    if (showHistorySheet) {
        DocumentHistorySheet(
            versions = versionsList,
            currentWordCount = DocumentInsightsCalculator.compute(title, blocks).wordCount,
            onCreateSnapshot = { lbl ->
                scope.launch {
                    val saved = repository.saveVersionSnapshot(noteId, title, blocks, label = lbl, isSnapshot = true)
                    if (saved != null) {
                        versionsList = repository.getNoteVersions(noteId)
                        onShowMessage("Snapshot saved.")
                    } else {
                        onRequirePlus(PlusFeature.VERSION_HISTORY, null)
                    }
                }
            },
            onRestoreVersion = { ver ->
                val restoredBlocks = NoteSerialization.decodeBlocksJson(ver.blocksJson)
                    .ifEmpty { listOf(NoteBlockDraft(type = NoteBlockType.TEXT, content = "")) }
                applyChangeWithUndo(restoredBlocks, nextTitle = ver.title)
                onShowMessage("Version restored. Use Undo to revert.")
            },
            onDismiss = { showHistorySheet = false },
        )
    }

    if (showInsightsDialog) {
        DocumentInsightsDialog(
            insights = remember(title, blocks) { DocumentInsightsCalculator.compute(title, blocks) },
            onDismiss = { showInsightsDialog = false },
        )
    }

    if (showTemplateDialog) {
        SaveAsTemplateDialog(
            initialTitle = title,
            onConfirm = { tplTitle, tplDesc ->
                onSaveAsTemplate(tplTitle, tplDesc, category, docType, blocks)
            },
            onDismiss = { showTemplateDialog = false },
        )
    }

    Scaffold(
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .testTag("note_editor_screen"),
        topBar = {
            Column(
                modifier = Modifier
                    .background(palette.background)
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = flushAndExit, modifier = Modifier.testTag("note_editor_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = palette.textPrimary)
                    }
                    Text(statusText, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, modifier = Modifier.weight(1f))
                    IconButton(
                        enabled = undoAvailable,
                        onClick = {
                            history.undo(currentSnapshot())?.let { prev ->
                                title = prev.title
                                category = prev.category
                                docStyle = NoteDocumentStyle.fromJson(prev.docStyleJson)
                                blocks = prev.blocks
                                refreshHistoryFlags()
                            }
                        },
                        modifier = Modifier.testTag("editor_undo_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = stringResource(R.string.notes_cd_undo),
                            tint = if (undoAvailable) palette.textPrimary else palette.textMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        enabled = redoAvailable,
                        onClick = {
                            history.redo(currentSnapshot())?.let { next ->
                                title = next.title
                                category = next.category
                                docStyle = NoteDocumentStyle.fromJson(next.docStyleJson)
                                blocks = next.blocks
                                refreshHistoryFlags()
                            }
                        },
                        modifier = Modifier.testTag("editor_redo_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = stringResource(R.string.notes_cd_redo),
                            tint = if (redoAvailable) palette.textPrimary else palette.textMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = { showAiPanel = !showAiPanel },
                        modifier = Modifier.testTag("editor_ai_toggle"),
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = stringResource(R.string.notes_ai_panel_title),
                            tint = if (showAiPanel) palette.textPrimary else palette.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.testTag("editor_more_menu")) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.nav_more), tint = palette.textPrimary)
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (favorite) stringResource(R.string.notes_unfavorite) else stringResource(R.string.notes_favorite)) },
                                leadingIcon = { Icon(if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, contentDescription = null) },
                                onClick = { favorite = !favorite; showMoreMenu = false },
                            )
                            DropdownMenuItem(
                                text = { Text(if (pinned) stringResource(R.string.notes_unpin) else stringResource(R.string.notes_pin)) },
                                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                onClick = { pinned = !pinned; showMoreMenu = false },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notes_pdf_export_title)) },
                                leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                                onClick = { showMoreMenu = false; showPdfSheet = true },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notes_history_title)) },
                                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    if (!entitlement.hasFeature(PlusFeature.VERSION_HISTORY)) {
                                        onRequirePlus(PlusFeature.VERSION_HISTORY, null)
                                    } else {
                                        scope.launch {
                                            versionsList = repository.getNoteVersions(noteId)
                                            showHistorySheet = true
                                        }
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notes_insights_title)) },
                                leadingIcon = { Icon(Icons.Rounded.Analytics, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    if (!entitlement.hasFeature(PlusFeature.DOCUMENT_INSIGHTS)) {
                                        onRequirePlus(PlusFeature.DOCUMENT_INSIGHTS, null)
                                    } else {
                                        showInsightsDialog = true
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notes_save_as_template)) },
                                leadingIcon = { Icon(Icons.Rounded.ViewAgenda, contentDescription = null) },
                                onClick = { showMoreMenu = false; showTemplateDialog = true },
                            )
                        }
                    }
                }
                HorizontalDivider(color = palette.border, thickness = 1.dp)
            }
        },
        bottomBar = {
            Column(modifier = Modifier.background(palette.background).navigationBarsPadding()) {
                AnimatedVisibility(visible = showAiPanel) {
                    NoteAiAssistantPanel(
                        selectedMode = aiMode,
                        onSelectMode = { aiMode = it },
                        messages = aiMessages,
                        activeProposal = activeProposal,
                        currentContentHash = currentHash,
                        selectedTextPreview = selectedTextPreview,
                        busy = aiBusy,
                        entitlement = entitlement,
                        isArabic = isArabic,
                        onSendPrompt = { prompt -> sendToAi(aiMode, prompt) },
                        onRunSelectionAction = { action ->
                            val range = if (hasSelection) selStart until selEnd else null
                            val prompt = if (action == SelectionAiAction.TO_TABLE) {
                                "${action.instruction}\nSelected text:\n$selectedTextPreview"
                            } else {
                                "${action.instruction}\n\n$selectedTextPreview"
                            }
                            sendToAi(NoteAiMode.EDIT, prompt, selRange = range)
                        },
                        onProposalDecision = { itemId, decision ->
                            activeProposal = activeProposal?.withItemDecision(itemId, decision)
                        },
                        onAcceptAll = { activeProposal = activeProposal?.acceptAll() },
                        onRejectAll = { activeProposal = activeProposal?.rejectAll() },
                        onApplyProposal = { ignoreStale ->
                            val prop = activeProposal ?: return@NoteAiAssistantPanel
                            val selOverride = if (hasSelection && focusedBlock != null) {
                                focusedBlock.id to (selStart until selEnd)
                            } else null
                            when (
                                val res = NoteAiProposalEngine.applyProposal(
                                    proposal = prop,
                                    currentBlocks = blocks,
                                    currentContentHash = currentHash,
                                    ignoreStaleCheck = ignoreStale,
                                    selectionOverride = selOverride,
                                )
                            ) {
                                is ApplyProposalResult.Applied -> {
                                    applyChangeWithUndo(res.updatedBlocks)
                                    activeProposal = null
                                    onShowMessage(resources.getString(R.string.notes_applied_changes_fmt, res.appliedCount))
                                }
                                is ApplyProposalResult.StaleConflict -> onShowMessage(res.message)
                                ApplyProposalResult.NothingAccepted -> onShowMessage(acceptFirstLabel)
                            }
                        },
                        onRequirePlus = { feat -> onRequirePlus(feat, null) },
                        onCollapse = { showAiPanel = false },
                    )
                }

                EditorContextualToolbar(
                    focusedBlock = focusedBlock,
                    hasTextSelection = hasSelection,
                    selectionStart = selStart,
                    selectionEnd = selEnd,
                    entitlement = entitlement,
                    onToggleInline = { action ->
                        val target = focusedBlock ?: return@EditorContextualToolbar
                        val updatedSpans = RichTextSpanEngine.toggleInlineStyle(
                            target.getRichSpans(), target.content.length, selStart, selEnd, action,
                        )
                        applyChangeWithUndo(blocks.map { if (it.id == target.id) target.withRichSpans(updatedSpans) else it })
                    },
                    onApplyColor = { colorKey ->
                        val target = focusedBlock ?: return@EditorContextualToolbar
                        val updatedSpans = RichTextSpanEngine.applyColor(
                            target.getRichSpans(), target.content.length, selStart, selEnd, colorKey,
                        )
                        applyChangeWithUndo(blocks.map { if (it.id == target.id) target.withRichSpans(updatedSpans) else it })
                    },
                    onApplyHighlight = { hlKey ->
                        val target = focusedBlock ?: return@EditorContextualToolbar
                        val updatedSpans = RichTextSpanEngine.applyHighlight(
                            target.getRichSpans(), target.content.length, selStart, selEnd, hlKey,
                        )
                        applyChangeWithUndo(blocks.map { if (it.id == target.id) target.withRichSpans(updatedSpans) else it })
                    },
                    onClearInline = {
                        val target = focusedBlock ?: return@EditorContextualToolbar
                        val updatedSpans = RichTextSpanEngine.clearFormatting(
                            target.getRichSpans(), target.content.length, selStart, selEnd,
                        )
                        applyChangeWithUndo(blocks.map { if (it.id == target.id) target.withRichSpans(updatedSpans) else it })
                    },
                    onUpdateParagraphFormat = { nextFmt ->
                        val target = focusedBlock ?: return@EditorContextualToolbar
                        applyChangeWithUndo(blocks.map { if (it.id == target.id) target.withParagraphFormat(nextFmt) else it })
                    },
                    onInsertBlock = { blockType ->
                        val newBlock = when (blockType) {
                            NoteBlockType.TABLE -> NoteBlockDraft(type = blockType, payloadJson = NoteTableData().toJsonString())
                            NoteBlockType.CHART -> NoteBlockDraft(type = blockType, payloadJson = NoteChartData().toJsonString())
                            else -> NoteBlockDraft(type = blockType, content = "")
                        }
                        applyChangeWithUndo(blocks + newBlock)
                        focusedBlockId = newBlock.id
                    },
                    onShowPlusBlockNotice = { blockType ->
                        val feat = if (blockType == NoteBlockType.CHART) PlusFeature.ADVANCED_CHARTS else PlusFeature.ADVANCED_STORAGE
                        onRequirePlus(feat, null)
                    },
                )
            }
        },
    ) { innerPadding ->
        // Continuous scrolling document canvas (NOT page-based)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicTextField(
                        value = title,
                        onValueChange = { next -> applyChangeWithUndo(blocks, nextTitle = next) },
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth().testTag("note_title_input"),
                        decorationBox = { inner ->
                            if (title.isEmpty()) {
                                Text(
                                    stringResource(R.string.note_title_hint),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.textMuted,
                                )
                            }
                            inner()
                        },
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            itemsIndexed(blocks, key = { _, b -> b.id }) { idx, block ->
                NoteBlockCard(
                    block = block,
                    index = idx,
                    totalCount = blocks.size,
                    isFocused = focusedBlockId == block.id,
                    docStyle = docStyle,
                    analytics = analytics,
                    entitlement = entitlement,
                    selectionForBlock = if (focusedBlockId == block.id) activeSelection else null,
                    onFocus = { focusedBlockId = block.id },
                    onSelectionChange = { range ->
                        if (focusedBlockId == block.id) activeSelection = range
                    },
                    onUpdate = { updated ->
                        applyChangeWithUndo(blocks.map { if (it.id == block.id) updated else it })
                    },
                    onMoveUp = {
                        if (idx > 0) {
                            val copy = blocks.toMutableList()
                            val item = copy.removeAt(idx)
                            copy.add(idx - 1, item)
                            applyChangeWithUndo(copy)
                        }
                    },
                    onMoveDown = {
                        if (idx < blocks.lastIndex) {
                            val copy = blocks.toMutableList()
                            val item = copy.removeAt(idx)
                            copy.add(idx + 1, item)
                            applyChangeWithUndo(copy)
                        }
                    },
                    onDelete = {
                        val next = blocks.filterNot { it.id == block.id }
                            .ifEmpty { listOf(NoteBlockDraft(type = NoteBlockType.TEXT, content = "")) }
                        applyChangeWithUndo(next)
                        focusedBlockId = next.firstOrNull()?.id
                    },
                    onPickImage = {
                        activePickerBlockId = block.id
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onPickFile = {
                        activePickerBlockId = block.id
                        filePicker.launch(arrayOf("*/*"))
                    },
                    onRequirePlus = { feat -> onRequirePlus(feat, null) },
                )
            }
        }
    }
}

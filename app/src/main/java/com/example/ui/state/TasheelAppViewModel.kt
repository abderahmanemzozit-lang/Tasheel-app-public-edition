package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiActionExecutor
import com.example.data.ai.AiChatTurn
import com.example.data.ai.AiKeyStore
import com.example.data.ai.AiProposedAction
import com.example.data.ai.AiProviderId
import com.example.data.ai.AiRequestConfig
import com.example.data.ai.TasheelAiClient
import com.example.data.ai.TasheelToolRegistry
import com.example.data.entitlement.DevCodeResult
import com.example.data.entitlement.EntitlementState
import com.example.data.export.ImportResult
import com.example.data.export.TasheelImportExport
import com.example.data.local.db.AiActionLogEntity
import com.example.data.local.db.AiConversationEntity
import com.example.data.local.db.AiMessageEntity
import com.example.data.local.db.FocusSessionEntity
import com.example.data.local.db.GoalEntity
import com.example.data.local.db.GoalMilestoneEntity
import com.example.data.local.db.InboxItemEntity
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.NoteEntity
import com.example.data.local.db.SubtaskEntity
import com.example.data.local.db.TasheelDatabase
import com.example.data.local.db.TasheelOwners
import com.example.data.local.db.TaskEntity
import com.example.data.local.db.UserPrefsEntity
import com.example.data.repository.DailyPlanSuggestion
import com.example.data.repository.GlobalSearchResult
import com.example.data.repository.OfflineFirstTasheelRepository
import com.example.data.repository.ProgressAnalytics
import com.example.data.sync.SyncResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class FocusTimerUiState(
    val mode: String = "focus", // focus | short_break | long_break
    val plannedSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val running: Boolean = false,
    val startedAtMs: Long? = null,
    val linkedTaskId: String? = null,
    val linkedGoalId: String? = null,
)

sealed interface NoteAiCallOutcome {
    data class Success(
        val replyText: String,
        val proposal: com.example.data.notes.NoteAiProposal?,
    ) : NoteAiCallOutcome

    data class RequiresPlus(
        val feature: com.example.data.entitlement.PlusFeature,
        val customReason: String? = null,
    ) : NoteAiCallOutcome

    data class Error(val message: String) : NoteAiCallOutcome
}

class TasheelAppViewModel(
    val db: TasheelDatabase,
    val repository: OfflineFirstTasheelRepository,
    val aiKeyStore: AiKeyStore,
    private val aiClient: TasheelAiClient = TasheelAiClient(),
) : ViewModel() {
    val ownerId: String = repository.ownerId
    val isGuestMode: Boolean = ownerId == TasheelOwners.LOCAL_GUEST
    private val aiExecutor = AiActionExecutor(db, repository)

    val tasks: StateFlow<List<TaskEntity>> = repository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subtasks: StateFlow<List<SubtaskEntity>> = repository.observeSubtasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<GoalEntity>> = repository.observeGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val milestones: StateFlow<List<GoalMilestoneEntity>> = repository.observeMilestones()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val focusSessions: StateFlow<List<FocusSessionEntity>> = repository.observeFocusSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = repository.observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedNotes: StateFlow<List<NoteEntity>> = repository.observeTrashedNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val noteFolders: StateFlow<List<com.example.data.local.db.NoteFolderEntity>> = repository.observeNoteFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val noteTemplates: StateFlow<List<com.example.data.local.db.NoteTemplateEntity>> = repository.observeNoteTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inboxItems: StateFlow<List<InboxItemEntity>> = repository.observeInbox()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val prefs: StateFlow<UserPrefsEntity> = repository.observePrefs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrefsEntity(ownerId = ownerId))

    val entitlement: StateFlow<EntitlementState> = repository.entitlementManager.observeEntitlement()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EntitlementState())

    val pendingSyncCount: StateFlow<Int> = repository.observePendingSyncCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val aiConversations: StateFlow<List<AiConversationEntity>> = db.aiDao().observeConversations(ownerId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiActionLogs: StateFlow<List<AiActionLogEntity>> = db.aiDao().observeActionLogs(ownerId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeAiMessages: StateFlow<List<AiMessageEntity>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId == null) flowOf(emptyList()) else db.aiDao().observeMessages(ownerId, convId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _analytics = MutableStateFlow(ProgressAnalytics())
    val analytics: StateFlow<ProgressAnalytics> = _analytics.asStateFlow()

    private val _dailyPlan = MutableStateFlow<List<DailyPlanSuggestion>>(emptyList())
    val dailyPlan: StateFlow<List<DailyPlanSuggestion>> = _dailyPlan.asStateFlow()

    private val _searchResults = MutableStateFlow<List<GlobalSearchResult>>(emptyList())
    val searchResults: StateFlow<List<GlobalSearchResult>> = _searchResults.asStateFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    private val _pendingAiAction = MutableStateFlow<Pair<String?, AiProposedAction>?>(null)
    val pendingAiAction: StateFlow<Pair<String?, AiProposedAction>?> = _pendingAiAction.asStateFlow()

    private val _focusState = MutableStateFlow(FocusTimerUiState())
    val focusState: StateFlow<FocusTimerUiState> = _focusState.asStateFlow()

    private var timerJob: Job? = null
    private var aiJob: Job? = null

    init {
        refreshAnalytics()
        if (!isGuestMode) {
            triggerSync(silent = true)
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    fun setThemeMode(mode: String) {
        val safe = when (mode) {
            "light", "dark" -> mode
            else -> "system"
        }
        viewModelScope.launch {
            repository.updatePrefs { it.copy(themeMode = safe) }
            triggerSync(silent = true)
        }
    }

    fun refreshAnalytics() {
        viewModelScope.launch {
            _analytics.value = repository.computeAnalytics()
        }
    }

    fun generateDailyPlan(availableMinutes: Int) {
        viewModelScope.launch {
            _dailyPlan.value = repository.generateSmartDailyPlan(availableMinutes)
        }
    }

    fun applyDailyPlan(plan: List<DailyPlanSuggestion>) {
        viewModelScope.launch {
            val all = tasks.value.associateBy { it.id }
            plan.take(3).forEach { s ->
                val t = all[s.taskId] ?: return@forEach
                repository.updateTask(t.copy(isDailyPriority = true))
            }
            _bannerMessage.value = "Daily priorities updated."
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun triggerSync(silent: Boolean = false) {
        if (isGuestMode || _syncing.value) return
        viewModelScope.launch {
            _syncing.value = true
            when (val res = repository.syncNow()) {
                is SyncResult.Success -> {
                    if (!silent) _bannerMessage.value = "Synced (${res.pushedCount}↑ ${res.pulledCount}↓)"
                    refreshAnalytics()
                }
                is SyncResult.Error -> {
                    if (!silent) _bannerMessage.value = "Offline — saved locally. ${res.message}"
                }
                is SyncResult.Skipped -> Unit
            }
            _syncing.value = false
        }
    }

    // ---- TASKS ----
    fun createTask(
        title: String,
        description: String = "",
        priority: String = "medium",
        category: String = "general",
        dueDateMs: Long? = null,
        estimatedMinutes: Int = 30,
        isDailyPriority: Boolean = false,
        reminderAtMs: Long? = null,
        recurrenceRule: String = "none",
        goalId: String? = null,
        subtasks: List<String> = emptyList(),
    ) {
        viewModelScope.launch {
            repository.createTask(
                title = title,
                description = description,
                priority = priority,
                category = category,
                dueDateMs = dueDateMs,
                estimatedMinutes = estimatedMinutes,
                isDailyPriority = isDailyPriority,
                reminderAtMs = reminderAtMs,
                recurrenceRule = recurrenceRule,
                goalId = goalId,
                subtasks = subtasks,
            )
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.updateTask(task)
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun toggleTask(taskId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(taskId, completed)
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun archiveTask(taskId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.archiveTask(taskId, archived)
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun addSubtask(taskId: String, title: String) {
        viewModelScope.launch {
            repository.addSubtask(taskId, title)
            triggerSync(silent = true)
        }
    }

    fun toggleSubtask(subtask: SubtaskEntity, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleSubtask(subtask, completed)
            triggerSync(silent = true)
        }
    }

    fun deleteSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch {
            repository.deleteSubtask(subtask)
            triggerSync(silent = true)
        }
    }

    // ---- GOALS ----
    fun createGoal(
        title: String,
        description: String = "",
        termType: String = "short",
        category: String = "personal",
        targetDateMs: Long? = null,
        milestones: List<String> = emptyList(),
    ) {
        viewModelScope.launch {
            repository.createGoal(title, description, termType, category, targetDateMs, milestones)
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun updateGoal(goal: GoalEntity) {
        viewModelScope.launch {
            repository.updateGoal(goal)
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun updateGoalProgress(goalId: String, pct: Int) {
        viewModelScope.launch {
            repository.updateGoalManualProgress(goalId, pct)
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun addMilestone(goalId: String, title: String) {
        viewModelScope.launch {
            repository.addMilestone(goalId, title)
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun toggleMilestone(m: GoalMilestoneEntity, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleMilestone(m, completed)
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun deleteMilestone(m: GoalMilestoneEntity) {
        viewModelScope.launch {
            repository.deleteMilestone(m)
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    // ---- FOCUS TIMER (Lifecycle-safe elapsed recording) ----
    fun selectFocusMode(mode: String) {
        if (_focusState.value.running) return
        val p = prefs.value
        val mins = when (mode) {
            "short_break" -> p.shortBreakMinutes
            "long_break" -> p.longBreakMinutes
            else -> p.focusMinutes
        }.coerceIn(1, 120)
        _focusState.value = _focusState.value.copy(
            mode = mode,
            plannedSeconds = mins * 60,
            remainingSeconds = mins * 60,
            elapsedSeconds = 0,
            startedAtMs = null,
        )
    }

    fun setFocusDurations(focusMin: Int, shortMin: Int, longMin: Int) {
        viewModelScope.launch {
            repository.updatePrefs {
                it.copy(
                    focusMinutes = focusMin.coerceIn(5, 120),
                    shortBreakMinutes = shortMin.coerceIn(1, 30),
                    longBreakMinutes = longMin.coerceIn(5, 60),
                )
            }
            if (!_focusState.value.running) {
                val secs = when (_focusState.value.mode) {
                    "short_break" -> shortMin.coerceIn(1, 30) * 60
                    "long_break" -> longMin.coerceIn(5, 60) * 60
                    else -> focusMin.coerceIn(5, 120) * 60
                }
                _focusState.value = _focusState.value.copy(plannedSeconds = secs, remainingSeconds = secs, elapsedSeconds = 0)
            }
        }
    }

    fun linkFocusTarget(taskId: String?, goalId: String?) {
        _focusState.value = _focusState.value.copy(linkedTaskId = taskId, linkedGoalId = goalId)
    }

    fun startOrResumeFocus() {
        val current = _focusState.value
        if (current.running) return
        val started = current.startedAtMs ?: System.currentTimeMillis()
        _focusState.value = current.copy(running = true, startedAtMs = started)
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_focusState.value.running && _focusState.value.remainingSeconds > 0) {
                delay(1000L)
                val s = _focusState.value
                val nextRemaining = (s.remainingSeconds - 1).coerceAtLeast(0)
                val nextElapsed = s.elapsedSeconds + 1
                _focusState.value = s.copy(remainingSeconds = nextRemaining, elapsedSeconds = nextElapsed)
                if (nextRemaining == 0) {
                    finishFocusSession(reachedTarget = true)
                    break
                }
            }
        }
    }

    fun pauseFocus() {
        timerJob?.cancel()
        _focusState.value = _focusState.value.copy(running = false)
    }

    fun finishFocusSession(reachedTarget: Boolean = false) {
        timerJob?.cancel()
        val s = _focusState.value
        val actual = s.elapsedSeconds
        val started = s.startedAtMs ?: System.currentTimeMillis()
        _focusState.value = FocusTimerUiState(
            mode = s.mode,
            plannedSeconds = s.plannedSeconds,
            remainingSeconds = s.plannedSeconds,
            elapsedSeconds = 0,
            running = false,
            startedAtMs = null,
            linkedTaskId = s.linkedTaskId,
            linkedGoalId = s.linkedGoalId,
        )
        if (actual >= 1) {
            viewModelScope.launch {
                val isCompleted = reachedTarget && actual >= s.plannedSeconds
                repository.recordFocusSession(
                    mode = s.mode,
                    plannedSeconds = s.plannedSeconds,
                    actualSeconds = actual,
                    completed = isCompleted,
                    startedAtMs = started,
                    endedAtMs = System.currentTimeMillis(),
                    taskId = s.linkedTaskId,
                    goalId = s.linkedGoalId,
                )
                refreshAnalytics()
                triggerSync(silent = true)
                _bannerMessage.value = if (isCompleted) "Focus session completed." else "Saved partial session (${actual / 60}m ${actual % 60}s)."
            }
        }
    }

    // ---- NOTES ----
    suspend fun createNoteForEditor(
        title: String = "Untitled",
        folderId: String? = null,
        docType: String = "document",
        initialBlocks: List<NoteBlockDraft> = listOf(NoteBlockDraft(type = NoteBlockType.TEXT, content = "")),
    ): NoteEntity = repository.createNewNote(
        title = title,
        folderId = folderId,
        docType = docType,
        initialBlocks = initialBlocks,
    ).also {
        triggerSync(silent = true)
    }

    suspend fun createNoteFromTemplate(
        template: com.example.data.local.db.NoteTemplateEntity,
        folderId: String? = null,
    ): NoteEntity? = repository.createNoteFromTemplate(template, folderId)?.also {
        triggerSync(silent = true)
    }

    fun saveNote(
        noteId: String,
        title: String,
        category: String,
        pinned: Boolean,
        archived: Boolean,
        blocks: List<NoteBlockDraft>,
        folderId: String? = null,
        favorite: Boolean? = null,
        docType: String? = null,
        styleJson: String? = null,
        updateFolderExplicitly: Boolean = false,
    ) {
        viewModelScope.launch {
            repository.saveNote(
                noteId = noteId,
                title = title,
                category = category,
                pinned = pinned,
                archived = archived,
                blocks = blocks,
                folderId = folderId,
                favorite = favorite,
                docType = docType,
                styleJson = styleJson,
                updateFolderExplicitly = updateFolderExplicitly,
            )
            triggerSync(silent = true)
        }
    }

    fun toggleNoteFavorite(noteId: String, favorite: Boolean) {
        viewModelScope.launch {
            repository.setNoteFavorite(noteId, favorite)
            triggerSync(silent = true)
        }
    }

    fun toggleNotePinned(noteId: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.setNotePinned(noteId, pinned)
            triggerSync(silent = true)
        }
    }

    fun setNoteArchived(noteId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setNoteArchived(noteId, archived)
            triggerSync(silent = true)
        }
    }

    fun moveNoteToFolder(noteId: String, folderId: String?) {
        viewModelScope.launch {
            repository.moveNoteToFolder(noteId, folderId)
            triggerSync(silent = true)
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.moveNoteToTrash(noteId)
            _bannerMessage.value = "Moved to Trash."
            triggerSync(silent = true)
        }
    }

    fun restoreNote(noteId: String) {
        viewModelScope.launch {
            repository.restoreNoteFromTrash(noteId)
            _bannerMessage.value = "Document restored."
            triggerSync(silent = true)
        }
    }

    fun deleteNotePermanently(noteId: String) {
        viewModelScope.launch {
            repository.deleteNotePermanently(noteId)
            _bannerMessage.value = "Document permanently deleted."
            triggerSync(silent = true)
        }
    }

    fun createNoteFolder(name: String) {
        viewModelScope.launch {
            repository.createNoteFolder(name)
        }
    }

    fun renameNoteFolder(folderId: String, name: String) {
        viewModelScope.launch {
            repository.renameNoteFolder(folderId, name)
        }
    }

    fun deleteNoteFolder(folderId: String) {
        viewModelScope.launch {
            repository.deleteNoteFolder(folderId)
        }
    }

    fun saveNoteAsTemplate(
        title: String,
        description: String,
        category: String,
        docType: String,
        blocks: List<NoteBlockDraft>,
    ) {
        viewModelScope.launch {
            repository.saveNoteAsTemplate(title, description, category, docType, blocks)
            _bannerMessage.value = "Saved as reusable template."
        }
    }

    fun deleteUserTemplate(templateId: String) {
        viewModelScope.launch {
            repository.deleteUserTemplate(templateId)
        }
    }

    /**
     * Runs contextual in-editor AI assistant requests through the existing BYOK provider client.
     * Enforces Plus feature gates and daily/weekly usage quotas in business logic.
     */
    suspend fun runNoteAiRequest(
        mode: com.example.data.notes.NoteAiMode,
        userPrompt: String,
        title: String,
        blocks: List<NoteBlockDraft>,
        historyTurns: List<AiChatTurn>,
        isArabicUi: Boolean,
        targetBlockId: String? = null,
        selectionRange: IntRange? = null,
    ): NoteAiCallOutcome {
        val ent = repository.entitlementManager.getEntitlement()
        if (mode == com.example.data.notes.NoteAiMode.REVIEW && !ent.hasFeature(com.example.data.entitlement.PlusFeature.AI_FULL_DOCUMENT_REVIEW)) {
            return NoteAiCallOutcome.RequiresPlus(com.example.data.entitlement.PlusFeature.AI_FULL_DOCUMENT_REVIEW)
        }
        if (mode == com.example.data.notes.NoteAiMode.ORGANIZE && !ent.hasFeature(com.example.data.entitlement.PlusFeature.AI_ADVANCED_GENERATION)) {
            return NoteAiCallOutcome.RequiresPlus(com.example.data.entitlement.PlusFeature.AI_ADVANCED_GENERATION)
        }
        val estimatedTokens = ((userPrompt.length + blocks.sumOf { it.content.length }) / 4).coerceIn(150, 8000)
        val quotaCheck = if (mode == com.example.data.notes.NoteAiMode.REVIEW) {
            repository.usageLimitService.checkFullDocumentReview()
        } else {
            repository.usageLimitService.checkAiRequest(estimatedTokens)
        }
        if (quotaCheck is com.example.data.entitlement.QuotaCheckResult.Denied) {
            return NoteAiCallOutcome.RequiresPlus(quotaCheck.feature, quotaCheck.reason)
        }

        val p = prefs.value
        val provider = AiProviderId.fromId(p.activeAiProvider)
        val apiKey = aiKeyStore.getApiKey(provider.id).orEmpty()
        if (apiKey.isBlank()) {
            return NoteAiCallOutcome.Error("No API key configured for ${provider.displayName}. Open AI Settings to add your key.")
        }

        val baseHash = com.example.data.local.db.NoteSerialization.computeContentHash(title, "general", false, blocks)
        val docCtx = com.example.data.notes.NoteAiProposalEngine.buildDocumentContext(title, blocks)
        val sysPrompt = com.example.data.notes.NoteAiProposalEngine.buildSystemPrompt(mode, docCtx, isArabicUi)
        val turns = historyTurns.takeLast(8) + AiChatTurn(role = "user", content = userPrompt)

        return when (
            val resp = aiClient.complete(
                config = AiRequestConfig(
                    provider = provider,
                    apiKey = apiKey,
                    model = p.activeAiModel,
                    customBaseUrl = p.customAiBaseUrl,
                ),
                systemPrompt = sysPrompt,
                turns = turns,
            )
        ) {
            is com.example.data.ai.AiCompletionResult.Success -> {
                val outTokens = (resp.text.length / 4).coerceAtLeast(1)
                repository.usageLimitService.recordAiUsage(
                    tokensUsed = estimatedTokens + outTokens,
                    isFullReview = mode == com.example.data.notes.NoteAiMode.REVIEW,
                )
                val (cleanText, proposal) = com.example.data.notes.NoteAiProposalEngine.extractProposal(
                    rawResponse = resp.text,
                    mode = mode,
                    baseContentHash = baseHash,
                    currentBlocks = blocks,
                    fallbackTargetBlockId = targetBlockId,
                    selectionRange = selectionRange,
                )
                NoteAiCallOutcome.Success(cleanText, proposal)
            }
            is com.example.data.ai.AiCompletionResult.Error -> NoteAiCallOutcome.Error(resp.message)
        }
    }

    // ---- INBOX & SEARCH ----
    fun captureInbox(content: String) {
        viewModelScope.launch {
            repository.captureInboxItem(content)
            triggerSync(silent = true)
        }
    }

    fun convertInboxToTask(item: InboxItemEntity) {
        viewModelScope.launch {
            repository.convertInboxToTask(item)
            refreshAnalytics()
            triggerSync(silent = true)
            _bannerMessage.value = "Converted to Task."
        }
    }

    fun convertInboxToNote(item: InboxItemEntity, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val note = repository.convertInboxToNote(item)
            onCreated(note.id)
        }
    }

    fun deleteInboxItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteInboxItem(itemId)
            triggerSync(silent = true)
        }
    }

    fun performGlobalSearch(query: String) {
        viewModelScope.launch {
            _searchResults.value = repository.globalSearch(query)
        }
    }

    // ---- ENTITLEMENTS ----
    fun redeemDebugCode(code: String) {
        viewModelScope.launch {
            when (repository.entitlementManager.redeemDebugTestCode(code)) {
                DevCodeResult.Unlocked -> _bannerMessage.value = "Plus unlocked (Debug test entitlement, 30 days)."
                DevCodeResult.NotAvailableInRelease -> _bannerMessage.value = "Test codes are disabled in release builds."
                DevCodeResult.InvalidCode -> _bannerMessage.value = "Invalid test code."
            }
        }
    }

    fun resetSubscriptionToFree() {
        viewModelScope.launch {
            repository.entitlementManager.resetToFree()
            _bannerMessage.value = "Switched to Free tier. Existing Plus notes remain readable."
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            when (val res = repository.entitlementManager.restorePurchases()) {
                com.example.data.entitlement.BillingActionResult.PlayBillingNotConfigured ->
                    _bannerMessage.value = "Google Play Billing is not configured in this build yet."
                is com.example.data.entitlement.BillingActionResult.Restored ->
                    _bannerMessage.value = "Subscription status restored: ${res.status.key}"
                is com.example.data.entitlement.BillingActionResult.Failed ->
                    _bannerMessage.value = "Restore failed: ${res.reason}"
            }
        }
    }

    // ---- EXPORT / IMPORT ----
    suspend fun exportBackupJson(): String = TasheelImportExport.exportJson(db, ownerId)

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            when (val res = TasheelImportExport.importJson(db, ownerId, rawJson)) {
                is ImportResult.Success -> {
                    val s = res.summary
                    _bannerMessage.value = "Imported ${s.tasksImported} tasks, ${s.goalsImported} goals, ${s.notesImported} notes."
                    refreshAnalytics()
                    triggerSync(silent = true)
                }
                is ImportResult.Error -> _bannerMessage.value = "Import failed: ${res.message}"
            }
        }
    }

    // ---- AI ASSISTANT ----
    fun selectConversation(id: String?) {
        _activeConversationId.value = id
    }

    fun startNewConversation() {
        _activeConversationId.value = null
    }

    fun saveAiProviderSettings(provider: AiProviderId, model: String, customBaseUrl: String, newApiKey: String?) {
        viewModelScope.launch {
            if (newApiKey != null && newApiKey.isNotBlank()) {
                aiKeyStore.saveApiKey(provider.id, newApiKey)
            }
            repository.updatePrefs {
                it.copy(
                    activeAiProvider = provider.id,
                    activeAiModel = model.ifBlank { provider.defaultModels.first() },
                    customAiBaseUrl = customBaseUrl.trim(),
                )
            }
            _bannerMessage.value = "AI settings saved locally."
        }
    }

    fun deleteProviderApiKey(provider: AiProviderId) {
        aiKeyStore.deleteApiKey(provider.id)
        _bannerMessage.value = "Removed local API key for ${provider.displayName}."
    }

    fun sendAiMessage(userPrompt: String) {
        val clean = userPrompt.trim()
        if (clean.isEmpty() || _aiBusy.value) return

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _aiBusy.value = true
            val p = prefs.value
            val provider = AiProviderId.fromId(p.activeAiProvider)
            val apiKey = aiKeyStore.getApiKey(provider.id).orEmpty()
            val now = System.currentTimeMillis()
            val convId = _activeConversationId.value ?: "conv_${UUID.randomUUID()}".also { newId ->
                db.aiDao().upsertConversation(
                    AiConversationEntity(
                        id = newId,
                        ownerId = ownerId,
                        title = clean.take(48),
                        providerId = provider.id,
                        modelId = p.activeAiModel,
                        createdAtMs = now,
                        updatedAtMs = now,
                    )
                )
                _activeConversationId.value = newId
            }

            db.aiDao().upsertMessage(
                AiMessageEntity(
                    id = "msg_${UUID.randomUUID()}",
                    ownerId = ownerId,
                    conversationId = convId,
                    role = "user",
                    content = clean,
                    createdAtMs = now,
                )
            )

            if (apiKey.isBlank()) {
                db.aiDao().upsertMessage(
                    AiMessageEntity(
                        id = "msg_${UUID.randomUUID()}",
                        ownerId = ownerId,
                        conversationId = convId,
                        role = "assistant",
                        content = "No API key configured for ${provider.displayName}. Open AI Settings (top-right icon) to add your own key — keys stay encrypted on this device only.",
                        toolStatus = "failed",
                        createdAtMs = System.currentTimeMillis(),
                    )
                )
                _aiBusy.value = false
                return@launch
            }

            val history = db.aiDao().getMessages(ownerId, convId).takeLast(12).map {
                AiChatTurn(role = if (it.role == "assistant") "assistant" else "user", content = it.content)
            }
            val contextSnapshot = aiExecutor.buildCompactContextSnapshot()
            val systemPrompt = TasheelToolRegistry.buildSystemPrompt(contextSnapshot)

            val response = aiClient.complete(
                config = AiRequestConfig(
                    provider = provider,
                    apiKey = apiKey,
                    model = p.activeAiModel,
                    customBaseUrl = p.customAiBaseUrl,
                ),
                systemPrompt = systemPrompt,
                turns = history,
            )

            when (response) {
                is com.example.data.ai.AiCompletionResult.Success -> {
                    val action = response.proposedAction
                    var statusText = response.text
                    var toolStatus: String? = null
                    if (action != null) {
                        if (action.requiresConfirmation) {
                            _pendingAiAction.value = convId to action
                            toolStatus = "pending_confirmation"
                        } else {
                            val exec = aiExecutor.execute(action, convId, userConfirmed = true)
                            toolStatus = if (exec.success) "executed" else "failed"
                            statusText = "$statusText\n\n• ${exec.message}"
                            refreshAnalytics()
                            triggerSync(silent = true)
                        }
                    }
                    db.aiDao().upsertMessage(
                        AiMessageEntity(
                            id = "msg_${UUID.randomUUID()}",
                            ownerId = ownerId,
                            conversationId = convId,
                            role = "assistant",
                            content = statusText,
                            toolName = action?.toolName,
                            toolStatus = toolStatus,
                            createdAtMs = System.currentTimeMillis(),
                        )
                    )
                }

                is com.example.data.ai.AiCompletionResult.Error -> {
                    db.aiDao().upsertMessage(
                        AiMessageEntity(
                            id = "msg_${UUID.randomUUID()}",
                            ownerId = ownerId,
                            conversationId = convId,
                            role = "assistant",
                            content = "Request failed: ${response.message}",
                            toolStatus = "failed",
                            createdAtMs = System.currentTimeMillis(),
                        )
                    )
                }
            }
            _aiBusy.value = false
        }
    }

    fun cancelAiRequest() {
        aiJob?.cancel()
        _aiBusy.value = false
    }

    fun confirmPendingAiAction() {
        val (convId, action) = _pendingAiAction.value ?: return
        _pendingAiAction.value = null
        viewModelScope.launch {
            val exec = aiExecutor.execute(action, convId, userConfirmed = true)
            if (convId != null) {
                db.aiDao().upsertMessage(
                    AiMessageEntity(
                        id = "msg_${UUID.randomUUID()}",
                        ownerId = ownerId,
                        conversationId = convId,
                        role = "assistant",
                        content = exec.message,
                        toolName = action.toolName,
                        toolStatus = if (exec.success) "executed" else "failed",
                        createdAtMs = System.currentTimeMillis(),
                    )
                )
            }
            refreshAnalytics()
            triggerSync(silent = true)
        }
    }

    fun rejectPendingAiAction() {
        val (convId, action) = _pendingAiAction.value ?: return
        _pendingAiAction.value = null
        viewModelScope.launch {
            aiExecutor.logCancelled(convId, action)
            if (convId != null) {
                db.aiDao().upsertMessage(
                    AiMessageEntity(
                        id = "msg_${UUID.randomUUID()}",
                        ownerId = ownerId,
                        conversationId = convId,
                        role = "assistant",
                        content = "Cancelled: ${action.summary}",
                        toolName = action.toolName,
                        toolStatus = "rejected",
                        createdAtMs = System.currentTimeMillis(),
                    )
                )
            }
        }
    }

    fun clearAllLocalGuestData() {
        viewModelScope.launch {
            repository.clearAllLocalDataForOwner()
            refreshAnalytics()
            _bannerMessage.value = "Local guest data cleared."
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        aiJob?.cancel()
        super.onCleared()
    }
}

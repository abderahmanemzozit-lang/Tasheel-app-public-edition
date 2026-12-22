package com.example.data.repository

import com.example.data.entitlement.EntitlementManager
import com.example.data.local.db.FocusSessionEntity
import com.example.data.local.db.GoalEntity
import com.example.data.local.db.GoalMilestoneEntity
import com.example.data.local.db.InboxItemEntity
import com.example.data.local.db.NoteAttachmentEntity
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.NoteEntity
import com.example.data.local.db.ReminderEntity
import com.example.data.local.db.SubtaskEntity
import com.example.data.local.db.SyncStates
import com.example.data.local.db.TasheelDatabase
import com.example.data.local.db.TaskEntity
import com.example.data.local.db.UserPrefsEntity
import com.example.data.notifications.ReminderScheduler
import com.example.data.sync.SyncResult
import com.example.data.sync.TasheelSyncEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.UUID

data class DayMetric(
    val dayLabel: String,
    val value: Int,
)

data class ProgressAnalytics(
    val completedToday: Int = 0,
    val overdueCount: Int = 0,
    val activeTasksCount: Int = 0,
    val completedTasksTotal: Int = 0,
    val completedTasksThisWeek: Int = 0,
    val completedTasksLastWeek: Int = 0,
    val focusMinutesToday: Int = 0,
    val focusMinutesThisWeek: Int = 0,
    val activeGoalsCount: Int = 0,
    val completedGoalsCount: Int = 0,
    val averageGoalProgress: Int = 0,
    val weeklyTasksSeries: List<DayMetric> = emptyList(),
    val weeklyFocusSeries: List<DayMetric> = emptyList(),
    val categoryDistribution: List<DayMetric> = emptyList(),
    val activityGridScores: List<Int> = emptyList(),
)

data class DailyPlanSuggestion(
    val taskId: String,
    val title: String,
    val priority: String,
    val estimatedMinutes: Int,
    val reason: String,
)

data class GlobalSearchResult(
    val type: String, // task | subtask | goal | note
    val id: String,
    val title: String,
    val subtitle: String,
    val parentId: String? = null,
)

class OfflineFirstTasheelRepository(
    private val db: TasheelDatabase,
    private val syncEngine: TasheelSyncEngine,
    private val reminderScheduler: ReminderScheduler?,
    val entitlementManager: EntitlementManager,
    val ownerId: String,
) {
    val usageLimitService: com.example.data.entitlement.UsageLimitService by lazy {
        com.example.data.entitlement.UsageLimitService(db.usageCounterDao(), entitlementManager, ownerId)
    }

    fun observeTasks(): Flow<List<TaskEntity>> = db.taskDao().observeAll(ownerId)
    fun observeSubtasks(): Flow<List<SubtaskEntity>> = db.subtaskDao().observeAll(ownerId)
    fun observeGoals(): Flow<List<GoalEntity>> = db.goalDao().observeAll(ownerId)
    fun observeMilestones(): Flow<List<GoalMilestoneEntity>> = db.goalMilestoneDao().observeAll(ownerId)
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>> = db.focusSessionDao().observeAll(ownerId)
    fun observeNotes(): Flow<List<NoteEntity>> = db.noteDao().observeAll(ownerId)
    fun observeTrashedNotes(): Flow<List<NoteEntity>> = db.noteDao().observeTrashed(ownerId)
    fun observeNoteFolders(): Flow<List<com.example.data.local.db.NoteFolderEntity>> = db.noteFolderDao().observeAll(ownerId)
    fun observeNoteTemplates(): Flow<List<com.example.data.local.db.NoteTemplateEntity>> = db.noteTemplateDao().observeAvailable(ownerId)
    fun observeNoteVersions(noteId: String): Flow<List<com.example.data.local.db.NoteVersionEntity>> = db.noteVersionDao().observeForNote(ownerId, noteId)
    fun observeInbox(): Flow<List<InboxItemEntity>> = db.inboxDao().observeAll(ownerId)
    fun observeReminders(): Flow<List<ReminderEntity>> = db.reminderDao().observeAll(ownerId)
    fun observePendingSyncCount(): Flow<Int> = db.syncQueueDao().observePendingCount(ownerId)
    fun observePrefs(): Flow<UserPrefsEntity> = db.prefsDao().observePrefs(ownerId).map {
        it ?: UserPrefsEntity(ownerId = ownerId)
    }

    fun observeNoteBlocks(noteId: String): Flow<List<NoteBlockDraft>> =
        db.noteDao().observeBlocks(ownerId, noteId).map { entities ->
            entities.map {
                NoteBlockDraft(
                    id = it.id,
                    type = NoteBlockType.fromKey(it.blockType),
                    content = it.content,
                    payloadJson = it.payloadJson,
                )
            }
        }

    suspend fun getNoteById(noteId: String): NoteEntity? = db.noteDao().getById(ownerId, noteId)

    suspend fun getNoteBlocks(noteId: String): List<NoteBlockDraft> =
        db.noteDao().getBlocks(ownerId, noteId).map {
            NoteBlockDraft(
                id = it.id,
                type = NoteBlockType.fromKey(it.blockType),
                content = it.content,
                payloadJson = it.payloadJson,
            )
        }

    suspend fun getTotalAttachmentBytes(): Long = db.noteDao().getTotalAttachmentBytes(ownerId)

    suspend fun syncNow(): SyncResult = syncEngine.syncNow()

    suspend fun updatePrefs(transform: (UserPrefsEntity) -> UserPrefsEntity) {
        val current = db.prefsDao().getPrefs(ownerId) ?: UserPrefsEntity(ownerId = ownerId)
        db.prefsDao().upsertPrefs(transform(current).copy(ownerId = ownerId, updatedAtMs = System.currentTimeMillis()))
    }

    // ---- TASKS & SUBTASKS ----
    suspend fun createTask(
        title: String,
        description: String = "",
        priority: String = "medium",
        category: String = "general",
        startDateMs: Long? = null,
        dueDateMs: Long? = null,
        estimatedMinutes: Int = 30,
        isDailyPriority: Boolean = false,
        reminderAtMs: Long? = null,
        recurrenceRule: String = "none",
        goalId: String? = null,
        subtasks: List<String> = emptyList(),
    ): TaskEntity? {
        val cleanTitle = title.trim().take(160)
        if (cleanTitle.isEmpty()) return null
        val now = System.currentTimeMillis()
        val id = "task_${UUID.randomUUID()}"
        val task = TaskEntity(
            id = id,
            ownerId = ownerId,
            title = cleanTitle,
            description = description.trim().take(2000),
            priority = priority.takeIf { it in listOf("low", "medium", "high") } ?: "medium",
            status = "todo",
            category = category.trim().ifBlank { "general" }.take(60),
            startDateMs = startDateMs,
            dueDateMs = dueDateMs,
            estimatedMinutes = estimatedMinutes.coerceIn(1, 1440),
            isDailyPriority = isDailyPriority,
            reminderAtMs = reminderAtMs,
            recurrenceRule = recurrenceRule.takeIf { it in listOf("none", "daily", "weekdays", "weekly", "monthly") } ?: "none",
            goalId = goalId?.takeIf { it.isNotBlank() },
            createdAtMs = now,
            updatedAtMs = now,
            syncState = SyncStates.PENDING_UPSERT,
        )
        db.taskDao().upsert(task)
        val subEntities = subtasks.mapNotNull { it.trim().take(160).takeIf(String::isNotEmpty) }
            .mapIndexed { idx, sTitle ->
                SubtaskEntity(
                    id = "sub_${UUID.randomUUID()}",
                    ownerId = ownerId,
                    taskId = id,
                    title = sTitle,
                    sortOrder = idx,
                    createdAtMs = now,
                    updatedAtMs = now,
                )
            }
        if (subEntities.isNotEmpty()) db.subtaskDao().upsertAll(subEntities)
        if (reminderAtMs != null) scheduleTaskReminder(task, reminderAtMs)
        if (task.goalId != null) recomputeGoalProgress(task.goalId)
        syncEngine.enqueue("tasks", id, "upsert")
        return task
    }

    suspend fun updateTask(task: TaskEntity): TaskEntity {
        val now = System.currentTimeMillis()
        val existing = db.taskDao().getById(ownerId, task.id)
        val updated = task.copy(
            ownerId = ownerId,
            title = task.title.trim().ifBlank { existing?.title ?: "Task" }.take(160),
            description = task.description.trim().take(2000),
            estimatedMinutes = task.estimatedMinutes.coerceIn(1, 1440),
            status = when {
                task.archived -> "archived"
                task.completed -> "completed"
                task.status == "in_progress" -> "in_progress"
                else -> "todo"
            },
            completedAtMs = if (task.completed) (existing?.completedAtMs ?: now) else null,
            createdAtMs = existing?.createdAtMs ?: now,
            updatedAtMs = now,
            syncState = SyncStates.PENDING_UPSERT,
        )
        db.taskDao().upsert(updated)
        if (updated.reminderAtMs != null && !updated.completed && !updated.archived) {
            scheduleTaskReminder(updated, updated.reminderAtMs)
        } else {
            reminderScheduler?.cancelReminder("task_${updated.id}")
            db.reminderDao().deleteByTarget(ownerId, updated.id)
        }
        val affectedGoals = setOfNotNull(existing?.goalId, updated.goalId)
        affectedGoals.forEach { recomputeGoalProgress(it) }
        syncEngine.enqueue("tasks", updated.id, "upsert")
        return updated
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): TaskEntity? {
        val existing = db.taskDao().getById(ownerId, taskId) ?: return null
        val updated = updateTask(existing.copy(completed = completed))
        // Handle recurring task generation on completion
        if (completed && existing.recurrenceRule != "none") {
            val nextDue = computeNextRecurrence(existing.dueDateMs ?: System.currentTimeMillis(), existing.recurrenceRule)
            createTask(
                title = existing.title,
                description = existing.description,
                priority = existing.priority,
                category = existing.category,
                dueDateMs = nextDue,
                estimatedMinutes = existing.estimatedMinutes,
                recurrenceRule = existing.recurrenceRule,
                goalId = existing.goalId,
            )
        }
        return updated
    }

    suspend fun addSubtask(taskId: String, title: String) {
        val clean = title.trim().take(160)
        if (clean.isEmpty()) return
        val existing = db.subtaskDao().getByTask(ownerId, taskId)
        val now = System.currentTimeMillis()
        db.subtaskDao().upsert(
            SubtaskEntity(
                id = "sub_${UUID.randomUUID()}",
                ownerId = ownerId,
                taskId = taskId,
                title = clean,
                sortOrder = existing.size,
                createdAtMs = now,
                updatedAtMs = now,
            )
        )
        syncEngine.enqueue("tasks", taskId, "upsert")
    }

    suspend fun toggleSubtask(subtask: SubtaskEntity, completed: Boolean) {
        db.subtaskDao().upsert(subtask.copy(completed = completed, updatedAtMs = System.currentTimeMillis()))
        syncEngine.enqueue("tasks", subtask.taskId, "upsert")
    }

    suspend fun deleteSubtask(subtask: SubtaskEntity) {
        db.subtaskDao().softDelete(ownerId, subtask.id, System.currentTimeMillis())
        syncEngine.enqueue("tasks", subtask.taskId, "upsert")
    }

    suspend fun archiveTask(taskId: String, archived: Boolean) {
        val existing = db.taskDao().getById(ownerId, taskId) ?: return
        updateTask(existing.copy(archived = archived))
    }

    suspend fun deleteTask(taskId: String) {
        val existing = db.taskDao().getById(ownerId, taskId) ?: return
        db.taskDao().softDelete(ownerId, taskId, System.currentTimeMillis())
        reminderScheduler?.cancelReminder("task_$taskId")
        db.reminderDao().deleteByTarget(ownerId, taskId)
        existing.goalId?.let { recomputeGoalProgress(it) }
        syncEngine.enqueue("tasks", taskId, "delete")
    }

    // ---- GOALS & MILESTONES ----
    suspend fun createGoal(
        title: String,
        description: String = "",
        termType: String = "short",
        category: String = "personal",
        targetDateMs: Long? = null,
        milestones: List<String> = emptyList(),
    ): GoalEntity? {
        val clean = title.trim().take(160)
        if (clean.isEmpty()) return null
        val now = System.currentTimeMillis()
        val id = "goal_${UUID.randomUUID()}"
        val goal = GoalEntity(
            id = id,
            ownerId = ownerId,
            title = clean,
            description = description.trim().take(2000),
            termType = if (termType == "long") "long" else "short",
            category = category.trim().ifBlank { "personal" }.take(60),
            startDateMs = now,
            targetDateMs = targetDateMs,
            manualProgressPercent = 0,
            progressPercent = 0,
            completed = false,
            createdAtMs = now,
            updatedAtMs = now,
            syncState = SyncStates.PENDING_UPSERT,
        )
        db.goalDao().upsert(goal)
        val msEntities = milestones.mapNotNull { it.trim().take(160).takeIf(String::isNotEmpty) }
            .mapIndexed { idx, mTitle ->
                GoalMilestoneEntity(
                    id = "ms_${UUID.randomUUID()}",
                    ownerId = ownerId,
                    goalId = id,
                    title = mTitle,
                    sortOrder = idx,
                    createdAtMs = now,
                    updatedAtMs = now,
                )
            }
        if (msEntities.isNotEmpty()) db.goalMilestoneDao().upsertAll(msEntities)
        syncEngine.enqueue("goals", id, "upsert")
        return goal
    }

    suspend fun updateGoal(goal: GoalEntity) {
        val now = System.currentTimeMillis()
        val existing = db.goalDao().getById(ownerId, goal.id)
        db.goalDao().upsert(
            goal.copy(
                ownerId = ownerId,
                title = goal.title.trim().ifBlank { existing?.title ?: "Goal" }.take(160),
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now,
                syncState = SyncStates.PENDING_UPSERT,
            )
        )
        recomputeGoalProgress(goal.id)
        syncEngine.enqueue("goals", goal.id, "upsert")
    }

    suspend fun updateGoalManualProgress(goalId: String, progress: Int) {
        val existing = db.goalDao().getById(ownerId, goalId) ?: return
        val clamped = progress.coerceIn(0, 100)
        db.goalDao().upsert(
            existing.copy(
                manualProgressPercent = clamped,
                progressPercent = clamped,
                completed = clamped == 100,
                updatedAtMs = System.currentTimeMillis(),
                syncState = SyncStates.PENDING_UPSERT,
            )
        )
        syncEngine.enqueue("goals", goalId, "upsert")
    }

    suspend fun addMilestone(goalId: String, title: String) {
        val clean = title.trim().take(160)
        if (clean.isEmpty()) return
        val existing = db.goalMilestoneDao().getByGoal(ownerId, goalId)
        val now = System.currentTimeMillis()
        db.goalMilestoneDao().upsert(
            GoalMilestoneEntity(
                id = "ms_${UUID.randomUUID()}",
                ownerId = ownerId,
                goalId = goalId,
                title = clean,
                sortOrder = existing.size,
                createdAtMs = now,
                updatedAtMs = now,
            )
        )
        recomputeGoalProgress(goalId)
        syncEngine.enqueue("goals", goalId, "upsert")
    }

    suspend fun toggleMilestone(milestone: GoalMilestoneEntity, completed: Boolean) {
        db.goalMilestoneDao().upsert(milestone.copy(completed = completed, updatedAtMs = System.currentTimeMillis()))
        recomputeGoalProgress(milestone.goalId)
        syncEngine.enqueue("goals", milestone.goalId, "upsert")
    }

    suspend fun deleteMilestone(milestone: GoalMilestoneEntity) {
        db.goalMilestoneDao().softDelete(ownerId, milestone.id, System.currentTimeMillis())
        recomputeGoalProgress(milestone.goalId)
        syncEngine.enqueue("goals", milestone.goalId, "upsert")
    }

    suspend fun deleteGoal(goalId: String) {
        db.goalDao().softDelete(ownerId, goalId, System.currentTimeMillis())
        syncEngine.enqueue("goals", goalId, "delete")
    }

    suspend fun recomputeGoalProgress(goalId: String) {
        val goal = db.goalDao().getById(ownerId, goalId) ?: return
        val milestones = db.goalMilestoneDao().getByGoal(ownerId, goalId)
        val linkedTasks = db.taskDao().getByGoalId(ownerId, goalId).filter { !it.archived }
        val totalParts = milestones.size + linkedTasks.size
        val computed = if (totalParts == 0) {
            goal.manualProgressPercent.coerceIn(0, 100)
        } else {
            val doneParts = milestones.count { it.completed } + linkedTasks.count { it.completed }
            ((doneParts.toFloat() / totalParts.toFloat()) * 100f).toInt().coerceIn(0, 100)
        }
        db.goalDao().upsert(
            goal.copy(
                progressPercent = computed,
                completed = computed == 100,
                updatedAtMs = System.currentTimeMillis(),
                syncState = SyncStates.PENDING_UPSERT,
            )
        )
    }

    // ---- FOCUS SESSIONS ----
    suspend fun recordFocusSession(
        mode: String,
        plannedSeconds: Int,
        actualSeconds: Int,
        completed: Boolean,
        startedAtMs: Long,
        endedAtMs: Long,
        taskId: String? = null,
        goalId: String? = null,
        label: String = "",
    ): FocusSessionEntity {
        val safeActual = actualSeconds.coerceIn(0, 14400)
        val safePlanned = plannedSeconds.coerceIn(60, 14400)
        // Strict rule: never mark an unfinished session as completed unless it genuinely finished
        val isActuallyComplete = completed && safeActual >= 1
        val now = System.currentTimeMillis()
        val id = "focus_${UUID.randomUUID()}"
        val session = FocusSessionEntity(
            id = id,
            ownerId = ownerId,
            mode = mode.takeIf { it in listOf("focus", "short_break", "long_break") } ?: "focus",
            plannedSeconds = safePlanned,
            actualSeconds = safeActual,
            completed = isActuallyComplete,
            taskId = taskId?.takeIf { it.isNotBlank() },
            goalId = goalId?.takeIf { it.isNotBlank() },
            label = label.trim().take(120),
            startedAtMs = startedAtMs,
            endedAtMs = maxOf(endedAtMs, startedAtMs),
            createdAtMs = now,
            updatedAtMs = now,
            syncState = SyncStates.PENDING_UPSERT,
        )
        db.focusSessionDao().upsert(session)
        syncEngine.enqueue("focus_sessions", id, "upsert")
        return session
    }

    // ---- NOTES & BLOCK EDITOR (Stable ID + Idempotent Autosave) ----
    suspend fun createNewNote(
        title: String = "Untitled",
        category: String = "general",
        folderId: String? = null,
        docType: String = "document",
        initialBlocks: List<NoteBlockDraft> = listOf(NoteBlockDraft(type = NoteBlockType.TEXT, content = "")),
    ): NoteEntity {
        val now = System.currentTimeMillis()
        val stableId = "note_${UUID.randomUUID()}"
        val saved = db.noteDao().saveNoteWithBlocksIdempotent(
            ownerId = ownerId,
            noteId = stableId,
            title = title,
            category = category,
            pinned = false,
            archived = false,
            blocks = initialBlocks,
            nowMs = now,
            folderId = folderId,
            favorite = false,
            docType = docType,
            updateFolderExplicitly = true,
        )
        syncEngine.enqueue("notes", stableId, "upsert")
        return saved
    }

    suspend fun saveNote(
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
    ): NoteEntity {
        val existing = db.noteDao().getById(ownerId, noteId)
        val saved = db.noteDao().saveNoteWithBlocksIdempotent(
            ownerId = ownerId,
            noteId = noteId,
            title = title,
            category = category,
            pinned = pinned,
            archived = archived,
            blocks = blocks,
            nowMs = System.currentTimeMillis(),
            folderId = folderId,
            favorite = favorite,
            docType = docType,
            styleJson = styleJson,
            updateFolderExplicitly = updateFolderExplicitly,
        )
        if (existing == null || existing.contentHash != saved.contentHash || existing.archived != saved.archived) {
            syncEngine.enqueue("notes", noteId, "upsert")
        }
        return saved
    }

    suspend fun setNoteFavorite(noteId: String, favorite: Boolean) {
        db.noteDao().setFavorite(ownerId, noteId, favorite, System.currentTimeMillis())
        syncEngine.enqueue("notes", noteId, "upsert")
    }

    suspend fun setNotePinned(noteId: String, pinned: Boolean) {
        db.noteDao().setPinned(ownerId, noteId, pinned, System.currentTimeMillis())
        syncEngine.enqueue("notes", noteId, "upsert")
    }

    suspend fun setNoteArchived(noteId: String, archived: Boolean) {
        db.noteDao().setArchived(ownerId, noteId, archived, System.currentTimeMillis())
        syncEngine.enqueue("notes", noteId, "upsert")
    }

    suspend fun moveNoteToFolder(noteId: String, folderId: String?) {
        db.noteDao().moveToFolder(ownerId, noteId, folderId, System.currentTimeMillis())
        syncEngine.enqueue("notes", noteId, "upsert")
    }

    suspend fun moveNoteToTrash(noteId: String) {
        db.noteDao().moveToTrash(ownerId, noteId, System.currentTimeMillis())
        syncEngine.enqueue("notes", noteId, "upsert")
    }

    suspend fun restoreNoteFromTrash(noteId: String) {
        db.noteDao().restoreFromTrash(ownerId, noteId, System.currentTimeMillis())
        syncEngine.enqueue("notes", noteId, "upsert")
    }

    suspend fun deleteNotePermanently(noteId: String) {
        db.noteDao().softDelete(ownerId, noteId, System.currentTimeMillis())
        db.noteVersionDao().deleteForNote(ownerId, noteId)
        syncEngine.enqueue("notes", noteId, "delete")
    }

    // ---- FOLDERS ----
    suspend fun createNoteFolder(rawName: String): com.example.data.local.db.NoteFolderEntity? {
        val clean = rawName.trim().take(60)
        if (clean.isEmpty()) return null
        val existing = db.noteFolderDao().getAllActive(ownerId)
        val now = System.currentTimeMillis()
        val folder = com.example.data.local.db.NoteFolderEntity(
            id = "fld_${UUID.randomUUID()}",
            ownerId = ownerId,
            name = clean,
            sortOrder = existing.size,
            createdAtMs = now,
            updatedAtMs = now,
        )
        db.noteFolderDao().upsert(folder)
        return folder
    }

    suspend fun renameNoteFolder(folderId: String, rawName: String) {
        val clean = rawName.trim().take(60)
        if (clean.isEmpty()) return
        val existing = db.noteFolderDao().getById(ownerId, folderId) ?: return
        db.noteFolderDao().upsert(existing.copy(name = clean, updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun deleteNoteFolder(folderId: String) {
        val now = System.currentTimeMillis()
        db.noteDao().clearFolderFromNotes(ownerId, folderId, now)
        db.noteFolderDao().softDelete(ownerId, folderId, now)
    }

    // ---- TEMPLATES ----
    suspend fun saveNoteAsTemplate(
        title: String,
        description: String,
        category: String,
        docType: String,
        blocks: List<NoteBlockDraft>,
    ): com.example.data.local.db.NoteTemplateEntity {
        val now = System.currentTimeMillis()
        val tpl = com.example.data.local.db.NoteTemplateEntity(
            id = "utpl_${UUID.randomUUID()}",
            ownerId = ownerId,
            title = title.trim().ifBlank { "My Template" }.take(80),
            description = description.trim().take(160),
            category = category.trim().ifBlank { "general" },
            docType = docType,
            blocksJson = com.example.data.local.db.NoteSerialization.encodeBlocksJson(blocks),
            isPlus = false,
            isBuiltIn = false,
            createdAtMs = now,
            updatedAtMs = now,
        )
        db.noteTemplateDao().upsert(tpl)
        return tpl
    }

    suspend fun deleteUserTemplate(templateId: String) {
        db.noteTemplateDao().deleteUserTemplate(ownerId, templateId)
    }

    suspend fun createNoteFromTemplate(
        template: com.example.data.local.db.NoteTemplateEntity,
        folderId: String? = null,
    ): NoteEntity? {
        if (template.isPlus && !entitlementManager.requireFeature(com.example.data.entitlement.PlusFeature.ADVANCED_TEMPLATES)) {
            return null
        }
        val freshBlocks = com.example.data.local.db.NoteSerialization.decodeBlocksJson(template.blocksJson)
            .map { it.copy(id = "blk_${UUID.randomUUID()}") }
            .ifEmpty { listOf(NoteBlockDraft(type = NoteBlockType.TEXT, content = "")) }
        return createNewNote(
            title = template.title,
            category = template.category,
            folderId = folderId,
            docType = template.docType,
            initialBlocks = freshBlocks,
        )
    }

    // ---- VERSION HISTORY (Plus enforced in business logic) ----
    suspend fun saveVersionSnapshot(
        noteId: String,
        title: String,
        blocks: List<NoteBlockDraft>,
        label: String = "",
        isSnapshot: Boolean = true,
    ): com.example.data.local.db.NoteVersionEntity? {
        if (!entitlementManager.requireFeature(com.example.data.entitlement.PlusFeature.VERSION_HISTORY)) {
            return null
        }
        val hash = com.example.data.local.db.NoteSerialization.computeContentHash(title, "general", false, blocks)
        val latest = db.noteVersionDao().getForNote(ownerId, noteId).firstOrNull()
        if (!isSnapshot && latest != null && latest.contentHash == hash) return latest
        val now = System.currentTimeMillis()
        val version = com.example.data.local.db.NoteVersionEntity(
            id = "ver_${UUID.randomUUID()}",
            ownerId = ownerId,
            noteId = noteId,
            label = label.trim().take(80),
            title = title.trim().ifBlank { "Untitled" }.take(120),
            blocksJson = com.example.data.local.db.NoteSerialization.encodeBlocksJson(blocks),
            contentHash = hash,
            isSnapshot = isSnapshot,
            createdAtMs = now,
        )
        db.noteVersionDao().upsert(version)
        return version
    }

    suspend fun getNoteVersions(noteId: String): List<com.example.data.local.db.NoteVersionEntity> =
        db.noteVersionDao().getForNote(ownerId, noteId)

    suspend fun searchNotesFullText(rawQuery: String): Set<String> {
        val q = rawQuery.trim()
        if (q.isEmpty()) return emptySet()
        val matchedIds = mutableSetOf<String>()
        db.noteDao().searchNotes(ownerId, q).forEach { matchedIds += it.id }
        db.noteDao().searchBlocks(ownerId, q).forEach { matchedIds += it.noteId }
        return matchedIds
    }

    suspend fun saveAttachmentMetadata(
        noteId: String,
        blockId: String,
        displayName: String,
        mimeType: String,
        localUri: String,
        sizeBytes: Long,
    ) {
        db.noteDao().upsertAttachment(
            NoteAttachmentEntity(
                id = "att_${UUID.randomUUID()}",
                ownerId = ownerId,
                noteId = noteId,
                blockId = blockId,
                displayName = displayName,
                mimeType = mimeType,
                localUri = localUri,
                sizeBytes = sizeBytes,
                createdAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun removeAttachmentMetadata(noteId: String, blockId: String) {
        db.noteDao().deleteAttachmentForBlock(ownerId, noteId, blockId)
    }

    suspend fun deleteNote(noteId: String) {
        // Default Home delete moves to Trash safely so users can restore accidentally deleted notes
        moveNoteToTrash(noteId)
    }

    // ---- QUICK INBOX ----
    suspend fun captureInboxItem(rawContent: String): InboxItemEntity? {
        val clean = rawContent.trim().take(1000)
        if (clean.isEmpty()) return null
        val now = System.currentTimeMillis()
        val item = InboxItemEntity(
            id = "inbox_${UUID.randomUUID()}",
            ownerId = ownerId,
            content = clean,
            createdAtMs = now,
            updatedAtMs = now,
            syncState = SyncStates.PENDING_UPSERT,
        )
        db.inboxDao().upsert(item)
        syncEngine.enqueue("inbox", item.id, "upsert")
        return item
    }

    suspend fun convertInboxToTask(item: InboxItemEntity): TaskEntity? {
        val task = createTask(title = item.content.take(120), description = if (item.content.length > 120) item.content else "") ?: return null
        db.inboxDao().upsert(
            item.copy(
                processed = true,
                convertedType = "task",
                convertedId = task.id,
                updatedAtMs = System.currentTimeMillis(),
                syncState = SyncStates.PENDING_UPSERT,
            )
        )
        syncEngine.enqueue("inbox", item.id, "upsert")
        return task
    }

    suspend fun convertInboxToNote(item: InboxItemEntity): NoteEntity {
        val note = createNewNote(
            title = item.content.lines().firstOrNull()?.take(80).orEmpty().ifBlank { "Quick Note" },
            initialBlocks = listOf(NoteBlockDraft(type = NoteBlockType.TEXT, content = item.content)),
        )
        db.inboxDao().upsert(
            item.copy(
                processed = true,
                convertedType = "note",
                convertedId = note.id,
                updatedAtMs = System.currentTimeMillis(),
                syncState = SyncStates.PENDING_UPSERT,
            )
        )
        syncEngine.enqueue("inbox", item.id, "upsert")
        return note
    }

    suspend fun deleteInboxItem(itemId: String) {
        db.inboxDao().softDelete(ownerId, itemId, System.currentTimeMillis())
        syncEngine.enqueue("inbox", itemId, "delete")
    }

    // ---- GLOBAL SEARCH ----
    suspend fun globalSearch(rawQuery: String): List<GlobalSearchResult> {
        val q = rawQuery.trim()
        if (q.isEmpty()) return emptyList()
        val results = mutableListOf<GlobalSearchResult>()
        db.taskDao().search(ownerId, q).forEach {
            results += GlobalSearchResult("task", it.id, it.title, it.category)
        }
        db.subtaskDao().search(ownerId, q).forEach {
            results += GlobalSearchResult("subtask", it.id, it.title, "Subtask", parentId = it.taskId)
        }
        db.goalDao().search(ownerId, q).forEach {
            results += GlobalSearchResult("goal", it.id, it.title, "${it.progressPercent}%")
        }
        val notesById = db.noteDao().getAllActive(ownerId).associateBy { it.id }
        val seenNotes = mutableSetOf<String>()
        db.noteDao().searchNotes(ownerId, q).forEach {
            seenNotes += it.id
            results += GlobalSearchResult("note", it.id, it.title, it.previewText.take(80))
        }
        db.noteDao().searchBlocks(ownerId, q).forEach { b ->
            val parent = notesById[b.noteId] ?: return@forEach
            if (seenNotes.add(parent.id)) {
                results += GlobalSearchResult("note", parent.id, parent.title, b.content.take(80))
            }
        }
        return results
    }

    // ---- ANALYTICS & SMART DAILY PLAN ----
    suspend fun computeAnalytics(nowMs: Long = System.currentTimeMillis()): ProgressAnalytics {
        val tasks = db.taskDao().getAllActive(ownerId)
        val goals = db.goalDao().getAllActive(ownerId).filter { !it.archived }
        val sessions = db.focusSessionDao().getAll(ownerId).filter { it.mode == "focus" }

        val startOfToday = startOfDay(nowMs)
        val dayMs = 24L * 60L * 60L * 1000L
        val weekStart = startOfToday - 6L * dayMs
        val lastWeekStart = weekStart - 7L * dayMs

        val completedToday = tasks.count { it.completed && (it.completedAtMs ?: 0L) >= startOfToday }
        val overdue = tasks.count { !it.completed && !it.archived && it.dueDateMs != null && it.dueDateMs < startOfToday }
        val completedThisWeek = tasks.count { it.completed && (it.completedAtMs ?: 0L) >= weekStart }
        val completedLastWeek = tasks.count {
            val c = it.completedAtMs ?: 0L
            it.completed && c in lastWeekStart until weekStart
        }

        val focusTodaySec = sessions.filter { it.startedAtMs >= startOfToday }.sumOf { it.actualSeconds }
        val focusWeekSec = sessions.filter { it.startedAtMs >= weekStart }.sumOf { it.actualSeconds }

        val weeklyTasks = (6 downTo 0).map { offset ->
            val dStart = startOfToday - offset * dayMs
            val dEnd = dStart + dayMs
            val count = tasks.count { it.completed && (it.completedAtMs ?: 0L) in dStart until dEnd }
            DayMetric(shortDayLabel(dStart), count)
        }
        val weeklyFocus = (6 downTo 0).map { offset ->
            val dStart = startOfToday - offset * dayMs
            val dEnd = dStart + dayMs
            val mins = sessions.filter { it.startedAtMs in dStart until dEnd }.sumOf { it.actualSeconds } / 60
            DayMetric(shortDayLabel(dStart), mins)
        }
        val categoryDist = tasks.filter { !it.archived }
            .groupBy { it.category.ifBlank { "general" } }
            .map { (cat, list) -> DayMetric(cat, list.size) }
            .sortedByDescending { it.value }
            .take(5)

        val activityGridScores = (83 downTo 0).map { offset ->
            val dStart = startOfToday - offset * dayMs
            val dEnd = dStart + dayMs
            val taskCount = tasks.count { it.completed && (it.completedAtMs ?: 0L) in dStart until dEnd }
            val focusUnits = sessions.count { it.startedAtMs in dStart until dEnd && it.actualSeconds >= 300 }
            taskCount + focusUnits
        }

        return ProgressAnalytics(
            completedToday = completedToday,
            overdueCount = overdue,
            activeTasksCount = tasks.count { !it.completed && !it.archived },
            completedTasksTotal = tasks.count { it.completed },
            completedTasksThisWeek = completedThisWeek,
            completedTasksLastWeek = completedLastWeek,
            focusMinutesToday = focusTodaySec / 60,
            focusMinutesThisWeek = focusWeekSec / 60,
            activeGoalsCount = goals.count { !it.completed },
            completedGoalsCount = goals.count { it.completed },
            averageGoalProgress = if (goals.isEmpty()) 0 else goals.sumOf { it.progressPercent } / goals.size,
            weeklyTasksSeries = weeklyTasks,
            weeklyFocusSeries = weeklyFocus,
            categoryDistribution = categoryDist,
            activityGridScores = activityGridScores,
        )
    }

    /**
     * Generates a realistic Smart Daily Plan using ONLY the user's real tasks, priorities,
     * deadlines, estimated durations, and user-provided available time.
     */
    suspend fun generateSmartDailyPlan(availableMinutes: Int, nowMs: Long = System.currentTimeMillis()): List<DailyPlanSuggestion> {
        val budget = availableMinutes.coerceIn(15, 720)
        val startOfToday = startOfDay(nowMs)
        val candidates = db.taskDao().getAllActive(ownerId)
            .filter { !it.completed && !it.archived }
            .sortedWith(
                compareByDescending<TaskEntity> { it.isDailyPriority }
                    .thenByDescending { it.dueDateMs != null && it.dueDateMs < startOfToday }
                    .thenBy {
                        when (it.priority) {
                            "high" -> 0
                            "medium" -> 1
                            else -> 2
                        }
                    }
                    .thenBy { it.dueDateMs ?: Long.MAX_VALUE }
            )
        var used = 0
        val result = mutableListOf<DailyPlanSuggestion>()
        for (task in candidates) {
            val est = task.estimatedMinutes.coerceIn(5, 240)
            if (used + est <= budget || result.isEmpty()) {
                val reason = when {
                    task.isDailyPriority -> "Marked as daily priority"
                    task.dueDateMs != null && task.dueDateMs < startOfToday -> "Overdue deadline"
                    task.priority == "high" -> "High priority"
                    else -> "Fits available time"
                }
                result += DailyPlanSuggestion(task.id, task.title, task.priority, est, reason)
                used += est
            }
            if (used >= budget) break
        }
        return result
    }

    suspend fun clearAllLocalDataForOwner() {
        db.taskDao().deleteAllForOwner(ownerId)
        db.subtaskDao().deleteAllForOwner(ownerId)
        db.goalDao().deleteAllForOwner(ownerId)
        db.goalMilestoneDao().deleteAllForOwner(ownerId)
        db.focusSessionDao().deleteAllForOwner(ownerId)
        db.noteDao().deleteAllNotesForOwner(ownerId)
        db.noteDao().deleteAllBlocksForOwner(ownerId)
        db.noteDao().deleteAllAttachmentsForOwner(ownerId)
        db.noteFolderDao().deleteAllForOwner(ownerId)
        db.noteTemplateDao().deleteAllUserTemplates(ownerId)
        db.noteVersionDao().deleteAllForOwner(ownerId)
        db.usageCounterDao().deleteAllForOwner(ownerId)
        db.reminderDao().deleteAllForOwner(ownerId)
        db.inboxDao().deleteAllForOwner(ownerId)
        db.aiDao().deleteAllConversations(ownerId)
        db.aiDao().deleteAllMessages(ownerId)
        db.aiDao().deleteAllActionLogs(ownerId)
        db.syncQueueDao().clearForOwner(ownerId)
        reminderScheduler?.cancelAll()
    }

    private suspend fun scheduleTaskReminder(task: TaskEntity, triggerAtMs: Long) {
        val scheduled = reminderScheduler?.scheduleReminder(
            uniqueKey = "task_${task.id}",
            title = task.title,
            message = task.description.ifBlank { "Tasheel task reminder" },
            triggerAtMs = triggerAtMs,
        ) ?: false
        if (scheduled) {
            db.reminderDao().upsert(
                ReminderEntity(
                    id = "rem_task_${task.id}",
                    ownerId = ownerId,
                    targetType = "task",
                    targetId = task.id,
                    title = task.title,
                    message = task.description,
                    triggerAtMs = triggerAtMs,
                    recurrenceRule = task.recurrenceRule,
                    enabled = true,
                    createdAtMs = System.currentTimeMillis(),
                    updatedAtMs = System.currentTimeMillis(),
                )
            )
        }
    }

    private fun computeNextRecurrence(baseMs: Long, rule: String): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = maxOf(baseMs, System.currentTimeMillis()) }
        when (rule) {
            "daily" -> cal.add(Calendar.DAY_OF_YEAR, 1)
            "weekdays" -> {
                do {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                } while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY)
            }
            "weekly" -> cal.add(Calendar.DAY_OF_YEAR, 7)
            "monthly" -> cal.add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    companion object {
        fun startOfDay(ms: Long): Long = Calendar.getInstance().apply {
            timeInMillis = ms
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        fun endOfDay(ms: Long): Long = startOfDay(ms) + 24L * 60L * 60L * 1000L - 1L

        fun shortDayLabel(ms: Long): String {
            val cal = Calendar.getInstance().apply { timeInMillis = ms }
            return when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "M"
                Calendar.TUESDAY -> "T"
                Calendar.WEDNESDAY -> "W"
                Calendar.THURSDAY -> "Th"
                Calendar.FRIDAY -> "F"
                Calendar.SATURDAY -> "Sa"
                else -> "Su"
            }
        }
    }
}

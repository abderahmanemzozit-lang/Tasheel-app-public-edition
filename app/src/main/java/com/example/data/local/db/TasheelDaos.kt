package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE ownerId = :ownerId AND deletedAtMs IS NULL ORDER BY archived ASC, completed ASC, isDailyPriority DESC, COALESCE(dueDateMs, 9223372036854775807) ASC, updatedAtMs DESC")
    fun observeAll(ownerId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE ownerId = :ownerId AND deletedAtMs IS NULL")
    suspend fun getAllActive(ownerId: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id AND ownerId = :ownerId LIMIT 1")
    suspend fun getById(ownerId: String, id: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE ownerId = :ownerId AND goalId = :goalId AND deletedAtMs IS NULL")
    suspend fun getByGoalId(ownerId: String, goalId: String): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun softDelete(ownerId: String, id: String, nowMs: Long, syncState: String = SyncStates.PENDING_DELETE)

    @Query("UPDATE tasks SET syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun updateSyncState(ownerId: String, id: String, syncState: String)

    @Query("DELETE FROM tasks WHERE ownerId = :ownerId")
    suspend fun deleteAllForOwner(ownerId: String)

    @Query("SELECT * FROM tasks WHERE ownerId = :ownerId AND deletedAtMs IS NULL AND (title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%') LIMIT 40")
    suspend fun search(ownerId: String, query: String): List<TaskEntity>
}

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks WHERE ownerId = :ownerId AND deletedAtMs IS NULL ORDER BY sortOrder ASC, createdAtMs ASC")
    fun observeAll(ownerId: String): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks WHERE ownerId = :ownerId AND taskId = :taskId AND deletedAtMs IS NULL ORDER BY sortOrder ASC, createdAtMs ASC")
    suspend fun getByTask(ownerId: String, taskId: String): List<SubtaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subtask: SubtaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(subtasks: List<SubtaskEntity>)

    @Query("UPDATE subtasks SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun softDelete(ownerId: String, id: String, nowMs: Long, syncState: String = SyncStates.PENDING_DELETE)

    @Query("DELETE FROM subtasks WHERE ownerId = :ownerId AND taskId = :taskId")
    suspend fun deleteByTask(ownerId: String, taskId: String)

    @Query("DELETE FROM subtasks WHERE ownerId = :ownerId")
    suspend fun deleteAllForOwner(ownerId: String)

    @Query("SELECT * FROM subtasks WHERE ownerId = :ownerId AND deletedAtMs IS NULL AND title LIKE '%' || :query || '%' LIMIT 30")
    suspend fun search(ownerId: String, query: String): List<SubtaskEntity>
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE ownerId = :ownerId AND deletedAtMs IS NULL ORDER BY archived ASC, completed ASC, updatedAtMs DESC")
    fun observeAll(ownerId: String): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE ownerId = :ownerId AND deletedAtMs IS NULL")
    suspend fun getAllActive(ownerId: String): List<GoalEntity>

    @Query("SELECT * FROM goals WHERE ownerId = :ownerId AND id = :id LIMIT 1")
    suspend fun getById(ownerId: String, id: String): GoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(goals: List<GoalEntity>)

    @Query("UPDATE goals SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun softDelete(ownerId: String, id: String, nowMs: Long, syncState: String = SyncStates.PENDING_DELETE)

    @Query("UPDATE goals SET syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun updateSyncState(ownerId: String, id: String, syncState: String)

    @Query("DELETE FROM goals WHERE ownerId = :ownerId")
    suspend fun deleteAllForOwner(ownerId: String)

    @Query("SELECT * FROM goals WHERE ownerId = :ownerId AND deletedAtMs IS NULL AND (title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%') LIMIT 30")
    suspend fun search(ownerId: String, query: String): List<GoalEntity>
}

@Dao
interface GoalMilestoneDao {
    @Query("SELECT * FROM goal_milestones WHERE ownerId = :ownerId AND deletedAtMs IS NULL ORDER BY sortOrder ASC, createdAtMs ASC")
    fun observeAll(ownerId: String): Flow<List<GoalMilestoneEntity>>

    @Query("SELECT * FROM goal_milestones WHERE ownerId = :ownerId AND goalId = :goalId AND deletedAtMs IS NULL ORDER BY sortOrder ASC, createdAtMs ASC")
    suspend fun getByGoal(ownerId: String, goalId: String): List<GoalMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(milestone: GoalMilestoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(milestones: List<GoalMilestoneEntity>)

    @Query("UPDATE goal_milestones SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun softDelete(ownerId: String, id: String, nowMs: Long, syncState: String = SyncStates.PENDING_DELETE)

    @Query("DELETE FROM goal_milestones WHERE ownerId = :ownerId")
    suspend fun deleteAllForOwner(ownerId: String)
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions WHERE ownerId = :ownerId ORDER BY startedAtMs DESC")
    fun observeAll(ownerId: String): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE ownerId = :ownerId ORDER BY startedAtMs DESC")
    suspend fun getAll(ownerId: String): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: FocusSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sessions: List<FocusSessionEntity>)

    @Query("UPDATE focus_sessions SET syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun updateSyncState(ownerId: String, id: String, syncState: String)

    @Query("DELETE FROM focus_sessions WHERE ownerId = :ownerId")
    suspend fun deleteAllForOwner(ownerId: String)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE ownerId = :ownerId AND deletedAtMs IS NULL AND trashedAtMs IS NULL ORDER BY archived ASC, pinned DESC, updatedAtMs DESC")
    fun observeAll(ownerId: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE ownerId = :ownerId AND deletedAtMs IS NULL AND trashedAtMs IS NOT NULL ORDER BY trashedAtMs DESC")
    fun observeTrashed(ownerId: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE ownerId = :ownerId AND deletedAtMs IS NULL AND trashedAtMs IS NULL")
    suspend fun getAllActive(ownerId: String): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE ownerId = :ownerId AND id = :id LIMIT 1")
    suspend fun getById(ownerId: String, id: String): NoteEntity?

    @Query("SELECT * FROM note_blocks WHERE ownerId = :ownerId AND noteId = :noteId ORDER BY sortOrder ASC")
    suspend fun getBlocks(ownerId: String, noteId: String): List<NoteBlockEntity>

    @Query("SELECT * FROM note_blocks WHERE ownerId = :ownerId AND noteId = :noteId ORDER BY sortOrder ASC")
    fun observeBlocks(ownerId: String, noteId: String): Flow<List<NoteBlockEntity>>

    @Query("SELECT * FROM note_attachments WHERE ownerId = :ownerId AND noteId = :noteId ORDER BY createdAtMs DESC")
    fun observeAttachments(ownerId: String, noteId: String): Flow<List<NoteAttachmentEntity>>

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM note_attachments WHERE ownerId = :ownerId")
    suspend fun getTotalAttachmentBytes(ownerId: String): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlocks(blocks: List<NoteBlockEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttachment(attachment: NoteAttachmentEntity)

    @Query("DELETE FROM note_blocks WHERE ownerId = :ownerId AND noteId = :noteId")
    suspend fun deleteBlocksForNote(ownerId: String, noteId: String)

    @Query("DELETE FROM note_attachments WHERE ownerId = :ownerId AND noteId = :noteId AND blockId = :blockId")
    suspend fun deleteAttachmentForBlock(ownerId: String, noteId: String, blockId: String)

    @Query("UPDATE notes SET favorite = :favorite, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun setFavorite(ownerId: String, id: String, favorite: Boolean, nowMs: Long, syncState: String = SyncStates.PENDING_UPSERT)

    @Query("UPDATE notes SET pinned = :pinned, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun setPinned(ownerId: String, id: String, pinned: Boolean, nowMs: Long, syncState: String = SyncStates.PENDING_UPSERT)

    @Query("UPDATE notes SET archived = :archived, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun setArchived(ownerId: String, id: String, archived: Boolean, nowMs: Long, syncState: String = SyncStates.PENDING_UPSERT)

    @Query("UPDATE notes SET folderId = :folderId, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun moveToFolder(ownerId: String, id: String, folderId: String?, nowMs: Long, syncState: String = SyncStates.PENDING_UPSERT)

    @Query("UPDATE notes SET folderId = NULL, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND folderId = :folderId")
    suspend fun clearFolderFromNotes(ownerId: String, folderId: String, nowMs: Long, syncState: String = SyncStates.PENDING_UPSERT)

    @Query("UPDATE notes SET trashedAtMs = :nowMs, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun moveToTrash(ownerId: String, id: String, nowMs: Long, syncState: String = SyncStates.PENDING_UPSERT)

    @Query("UPDATE notes SET trashedAtMs = NULL, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun restoreFromTrash(ownerId: String, id: String, nowMs: Long, syncState: String = SyncStates.PENDING_UPSERT)

    @Query("UPDATE notes SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun softDelete(ownerId: String, id: String, nowMs: Long, syncState: String = SyncStates.PENDING_DELETE)

    @Query("DELETE FROM notes WHERE ownerId = :ownerId AND id = :id")
    suspend fun hardDeleteNote(ownerId: String, id: String)

    @Query("UPDATE notes SET syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun updateSyncState(ownerId: String, id: String, syncState: String)

    @Query("DELETE FROM notes WHERE ownerId = :ownerId")
    suspend fun deleteAllNotesForOwner(ownerId: String)

    @Query("DELETE FROM note_blocks WHERE ownerId = :ownerId")
    suspend fun deleteAllBlocksForOwner(ownerId: String)

    @Query("DELETE FROM note_attachments WHERE ownerId = :ownerId")
    suspend fun deleteAllAttachmentsForOwner(ownerId: String)

    @Query("SELECT * FROM notes WHERE ownerId = :ownerId AND deletedAtMs IS NULL AND trashedAtMs IS NULL AND (title LIKE '%' || :query || '%' OR previewText LIKE '%' || :query || '%') LIMIT 60")
    suspend fun searchNotes(ownerId: String, query: String): List<NoteEntity>

    @Query("SELECT * FROM note_blocks WHERE ownerId = :ownerId AND (content LIKE '%' || :query || '%' OR payloadJson LIKE '%' || :query || '%') LIMIT 60")
    suspend fun searchBlocks(ownerId: String, query: String): List<NoteBlockEntity>

    /**
     * Critical regression-proof transactional save:
     * - ALWAYS keeps the original note ID and createdAtMs.
     * - Preserves folderId, favorite, docType, styleJson, and trashedAtMs unless explicitly overridden.
     * - Computes contentHash to make autosave strictly idempotent (won't bump updatedAtMs if unchanged).
     * - Never creates duplicate notes when editing or re-saving.
     */
    @Transaction
    suspend fun saveNoteWithBlocksIdempotent(
        ownerId: String,
        noteId: String,
        title: String,
        category: String,
        pinned: Boolean,
        archived: Boolean,
        blocks: List<NoteBlockDraft>,
        nowMs: Long,
        syncState: String = SyncStates.PENDING_UPSERT,
        folderId: String? = null,
        favorite: Boolean? = null,
        docType: String? = null,
        styleJson: String? = null,
        trashedAtMs: Long? = null,
        updateFolderExplicitly: Boolean = false,
        updateTrashedExplicitly: Boolean = false,
    ): NoteEntity {
        val existing = getById(ownerId, noteId)
        val resolvedFolderId = if (updateFolderExplicitly) folderId else (folderId ?: existing?.folderId)
        val resolvedFavorite = favorite ?: existing?.favorite ?: false
        val resolvedDocType = docType ?: existing?.docType ?: "document"
        val resolvedStyleJson = styleJson ?: existing?.styleJson ?: "{}"
        val resolvedTrashed = if (updateTrashedExplicitly) trashedAtMs else existing?.trashedAtMs

        val contentHash = NoteSerialization.computeContentHash(
            title = title,
            category = category,
            pinned = pinned,
            blocks = blocks,
            favorite = resolvedFavorite,
            folderId = resolvedFolderId,
            styleJson = resolvedStyleJson,
        )
        if (existing != null &&
            existing.contentHash == contentHash &&
            existing.archived == archived &&
            existing.trashedAtMs == resolvedTrashed &&
            existing.deletedAtMs == null
        ) {
            return existing
        }
        val usesPlus = blocks.any { it.usesPlusCapabilities() }
        val entity = NoteEntity(
            id = noteId,
            ownerId = ownerId,
            title = title.trim().ifBlank { "Untitled" }.take(120),
            previewText = NoteSerialization.buildPreviewText(blocks),
            category = category.trim().ifBlank { "general" },
            folderId = resolvedFolderId,
            docType = resolvedDocType,
            styleJson = resolvedStyleJson,
            pinned = pinned,
            favorite = resolvedFavorite,
            archived = archived,
            trashedAtMs = resolvedTrashed,
            usesPlusFeatures = usesPlus,
            contentHash = contentHash,
            createdAtMs = existing?.createdAtMs ?: nowMs,
            updatedAtMs = nowMs,
            deletedAtMs = null,
            syncState = syncState,
        )
        upsertNote(entity)
        deleteBlocksForNote(ownerId, noteId)
        val blockEntities = blocks.mapIndexed { idx, draft ->
            NoteBlockEntity(
                id = draft.id,
                ownerId = ownerId,
                noteId = noteId,
                blockType = draft.type.key,
                content = draft.content,
                payloadJson = draft.payloadJson,
                sortOrder = idx,
                createdAtMs = existing?.createdAtMs ?: nowMs,
                updatedAtMs = nowMs,
            )
        }
        if (blockEntities.isNotEmpty()) {
            upsertBlocks(blockEntities)
        }
        return entity
    }
}

@Dao
interface NoteFolderDao {
    @Query("SELECT * FROM note_folders WHERE ownerId = :ownerId AND deletedAtMs IS NULL ORDER BY sortOrder ASC, name ASC")
    fun observeAll(ownerId: String): Flow<List<NoteFolderEntity>>

    @Query("SELECT * FROM note_folders WHERE ownerId = :ownerId AND deletedAtMs IS NULL ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllActive(ownerId: String): List<NoteFolderEntity>

    @Query("SELECT * FROM note_folders WHERE ownerId = :ownerId AND id = :id LIMIT 1")
    suspend fun getById(ownerId: String, id: String): NoteFolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: NoteFolderEntity)

    @Query("UPDATE note_folders SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun softDelete(ownerId: String, id: String, nowMs: Long, syncState: String = SyncStates.PENDING_DELETE)

    @Query("DELETE FROM note_folders WHERE ownerId = :ownerId")
    suspend fun deleteAllForOwner(ownerId: String)
}

@Dao
interface NoteTemplateDao {
    @Query("SELECT * FROM note_templates WHERE ownerId = :ownerId OR isBuiltIn = 1 ORDER BY isBuiltIn DESC, isPlus ASC, updatedAtMs DESC")
    fun observeAvailable(ownerId: String): Flow<List<NoteTemplateEntity>>

    @Query("SELECT * FROM note_templates WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): NoteTemplateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(template: NoteTemplateEntity)

    @Query("DELETE FROM note_templates WHERE ownerId = :ownerId AND id = :id AND isBuiltIn = 0")
    suspend fun deleteUserTemplate(ownerId: String, id: String)

    @Query("DELETE FROM note_templates WHERE ownerId = :ownerId AND isBuiltIn = 0")
    suspend fun deleteAllUserTemplates(ownerId: String)
}

@Dao
interface NoteVersionDao {
    @Query("SELECT * FROM note_versions WHERE ownerId = :ownerId AND noteId = :noteId ORDER BY createdAtMs DESC LIMIT 40")
    fun observeForNote(ownerId: String, noteId: String): Flow<List<NoteVersionEntity>>

    @Query("SELECT * FROM note_versions WHERE ownerId = :ownerId AND noteId = :noteId ORDER BY createdAtMs DESC LIMIT 40")
    suspend fun getForNote(ownerId: String, noteId: String): List<NoteVersionEntity>

    @Query("SELECT * FROM note_versions WHERE ownerId = :ownerId AND id = :versionId LIMIT 1")
    suspend fun getById(ownerId: String, versionId: String): NoteVersionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(version: NoteVersionEntity)

    @Query("DELETE FROM note_versions WHERE ownerId = :ownerId AND noteId = :noteId")
    suspend fun deleteForNote(ownerId: String, noteId: String)

    @Query("DELETE FROM note_versions WHERE ownerId = :ownerId")
    suspend fun deleteAllForOwner(ownerId: String)
}

@Dao
interface UsageCounterDao {
    @Query("SELECT * FROM usage_counters WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UsageCounterEntity?

    @Query("SELECT * FROM usage_counters WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<UsageCounterEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(counter: UsageCounterEntity)

    @Query("DELETE FROM usage_counters WHERE ownerId = :ownerId")
    suspend fun deleteAllForOwner(ownerId: String)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE ownerId = :ownerId ORDER BY triggerAtMs ASC")
    fun observeAll(ownerId: String): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE ownerId = :ownerId AND targetId = :targetId LIMIT 1")
    suspend fun getByTarget(ownerId: String, targetId: String): ReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE ownerId = :ownerId AND id = :id")
    suspend fun deleteById(ownerId: String, id: String)

    @Query("DELETE FROM reminders WHERE ownerId = :ownerId AND targetId = :targetId")
    suspend fun deleteByTarget(ownerId: String, targetId: String)

    @Query("DELETE FROM reminders WHERE ownerId = :ownerId")
    suspend fun deleteAllForOwner(ownerId: String)
}

@Dao
interface InboxDao {
    @Query("SELECT * FROM inbox_items WHERE ownerId = :ownerId AND deletedAtMs IS NULL ORDER BY processed ASC, createdAtMs DESC")
    fun observeAll(ownerId: String): Flow<List<InboxItemEntity>>

    @Query("SELECT * FROM inbox_items WHERE ownerId = :ownerId AND deletedAtMs IS NULL")
    suspend fun getAllActive(ownerId: String): List<InboxItemEntity>

    @Query("SELECT * FROM inbox_items WHERE ownerId = :ownerId AND id = :id LIMIT 1")
    suspend fun getById(ownerId: String, id: String): InboxItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: InboxItemEntity)

    @Query("UPDATE inbox_items SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, syncState = :syncState WHERE ownerId = :ownerId AND id = :id")
    suspend fun softDelete(ownerId: String, id: String, nowMs: Long, syncState: String = SyncStates.PENDING_DELETE)

    @Query("DELETE FROM inbox_items WHERE ownerId = :ownerId")
    suspend fun deleteAllForOwner(ownerId: String)
}

@Dao
interface AiDao {
    @Query("SELECT * FROM ai_conversations WHERE ownerId = :ownerId ORDER BY updatedAtMs DESC")
    fun observeConversations(ownerId: String): Flow<List<AiConversationEntity>>

    @Query("SELECT * FROM ai_messages WHERE ownerId = :ownerId AND conversationId = :conversationId ORDER BY createdAtMs ASC")
    fun observeMessages(ownerId: String, conversationId: String): Flow<List<AiMessageEntity>>

    @Query("SELECT * FROM ai_messages WHERE ownerId = :ownerId AND conversationId = :conversationId ORDER BY createdAtMs ASC")
    suspend fun getMessages(ownerId: String, conversationId: String): List<AiMessageEntity>

    @Query("SELECT * FROM ai_action_logs WHERE ownerId = :ownerId ORDER BY createdAtMs DESC LIMIT 50")
    fun observeActionLogs(ownerId: String): Flow<List<AiActionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: AiConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: AiMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActionLog(log: AiActionLogEntity)

    @Query("UPDATE ai_messages SET toolStatus = :status WHERE ownerId = :ownerId AND id = :messageId")
    suspend fun updateMessageStatus(ownerId: String, messageId: String, status: String)

    @Query("DELETE FROM ai_conversations WHERE ownerId = :ownerId AND id = :conversationId")
    suspend fun deleteConversation(ownerId: String, conversationId: String)

    @Query("DELETE FROM ai_messages WHERE ownerId = :ownerId AND conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(ownerId: String, conversationId: String)

    @Query("DELETE FROM ai_conversations WHERE ownerId = :ownerId")
    suspend fun deleteAllConversations(ownerId: String)

    @Query("DELETE FROM ai_messages WHERE ownerId = :ownerId")
    suspend fun deleteAllMessages(ownerId: String)

    @Query("DELETE FROM ai_action_logs WHERE ownerId = :ownerId")
    suspend fun deleteAllActionLogs(ownerId: String)
}

@Dao
interface PrefsAndEntitlementDao {
    @Query("SELECT * FROM user_preferences WHERE ownerId = :ownerId LIMIT 1")
    fun observePrefs(ownerId: String): Flow<UserPrefsEntity?>

    @Query("SELECT * FROM user_preferences WHERE ownerId = :ownerId LIMIT 1")
    suspend fun getPrefs(ownerId: String): UserPrefsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrefs(prefs: UserPrefsEntity)

    @Query("SELECT * FROM entitlements WHERE ownerId = :ownerId LIMIT 1")
    fun observeEntitlement(ownerId: String): Flow<EntitlementEntity?>

    @Query("SELECT * FROM entitlements WHERE ownerId = :ownerId LIMIT 1")
    suspend fun getEntitlement(ownerId: String): EntitlementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntitlement(entitlement: EntitlementEntity)
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_operations WHERE ownerId = :ownerId ORDER BY createdAtMs ASC LIMIT 100")
    suspend fun getPending(ownerId: String): List<SyncOperationEntity>

    @Query("SELECT COUNT(*) FROM sync_operations WHERE ownerId = :ownerId")
    fun observePendingCount(ownerId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(op: SyncOperationEntity)

    @Query("DELETE FROM sync_operations WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE sync_operations SET retryCount = retryCount + 1, lastError = :error WHERE id = :id")
    suspend fun markFailed(id: String, error: String)

    @Query("DELETE FROM sync_operations WHERE ownerId = :ownerId")
    suspend fun clearForOwner(ownerId: String)
}

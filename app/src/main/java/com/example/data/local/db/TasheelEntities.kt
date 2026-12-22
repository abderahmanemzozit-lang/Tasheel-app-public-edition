package com.example.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object SyncStates {
    const val SYNCED = "synced"
    const val PENDING_UPSERT = "pending_upsert"
    const val PENDING_DELETE = "pending_delete"
}

object TasheelOwners {
    const val LOCAL_GUEST = "local_guest"
}

@Entity(
    tableName = "tasks",
    indices = [
        Index("ownerId"),
        Index("goalId"),
        Index("dueDateMs"),
        Index("syncState"),
    ],
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val title: String,
    val description: String = "",
    val completed: Boolean = false,
    val completedAtMs: Long? = null,
    val priority: String = "medium", // low | medium | high
    val status: String = "todo", // todo | in_progress | completed | archived
    val category: String = "general",
    val startDateMs: Long? = null,
    val dueDateMs: Long? = null,
    val estimatedMinutes: Int = 30,
    val isDailyPriority: Boolean = false,
    val reminderAtMs: Long? = null,
    val recurrenceRule: String = "none", // none | daily | weekdays | weekly | monthly
    val goalId: String? = null,
    val sortOrder: Int = 0,
    val archived: Boolean = false,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null,
    val syncState: String = SyncStates.PENDING_UPSERT,
)

@Entity(
    tableName = "subtasks",
    indices = [Index("ownerId"), Index("taskId")],
)
data class SubtaskEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val taskId: String,
    val title: String,
    val completed: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null,
    val syncState: String = SyncStates.PENDING_UPSERT,
)

@Entity(
    tableName = "goals",
    indices = [Index("ownerId"), Index("syncState")],
)
data class GoalEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val title: String,
    val description: String = "",
    val termType: String = "short", // short | long
    val category: String = "personal",
    val startDateMs: Long? = null,
    val targetDateMs: Long? = null,
    val manualProgressPercent: Int = 0,
    val progressPercent: Int = 0, // computed from milestones/linked tasks or manual fallback
    val completed: Boolean = false,
    val archived: Boolean = false,
    val reminderAtMs: Long? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null,
    val syncState: String = SyncStates.PENDING_UPSERT,
)

@Entity(
    tableName = "goal_milestones",
    indices = [Index("ownerId"), Index("goalId")],
)
data class GoalMilestoneEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val goalId: String,
    val title: String,
    val completed: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null,
    val syncState: String = SyncStates.PENDING_UPSERT,
)

@Entity(
    tableName = "focus_sessions",
    indices = [Index("ownerId"), Index("startedAtMs"), Index("taskId"), Index("goalId")],
)
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val mode: String = "focus", // focus | short_break | long_break
    val plannedSeconds: Int,
    val actualSeconds: Int,
    val completed: Boolean, // true ONLY if session reached target or explicitly finished as complete
    val taskId: String? = null,
    val goalId: String? = null,
    val label: String = "",
    val startedAtMs: Long,
    val endedAtMs: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val syncState: String = SyncStates.PENDING_UPSERT,
)

@Entity(
    tableName = "notes",
    indices = [
        Index("ownerId"),
        Index("updatedAtMs"),
        Index("syncState"),
        Index("folderId"),
    ],
)
data class NoteEntity(
    @PrimaryKey val id: String, // Stable UUID created ONCE on insert; never regenerated on edit
    val ownerId: String,
    val title: String,
    val previewText: String = "",
    val category: String = "general",
    val folderId: String? = null,
    val docType: String = "document", // document | meeting | study | report | checklist | template_derived
    val styleJson: String = "{}",
    val pinned: Boolean = false,
    val favorite: Boolean = false,
    val archived: Boolean = false,
    val trashedAtMs: Long? = null, // soft trash (restorable); distinct from deletedAtMs (permanent sync tombstone)
    val usesPlusFeatures: Boolean = false,
    val contentHash: String = "",
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null,
    val syncState: String = SyncStates.PENDING_UPSERT,
)

@Entity(
    tableName = "note_blocks",
    indices = [Index("ownerId"), Index("noteId"), Index("sortOrder")],
)
data class NoteBlockEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val noteId: String,
    val blockType: String, // text, heading, bullet, numbered, checklist, quote, divider, image, table, chart, file, link
    val content: String = "",
    val payloadJson: String = "{}", // structured metadata (checked, table rows/cols, chart series, link url, file uri)
    val sortOrder: Int = 0,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "note_attachments",
    indices = [Index("ownerId"), Index("noteId")],
)
data class NoteAttachmentEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val noteId: String,
    val blockId: String,
    val displayName: String,
    val mimeType: String,
    val localUri: String,
    val sizeBytes: Long = 0L,
    val remoteUrl: String? = null, // manual Firebase Storage setup required for remote uploads
    val createdAtMs: Long,
)

@Entity(
    tableName = "reminders",
    indices = [Index("ownerId"), Index("targetId"), Index("triggerAtMs")],
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val targetType: String, // task | goal | focus
    val targetId: String,
    val title: String,
    val message: String = "",
    val triggerAtMs: Long,
    val recurrenceRule: String = "none",
    val enabled: Boolean = true,
    val firedAtMs: Long? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "inbox_items",
    indices = [Index("ownerId"), Index("createdAtMs")],
)
data class InboxItemEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val content: String,
    val processed: Boolean = false,
    val convertedType: String? = null, // task | note
    val convertedId: String? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null,
    val syncState: String = SyncStates.PENDING_UPSERT,
)

@Entity(
    tableName = "ai_conversations",
    indices = [Index("ownerId"), Index("updatedAtMs")],
)
data class AiConversationEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val title: String,
    val providerId: String,
    val modelId: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "ai_messages",
    indices = [Index("ownerId"), Index("conversationId"), Index("createdAtMs")],
)
data class AiMessageEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val conversationId: String,
    val role: String, // user | assistant | tool | system
    val content: String,
    val toolName: String? = null,
    val toolStatus: String? = null, // pending_confirmation | executed | failed | rejected
    val toolPayloadJson: String? = null,
    val createdAtMs: Long,
)

@Entity(
    tableName = "ai_action_logs",
    indices = [Index("ownerId"), Index("createdAtMs")],
)
data class AiActionLogEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val conversationId: String?,
    val actionName: String,
    val targetType: String,
    val targetId: String?,
    val summary: String,
    val status: String, // confirmed | executed | cancelled | failed
    val undoJson: String? = null,
    val createdAtMs: Long,
    val syncState: String = SyncStates.PENDING_UPSERT,
)

@Entity(tableName = "user_preferences")
data class UserPrefsEntity(
    @PrimaryKey val ownerId: String,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val dailyGoalTasks: Int = 5,
    val dailyFocusGoalMinutes: Int = 60,
    val defaultTaskCategory: String = "general",
    val remindersEnabled: Boolean = true,
    val themeMode: String = "light", // light (default) | dark | system
    val showTodayStreaks: Boolean = true,
    val activeAiProvider: String = "gemini",
    val activeAiModel: String = "gemini-2.5-flash",
    val customAiBaseUrl: String = "",
    val guestMigratedToRoom: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "entitlements")
data class EntitlementEntity(
    @PrimaryKey val ownerId: String,
    val tier: String = "free", // free | plus
    val status: String = "free", // free | active | trial | expired | canceled_active | pending_billing | error
    val source: String = "default", // default | debug_code | play_billing
    val autoRenew: Boolean = false,
    val expiresAtMs: Long? = null,
    val lastVerifiedAtMs: Long? = null,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "note_folders",
    indices = [Index("ownerId"), Index("sortOrder")],
)
data class NoteFolderEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val name: String,
    val sortOrder: Int = 0,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null,
    val syncState: String = SyncStates.PENDING_UPSERT,
)

@Entity(
    tableName = "note_templates",
    indices = [Index("ownerId"), Index("category")],
)
data class NoteTemplateEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val title: String,
    val description: String = "",
    val category: String = "general",
    val docType: String = "template_derived",
    val blocksJson: String = "[]",
    val isPlus: Boolean = false,
    val isBuiltIn: Boolean = false,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "note_versions",
    indices = [Index("ownerId"), Index("noteId"), Index("createdAtMs")],
)
data class NoteVersionEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val noteId: String,
    val label: String = "",
    val title: String,
    val blocksJson: String,
    val contentHash: String,
    val isSnapshot: Boolean = false, // true = manual snapshot; false = auto checkpoint
    val createdAtMs: Long,
)

@Entity(
    tableName = "usage_counters",
    indices = [Index("ownerId"), Index("periodKey")],
)
data class UsageCounterEntity(
    @PrimaryKey val id: String, // "${ownerId}_${periodKey}"
    val ownerId: String,
    val periodKey: String, // e.g., "day_2026_12_20" or "week_2026_51"
    val aiRequestsCount: Int = 0,
    val aiTokensCount: Int = 0,
    val aiReviewsCount: Int = 0,
    val advancedExportsCount: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "sync_operations",
    indices = [Index("ownerId"), Index("createdAtMs")],
)
data class SyncOperationEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val collection: String, // tasks | goals | notes | focus_sessions | inbox | ai_action_logs
    val documentId: String,
    val operation: String, // upsert | delete
    val retryCount: Int = 0,
    val lastError: String? = null,
    val createdAtMs: Long,
)

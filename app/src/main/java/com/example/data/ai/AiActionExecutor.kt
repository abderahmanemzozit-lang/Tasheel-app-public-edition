package com.example.data.ai

import com.example.data.local.db.AiActionLogEntity
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.TasheelDatabase
import com.example.data.repository.OfflineFirstTasheelRepository
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.util.UUID

data class TasheelToolSpec(
    val name: String,
    val description: String,
    val requiresConfirmation: Boolean,
    val targetType: String,
)

object TasheelToolRegistry {
    val tools: List<TasheelToolSpec> = listOf(
        TasheelToolSpec(
            name = "create_task",
            description = "Create a new task with title, optional priority (low|medium|high), category, and estimatedMinutes.",
            requiresConfirmation = false,
            targetType = "task",
        ),
        TasheelToolSpec(
            name = "complete_task",
            description = "Mark an existing task completed by taskId or exact title.",
            requiresConfirmation = false,
            targetType = "task",
        ),
        TasheelToolSpec(
            name = "delete_task",
            description = "Delete a task permanently by taskId or exact title (requires user confirmation).",
            requiresConfirmation = true,
            targetType = "task",
        ),
        TasheelToolSpec(
            name = "create_goal",
            description = "Create a new goal with title, optional termType (short|long), and description.",
            requiresConfirmation = false,
            targetType = "goal",
        ),
        TasheelToolSpec(
            name = "create_note",
            description = "Create a new structured note with title and body text.",
            requiresConfirmation = false,
            targetType = "note",
        ),
        TasheelToolSpec(
            name = "capture_inbox",
            description = "Add a quick thought into the Tasheel Inbox.",
            requiresConfirmation = false,
            targetType = "inbox",
        ),
    )

    fun find(name: String): TasheelToolSpec? = tools.firstOrNull { it.name == name }

    fun buildSystemPrompt(contextSnapshot: String): String = """
        You are the Tasheel productivity assistant inside the user's Android workspace.
        Reply concisely in the same language the user writes (Arabic or English).
        Do NOT invent statistics or fake task statuses; use only the workspace snapshot below.
        If the user asks you to perform a workspace action, include at most ONE action tag at the end:
        <tasheel_action>{"tool":"TOOL_NAME","summary":"short human summary","args":{...}}</tasheel_action>
        Available tools:
        ${tools.joinToString("\n") { "- ${it.name}: ${it.description}" }}
        Current workspace snapshot:
        $contextSnapshot
    """.trimIndent()
}

data class ToolExecutionResult(
    val success: Boolean,
    val message: String,
    val targetId: String? = null,
)

/**
 * Validates and executes AI-proposed tool calls exclusively through existing Tasheel repositories
 * and records every outcome in ai_action_logs (never storing API keys).
 */
class AiActionExecutor(
    private val db: TasheelDatabase,
    private val repository: OfflineFirstTasheelRepository,
) {
    suspend fun buildCompactContextSnapshot(): String {
        val tasks = repository.observeTasks().first().filter { !it.archived }
        val goals = repository.observeGoals().first().filter { !it.archived }
        val notes = repository.observeNotes().first().filter { !it.archived }
        val analytics = repository.computeAnalytics()
        return buildString {
            appendLine("Active tasks (${tasks.count { !it.completed }}), Completed today: ${analytics.completedToday}, Overdue: ${analytics.overdueCount}, Focus mins today: ${analytics.focusMinutesToday}")
            tasks.filter { !it.completed }.take(10).forEach {
                appendLine("  - [${it.id}] ${it.title} (priority=${it.priority}, est=${it.estimatedMinutes}m)")
            }
            appendLine("Active goals (${goals.count { !it.completed }}):")
            goals.filter { !it.completed }.take(6).forEach {
                appendLine("  - [${it.id}] ${it.title} (${it.progressPercent}%)")
            }
            appendLine("Notes count: ${notes.size}")
        }
    }

    suspend fun execute(
        action: AiProposedAction,
        conversationId: String?,
        userConfirmed: Boolean,
    ): ToolExecutionResult {
        val spec = TasheelToolRegistry.find(action.toolName)
            ?: return logAndReturn(conversationId, action, "unknown", null, false, "Unsupported action: ${action.toolName}")

        if (spec.requiresConfirmation && !userConfirmed) {
            return ToolExecutionResult(false, "Confirmation required before executing ${action.toolName}.")
        }

        return try {
            val args = JSONObject(action.argsJson.ifBlank { "{}" })
            val result = when (action.toolName) {
                "create_task" -> {
                    val title = args.optString("title").trim()
                    if (title.isEmpty()) throw IllegalArgumentException("Missing task title.")
                    val created = repository.createTask(
                        title = title,
                        description = args.optString("description", ""),
                        priority = args.optString("priority", "medium"),
                        category = args.optString("category", "general"),
                        estimatedMinutes = args.optInt("estimatedMinutes", 30).coerceIn(5, 240),
                    )
                    ToolExecutionResult(created != null, "Created task: $title", created?.id)
                }

                "complete_task" -> {
                    val target = resolveTask(args)
                        ?: return logAndReturn(conversationId, action, spec.targetType, null, false, "Task not found.")
                    repository.toggleTaskCompleted(target.id, true)
                    ToolExecutionResult(true, "Completed task: ${target.title}", target.id)
                }

                "delete_task" -> {
                    val target = resolveTask(args)
                        ?: return logAndReturn(conversationId, action, spec.targetType, null, false, "Task not found.")
                    repository.deleteTask(target.id)
                    ToolExecutionResult(true, "Deleted task: ${target.title}", target.id)
                }

                "create_goal" -> {
                    val title = args.optString("title").trim()
                    if (title.isEmpty()) throw IllegalArgumentException("Missing goal title.")
                    val created = repository.createGoal(
                        title = title,
                        description = args.optString("description", ""),
                        termType = args.optString("termType", "short"),
                    )
                    ToolExecutionResult(created != null, "Created goal: $title", created?.id)
                }

                "create_note" -> {
                    val title = args.optString("title").trim().ifBlank { "AI Note" }
                    val body = args.optString("body", args.optString("content", ""))
                    val created = repository.createNewNote(
                        title = title,
                        initialBlocks = listOf(NoteBlockDraft(type = NoteBlockType.TEXT, content = body)),
                    )
                    ToolExecutionResult(true, "Created note: ${created.title}", created.id)
                }

                "capture_inbox" -> {
                    val content = args.optString("content").trim()
                    if (content.isEmpty()) throw IllegalArgumentException("Missing inbox content.")
                    val item = repository.captureInboxItem(content)
                    ToolExecutionResult(item != null, "Saved to Inbox.", item?.id)
                }

                else -> ToolExecutionResult(false, "Unknown tool.")
            }
            logAndReturn(
                conversationId = conversationId,
                action = action,
                targetType = spec.targetType,
                targetId = result.targetId,
                success = result.success,
                message = result.message,
            )
        } catch (e: Exception) {
            logAndReturn(conversationId, action, spec.targetType, null, false, e.message ?: "Action failed")
        }
    }

    suspend fun logCancelled(conversationId: String?, action: AiProposedAction) {
        val spec = TasheelToolRegistry.find(action.toolName)
        db.aiDao().upsertActionLog(
            AiActionLogEntity(
                id = "log_${UUID.randomUUID()}",
                ownerId = repository.ownerId,
                conversationId = conversationId,
                actionName = action.toolName,
                targetType = spec?.targetType ?: "unknown",
                targetId = null,
                summary = action.summary.take(300),
                status = "cancelled",
                createdAtMs = System.currentTimeMillis(),
            )
        )
    }

    private suspend fun resolveTask(args: JSONObject) = repository.observeTasks().first().let { list ->
        val id = args.optString("taskId").trim()
        val title = args.optString("title").trim()
        when {
            id.isNotEmpty() -> list.firstOrNull { it.id == id }
            title.isNotEmpty() -> list.firstOrNull { it.title.equals(title, ignoreCase = true) }
            else -> null
        }
    }

    private suspend fun logAndReturn(
        conversationId: String?,
        action: AiProposedAction,
        targetType: String,
        targetId: String?,
        success: Boolean,
        message: String,
    ): ToolExecutionResult {
        db.aiDao().upsertActionLog(
            AiActionLogEntity(
                id = "log_${UUID.randomUUID()}",
                ownerId = repository.ownerId,
                conversationId = conversationId,
                actionName = action.toolName.take(80),
                targetType = targetType.take(40),
                targetId = targetId,
                summary = message.take(300),
                status = if (success) "executed" else "failed",
                createdAtMs = System.currentTimeMillis(),
            )
        )
        return ToolExecutionResult(success, message, targetId)
    }
}

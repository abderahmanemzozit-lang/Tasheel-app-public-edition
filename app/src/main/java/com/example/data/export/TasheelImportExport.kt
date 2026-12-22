package com.example.data.export

import com.example.data.local.db.FocusSessionEntity
import com.example.data.local.db.GoalEntity
import com.example.data.local.db.GoalMilestoneEntity
import com.example.data.local.db.InboxItemEntity
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteBlockType
import com.example.data.local.db.NoteEntity
import com.example.data.local.db.NoteSerialization
import com.example.data.local.db.SubtaskEntity
import com.example.data.local.db.SyncStates
import com.example.data.local.db.TasheelDatabase
import com.example.data.local.db.TaskEntity
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

data class ImportSummary(
    val tasksImported: Int,
    val goalsImported: Int,
    val notesImported: Int,
    val focusImported: Int,
    val inboxImported: Int,
)

sealed interface ImportResult {
    data class Success(val summary: ImportSummary) : ImportResult
    data class Error(val message: String) : ImportResult
}

/**
 * Versioned JSON backup export & non-destructive validated import.
 * Never overwrites newer local items blindly and never exports API keys.
 */
object TasheelImportExport {
    const val SCHEMA_VERSION = 2

    suspend fun exportJson(db: TasheelDatabase, ownerId: String): String {
        val tasks = db.taskDao().getAllActive(ownerId)
        val subtasks = db.subtaskDao().observeAll(ownerId).first()
        val goals = db.goalDao().getAllActive(ownerId)
        val milestones = db.goalMilestoneDao().observeAll(ownerId).first()
        val notes = db.noteDao().getAllActive(ownerId)
        val focusSessions = db.focusSessionDao().getAll(ownerId)
        val inbox = db.inboxDao().getAllActive(ownerId)

        val root = JSONObject().apply {
            put("app", "Tasheel")
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAtMs", System.currentTimeMillis())

            put("tasks", JSONArray().apply {
                tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("description", t.description)
                        put("completed", t.completed)
                        put("completedAtMs", t.completedAtMs ?: JSONObject.NULL)
                        put("priority", t.priority)
                        put("status", t.status)
                        put("category", t.category)
                        put("startDateMs", t.startDateMs ?: JSONObject.NULL)
                        put("dueDateMs", t.dueDateMs ?: JSONObject.NULL)
                        put("estimatedMinutes", t.estimatedMinutes)
                        put("isDailyPriority", t.isDailyPriority)
                        put("recurrenceRule", t.recurrenceRule)
                        put("goalId", t.goalId ?: JSONObject.NULL)
                        put("archived", t.archived)
                        put("createdAtMs", t.createdAtMs)
                        put("updatedAtMs", t.updatedAtMs)
                    })
                }
            })

            put("subtasks", JSONArray().apply {
                subtasks.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("taskId", s.taskId)
                        put("title", s.title)
                        put("completed", s.completed)
                        put("sortOrder", s.sortOrder)
                        put("createdAtMs", s.createdAtMs)
                        put("updatedAtMs", s.updatedAtMs)
                    })
                }
            })

            put("goals", JSONArray().apply {
                goals.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("title", g.title)
                        put("description", g.description)
                        put("termType", g.termType)
                        put("category", g.category)
                        put("startDateMs", g.startDateMs ?: JSONObject.NULL)
                        put("targetDateMs", g.targetDateMs ?: JSONObject.NULL)
                        put("manualProgressPercent", g.manualProgressPercent)
                        put("progressPercent", g.progressPercent)
                        put("completed", g.completed)
                        put("archived", g.archived)
                        put("createdAtMs", g.createdAtMs)
                        put("updatedAtMs", g.updatedAtMs)
                    })
                }
            })

            put("milestones", JSONArray().apply {
                milestones.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("goalId", m.goalId)
                        put("title", m.title)
                        put("completed", m.completed)
                        put("sortOrder", m.sortOrder)
                        put("createdAtMs", m.createdAtMs)
                        put("updatedAtMs", m.updatedAtMs)
                    })
                }
            })

            put("notes", JSONArray().apply {
                notes.forEach { n ->
                    val blocks = db.noteDao().getBlocks(ownerId, n.id).map {
                        NoteBlockDraft(it.id, NoteBlockType.fromKey(it.blockType), it.content, it.payloadJson)
                    }
                    put(JSONObject().apply {
                        put("id", n.id)
                        put("title", n.title)
                        put("category", n.category)
                        put("pinned", n.pinned)
                        put("archived", n.archived)
                        put("createdAtMs", n.createdAtMs)
                        put("updatedAtMs", n.updatedAtMs)
                        put("blocksJson", NoteSerialization.encodeBlocksJson(blocks))
                    })
                }
            })

            put("focusSessions", JSONArray().apply {
                focusSessions.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("mode", f.mode)
                        put("plannedSeconds", f.plannedSeconds)
                        put("actualSeconds", f.actualSeconds)
                        put("completed", f.completed)
                        put("taskId", f.taskId ?: JSONObject.NULL)
                        put("goalId", f.goalId ?: JSONObject.NULL)
                        put("label", f.label)
                        put("startedAtMs", f.startedAtMs)
                        put("endedAtMs", f.endedAtMs)
                    })
                }
            })

            put("inbox", JSONArray().apply {
                inbox.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("content", item.content)
                        put("processed", item.processed)
                        put("convertedType", item.convertedType ?: JSONObject.NULL)
                        put("convertedId", item.convertedId ?: JSONObject.NULL)
                        put("createdAtMs", item.createdAtMs)
                        put("updatedAtMs", item.updatedAtMs)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun importJson(db: TasheelDatabase, ownerId: String, rawJson: String): ImportResult {
        return try {
            val root = JSONObject(rawJson)
            val app = root.optString("app")
            val version = root.optInt("schemaVersion", -1)
            if (app != "Tasheel" || version !in 1..SCHEMA_VERSION) {
                return ImportResult.Error("Unsupported or invalid Tasheel backup file.")
            }

            var tasksCount = 0
            var goalsCount = 0
            var notesCount = 0
            var focusCount = 0
            var inboxCount = 0
            val now = System.currentTimeMillis()

            val tasksArr = root.optJSONArray("tasks") ?: JSONArray()
            for (i in 0 until tasksArr.length()) {
                val obj = tasksArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                val incomingUpdated = obj.optLong("updatedAtMs", now)
                val existing = db.taskDao().getById(ownerId, id)
                if (existing != null && existing.updatedAtMs >= incomingUpdated) continue
                db.taskDao().upsert(
                    TaskEntity(
                        id = id,
                        ownerId = ownerId,
                        title = title.take(160),
                        description = obj.optString("description", "").take(2000),
                        completed = obj.optBoolean("completed", false),
                        completedAtMs = if (obj.isNull("completedAtMs")) null else obj.optLong("completedAtMs"),
                        priority = obj.optString("priority", "medium").takeIf { it in listOf("low", "medium", "high") } ?: "medium",
                        status = obj.optString("status", "todo"),
                        category = obj.optString("category", "general").take(60),
                        startDateMs = if (obj.isNull("startDateMs")) null else obj.optLong("startDateMs"),
                        dueDateMs = if (obj.isNull("dueDateMs")) null else obj.optLong("dueDateMs"),
                        estimatedMinutes = obj.optInt("estimatedMinutes", 30).coerceIn(1, 1440),
                        isDailyPriority = obj.optBoolean("isDailyPriority", false),
                        recurrenceRule = obj.optString("recurrenceRule", "none"),
                        goalId = obj.optString("goalId").takeIf { !obj.isNull("goalId") && it.isNotBlank() },
                        archived = obj.optBoolean("archived", false),
                        createdAtMs = obj.optLong("createdAtMs", now),
                        updatedAtMs = incomingUpdated,
                        syncState = SyncStates.PENDING_UPSERT,
                    )
                )
                tasksCount++
            }

            val subsArr = root.optJSONArray("subtasks") ?: JSONArray()
            for (i in 0 until subsArr.length()) {
                val obj = subsArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val taskId = obj.optString("taskId").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                db.subtaskDao().upsert(
                    SubtaskEntity(
                        id = id,
                        ownerId = ownerId,
                        taskId = taskId,
                        title = title.take(160),
                        completed = obj.optBoolean("completed", false),
                        sortOrder = obj.optInt("sortOrder", i),
                        createdAtMs = obj.optLong("createdAtMs", now),
                        updatedAtMs = obj.optLong("updatedAtMs", now),
                    )
                )
            }

            val goalsArr = root.optJSONArray("goals") ?: JSONArray()
            for (i in 0 until goalsArr.length()) {
                val obj = goalsArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                val incomingUpdated = obj.optLong("updatedAtMs", now)
                val existing = db.goalDao().getById(ownerId, id)
                if (existing != null && existing.updatedAtMs >= incomingUpdated) continue
                db.goalDao().upsert(
                    GoalEntity(
                        id = id,
                        ownerId = ownerId,
                        title = title.take(160),
                        description = obj.optString("description", "").take(2000),
                        termType = if (obj.optString("termType") == "long") "long" else "short",
                        category = obj.optString("category", "personal").take(60),
                        startDateMs = if (obj.isNull("startDateMs")) null else obj.optLong("startDateMs"),
                        targetDateMs = if (obj.isNull("targetDateMs")) null else obj.optLong("targetDateMs"),
                        manualProgressPercent = obj.optInt("manualProgressPercent", 0).coerceIn(0, 100),
                        progressPercent = obj.optInt("progressPercent", 0).coerceIn(0, 100),
                        completed = obj.optBoolean("completed", false),
                        archived = obj.optBoolean("archived", false),
                        createdAtMs = obj.optLong("createdAtMs", now),
                        updatedAtMs = incomingUpdated,
                        syncState = SyncStates.PENDING_UPSERT,
                    )
                )
                goalsCount++
            }

            val msArr = root.optJSONArray("milestones") ?: JSONArray()
            for (i in 0 until msArr.length()) {
                val obj = msArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val goalId = obj.optString("goalId").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                db.goalMilestoneDao().upsert(
                    GoalMilestoneEntity(
                        id = id,
                        ownerId = ownerId,
                        goalId = goalId,
                        title = title.take(160),
                        completed = obj.optBoolean("completed", false),
                        sortOrder = obj.optInt("sortOrder", i),
                        createdAtMs = obj.optLong("createdAtMs", now),
                        updatedAtMs = obj.optLong("updatedAtMs", now),
                    )
                )
            }

            val notesArr = root.optJSONArray("notes") ?: JSONArray()
            for (i in 0 until notesArr.length()) {
                val obj = notesArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                val incomingUpdated = obj.optLong("updatedAtMs", now)
                val existing = db.noteDao().getById(ownerId, id)
                if (existing != null && existing.updatedAtMs >= incomingUpdated) continue
                val blocks = NoteSerialization.decodeBlocksJson(obj.optString("blocksJson", "[]"))
                db.noteDao().saveNoteWithBlocksIdempotent(
                    ownerId = ownerId,
                    noteId = id,
                    title = title,
                    category = obj.optString("category", "general"),
                    pinned = obj.optBoolean("pinned", false),
                    archived = obj.optBoolean("archived", false),
                    blocks = blocks,
                    nowMs = incomingUpdated,
                    syncState = SyncStates.PENDING_UPSERT,
                )
                notesCount++
            }

            val focusArr = root.optJSONArray("focusSessions") ?: JSONArray()
            for (i in 0 until focusArr.length()) {
                val obj = focusArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val started = obj.optLong("startedAtMs", now)
                db.focusSessionDao().upsert(
                    FocusSessionEntity(
                        id = id,
                        ownerId = ownerId,
                        mode = obj.optString("mode", "focus"),
                        plannedSeconds = obj.optInt("plannedSeconds", 1500).coerceIn(60, 14400),
                        actualSeconds = obj.optInt("actualSeconds", 0).coerceIn(0, 14400),
                        completed = obj.optBoolean("completed", false),
                        taskId = obj.optString("taskId").takeIf { !obj.isNull("taskId") && it.isNotBlank() },
                        goalId = obj.optString("goalId").takeIf { !obj.isNull("goalId") && it.isNotBlank() },
                        label = obj.optString("label", "").take(120),
                        startedAtMs = started,
                        endedAtMs = maxOf(obj.optLong("endedAtMs", started), started),
                        createdAtMs = started,
                        updatedAtMs = obj.optLong("endedAtMs", started),
                        syncState = SyncStates.PENDING_UPSERT,
                    )
                )
                focusCount++
            }

            val inboxArr = root.optJSONArray("inbox") ?: JSONArray()
            for (i in 0 until inboxArr.length()) {
                val obj = inboxArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val content = obj.optString("content").takeIf { it.isNotBlank() } ?: continue
                db.inboxDao().upsert(
                    InboxItemEntity(
                        id = id,
                        ownerId = ownerId,
                        content = content.take(1000),
                        processed = obj.optBoolean("processed", false),
                        convertedType = obj.optString("convertedType").takeIf { !obj.isNull("convertedType") && it.isNotBlank() },
                        convertedId = obj.optString("convertedId").takeIf { !obj.isNull("convertedId") && it.isNotBlank() },
                        createdAtMs = obj.optLong("createdAtMs", now),
                        updatedAtMs = obj.optLong("updatedAtMs", now),
                        syncState = SyncStates.PENDING_UPSERT,
                    )
                )
                inboxCount++
            }

            ImportResult.Success(ImportSummary(tasksCount, goalsCount, notesCount, focusCount, inboxCount))
        } catch (e: Exception) {
            ImportResult.Error(e.message ?: "Failed to parse backup file.")
        }
    }
}

package com.example.data.sync

import com.example.data.local.GuestWorkspaceStore
import com.example.data.local.db.FocusSessionEntity
import com.example.data.local.db.GoalEntity
import com.example.data.local.db.GoalMilestoneEntity
import com.example.data.local.db.InboxItemEntity
import com.example.data.local.db.NoteBlockDraft
import com.example.data.local.db.NoteEntity
import com.example.data.local.db.NoteSerialization
import com.example.data.local.db.SubtaskEntity
import com.example.data.local.db.SyncOperationEntity
import com.example.data.local.db.SyncStates
import com.example.data.local.db.TasheelDatabase
import com.example.data.local.db.TasheelOwners
import com.example.data.local.db.TaskEntity
import com.example.data.local.db.UserPrefsEntity
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed interface SyncResult {
    data class Success(val pushedCount: Int, val pulledCount: Int) : SyncResult
    data class Skipped(val reason: String) : SyncResult
    data class Error(val message: String) : SyncResult
}

/**
 * Offline-first sync coordinator between Room (local source of truth) and Cloud Firestore.
 * - Guest mode ("local_guest") never touches Firestore.
 * - Authenticated users push pending outbox mutations first, then merge remote snapshots
 *   using clientUpdatedAtMs last-write-wins so newer local edits are never overwritten.
 */
class TasheelSyncEngine(
    private val db: TasheelDatabase,
    private val firestore: FirebaseFirestore?,
    private val ownerId: String,
) {
    private val isCloudEnabled: Boolean get() = firestore != null && ownerId != TasheelOwners.LOCAL_GUEST && ownerId.isNotBlank()

    suspend fun enqueue(collection: String, documentId: String, operation: String) {
        if (!isCloudEnabled) return
        db.syncQueueDao().enqueue(
            SyncOperationEntity(
                id = "${collection}_$documentId",
                ownerId = ownerId,
                collection = collection,
                documentId = documentId,
                operation = operation,
                createdAtMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun syncNow(): SyncResult {
        val remote = firestore ?: return SyncResult.Skipped("Local-only workspace")
        if (!isCloudEnabled) return SyncResult.Skipped("Guest mode")

        var pushed = 0
        var pulled = 0
        return try {
            val pending = db.syncQueueDao().getPending(ownerId)
            for (op in pending) {
                try {
                    pushOperation(remote, op)
                    db.syncQueueDao().delete(op.id)
                    pushed++
                } catch (e: Exception) {
                    db.syncQueueDao().markFailed(op.id, e.message ?: "sync_error")
                }
            }
            pulled += pullTasks(remote)
            pulled += pullGoals(remote)
            pulled += pullNotes(remote)
            pulled += pullFocusSessions(remote)
            pulled += pullInbox(remote)
            SyncResult.Success(pushed, pulled)
        } catch (e: Exception) {
            SyncResult.Error(e.message ?: "Sync failed")
        }
    }

    private suspend fun pushOperation(remote: FirebaseFirestore, op: SyncOperationEntity) {
        val userDoc = remote.collection("users").document(ownerId)
        val docRef = userDoc.collection(op.collection).document(op.documentId)
        if (op.operation == "delete") {
            docRef.delete().await()
            return
        }
        when (op.collection) {
            "tasks" -> {
                val task = db.taskDao().getById(ownerId, op.documentId) ?: return
                val subtasks = db.subtaskDao().getByTask(ownerId, task.id)
                val data = buildMap<String, Any> {
                    put("title", task.title.take(160))
                    put("description", task.description.take(2000))
                    put("completed", task.completed)
                    if (task.completedAtMs != null) put("completedAtMs", task.completedAtMs)
                    put("priority", task.priority)
                    put("status", task.status)
                    put("category", task.category.take(60))
                    if (task.startDateMs != null) put("startDateMs", task.startDateMs)
                    if (task.dueDateMs != null) put("dueDateMs", task.dueDateMs)
                    put("estimatedMinutes", task.estimatedMinutes.coerceIn(1, 1440))
                    put("dailyPriority", task.isDailyPriority)
                    put("recurrenceRule", task.recurrenceRule)
                    if (!task.goalId.isNullOrBlank()) put("goalId", task.goalId)
                    put("archived", task.archived)
                    put("subtasksJson", encodeSubtasks(subtasks).take(20000))
                    put("clientUpdatedAtMs", task.updatedAtMs)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                val exists = docRef.get().await().exists()
                if (!exists) {
                    docRef.set(data + ("createdAt" to FieldValue.serverTimestamp())).await()
                } else {
                    docRef.set(data, SetOptions.merge()).await()
                }
                db.taskDao().updateSyncState(ownerId, task.id, SyncStates.SYNCED)
            }

            "goals" -> {
                val goal = db.goalDao().getById(ownerId, op.documentId) ?: return
                val milestones = db.goalMilestoneDao().getByGoal(ownerId, goal.id)
                val data = buildMap<String, Any> {
                    put("title", goal.title.take(160))
                    put("description", goal.description.take(2000))
                    put("termType", goal.termType)
                    put("category", goal.category.take(60))
                    if (goal.startDateMs != null) put("startDateMs", goal.startDateMs)
                    if (goal.targetDateMs != null) put("targetDateMs", goal.targetDateMs)
                    put("manualProgressPercent", goal.manualProgressPercent.coerceIn(0, 100))
                    put("progressPercent", goal.progressPercent.coerceIn(0, 100))
                    put("completed", goal.completed)
                    put("archived", goal.archived)
                    put("milestonesJson", encodeMilestones(milestones).take(20000))
                    put("clientUpdatedAtMs", goal.updatedAtMs)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                val exists = docRef.get().await().exists()
                if (!exists) {
                    docRef.set(data + ("createdAt" to FieldValue.serverTimestamp())).await()
                } else {
                    docRef.set(data, SetOptions.merge()).await()
                }
                db.goalDao().updateSyncState(ownerId, goal.id, SyncStates.SYNCED)
            }

            "notes" -> {
                val note = db.noteDao().getById(ownerId, op.documentId) ?: return
                val blocks = db.noteDao().getBlocks(ownerId, note.id).map {
                    NoteBlockDraft(it.id, com.example.data.local.db.NoteBlockType.fromKey(it.blockType), it.content, it.payloadJson)
                }
                val data = buildMap<String, Any> {
                    put("title", note.title.take(160))
                    put("body", note.previewText.take(4000))
                    put("previewText", note.previewText.take(400))
                    put("category", note.category.take(60))
                    note.folderId?.takeIf { it.isNotBlank() }?.let { put("folderId", it.take(128)) }
                    put("docType", note.docType.take(40))
                    put("styleJson", note.styleJson.take(2000))
                    put("pinned", note.pinned)
                    put("favorite", note.favorite)
                    put("archived", note.archived)
                    note.trashedAtMs?.let { put("trashedAtMs", it) }
                    put("usesPlusFeatures", note.usesPlusFeatures)
                    put("contentHash", note.contentHash.take(128))
                    put("blocksJson", NoteSerialization.encodeBlocksJson(blocks).take(80000))
                    put("clientUpdatedAtMs", note.updatedAtMs)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                val exists = docRef.get().await().exists()
                if (!exists) {
                    docRef.set(data + ("createdAt" to FieldValue.serverTimestamp())).await()
                } else {
                    docRef.set(data, SetOptions.merge()).await()
                }
                db.noteDao().updateSyncState(ownerId, note.id, SyncStates.SYNCED)
            }

            "focus_sessions" -> {
                val s = db.focusSessionDao().getAll(ownerId).firstOrNull { it.id == op.documentId } ?: return
                val data = buildMap<String, Any> {
                    put("mode", s.mode)
                    put("plannedSeconds", s.plannedSeconds.coerceIn(60, 14400))
                    put("actualSeconds", s.actualSeconds.coerceIn(0, 14400))
                    put("completed", s.completed)
                    if (!s.taskId.isNullOrBlank()) put("taskId", s.taskId)
                    if (!s.goalId.isNullOrBlank()) put("goalId", s.goalId)
                    put("label", s.label.take(120))
                    put("startedAtMs", s.startedAtMs)
                    put("endedAtMs", maxOf(s.endedAtMs, s.startedAtMs))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(data).await()
                db.focusSessionDao().updateSyncState(ownerId, s.id, SyncStates.SYNCED)
            }

            "inbox" -> {
                val item = db.inboxDao().getById(ownerId, op.documentId) ?: return
                val data = buildMap<String, Any> {
                    put("content", item.content.take(1000))
                    put("processed", item.processed)
                    if (!item.convertedType.isNullOrBlank()) put("convertedType", item.convertedType)
                    if (!item.convertedId.isNullOrBlank()) put("convertedId", item.convertedId)
                    put("clientUpdatedAtMs", item.updatedAtMs)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                val exists = docRef.get().await().exists()
                if (!exists) {
                    docRef.set(data + ("createdAt" to FieldValue.serverTimestamp())).await()
                } else {
                    docRef.set(data, SetOptions.merge()).await()
                }
            }

            "ai_action_logs" -> {
                val log = db.aiDao().observeActionLogs(ownerId).first().firstOrNull { it.id == op.documentId } ?: return
                val data = buildMap<String, Any> {
                    put("actionName", log.actionName.take(80))
                    put("targetType", log.targetType.take(40))
                    if (!log.targetId.isNullOrBlank()) put("targetId", log.targetId)
                    put("summary", log.summary.take(300))
                    put("status", log.status)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(data).await()
            }
        }
    }

    private suspend fun pullTasks(remote: FirebaseFirestore): Int {
        val snap = remote.collection("users").document(ownerId).collection("tasks").get().await()
        var merged = 0
        for (doc in snap.documents) {
            val remoteUpdated = doc.getLong("clientUpdatedAtMs")
                ?: doc.getTimestamp("updatedAt")?.toDate()?.time
                ?: 0L
            val local = db.taskDao().getById(ownerId, doc.id)
            if (local != null && local.syncState == SyncStates.PENDING_UPSERT && local.updatedAtMs > remoteUpdated) continue
            if (local != null && local.deletedAtMs != null && local.syncState == SyncStates.PENDING_DELETE) continue
            val entity = TaskEntity(
                id = doc.id,
                ownerId = ownerId,
                title = doc.getString("title").orEmpty().ifBlank { continue },
                description = doc.getString("description").orEmpty(),
                completed = doc.getBoolean("completed") ?: false,
                completedAtMs = doc.getLong("completedAtMs"),
                priority = doc.getString("priority") ?: "medium",
                status = doc.getString("status") ?: if (doc.getBoolean("completed") == true) "completed" else "todo",
                category = doc.getString("category") ?: "general",
                startDateMs = doc.getLong("startDateMs"),
                dueDateMs = doc.getLong("dueDateMs"),
                estimatedMinutes = (doc.getLong("estimatedMinutes") ?: 30L).toInt().coerceIn(1, 1440),
                isDailyPriority = doc.getBoolean("dailyPriority") ?: false,
                recurrenceRule = doc.getString("recurrenceRule") ?: "none",
                goalId = doc.getString("goalId"),
                archived = doc.getBoolean("archived") ?: false,
                createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: remoteUpdated,
                updatedAtMs = remoteUpdated,
                syncState = SyncStates.SYNCED,
            )
            db.taskDao().upsert(entity)
            doc.getString("subtasksJson")?.let { raw ->
                val subs = decodeSubtasks(ownerId, doc.id, raw, remoteUpdated)
                if (subs.isNotEmpty()) db.subtaskDao().upsertAll(subs)
            }
            merged++
        }
        return merged
    }

    private suspend fun pullGoals(remote: FirebaseFirestore): Int {
        val snap = remote.collection("users").document(ownerId).collection("goals").get().await()
        var merged = 0
        for (doc in snap.documents) {
            val remoteUpdated = doc.getLong("clientUpdatedAtMs")
                ?: doc.getTimestamp("updatedAt")?.toDate()?.time
                ?: 0L
            val local = db.goalDao().getById(ownerId, doc.id)
            if (local != null && local.syncState == SyncStates.PENDING_UPSERT && local.updatedAtMs > remoteUpdated) continue
            if (local != null && local.deletedAtMs != null && local.syncState == SyncStates.PENDING_DELETE) continue
            val progress = (doc.getLong("progressPercent") ?: 0L).toInt().coerceIn(0, 100)
            val entity = GoalEntity(
                id = doc.id,
                ownerId = ownerId,
                title = doc.getString("title").orEmpty().ifBlank { continue },
                description = doc.getString("description").orEmpty(),
                termType = doc.getString("termType") ?: "short",
                category = doc.getString("category") ?: "personal",
                startDateMs = doc.getLong("startDateMs"),
                targetDateMs = doc.getLong("targetDateMs"),
                manualProgressPercent = (doc.getLong("manualProgressPercent") ?: progress.toLong()).toInt().coerceIn(0, 100),
                progressPercent = progress,
                completed = doc.getBoolean("completed") ?: false,
                archived = doc.getBoolean("archived") ?: false,
                createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: remoteUpdated,
                updatedAtMs = remoteUpdated,
                syncState = SyncStates.SYNCED,
            )
            db.goalDao().upsert(entity)
            doc.getString("milestonesJson")?.let { raw ->
                val ms = decodeMilestones(ownerId, doc.id, raw, remoteUpdated)
                if (ms.isNotEmpty()) db.goalMilestoneDao().upsertAll(ms)
            }
            merged++
        }
        return merged
    }

    private suspend fun pullNotes(remote: FirebaseFirestore): Int {
        val snap = remote.collection("users").document(ownerId).collection("notes").get().await()
        var merged = 0
        for (doc in snap.documents) {
            val remoteUpdated = doc.getLong("clientUpdatedAtMs")
                ?: doc.getTimestamp("updatedAt")?.toDate()?.time
                ?: 0L
            val local = db.noteDao().getById(ownerId, doc.id)
            if (local != null && local.syncState == SyncStates.PENDING_UPSERT && local.updatedAtMs > remoteUpdated) continue
            if (local != null && local.deletedAtMs != null && local.syncState == SyncStates.PENDING_DELETE) continue
            val title = doc.getString("title").orEmpty().ifBlank { continue }
            val blocksRaw = doc.getString("blocksJson")
            val blocks = if (!blocksRaw.isNullOrBlank()) {
                NoteSerialization.decodeBlocksJson(blocksRaw)
            } else {
                val legacyBody = doc.getString("body").orEmpty()
                if (legacyBody.isNotBlank()) listOf(NoteBlockDraft(id = "blk_${doc.id}_0", content = legacyBody)) else emptyList()
            }
            db.noteDao().saveNoteWithBlocksIdempotent(
                ownerId = ownerId,
                noteId = doc.id,
                title = title,
                category = doc.getString("category") ?: "general",
                pinned = doc.getBoolean("pinned") ?: false,
                archived = doc.getBoolean("archived") ?: false,
                blocks = blocks,
                nowMs = remoteUpdated.takeIf { it > 0 } ?: System.currentTimeMillis(),
                syncState = SyncStates.SYNCED,
                folderId = doc.getString("folderId"),
                favorite = doc.getBoolean("favorite") ?: local?.favorite ?: false,
                docType = doc.getString("docType") ?: local?.docType ?: "document",
                styleJson = doc.getString("styleJson") ?: local?.styleJson ?: "{}",
                trashedAtMs = doc.getLong("trashedAtMs"),
                updateFolderExplicitly = doc.contains("folderId"),
                updateTrashedExplicitly = doc.contains("trashedAtMs"),
            )
            merged++
        }
        return merged
    }

    private suspend fun pullFocusSessions(remote: FirebaseFirestore): Int {
        val snap = remote.collection("users").document(ownerId).collection("focus_sessions").get().await()
        var merged = 0
        for (doc in snap.documents) {
            val started = doc.getLong("startedAtMs") ?: continue
            val ended = doc.getLong("endedAtMs") ?: started
            val session = FocusSessionEntity(
                id = doc.id,
                ownerId = ownerId,
                mode = doc.getString("mode") ?: "focus",
                plannedSeconds = (doc.getLong("plannedSeconds") ?: 1500L).toInt(),
                actualSeconds = (doc.getLong("actualSeconds") ?: 0L).toInt(),
                completed = doc.getBoolean("completed") ?: false,
                taskId = doc.getString("taskId"),
                goalId = doc.getString("goalId"),
                label = doc.getString("label").orEmpty(),
                startedAtMs = started,
                endedAtMs = maxOf(ended, started),
                createdAtMs = started,
                updatedAtMs = ended,
                syncState = SyncStates.SYNCED,
            )
            db.focusSessionDao().upsert(session)
            merged++
        }
        return merged
    }

    private suspend fun pullInbox(remote: FirebaseFirestore): Int {
        val snap = remote.collection("users").document(ownerId).collection("inbox").get().await()
        var merged = 0
        for (doc in snap.documents) {
            val content = doc.getString("content").orEmpty().ifBlank { continue }
            val remoteUpdated = doc.getLong("clientUpdatedAtMs")
                ?: doc.getTimestamp("updatedAt")?.toDate()?.time
                ?: System.currentTimeMillis()
            val local = db.inboxDao().getById(ownerId, doc.id)
            if (local != null && local.syncState == SyncStates.PENDING_UPSERT && local.updatedAtMs > remoteUpdated) continue
            db.inboxDao().upsert(
                InboxItemEntity(
                    id = doc.id,
                    ownerId = ownerId,
                    content = content,
                    processed = doc.getBoolean("processed") ?: false,
                    convertedType = doc.getString("convertedType"),
                    convertedId = doc.getString("convertedId"),
                    createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: remoteUpdated,
                    updatedAtMs = remoteUpdated,
                    syncState = SyncStates.SYNCED,
                )
            )
            merged++
        }
        return merged
    }

    private fun encodeSubtasks(items: List<SubtaskEntity>): String = JSONArray().apply {
        items.forEachIndexed { idx, s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("title", s.title)
                put("completed", s.completed)
                put("sortOrder", idx)
            })
        }
    }.toString()

    private fun decodeSubtasks(ownerId: String, taskId: String, raw: String, ts: Long): List<SubtaskEntity> =
        runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                SubtaskEntity(
                    id = obj.optString("id").ifBlank { "sub_${UUID.randomUUID()}" },
                    ownerId = ownerId,
                    taskId = taskId,
                    title = obj.optString("title"),
                    completed = obj.optBoolean("completed", false),
                    sortOrder = obj.optInt("sortOrder", i),
                    createdAtMs = ts,
                    updatedAtMs = ts,
                    syncState = SyncStates.SYNCED,
                )
            }.filter { it.title.isNotBlank() }
        }.getOrDefault(emptyList())

    private fun encodeMilestones(items: List<GoalMilestoneEntity>): String = JSONArray().apply {
        items.forEachIndexed { idx, m ->
            put(JSONObject().apply {
                put("id", m.id)
                put("title", m.title)
                put("completed", m.completed)
                put("sortOrder", idx)
            })
        }
    }.toString()

    private fun decodeMilestones(ownerId: String, goalId: String, raw: String, ts: Long): List<GoalMilestoneEntity> =
        runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                GoalMilestoneEntity(
                    id = obj.optString("id").ifBlank { "ms_${UUID.randomUUID()}" },
                    ownerId = ownerId,
                    goalId = goalId,
                    title = obj.optString("title"),
                    completed = obj.optBoolean("completed", false),
                    sortOrder = obj.optInt("sortOrder", i),
                    createdAtMs = ts,
                    updatedAtMs = ts,
                    syncState = SyncStates.SYNCED,
                )
            }.filter { it.title.isNotBlank() }
        }.getOrDefault(emptyList())

    companion object {
        /**
         * One-time non-destructive migration of legacy DataStore guest items into Room.
         */
        suspend fun migrateLegacyGuestStoreIfNeeded(
            db: TasheelDatabase,
            guestStore: GuestWorkspaceStore,
        ) {
            val existingPrefs = db.prefsDao().getPrefs(TasheelOwners.LOCAL_GUEST)
            if (existingPrefs?.guestMigratedToRoom == true) return
            val legacy = guestStore.stateFlow.first()
            val now = System.currentTimeMillis()
            legacy.tasks.forEach { t ->
                val id = t.id.ifBlank { "guest_${UUID.randomUUID()}" }
                if (db.taskDao().getById(TasheelOwners.LOCAL_GUEST, id) == null) {
                    db.taskDao().upsert(
                        TaskEntity(
                            id = id,
                            ownerId = TasheelOwners.LOCAL_GUEST,
                            title = t.title,
                            completed = t.completed,
                            priority = t.priority,
                            status = if (t.completed) "completed" else "todo",
                            createdAtMs = now,
                            updatedAtMs = now,
                            syncState = SyncStates.SYNCED,
                        )
                    )
                }
            }
            legacy.goals.forEach { g ->
                val id = g.id.ifBlank { "guest_${UUID.randomUUID()}" }
                if (db.goalDao().getById(TasheelOwners.LOCAL_GUEST, id) == null) {
                    db.goalDao().upsert(
                        GoalEntity(
                            id = id,
                            ownerId = TasheelOwners.LOCAL_GUEST,
                            title = g.title,
                            manualProgressPercent = g.progressPercent.toInt(),
                            progressPercent = g.progressPercent.toInt(),
                            completed = g.completed,
                            createdAtMs = now,
                            updatedAtMs = now,
                            syncState = SyncStates.SYNCED,
                        )
                    )
                }
            }
            legacy.notes.forEach { n ->
                val id = n.id.ifBlank { "guest_${UUID.randomUUID()}" }
                if (db.noteDao().getById(TasheelOwners.LOCAL_GUEST, id) == null) {
                    db.noteDao().saveNoteWithBlocksIdempotent(
                        ownerId = TasheelOwners.LOCAL_GUEST,
                        noteId = id,
                        title = n.title,
                        category = "general",
                        pinned = false,
                        archived = false,
                        blocks = if (n.body.isNotBlank()) listOf(NoteBlockDraft(id = "blk_${id}_0", content = n.body)) else emptyList(),
                        nowMs = now,
                        syncState = SyncStates.SYNCED,
                    )
                }
            }
            db.prefsDao().upsertPrefs(
                (existingPrefs ?: UserPrefsEntity(ownerId = TasheelOwners.LOCAL_GUEST)).copy(
                    guestMigratedToRoom = true,
                    updatedAtMs = now,
                )
            )
        }
    }
}

package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.TasheelGoal
import com.example.data.model.TasheelNote
import com.example.data.model.TasheelTask
import com.example.data.model.TaskPriority
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID

private val Context.tasheelGuestDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tasheel_guest_workspace"
)

data class GuestWorkspaceState(
    val guestModeActive: Boolean = false,
    val tasks: List<TasheelTask> = emptyList(),
    val goals: List<TasheelGoal> = emptyList(),
    val notes: List<TasheelNote> = emptyList(),
)

/**
 * Purely device-local workspace store for Guest Mode.
 * Never uses anonymous Firebase auth and never touches Cloud Firestore.
 */
class GuestWorkspaceStore(
    private val dataStore: DataStore<Preferences>,
) {
    constructor(context: Context) : this(context.applicationContext.tasheelGuestDataStore)

    private object Keys {
        val GUEST_ACTIVE = booleanPreferencesKey("guest_mode_active")
        val TASKS_JSON = stringPreferencesKey("guest_tasks_json")
        val GOALS_JSON = stringPreferencesKey("guest_goals_json")
        val NOTES_JSON = stringPreferencesKey("guest_notes_json")
    }

    val stateFlow: Flow<GuestWorkspaceState> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            GuestWorkspaceState(
                guestModeActive = prefs[Keys.GUEST_ACTIVE] ?: false,
                tasks = parseTasks(prefs[Keys.TASKS_JSON]),
                goals = parseGoals(prefs[Keys.GOALS_JSON]),
                notes = parseNotes(prefs[Keys.NOTES_JSON]),
            )
        }

    suspend fun setGuestModeActive(active: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.GUEST_ACTIVE] = active }
    }

    suspend fun addTask(rawTitle: String, priority: TaskPriority) {
        val title = rawTitle.trim().take(120)
        if (title.isEmpty()) return
        dataStore.edit { prefs ->
            val list = parseTasks(prefs[Keys.TASKS_JSON]).toMutableList()
            list.add(
                0,
                TasheelTask(
                    id = "guest_${UUID.randomUUID()}",
                    title = title,
                    completed = false,
                    priority = priority.key,
                )
            )
            prefs[Keys.TASKS_JSON] = encodeTasks(list)
        }
    }

    suspend fun toggleTask(taskId: String, completed: Boolean) {
        dataStore.edit { prefs ->
            val updated = parseTasks(prefs[Keys.TASKS_JSON]).map {
                if (it.id == taskId) it.copy(completed = completed) else it
            }
            prefs[Keys.TASKS_JSON] = encodeTasks(updated)
        }
    }

    suspend fun deleteTask(taskId: String) {
        dataStore.edit { prefs ->
            val updated = parseTasks(prefs[Keys.TASKS_JSON]).filterNot { it.id == taskId }
            prefs[Keys.TASKS_JSON] = encodeTasks(updated)
        }
    }

    suspend fun addGoal(rawTitle: String) {
        val title = rawTitle.trim().take(120)
        if (title.isEmpty()) return
        dataStore.edit { prefs ->
            val list = parseGoals(prefs[Keys.GOALS_JSON]).toMutableList()
            list.add(
                0,
                TasheelGoal(
                    id = "guest_${UUID.randomUUID()}",
                    title = title,
                    progressPercent = 0L,
                    completed = false,
                )
            )
            prefs[Keys.GOALS_JSON] = encodeGoals(list)
        }
    }

    suspend fun updateGoalProgress(goalId: String, progressPercent: Int) {
        val clamped = progressPercent.coerceIn(0, 100)
        dataStore.edit { prefs ->
            val updated = parseGoals(prefs[Keys.GOALS_JSON]).map {
                if (it.id == goalId) it.copy(
                    progressPercent = clamped.toLong(),
                    completed = clamped == 100,
                ) else it
            }
            prefs[Keys.GOALS_JSON] = encodeGoals(updated)
        }
    }

    suspend fun deleteGoal(goalId: String) {
        dataStore.edit { prefs ->
            val updated = parseGoals(prefs[Keys.GOALS_JSON]).filterNot { it.id == goalId }
            prefs[Keys.GOALS_JSON] = encodeGoals(updated)
        }
    }

    suspend fun addNote(rawTitle: String, rawBody: String) {
        val title = rawTitle.trim().take(120)
        val body = rawBody.trim().take(2000)
        if (title.isEmpty()) return
        dataStore.edit { prefs ->
            val list = parseNotes(prefs[Keys.NOTES_JSON]).toMutableList()
            list.add(
                0,
                TasheelNote(
                    id = "guest_${UUID.randomUUID()}",
                    title = title,
                    body = body,
                )
            )
            prefs[Keys.NOTES_JSON] = encodeNotes(list)
        }
    }

    suspend fun deleteNote(noteId: String) {
        dataStore.edit { prefs ->
            val updated = parseNotes(prefs[Keys.NOTES_JSON]).filterNot { it.id == noteId }
            prefs[Keys.NOTES_JSON] = encodeNotes(updated)
        }
    }

    suspend fun clearAllGuestData() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.TASKS_JSON)
            prefs.remove(Keys.GOALS_JSON)
            prefs.remove(Keys.NOTES_JSON)
        }
    }

    private fun parseTasks(raw: String?): List<TasheelTask> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                TasheelTask(
                    id = obj.optString("id"),
                    title = obj.optString("title"),
                    completed = obj.optBoolean("completed", false),
                    priority = obj.optString("priority", TaskPriority.MEDIUM.key),
                )
            }.filter { it.id.isNotBlank() && it.title.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun encodeTasks(tasks: List<TasheelTask>): String = JSONArray().apply {
        tasks.forEach { t ->
            put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("completed", t.completed)
                put("priority", t.priority)
            })
        }
    }.toString()

    private fun parseGoals(raw: String?): List<TasheelGoal> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                TasheelGoal(
                    id = obj.optString("id"),
                    title = obj.optString("title"),
                    progressPercent = obj.optLong("progressPercent", 0L).coerceIn(0L, 100L),
                    completed = obj.optBoolean("completed", false),
                )
            }.filter { it.id.isNotBlank() && it.title.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun encodeGoals(goals: List<TasheelGoal>): String = JSONArray().apply {
        goals.forEach { g ->
            put(JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("progressPercent", g.progressPercent.coerceIn(0L, 100L))
                put("completed", g.completed)
            })
        }
    }.toString()

    private fun parseNotes(raw: String?): List<TasheelNote> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                TasheelNote(
                    id = obj.optString("id"),
                    title = obj.optString("title"),
                    body = obj.optString("body"),
                )
            }.filter { it.id.isNotBlank() && it.title.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun encodeNotes(notes: List<TasheelNote>): String = JSONArray().apply {
        notes.forEach { n ->
            put(JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("body", n.body)
            })
        }
    }.toString()
}

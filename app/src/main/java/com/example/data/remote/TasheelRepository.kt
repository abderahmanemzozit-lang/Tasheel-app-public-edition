package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.LocalOnboardingState
import com.example.data.model.PrivacyRequest
import com.example.data.model.PrivacyRequestType
import com.example.data.model.TasheelGoal
import com.example.data.model.TasheelNote
import com.example.data.model.TasheelTask
import com.example.data.model.TaskPriority
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TasheelRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireOwnerUid(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user operation.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        userDoc(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = error.findFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, "users/$userId")
                }
                throw error
            }

    fun observeTasks(userId: String): Flow<List<TasheelTask>> =
        userDoc(userId).collection("tasks")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TasheelTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = error.findFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "users/$userId/tasks")
                }
                throw error
            }

    fun observeGoals(userId: String): Flow<List<TasheelGoal>> =
        userDoc(userId).collection("goals")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TasheelGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = error.findFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "users/$userId/goals")
                }
                throw error
            }

    fun observeNotes(userId: String): Flow<List<TasheelNote>> =
        userDoc(userId).collection("notes")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TasheelNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = error.findFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "users/$userId/notes")
                }
                throw error
            }

    fun observePrivacyRequests(userId: String): Flow<List<PrivacyRequest>> =
        userDoc(userId).collection("privacy_requests")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PrivacyRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = error.findFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "users/$userId/privacy_requests")
                }
                throw error
            }

    /**
     * Idempotent profile initialization:
     * - Creates the profile ONLY when it does not already exist.
     * - Never overwrites existing user preferences during returning login.
     */
    suspend fun ensureProfileInitialized(
        user: FirebaseUser,
        localState: LocalOnboardingState,
    ): Result<UserProfile> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = requireOwnerUid(user.uid)
            val docRef = userDoc(uid)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val existing = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) {
                    return Result.success(existing)
                }
            }

            val rawName = user.displayName?.trim().orEmpty()
                .ifBlank { user.email?.substringBefore("@")?.trim().orEmpty() }
                .ifBlank { "Tasheel User" }
            val username = rawName.take(40).let { if (it.length < 2) "User" else it }
            val email = user.email?.trim().orEmpty().take(120).ifBlank { "unknown@user.invalid" }

            val createMap = buildMap<String, Any> {
                put("uid", uid)
                put("username", username)
                put("email", email)
                put("authProvider", "google.com")
                put("onboardingCompleted", localState.onboardingCompleted)
                if (!localState.discoverySource.isNullOrBlank()) {
                    put("discoverySource", localState.discoverySource)
                }
                if (localState.selectedInterests.isNotEmpty()) {
                    put("selectedInterests", localState.selectedInterests.take(10))
                }
                put("preferredLanguage", localState.preferredLanguage.code)
                put("profileInitialized", true)
                put("welcomeShown", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(createMap).await()
            val created = docRef.get().await().toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(
                uid = uid,
                username = username,
                email = email,
                authProvider = "google.com",
                onboardingCompleted = localState.onboardingCompleted,
                discoverySource = localState.discoverySource,
                selectedInterests = localState.selectedInterests.take(10),
                preferredLanguage = localState.preferredLanguage.code,
                profileInitialized = true,
                welcomeShown = false,
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markWelcomeShown(userId: String): Result<Unit> = runOwnerUpdate(
        userId = userId,
        path = "users/$userId",
        fields = mapOf(
            "welcomeShown" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
    )

    suspend fun updateUsername(userId: String, rawName: String): Result<Unit> {
        val cleaned = rawName.trim()
        if (cleaned.length !in 2..40) {
            return Result.failure(IllegalArgumentException("Username must be between 2 and 40 characters."))
        }
        return runOwnerUpdate(
            userId = userId,
            path = "users/$userId",
            fields = mapOf(
                "username" to cleaned,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
    }

    suspend fun updateLanguage(userId: String, language: AppLanguage): Result<Unit> = runOwnerUpdate(
        userId = userId,
        path = "users/$userId",
        fields = mapOf(
            "preferredLanguage" to language.code,
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
    )

    suspend fun updateOnboardingPreferences(
        userId: String,
        discoverySource: String?,
        selectedInterests: Set<String>,
        onboardingCompleted: Boolean,
    ): Result<Unit> {
        val fields = buildMap<String, Any> {
            put("onboardingCompleted", onboardingCompleted)
            if (!discoverySource.isNullOrBlank()) {
                put("discoverySource", discoverySource)
            }
            put("selectedInterests", selectedInterests.take(10))
            put("updatedAt", FieldValue.serverTimestamp())
        }
        return runOwnerUpdate(userId, "users/$userId", fields)
    }

    suspend fun addTask(userId: String, rawTitle: String, priority: TaskPriority): Result<Unit> {
        val title = rawTitle.trim()
        if (title.isEmpty() || title.length > 120) {
            return Result.failure(IllegalArgumentException("Task title must be 1 to 120 characters."))
        }
        val path = "users/$userId/tasks"
        return try {
            val uid = requireOwnerUid(userId)
            val docRef = userDoc(uid).collection("tasks").document()
            docRef.set(
                mapOf(
                    "title" to title,
                    "completed" to false,
                    "priority" to priority.key,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTask(userId: String, taskId: String, completed: Boolean): Result<Unit> =
        runOwnerUpdate(
            userId = userId,
            path = "users/$userId/tasks/$taskId",
            fields = mapOf(
                "completed" to completed,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> =
        runOwnerDelete(userId, "users/$userId/tasks/$taskId")

    suspend fun addGoal(userId: String, rawTitle: String): Result<Unit> {
        val title = rawTitle.trim()
        if (title.isEmpty() || title.length > 120) {
            return Result.failure(IllegalArgumentException("Goal title must be 1 to 120 characters."))
        }
        val path = "users/$userId/goals"
        return try {
            val uid = requireOwnerUid(userId)
            val docRef = userDoc(uid).collection("goals").document()
            docRef.set(
                mapOf(
                    "title" to title,
                    "progressPercent" to 0L,
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGoalProgress(userId: String, goalId: String, progressPercent: Int): Result<Unit> {
        val clamped = progressPercent.coerceIn(0, 100)
        return runOwnerUpdate(
            userId = userId,
            path = "users/$userId/goals/$goalId",
            fields = mapOf(
                "progressPercent" to clamped.toLong(),
                "completed" to (clamped == 100),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
    }

    suspend fun deleteGoal(userId: String, goalId: String): Result<Unit> =
        runOwnerDelete(userId, "users/$userId/goals/$goalId")

    suspend fun addNote(userId: String, rawTitle: String, rawBody: String): Result<Unit> {
        val title = rawTitle.trim()
        val body = rawBody.trim()
        if (title.isEmpty() || title.length > 120) {
            return Result.failure(IllegalArgumentException("Note title must be 1 to 120 characters."))
        }
        if (body.length > 2000) {
            return Result.failure(IllegalArgumentException("Note body cannot exceed 2000 characters."))
        }
        val path = "users/$userId/notes"
        return try {
            val uid = requireOwnerUid(userId)
            val docRef = userDoc(uid).collection("notes").document()
            docRef.set(
                mapOf(
                    "title" to title,
                    "body" to body,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(userId: String, noteId: String): Result<Unit> =
        runOwnerDelete(userId, "users/$userId/notes/$noteId")

    suspend fun submitPrivacyRequest(
        userId: String,
        type: PrivacyRequestType,
        rawSummary: String,
    ): Result<Unit> {
        val summary = rawSummary.trim().ifBlank { "Requested via Tasheel Privacy Center (${type.key})." }.take(500)
        val path = "users/$userId/privacy_requests"
        return try {
            val uid = requireOwnerUid(userId)
            val docRef = userDoc(uid).collection("privacy_requests").document()
            docRef.set(
                mapOf(
                    "requestType" to type.key,
                    "summary" to summary,
                    "status" to "submitted",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountAndAllData(userId: String): Result<Unit> {
        val basePath = "users/$userId"
        return try {
            val uid = requireOwnerUid(userId)
            val subCollections = listOf("tasks", "goals", "notes", "privacy_requests")
            for (sub in subCollections) {
                val docs = userDoc(uid).collection(sub).get().await().documents
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            userDoc(uid).delete().await()
            auth.currentUser?.delete()?.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, basePath)
            Result.failure(e)
        }
    }

    private suspend fun runOwnerUpdate(
        userId: String,
        path: String,
        fields: Map<String, Any>,
    ): Result<Unit> = try {
        requireOwnerUid(userId)
        db.document(path).update(fields).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        Result.failure(e)
    }

    private suspend fun runOwnerDelete(
        userId: String,
        path: String,
    ): Result<Unit> = try {
        requireOwnerUid(userId)
        db.document(path).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, path)
        Result.failure(e)
    }
}

fun Throwable.findFirestoreException(): FirebaseFirestoreException? =
    generateSequence(this) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()

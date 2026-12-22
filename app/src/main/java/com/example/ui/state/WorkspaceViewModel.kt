package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.OnboardingStore
import com.example.data.model.AppLanguage
import com.example.data.model.LocalOnboardingState
import com.example.data.model.PrivacyRequest
import com.example.data.model.PrivacyRequestType
import com.example.data.model.TasheelGoal
import com.example.data.model.TasheelNote
import com.example.data.model.TasheelTask
import com.example.data.model.TaskPriority
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.TasheelRepository
import com.example.data.remote.findFirestoreException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProfileInitState {
    data object Idle : ProfileInitState
    data object Initializing : ProfileInitState
    data class Ready(val profile: UserProfile) : ProfileInitState
    data class Error(val message: String) : ProfileInitState
}

sealed interface AccountDeletionState {
    data object Idle : AccountDeletionState
    data object Deleting : AccountDeletionState
    data object Deleted : AccountDeletionState
    data object RequiresReauth : AccountDeletionState
    data class Error(val message: String) : AccountDeletionState
}

class WorkspaceViewModel(
    private val repository: TasheelRepository,
    private val onboardingStore: OnboardingStore,
    val currentUserId: String,
) : ViewModel() {

    private val _profileInitState = MutableStateFlow<ProfileInitState>(ProfileInitState.Idle)
    val profileInitState: StateFlow<ProfileInitState> = _profileInitState.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _actionSuccess = MutableStateFlow<String?>(null)
    val actionSuccess: StateFlow<String?> = _actionSuccess.asStateFlow()

    private val _deletionState = MutableStateFlow<AccountDeletionState>(AccountDeletionState.Idle)
    val deletionState: StateFlow<AccountDeletionState> = _deletionState.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { profile ->
            if (profile != null) {
                viewModelScope.launch {
                    onboardingStore.syncFromRemoteProfile(
                        onboardingCompleted = profile.onboardingCompleted,
                        discoverySource = profile.discoverySource,
                        selectedInterests = profile.selectedInterests,
                        preferredLanguage = profile.preferredLanguage,
                        profileInitialized = profile.profileInitialized,
                        welcomeShown = profile.welcomeShown,
                    )
                }
            }
            UiState.Success(profile)
        }
        .catch { error ->
            val fsError = error.findFirestoreException()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", fsError ?: error)
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val tasksState: StateFlow<UiState<List<TasheelTask>>> = repository.observeTasks(currentUserId)
        .map<List<TasheelTask>, UiState<List<TasheelTask>>> { list ->
            UiState.Success(list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) })
        }
        .catch { error ->
            val fsError = error.findFirestoreException()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing tasks", fsError ?: error)
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load tasks"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val goalsState: StateFlow<UiState<List<TasheelGoal>>> = repository.observeGoals(currentUserId)
        .map<List<TasheelGoal>, UiState<List<TasheelGoal>>> { list ->
            UiState.Success(list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) })
        }
        .catch { error ->
            val fsError = error.findFirestoreException()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing goals", fsError ?: error)
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load goals"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val notesState: StateFlow<UiState<List<TasheelNote>>> = repository.observeNotes(currentUserId)
        .map<List<TasheelNote>, UiState<List<TasheelNote>>> { list ->
            UiState.Success(list.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) })
        }
        .catch { error ->
            val fsError = error.findFirestoreException()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing notes", fsError ?: error)
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load notes"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val privacyRequestsState: StateFlow<UiState<List<PrivacyRequest>>> =
        repository.observePrivacyRequests(currentUserId)
            .map<List<PrivacyRequest>, UiState<List<PrivacyRequest>>> { list ->
                UiState.Success(list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) })
            }
            .catch { error ->
                val fsError = error.findFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing privacy requests", fsError ?: error)
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load requests"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    fun initializeProfile(user: FirebaseUser, localState: LocalOnboardingState) {
        if (_profileInitState.value is ProfileInitState.Initializing) return
        _profileInitState.value = ProfileInitState.Initializing
        viewModelScope.launch {
            repository.ensureProfileInitialized(user, localState)
                .onSuccess { profile ->
                    onboardingStore.syncFromRemoteProfile(
                        onboardingCompleted = profile.onboardingCompleted || localState.onboardingCompleted,
                        discoverySource = profile.discoverySource ?: localState.discoverySource,
                        selectedInterests = profile.selectedInterests.ifEmpty { localState.selectedInterests.toList() },
                        preferredLanguage = profile.preferredLanguage,
                        profileInitialized = profile.profileInitialized,
                        welcomeShown = profile.welcomeShown,
                    )
                    _profileInitState.value = ProfileInitState.Ready(profile)
                }
                .onFailure { error ->
                    _profileInitState.value = ProfileInitState.Error(
                        error.message ?: "Profile initialization failed."
                    )
                }
        }
    }

    fun markWelcomeShown() {
        viewModelScope.launch {
            onboardingStore.setWelcomeShown(true)
            repository.markWelcomeShown(currentUserId)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            repository.updateUsername(currentUserId, name)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            onboardingStore.setPreferredLanguage(language)
            repository.updateLanguage(currentUserId, language)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun syncOnboardingUpdates(sourceKey: String?, interests: Set<String>) {
        viewModelScope.launch {
            onboardingStore.saveDiscoverySource(sourceKey)
            onboardingStore.saveSelectedInterests(interests)
            onboardingStore.markOnboardingCompleted()
            repository.updateOnboardingPreferences(
                userId = currentUserId,
                discoverySource = sourceKey,
                selectedInterests = interests,
                onboardingCompleted = true,
            ).onFailure { _actionError.value = it.message }
        }
    }

    fun addTask(title: String, priority: TaskPriority) {
        viewModelScope.launch {
            repository.addTask(currentUserId, title, priority)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun toggleTask(taskId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleTask(currentUserId, taskId, completed)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(currentUserId, taskId)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun addGoal(title: String) {
        viewModelScope.launch {
            repository.addGoal(currentUserId, title)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun updateGoalProgress(goalId: String, progress: Int) {
        viewModelScope.launch {
            repository.updateGoalProgress(currentUserId, goalId, progress)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteGoal(currentUserId, goalId)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun addNote(title: String, body: String) {
        viewModelScope.launch {
            repository.addNote(currentUserId, title, body)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(currentUserId, noteId)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun submitPrivacyRequest(type: PrivacyRequestType, summary: String, successMessage: String) {
        viewModelScope.launch {
            repository.submitPrivacyRequest(currentUserId, type, summary)
                .onSuccess { _actionSuccess.value = successMessage }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun deleteAccountAndData() {
        if (_deletionState.value is AccountDeletionState.Deleting) return
        _deletionState.value = AccountDeletionState.Deleting
        viewModelScope.launch {
            repository.deleteAccountAndAllData(currentUserId)
                .onSuccess {
                    onboardingStore.clearForAccountDeletion()
                    _deletionState.value = AccountDeletionState.Deleted
                }
                .onFailure { error ->
                    _deletionState.value = if (error is FirebaseAuthRecentLoginRequiredException) {
                        AccountDeletionState.RequiresReauth
                    } else {
                        AccountDeletionState.Error(error.message ?: "Account deletion failed.")
                    }
                }
        }
    }

    fun resetDeletionState() {
        _deletionState.value = AccountDeletionState.Idle
    }

    fun clearMessages() {
        _actionError.value = null
        _actionSuccess.value = null
    }

    companion object {
        private const val TAG = "WorkspaceVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }
}

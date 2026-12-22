package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    ARABIC("ar");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code == raw } ?: ENGLISH
    }
}

enum class DiscoverySource(val key: String) {
    GOOGLE_SEARCH("google_search"),
    SOCIAL_MEDIA("social_media"),
    YOUTUBE("youtube"),
    FRIENDS_FAMILY("friends_family"),
    APP_STORE("app_store"),
    OTHER("other"),
    PREFER_NOT_TO_SAY("prefer_not_to_say");

    companion object {
        fun fromKey(raw: String?): DiscoverySource? =
            entries.firstOrNull { it.key == raw }
    }
}

enum class TasheelInterest(val key: String) {
    TASKS("tasks"),
    GOALS("goals"),
    NOTES("notes"),
    FOCUS("focus"),
    AI("ai"),
    STUDY("study"),
    WORK("work"),
    PERSONAL("personal"),
    OTHER("other"),
    PREFER_NOT_TO_SAY("prefer_not_to_say");

    companion object {
        fun fromKey(raw: String?): TasheelInterest? =
            entries.firstOrNull { it.key == raw }
    }
}

enum class TaskPriority(val key: String) {
    LOW("low"),
    MEDIUM("medium"),
    HIGH("high");

    companion object {
        fun fromKey(raw: String?): TaskPriority =
            entries.firstOrNull { it.key == raw } ?: MEDIUM
    }
}

enum class PrivacyRequestType(val key: String) {
    ACCESS("access"),
    CORRECTION("correction"),
    DELETION("deletion");

    companion object {
        fun fromKey(raw: String?): PrivacyRequestType =
            entries.firstOrNull { it.key == raw } ?: ACCESS
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "",
    val username: String = "",
    val email: String = "",
    val authProvider: String = "google.com",
    val onboardingCompleted: Boolean = false,
    val discoverySource: String? = null,
    val selectedInterests: List<String> = emptyList(),
    val preferredLanguage: String = "en",
    val profileInitialized: Boolean = false,
    val welcomeShown: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TasheelTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val completed: Boolean = false,
    val priority: String = "medium",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TasheelGoal(
    @DocumentId val id: String = "",
    val title: String = "",
    val progressPercent: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TasheelNote(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PrivacyRequest(
    @DocumentId val id: String = "",
    val requestType: String = "access",
    val summary: String = "",
    val status: String = "submitted",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class LocalOnboardingState(
    val loaded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val discoverySource: String? = null,
    val selectedInterests: Set<String> = emptySet(),
    val preferredLanguage: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: String = "light",
    val profileInitialized: Boolean = false,
    val welcomeShown: Boolean = false,
)

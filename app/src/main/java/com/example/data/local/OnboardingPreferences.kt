package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.LocalOnboardingState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.tasheelOnboardingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tasheel_onboarding_prefs"
)

interface OnboardingStore {
    val stateFlow: Flow<LocalOnboardingState>
    suspend fun saveDiscoverySource(sourceKey: String?)
    suspend fun saveSelectedInterests(interestKeys: Set<String>)
    suspend fun markOnboardingCompleted()
    suspend fun setPreferredLanguage(language: AppLanguage)
    suspend fun setThemeMode(mode: String) {}
    suspend fun setProfileInitialized(initialized: Boolean)
    suspend fun setWelcomeShown(shown: Boolean)
    suspend fun syncFromRemoteProfile(
        onboardingCompleted: Boolean,
        discoverySource: String?,
        selectedInterests: List<String>,
        preferredLanguage: String,
        profileInitialized: Boolean,
        welcomeShown: Boolean,
    )
    suspend fun clearForAccountDeletion()
}

class DataStoreOnboardingStore(
    private val dataStore: DataStore<Preferences>,
) : OnboardingStore {

    constructor(context: Context) : this(context.applicationContext.tasheelOnboardingDataStore)

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DISCOVERY_SOURCE = stringPreferencesKey("discovery_source")
        val SELECTED_INTERESTS = stringSetPreferencesKey("selected_interests")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PROFILE_INITIALIZED = booleanPreferencesKey("profile_initialized")
        val WELCOME_SHOWN = booleanPreferencesKey("welcome_shown")
    }

    override val stateFlow: Flow<LocalOnboardingState> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            LocalOnboardingState(
                loaded = true,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                discoverySource = prefs[Keys.DISCOVERY_SOURCE],
                selectedInterests = prefs[Keys.SELECTED_INTERESTS] ?: emptySet(),
                preferredLanguage = AppLanguage.fromCode(prefs[Keys.PREFERRED_LANGUAGE]),
                themeMode = prefs[Keys.THEME_MODE] ?: "light",
                profileInitialized = prefs[Keys.PROFILE_INITIALIZED] ?: false,
                welcomeShown = prefs[Keys.WELCOME_SHOWN] ?: false,
            )
        }

    override suspend fun saveDiscoverySource(sourceKey: String?) {
        dataStore.edit { prefs ->
            if (sourceKey.isNullOrBlank()) {
                prefs.remove(Keys.DISCOVERY_SOURCE)
            } else {
                prefs[Keys.DISCOVERY_SOURCE] = sourceKey
            }
        }
    }

    override suspend fun saveSelectedInterests(interestKeys: Set<String>) {
        dataStore.edit { prefs ->
            prefs[Keys.SELECTED_INTERESTS] = interestKeys.take(10).toSet()
        }
    }

    override suspend fun markOnboardingCompleted() {
        dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    override suspend fun setPreferredLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE] = language.code
        }
    }

    override suspend fun setThemeMode(mode: String) {
        val safe = when (mode) {
            "light", "dark" -> mode
            else -> "system"
        }
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = safe
        }
    }

    override suspend fun setProfileInitialized(initialized: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.PROFILE_INITIALIZED] = initialized
        }
    }

    override suspend fun setWelcomeShown(shown: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.WELCOME_SHOWN] = shown
        }
    }

    override suspend fun syncFromRemoteProfile(
        onboardingCompleted: Boolean,
        discoverySource: String?,
        selectedInterests: List<String>,
        preferredLanguage: String,
        profileInitialized: Boolean,
        welcomeShown: Boolean,
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = onboardingCompleted || (prefs[Keys.ONBOARDING_COMPLETED] ?: false)
            if (!discoverySource.isNullOrBlank()) {
                prefs[Keys.DISCOVERY_SOURCE] = discoverySource
            }
            if (selectedInterests.isNotEmpty()) {
                prefs[Keys.SELECTED_INTERESTS] = selectedInterests.take(10).toSet()
            }
            prefs[Keys.PREFERRED_LANGUAGE] = AppLanguage.fromCode(preferredLanguage).code
            prefs[Keys.PROFILE_INITIALIZED] = profileInitialized
            prefs[Keys.WELCOME_SHOWN] = welcomeShown || (prefs[Keys.WELCOME_SHOWN] ?: false)
        }
    }

    override suspend fun clearForAccountDeletion() {
        dataStore.edit { prefs ->
            val currentLang = prefs[Keys.PREFERRED_LANGUAGE]
            val currentTheme = prefs[Keys.THEME_MODE]
            prefs.clear()
            if (currentLang != null) {
                prefs[Keys.PREFERRED_LANGUAGE] = currentLang
            }
            if (currentTheme != null) {
                prefs[Keys.THEME_MODE] = currentTheme
            }
        }
    }
}

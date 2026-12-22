package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.AiKeyStore
import com.example.data.entitlement.EntitlementManager
import com.example.data.local.DataStoreOnboardingStore
import com.example.data.local.GuestWorkspaceState
import com.example.data.local.GuestWorkspaceStore
import com.example.data.local.db.TasheelDatabase
import com.example.data.local.db.TasheelOwners
import com.example.data.model.AppLanguage
import com.example.data.model.LocalOnboardingState
import com.example.data.model.UiState
import com.example.data.notifications.ReminderScheduler
import com.example.data.remote.TasheelRepository
import com.example.data.repository.OfflineFirstTasheelRepository
import com.example.data.sync.TasheelSyncEngine
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.signOutFromTasheel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.OnboardingDiscoveryScreen
import com.example.ui.screens.OnboardingInterestsScreen
import com.example.ui.screens.OnboardingPersonalizeScreen
import com.example.ui.screens.PostAuthWelcomeScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.StartupSplashScreen
import com.example.ui.screens.TasheelWorkspaceShell
import com.example.ui.screens.WelcomeScreen
import com.example.ui.state.AccountDeletionState
import com.example.ui.state.ProfileInitState
import com.example.ui.state.StartupInputs
import com.example.ui.state.StartupRouter
import com.example.ui.state.TasheelAppViewModel
import com.example.ui.state.TasheelRoutes
import com.example.ui.state.WorkspaceViewModel
import com.example.ui.theme.TasheelTheme
import com.example.ui.theme.resolveDarkTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        var keepSplashVisible = true
        splashScreen.setKeepOnScreenCondition { keepSplashVisible }

        enableEdgeToEdge()
        setContent {
            TasheelAppRoot(onFirstFrameReady = { keepSplashVisible = false })
        }
    }
}

private class LocalizedActivityContextWrapper(
    base: Context,
    private val configContext: Context,
) : ContextWrapper(base) {
    override fun getResources(): Resources = configContext.resources
    override fun getAssets(): AssetManager = configContext.assets
}

@Composable
private fun rememberLocalizedContext(
    language: AppLanguage,
    baseConfig: Configuration,
): Context {
    val base = LocalContext.current
    return remember(base, language, baseConfig) {
        val locale = Locale.forLanguageTag(language.code)
        Locale.setDefault(locale)
        val config = Configuration(baseConfig)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        val configContext = base.createConfigurationContext(config)
        LocalizedActivityContextWrapper(base, configContext)
    }
}

@Composable
private fun TasheelAppRoot(
    onFirstFrameReady: () -> Unit,
) {
    val appContext = LocalContext.current.applicationContext
    val onboardingStore = remember(appContext) { DataStoreOnboardingStore(appContext) }
    val guestStore = remember(appContext) { GuestWorkspaceStore(appContext) }
    val localState by onboardingStore.stateFlow.collectAsStateWithLifecycle(
        initialValue = LocalOnboardingState(loaded = false)
    )
    val guestState by guestStore.stateFlow.collectAsStateWithLifecycle(
        initialValue = GuestWorkspaceState()
    )

    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }
    var autoSignInDone by remember { mutableStateOf(auth.currentUser != null) }

    val activityContext = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(activityContext) { CredentialManager.create(activityContext) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (!autoSignInDone) {
            attemptAutoSignIn(
                context = activityContext,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { user ->
                    currentUser = user
                    autoSignInDone = true
                },
                onUnauthenticated = {
                    autoSignInDone = true
                },
            )
        }
    }

    LaunchedEffect(localState.loaded, autoSignInDone) {
        if (localState.loaded) {
            onFirstFrameReady()
        }
    }

    val activeLanguage = localState.preferredLanguage
    val activeThemeMode = localState.themeMode
    val currentConfig = LocalConfiguration.current
    val localizedContext = rememberLocalizedContext(activeLanguage, currentConfig)

    val toggleLanguage: () -> Unit = {
        val next = if (activeLanguage == AppLanguage.ENGLISH) AppLanguage.ARABIC else AppLanguage.ENGLISH
        scope.launch { onboardingStore.setPreferredLanguage(next) }
    }

    val changeThemeMode: (String) -> Unit = { mode ->
        scope.launch { onboardingStore.setThemeMode(mode) }
    }

    val activityResultOwner = LocalActivityResultRegistryOwner.current
        ?: (activityContext as? ActivityResultRegistryOwner)
    val backDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
        ?: (activityContext as? OnBackPressedDispatcherOwner)

    val providedValues = buildList {
        add(LocalContext provides localizedContext)
        if (activityResultOwner != null) {
            add(LocalActivityResultRegistryOwner provides activityResultOwner)
        }
        if (backDispatcherOwner != null) {
            add(LocalOnBackPressedDispatcherOwner provides backDispatcherOwner)
        }
    }.toTypedArray()

    CompositionLocalProvider(*providedValues) {
        val systemDark = isSystemInDarkTheme()
        TasheelTheme(
            darkTheme = resolveDarkTheme(activeThemeMode, systemDark),
            isArabic = activeLanguage == AppLanguage.ARABIC,
        ) {
            var currentRoute by remember { mutableStateOf(TasheelRoutes.STARTUP) }
            var previousRoute by remember { mutableStateOf(TasheelRoutes.WELCOME) }
            var replayingOnboarding by remember { mutableStateOf(false) }

            // Resolve initial route once DataStore loads (no artificial delay)
            LaunchedEffect(localState.loaded, currentUser?.uid) {
                if (!localState.loaded) return@LaunchedEffect
                if (currentRoute == TasheelRoutes.STARTUP) {
                    currentRoute = StartupRouter.resolveInitialRoute(
                        StartupInputs(
                            onboardingCompleted = localState.onboardingCompleted,
                            isAuthenticated = currentUser != null,
                            profileInitialized = localState.profileInitialized,
                            welcomeShown = localState.welcomeShown,
                            guestModeActive = guestState.guestModeActive,
                        )
                    )
                } else if (currentUser != null && currentRoute == TasheelRoutes.AUTH) {
                    currentRoute = StartupRouter.resolveAuthenticatedRoute(localState.welcomeShown)
                } else if (currentUser == null && (currentRoute == TasheelRoutes.WORKSPACE || currentRoute == TasheelRoutes.READY)) {
                    currentRoute = if (localState.onboardingCompleted) TasheelRoutes.AUTH else TasheelRoutes.WELCOME
                }
            }

            // Authenticated session gated by user UID
            val user = currentUser
            if (user != null && (currentRoute == TasheelRoutes.READY || currentRoute == TasheelRoutes.WORKSPACE || currentRoute == TasheelRoutes.PRIVACY || replayingOnboarding)) {
                key(user.uid) {
                    val workspaceViewModel: WorkspaceViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val dbId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(dbId)
                                WorkspaceViewModel(
                                    repository = TasheelRepository(db),
                                    onboardingStore = DataStoreOnboardingStore(app),
                                    currentUserId = user.uid,
                                )
                            }
                        }
                    )

                    val appViewModel: TasheelAppViewModel = viewModel(
                        key = "app_${user.uid}",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val dbId = app.getString(R.string.firestore_database_id)
                                val remoteDb = FirebaseFirestore.getInstance(dbId)
                                val roomDb = TasheelDatabase.getInstance(app)
                                val syncEngine = TasheelSyncEngine(roomDb, remoteDb, user.uid)
                                val entitlement = EntitlementManager(roomDb.prefsDao(), user.uid)
                                val repo = OfflineFirstTasheelRepository(
                                    db = roomDb,
                                    syncEngine = syncEngine,
                                    reminderScheduler = ReminderScheduler(app),
                                    entitlementManager = entitlement,
                                    ownerId = user.uid,
                                )
                                TasheelAppViewModel(roomDb, repo, AiKeyStore(app))
                            }
                        },
                    )

                    val profileInitState by workspaceViewModel.profileInitState.collectAsStateWithLifecycle()
                    val profileState by workspaceViewModel.profileState.collectAsStateWithLifecycle()
                    val privacyRequestsState by workspaceViewModel.privacyRequestsState.collectAsStateWithLifecycle()
                    val deletionState by workspaceViewModel.deletionState.collectAsStateWithLifecycle()

                    LaunchedEffect(user.uid) {
                        if (profileInitState is ProfileInitState.Idle) {
                            workspaceViewModel.initializeProfile(user, localState)
                        }
                    }

                    LaunchedEffect(deletionState) {
                        if (deletionState is AccountDeletionState.Deleted) {
                            currentUser = null
                            currentRoute = TasheelRoutes.WELCOME
                            replayingOnboarding = false
                        }
                    }

                    val requestSavedMessage = stringResource(R.string.privacy_request_sent)

                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "auth_content_transition",
                    ) { route ->
                        when (route) {
                            TasheelRoutes.READY -> PostAuthWelcomeScreen(
                                initState = profileInitState,
                                onRetryInit = { workspaceViewModel.initializeProfile(user, localState) },
                                onContinueToHome = {
                                    workspaceViewModel.markWelcomeShown()
                                    currentRoute = TasheelRoutes.WORKSPACE
                                },
                            )

                            TasheelRoutes.ONBOARDING_DISCOVERY -> OnboardingDiscoveryScreen(
                                selectedSourceKey = localState.discoverySource,
                                onSelectSource = { src ->
                                    scope.launch { onboardingStore.saveDiscoverySource(src) }
                                },
                                onContinue = { currentRoute = TasheelRoutes.ONBOARDING_INTERESTS },
                                onSkip = {
                                    replayingOnboarding = false
                                    currentRoute = TasheelRoutes.WORKSPACE
                                },
                                onBack = {
                                    replayingOnboarding = false
                                    currentRoute = TasheelRoutes.WORKSPACE
                                },
                            )

                            TasheelRoutes.ONBOARDING_INTERESTS -> OnboardingInterestsScreen(
                                selectedInterestKeys = localState.selectedInterests,
                                onToggleInterest = { key ->
                                    val updated = localState.selectedInterests.toMutableSet().apply {
                                        if (contains(key)) remove(key) else add(key)
                                    }
                                    scope.launch { onboardingStore.saveSelectedInterests(updated) }
                                },
                                onContinue = { currentRoute = TasheelRoutes.ONBOARDING_PERSONALIZE },
                                onSkip = {
                                    replayingOnboarding = false
                                    currentRoute = TasheelRoutes.WORKSPACE
                                },
                                onBack = { currentRoute = TasheelRoutes.ONBOARDING_DISCOVERY },
                            )

                            TasheelRoutes.ONBOARDING_PERSONALIZE -> OnboardingPersonalizeScreen(
                                selectedInterestKeys = localState.selectedInterests,
                                finishButtonLabel = stringResource(R.string.action_save),
                                onFinish = {
                                    workspaceViewModel.syncOnboardingUpdates(
                                        localState.discoverySource,
                                        localState.selectedInterests,
                                    )
                                    replayingOnboarding = false
                                    currentRoute = TasheelRoutes.WORKSPACE
                                },
                                onSkip = {
                                    replayingOnboarding = false
                                    currentRoute = TasheelRoutes.WORKSPACE
                                },
                                onBack = { currentRoute = TasheelRoutes.ONBOARDING_INTERESTS },
                            )

                            TasheelRoutes.PRIVACY -> PrivacyPolicyScreen(
                                isAuthenticated = true,
                                submittedRequests = (privacyRequestsState as? UiState.Success)?.data.orEmpty(),
                                onSubmitRequest = { type, summary ->
                                    workspaceViewModel.submitPrivacyRequest(type, summary, requestSavedMessage)
                                },
                                onBack = { currentRoute = previousRoute },
                            )

                            else -> {
                                val profile = (profileState as? UiState.Success)?.data
                                TasheelWorkspaceShell(
                                    viewModel = appViewModel,
                                    displayName = profile?.username?.ifBlank { user.displayName ?: "Tasheel" } ?: (user.displayName ?: "Tasheel"),
                                    email = profile?.email?.ifBlank { user.email.orEmpty() } ?: user.email.orEmpty(),
                                    language = activeLanguage,
                                    themeMode = activeThemeMode,
                                    onThemeModeChange = { mode ->
                                        changeThemeMode(mode)
                                        appViewModel.setThemeMode(mode)
                                    },
                                    onToggleLanguage = {
                                        val next = if (activeLanguage == AppLanguage.ENGLISH) AppLanguage.ARABIC else AppLanguage.ENGLISH
                                        workspaceViewModel.updateLanguage(next)
                                    },
                                    onOpenPrivacy = {
                                        previousRoute = TasheelRoutes.WORKSPACE
                                        currentRoute = TasheelRoutes.PRIVACY
                                    },
                                    onReplayOnboarding = {
                                        replayingOnboarding = true
                                        currentRoute = TasheelRoutes.ONBOARDING_DISCOVERY
                                    },
                                    onSignOut = {
                                        signOutFromTasheel(credentialManager, scope) {
                                            currentUser = null
                                            currentRoute = TasheelRoutes.AUTH
                                        }
                                    },
                                    onDeleteAccount = {
                                        scope.launch { appViewModel.repository.clearAllLocalDataForOwner() }
                                        workspaceViewModel.deleteAccountAndData()
                                    },
                                    onExitGuest = {},
                                )
                            }
                        }
                    }
                }
            } else {
                // Unauthenticated Flow (zero Firestore listeners composed!)
                var guestToastMessage by remember { mutableStateOf<String?>(null) }
                val guestClearedLabel = stringResource(R.string.guest_cleared_message)
                val guestDisplayName = stringResource(R.string.guest_profile_name)

                AnimatedContent(
                    targetState = currentRoute,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "unauth_content_transition",
                ) { route ->
                    when (route) {
                        TasheelRoutes.STARTUP -> StartupSplashScreen()

                        TasheelRoutes.WELCOME -> WelcomeScreen(
                            language = activeLanguage,
                            onToggleLanguage = toggleLanguage,
                            onGetStarted = { currentRoute = TasheelRoutes.ONBOARDING_DISCOVERY },
                            onSignInClick = {
                                scope.launch { onboardingStore.markOnboardingCompleted() }
                                currentRoute = TasheelRoutes.AUTH
                            },
                            onExploreAsGuest = {
                                scope.launch {
                                    onboardingStore.markOnboardingCompleted()
                                    guestStore.setGuestModeActive(true)
                                }
                                currentRoute = TasheelRoutes.GUEST_WORKSPACE
                            },
                        )

                        TasheelRoutes.GUEST_WORKSPACE -> {
                            val guestAppViewModel: TasheelAppViewModel = viewModel(
                                key = "app_local_guest",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val roomDb = TasheelDatabase.getInstance(app)
                                        val syncEngine = TasheelSyncEngine(roomDb, null, TasheelOwners.LOCAL_GUEST)
                                        val entitlement = EntitlementManager(roomDb.prefsDao(), TasheelOwners.LOCAL_GUEST)
                                        val repo = OfflineFirstTasheelRepository(
                                            db = roomDb,
                                            syncEngine = syncEngine,
                                            reminderScheduler = ReminderScheduler(app),
                                            entitlementManager = entitlement,
                                            ownerId = TasheelOwners.LOCAL_GUEST,
                                        )
                                        TasheelAppViewModel(roomDb, repo, AiKeyStore(app))
                                    }
                                },
                            )
                            LaunchedEffect(Unit) {
                                TasheelSyncEngine.migrateLegacyGuestStoreIfNeeded(guestAppViewModel.db, guestStore)
                            }
                            TasheelWorkspaceShell(
                                viewModel = guestAppViewModel,
                                displayName = guestDisplayName,
                                email = "",
                                language = activeLanguage,
                                themeMode = activeThemeMode,
                                onThemeModeChange = { mode ->
                                    changeThemeMode(mode)
                                    guestAppViewModel.setThemeMode(mode)
                                },
                                onToggleLanguage = toggleLanguage,
                                onOpenPrivacy = {
                                    previousRoute = TasheelRoutes.GUEST_WORKSPACE
                                    currentRoute = TasheelRoutes.PRIVACY
                                },
                                onReplayOnboarding = {
                                    previousRoute = TasheelRoutes.GUEST_WORKSPACE
                                    currentRoute = TasheelRoutes.ONBOARDING_DISCOVERY
                                },
                                onSignOut = {
                                    scope.launch { guestStore.setGuestModeActive(false) }
                                    currentRoute = TasheelRoutes.AUTH
                                },
                                onDeleteAccount = {},
                                onExitGuest = {
                                    scope.launch { guestStore.setGuestModeActive(false) }
                                    currentRoute = TasheelRoutes.AUTH
                                },
                            )
                        }

                        TasheelRoutes.ONBOARDING_DISCOVERY -> OnboardingDiscoveryScreen(
                            selectedSourceKey = localState.discoverySource,
                            onSelectSource = { src ->
                                scope.launch { onboardingStore.saveDiscoverySource(src) }
                            },
                            onContinue = { currentRoute = TasheelRoutes.ONBOARDING_INTERESTS },
                            onSkip = {
                                scope.launch { onboardingStore.markOnboardingCompleted() }
                                currentRoute = if (guestState.guestModeActive) {
                                    TasheelRoutes.GUEST_WORKSPACE
                                } else {
                                    TasheelRoutes.AUTH
                                }
                            },
                            onBack = {
                                currentRoute = if (guestState.guestModeActive) {
                                    TasheelRoutes.GUEST_WORKSPACE
                                } else {
                                    TasheelRoutes.WELCOME
                                }
                            },
                        )

                        TasheelRoutes.ONBOARDING_INTERESTS -> OnboardingInterestsScreen(
                            selectedInterestKeys = localState.selectedInterests,
                            onToggleInterest = { key ->
                                val updated = localState.selectedInterests.toMutableSet().apply {
                                    if (contains(key)) remove(key) else add(key)
                                }
                                scope.launch { onboardingStore.saveSelectedInterests(updated) }
                            },
                            onContinue = { currentRoute = TasheelRoutes.ONBOARDING_PERSONALIZE },
                            onSkip = {
                                scope.launch { onboardingStore.markOnboardingCompleted() }
                                currentRoute = if (guestState.guestModeActive) {
                                    TasheelRoutes.GUEST_WORKSPACE
                                } else {
                                    TasheelRoutes.AUTH
                                }
                            },
                            onBack = { currentRoute = TasheelRoutes.ONBOARDING_DISCOVERY },
                        )

                        TasheelRoutes.ONBOARDING_PERSONALIZE -> OnboardingPersonalizeScreen(
                            selectedInterestKeys = localState.selectedInterests,
                            finishButtonLabel = if (guestState.guestModeActive) {
                                stringResource(R.string.action_save)
                            } else {
                                stringResource(R.string.personalize_finish)
                            },
                            onFinish = {
                                scope.launch { onboardingStore.markOnboardingCompleted() }
                                currentRoute = if (guestState.guestModeActive) {
                                    TasheelRoutes.GUEST_WORKSPACE
                                } else {
                                    TasheelRoutes.AUTH
                                }
                            },
                            onSkip = {
                                scope.launch { onboardingStore.markOnboardingCompleted() }
                                currentRoute = if (guestState.guestModeActive) {
                                    TasheelRoutes.GUEST_WORKSPACE
                                } else {
                                    TasheelRoutes.AUTH
                                }
                            },
                            onBack = { currentRoute = TasheelRoutes.ONBOARDING_INTERESTS },
                        )

                        TasheelRoutes.PRIVACY -> PrivacyPolicyScreen(
                            isAuthenticated = false,
                            submittedRequests = emptyList(),
                            onSubmitRequest = { _, _ -> },
                            onBack = { currentRoute = previousRoute },
                        )

                        else -> AuthScreen(
                            language = activeLanguage,
                            onToggleLanguage = toggleLanguage,
                            onAuthSuccess = { signedInUser ->
                                scope.launch { guestStore.setGuestModeActive(false) }
                                currentUser = signedInUser
                                currentRoute = StartupRouter.resolveAuthenticatedRoute(localState.welcomeShown)
                            },
                            onOpenPrivacy = {
                                previousRoute = TasheelRoutes.AUTH
                                currentRoute = TasheelRoutes.PRIVACY
                            },
                            onReplayOnboarding = {
                                currentRoute = TasheelRoutes.ONBOARDING_DISCOVERY
                            },
                            onExploreAsGuest = {
                                scope.launch {
                                    onboardingStore.markOnboardingCompleted()
                                    guestStore.setGuestModeActive(true)
                                }
                                currentRoute = TasheelRoutes.GUEST_WORKSPACE
                            },
                            onBack = {
                                if (!localState.onboardingCompleted) {
                                    currentRoute = TasheelRoutes.WELCOME
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

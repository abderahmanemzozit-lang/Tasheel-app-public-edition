package com.example

import com.example.data.model.AppLanguage
import com.example.data.model.DiscoverySource
import com.example.data.model.PrivacyRequestType
import com.example.data.model.TasheelGoal
import com.example.data.model.TasheelInterest
import com.example.data.model.TasheelNote
import com.example.data.model.TasheelTask
import com.example.data.model.TaskPriority
import com.example.data.model.UserProfile
import com.example.ui.state.StartupInputs
import com.example.ui.state.StartupRouter
import com.example.ui.state.TasheelRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupRouterTest {

    @Test
    fun firstLaunchRoutesToWelcome() {
        val route = StartupRouter.resolveInitialRoute(
            StartupInputs(
                onboardingCompleted = false,
                isAuthenticated = false,
                profileInitialized = false,
                welcomeShown = false,
            )
        )
        assertEquals(TasheelRoutes.WELCOME, route)
    }

    @Test
    fun returningUnauthenticatedUserWithCompletedOnboardingRoutesToAuth() {
        val route = StartupRouter.resolveInitialRoute(
            StartupInputs(
                onboardingCompleted = true,
                isAuthenticated = false,
                profileInitialized = false,
                welcomeShown = false,
            )
        )
        assertEquals(TasheelRoutes.AUTH, route)
    }

    @Test
    fun returningAuthenticatedUserRoutesDirectlyToWorkspace() {
        val route = StartupRouter.resolveInitialRoute(
            StartupInputs(
                onboardingCompleted = true,
                isAuthenticated = true,
                profileInitialized = true,
                welcomeShown = true,
            )
        )
        assertEquals(TasheelRoutes.WORKSPACE, route)
    }

    @Test
    fun newlyAuthenticatedUserBeforeWelcomeShownRoutesToReady() {
        val route = StartupRouter.resolveInitialRoute(
            StartupInputs(
                onboardingCompleted = true,
                isAuthenticated = true,
                profileInitialized = true,
                welcomeShown = false,
            )
        )
        assertEquals(TasheelRoutes.READY, route)
    }

    @Test
    fun authenticatedUserWithoutInitializedProfileRoutesToReadyForInit() {
        val route = StartupRouter.resolveInitialRoute(
            StartupInputs(
                onboardingCompleted = false,
                isAuthenticated = true,
                profileInitialized = false,
                welcomeShown = false,
            )
        )
        assertEquals(TasheelRoutes.READY, route)
    }

    @Test
    fun enumSafeParsingHandlesUnknownAndValidValues() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromCode("ar"))
        assertNull(DiscoverySource.fromKey("invalid_source"))
        assertEquals(DiscoverySource.YOUTUBE, DiscoverySource.fromKey("youtube"))
        assertEquals(TasheelInterest.GOALS, TasheelInterest.fromKey("goals"))
        assertEquals(TaskPriority.MEDIUM, TaskPriority.fromKey("bogus"))
        assertEquals(PrivacyRequestType.DELETION, PrivacyRequestType.fromKey("deletion"))
    }

    @Test
    fun returningGuestUserRoutesToGuestWorkspace() {
        val route = StartupRouter.resolveInitialRoute(
            StartupInputs(
                onboardingCompleted = true,
                isAuthenticated = false,
                profileInitialized = false,
                welcomeShown = false,
                guestModeActive = true,
            )
        )
        assertEquals(TasheelRoutes.GUEST_WORKSPACE, route)
    }

    @Test
    fun firestoreModelsProvideSafeDefaultNoArgConstructors() {
        val profile = UserProfile()
        assertEquals("google.com", profile.authProvider)
        assertEquals("en", profile.preferredLanguage)
        assertTrue(profile.selectedInterests.isEmpty())

        assertEquals("", TasheelTask().id)
        assertEquals(0L, TasheelGoal().progressPercent)
        assertEquals("", TasheelNote().body)
    }
}

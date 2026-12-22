package com.example.ui.state

object TasheelRoutes {
    const val STARTUP = "startup"
    const val WELCOME = "welcome"
    const val ONBOARDING_DISCOVERY = "onboarding_discovery"
    const val ONBOARDING_INTERESTS = "onboarding_interests"
    const val ONBOARDING_PERSONALIZE = "onboarding_personalize"
    const val AUTH = "auth"
    const val PRIVACY = "privacy"
    const val READY = "ready"
    const val WORKSPACE = "workspace"
    const val GUEST_WORKSPACE = "guest_workspace"
}

data class StartupInputs(
    val onboardingCompleted: Boolean,
    val isAuthenticated: Boolean,
    val profileInitialized: Boolean,
    val welcomeShown: Boolean,
    val guestModeActive: Boolean = false,
)

/**
 * Deterministic startup destination resolver:
 * - Returning authenticated user with initialized profile & welcome shown -> WORKSPACE
 * - Authenticated user whose profile is initialized but hasn't seen post-auth welcome -> READY
 * - Returning local guest user -> GUEST_WORKSPACE
 * - Unauthenticated user who already completed onboarding -> AUTH
 * - First-time install or incomplete onboarding -> WELCOME
 */
object StartupRouter {
    fun resolveInitialRoute(inputs: StartupInputs): String = when {
        inputs.isAuthenticated && inputs.profileInitialized && inputs.welcomeShown -> TasheelRoutes.WORKSPACE
        inputs.isAuthenticated && inputs.profileInitialized -> TasheelRoutes.READY
        inputs.isAuthenticated -> TasheelRoutes.READY
        inputs.guestModeActive -> TasheelRoutes.GUEST_WORKSPACE
        inputs.onboardingCompleted -> TasheelRoutes.AUTH
        else -> TasheelRoutes.WELCOME
    }

    fun resolveAuthenticatedRoute(welcomeShown: Boolean): String =
        if (welcomeShown) TasheelRoutes.WORKSPACE else TasheelRoutes.READY
}

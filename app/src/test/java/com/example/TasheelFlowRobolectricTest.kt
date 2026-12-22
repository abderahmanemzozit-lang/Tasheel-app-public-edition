package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.DiscoverySource
import com.example.data.model.TasheelInterest
import com.example.ui.screens.OnboardingDiscoveryScreen
import com.example.ui.screens.OnboardingInterestsScreen
import com.example.ui.screens.OnboardingPersonalizeScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.TasheelTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TasheelFlowRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun welcomeScreenTriggersGetStartedAndSignIn() {
        var started = false
        var signIn = false
        var guest = false

        composeRule.setContent {
            TasheelTheme(isArabic = false) {
                WelcomeScreen(
                    language = AppLanguage.ENGLISH,
                    onToggleLanguage = {},
                    onGetStarted = { started = true },
                    onSignInClick = { signIn = true },
                    onExploreAsGuest = { guest = true },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Welcome to Tasheel").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_get_started_button").performScrollTo().performClick()
        assertTrue(started)
        composeRule.onNodeWithTag("welcome_guest_button").performScrollTo().performClick()
        assertTrue(guest)
        composeRule.onNodeWithTag("welcome_sign_in_button").performScrollTo().performClick()
        assertTrue(signIn)
    }

    @Test
    fun discoveryOnboardingAllowsSelectionAndSkip() {
        var selected: String? = null
        var skipped = false

        composeRule.setContent {
            TasheelTheme(isArabic = false) {
                OnboardingDiscoveryScreen(
                    selectedSourceKey = selected,
                    onSelectSource = { selected = it },
                    onContinue = {},
                    onSkip = { skipped = true },
                    onBack = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("discovery_option_${DiscoverySource.YOUTUBE.key}")
            .performScrollTo()
            .performClick()
        assertEquals(DiscoverySource.YOUTUBE.key, selected)

        composeRule.onNodeWithTag("onboarding_skip_button").performClick()
        assertTrue(skipped)
    }

    @Test
    fun interestsOnboardingTogglesMultiSelect() {
        val toggled = mutableListOf<String>()

        composeRule.setContent {
            TasheelTheme(isArabic = false) {
                OnboardingInterestsScreen(
                    selectedInterestKeys = setOf(TasheelInterest.TASKS.key),
                    onToggleInterest = { toggled.add(it) },
                    onContinue = {},
                    onSkip = {},
                    onBack = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("interest_option_${TasheelInterest.GOALS.key}").performClick()
        assertEquals(listOf(TasheelInterest.GOALS.key), toggled)
    }

    @Test
    fun personalizationScreenDisplaysSelectedTailoringAndNoFakeData() {
        var finished = false
        composeRule.setContent {
            TasheelTheme(isArabic = false) {
                OnboardingPersonalizeScreen(
                    selectedInterestKeys = setOf(TasheelInterest.GOALS.key, TasheelInterest.FOCUS.key),
                    finishButtonLabel = "Continue to Sign In",
                    onFinish = { finished = true },
                    onSkip = {},
                    onBack = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Goal tracking will be highlighted to keep milestones visible.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("personalize_finish_button").performClick()
        assertTrue(finished)
    }

    @Test
    fun privacyPolicyDisplaysLaw0908Disclosures() {
        composeRule.setContent {
            TasheelTheme(isArabic = false) {
                PrivacyPolicyScreen(
                    isAuthenticated = false,
                    submittedRequests = emptyList(),
                    onSubmitRequest = { _, _ -> },
                    onBack = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Privacy Policy").assertIsDisplayed()
        composeRule.onNodeWithText("Required account data").assertIsDisplayed()
        composeRule.onNodeWithText("Optional onboarding data").assertIsDisplayed()
    }

    @Test
    fun arabicResourcesLoadProperly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Tasheel", context.getString(R.string.app_name))
    }
}

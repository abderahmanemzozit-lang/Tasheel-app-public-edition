package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DiscoverySource
import com.example.data.model.TasheelInterest
import com.example.ui.components.OnboardingProgressHeader
import com.example.ui.components.SelectionOptionTile
import com.example.ui.components.VioletAccentBadge
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelThemeTokens

@Composable
fun OnboardingDiscoveryScreen(
    selectedSourceKey: String?,
    onSelectSource: (String?) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val options = listOf(
        DiscoverySource.GOOGLE_SEARCH to R.string.source_google_search,
        DiscoverySource.SOCIAL_MEDIA to R.string.source_social_media,
        DiscoverySource.YOUTUBE to R.string.source_youtube,
        DiscoverySource.FRIENDS_FAMILY to R.string.source_friends_family,
        DiscoverySource.APP_STORE to R.string.source_app_store,
        DiscoverySource.OTHER to R.string.source_other,
        DiscoverySource.PREFER_NOT_TO_SAY to R.string.source_prefer_not_to_say,
    )

    val palette = TasheelThemeTokens.palette
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
        ) {
            OnboardingProgressHeader(
                step = 1,
                totalSteps = 3,
                onBack = onBack,
                onSkip = onSkip,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(modifier = Modifier.height(22.dp))
                OptionalBadge()
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.discovery_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.discovery_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
                Spacer(modifier = Modifier.height(20.dp))

                options.forEach { (source, labelRes) ->
                    val isSelected = selectedSourceKey == source.key
                    SelectionOptionTile(
                        label = stringResource(labelRes),
                        selected = isSelected,
                        onClick = { onSelectSource(if (isSelected) null else source.key) },
                        modifier = Modifier.testTag("discovery_option_${source.key}"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("discovery_continue_button"),
                shape = RoundedCornerShape(TasheelRadius.button),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_continue),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun OnboardingInterestsScreen(
    selectedInterestKeys: Set<String>,
    onToggleInterest: (String) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val options: List<Triple<TasheelInterest, Int, ImageVector>> = listOf(
        Triple(TasheelInterest.TASKS, R.string.interest_tasks, Icons.Outlined.CheckCircle),
        Triple(TasheelInterest.GOALS, R.string.interest_goals, Icons.Outlined.Flag),
        Triple(TasheelInterest.NOTES, R.string.interest_notes, Icons.Outlined.EditNote),
        Triple(TasheelInterest.FOCUS, R.string.interest_focus, Icons.Outlined.Timer),
        Triple(TasheelInterest.AI, R.string.interest_ai, Icons.Outlined.AutoAwesome),
        Triple(TasheelInterest.STUDY, R.string.interest_study, Icons.Outlined.MenuBook),
        Triple(TasheelInterest.WORK, R.string.interest_work, Icons.Outlined.WorkOutline),
        Triple(TasheelInterest.PERSONAL, R.string.interest_personal, Icons.Outlined.PersonOutline),
        Triple(TasheelInterest.OTHER, R.string.interest_other, Icons.Outlined.MoreHoriz),
        Triple(TasheelInterest.PREFER_NOT_TO_SAY, R.string.interest_prefer_not_to_say, Icons.Outlined.VisibilityOff),
    )

    val palette = TasheelThemeTokens.palette
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
        ) {
            OnboardingProgressHeader(
                step = 2,
                totalSteps = 3,
                onBack = onBack,
                onSkip = onSkip,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(modifier = Modifier.height(22.dp))
                OptionalBadge()
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.interests_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.interests_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
                Spacer(modifier = Modifier.height(20.dp))

                options.forEach { (interest, labelRes, icon) ->
                    SelectionOptionTile(
                        label = stringResource(labelRes),
                        selected = interest.key in selectedInterestKeys,
                        leadingIcon = icon,
                        multiSelect = true,
                        onClick = { onToggleInterest(interest.key) },
                        modifier = Modifier.testTag("interest_option_${interest.key}"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("interests_continue_button"),
                shape = RoundedCornerShape(TasheelRadius.button),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_continue),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun OnboardingPersonalizeScreen(
    selectedInterestKeys: Set<String>,
    finishButtonLabel: String,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val highlights = buildList {
        if (TasheelInterest.TASKS.key in selectedInterestKeys || TasheelInterest.WORK.key in selectedInterestKeys || TasheelInterest.STUDY.key in selectedInterestKeys) {
            add(Icons.Outlined.CheckCircle to R.string.personalize_preview_tasks)
        }
        if (TasheelInterest.GOALS.key in selectedInterestKeys || TasheelInterest.PERSONAL.key in selectedInterestKeys) {
            add(Icons.Outlined.Flag to R.string.personalize_preview_goals)
        }
        if (TasheelInterest.NOTES.key in selectedInterestKeys) {
            add(Icons.Outlined.EditNote to R.string.personalize_preview_notes)
        }
        if (TasheelInterest.FOCUS.key in selectedInterestKeys) {
            add(Icons.Outlined.Timer to R.string.personalize_preview_focus)
        }
        if (isEmpty()) {
            add(Icons.Outlined.CheckCircle to R.string.personalize_preview_default)
        }
    }

    val palette = TasheelThemeTokens.palette
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
        ) {
            OnboardingProgressHeader(
                step = 3,
                totalSteps = 3,
                onBack = onBack,
                onSkip = onSkip,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(modifier = Modifier.height(26.dp))
                Text(
                    text = stringResource(R.string.personalize_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.personalize_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
                Spacer(modifier = Modifier.height(24.dp))

                highlights.forEach { (icon, textRes) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(TasheelRadius.card),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(TasheelRadius.control),
                                color = palette.violetSoft,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = palette.violetStrong,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(22.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = stringResource(textRes),
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textPrimary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.personalize_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onFinish,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("personalize_finish_button"),
                shape = RoundedCornerShape(TasheelRadius.button),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) {
                Text(
                    text = finishButtonLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun OptionalBadge() {
    VioletAccentBadge(text = stringResource(R.string.onboarding_optional_badge))
}

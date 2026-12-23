package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.db.ChartDataPoint
import com.example.data.local.db.ChartKind
import com.example.data.repository.DailyPlanSuggestion
import com.example.data.repository.ProgressAnalytics
import com.example.ui.components.MonochromaticActivityGrid
import com.example.ui.components.QuietPrimaryButton
import com.example.ui.components.QuietSecondaryButton
import com.example.ui.components.QuietSectionHeader
import com.example.ui.components.QuietSurfaceBlock
import com.example.ui.components.TasheelChartCanvas
import com.example.ui.components.VioletAccentBadge
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens

@Composable
fun ProgressAndReviewScreen(
    analytics: ProgressAnalytics,
    dailyPlan: List<DailyPlanSuggestion>,
    onGeneratePlan: (availableMinutes: Int) -> Unit,
    onApplyPlan: (List<DailyPlanSuggestion>) -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    var availableMinutesInput by remember { mutableStateOf("120") }
    val weeklyDelta = analytics.completedTasksThisWeek - analytics.completedTasksLastWeek
    val currentStreakDays = remember(analytics.activityGridScores) {
        computeActiveStreak(analytics.activityGridScores)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .testTag("progress_screen"),
        contentPadding = PaddingValues(
            start = TasheelSpacing.screenPadding,
            end = TasheelSpacing.screenPadding,
            top = 12.dp,
            bottom = TasheelSpacing.floatingPillContentClearance + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(TasheelSpacing.sectionGap),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenMenu != null) {
                        IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("progress_menu_button")) {
                            Icon(
                                Icons.Rounded.Menu,
                                contentDescription = stringResource(R.string.cd_open_menu),
                                tint = palette.textPrimary,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.nav_progress),
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.textPrimary,
                    )
                }
                if (currentStreakDays > 0) {
                    VioletAccentBadge(
                        text = "${stringResource(R.string.streak_days_short, currentStreakDays)} ${stringResource(R.string.stat_streak)}",
                    )
                }
            }
        }

        // 2x2 Bento KPI Grid
        item {
            val formattedFocusWeek = if (analytics.focusMinutesThisWeek >= 60) {
                stringResource(
                    R.string.hours_minutes_fmt,
                    analytics.focusMinutesThisWeek / 60,
                    analytics.focusMinutesThisWeek % 60,
                )
            } else {
                stringResource(R.string.minutes_short_fmt, analytics.focusMinutesThisWeek)
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProgressBentoCard(
                        value = analytics.completedTasksThisWeek.toString(),
                        label = stringResource(R.string.stat_completed_week),
                        badge = if (weeklyDelta > 0) "+$weeklyDelta" else null,
                        modifier = Modifier.weight(1f),
                    )
                    ProgressBentoCard(
                        value = formattedFocusWeek,
                        label = stringResource(R.string.stat_focus_week),
                        highlightViolet = analytics.focusMinutesThisWeek > 0,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProgressBentoCard(
                        value = stringResource(R.string.streak_days_short, currentStreakDays),
                        label = stringResource(R.string.stat_streak),
                        highlightViolet = currentStreakDays > 0,
                        modifier = Modifier.weight(1f),
                    )
                    ProgressBentoCard(
                        value = "${analytics.averageGoalProgress}%",
                        label = stringResource(R.string.stat_goals_completion),
                        highlightViolet = analytics.averageGoalProgress > 0,
                        badge = if (analytics.overdueCount > 0) "${analytics.overdueCount}" else null,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 12-week Violet-Scaled Activity Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.activity_grid_title))
                QuietSurfaceBlock(padding = PaddingValues(16.dp)) {
                    MonochromaticActivityGrid(
                        dailyScores = analytics.activityGridScores,
                        lessLabel = stringResource(R.string.activity_less),
                        moreLabel = stringResource(R.string.activity_more),
                    )
                }
            }
        }

        // Weekly Review Comparison
        item {
            QuietSurfaceBlock(padding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.weekly_review_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                        )
                        VioletAccentBadge(
                            text = if (weeklyDelta >= 0) "+$weeklyDelta" else "$weeklyDelta",
                        )
                    }
                    val formattedFocusWeek = if (analytics.focusMinutesThisWeek >= 60) {
                        stringResource(
                            R.string.hours_minutes_fmt,
                            analytics.focusMinutesThisWeek / 60,
                            analytics.focusMinutesThisWeek % 60,
                        )
                    } else {
                        stringResource(R.string.minutes_short_fmt, analytics.focusMinutesThisWeek)
                    }
                    Text(
                        text = if (weeklyDelta >= 0) {
                            stringResource(
                                R.string.progress_weekly_summary_pos,
                                analytics.completedTasksThisWeek,
                                weeklyDelta,
                                formattedFocusWeek,
                                analytics.averageGoalProgress,
                            )
                        } else {
                            stringResource(
                                R.string.progress_weekly_summary_neg,
                                analytics.completedTasksThisWeek,
                                weeklyDelta,
                                formattedFocusWeek,
                                analytics.averageGoalProgress,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
        }

        // Weekly Tasks Bar Chart
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.chart_weekly_tasks))
                QuietSurfaceBlock(padding = PaddingValues(16.dp)) {
                    TasheelChartCanvas(
                        kind = ChartKind.BAR,
                        points = analytics.weeklyTasksSeries.map { ChartDataPoint(it.dayLabel, it.value.toFloat()) },
                    )
                }
            }
        }

        // Weekly Focus Spline Line Chart
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.chart_weekly_focus))
                QuietSurfaceBlock(padding = PaddingValues(16.dp)) {
                    TasheelChartCanvas(
                        kind = ChartKind.LINE,
                        points = analytics.weeklyFocusSeries.map { ChartDataPoint(it.dayLabel, it.value.toFloat()) },
                    )
                }
            }
        }

        // Category Distribution Donut Chart
        if (analytics.categoryDistribution.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuietSectionHeader(title = stringResource(R.string.chart_category_dist))
                    QuietSurfaceBlock(padding = PaddingValues(16.dp)) {
                        TasheelChartCanvas(
                            kind = ChartKind.DONUT,
                            points = analytics.categoryDistribution.map { ChartDataPoint(it.dayLabel, it.value.toFloat()) },
                        )
                    }
                }
            }
        }

        // Smart Daily Plan Calculator
        item {
            QuietSurfaceBlock(padding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.smart_plan_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.smart_plan_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = availableMinutesInput,
                            onValueChange = { availableMinutesInput = it.filter(Char::isDigit).take(3) },
                            label = { Text(stringResource(R.string.available_minutes_label)) },
                            singleLine = true,
                            shape = RoundedCornerShape(TasheelRadius.control),
                            modifier = Modifier.width(148.dp),
                        )
                        QuietPrimaryButton(
                            text = stringResource(R.string.action_build_plan),
                            leadingIcon = Icons.Rounded.AutoAwesome,
                            useViolet = true,
                            onClick = { onGeneratePlan(availableMinutesInput.toIntOrNull() ?: 120) },
                        )
                    }
                    if (dailyPlan.isNotEmpty()) {
                        HorizontalDivider(color = palette.border, thickness = 1.dp)
                        dailyPlan.forEachIndexed { idx, s ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                                    Text(s.reason, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                }
                                VioletAccentBadge(text = stringResource(R.string.minutes_short_fmt, s.estimatedMinutes))
                            }
                            if (idx < dailyPlan.lastIndex) {
                                HorizontalDivider(color = palette.border, thickness = 1.dp)
                            }
                        }
                        QuietSecondaryButton(
                            text = stringResource(R.string.action_apply_priorities),
                            onClick = { onApplyPlan(dailyPlan) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressBentoCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    highlightViolet: Boolean = false,
    badge: String? = null,
) {
    val palette = TasheelThemeTokens.palette
    QuietSurfaceBlock(
        secondary = true,
        padding = PaddingValues(16.dp),
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = if (highlightViolet) palette.violetStrong else palette.textPrimary,
                )
                if (badge != null) {
                    VioletAccentBadge(text = badge)
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
            )
        }
    }
}

private fun computeActiveStreak(scores: List<Int>): Int {
    if (scores.isEmpty()) return 0
    var idx = scores.lastIndex
    // Allow today to be 0 without immediately breaking an active streak ending yesterday
    if (scores[idx] <= 0 && idx > 0) idx--
    var streak = 0
    while (idx >= 0 && scores[idx] > 0) {
        streak++
        idx--
    }
    return streak
}

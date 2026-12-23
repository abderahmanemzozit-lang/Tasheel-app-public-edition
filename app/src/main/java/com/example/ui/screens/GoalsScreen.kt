package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.db.GoalEntity
import com.example.data.local.db.GoalMilestoneEntity
import com.example.data.local.db.TaskEntity
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.QuietEmptyState
import com.example.ui.components.QuietPrimaryButton
import com.example.ui.components.QuietSurfaceBlock
import com.example.ui.components.QuietTaskRow
import com.example.ui.components.SegmentedPillControl
import com.example.ui.components.VioletAccentBadge
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens

@Composable
fun GoalsScreen(
    goals: List<GoalEntity>,
    milestones: List<GoalMilestoneEntity>,
    tasks: List<TaskEntity>,
    onCreateGoal: (title: String, description: String, termType: String, category: String, targetDateMs: Long?, milestones: List<String>) -> Unit,
    onUpdateGoalProgress: (String, Int) -> Unit,
    onAddMilestone: (String, String) -> Unit,
    onToggleMilestone: (GoalMilestoneEntity, Boolean) -> Unit,
    onDeleteMilestone: (GoalMilestoneEntity) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    var showCreate by remember { mutableStateOf(false) }
    var termFilter by remember { mutableStateOf("all") }
    val milestonesByGoal = remember(milestones) { milestones.groupBy { it.goalId } }
    val tasksByGoal = remember(tasks) { tasks.filter { !it.archived && it.goalId != null }.groupBy { it.goalId!! } }

    val filtered = remember(goals, termFilter) {
        goals.filter { !it.archived && (termFilter == "all" || it.termType == termFilter) }
    }

    Scaffold(
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = palette.violet,
                contentColor = palette.onViolet,
                elevation = FloatingActionButtonDefaults.elevation(6.dp, 8.dp),
                shape = CircleShape,
                modifier = Modifier
                    .padding(bottom = 88.dp)
                    .testTag("add_goal_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_goal))
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(innerPadding)
                .padding(horizontal = TasheelSpacing.screenPadding),
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenMenu != null) {
                        IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("goals_menu_button")) {
                            Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.cd_open_menu), tint = palette.textPrimary)
                        }
                    }
                    Text(
                        text = stringResource(R.string.nav_goals),
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.textPrimary,
                    )
                }
                if (filtered.isNotEmpty()) {
                    VioletAccentBadge(text = "${filtered.size}")
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            SegmentedPillControl(
                options = listOf(
                    "all" to stringResource(R.string.filter_all),
                    "short" to stringResource(R.string.goal_short_term),
                    "long" to stringResource(R.string.goal_long_term),
                ),
                selected = termFilter,
                onSelect = { termFilter = it },
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (filtered.isEmpty()) {
                QuietEmptyState(
                    icon = Icons.Rounded.Flag,
                    title = stringResource(R.string.empty_goals_title),
                    subtitle = stringResource(R.string.home_subtitle),
                    ctaLabel = stringResource(R.string.action_add_goal),
                    onAction = { showCreate = true },
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 160.dp),
                ) {
                    items(filtered, key = { it.id }) { goal ->
                        GoalBlock(
                            goal = goal,
                            milestones = milestonesByGoal[goal.id].orEmpty(),
                            linkedTasks = tasksByGoal[goal.id].orEmpty(),
                            onManualProgressChange = { pct -> onUpdateGoalProgress(goal.id, pct) },
                            onAddMilestone = { title -> onAddMilestone(goal.id, title) },
                            onToggleMilestone = onToggleMilestone,
                            onDeleteMilestone = onDeleteMilestone,
                            onDeleteGoal = { onDeleteGoal(goal.id) },
                        )
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var term by remember { mutableStateOf("short") }
        var msRaw by remember { mutableStateOf("") }
        AlertDialog(
            containerColor = palette.surfaceElevated,
            shape = RoundedCornerShape(TasheelRadius.panel),
            onDismissRequest = { showCreate = false },
            title = { Text(stringResource(R.string.action_add_goal), color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.goal_title_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(TasheelRadius.control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(stringResource(R.string.task_desc_label)) },
                        maxLines = 2,
                        shape = RoundedCornerShape(TasheelRadius.control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SegmentedPillControl(
                        options = listOf(
                            "short" to stringResource(R.string.goal_short_term),
                            "long" to stringResource(R.string.goal_long_term),
                        ),
                        selected = term,
                        onSelect = { term = it },
                    )
                    OutlinedTextField(
                        value = msRaw,
                        onValueChange = { msRaw = it },
                        label = { Text(stringResource(R.string.milestones_multiline_hint)) },
                        maxLines = 3,
                        shape = RoundedCornerShape(TasheelRadius.control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateGoal(
                            title,
                            desc,
                            term,
                            "personal",
                            null,
                            msRaw.lines().map { it.trim() }.filter { it.isNotEmpty() },
                        )
                        showCreate = false
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.violet, contentColor = palette.onViolet),
                    shape = RoundedCornerShape(TasheelRadius.button),
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) {
                    Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun GoalBlock(
    goal: GoalEntity,
    milestones: List<GoalMilestoneEntity>,
    linkedTasks: List<TaskEntity>,
    onManualProgressChange: (Int) -> Unit,
    onAddMilestone: (String) -> Unit,
    onToggleMilestone: (GoalMilestoneEntity, Boolean) -> Unit,
    onDeleteMilestone: (GoalMilestoneEntity) -> Unit,
    onDeleteGoal: () -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    var expanded by remember { mutableStateOf(false) }
    var newMilestone by remember { mutableStateOf("") }
    var sliderVal by remember(goal.progressPercent) { mutableFloatStateOf(goal.progressPercent.toFloat()) }
    val autoCalculated = milestones.isNotEmpty() || linkedTasks.isNotEmpty()

    QuietSurfaceBlock(
        onClick = { expanded = !expanded },
        padding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AnimatedCircularProgressRing(
                    progress = (goal.progressPercent / 100f).coerceIn(0f, 1f),
                    size = 58.dp,
                    strokeWidth = 6.dp,
                ) {
                    Text(
                        text = "${goal.progressPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VioletAccentBadge(
                            text = if (goal.termType == "long") {
                                stringResource(R.string.goal_long_term)
                            } else {
                                stringResource(R.string.goal_short_term)
                            },
                        )
                        Text(
                            text = stringResource(
                                R.string.goals_progress_meta_fmt,
                                milestones.count { it.completed },
                                milestones.size,
                                linkedTasks.size,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(22.dp),
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = palette.border, thickness = 1.dp)
                    if (goal.description.isNotBlank()) {
                        Text(goal.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    if (!autoCalculated) {
                        Text(
                            stringResource(R.string.goal_manual_progress_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                        Slider(
                            value = sliderVal,
                            onValueChange = { sliderVal = it },
                            valueRange = 0f..100f,
                            onValueChangeFinished = { onManualProgressChange(sliderVal.toInt()) },
                            colors = SliderDefaults.colors(
                                thumbColor = palette.violet,
                                activeTrackColor = palette.violet,
                                inactiveTrackColor = palette.surfaceTertiary,
                            ),
                        )
                    } else {
                        Text(
                            stringResource(R.string.goal_auto_progress_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                    }

                    milestones.forEach { m ->
                        QuietTaskRow(
                            title = m.title,
                            completed = m.completed,
                            metaText = "",
                            onToggle = { onToggleMilestone(m, !m.completed) },
                            showDivider = false,
                            trailing = {
                                IconButton(onClick = { onDeleteMilestone(m) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete),
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newMilestone,
                            onValueChange = { newMilestone = it },
                            placeholder = { Text(stringResource(R.string.milestone_hint), color = palette.textSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(TasheelRadius.control),
                            modifier = Modifier.weight(1f),
                        )
                        QuietPrimaryButton(
                            text = stringResource(R.string.action_add),
                            onClick = {
                                if (newMilestone.isNotBlank()) {
                                    onAddMilestone(newMilestone)
                                    newMilestone = ""
                                }
                            },
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDeleteGoal) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.error, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.action_delete), color = palette.error)
                        }
                    }
                }
            }
        }
    }
}

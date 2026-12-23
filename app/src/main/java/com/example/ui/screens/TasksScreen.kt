package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.db.GoalEntity
import com.example.data.local.db.SubtaskEntity
import com.example.data.local.db.TaskEntity
import com.example.data.notifications.ReminderChannels
import com.example.data.repository.OfflineFirstTasheelRepository
import com.example.ui.components.QuietEmptyState
import com.example.ui.components.QuietPrimaryButton
import com.example.ui.components.QuietSearchField
import com.example.ui.components.QuietTaskRow
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    subtasks: List<SubtaskEntity>,
    goals: List<GoalEntity>,
    onCreateTask: (
        title: String,
        description: String,
        priority: String,
        category: String,
        dueDateMs: Long?,
        estimatedMinutes: Int,
        isDailyPriority: Boolean,
        reminderAtMs: Long?,
        recurrenceRule: String,
        goalId: String?,
        subtasks: List<String>,
    ) -> Unit,
    onUpdateTask: (TaskEntity) -> Unit,
    onToggleTask: (String, Boolean) -> Unit,
    onArchiveTask: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddSubtask: (String, String) -> Unit,
    onToggleSubtask: (SubtaskEntity, Boolean) -> Unit,
    onDeleteSubtask: (SubtaskEntity) -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var sortBy by remember { mutableStateOf("due") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var expandedTaskId by remember { mutableStateOf<String?>(null) }

    val startOfToday = remember { OfflineFirstTasheelRepository.startOfDay(System.currentTimeMillis()) }
    val endOfToday = remember { OfflineFirstTasheelRepository.endOfDay(System.currentTimeMillis()) }
    val subtasksByTask = remember(subtasks) { subtasks.groupBy { it.taskId } }
    val goalTitles = remember(goals) { goals.associate { it.id to it.title } }
    val dateFmt = remember { SimpleDateFormat("d MMM", Locale.getDefault()) }

    val filteredTasks = remember(tasks, searchQuery, filter, sortBy) {
        val base = tasks.filter { t ->
            val matchQuery = searchQuery.isBlank() ||
                t.title.contains(searchQuery, ignoreCase = true) ||
                t.description.contains(searchQuery, ignoreCase = true) ||
                t.category.contains(searchQuery, ignoreCase = true)
            val matchFilter = when (filter) {
                "today" -> !t.archived && !t.completed && t.dueDateMs != null && t.dueDateMs in startOfToday..endOfToday
                "upcoming" -> !t.archived && !t.completed && t.dueDateMs != null && t.dueDateMs > endOfToday
                "overdue" -> !t.archived && !t.completed && t.dueDateMs != null && t.dueDateMs < startOfToday
                "completed" -> !t.archived && t.completed
                "archived" -> t.archived
                else -> !t.archived
            }
            matchQuery && matchFilter
        }
        when (sortBy) {
            "priority" -> base.sortedBy {
                when (it.priority) {
                    "high" -> 0
                    "medium" -> 1
                    else -> 2
                }
            }
            "recent" -> base.sortedByDescending { it.updatedAtMs }
            else -> base.sortedWith(compareBy<TaskEntity> { it.completed }.thenBy { it.dueDateMs ?: Long.MAX_VALUE })
        }
    }

    Scaffold(
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = palette.violet,
                contentColor = palette.onViolet,
                elevation = FloatingActionButtonDefaults.elevation(6.dp, 8.dp),
                shape = CircleShape,
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .testTag("add_task_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_task))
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onOpenMenu != null) {
                    IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("tasks_menu_button")) {
                        Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.cd_open_menu), tint = palette.textPrimary)
                    }
                }
                Text(
                    text = stringResource(R.string.nav_tasks),
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.textPrimary,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            QuietSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = stringResource(R.string.search_tasks_hint),
                modifier = Modifier.testTag("tasks_search_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "all" to R.string.filter_all,
                    "today" to R.string.nav_today,
                    "upcoming" to R.string.filter_upcoming,
                    "overdue" to R.string.filter_overdue,
                    "completed" to R.string.filter_completed,
                    "archived" to R.string.filter_archived,
                ).forEach { (key, labelRes) ->
                    QuietFilterChip(
                        selected = filter == key,
                        label = stringResource(labelRes),
                        onClick = { filter = key },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.sort_label), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                listOf("due" to R.string.sort_due, "priority" to R.string.sort_priority, "recent" to R.string.sort_recent).forEach { (k, res) ->
                    QuietFilterChip(
                        selected = sortBy == k,
                        label = stringResource(res),
                        onClick = { sortBy = k },
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = palette.border, thickness = 1.dp)

            if (filteredTasks.isEmpty()) {
                QuietEmptyState(
                    icon = Icons.Rounded.CheckCircleOutline,
                    title = stringResource(R.string.empty_tasks_title),
                    subtitle = stringResource(R.string.home_subtitle),
                    ctaLabel = stringResource(R.string.action_add_task),
                    onAction = { showCreateDialog = true },
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 148.dp),
                ) {
                    items(filteredTasks, key = { it.id }) { task ->
                        val subs = subtasksByTask[task.id].orEmpty()
                        val expanded = expandedTaskId == task.id
                        val isOverdue = !task.completed && task.dueDateMs != null && task.dueDateMs < startOfToday
                        val goalName = task.goalId?.let { goalTitles[it] }
                        val recurrenceLabel = when (task.recurrenceRule) {
                            "daily" -> stringResource(R.string.recurrence_daily)
                            "weekdays" -> stringResource(R.string.recurrence_weekdays)
                            "weekly" -> stringResource(R.string.recurrence_weekly)
                            "monthly" -> stringResource(R.string.recurrence_monthly)
                            else -> null
                        }
                        val meta = buildList {
                            add(task.category)
                            add(stringResource(R.string.minutes_short_fmt, task.estimatedMinutes))
                            task.dueDateMs?.let { add(dateFmt.format(Date(it))) }
                            if (subs.isNotEmpty()) add("${subs.count { it.completed }}/${subs.size}")
                            if (!goalName.isNullOrBlank()) add(goalName)
                            if (recurrenceLabel != null) add(recurrenceLabel)
                            if (task.reminderAtMs != null) add("•")
                        }.joinToString(" · ")

                        Column {
                            QuietTaskRow(
                                title = task.title,
                                completed = task.completed,
                                metaText = meta,
                                isOverdue = isOverdue,
                                priorityLevel = task.priority,
                                onToggle = { onToggleTask(task.id, !task.completed) },
                                onClick = { expandedTaskId = if (expanded) null else task.id },
                                showDivider = !expanded,
                                trailing = {
                                    IconButton(
                                        onClick = { onUpdateTask(task.copy(isDailyPriority = !task.isDailyPriority)) },
                                    ) {
                                        Icon(
                                            imageVector = if (task.isDailyPriority) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = stringResource(R.string.cd_daily_priority),
                                            tint = if (task.isDailyPriority) palette.textPrimary else palette.textMuted,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                },
                            )
                            if (expanded) {
                                ExpandedTaskPanel(
                                    task = task,
                                    subtasks = subs,
                                    onArchiveToggle = { onArchiveTask(task.id, !task.archived) },
                                    onDelete = { onDeleteTask(task.id) },
                                    onAddSubtask = { onAddSubtask(task.id, it) },
                                    onToggleSubtask = onToggleSubtask,
                                    onDeleteSubtask = onDeleteSubtask,
                                )
                                HorizontalDivider(color = palette.border, thickness = 1.dp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateTaskDialog(
            goals = goals.filter { !it.archived },
            onDismiss = { showCreateDialog = false },
            onCreate = { title, desc, priority, cat, due, est, daily, reminder, recur, goalId, subs ->
                onCreateTask(title, desc, priority, cat, due, est, daily, reminder, recur, goalId, subs)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun QuietFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        shape = RoundedCornerShape(TasheelRadius.compact),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = palette.surface,
            labelColor = palette.textSecondary,
            selectedContainerColor = palette.accent,
            selectedLabelColor = palette.onAccent,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = palette.border,
            selectedBorderColor = palette.accent,
        ),
    )
}

@Composable
private fun ExpandedTaskPanel(
    task: TaskEntity,
    subtasks: List<SubtaskEntity>,
    onArchiveToggle: () -> Unit,
    onDelete: () -> Unit,
    onAddSubtask: (String) -> Unit,
    onToggleSubtask: (SubtaskEntity, Boolean) -> Unit,
    onDeleteSubtask: (SubtaskEntity) -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    var newSubtask by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceSecondary)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (task.description.isNotBlank()) {
            Text(task.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        subtasks.forEach { sub ->
            QuietTaskRow(
                title = sub.title,
                completed = sub.completed,
                metaText = "",
                onToggle = { onToggleSubtask(sub, !sub.completed) },
                showDivider = false,
                trailing = {
                    IconButton(onClick = { onDeleteSubtask(sub) }) {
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = newSubtask,
                onValueChange = { newSubtask = it },
                placeholder = { Text(stringResource(R.string.subtask_hint), color = palette.textSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(TasheelRadius.compact),
                modifier = Modifier.weight(1f),
            )
            QuietPrimaryButton(
                text = stringResource(R.string.action_add),
                onClick = {
                    if (newSubtask.isNotBlank()) {
                        onAddSubtask(newSubtask)
                        newSubtask = ""
                    }
                },
            )
        }
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onArchiveToggle) {
                Icon(
                    if (task.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    contentDescription = null,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    if (task.archived) stringResource(R.string.action_unarchive) else stringResource(R.string.action_archive),
                    color = palette.textPrimary,
                )
            }
            TextButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = palette.error,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.action_delete), color = palette.error)
            }
        }
    }
}

@Composable
private fun CreateTaskDialog(
    goals: List<GoalEntity>,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, Long?, Int, Boolean, Long?, String, String?, List<String>) -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("medium") }
    var category by remember { mutableStateOf("general") }
    var estimatedMin by remember { mutableStateOf("30") }
    var dueOption by remember { mutableStateOf("today") }
    var recurrence by remember { mutableStateOf("none") }
    var dailyPriority by remember { mutableStateOf(false) }
    var reminderHoursAhead by remember { mutableStateOf(0) }
    var selectedGoalId by remember { mutableStateOf<String?>(null) }
    var subtasksRaw by remember { mutableStateOf("") }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) reminderHoursAhead = 1
    }

    AlertDialog(
        containerColor = palette.surface,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_add_task), color = palette.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.task_title_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(TasheelRadius.compact),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.task_desc_label)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(TasheelRadius.compact),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "low" to R.string.priority_low,
                        "medium" to R.string.priority_medium,
                        "high" to R.string.priority_high,
                    ).forEach { (p, labelRes) ->
                        QuietFilterChip(selected = priority == p, label = stringResource(labelRes), onClick = { priority = p })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text(stringResource(R.string.category_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(TasheelRadius.compact),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = estimatedMin,
                        onValueChange = { estimatedMin = it.filter(Char::isDigit).take(4) },
                        label = { Text(stringResource(R.string.minutes_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(TasheelRadius.compact),
                        modifier = Modifier.width(96.dp),
                    )
                }
                Text(stringResource(R.string.due_date_label), style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "none" to R.string.due_none,
                        "today" to R.string.due_today,
                        "tomorrow" to R.string.due_tomorrow,
                        "week" to R.string.due_week,
                    ).forEach { (opt, labelRes) ->
                        QuietFilterChip(selected = dueOption == opt, label = stringResource(labelRes), onClick = { dueOption = opt })
                    }
                }
                Text(stringResource(R.string.recurrence_label), style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "none" to R.string.recurrence_none,
                        "daily" to R.string.recurrence_daily,
                        "weekdays" to R.string.recurrence_weekdays,
                        "weekly" to R.string.recurrence_weekly,
                        "monthly" to R.string.recurrence_monthly,
                    ).forEach { (opt, labelRes) ->
                        QuietFilterChip(selected = recurrence == opt, label = stringResource(labelRes), onClick = { recurrence = opt })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuietFilterChip(
                        selected = dailyPriority,
                        label = stringResource(R.string.daily_priority_chip),
                        onClick = { dailyPriority = !dailyPriority },
                    )
                    QuietFilterChip(
                        selected = reminderHoursAhead > 0,
                        label = if (reminderHoursAhead > 0) stringResource(R.string.reminder_ahead_fmt, reminderHoursAhead) else stringResource(R.string.reminder_off),
                        onClick = {
                            if (reminderHoursAhead > 0) {
                                reminderHoursAhead = 0
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderChannels.hasNotificationPermission(context)) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                reminderHoursAhead = 1
                            }
                        },
                    )
                }
                if (goals.isNotEmpty()) {
                    Text(stringResource(R.string.link_goal_label), style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QuietFilterChip(selected = selectedGoalId == null, label = stringResource(R.string.none_label), onClick = { selectedGoalId = null })
                        goals.forEach { g ->
                            QuietFilterChip(selected = selectedGoalId == g.id, label = g.title.take(18), onClick = { selectedGoalId = g.id })
                        }
                    }
                }
                OutlinedTextField(
                    value = subtasksRaw,
                    onValueChange = { subtasksRaw = it },
                    label = { Text(stringResource(R.string.subtasks_multiline_hint)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(TasheelRadius.compact),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cal = Calendar.getInstance()
                    val dueMs = when (dueOption) {
                        "today" -> cal.timeInMillis
                        "tomorrow" -> cal.apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
                        "week" -> cal.apply { add(Calendar.DAY_OF_YEAR, 7) }.timeInMillis
                        else -> null
                    }
                    val remMs = if (reminderHoursAhead > 0) System.currentTimeMillis() + reminderHoursAhead * 3600_000L else null
                    val subs = subtasksRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    onCreate(
                        title,
                        description,
                        priority,
                        category,
                        dueMs,
                        estimatedMin.toIntOrNull()?.coerceIn(5, 480) ?: 30,
                        dailyPriority,
                        remMs,
                        recurrence,
                        selectedGoalId,
                        subs,
                    )
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                shape = RoundedCornerShape(TasheelRadius.compact),
                modifier = Modifier.testTag("confirm_create_task_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = palette.textSecondary) } },
    )
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.TasheelGoal
import com.example.data.model.TasheelInterest
import com.example.data.model.TasheelNote
import com.example.data.model.TasheelTask
import com.example.data.model.TaskPriority
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.isNetworkAvailable
import com.example.ui.components.EmptyWorkspaceCard
import com.example.ui.components.OfflineBanner
import com.example.ui.components.TasheelBrandHeader
import com.example.ui.state.AccountDeletionState

enum class WorkspaceTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    TASKS(R.string.nav_tasks, Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
    GOALS(R.string.nav_goals, Icons.Rounded.Flag, Icons.Outlined.Flag),
    NOTES(R.string.nav_notes, Icons.Rounded.EditNote, Icons.Outlined.EditNote),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings),
}

@Composable
fun WorkspaceScreen(
    language: AppLanguage,
    profileState: UiState<UserProfile?>,
    tasksState: UiState<List<TasheelTask>>,
    goalsState: UiState<List<TasheelGoal>>,
    notesState: UiState<List<TasheelNote>>,
    selectedInterests: Set<String>,
    deletionState: AccountDeletionState,
    actionError: String?,
    actionSuccess: String?,
    onClearMessages: () -> Unit,
    onToggleLanguage: () -> Unit,
    onAddTask: (String, TaskPriority) -> Unit,
    onToggleTask: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddGoal: (String) -> Unit,
    onUpdateGoalProgress: (String, Int) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onAddNote: (String, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onOpenPrivacy: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onResetDeletionState: () -> Unit,
    isGuestMode: Boolean = false,
    onClearGuestData: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var activeTab by rememberSaveable { mutableStateOf(WorkspaceTab.HOME) }
    var showAddTask by remember { mutableStateOf(false) }
    var showAddGoal by remember { mutableStateOf(false) }
    var showAddNote by remember { mutableStateOf(false) }
    var showEditName by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showClearGuestConfirm by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val isOnline = remember(context) { context.isNetworkAvailable() }
    val reauthMsg = stringResource(R.string.settings_delete_reauth_needed)

    val profile = (profileState as? UiState.Success)?.data
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val goals = (goalsState as? UiState.Success)?.data.orEmpty()
    val notes = (notesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(actionError, actionSuccess) {
        actionError?.let {
            snackbarHostState.showSnackbar(it)
            onClearMessages()
        }
        actionSuccess?.let {
            snackbarHostState.showSnackbar(it)
            onClearMessages()
        }
    }

    LaunchedEffect(deletionState) {
        when (deletionState) {
            AccountDeletionState.RequiresReauth -> {
                showDeleteConfirm = false
                snackbarHostState.showSnackbar(reauthMsg)
                onResetDeletionState()
            }
            is AccountDeletionState.Error -> {
                showDeleteConfirm = false
                snackbarHostState.showSnackbar(deletionState.message)
                onResetDeletionState()
            }
            else -> Unit
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                when (activeTab) {
                    WorkspaceTab.TASKS -> FloatingActionButton(
                        onClick = { showAddTask = true },
                        modifier = Modifier.testTag("fab_add_task"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.task_add_title))
                    }
                    WorkspaceTab.GOALS -> FloatingActionButton(
                        onClick = { showAddGoal = true },
                        modifier = Modifier.testTag("fab_add_goal"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.goal_add_title))
                    }
                    WorkspaceTab.NOTES -> FloatingActionButton(
                        onClick = { showAddNote = true },
                        modifier = Modifier.testTag("fab_add_note"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.note_add_title))
                    }
                    else -> Unit
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        WorkspaceTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        WorkspaceTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 20.dp),
                    ) {
                        if (!isOnline && !isGuestMode) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OfflineBanner(message = stringResource(R.string.home_offline_notice))
                        }
                        if (isGuestMode) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guest_mode_banner"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.guest_banner_message),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    androidx.compose.material3.TextButton(
                                        onClick = onSignOut,
                                        modifier = Modifier.testTag("guest_banner_sign_in_button"),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.guest_banner_sign_in),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }

                        when (activeTab) {
                            WorkspaceTab.HOME -> HomeTabContent(
                                language = language,
                                profile = profile,
                                tasks = tasks,
                                goals = goals,
                                notes = notes,
                                selectedInterests = profile?.selectedInterests?.toSet()?.ifEmpty { selectedInterests }
                                    ?: selectedInterests,
                                onToggleLanguage = onToggleLanguage,
                                onOpenAddTask = { showAddTask = true },
                                onOpenAddGoal = { showAddGoal = true },
                                onOpenAddNote = { showAddNote = true },
                                onNavigateTab = { activeTab = it },
                            )

                            WorkspaceTab.TASKS -> TasksTabContent(
                                tasks = tasks,
                                onAddTask = { showAddTask = true },
                                onToggleTask = onToggleTask,
                                onDeleteTask = onDeleteTask,
                            )

                            WorkspaceTab.GOALS -> GoalsTabContent(
                                goals = goals,
                                onAddGoal = { showAddGoal = true },
                                onUpdateProgress = onUpdateGoalProgress,
                                onDeleteGoal = onDeleteGoal,
                            )

                            WorkspaceTab.NOTES -> NotesTabContent(
                                notes = notes,
                                onAddNote = { showAddNote = true },
                                onDeleteNote = onDeleteNote,
                            )

                            WorkspaceTab.SETTINGS -> SettingsTabContent(
                                profile = profile,
                                language = language,
                                isGuestMode = isGuestMode,
                                onToggleLanguage = onToggleLanguage,
                                onEditName = { showEditName = true },
                                onReplayOnboarding = onReplayOnboarding,
                                onOpenPrivacy = onOpenPrivacy,
                                onSignOut = onSignOut,
                                onDeleteAccount = {
                                    if (isGuestMode) showClearGuestConfirm = true else showDeleteConfirm = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddTask) {
        AddTaskDialog(onDismiss = { showAddTask = false }, onConfirm = onAddTask)
    }
    if (showAddGoal) {
        AddGoalDialog(onDismiss = { showAddGoal = false }, onConfirm = onAddGoal)
    }
    if (showAddNote) {
        AddNoteDialog(onDismiss = { showAddNote = false }, onConfirm = onAddNote)
    }
    if (showEditName) {
        EditNameDialog(
            currentName = profile?.username.orEmpty(),
            onDismiss = { showEditName = false },
            onConfirm = onUpdateDisplayName,
        )
    }
    if (showDeleteConfirm) {
        DeleteAccountDialog(
            isDeleting = deletionState is AccountDeletionState.Deleting,
            onDismiss = { showDeleteConfirm = false },
            onConfirmDelete = onDeleteAccount,
        )
    }
    if (showClearGuestConfirm) {
        ClearGuestDataDialog(
            onDismiss = { showClearGuestConfirm = false },
            onConfirmClear = {
                showClearGuestConfirm = false
                onClearGuestData()
            },
        )
    }
}

@Composable
private fun HomeTabContent(
    language: AppLanguage,
    profile: UserProfile?,
    tasks: List<TasheelTask>,
    goals: List<TasheelGoal>,
    notes: List<TasheelNote>,
    selectedInterests: Set<String>,
    onToggleLanguage: () -> Unit,
    onOpenAddTask: () -> Unit,
    onOpenAddGoal: () -> Unit,
    onOpenAddNote: () -> Unit,
    onNavigateTab: (WorkspaceTab) -> Unit,
) {
    val displayName = profile?.username?.ifBlank { "Tasheel" } ?: "Tasheel"
    val showFocusTip = TasheelInterest.FOCUS.key in selectedInterests

    LazyColumn(
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            TasheelBrandHeader(language = language, onToggleLanguage = onToggleLanguage)
        }
        item {
            Column {
                Text(
                    text = stringResource(R.string.home_greeting, displayName),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    label = stringResource(R.string.home_stat_tasks),
                    count = tasks.size,
                    onClick = { onNavigateTab(WorkspaceTab.TASKS) },
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = stringResource(R.string.home_stat_goals),
                    count = goals.size,
                    onClick = { onNavigateTab(WorkspaceTab.GOALS) },
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = stringResource(R.string.home_stat_notes),
                    count = notes.size,
                    onClick = { onNavigateTab(WorkspaceTab.NOTES) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (showFocusTip) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.home_focus_tip_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.home_focus_tip_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }

        // Order sections genuinely by onboarding priorities (no fake items ever!)
        val moduleOrder = buildList {
            if (TasheelInterest.GOALS.key in selectedInterests) add("goals")
            if (TasheelInterest.NOTES.key in selectedInterests) add("notes")
            if (TasheelInterest.TASKS.key in selectedInterests || isEmpty()) add("tasks")
            if ("tasks" !in this) add("tasks")
            if ("goals" !in this) add("goals")
            if ("notes" !in this) add("notes")
        }

        moduleOrder.forEach { module ->
            when (module) {
                "tasks" -> item {
                    if (tasks.isEmpty()) {
                        EmptyWorkspaceCard(
                            icon = Icons.Outlined.CheckCircle,
                            title = stringResource(R.string.home_empty_tasks_title),
                            ctaLabel = stringResource(R.string.home_empty_tasks_cta),
                            onAction = onOpenAddTask,
                            testTag = "home_empty_tasks_cta",
                        )
                    } else {
                        SummaryPreviewCard(
                            title = stringResource(R.string.nav_tasks),
                            countText = "${tasks.count { it.completed }}/${tasks.size}",
                            firstLine = tasks.first().title,
                            onClick = { onNavigateTab(WorkspaceTab.TASKS) },
                        )
                    }
                }
                "goals" -> item {
                    if (goals.isEmpty()) {
                        EmptyWorkspaceCard(
                            icon = Icons.Outlined.Flag,
                            title = stringResource(R.string.home_empty_goals_title),
                            ctaLabel = stringResource(R.string.home_empty_goals_cta),
                            onAction = onOpenAddGoal,
                            testTag = "home_empty_goals_cta",
                        )
                    } else {
                        SummaryPreviewCard(
                            title = stringResource(R.string.nav_goals),
                            countText = "${goals.first().progressPercent}%",
                            firstLine = goals.first().title,
                            onClick = { onNavigateTab(WorkspaceTab.GOALS) },
                        )
                    }
                }
                "notes" -> item {
                    if (notes.isEmpty()) {
                        EmptyWorkspaceCard(
                            icon = Icons.Outlined.EditNote,
                            title = stringResource(R.string.home_empty_notes_title),
                            ctaLabel = stringResource(R.string.home_empty_notes_cta),
                            onAction = onOpenAddNote,
                            testTag = "home_empty_notes_cta",
                        )
                    } else {
                        SummaryPreviewCard(
                            title = stringResource(R.string.nav_notes),
                            countText = "${notes.size}",
                            firstLine = notes.first().title,
                            onClick = { onNavigateTab(WorkspaceTab.NOTES) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TasksTabContent(
    tasks: List<TasheelTask>,
    onAddTask: () -> Unit,
    onToggleTask: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(top = 18.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_tasks),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        if (tasks.isEmpty()) {
            item {
                EmptyWorkspaceCard(
                    icon = Icons.Outlined.CheckCircle,
                    title = stringResource(R.string.home_empty_tasks_title),
                    ctaLabel = stringResource(R.string.home_empty_tasks_cta),
                    onAction = onAddTask,
                    testTag = "tasks_empty_cta",
                )
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = task.completed,
                            onCheckedChange = { onToggleTask(task.id, it) },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = task.priority.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = { onDeleteTask(task.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalsTabContent(
    goals: List<TasheelGoal>,
    onAddGoal: () -> Unit,
    onUpdateProgress: (String, Int) -> Unit,
    onDeleteGoal: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(top = 18.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_goals),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        if (goals.isEmpty()) {
            item {
                EmptyWorkspaceCard(
                    icon = Icons.Outlined.Flag,
                    title = stringResource(R.string.home_empty_goals_title),
                    ctaLabel = stringResource(R.string.home_empty_goals_cta),
                    onAction = onAddGoal,
                    testTag = "goals_empty_cta",
                )
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = goal.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (goal.progressPercent.toFloat() / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.goal_progress_label, goal.progressPercent.toInt()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Slider(
                            value = goal.progressPercent.toFloat().coerceIn(0f, 100f),
                            onValueChange = { onUpdateProgress(goal.id, it.toInt()) },
                            valueRange = 0f..100f,
                            steps = 9,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesTabContent(
    notes: List<TasheelNote>,
    onAddNote: () -> Unit,
    onDeleteNote: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(top = 18.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_notes),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        if (notes.isEmpty()) {
            item {
                EmptyWorkspaceCard(
                    icon = Icons.Outlined.EditNote,
                    title = stringResource(R.string.home_empty_notes_title),
                    ctaLabel = stringResource(R.string.home_empty_notes_cta),
                    onAction = onAddNote,
                    testTag = "notes_empty_cta",
                )
            }
        } else {
            items(notes, key = { it.id }) { note ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (note.body.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = note.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTabContent(
    profile: UserProfile?,
    language: AppLanguage,
    isGuestMode: Boolean,
    onToggleLanguage: () -> Unit,
    onEditName: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGuestMode) {
                                stringResource(R.string.guest_profile_name)
                            } else {
                                profile?.username?.ifBlank { "Tasheel User" } ?: "Tasheel User"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!isGuestMode && !profile?.email.isNullOrBlank()) {
                            Text(
                                text = profile?.email.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isGuestMode) {
                                stringResource(R.string.guest_profile_subtitle)
                            } else {
                                stringResource(R.string.settings_profile_provider)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (!isGuestMode) {
                        IconButton(onClick = onEditName) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.settings_edit_name),
                            )
                        }
                    }
                }
            }
        }
        item {
            SettingsActionTile(
                icon = Icons.Outlined.Tune,
                label = "${stringResource(R.string.settings_language_label)}: ${
                    if (language == AppLanguage.ENGLISH) "English" else "العربية"
                }",
                onClick = onToggleLanguage,
                testTag = "settings_language_button",
            )
        }
        item {
            SettingsActionTile(
                icon = Icons.Rounded.RadioButtonUnchecked,
                label = stringResource(R.string.settings_replay_onboarding),
                onClick = onReplayOnboarding,
                testTag = "settings_replay_onboarding_button",
            )
        }
        item {
            SettingsActionTile(
                icon = Icons.Outlined.Shield,
                label = stringResource(R.string.settings_privacy_policy),
                onClick = onOpenPrivacy,
                testTag = "settings_privacy_button",
            )
        }
        item {
            SettingsActionTile(
                icon = Icons.AutoMirrored.Rounded.Logout,
                label = if (isGuestMode) {
                    stringResource(R.string.guest_settings_sign_in)
                } else {
                    stringResource(R.string.settings_sign_out)
                },
                onClick = onSignOut,
                testTag = "settings_sign_out_button",
            )
        }
        item {
            Surface(
                onClick = onDeleteAccount,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_delete_account_button"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isGuestMode) {
                            stringResource(R.string.guest_settings_clear_data)
                        } else {
                            stringResource(R.string.settings_delete_account)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SummaryPreviewCard(
    title: String,
    countText: String,
    firstLine: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = firstLine,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SettingsActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

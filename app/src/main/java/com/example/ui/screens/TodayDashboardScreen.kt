package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.db.GoalEntity
import com.example.data.local.db.NoteEntity
import com.example.data.local.db.TaskEntity
import com.example.data.repository.OfflineFirstTasheelRepository
import com.example.data.repository.ProgressAnalytics
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.QuietEmptyState
import com.example.ui.components.QuietPrimaryButton
import com.example.ui.components.QuietSectionHeader
import com.example.ui.components.QuietStatItem
import com.example.ui.components.QuietSurfaceBlock
import com.example.ui.components.QuietTaskRow
import com.example.ui.components.VioletAccentBadge
import com.example.ui.components.glassSurfaceModifier
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TodayDashboardScreen(
    displayName: String,
    isGuestMode: Boolean,
    pendingSyncCount: Int,
    tasks: List<TaskEntity>,
    goals: List<GoalEntity>,
    notes: List<NoteEntity>,
    analytics: ProgressAnalytics,
    onToggleTask: (String, Boolean) -> Unit,
    onOpenTasks: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenNoteById: (String) -> Unit,
    onOpenAi: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenProfile: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    val todayLabel = remember {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
    }
    val dateFmt = remember { SimpleDateFormat("d MMM", Locale.getDefault()) }
    val startOfToday = remember { OfflineFirstTasheelRepository.startOfDay(System.currentTimeMillis()) }
    val endOfToday = remember { OfflineFirstTasheelRepository.endOfDay(System.currentTimeMillis()) }

    val activeTasks = remember(tasks) { tasks.filter { !it.archived } }
    val priorities = remember(activeTasks) { activeTasks.filter { !it.completed && it.isDailyPriority }.take(3) }
    val overdue = remember(activeTasks) {
        activeTasks.filter { !it.completed && it.dueDateMs != null && it.dueDateMs < startOfToday }
    }
    val dueToday = remember(activeTasks) {
        activeTasks.filter { !it.completed && it.dueDateMs != null && it.dueDateMs in startOfToday..endOfToday }
    }
    val upcoming = remember(activeTasks) {
        activeTasks.filter { !it.completed && it.dueDateMs != null && it.dueDateMs > endOfToday }.take(4)
    }
    val completedTodayList = remember(activeTasks) {
        activeTasks.filter { it.completed && (it.completedAtMs ?: 0L) >= startOfToday }
    }
    val activeGoals = remember(goals) { goals.filter { !it.archived && !it.completed }.take(3) }
    val recentNotes = remember(notes) { notes.filter { !it.archived }.sortedByDescending { it.updatedAtMs }.take(3) }

    val totalTodayCount = dueToday.size + completedTodayList.size
    val todayProgress = if (totalTodayCount == 0) 0f else (completedTodayList.size.toFloat() / totalTodayCount.toFloat()).coerceIn(0f, 1f)
    val todayPercent = (todayProgress * 100f).toInt()
    val initialLetter = displayName.trim().firstOrNull()?.uppercase() ?: "T"
    val ambientGlow = palette.violet.copy(alpha = if (palette.isDark) 0.14f else 0.06f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ambientGlow, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.06f),
                        radius = size.width * 0.72f,
                    ),
                )
            },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .testTag("today_dashboard_screen"),
            contentPadding = PaddingValues(
                start = TasheelSpacing.screenPadding,
                end = TasheelSpacing.screenPadding,
                top = 12.dp,
                bottom = TasheelSpacing.floatingPillContentClearance + 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(TasheelSpacing.sectionGap),
        ) {
            // Editorial Top Bar + Greeting
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onOpenMenu != null) {
                                IconButton(
                                    onClick = onOpenMenu,
                                    modifier = Modifier.testTag("open_sidebar_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.Menu,
                                        contentDescription = stringResource(R.string.cd_open_menu),
                                        tint = palette.textPrimary,
                                    )
                                }
                            }
                            Text(
                                text = todayLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(start = if (onOpenMenu != null) 2.dp else 0.dp),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onOpenSearch,
                                modifier = Modifier.testTag("global_search_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.cd_search),
                                    tint = palette.textPrimary,
                                )
                            }
                            if (!isGuestMode) {
                                IconButton(
                                    onClick = onSyncNow,
                                    modifier = Modifier.testTag("sync_now_button"),
                                ) {
                                    Box {
                                        Icon(
                                            Icons.Rounded.NotificationsNone,
                                            contentDescription = stringResource(R.string.cd_notifications),
                                            tint = if (pendingSyncCount > 0) palette.violetStrong else palette.textSecondary,
                                        )
                                        if (pendingSyncCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .align(Alignment.TopEnd)
                                                    .clip(CircleShape)
                                                    .background(palette.violet),
                                            )
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenProfile)
                                    .testTag("header_profile_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(palette.surfaceElevated)
                                        .border(1.5.dp, palette.violet.copy(alpha = 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = initialLetter,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(
                            R.string.today_greeting,
                            displayName.ifBlank { stringResource(R.string.app_name) },
                        ),
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Hero Frosted Daily Progress Card with Circular Ring + KPIs
            item {
                val cardShape = RoundedCornerShape(TasheelRadius.panel)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(glassSurfaceModifier(shape = cardShape, strong = true, elevation = 12.dp, violetEdge = true))
                        .clickable(onClick = onOpenProgress)
                        .padding(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            AnimatedCircularProgressRing(
                                progress = todayProgress,
                                size = 86.dp,
                                strokeWidth = 8.dp,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$todayPercent%",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                VioletAccentBadge(
                                    text = "${completedTodayList.size} / $totalTodayCount",
                                )
                                Text(
                                    text = stringResource(R.string.today_progress_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = if (isGuestMode) {
                                        stringResource(R.string.storage_local_only)
                                    } else {
                                        stringResource(R.string.about_philosophy)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        HorizontalDivider(color = palette.border, thickness = 1.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            QuietStatItem(
                                value = "${analytics.focusMinutesToday}m",
                                label = stringResource(R.string.stat_focus_today),
                                highlightViolet = analytics.focusMinutesToday > 0,
                            )
                            QuietStatItem(
                                value = analytics.overdueCount.toString(),
                                label = stringResource(R.string.stat_overdue),
                            )
                            QuietStatItem(
                                value = "${analytics.averageGoalProgress}%",
                                label = stringResource(R.string.stat_goals_avg),
                            )
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TodayShortcutTile(
                        icon = Icons.Rounded.CheckCircleOutline,
                        label = stringResource(R.string.nav_tasks),
                        onClick = onOpenTasks,
                        modifier = Modifier.weight(1f),
                        testTag = "shortcut_tasks",
                    )
                    TodayShortcutTile(
                        icon = Icons.Rounded.Description,
                        label = stringResource(R.string.nav_notes),
                        onClick = onOpenNotes,
                        modifier = Modifier.weight(1f),
                        testTag = "shortcut_notes",
                    )
                    TodayShortcutTile(
                        icon = Icons.Rounded.Timer,
                        label = stringResource(R.string.nav_focus),
                        onClick = onOpenFocus,
                        modifier = Modifier.weight(1f),
                        testTag = "shortcut_focus",
                    )
                    TodayShortcutTile(
                        icon = Icons.Rounded.AutoAwesome,
                        label = stringResource(R.string.nav_ai),
                        onClick = onOpenAi,
                        accentViolet = true,
                        modifier = Modifier.weight(1f),
                        testTag = "shortcut_ai",
                    )
                }
            }

            // Top 3 Daily Priorities
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuietSectionHeader(
                        title = stringResource(R.string.today_priorities_title),
                        actionLabel = stringResource(R.string.action_plan_day),
                        onAction = onOpenProgress,
                    )
                    if (priorities.isEmpty()) {
                        QuietSurfaceBlock(padding = PaddingValues(16.dp), onClick = onOpenTasks) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.today_priorities_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                VioletAccentBadge(text = stringResource(R.string.action_choose))
                            }
                        }
                    } else {
                        QuietSurfaceBlock(padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                            Column {
                                priorities.forEachIndexed { idx, task ->
                                    QuietTaskRow(
                                        title = task.title,
                                        completed = task.completed,
                                        metaText = "${task.category} · ${task.estimatedMinutes}m",
                                        priorityLevel = task.priority,
                                        isOverdue = (task.dueDateMs ?: Long.MAX_VALUE) < startOfToday,
                                        onToggle = { onToggleTask(task.id, !task.completed) },
                                        showDivider = idx < priorities.lastIndex,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Overdue Section
            if (overdue.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = palette.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.today_overdue_title, overdue.size),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.error,
                            )
                        }
                        QuietSurfaceBlock(padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                            Column {
                                val shown = overdue.take(5)
                                shown.forEachIndexed { idx, task ->
                                    QuietTaskRow(
                                        title = task.title,
                                        completed = task.completed,
                                        metaText = "${task.category} · ${task.estimatedMinutes}m",
                                        isOverdue = true,
                                        priorityLevel = task.priority,
                                        onToggle = { onToggleTask(task.id, !task.completed) },
                                        showDivider = idx < shown.lastIndex,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Today's Tasks
            item {
                QuietSectionHeader(
                    title = stringResource(R.string.today_tasks_title),
                    actionLabel = stringResource(R.string.action_view_all),
                    onAction = onOpenTasks,
                )
            }
            val todayList = dueToday.ifEmpty { activeTasks.filter { !it.completed }.take(5) }
            if (todayList.isEmpty()) {
                item {
                    QuietEmptyState(
                        icon = Icons.Rounded.CheckCircleOutline,
                        title = stringResource(R.string.home_empty_tasks_title),
                        subtitle = stringResource(R.string.home_subtitle),
                        ctaLabel = stringResource(R.string.empty_tasks_cta),
                        onAction = onOpenTasks,
                    )
                }
            } else {
                items(todayList, key = { "today_${it.id}" }) { task ->
                    QuietTaskRow(
                        title = task.title,
                        completed = task.completed,
                        metaText = "${task.category} · ${task.estimatedMinutes}m",
                        priorityLevel = task.priority,
                        onToggle = { onToggleTask(task.id, !task.completed) },
                    )
                }
            }

            // Upcoming Preview
            if (upcoming.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuietSectionHeader(title = stringResource(R.string.today_upcoming_title))
                        QuietSurfaceBlock(padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                            Column {
                                upcoming.forEachIndexed { idx, task ->
                                    val dateText = task.dueDateMs?.let { dateFmt.format(Date(it)) } ?: ""
                                    QuietTaskRow(
                                        title = task.title,
                                        completed = task.completed,
                                        metaText = listOf(task.category, dateText, "${task.estimatedMinutes}m")
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        priorityLevel = task.priority,
                                        onToggle = { onToggleTask(task.id, !task.completed) },
                                        showDivider = idx < upcoming.lastIndex,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Active Goals with Mini Circular Progress Rings
            if (activeGoals.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuietSectionHeader(
                            title = stringResource(R.string.active_goals_title),
                            actionLabel = stringResource(R.string.action_view_all),
                            onAction = onOpenGoals,
                        )
                        QuietSurfaceBlock(padding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                activeGoals.forEachIndexed { idx, goal ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(TasheelRadius.control))
                                            .clickable(onClick = onOpenGoals)
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        AnimatedCircularProgressRing(
                                            progress = (goal.progressPercent / 100f).coerceIn(0f, 1f),
                                            size = 44.dp,
                                            strokeWidth = 4.5.dp,
                                        ) {
                                            Text(
                                                text = "${goal.progressPercent}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary,
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = goal.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (goal.termType == "long") {
                                                    stringResource(R.string.goal_long_term)
                                                } else {
                                                    stringResource(R.string.goal_short_term)
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary,
                                            )
                                        }
                                    }
                                    if (idx < activeGoals.lastIndex) {
                                        HorizontalDivider(color = palette.border, thickness = 1.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Notes
            if (recentNotes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuietSectionHeader(
                            title = stringResource(R.string.recent_notes_title),
                            actionLabel = stringResource(R.string.action_view_all),
                            onAction = onOpenNotes,
                        )
                        QuietSurfaceBlock(padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                            Column {
                                recentNotes.forEachIndexed { idx, note ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenNoteById(note.id) }
                                            .padding(vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = note.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (note.previewText.isNotBlank()) {
                                            Text(
                                                text = note.previewText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (idx < recentNotes.lastIndex) {
                                        HorizontalDivider(color = palette.border, thickness = 1.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Footer Actions
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuietPrimaryButton(
                        text = stringResource(R.string.today_quick_add),
                        onClick = onOpenTasks,
                        leadingIcon = Icons.Rounded.Add,
                        useViolet = true,
                        modifier = Modifier.weight(1f),
                    )
                    QuietSurfaceBlock(
                        secondary = true,
                        padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        onClick = onOpenInbox,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Inbox, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.nav_inbox),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayShortcutTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentViolet: Boolean = false,
    testTag: String,
) {
    val palette = TasheelThemeTokens.palette
    val tileShape = RoundedCornerShape(TasheelRadius.card)
    Column(
        modifier = modifier
            .shadow(
                elevation = if (palette.isDark) 0.dp else 4.dp,
                shape = tileShape,
                ambientColor = palette.glassShadow,
                spotColor = palette.glassShadow,
            )
            .clip(tileShape)
            .background(if (accentViolet) palette.violetSoft else palette.surfaceElevated)
            .border(
                width = 1.dp,
                color = if (accentViolet) palette.violet.copy(alpha = 0.25f) else palette.border,
                shape = tileShape,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (accentViolet) palette.violetStrong else palette.textPrimary,
            modifier = Modifier.size(21.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = if (accentViolet) palette.violetStrong else palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

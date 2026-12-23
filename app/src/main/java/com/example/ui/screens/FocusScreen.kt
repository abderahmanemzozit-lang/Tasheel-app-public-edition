package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.db.FocusSessionEntity
import com.example.data.local.db.GoalEntity
import com.example.data.local.db.TaskEntity
import com.example.data.local.db.UserPrefsEntity
import com.example.ui.state.FocusTimerUiState
import com.example.ui.theme.QuietDarkPalette
import com.example.ui.theme.TasheelMotion
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Immersive deep-obsidian Focus Studio — intentionally calm dark surface (#101014)
 * with subtle ambient violet glow even when the rest of the app is in Light Mode.
 */
@Composable
fun FocusScreen(
    focusState: FocusTimerUiState,
    prefs: UserPrefsEntity,
    sessions: List<FocusSessionEntity>,
    tasks: List<TaskEntity>,
    goals: List<GoalEntity>,
    onSelectMode: (String) -> Unit,
    onSetDurations: (focusMin: Int, shortMin: Int, longMin: Int) -> Unit,
    onLinkTarget: (taskId: String?, goalId: String?) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onFinish: () -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    // Always use the refined obsidian studio palette for distraction-free focus
    val studio = QuietDarkPalette
    val reducedMotion = TasheelThemeTokens.reducedMotion
    var showSettings by remember { mutableStateOf(false) }

    val targetProgress = if (focusState.plannedSeconds > 0) {
        (focusState.remainingSeconds.toFloat() / focusState.plannedSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = TasheelMotion.shortSpec(reducedMotion),
        label = "focus_ring_progress",
    )

    val minutes = focusState.remainingSeconds / 60
    val seconds = focusState.remainingSeconds % 60
    val timerText = String.format(Locale.US, "%02d:%02d", minutes, seconds)

    val dateFmt = remember { SimpleDateFormat("d MMM · HH:mm", Locale.getDefault()) }
    val focusMinutesTotal = remember(sessions) {
        sessions.filter { it.mode == "focus" }.sumOf { it.actualSeconds } / 60
    }
    val completedSessionsCount = remember(sessions) {
        sessions.count { it.mode == "focus" && it.completed }
    }
    val ambientGlowAlpha by animateFloatAsState(
        targetValue = if (focusState.running) 0.30f else 0.16f,
        animationSpec = TasheelMotion.screenSpec(reducedMotion),
        label = "focus_ambient_glow",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(studio.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(studio.violet.copy(alpha = ambientGlowAlpha), Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.34f),
                        radius = size.minDimension * 0.72f,
                    ),
                )
            },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .testTag("focus_screen"),
            contentPadding = PaddingValues(
                start = TasheelSpacing.screenPadding,
                end = TasheelSpacing.screenPadding,
                top = 12.dp,
                bottom = TasheelSpacing.floatingPillContentClearance + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onOpenMenu != null) {
                            IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("focus_menu_button")) {
                                Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.cd_open_menu), tint = studio.textPrimary)
                            }
                        }
                        Text(
                            text = stringResource(R.string.nav_focus),
                            style = MaterialTheme.typography.headlineLarge,
                            color = studio.textPrimary,
                        )
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.focus_settings),
                            tint = studio.textSecondary,
                        )
                    }
                }
            }

            // Mode switcher (obsidian frosted segmented pill)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(TasheelRadius.pill))
                        .background(studio.surfaceSecondary)
                        .border(1.dp, studio.border, RoundedCornerShape(TasheelRadius.pill))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        "focus" to R.string.focus_mode_focus,
                        "short_break" to R.string.focus_mode_short,
                        "long_break" to R.string.focus_mode_long,
                    ).forEach { (mode, labelRes) ->
                        val selected = focusState.mode == mode
                        val bg by animateColorAsState(
                            targetValue = if (selected) studio.surfaceElevated else Color.Transparent,
                            animationSpec = TasheelMotion.shortSpec(reducedMotion),
                            label = "focus_seg_bg",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(TasheelRadius.pill))
                                .background(bg)
                                .then(
                                    if (selected) Modifier.border(1.dp, studio.violet.copy(alpha = 0.4f), RoundedCornerShape(TasheelRadius.pill)) else Modifier,
                                )
                                .clickable(role = Role.Tab) { onSelectMode(mode) }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) studio.textPrimary else studio.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Precision Animated Timer Ring
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(264.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val trackStroke = 8.dp.toPx()
                            val activeStroke = 10.dp.toPx()
                            drawArc(
                                color = studio.surfaceTertiary,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = trackStroke, cap = StrokeCap.Round),
                            )
                            if (animatedProgress > 0.002f) {
                                drawArc(
                                    color = studio.violet.copy(alpha = 0.25f),
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    style = Stroke(width = activeStroke + 8.dp.toPx(), cap = StrokeCap.Round),
                                )
                                drawArc(
                                    color = studio.violet,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    style = Stroke(width = activeStroke, cap = StrokeCap.Round),
                                )
                            }
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = timerText,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 54.sp,
                                    lineHeight = 58.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                fontWeight = FontWeight.Bold,
                                color = studio.textPrimary,
                            )
                            Text(
                                text = stringResource(
                                    R.string.focus_elapsed_format,
                                    focusState.elapsedSeconds / 60,
                                    focusState.elapsedSeconds % 60,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = studio.textSecondary,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = if (focusState.running) onPause else onStartOrResume,
                            shape = RoundedCornerShape(TasheelRadius.pill),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (focusState.running) studio.surfaceElevated else studio.violet,
                                contentColor = if (focusState.running) studio.textPrimary else studio.onViolet,
                            ),
                            border = if (focusState.running) BorderStroke(1.dp, studio.borderStrong) else null,
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 16.dp),
                            modifier = Modifier
                                .heightIn(min = 54.dp)
                                .testTag(if (focusState.running) "focus_pause_button" else "focus_start_button"),
                        ) {
                            Icon(
                                imageVector = if (focusState.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    focusState.running -> stringResource(R.string.action_pause)
                                    focusState.elapsedSeconds > 0 -> stringResource(R.string.action_resume)
                                    else -> stringResource(R.string.action_start)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        if (focusState.elapsedSeconds > 0 || focusState.running) {
                            OutlinedButton(
                                onClick = onFinish,
                                shape = RoundedCornerShape(TasheelRadius.pill),
                                border = BorderStroke(1.dp, studio.borderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = studio.surfaceSecondary,
                                    contentColor = studio.textPrimary,
                                ),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                                modifier = Modifier
                                    .heightIn(min = 54.dp)
                                    .testTag("focus_finish_button"),
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_finish_save), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Linked Task Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.focus_link_task),
                        style = MaterialTheme.typography.labelLarge,
                        color = studio.textSecondary,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioChip(
                            selected = focusState.linkedTaskId == null,
                            label = stringResource(R.string.none_label),
                            onClick = { onLinkTarget(null, focusState.linkedGoalId) },
                        )
                        tasks.filter { !it.completed && !it.archived }.take(8).forEach { t ->
                            StudioChip(
                                selected = focusState.linkedTaskId == t.id,
                                label = t.title.take(20),
                                onClick = { onLinkTarget(t.id, t.goalId) },
                            )
                        }
                    }
                }
            }

            // Studio Stats
            item {
                Surface(
                    shape = RoundedCornerShape(TasheelRadius.card),
                    color = studio.surface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, studio.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${focusMinutesTotal}m",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = studio.violetStrong,
                            )
                            Text(stringResource(R.string.focus_total_minutes), style = MaterialTheme.typography.labelSmall, color = studio.textSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(36.dp)
                                .background(studio.border),
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "$completedSessionsCount",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = studio.textPrimary,
                            )
                            Text(stringResource(R.string.focus_completed_count), style = MaterialTheme.typography.labelSmall, color = studio.textSecondary)
                        }
                    }
                }
            }

            // Session History
            item {
                Text(
                    text = stringResource(R.string.focus_history_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = studio.textPrimary,
                )
            }
            if (sessions.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.focus_history_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = studio.textSecondary,
                    )
                }
            } else {
                val recent = sessions.take(15)
                itemsIndexed(recent, key = { _, s -> s.id }) { idx, s ->
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val modeTitle = when (s.mode) {
                                    "short_break" -> stringResource(R.string.focus_mode_short)
                                    "long_break" -> stringResource(R.string.focus_mode_long)
                                    else -> stringResource(R.string.focus_mode_focus)
                                }
                                Text(
                                    text = "$modeTitle · ${s.actualSeconds / 60}m ${s.actualSeconds % 60}s",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = studio.textPrimary,
                                )
                                Text(
                                    text = dateFmt.format(Date(s.startedAtMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = studio.textSecondary,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(TasheelRadius.pill),
                                color = if (s.completed) studio.violetSoft else studio.surfaceTertiary,
                                border = BorderStroke(1.dp, if (s.completed) studio.violet.copy(alpha = 0.25f) else studio.border),
                            ) {
                                Text(
                                    text = if (s.completed) stringResource(R.string.status_completed) else stringResource(R.string.status_partial),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (s.completed) studio.violetStrong else studio.textSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (idx < recent.lastIndex) {
                            HorizontalDivider(color = studio.border, thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        var fMin by remember { mutableStateOf(prefs.focusMinutes.toString()) }
        var sMin by remember { mutableStateOf(prefs.shortBreakMinutes.toString()) }
        var lMin by remember { mutableStateOf(prefs.longBreakMinutes.toString()) }
        val tfColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = studio.textPrimary,
            unfocusedTextColor = studio.textPrimary,
            focusedBorderColor = studio.violet,
            unfocusedBorderColor = studio.border,
            focusedLabelColor = studio.violetStrong,
            unfocusedLabelColor = studio.textSecondary,
        )
        AlertDialog(
            containerColor = studio.surfaceElevated,
            shape = RoundedCornerShape(TasheelRadius.panel),
            onDismissRequest = { showSettings = false },
            title = { Text(stringResource(R.string.focus_settings), color = studio.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fMin,
                        onValueChange = { fMin = it.filter(Char::isDigit).take(3) },
                        label = {
                            Text(
                                stringResource(
                                    R.string.focus_duration_minutes_label,
                                    stringResource(R.string.focus_mode_focus),
                                ),
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(TasheelRadius.control),
                        colors = tfColors,
                    )
                    OutlinedTextField(
                        value = sMin,
                        onValueChange = { sMin = it.filter(Char::isDigit).take(2) },
                        label = {
                            Text(
                                stringResource(
                                    R.string.focus_duration_minutes_label,
                                    stringResource(R.string.focus_mode_short),
                                ),
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(TasheelRadius.control),
                        colors = tfColors,
                    )
                    OutlinedTextField(
                        value = lMin,
                        onValueChange = { lMin = it.filter(Char::isDigit).take(2) },
                        label = {
                            Text(
                                stringResource(
                                    R.string.focus_duration_minutes_label,
                                    stringResource(R.string.focus_mode_long),
                                ),
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(TasheelRadius.control),
                        colors = tfColors,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetDurations(
                            fMin.toIntOrNull() ?: 25,
                            sMin.toIntOrNull() ?: 5,
                            lMin.toIntOrNull() ?: 15,
                        )
                        showSettings = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = studio.violet, contentColor = studio.onViolet),
                    shape = RoundedCornerShape(TasheelRadius.button),
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showSettings = false }) {
                    Text(stringResource(R.string.action_cancel), color = studio.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun StudioChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    val studio = QuietDarkPalette
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(TasheelRadius.pill))
            .background(if (selected) studio.violetSoft else studio.surface)
            .border(
                width = 1.dp,
                color = if (selected) studio.violet else studio.border,
                shape = RoundedCornerShape(TasheelRadius.pill),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) studio.violetStrong else studio.textSecondary,
            maxLines = 1,
        )
    }
}

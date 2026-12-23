package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.TaskPriority
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelThemeTokens

@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, TaskPriority) -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var error by remember { mutableStateOf<String?>(null) }
    val emptyError = stringResource(R.string.error_empty_title)

    AlertDialog(
        containerColor = palette.surfaceElevated,
        shape = RoundedCornerShape(TasheelRadius.panel),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.task_add_title), color = palette.textPrimary) },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        if (it.length <= 120) title = it
                        error = null
                    },
                    label = { Text(stringResource(R.string.task_input_hint)) },
                    isError = error != null,
                    supportingText = { if (error != null) Text(error.orEmpty()) },
                    singleLine = true,
                    shape = RoundedCornerShape(TasheelRadius.control),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = priority == TaskPriority.LOW,
                        onClick = { priority = TaskPriority.LOW },
                        label = { Text(stringResource(R.string.priority_low)) },
                    )
                    FilterChip(
                        selected = priority == TaskPriority.MEDIUM,
                        onClick = { priority = TaskPriority.MEDIUM },
                        label = { Text(stringResource(R.string.priority_medium)) },
                    )
                    FilterChip(
                        selected = priority == TaskPriority.HIGH,
                        onClick = { priority = TaskPriority.HIGH },
                        label = { Text(stringResource(R.string.priority_high)) },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isEmpty()) {
                        error = emptyError
                    } else {
                        onConfirm(title.trim(), priority)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                shape = RoundedCornerShape(TasheelRadius.button),
                modifier = Modifier.testTag("task_save_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
            }
        },
    )
}

@Composable
fun AddGoalDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    var title by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val emptyError = stringResource(R.string.error_empty_title)

    AlertDialog(
        containerColor = palette.surfaceElevated,
        shape = RoundedCornerShape(TasheelRadius.panel),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.goal_add_title), color = palette.textPrimary) },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 120) title = it
                    error = null
                },
                label = { Text(stringResource(R.string.goal_input_hint)) },
                isError = error != null,
                supportingText = { if (error != null) Text(error.orEmpty()) },
                singleLine = true,
                shape = RoundedCornerShape(TasheelRadius.control),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal_title_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isEmpty()) error = emptyError
                    else {
                        onConfirm(title.trim())
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                shape = RoundedCornerShape(TasheelRadius.button),
                modifier = Modifier.testTag("goal_save_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
            }
        },
    )
}

@Composable
fun AddNoteDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val emptyError = stringResource(R.string.error_empty_title)

    AlertDialog(
        containerColor = palette.surfaceElevated,
        shape = RoundedCornerShape(TasheelRadius.panel),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.note_add_title), color = palette.textPrimary) },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        if (it.length <= 120) title = it
                        error = null
                    },
                    label = { Text(stringResource(R.string.note_title_hint)) },
                    isError = error != null,
                    supportingText = { if (error != null) Text(error.orEmpty()) },
                    singleLine = true,
                    shape = RoundedCornerShape(TasheelRadius.control),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input"),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = body,
                    onValueChange = { if (it.length <= 2000) body = it },
                    label = { Text(stringResource(R.string.note_body_hint)) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(TasheelRadius.control),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_body_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isEmpty()) error = emptyError
                    else {
                        onConfirm(title.trim(), body.trim())
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                shape = RoundedCornerShape(TasheelRadius.button),
                modifier = Modifier.testTag("note_save_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
            }
        },
    )
}

@Composable
fun EditNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    var name by remember { mutableStateOf(currentName) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        containerColor = palette.surfaceElevated,
        shape = RoundedCornerShape(TasheelRadius.panel),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_edit_name), color = palette.textPrimary) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= 40) name = it
                    error = null
                },
                isError = error != null,
                supportingText = { if (error != null) Text(error.orEmpty()) },
                singleLine = true,
                shape = RoundedCornerShape(TasheelRadius.control),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_name_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleaned = name.trim()
                    if (cleaned.length < 2) error = "2–40 chars"
                    else {
                        onConfirm(cleaned)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                shape = RoundedCornerShape(TasheelRadius.button),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
            }
        },
    )
}

@Composable
fun DeleteAccountDialog(
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    AlertDialog(
        containerColor = palette.surfaceElevated,
        shape = RoundedCornerShape(TasheelRadius.panel),
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = { Text(stringResource(R.string.settings_delete_dialog_title), color = palette.textPrimary) },
        text = { Text(stringResource(R.string.settings_delete_dialog_body), color = palette.textSecondary) },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.error,
                    contentColor = palette.onAccent,
                ),
                shape = RoundedCornerShape(TasheelRadius.button),
                modifier = Modifier.testTag("confirm_delete_account_button"),
            ) {
                Text(stringResource(R.string.settings_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDeleting) {
                Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
            }
        },
    )
}

@Composable
fun ClearGuestDataDialog(
    onDismiss: () -> Unit,
    onConfirmClear: () -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    AlertDialog(
        containerColor = palette.surfaceElevated,
        shape = RoundedCornerShape(TasheelRadius.panel),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.guest_clear_dialog_title), color = palette.textPrimary) },
        text = { Text(stringResource(R.string.guest_clear_dialog_body), color = palette.textSecondary) },
        confirmButton = {
            Button(
                onClick = onConfirmClear,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.error,
                    contentColor = palette.onAccent,
                ),
                shape = RoundedCornerShape(TasheelRadius.button),
                modifier = Modifier.testTag("confirm_clear_guest_button"),
            ) {
                Text(stringResource(R.string.guest_clear_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
            }
        },
    )
}

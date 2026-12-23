package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.local.db.InboxItemEntity
import com.example.data.repository.GlobalSearchResult
import com.example.ui.components.QuietEmptyState
import com.example.ui.components.QuietPrimaryButton
import com.example.ui.components.QuietSearchField
import com.example.ui.components.QuietSecondaryButton
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens

@Composable
fun InboxScreen(
    items: List<InboxItemEntity>,
    onCapture: (String) -> Unit,
    onConvertToTask: (InboxItemEntity) -> Unit,
    onConvertToNote: (InboxItemEntity) -> Unit,
    onDelete: (String) -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    var input by remember { mutableStateOf("") }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .testTag("inbox_screen"),
        contentPadding = PaddingValues(
            start = TasheelSpacing.screenPadding,
            end = TasheelSpacing.screenPadding,
            top = 14.dp,
            bottom = TasheelSpacing.floatingPillContentClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (onOpenMenu != null) {
                    IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("inbox_menu_button")) {
                        Icon(
                            Icons.Rounded.Menu,
                            contentDescription = stringResource(R.string.cd_open_menu),
                            tint = palette.textPrimary,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.nav_inbox),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(stringResource(R.string.inbox_capture_hint), color = palette.textSecondary) },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(TasheelRadius.compact),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.surfaceSecondary,
                        unfocusedContainerColor = palette.surfaceSecondary,
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                    ),
                    modifier = Modifier.weight(1f),
                )
                QuietPrimaryButton(
                    text = stringResource(R.string.action_add),
                    leadingIcon = Icons.Rounded.Add,
                    enabled = input.isNotBlank(),
                    onClick = {
                        if (input.isNotBlank()) {
                            onCapture(input)
                            input = ""
                        }
                    },
                )
            }
        }

        val active = items.filter { !it.processed }
        if (active.isEmpty()) {
            item {
                QuietEmptyState(
                    icon = Icons.Rounded.Inbox,
                    title = stringResource(R.string.inbox_empty),
                    subtitle = stringResource(R.string.inbox_capture_hint),
                )
            }
        } else {
            itemsIndexed(active, key = { _, it -> it.id }) { idx, item ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = item.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        QuietSecondaryButton(
                            text = stringResource(R.string.action_to_task),
                            leadingIcon = Icons.Rounded.CheckCircleOutline,
                            onClick = { onConvertToTask(item) },
                        )
                        QuietSecondaryButton(
                            text = stringResource(R.string.action_to_note),
                            leadingIcon = Icons.Rounded.NoteAdd,
                            onClick = { onConvertToNote(item) },
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete),
                                tint = palette.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (idx < active.lastIndex) {
                        HorizontalDivider(color = palette.border, thickness = 1.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalSearchScreen(
    results: List<GlobalSearchResult>,
    onQueryChange: (String) -> Unit,
    onResultClick: (GlobalSearchResult) -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    var query by remember { mutableStateOf("") }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .padding(horizontal = TasheelSpacing.screenPadding)
            .padding(top = 14.dp)
            .testTag("global_search_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (onOpenMenu != null) {
                IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("search_menu_button")) {
                    Icon(
                        Icons.Rounded.Menu,
                        contentDescription = stringResource(R.string.cd_open_menu),
                        tint = palette.textPrimary,
                    )
                }
            }
            Text(
                text = stringResource(R.string.global_search_title),
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary,
            )
        }
        QuietSearchField(
            value = query,
            onValueChange = {
                query = it
                onQueryChange(it)
            },
            placeholder = stringResource(R.string.global_search_hint),
        )
        HorizontalDivider(color = palette.border, thickness = 1.dp)
        LazyColumn(contentPadding = PaddingValues(bottom = TasheelSpacing.floatingPillContentClearance)) {
            itemsIndexed(results, key = { _, it -> "${it.type}_${it.id}" }) { idx, r ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { onResultClick(r) }
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = r.type.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                    Text(
                        text = r.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                    )
                    if (r.subtitle.isNotBlank()) {
                        Text(
                            text = r.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
                if (idx < results.lastIndex) {
                    HorizontalDivider(color = palette.border, thickness = 1.dp)
                }
            }
        }
    }
}

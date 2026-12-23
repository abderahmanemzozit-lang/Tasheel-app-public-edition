package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.db.NoteEntity
import com.example.data.local.db.NoteFolderEntity
import com.example.data.local.db.NoteTemplateEntity
import com.example.ui.components.QuietEmptyState
import com.example.ui.components.QuietSearchField
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NotesFilterTab {
    ALL, FAVORITES, FOLDERS, ARCHIVED, TRASH
}

enum class NotesSortMode {
    MODIFIED, CREATED
}

@Composable
fun NotesListScreen(
    notes: List<NoteEntity>,
    trashedNotes: List<NoteEntity>,
    folders: List<NoteFolderEntity>,
    templates: List<NoteTemplateEntity>,
    isPlusActive: Boolean,
    isArabic: Boolean,
    onFullTextSearch: suspend (String) -> Set<String>,
    onCreateNote: (folderId: String?, startWithAi: Boolean) -> Unit,
    onCreateFromTemplate: (NoteTemplateEntity, String?) -> Unit,
    onDeleteUserTemplate: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onTogglePinned: (String, Boolean) -> Unit,
    onSetArchived: (String, Boolean) -> Unit,
    onMoveToFolder: (String, String?) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreNote: (String) -> Unit,
    onDeletePermanently: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    var activeTab by remember { mutableStateOf(NotesFilterTab.ALL) }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var sortMode by remember { mutableStateOf(NotesSortMode.MODIFIED) }
    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var fullTextMatches by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var moveDialogNote by remember { mutableStateOf<NoteEntity?>(null) }
    val dateFmt = remember { SimpleDateFormat("d MMM · HH:mm", Locale.getDefault()) }

    LaunchedEffect(query) {
        fullTextMatches = if (query.isBlank()) emptySet() else onFullTextSearch(query)
    }

    val displayedNotes = remember(notes, trashedNotes, activeTab, selectedFolderId, query, fullTextMatches, sortMode) {
        val base = when (activeTab) {
            NotesFilterTab.TRASH -> trashedNotes
            NotesFilterTab.ARCHIVED -> notes.filter { it.archived }
            NotesFilterTab.FAVORITES -> notes.filter { !it.archived && it.favorite }
            NotesFilterTab.FOLDERS -> notes.filter { !it.archived && (selectedFolderId == null || it.folderId == selectedFolderId) }
            NotesFilterTab.ALL -> notes.filter { !it.archived }
        }
        val searched = if (query.isBlank()) {
            base
        } else {
            base.filter { n ->
                n.title.contains(query, ignoreCase = true) ||
                    n.previewText.contains(query, ignoreCase = true) ||
                    n.id in fullTextMatches
            }
        }
        when (sortMode) {
            NotesSortMode.MODIFIED -> searched.sortedWith(
                compareByDescending<NoteEntity> { if (activeTab == NotesFilterTab.TRASH) false else it.pinned }
                    .thenByDescending { it.trashedAtMs ?: it.updatedAtMs },
            )
            NotesSortMode.CREATED -> searched.sortedWith(
                compareByDescending<NoteEntity> { if (activeTab == NotesFilterTab.TRASH) false else it.pinned }
                    .thenByDescending { it.createdAtMs },
            )
        }
    }

    if (showTemplatesSheet) {
        NotesTemplatesSheet(
            templates = templates,
            isPlusActive = isPlusActive,
            onSelectTemplate = { tpl ->
                showTemplatesSheet = false
                onCreateFromTemplate(tpl, selectedFolderId)
            },
            onDeleteUserTemplate = onDeleteUserTemplate,
            onDismiss = { showTemplatesSheet = false },
        )
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = palette.surface,
            title = { Text(stringResource(R.string.notes_new_folder), color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { if (it.length <= 50) folderName = it },
                    label = { Text(stringResource(R.string.notes_folder_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_folder_name_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (folderName.isNotBlank()) {
                            onCreateFolder(folderName.trim())
                            showNewFolderDialog = false
                        }
                    },
                    shape = RoundedCornerShape(TasheelRadius.compact),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
                }
            },
        )
    }

    moveDialogNote?.let { targetNote ->
        AlertDialog(
            onDismissRequest = { moveDialogNote = null },
            containerColor = palette.surface,
            title = { Text(stringResource(R.string.notes_move_to_folder), color = palette.textPrimary) },
            text = {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                onMoveToFolder(targetNote.id, null)
                                moveDialogNote = null
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.notes_no_folder), color = palette.textPrimary, modifier = Modifier.weight(1f))
                    }
                    folders.forEach { folder ->
                        HorizontalDivider(color = palette.border)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    onMoveToFolder(targetNote.id, folder.id)
                                    moveDialogNote = null
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.textSecondary)
                            Text(folder.name, color = palette.textPrimary, modifier = Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { moveDialogNote = null }) {
                    Text(stringResource(R.string.action_close), color = palette.textPrimary)
                }
            },
        )
    }

    Scaffold(
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(innerPadding)
                .padding(horizontal = TasheelSpacing.screenPadding),
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // A. Minimal Top Header: Menu, Title, Search, More, New Document
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onOpenMenu != null) {
                    IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("notes_menu_button")) {
                        Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.cd_open_menu), tint = palette.textPrimary)
                    }
                }
                Text(
                    text = stringResource(R.string.nav_notes),
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        showSearch = !showSearch
                        if (!showSearch) query = ""
                    },
                    modifier = Modifier.testTag("notes_search_toggle"),
                ) {
                    Icon(
                        if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = palette.textPrimary,
                    )
                }
                Box {
                    IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.testTag("notes_more_menu")) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.nav_more), tint = palette.textPrimary)
                    }
                    DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.notes_sort_modified)) },
                            onClick = { sortMode = NotesSortMode.MODIFIED; showMoreMenu = false },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.notes_sort_created)) },
                            onClick = { sortMode = NotesSortMode.CREATED; showMoreMenu = false },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.notes_new_folder)) },
                            leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                            onClick = { showMoreMenu = false; showNewFolderDialog = true },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.notes_templates_title)) },
                            leadingIcon = { Icon(Icons.Rounded.ViewAgenda, contentDescription = null) },
                            onClick = { showMoreMenu = false; showTemplatesSheet = true },
                        )
                    }
                }
                IconButton(
                    onClick = { onCreateNote(selectedFolderId, false) },
                    modifier = Modifier.testTag("add_note_fab"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_note), tint = palette.textPrimary)
                }
            }

            AnimatedVisibility(visible = showSearch) {
                Column {
                    Spacer(modifier = Modifier.height(6.dp))
                    QuietSearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = stringResource(R.string.search_notes_hint),
                        modifier = Modifier.testTag("notes_search_input"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // B. Compact Quick Create Row (Blank / Template / AI)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickCreateChip(
                    icon = Icons.Rounded.Add,
                    label = stringResource(R.string.notes_quick_blank),
                    onClick = { onCreateNote(selectedFolderId, false) },
                    modifier = Modifier.weight(1f).testTag("notes_quick_blank"),
                )
                QuickCreateChip(
                    icon = Icons.Rounded.ViewAgenda,
                    label = stringResource(R.string.notes_quick_template),
                    onClick = { showTemplatesSheet = true },
                    modifier = Modifier.weight(1f).testTag("notes_quick_template"),
                )
                QuickCreateChip(
                    icon = Icons.Rounded.AutoAwesome,
                    label = stringResource(R.string.notes_quick_ai),
                    onClick = { onCreateNote(selectedFolderId, true) },
                    accentViolet = true,
                    modifier = Modifier.weight(1f).testTag("notes_quick_ai"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // D. Compact Organization Tabs (All / Favorites / Folders / Archived / Trash)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                listOf(
                    NotesFilterTab.ALL to R.string.notes_tab_all,
                    NotesFilterTab.FAVORITES to R.string.notes_tab_favorites,
                    NotesFilterTab.FOLDERS to R.string.notes_tab_folders,
                    NotesFilterTab.ARCHIVED to R.string.notes_tab_archived,
                    NotesFilterTab.TRASH to R.string.notes_tab_trash,
                ).forEach { (tab, labelRes) ->
                    val selected = activeTab == tab
                    Column(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable {
                                activeTab = tab
                                if (tab != NotesFilterTab.FOLDERS) selectedFolderId = null
                            }
                            .padding(vertical = 8.dp)
                            .testTag("notes_tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) palette.textPrimary else palette.textMuted,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .height(2.5.dp)
                                .width(22.dp)
                                .clip(RoundedCornerShape(TasheelRadius.pill))
                                .background(if (selected) palette.violet else palette.background),
                        )
                    }
                }
            }
            HorizontalDivider(color = palette.border, thickness = 1.dp)

            // Optional Folder Sub-bar
            if (activeTab == NotesFilterTab.FOLDERS) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FolderPill(
                        label = stringResource(R.string.notes_tab_all),
                        selected = selectedFolderId == null,
                        onClick = { selectedFolderId = null },
                    )
                    folders.forEach { folder ->
                        FolderPill(
                            label = folder.name,
                            selected = selectedFolderId == folder.id,
                            onClick = { selectedFolderId = folder.id },
                            onDelete = {
                                if (selectedFolderId == folder.id) selectedFolderId = null
                                onDeleteFolder(folder.id)
                            },
                        )
                    }
                    TextButton(onClick = { showNewFolderDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.textPrimary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.notes_new_folder), color = palette.textPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                }
                HorizontalDivider(color = palette.border, thickness = 1.dp)
            }

            // C. Recent Documents — clean monochrome rows with hairline dividers
            if (displayedNotes.isEmpty()) {
                QuietEmptyState(
                    icon = if (activeTab == NotesFilterTab.TRASH) Icons.Rounded.DeleteOutline else Icons.Rounded.Description,
                    title = when (activeTab) {
                        NotesFilterTab.TRASH -> stringResource(R.string.notes_empty_trash)
                        NotesFilterTab.ARCHIVED -> stringResource(R.string.notes_empty_archived)
                        NotesFilterTab.FAVORITES -> stringResource(R.string.notes_empty_favorites)
                        else -> stringResource(R.string.empty_notes_title)
                    },
                    subtitle = if (query.isNotBlank()) stringResource(R.string.notes_no_search_matches) else stringResource(R.string.home_subtitle),
                    ctaLabel = if (activeTab == NotesFilterTab.ALL && query.isBlank()) stringResource(R.string.action_add_note) else null,
                    onAction = if (activeTab == NotesFilterTab.ALL && query.isBlank()) ({ onCreateNote(selectedFolderId, false) }) else null,
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 128.dp)) {
                    itemsIndexed(displayedNotes, key = { _, n -> n.id }) { idx, note ->
                        NoteDocumentRow(
                            note = note,
                            folderName = folders.firstOrNull { it.id == note.folderId }?.name,
                            isTrashTab = activeTab == NotesFilterTab.TRASH,
                            dateLabel = dateFmt.format(Date(if (sortMode == NotesSortMode.CREATED) note.createdAtMs else (note.trashedAtMs ?: note.updatedAtMs))),
                            onOpen = { if (activeTab != NotesFilterTab.TRASH) onOpenNote(note.id) },
                            onToggleFavorite = { onToggleFavorite(note.id, !note.favorite) },
                            onTogglePinned = { onTogglePinned(note.id, !note.pinned) },
                            onArchiveToggle = { onSetArchived(note.id, !note.archived) },
                            onMoveToFolder = { moveDialogNote = note },
                            onTrash = { onMoveToTrash(note.id) },
                            onRestore = { onRestoreNote(note.id) },
                            onDeletePermanently = { onDeletePermanently(note.id) },
                        )
                        if (idx < displayedNotes.lastIndex) {
                            HorizontalDivider(color = palette.border, thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCreateChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    accentViolet: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(TasheelRadius.card))
            .background(if (accentViolet) palette.violetSoft else palette.surfaceSecondary)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = if (accentViolet) palette.violetStrong else palette.textPrimary,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = if (accentViolet) palette.violetStrong else palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FolderPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val palette = TasheelThemeTokens.palette
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(TasheelRadius.pill))
            .background(if (selected) palette.accent else palette.surfaceSecondary)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) palette.onAccent else palette.textPrimary,
            maxLines = 1,
        )
        if (onDelete != null && selected) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_delete),
                tint = palette.onAccent,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(16.dp)
                    .clickable(onClick = onDelete),
            )
        }
    }
}

@Composable
private fun NoteDocumentRow(
    note: NoteEntity,
    folderName: String?,
    isTrashTab: Boolean,
    dateLabel: String,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePinned: () -> Unit,
    onArchiveToggle: () -> Unit,
    onMoveToFolder: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeletePermanently: () -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 13.dp)
            .testTag("note_card_${note.id}"),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (note.pinned && !isTrashTab) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(13.dp), tint = palette.textSecondary)
                }
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (note.favorite) {
                    Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(13.dp), tint = palette.textPrimary)
                }
            }
            if (note.previewText.isNotBlank()) {
                Text(
                    text = note.previewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val metaParts = buildList {
                add(dateLabel)
                if (!folderName.isNullOrBlank()) add(folderName)
                if (note.usesPlusFeatures) add("Plus")
            }
            Text(
                text = metaParts.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isTrashTab) {
            IconButton(onClick = onRestore) {
                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = stringResource(R.string.notes_restore), tint = palette.textPrimary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onDeletePermanently) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.notes_delete_forever), tint = palette.textSecondary, modifier = Modifier.size(20.dp))
            }
        } else {
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.nav_more), tint = palette.textSecondary, modifier = Modifier.size(20.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(if (note.favorite) stringResource(R.string.notes_unfavorite) else stringResource(R.string.notes_favorite)) },
                        leadingIcon = { Icon(if (note.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, contentDescription = null) },
                        onClick = { menuOpen = false; onToggleFavorite() },
                    )
                    DropdownMenuItem(
                        text = { Text(if (note.pinned) stringResource(R.string.notes_unpin) else stringResource(R.string.notes_pin)) },
                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                        onClick = { menuOpen = false; onTogglePinned() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.notes_move_to_folder)) },
                        leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                        onClick = { menuOpen = false; onMoveToFolder() },
                    )
                    DropdownMenuItem(
                        text = { Text(if (note.archived) stringResource(R.string.notes_unarchive) else stringResource(R.string.notes_archive)) },
                        leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                        onClick = { menuOpen = false; onArchiveToggle() },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.notes_move_to_trash)) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                        onClick = { menuOpen = false; onTrash() },
                    )
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entitlement.PlusFeature
import com.example.data.model.AppLanguage
import com.example.data.notes.BuiltInNoteTemplates
import com.example.ui.components.LogoVariant
import com.example.ui.components.SegmentedPillControl
import com.example.ui.components.TasheelLogoMark
import com.example.ui.components.VioletAccentBadge
import com.example.ui.state.TasheelAppViewModel
import com.example.ui.theme.QuietDarkPalette
import com.example.ui.theme.TasheelMotion
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens
import kotlinx.coroutines.launch

enum class WorkspaceDest {
    TODAY, TASKS, NOTES, FOCUS, GOALS, PROGRESS, AI, INBOX, SEARCH, PROFILE, SETTINGS, HELP, ABOUT
}

@Composable
fun TasheelWorkspaceShell(
    viewModel: TasheelAppViewModel,
    displayName: String,
    email: String,
    language: AppLanguage,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onExitGuest: () -> Unit,
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val subtasks by viewModel.subtasks.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()
    val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val trashedNotes by viewModel.trashedNotes.collectAsStateWithLifecycle()
    val noteFolders by viewModel.noteFolders.collectAsStateWithLifecycle()
    val noteTemplates by viewModel.noteTemplates.collectAsStateWithLifecycle()
    val inboxItems by viewModel.inboxItems.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val entitlement by viewModel.entitlement.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val analytics by viewModel.analytics.collectAsStateWithLifecycle()
    val dailyPlan by viewModel.dailyPlan.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val focusState by viewModel.focusState.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    val aiConversations by viewModel.aiConversations.collectAsStateWithLifecycle()
    val activeConvId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val aiMessages by viewModel.activeAiMessages.collectAsStateWithLifecycle()
    val aiBusy by viewModel.aiBusy.collectAsStateWithLifecycle()
    val pendingAiAction by viewModel.pendingAiAction.collectAsStateWithLifecycle()

    val isArabic = language == AppLanguage.ARABIC
    val mergedTemplates = remember(noteTemplates, isArabic) {
        BuiltInNoteTemplates.all(isArabic = isArabic) + noteTemplates
    }

    var currentDest by remember { mutableStateOf(WorkspaceDest.TODAY) }
    var editingNoteId by remember { mutableStateOf<String?>(null) }
    var editingNoteOpenAi by remember { mutableStateOf(false) }
    var plusDialogRequest by remember { mutableStateOf<Pair<PlusFeature, String?>?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val palette = TasheelThemeTokens.palette
    val reducedMotion = TasheelThemeTokens.reducedMotion
    val inboxCount = remember(inboxItems) { inboxItems.count { !it.processed } }

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    plusDialogRequest?.let { (feature, customReason) ->
        PlusUpgradeDialog(
            feature = feature,
            isArabic = isArabic,
            customReason = customReason,
            onDismiss = { plusDialogRequest = null },
            onOpenSubscriptionSettings = {
                editingNoteId = null
                editingNoteOpenAi = false
                currentDest = WorkspaceDest.SETTINGS
            },
            onRestorePurchases = viewModel::restorePurchases,
        )
    }

    val activeNoteId = editingNoteId
    if (activeNoteId != null) {
        NoteBlockEditorScreen(
            noteId = activeNoteId,
            initialOpenAi = editingNoteOpenAi,
            repository = viewModel.repository,
            entitlement = entitlement,
            analytics = analytics,
            isArabic = isArabic,
            onSave = { id, title, category, pinned, archived, blocks, favorite, docType, styleJson ->
                viewModel.saveNote(
                    noteId = id,
                    title = title,
                    category = category,
                    pinned = pinned,
                    archived = archived,
                    blocks = blocks,
                    favorite = favorite,
                    docType = docType,
                    styleJson = styleJson,
                )
            },
            onSaveAsTemplate = viewModel::saveNoteAsTemplate,
            onRunAi = viewModel::runNoteAiRequest,
            onRequirePlus = { feature, reason -> plusDialogRequest = feature to reason },
            onShowMessage = viewModel::showBanner,
            onBack = {
                editingNoteId = null
                editingNoteOpenAi = false
            },
        )
        return
    }

    // Back closes drawer first, then navigates back to Today
    if (drawerState.isOpen) {
        BackHandler {
            scope.launch { drawerState.close() }
        }
    } else if (currentDest != WorkspaceDest.TODAY) {
        BackHandler { currentDest = WorkspaceDest.TODAY }
    }

    // STRICT: Exactly 4 primary destinations in floating glass bottom capsule
    val pillNavItems = remember {
        listOf(
            Triple(WorkspaceDest.TODAY, R.string.nav_today, Icons.Rounded.Today),
            Triple(WorkspaceDest.GOALS, R.string.nav_goals, Icons.Rounded.Flag),
            Triple(WorkspaceDest.FOCUS, R.string.nav_focus, Icons.Rounded.Timer),
            Triple(WorkspaceDest.PROGRESS, R.string.nav_progress, Icons.Rounded.BarChart),
        )
    }

    val navigateTo: (WorkspaceDest) -> Unit = { dest ->
        currentDest = dest
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        val useSidebar = maxWidth >= 600.dp
        val openMenuAction: (() -> Unit)? = if (useSidebar) null else ({
            scope.launch { drawerState.open() }
        })

        val showFloatingPill = !useSidebar && currentDest in listOf(
            WorkspaceDest.TODAY,
            WorkspaceDest.GOALS,
            WorkspaceDest.FOCUS,
            WorkspaceDest.PROGRESS,
        )

        val mainContent: @Composable () -> Unit = {
            Scaffold(
                containerColor = palette.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (showFloatingPill) 92.dp else 16.dp),
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useSidebar) {
                            TasheelSidebarContent(
                                currentDest = currentDest,
                                inboxCount = inboxCount,
                                displayName = displayName,
                                email = email,
                                isGuestMode = viewModel.isGuestMode,
                                themeMode = themeMode,
                                includePrimaryTabs = true,
                                onThemeModeChange = onThemeModeChange,
                                onNavigate = navigateTo,
                                onClose = null,
                                modifier = Modifier
                                    .width(268.dp)
                                    .fillMaxHeight(),
                            )
                            VerticalDivider(color = palette.border, thickness = 1.dp)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(palette.background),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            AnimatedContent(
                                modifier = Modifier
                                    .then(if (useSidebar) Modifier.widthIn(max = 880.dp) else Modifier)
                                    .fillMaxSize(),
                                targetState = currentDest,
                                transitionSpec = {
                                    if (reducedMotion) {
                                        fadeIn(TasheelMotion.microSpec(true)) togetherWith fadeOut(TasheelMotion.microSpec(true))
                                    } else {
                                        (fadeIn(TasheelMotion.screenSpec(false)) + slideInVertically(
                                            animationSpec = TasheelMotion.screenSpec(false),
                                            initialOffsetY = { (it * 0.03f).toInt() },
                                        )) togetherWith fadeOut(TasheelMotion.microSpec(false))
                                    }
                                },
                                label = "workspace_content",
                            ) { dest ->
                                when (dest) {
                                    WorkspaceDest.TODAY -> TodayDashboardScreen(
                                        displayName = displayName,
                                        isGuestMode = viewModel.isGuestMode,
                                        pendingSyncCount = pendingSyncCount,
                                        tasks = tasks,
                                        goals = goals,
                                        notes = notes,
                                        analytics = analytics,
                                        onToggleTask = viewModel::toggleTask,
                                        onOpenTasks = { navigateTo(WorkspaceDest.TASKS) },
                                        onOpenGoals = { navigateTo(WorkspaceDest.GOALS) },
                                        onOpenFocus = { navigateTo(WorkspaceDest.FOCUS) },
                                        onOpenNotes = { navigateTo(WorkspaceDest.NOTES) },
                                        onOpenNoteById = { id -> editingNoteId = id },
                                        onOpenAi = { navigateTo(WorkspaceDest.AI) },
                                        onOpenInbox = { navigateTo(WorkspaceDest.INBOX) },
                                        onOpenSearch = { navigateTo(WorkspaceDest.SEARCH) },
                                        onOpenProgress = { navigateTo(WorkspaceDest.PROGRESS) },
                                        onOpenProfile = { navigateTo(WorkspaceDest.PROFILE) },
                                        onSyncNow = { viewModel.triggerSync(silent = false) },
                                        onOpenMenu = openMenuAction,
                                    )

                                    WorkspaceDest.TASKS -> TasksScreen(
                                        tasks = tasks,
                                        subtasks = subtasks,
                                        goals = goals,
                                        onCreateTask = viewModel::createTask,
                                        onUpdateTask = viewModel::updateTask,
                                        onToggleTask = viewModel::toggleTask,
                                        onArchiveTask = viewModel::archiveTask,
                                        onDeleteTask = viewModel::deleteTask,
                                        onAddSubtask = viewModel::addSubtask,
                                        onToggleSubtask = viewModel::toggleSubtask,
                                        onDeleteSubtask = viewModel::deleteSubtask,
                                        onOpenMenu = openMenuAction,
                                    )

                                    WorkspaceDest.NOTES -> NotesListScreen(
                                        notes = notes,
                                        trashedNotes = trashedNotes,
                                        folders = noteFolders,
                                        templates = mergedTemplates,
                                        isPlusActive = entitlement.isPlusActive,
                                        isArabic = isArabic,
                                        onFullTextSearch = viewModel.repository::searchNotesFullText,
                                        onCreateNote = { folderId, startWithAi ->
                                            scope.launch {
                                                val created = viewModel.createNoteForEditor(
                                                    title = if (isArabic) "بدون عنوان" else "Untitled",
                                                    folderId = folderId,
                                                )
                                                editingNoteOpenAi = startWithAi
                                                editingNoteId = created.id
                                            }
                                        },
                                        onCreateFromTemplate = { template, folderId ->
                                            if (template.isPlus && !entitlement.isPlusActive) {
                                                plusDialogRequest = PlusFeature.ADVANCED_TEMPLATES to null
                                            } else {
                                                scope.launch {
                                                    val created = viewModel.createNoteFromTemplate(template, folderId)
                                                    if (created != null) {
                                                        editingNoteOpenAi = false
                                                        editingNoteId = created.id
                                                    } else {
                                                        plusDialogRequest = PlusFeature.ADVANCED_TEMPLATES to null
                                                    }
                                                }
                                            }
                                        },
                                        onDeleteUserTemplate = viewModel::deleteUserTemplate,
                                        onOpenNote = { id ->
                                            editingNoteOpenAi = false
                                            editingNoteId = id
                                        },
                                        onToggleFavorite = viewModel::toggleNoteFavorite,
                                        onTogglePinned = viewModel::toggleNotePinned,
                                        onSetArchived = viewModel::setNoteArchived,
                                        onMoveToFolder = viewModel::moveNoteToFolder,
                                        onMoveToTrash = viewModel::deleteNote,
                                        onRestoreNote = viewModel::restoreNote,
                                        onDeletePermanently = viewModel::deleteNotePermanently,
                                        onCreateFolder = viewModel::createNoteFolder,
                                        onDeleteFolder = viewModel::deleteNoteFolder,
                                        onOpenMenu = openMenuAction,
                                    )

                                    WorkspaceDest.FOCUS -> FocusScreen(
                                        focusState = focusState,
                                        prefs = prefs,
                                        sessions = focusSessions,
                                        tasks = tasks,
                                        goals = goals,
                                        onSelectMode = viewModel::selectFocusMode,
                                        onSetDurations = viewModel::setFocusDurations,
                                        onLinkTarget = viewModel::linkFocusTarget,
                                        onStartOrResume = viewModel::startOrResumeFocus,
                                        onPause = viewModel::pauseFocus,
                                        onFinish = { viewModel.finishFocusSession(reachedTarget = false) },
                                        onOpenMenu = openMenuAction,
                                    )

                                    WorkspaceDest.GOALS -> GoalsScreen(
                                        goals = goals,
                                        milestones = milestones,
                                        tasks = tasks,
                                        onCreateGoal = viewModel::createGoal,
                                        onUpdateGoalProgress = viewModel::updateGoalProgress,
                                        onAddMilestone = viewModel::addMilestone,
                                        onToggleMilestone = viewModel::toggleMilestone,
                                        onDeleteMilestone = viewModel::deleteMilestone,
                                        onDeleteGoal = viewModel::deleteGoal,
                                        onOpenMenu = openMenuAction,
                                    )

                                    WorkspaceDest.PROGRESS -> ProgressAndReviewScreen(
                                        analytics = analytics,
                                        dailyPlan = dailyPlan,
                                        onGeneratePlan = viewModel::generateDailyPlan,
                                        onApplyPlan = viewModel::applyDailyPlan,
                                        onOpenMenu = openMenuAction,
                                    )

                                    WorkspaceDest.AI -> AiAssistantScreen(
                                        prefs = prefs,
                                        keyStore = viewModel.aiKeyStore,
                                        conversations = aiConversations,
                                        activeConversationId = activeConvId,
                                        messages = aiMessages,
                                        busy = aiBusy,
                                        pendingAction = pendingAiAction,
                                        onSelectConversation = viewModel::selectConversation,
                                        onNewConversation = viewModel::startNewConversation,
                                        onSendMessage = viewModel::sendAiMessage,
                                        onCancelRequest = viewModel::cancelAiRequest,
                                        onConfirmAction = viewModel::confirmPendingAiAction,
                                        onRejectAction = viewModel::rejectPendingAiAction,
                                        onSaveProviderSettings = viewModel::saveAiProviderSettings,
                                        onDeleteApiKey = viewModel::deleteProviderApiKey,
                                        onOpenMenu = openMenuAction,
                                    )

                                    WorkspaceDest.INBOX -> InboxScreen(
                                        items = inboxItems,
                                        onCapture = viewModel::captureInbox,
                                        onConvertToTask = viewModel::convertInboxToTask,
                                        onConvertToNote = { item ->
                                            viewModel.convertInboxToNote(item) { noteId ->
                                                editingNoteId = noteId
                                            }
                                        },
                                        onDelete = viewModel::deleteInboxItem,
                                        onOpenMenu = openMenuAction,
                                    )

                                    WorkspaceDest.SEARCH -> GlobalSearchScreen(
                                        results = searchResults,
                                        onQueryChange = viewModel::performGlobalSearch,
                                        onResultClick = { r ->
                                            when (r.type) {
                                                "task", "subtask" -> navigateTo(WorkspaceDest.TASKS)
                                                "goal" -> navigateTo(WorkspaceDest.GOALS)
                                                "note" -> editingNoteId = r.id
                                            }
                                        },
                                        onOpenMenu = openMenuAction,
                                    )

                                    WorkspaceDest.PROFILE -> ProfileScreen(
                                        displayName = displayName,
                                        email = email,
                                        isGuestMode = viewModel.isGuestMode,
                                        language = language,
                                        themeMode = themeMode,
                                        entitlement = entitlement,
                                        onOpenSettings = { navigateTo(WorkspaceDest.SETTINGS) },
                                        onToggleLanguage = onToggleLanguage,
                                        onThemeModeChange = onThemeModeChange,
                                        onSignOut = if (viewModel.isGuestMode) onExitGuest else onSignOut,
                                        onClearGuestData = viewModel::clearAllLocalGuestData,
                                        onDeleteAccount = onDeleteAccount,
                                        onOpenMenu = openMenuAction,
                                    )

                                    WorkspaceDest.SETTINGS -> SettingsHubScreen(
                                        displayName = displayName,
                                        email = email,
                                        isGuestMode = viewModel.isGuestMode,
                                        language = language,
                                        themeMode = themeMode,
                                        entitlement = entitlement,
                                        pendingSyncCount = pendingSyncCount,
                                        onThemeModeChange = onThemeModeChange,
                                        onToggleLanguage = onToggleLanguage,
                                        onOpenProfile = { navigateTo(WorkspaceDest.PROFILE) },
                                        onOpenAiSettings = { navigateTo(WorkspaceDest.AI) },
                                        onSyncNow = { viewModel.triggerSync(silent = false) },
                                        onExportJson = viewModel::exportBackupJson,
                                        onImportJson = viewModel::importBackupJson,
                                        onRedeemDebugCode = viewModel::redeemDebugCode,
                                        onResetToFree = viewModel::resetSubscriptionToFree,
                                        onOpenPrivacy = onOpenPrivacy,
                                        onReplayOnboarding = onReplayOnboarding,
                                        onSignOut = if (viewModel.isGuestMode) onExitGuest else onSignOut,
                                        onClearGuestData = viewModel::clearAllLocalGuestData,
                                        onDeleteAccount = onDeleteAccount,
                                        onOpenMenu = openMenuAction,
                                    )

                                    WorkspaceDest.HELP -> HelpSupportScreen(
                                        onBack = { navigateTo(WorkspaceDest.TODAY) },
                                        onOpenPrivacy = onOpenPrivacy,
                                        onOpenMenu = openMenuAction,
                                    )

                                    WorkspaceDest.ABOUT -> AboutTasheelScreen(
                                        onBack = { navigateTo(WorkspaceDest.TODAY) },
                                        onOpenPrivacy = onOpenPrivacy,
                                        onOpenMenu = openMenuAction,
                                    )
                                }
                            }
                        }
                    }

                    // Floating Frosted Glass Capsule Bottom Navigation — STRICTLY 4 items
                    if (showFloatingPill) {
                        FloatingGlassNavPill(
                            items = pillNavItems,
                            selectedDest = currentDest,
                            onSelect = navigateTo,
                            forceDarkGlass = currentDest == WorkspaceDest.FOCUS,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = TasheelSpacing.floatingPillBottomPadding,
                                ),
                        )
                    }
                }
            }
        }

        if (useSidebar) {
            mainContent()
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = Color.Black.copy(alpha = if (palette.isDark) 0.56f else 0.30f),
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = Color.Transparent,
                        drawerTonalElevation = 0.dp,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier
                            .widthIn(max = 312.dp)
                            .fillMaxHeight()
                            .padding(top = 8.dp, bottom = 8.dp, start = 8.dp),
                    ) {
                        val drawerShape = RoundedCornerShape(TasheelRadius.panel)
                        val drawerBorder = Brush.verticalGradient(
                            colors = listOf(palette.glassBorder, palette.border),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .shadow(
                                    elevation = 20.dp,
                                    shape = drawerShape,
                                    ambientColor = palette.glassShadow,
                                    spotColor = palette.glassShadow,
                                )
                                .clip(drawerShape)
                                .background(palette.glassFillStrong)
                                .border(1.dp, drawerBorder, drawerShape)
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                        ) {
                            TasheelSidebarContent(
                                currentDest = currentDest,
                                inboxCount = inboxCount,
                                displayName = displayName,
                                email = email,
                                isGuestMode = viewModel.isGuestMode,
                                themeMode = themeMode,
                                includePrimaryTabs = false,
                                onThemeModeChange = onThemeModeChange,
                                onNavigate = navigateTo,
                                onClose = { scope.launch { drawerState.close() } },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                },
                content = mainContent,
            )
        }
    }
}

@Composable
private fun FloatingGlassNavPill(
    items: List<Triple<WorkspaceDest, Int, ImageVector>>,
    selectedDest: WorkspaceDest,
    onSelect: (WorkspaceDest) -> Unit,
    forceDarkGlass: Boolean,
    modifier: Modifier = Modifier,
) {
    val activePalette = if (forceDarkGlass) QuietDarkPalette else TasheelThemeTokens.palette
    val reducedMotion = TasheelThemeTokens.reducedMotion
    val pillShape = RoundedCornerShape(TasheelRadius.pill)
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            activePalette.glassBorder,
            activePalette.pillBorder,
        ),
    )

    Box(
        modifier = modifier
            .widthIn(max = 368.dp)
            .fillMaxWidth()
            .shadow(
                elevation = if (activePalette.isDark) 20.dp else 14.dp,
                shape = pillShape,
                ambientColor = activePalette.glassShadow,
                spotColor = activePalette.glassShadow,
            )
            .clip(pillShape)
            .background(activePalette.pillBackground)
            .border(1.dp, borderBrush, pillShape)
            .testTag("floating_nav_pill"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items.forEach { (dest, labelRes, icon) ->
                val selected = selectedDest == dest
                val label = stringResource(labelRes)
                val bg by animateColorAsState(
                    targetValue = if (selected) activePalette.pillActiveBackground else Color.Transparent,
                    animationSpec = TasheelMotion.standardSpec(reducedMotion),
                    label = "pill_bg_${dest.name}",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) activePalette.pillActiveContent else activePalette.pillInactiveContent,
                    animationSpec = TasheelMotion.shortSpec(reducedMotion),
                    label = "pill_fg_${dest.name}",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(pillShape)
                        .background(bg)
                        .clickable(role = Role.Tab) { onSelect(dest) }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .semantics {
                            contentDescription = label
                            this.selected = selected
                        }
                        .testTag("nav_${dest.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TasheelSidebarContent(
    currentDest: WorkspaceDest,
    inboxCount: Int,
    displayName: String,
    email: String,
    isGuestMode: Boolean,
    themeMode: String,
    includePrimaryTabs: Boolean,
    onThemeModeChange: (String) -> Unit,
    onNavigate: (WorkspaceDest) -> Unit,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    val initialLetter = displayName.trim().firstOrNull()?.uppercase() ?: "T"

    val primaryItems = listOf(
        Triple(WorkspaceDest.TODAY, R.string.nav_today, Icons.Rounded.Today),
        Triple(WorkspaceDest.GOALS, R.string.nav_goals, Icons.Rounded.Flag),
        Triple(WorkspaceDest.FOCUS, R.string.nav_focus, Icons.Rounded.Timer),
        Triple(WorkspaceDest.PROGRESS, R.string.nav_progress, Icons.Rounded.BarChart),
    )

    val workspaceItems = listOf(
        Triple(WorkspaceDest.NOTES, R.string.nav_notes, Icons.Rounded.Description),
        Triple(WorkspaceDest.AI, R.string.nav_ai, Icons.Rounded.AutoAwesome),
        Triple(WorkspaceDest.TASKS, R.string.nav_tasks, Icons.Rounded.CheckCircle),
        Triple(WorkspaceDest.INBOX, R.string.nav_inbox, Icons.Rounded.Inbox),
        Triple(WorkspaceDest.SEARCH, R.string.cd_search, Icons.Rounded.Search),
    )

    val accountItems = listOf(
        Triple(WorkspaceDest.PROFILE, R.string.nav_profile, Icons.Rounded.Person),
        Triple(WorkspaceDest.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings),
        Triple(WorkspaceDest.HELP, R.string.nav_help_support, Icons.AutoMirrored.Rounded.HelpOutline),
        Triple(WorkspaceDest.ABOUT, R.string.nav_about, Icons.Rounded.Info),
    )

    Column(
        modifier = modifier
            .then(if (onClose == null) Modifier.background(palette.surfaceSecondary) else Modifier)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .testTag("tasheel_sidebar"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Brand Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TasheelLogoMark(
                    size = 36.dp,
                    variant = if (palette.isDark) LogoVariant.LIGHT_BADGE else LogoVariant.DARK_BADGE,
                )
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.brand_tagline),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (onClose != null) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("drawer_close_button")) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = palette.textSecondary,
                    )
                }
            }
        }

        // User Profile Card
        Surface(
            onClick = { onNavigate(WorkspaceDest.PROFILE) },
            shape = RoundedCornerShape(TasheelRadius.card),
            color = palette.surfaceSecondary.copy(alpha = if (palette.isDark) 0.72f else 0.90f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceElevated)
                        .border(1.5.dp, palette.violet.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initialLetter,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = displayName.ifBlank { stringResource(R.string.app_name) },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isGuestMode) {
                        Text(
                            text = stringResource(R.string.guest_mode_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.violetStrong,
                            maxLines = 1,
                        )
                    } else if (email.isNotBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (includePrimaryTabs) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                primaryItems.forEach { (dest, labelRes, icon) ->
                    SidebarNavRow(
                        icon = icon,
                        label = stringResource(labelRes),
                        selected = currentDest == dest,
                        badge = null,
                        onClick = { onNavigate(dest) },
                        testTag = "nav_${dest.name.lowercase()}",
                    )
                }
            }
            HorizontalDivider(color = palette.border, thickness = 1.dp)
        }

        // Workspace Links
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SidebarSectionLabel(stringResource(R.string.sidebar_section_workspace))
            workspaceItems.forEach { (dest, labelRes, icon) ->
                SidebarNavRow(
                    icon = icon,
                    label = stringResource(labelRes),
                    selected = currentDest == dest,
                    badge = if (dest == WorkspaceDest.INBOX && inboxCount > 0) inboxCount.toString() else null,
                    highlightViolet = dest == WorkspaceDest.AI,
                    onClick = { onNavigate(dest) },
                    testTag = "sidebar_${dest.name.lowercase()}",
                )
            }
        }

        HorizontalDivider(color = palette.border, thickness = 1.dp)

        // Account & App Links
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SidebarSectionLabel(stringResource(R.string.sidebar_section_account))
            accountItems.forEach { (dest, labelRes, icon) ->
                SidebarNavRow(
                    icon = icon,
                    label = stringResource(labelRes),
                    selected = currentDest == dest,
                    badge = null,
                    onClick = { onNavigate(dest) },
                    testTag = "sidebar_${dest.name.lowercase()}",
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Inline Theme Switcher Shortcut
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SidebarSectionLabel(stringResource(R.string.sidebar_theme_shortcut))
            SegmentedPillControl(
                options = listOf(
                    "light" to stringResource(R.string.theme_light),
                    "dark" to stringResource(R.string.theme_dark),
                    "system" to stringResource(R.string.theme_system),
                ),
                selected = themeMode,
                onSelect = onThemeModeChange,
            )
        }
    }
}

@Composable
private fun SidebarSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = TasheelThemeTokens.palette.textMuted,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

@Composable
private fun SidebarNavRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badge: String?,
    highlightViolet: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = TasheelThemeTokens.palette
    val bg = when {
        selected -> palette.violetSoft
        else -> Color.Transparent
    }
    val iconTint = when {
        selected -> palette.violetStrong
        highlightViolet -> palette.violet
        else -> palette.textSecondary
    }
    val textColor = if (selected) palette.textPrimary else palette.textPrimary.copy(alpha = 0.88f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(TasheelRadius.control))
            .background(bg)
            .then(
                if (selected) Modifier.border(1.dp, palette.violet.copy(alpha = 0.22f), RoundedCornerShape(TasheelRadius.control)) else Modifier,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (badge != null) {
            VioletAccentBadge(text = badge)
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.entitlement.EntitlementState
import com.example.data.model.AppLanguage
import com.example.ui.components.QuietSectionHeader
import com.example.ui.components.QuietSettingsRow
import com.example.ui.components.QuietSurfaceBlock
import com.example.ui.components.SegmentedPillControl
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens
import kotlinx.coroutines.launch

@Composable
fun SettingsHubScreen(
    displayName: String,
    email: String,
    isGuestMode: Boolean,
    language: AppLanguage,
    themeMode: String,
    entitlement: EntitlementState,
    pendingSyncCount: Int,
    onThemeModeChange: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onSyncNow: () -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onRedeemDebugCode: (String) -> Unit,
    onResetToFree: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onSignOut: () -> Unit,
    onClearGuestData: () -> Unit,
    onDeleteAccount: () -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showPlusDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var devCodeInput by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let(onImportJson)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .testTag("settings_hub_screen"),
        contentPadding = PaddingValues(
            start = TasheelSpacing.screenPadding,
            end = TasheelSpacing.screenPadding,
            top = 12.dp,
            bottom = TasheelSpacing.floatingPillContentClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(TasheelSpacing.sectionGap),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onOpenMenu != null) {
                    IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("settings_menu_button")) {
                        Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.cd_open_menu), tint = palette.textPrimary)
                    }
                }
                Text(
                    text = stringResource(R.string.nav_settings),
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.textPrimary,
                )
            }
        }

        // Account
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.settings_account_section))
                QuietSurfaceBlock(padding = PaddingValues(0.dp)) {
                    QuietSettingsRow(
                        icon = Icons.Rounded.Person,
                        title = displayName.ifBlank { stringResource(R.string.app_name) },
                        subtitle = if (isGuestMode) stringResource(R.string.storage_local_only) else email.ifBlank { stringResource(R.string.settings_cloud_sync_pending_fmt, pendingSyncCount) },
                        onClick = onOpenProfile,
                        showDivider = false,
                    )
                }
            }
        }

        // Appearance (Light Default / Dark / System)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.appearance_title))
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

        // General Preferences
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.profile_preferences_section))
                QuietSurfaceBlock(padding = PaddingValues(0.dp)) {
                    Column {
                        QuietSettingsRow(
                            icon = Icons.Rounded.Language,
                            title = stringResource(R.string.settings_language_label),
                            subtitle = if (language == AppLanguage.ARABIC) "العربية" else "English",
                            onClick = onToggleLanguage,
                        )
                        QuietSettingsRow(
                            icon = Icons.Rounded.NotificationsNone,
                            title = stringResource(R.string.settings_notifications_title),
                            subtitle = stringResource(R.string.settings_notifications_subtitle),
                            onClick = {},
                            trailing = {},
                        )
                        QuietSettingsRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.settings_ai_providers_title),
                            subtitle = stringResource(R.string.settings_ai_providers_subtitle),
                            onClick = onOpenAiSettings,
                            showDivider = false,
                        )
                    }
                }
            }
        }

        // Subscription
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.profile_plan_label))
                QuietSurfaceBlock(padding = PaddingValues(0.dp)) {
                    QuietSettingsRow(
                        icon = Icons.Rounded.WorkspacePremium,
                        title = if (entitlement.isPlusActive) stringResource(R.string.plan_plus_active) else stringResource(R.string.plan_free_active),
                        subtitle = stringResource(R.string.plus_billing_honest_notice),
                        onClick = { showPlusDialog = true },
                        showDivider = false,
                    )
                }
            }
        }

        // Sync & Backup
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.settings_backup_section))
                QuietSurfaceBlock(padding = PaddingValues(0.dp)) {
                    Column {
                        if (!isGuestMode) {
                            QuietSettingsRow(
                                icon = Icons.Rounded.Sync,
                                title = stringResource(R.string.action_sync_now),
                                subtitle = stringResource(R.string.settings_pending_fmt, pendingSyncCount),
                                onClick = onSyncNow,
                            )
                        }
                        QuietSettingsRow(
                            icon = Icons.Rounded.Download,
                            title = stringResource(R.string.action_export_backup),
                            onClick = { exportLauncher.launch("tasheel_backup.json") },
                        )
                        QuietSettingsRow(
                            icon = Icons.Rounded.Upload,
                            title = stringResource(R.string.action_import_backup),
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            showDivider = false,
                        )
                    }
                }
            }
        }

        // Data & Privacy + About
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.settings_data_privacy_section))
                QuietSurfaceBlock(padding = PaddingValues(0.dp)) {
                    Column {
                        QuietSettingsRow(
                            icon = Icons.Rounded.Policy,
                            title = stringResource(R.string.privacy_policy_title),
                            onClick = onOpenPrivacy,
                        )
                        QuietSettingsRow(
                            icon = Icons.Rounded.Replay,
                            title = stringResource(R.string.action_replay_onboarding),
                            onClick = onReplayOnboarding,
                        )
                        QuietSettingsRow(
                            icon = Icons.Rounded.Info,
                            title = stringResource(R.string.about_tasheel),
                            subtitle = stringResource(R.string.about_version_label),
                            onClick = { showAboutDialog = true },
                            showDivider = false,
                        )
                    }
                }
            }
        }

        // Account Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.profile_account_section))
                QuietSurfaceBlock(padding = PaddingValues(0.dp)) {
                    Column {
                        QuietSettingsRow(
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            title = if (isGuestMode) stringResource(R.string.action_exit_guest) else stringResource(R.string.action_sign_out),
                            onClick = onSignOut,
                        )
                        QuietSettingsRow(
                            icon = Icons.Rounded.DeleteForever,
                            title = if (isGuestMode) stringResource(R.string.action_clear_guest_data) else stringResource(R.string.action_delete_account),
                            onClick = { showDeleteConfirm = true },
                            isDestructive = true,
                            showDivider = false,
                        )
                    }
                }
            }
        }
    }

    if (showPlusDialog) {
        AlertDialog(
            containerColor = palette.surface,
            shape = RoundedCornerShape(TasheelRadius.panel),
            onDismissRequest = { showPlusDialog = false },
            title = { Text(stringResource(R.string.plus_compare_title), color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.plus_free_summary), color = palette.textPrimary)
                    Text(stringResource(R.string.plus_paid_summary), color = palette.textPrimary)
                    Text(stringResource(R.string.plus_billing_honest_notice), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    if (BuildConfig.DEBUG) {
                        OutlinedTextField(
                            value = devCodeInput,
                            onValueChange = { devCodeInput = it },
                            label = { Text("Debug test code") },
                            singleLine = true,
                            shape = RoundedCornerShape(TasheelRadius.compact),
                            modifier = Modifier.fillMaxWidth().testTag("debug_code_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onRedeemDebugCode(devCodeInput)
                                    devCodeInput = ""
                                    showPlusDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                shape = RoundedCornerShape(TasheelRadius.compact),
                            ) { Text(stringResource(R.string.action_apply_priorities)) }
                            if (entitlement.isPlusActive) {
                                OutlinedButton(
                                    onClick = {
                                        onResetToFree()
                                        showPlusDialog = false
                                    },
                                    shape = RoundedCornerShape(TasheelRadius.compact),
                                ) { Text(stringResource(R.string.plan_free_active)) }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPlusDialog = false }) { Text(stringResource(R.string.action_close), color = palette.textPrimary) } },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            containerColor = palette.surface,
            shape = RoundedCornerShape(TasheelRadius.panel),
            onDismissRequest = { showAboutDialog = false },
            title = { Text(stringResource(R.string.about_tasheel), color = palette.textPrimary) },
            text = {
                Text(
                    text = stringResource(R.string.settings_about_dialog_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            },
            confirmButton = { TextButton(onClick = { showAboutDialog = false }) { Text(stringResource(R.string.action_close), color = palette.textPrimary) } },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            containerColor = palette.surface,
            shape = RoundedCornerShape(TasheelRadius.panel),
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isGuestMode) stringResource(R.string.action_clear_guest_data) else stringResource(R.string.action_delete_account), color = palette.textPrimary) },
            text = { Text(if (isGuestMode) stringResource(R.string.guest_clear_dialog_body) else stringResource(R.string.settings_delete_dialog_body), color = palette.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        if (isGuestMode) onClearGuestData() else onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.error, contentColor = palette.onAccent),
                    shape = RoundedCornerShape(TasheelRadius.compact),
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.action_cancel), color = palette.textSecondary) } },
        )
    }
}

package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entitlement.EntitlementState
import com.example.data.model.AppLanguage
import com.example.ui.components.QuietSectionHeader
import com.example.ui.components.QuietSettingsRow
import com.example.ui.components.QuietSurfaceBlock
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens

@Composable
fun ProfileScreen(
    displayName: String,
    email: String,
    isGuestMode: Boolean,
    language: AppLanguage,
    themeMode: String,
    entitlement: EntitlementState,
    onOpenSettings: () -> Unit,
    onToggleLanguage: () -> Unit,
    onThemeModeChange: (String) -> Unit,
    onSignOut: () -> Unit,
    onClearGuestData: () -> Unit,
    onDeleteAccount: () -> Unit,
    onOpenMenu: (() -> Unit)? = null,
) {
    val palette = TasheelThemeTokens.palette
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmClearGuest by remember { mutableStateOf(false) }

    val initialLetter = displayName.trim().firstOrNull()?.uppercase() ?: "T"
    val themeLabel = when (themeMode) {
        "light" -> stringResource(R.string.theme_light)
        "dark" -> stringResource(R.string.theme_dark)
        else -> stringResource(R.string.theme_system)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .testTag("profile_screen"),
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
                    IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("profile_menu_button")) {
                        Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.cd_open_menu), tint = palette.textPrimary)
                    }
                }
                Text(
                    text = stringResource(R.string.profile_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.textPrimary,
                )
            }
        }

        // Identity header block
        item {
            QuietSurfaceBlock(secondary = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated)
                            .border(2.dp, palette.violet.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initialLetter,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = displayName.ifBlank { stringResource(R.string.app_name) },
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = if (isGuestMode) {
                                stringResource(R.string.profile_provider_guest)
                            } else {
                                email.ifBlank { stringResource(R.string.profile_provider_google) }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            }
        }

        // Identity Details
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.settings_account_section))
                QuietSurfaceBlock(padding = PaddingValues(0.dp)) {
                    Column {
                        QuietSettingsRow(
                            icon = Icons.Rounded.MailOutline,
                            title = stringResource(R.string.profile_email_label),
                            subtitle = if (isGuestMode || email.isBlank()) "—" else email,
                            onClick = {},
                            trailing = {},
                        )
                        QuietSettingsRow(
                            icon = Icons.Rounded.VerifiedUser,
                            title = stringResource(R.string.profile_provider_label),
                            subtitle = if (isGuestMode) stringResource(R.string.profile_provider_guest) else stringResource(R.string.profile_provider_google),
                            onClick = {},
                            trailing = {},
                        )
                        QuietSettingsRow(
                            icon = Icons.Rounded.WorkspacePremium,
                            title = stringResource(R.string.profile_plan_label),
                            subtitle = if (entitlement.isPlusActive) "Tasheel Plus" else "Free",
                            onClick = onOpenSettings,
                            showDivider = false,
                        )
                    }
                }
            }
        }

        // Preferences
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
                            icon = Icons.Rounded.Contrast,
                            title = stringResource(R.string.appearance_title),
                            subtitle = themeLabel,
                            onClick = {
                                val next = when (themeMode) {
                                    "system" -> "light"
                                    "light" -> "dark"
                                    else -> "system"
                                }
                                onThemeModeChange(next)
                            },
                        )
                        QuietSettingsRow(
                            icon = Icons.Rounded.Settings,
                            title = stringResource(R.string.nav_settings),
                            subtitle = stringResource(R.string.more_settings_desc),
                            onClick = onOpenSettings,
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
                        if (isGuestMode) {
                            QuietSettingsRow(
                                icon = Icons.Rounded.DeleteForever,
                                title = stringResource(R.string.action_clear_guest_data),
                                onClick = { confirmClearGuest = true },
                                isDestructive = true,
                                showDivider = false,
                            )
                        } else {
                            QuietSettingsRow(
                                icon = Icons.Rounded.DeleteForever,
                                title = stringResource(R.string.action_delete_account),
                                onClick = { confirmDelete = true },
                                isDestructive = true,
                                showDivider = false,
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmClearGuest) {
        AlertDialog(
            containerColor = palette.surfaceElevated,
            shape = RoundedCornerShape(TasheelRadius.panel),
            onDismissRequest = { confirmClearGuest = false },
            title = { Text(stringResource(R.string.guest_clear_dialog_title), color = palette.textPrimary) },
            text = { Text(stringResource(R.string.guest_clear_dialog_body), color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearGuest = false
                    onClearGuestData()
                }) { Text(stringResource(R.string.guest_clear_confirm), color = palette.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearGuest = false }) { Text(stringResource(R.string.action_cancel), color = palette.textSecondary) }
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            containerColor = palette.surfaceElevated,
            shape = RoundedCornerShape(TasheelRadius.panel),
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.settings_delete_dialog_title), color = palette.textPrimary) },
            text = { Text(stringResource(R.string.settings_delete_dialog_body), color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDeleteAccount()
                }) { Text(stringResource(R.string.settings_delete_confirm), color = palette.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel), color = palette.textSecondary) }
            },
        )
    }
}

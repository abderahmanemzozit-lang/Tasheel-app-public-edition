package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.AiKeyStore
import com.example.data.ai.AiProposedAction
import com.example.data.ai.AiProviderId
import com.example.data.local.db.AiConversationEntity
import com.example.data.local.db.AiMessageEntity
import com.example.data.local.db.UserPrefsEntity
import com.example.ui.components.QuietEmptyState
import com.example.ui.components.VioletAccentBadge
import com.example.ui.components.glassSurfaceModifier
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens

@Composable
fun AiAssistantScreen(
    prefs: UserPrefsEntity,
    keyStore: AiKeyStore,
    conversations: List<AiConversationEntity>,
    activeConversationId: String?,
    messages: List<AiMessageEntity>,
    busy: Boolean,
    pendingAction: Pair<String?, AiProposedAction>?,
    onSelectConversation: (String?) -> Unit,
    onNewConversation: () -> Unit,
    onSendMessage: (String) -> Unit,
    onCancelRequest: () -> Unit,
    onConfirmAction: () -> Unit,
    onRejectAction: () -> Unit,
    onSaveProviderSettings: (AiProviderId, String, String, String?) -> Unit,
    onDeleteApiKey: (AiProviderId) -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    var draft by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    val activeProvider = remember(prefs.activeAiProvider) { AiProviderId.fromId(prefs.activeAiProvider) }
    val hasKey = remember(activeProvider, showSettings) { keyStore.hasApiKey(activeProvider.id) }

    Scaffold(
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .testTag("ai_assistant_screen"),
        topBar = {
            Column(
                modifier = Modifier
                    .background(palette.background)
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (onOpenMenu != null) {
                            IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("ai_menu_button")) {
                                Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.cd_open_menu), tint = palette.textPrimary)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(TasheelRadius.control))
                                .background(palette.violetSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = palette.violetStrong,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.nav_ai),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "${activeProvider.displayName} · ${prefs.activeAiModel}" + if (hasKey) "" else stringResource(R.string.ai_no_key_suffix),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasKey) palette.textSecondary else palette.error,
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = onNewConversation) {
                            Icon(Icons.Rounded.AddComment, contentDescription = stringResource(R.string.ai_new_chat), tint = palette.textPrimary)
                        }
                        IconButton(onClick = { showSettings = true }, modifier = Modifier.testTag("ai_settings_button")) {
                            Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.ai_settings_title), tint = palette.textPrimary)
                        }
                    }
                }
                HorizontalDivider(color = palette.border, thickness = 1.dp)
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(glassSurfaceModifier(shape = RoundedCornerShape(TasheelRadius.panel), strong = true, elevation = 10.dp, violetEdge = draft.isNotBlank()))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text(stringResource(R.string.ai_composer_hint), color = palette.textSecondary) },
                        maxLines = 4,
                        shape = RoundedCornerShape(TasheelRadius.standard),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                            unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                            focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                            unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_message_input"),
                    )
                    if (busy) {
                        IconButton(onClick = onCancelRequest, modifier = Modifier.testTag("ai_cancel_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_cancel), tint = palette.error)
                        }
                    } else {
                        val canSend = draft.isNotBlank()
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (canSend) palette.violet else palette.surfaceTertiary),
                            contentAlignment = Alignment.Center,
                        ) {
                            IconButton(
                                onClick = {
                                    if (canSend) {
                                        onSendMessage(draft)
                                        draft = ""
                                    }
                                },
                                enabled = canSend,
                                modifier = Modifier.testTag("ai_send_button"),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = stringResource(R.string.action_send),
                                    tint = if (canSend) palette.onViolet else palette.textMuted,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = TasheelSpacing.screenPadding),
        ) {
            if (conversations.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    conversations.take(8).forEach { conv ->
                        val isSelected = activeConversationId == conv.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectConversation(conv.id) },
                            label = { Text(conv.title.take(18), style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(TasheelRadius.pill),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = palette.surfaceSecondary,
                                labelColor = palette.textSecondary,
                                selectedContainerColor = palette.violetSoft,
                                selectedLabelColor = palette.violetStrong,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = palette.border,
                                selectedBorderColor = palette.violet.copy(alpha = 0.4f),
                            ),
                        )
                    }
                }
            }

            if (messages.isEmpty()) {
                QuietEmptyState(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.ai_empty_title),
                    subtitle = stringResource(R.string.ai_byok_privacy_notice),
                    ctaLabel = if (!hasKey) stringResource(R.string.ai_configure_key) else null,
                    onAction = if (!hasKey) ({ showSettings = true }) else null,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isUser = msg.role == "user"
                        val hasAction = !msg.toolName.isNullOrBlank()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = TasheelRadius.standard,
                                    topEnd = TasheelRadius.standard,
                                    bottomStart = if (isUser) TasheelRadius.standard else 6.dp,
                                    bottomEnd = if (isUser) 6.dp else TasheelRadius.standard,
                                ),
                                color = if (isUser) palette.accent else palette.surfaceElevated,
                                border = when {
                                    hasAction && !isUser -> BorderStroke(1.dp, palette.violet.copy(alpha = 0.4f))
                                    !isUser -> BorderStroke(1.dp, palette.border)
                                    else -> null
                                },
                                modifier = Modifier.fillMaxWidth(0.88f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = msg.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isUser) palette.onAccent else palette.textPrimary,
                                    )
                                    if (hasAction) {
                                        VioletAccentBadge(
                                            text = stringResource(
                                                R.string.ai_action_badge_fmt,
                                                msg.toolName.orEmpty(),
                                                (msg.toolStatus ?: "info").uppercase(),
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (busy) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 6.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.violet,
                                )
                                Text(
                                    text = stringResource(R.string.ai_thinking),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingAction != null) {
        val action = pendingAction.second
        AlertDialog(
            containerColor = palette.surfaceElevated,
            shape = RoundedCornerShape(TasheelRadius.panel),
            onDismissRequest = onRejectAction,
            title = { Text(stringResource(R.string.ai_confirm_action_title), color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(action.summary, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    VioletAccentBadge(text = stringResource(R.string.ai_tool_badge_fmt, action.toolName))
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmAction,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.violet, contentColor = palette.onViolet),
                    shape = RoundedCornerShape(TasheelRadius.button),
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = onRejectAction) { Text(stringResource(R.string.action_cancel), color = palette.textSecondary) }
            },
        )
    }

    if (showSettings) {
        AiProviderSettingsDialog(
            initialProvider = activeProvider,
            initialModel = prefs.activeAiModel,
            initialBaseUrl = prefs.customAiBaseUrl,
            keyStore = keyStore,
            onDismiss = { showSettings = false },
            onSave = { p, m, url, key ->
                onSaveProviderSettings(p, m, url, key)
                showSettings = false
            },
            onDeleteKey = { onDeleteApiKey(it) },
        )
    }
}

@Composable
private fun AiProviderSettingsDialog(
    initialProvider: AiProviderId,
    initialModel: String,
    initialBaseUrl: String,
    keyStore: AiKeyStore,
    onDismiss: () -> Unit,
    onSave: (AiProviderId, String, String, String?) -> Unit,
    onDeleteKey: (AiProviderId) -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    var provider by remember { mutableStateOf(initialProvider) }
    var model by remember { mutableStateOf(initialModel.ifBlank { initialProvider.defaultModels.first() }) }
    var baseUrl by remember { mutableStateOf(initialBaseUrl) }
    var apiKeyInput by remember { mutableStateOf("") }
    val hasStoredKey = keyStore.hasApiKey(provider.id)

    AlertDialog(
        containerColor = palette.surfaceElevated,
        shape = RoundedCornerShape(TasheelRadius.panel),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ai_settings_title), color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.ai_byok_privacy_notice), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AiProviderId.entries.forEach { p ->
                        FilterChip(
                            selected = provider == p,
                            onClick = {
                                provider = p
                                model = p.defaultModels.first()
                            },
                            label = { Text(p.displayName) },
                            shape = RoundedCornerShape(TasheelRadius.pill),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = palette.surfaceSecondary,
                                labelColor = palette.textSecondary,
                                selectedContainerColor = palette.violetSoft,
                                selectedLabelColor = palette.violetStrong,
                            ),
                        )
                    }
                }
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text(stringResource(R.string.ai_model_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(TasheelRadius.control),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (provider == AiProviderId.CUSTOM) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("HTTPS Base URL") },
                        placeholder = { Text("https://api.example.com/v1") },
                        singleLine = true,
                        shape = RoundedCornerShape(TasheelRadius.control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text(if (hasStoredKey) stringResource(R.string.ai_key_replace_label) else stringResource(R.string.ai_key_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(TasheelRadius.control),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_api_key_input"),
                )
                if (hasStoredKey) {
                    OutlinedButton(onClick = { onDeleteKey(provider) }, shape = RoundedCornerShape(TasheelRadius.control)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.error)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.ai_delete_key), color = palette.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(provider, model, baseUrl, apiKeyInput.takeIf { it.isNotBlank() }) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.violet, contentColor = palette.onViolet),
                shape = RoundedCornerShape(TasheelRadius.button),
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = palette.textSecondary) }
        },
    )
}

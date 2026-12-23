package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.QuietSectionHeader
import com.example.ui.components.QuietSettingsRow
import com.example.ui.components.QuietSurfaceBlock
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens

private data class HelpFaqItem(
    val id: String,
    val icon: ImageVector,
    val question: String,
    val answer: String,
)

@Composable
fun HelpSupportScreen(
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    var expandedId by remember { mutableStateOf<String?>("getting_started") }

    BackHandler(onBack = onBack)

    val faqs = listOf(
        HelpFaqItem(
            id = "getting_started",
            icon = Icons.Rounded.CloudDone,
            question = stringResource(R.string.help_faq_sync_q),
            answer = stringResource(R.string.help_faq_sync_a),
        ),
        HelpFaqItem(
            id = "notes_pdf",
            icon = Icons.Rounded.Description,
            question = stringResource(R.string.help_faq_notes_q),
            answer = stringResource(R.string.help_faq_notes_a),
        ),
        HelpFaqItem(
            id = "ai_byok",
            icon = Icons.Rounded.AutoAwesome,
            question = stringResource(R.string.help_faq_ai_q),
            answer = stringResource(R.string.help_faq_ai_a),
        ),
        HelpFaqItem(
            id = "plus_billing",
            icon = Icons.Rounded.WorkspacePremium,
            question = stringResource(R.string.help_faq_plus_q),
            answer = stringResource(R.string.help_faq_plus_a),
        ),
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .testTag("help_support_screen"),
        contentPadding = PaddingValues(
            start = TasheelSpacing.screenPadding,
            end = TasheelSpacing.screenPadding,
            top = 14.dp,
            bottom = TasheelSpacing.floatingPillContentClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(TasheelSpacing.sectionGap),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (onOpenMenu != null) {
                    IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("help_menu_button")) {
                        Icon(
                            Icons.Rounded.Menu,
                            contentDescription = stringResource(R.string.cd_open_menu),
                            tint = palette.textPrimary,
                        )
                    }
                } else {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("help_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = palette.textPrimary,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.help_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.help_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.help_faq_section))
                QuietSurfaceBlock(padding = PaddingValues(0.dp)) {
                    Column {
                        faqs.forEachIndexed { idx, faq ->
                            val isExpanded = expandedId == faq.id
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedId = if (isExpanded) null else faq.id }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("help_faq_${faq.id}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 36.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(TasheelRadius.compact))
                                            .background(if (isExpanded) palette.violetSoft else palette.surfaceSecondary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = faq.icon,
                                            contentDescription = null,
                                            tint = if (isExpanded) palette.violetStrong else palette.textPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = faq.question,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                AnimatedVisibility(visible = isExpanded) {
                                    Text(
                                        text = faq.answer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        modifier = Modifier.padding(top = 10.dp, start = 46.dp),
                                    )
                                }
                            }
                            if (idx < faqs.lastIndex) {
                                HorizontalDivider(
                                    color = palette.border,
                                    thickness = 1.dp,
                                    modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.settings_data_privacy_section))
                QuietSurfaceBlock(padding = PaddingValues(0.dp)) {
                    QuietSettingsRow(
                        icon = Icons.Rounded.Policy,
                        title = stringResource(R.string.privacy_policy_title),
                        subtitle = stringResource(R.string.privacy_subtitle),
                        onClick = onOpenPrivacy,
                        showDivider = false,
                    )
                }
            }
        }
    }
}

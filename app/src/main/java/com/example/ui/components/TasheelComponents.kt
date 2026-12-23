package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage

@Composable
fun TasheelBrandHeader(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = com.example.ui.theme.TasheelThemeTokens.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TasheelLogoMark(
                size = 38.dp,
                variant = if (palette.isDark) LogoVariant.LIGHT_BADGE else LogoVariant.DARK_BADGE,
                modifier = Modifier.semantics { contentDescription = "Tasheel brand logo" },
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
        Surface(
            onClick = onToggleLanguage,
            shape = RoundedCornerShape(com.example.ui.theme.TasheelRadius.pill),
            color = palette.glassFill,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.testTag("language_toggle_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = stringResource(R.string.cd_language),
                    tint = palette.violetStrong,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (language == AppLanguage.ENGLISH) {
                        stringResource(R.string.action_switch_arabic)
                    } else {
                        stringResource(R.string.action_switch_english)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
            }
        }
    }
}

@Composable
fun OnboardingProgressHeader(
    step: Int,
    totalSteps: Int,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = com.example.ui.theme.TasheelThemeTokens.palette
    val progress by animateFloatAsState(
        targetValue = (step.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 380f),
        label = "onboarding_progress",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("onboarding_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = palette.textPrimary,
                )
            }
            Text(
                text = stringResource(R.string.onboarding_step_label, step),
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary,
            )
            TextButton(
                onClick = onSkip,
                modifier = Modifier.testTag("onboarding_skip_button"),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_skip),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.violetStrong,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = palette.violet,
            trackColor = palette.surfaceTertiary,
        )
    }
}

@Composable
fun SelectionOptionTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    multiSelect: Boolean = false,
) {
    val palette = com.example.ui.theme.TasheelThemeTokens.palette
    val reducedMotion = com.example.ui.theme.TasheelThemeTokens.reducedMotion
    val containerColor by animateColorAsState(
        targetValue = if (selected) palette.violetSoft else palette.surface,
        animationSpec = com.example.ui.theme.TasheelMotion.shortSpec(reducedMotion),
        label = "option_container",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.violet else palette.border,
        animationSpec = com.example.ui.theme.TasheelMotion.shortSpec(reducedMotion),
        label = "option_border",
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(com.example.ui.theme.TasheelRadius.card),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) palette.violetStrong else palette.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (multiSelect && selected) "Selected" else null,
                tint = if (selected) palette.violetStrong else palette.borderStrong,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun OfflineBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    val palette = com.example.ui.theme.TasheelThemeTokens.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.surfaceSecondary,
        border = BorderStroke(1.dp, palette.border),
        shape = RoundedCornerShape(com.example.ui.theme.TasheelRadius.control),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = stringResource(R.string.cd_offline_status),
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary,
            )
        }
    }
}

@Composable
fun EmptyWorkspaceCard(
    icon: ImageVector,
    title: String,
    ctaLabel: String,
    onAction: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            ) {
                Box(
                    modifier = Modifier.padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag(testTag),
            ) {
                Text(text = ctaLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

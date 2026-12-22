package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.TasheelMotion
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens

@Composable
fun QuietPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    useViolet: Boolean = false,
    leadingIcon: ImageVector? = null,
) {
    val palette = TasheelThemeTokens.palette
    val container = if (useViolet) palette.violet else palette.accent
    val content = if (useViolet) palette.onViolet else palette.onAccent
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(TasheelRadius.button),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = palette.surfaceTertiary,
            disabledContentColor = palette.textMuted,
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun QuietSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val palette = TasheelThemeTokens.palette
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(TasheelRadius.button),
        border = BorderStroke(1.dp, palette.border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = palette.surface,
            contentColor = palette.textPrimary,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun QuietSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    meta: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val palette = TasheelThemeTokens.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
            )
            if (!meta.isNullOrBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(TasheelRadius.pill))
                    .clickable(onClick = onAction)
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.violet,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = palette.violet,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
fun QuietSurfaceBlock(
    modifier: Modifier = Modifier,
    secondary: Boolean = false,
    padding: PaddingValues = PaddingValues(TasheelSpacing.lg),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val palette = TasheelThemeTokens.palette
    val bg = if (secondary) palette.surfaceSecondary else palette.surface
    val shape = RoundedCornerShape(TasheelRadius.card)
    val shadowMod = if (!secondary && !palette.isDark) {
        Modifier.shadow(
            elevation = 8.dp,
            shape = shape,
            ambientColor = palette.glassShadow,
            spotColor = palette.glassShadow,
        )
    } else Modifier

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .then(shadowMod),
            shape = shape,
            color = bg,
            border = BorderStroke(1.dp, palette.border),
        ) {
            Box(modifier = Modifier.padding(padding)) { content() }
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .then(shadowMod),
            shape = shape,
            color = bg,
            border = BorderStroke(1.dp, palette.border),
        ) {
            Box(modifier = Modifier.padding(padding)) { content() }
        }
    }
}

@Composable
fun QuietSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = palette.textSecondary) },
        leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(20.dp))
        },
        singleLine = true,
        shape = RoundedCornerShape(TasheelRadius.button),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = palette.surfaceSecondary,
            unfocusedContainerColor = palette.surfaceSecondary,
            focusedBorderColor = palette.violet,
            unfocusedBorderColor = palette.border,
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.violet,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun QuietTaskRow(
    title: String,
    completed: Boolean,
    metaText: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    isOverdue: Boolean = false,
    priorityLevel: String = "medium",
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showDivider: Boolean = true,
) {
    val palette = TasheelThemeTokens.palette
    val reducedMotion = TasheelThemeTokens.reducedMotion
    val checkBg by animateColorAsState(
        targetValue = if (completed) palette.violet else Color.Transparent,
        animationSpec = TasheelMotion.microSpec(reducedMotion),
        label = "quiet_check_bg",
    )
    val checkBorder by animateColorAsState(
        targetValue = when {
            completed -> palette.violet
            isOverdue -> palette.error
            priorityLevel == "high" -> palette.textPrimary
            else -> palette.borderStrong
        },
        animationSpec = TasheelMotion.microSpec(reducedMotion),
        label = "quiet_check_border",
    )
    val checkScale by animateFloatAsState(
        targetValue = if (completed) 1f else 0.96f,
        animationSpec = TasheelMotion.gentleSpring(reducedMotion),
        label = "quiet_check_scale",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.size(48.dp),
            ) {
                Box(
                    modifier = Modifier
                        .scale(checkScale)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(checkBg)
                        .border(1.5.dp, checkBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (completed) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = palette.onViolet,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(2.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (completed) FontWeight.Normal else FontWeight.Medium,
                    ),
                    color = if (completed) palette.textMuted else palette.textPrimary,
                    textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (metaText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOverdue && !completed) palette.error else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
        if (showDivider) {
            HorizontalDivider(color = palette.border, thickness = 1.dp, modifier = Modifier.padding(start = 50.dp))
        }
    }
}

@Composable
fun QuietProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    useViolet: Boolean = true,
) {
    val palette = TasheelThemeTokens.palette
    val reducedMotion = TasheelThemeTokens.reducedMotion
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = TasheelMotion.standardSpec(reducedMotion),
        label = "quiet_progress_bar",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(TasheelRadius.pill))
            .background(palette.surfaceTertiary),
    ) {
        if (animated > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .height(6.dp)
                    .clip(RoundedCornerShape(TasheelRadius.pill))
                    .background(if (useViolet) palette.violet else palette.accent),
            )
        }
    }
}

@Composable
fun QuietStatItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    highlightViolet: Boolean = false,
) {
    val palette = TasheelThemeTokens.palette
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (highlightViolet) palette.violet else palette.textPrimary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun QuietSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
    accentIcon: Boolean = false,
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = TasheelThemeTokens.palette
    val iconTint = when {
        isDestructive -> palette.error
        accentIcon -> palette.violet
        else -> palette.textPrimary
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = 56.dp)
                .padding(horizontal = TasheelSpacing.lg, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        when {
                            isDestructive -> palette.errorContainer
                            accentIcon -> palette.violetSoft
                            else -> palette.surfaceSecondary
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (isDestructive) palette.error else palette.textPrimary,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                trailing()
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                color = palette.border,
                thickness = 1.dp,
                modifier = Modifier.padding(start = 62.dp),
            )
        }
    }
}

@Composable
fun QuietEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String = "",
) {
    val palette = TasheelThemeTokens.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.violetSoft)
                .border(1.dp, palette.violet.copy(alpha = 0.16f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.violet, modifier = Modifier.size(24.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        if (ctaLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(6.dp))
            QuietSecondaryButton(
                text = ctaLabel,
                onClick = onAction,
                modifier = if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier,
            )
        }
    }
}

@Composable
fun QuietLoadingState(modifier: Modifier = Modifier) {
    val palette = TasheelThemeTokens.palette
    Box(modifier = modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = palette.violet, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
    }
}

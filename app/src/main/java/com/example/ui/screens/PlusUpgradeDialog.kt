package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entitlement.PlusFeature
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelThemeTokens

/**
 * Honest upgrade dialog preserving user document state and returning cleanly to the action.
 * Never simulates fake Google Play Billing purchases.
 */
@Composable
fun PlusUpgradeDialog(
    feature: PlusFeature,
    isArabic: Boolean,
    customReason: String? = null,
    onDismiss: () -> Unit,
    onOpenSubscriptionSettings: () -> Unit,
    onRestorePurchases: () -> Unit,
) {
    val palette = TasheelThemeTokens.palette

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = if (isArabic) feature.titleAr else feature.titleEn,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = customReason ?: if (isArabic) feature.summaryAr else feature.summaryEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                )
                HorizontalDivider(color = palette.border)
                Text(
                    text = stringResource(R.string.plus_downgrade_guarantee),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                Text(
                    text = stringResource(R.string.plus_billing_honest_notice),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onOpenSubscriptionSettings()
                },
                shape = RoundedCornerShape(TasheelRadius.compact),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                modifier = Modifier.testTag("plus_upgrade_manage_button"),
            ) {
                Text(stringResource(R.string.plus_manage_plan))
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.testTag("plus_restore_purchases_button"),
                ) {
                    Text(stringResource(R.string.plus_restore_purchases), color = palette.textSecondary)
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_close), color = palette.textPrimary)
                }
            }
        },
    )
}

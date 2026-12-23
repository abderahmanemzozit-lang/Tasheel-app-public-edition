package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.data.model.PrivacyRequest
import com.example.data.model.PrivacyRequestType
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelThemeTokens

@Composable
fun PrivacyPolicyScreen(
    isAuthenticated: Boolean,
    submittedRequests: List<PrivacyRequest>,
    onSubmitRequest: (PrivacyRequestType, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val palette = TasheelThemeTokens.palette
    var selectedType by remember { mutableStateOf(PrivacyRequestType.ACCESS) }
    var summaryText by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("privacy_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.textPrimary,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.privacy_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.privacy_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                )
                Spacer(modifier = Modifier.height(18.dp))

                PolicyCard(
                    title = stringResource(R.string.privacy_required_title),
                    body = stringResource(R.string.privacy_required_body),
                )
                Spacer(modifier = Modifier.height(12.dp))
                PolicyCard(
                    title = stringResource(R.string.privacy_optional_title),
                    body = stringResource(R.string.privacy_optional_body),
                )
                Spacer(modifier = Modifier.height(12.dp))
                PolicyCard(
                    title = stringResource(R.string.privacy_services_title),
                    body = stringResource(R.string.privacy_services_body),
                )
                Spacer(modifier = Modifier.height(12.dp))
                PolicyCard(
                    title = stringResource(R.string.privacy_retention_title),
                    body = stringResource(R.string.privacy_retention_body),
                )
                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(TasheelRadius.card),
                    color = palette.violetSoft,
                    border = BorderStroke(1.dp, palette.violet.copy(alpha = 0.20f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.privacy_legal_disclaimer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(16.dp),
                    )
                }

                if (isAuthenticated) {
                    Spacer(modifier = Modifier.height(22.dp))
                    Surface(
                        shape = RoundedCornerShape(TasheelRadius.card),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = stringResource(R.string.privacy_request_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val chipColors = FilterChipDefaults.filterChipColors(
                                containerColor = palette.surfaceSecondary,
                                labelColor = palette.textSecondary,
                                selectedContainerColor = palette.violetSoft,
                                selectedLabelColor = palette.violetStrong,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = selectedType == PrivacyRequestType.ACCESS,
                                    onClick = { selectedType = PrivacyRequestType.ACCESS },
                                    label = { Text(stringResource(R.string.privacy_request_access)) },
                                    colors = chipColors,
                                    modifier = Modifier.testTag("privacy_type_access"),
                                )
                                FilterChip(
                                    selected = selectedType == PrivacyRequestType.CORRECTION,
                                    onClick = { selectedType = PrivacyRequestType.CORRECTION },
                                    label = { Text(stringResource(R.string.privacy_request_correction)) },
                                    colors = chipColors,
                                    modifier = Modifier.testTag("privacy_type_correction"),
                                )
                                FilterChip(
                                    selected = selectedType == PrivacyRequestType.DELETION,
                                    onClick = { selectedType = PrivacyRequestType.DELETION },
                                    label = { Text(stringResource(R.string.privacy_request_deletion)) },
                                    colors = chipColors,
                                    modifier = Modifier.testTag("privacy_type_deletion"),
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = summaryText,
                                onValueChange = { if (it.length <= 500) summaryText = it },
                                label = { Text(stringResource(R.string.privacy_request_summary_hint)) },
                                shape = RoundedCornerShape(TasheelRadius.control),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("privacy_request_input"),
                                minLines = 2,
                                maxLines = 4,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    onSubmitRequest(selectedType, summaryText)
                                    summaryText = ""
                                },
                                shape = RoundedCornerShape(TasheelRadius.button),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("privacy_request_submit_button"),
                            ) {
                                Text(stringResource(R.string.privacy_request_submit))
                            }

                            if (submittedRequests.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.privacy_request_history),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textSecondary,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                submittedRequests.forEach { req ->
                                    Surface(
                                        shape = RoundedCornerShape(TasheelRadius.control),
                                        color = palette.surfaceSecondary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = req.requestType.uppercase(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = palette.violetStrong,
                                                )
                                                Text(
                                                    text = req.summary,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = palette.textPrimary,
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = req.status,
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
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PolicyCard(
    title: String,
    body: String,
) {
    val palette = TasheelThemeTokens.palette
    Surface(
        shape = RoundedCornerShape(TasheelRadius.card),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }
    }
}

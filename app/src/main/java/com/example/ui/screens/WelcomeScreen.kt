package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.ui.components.TasheelBrandHeader
import com.example.ui.components.glassSurfaceModifier
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelThemeTokens

@Composable
fun WelcomeScreen(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onGetStarted: () -> Unit,
    onSignInClick: () -> Unit,
    onExploreAsGuest: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TasheelBrandHeader(
                language = language,
                onToggleLanguage = onToggleLanguage,
            )

            Spacer(modifier = Modifier.height(24.dp))

            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        glassSurfaceModifier(
                            shape = RoundedCornerShape(TasheelRadius.panel),
                            strong = true,
                            elevation = 12.dp,
                            violetEdge = true,
                        ),
                    ),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_welcome_hero),
                    contentDescription = stringResource(R.string.cd_welcome_illustration),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(TasheelRadius.panel)),
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.headlineLarge,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.welcome_description),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                PillarChip(
                    icon = Icons.Outlined.CheckCircle,
                    label = stringResource(R.string.welcome_pillar_tasks),
                    modifier = Modifier.weight(1f),
                )
                PillarChip(
                    icon = Icons.Outlined.Flag,
                    label = stringResource(R.string.welcome_pillar_goals),
                    modifier = Modifier.weight(1f),
                )
                PillarChip(
                    icon = Icons.Outlined.EditNote,
                    label = stringResource(R.string.welcome_pillar_notes),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onGetStarted,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("welcome_get_started_button"),
                shape = RoundedCornerShape(TasheelRadius.button),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
            ) {
                Text(
                    text = stringResource(R.string.welcome_get_started),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            androidx.compose.material3.OutlinedButton(
                onClick = onExploreAsGuest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("welcome_guest_button"),
                shape = RoundedCornerShape(TasheelRadius.button),
                border = BorderStroke(1.dp, palette.borderStrong),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
            ) {
                Text(
                    text = stringResource(R.string.welcome_explore_guest),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = onSignInClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_sign_in_button"),
            ) {
                Text(
                    text = stringResource(R.string.welcome_sign_in_cta),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.violetStrong,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun PillarChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(TasheelRadius.card),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.violetStrong,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

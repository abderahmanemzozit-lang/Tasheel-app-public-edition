package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.glassSurfaceModifier
import com.example.ui.state.ProfileInitState
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelThemeTokens

@Composable
fun PostAuthWelcomeScreen(
    initState: ProfileInitState,
    onRetryInit: () -> Unit,
    onContinueToHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.then(
                    glassSurfaceModifier(
                        shape = RoundedCornerShape(TasheelRadius.panel),
                        strong = true,
                        elevation = 12.dp,
                        violetEdge = true,
                    ),
                ),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_workspace_ready),
                    contentDescription = stringResource(R.string.cd_ready_illustration),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(210.dp)
                        .clip(RoundedCornerShape(TasheelRadius.panel)),
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            when (initState) {
                ProfileInitState.Idle,
                ProfileInitState.Initializing -> {
                    CircularProgressIndicator(color = palette.violet)
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = stringResource(R.string.ready_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                }

                is ProfileInitState.Error -> {
                    Text(
                        text = stringResource(R.string.error_profile_init),
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.error,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onRetryInit,
                        shape = RoundedCornerShape(TasheelRadius.button),
                        border = BorderStroke(1.dp, palette.borderStrong),
                        modifier = Modifier.testTag("profile_init_retry_button"),
                    ) {
                        Text(text = stringResource(R.string.action_retry), color = palette.textPrimary)
                    }
                }

                is ProfileInitState.Ready -> {
                    Text(
                        text = stringResource(R.string.ready_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.ready_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(TasheelRadius.card),
                        color = palette.violetSoft,
                        border = BorderStroke(1.dp, palette.violet.copy(alpha = 0.20f)),
                    ) {
                        Text(
                            text = stringResource(R.string.ready_no_demo_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(28.dp))
                    Button(
                        onClick = onContinueToHome,
                        shape = RoundedCornerShape(TasheelRadius.button),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("ready_open_workspace_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.ready_cta),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

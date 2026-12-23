package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.LogoVariant
import com.example.ui.components.QuietSectionHeader
import com.example.ui.components.QuietSettingsRow
import com.example.ui.components.QuietSurfaceBlock
import com.example.ui.components.TasheelLogoMark
import com.example.ui.components.VioletAccentBadge
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelSpacing
import com.example.ui.theme.TasheelThemeTokens

@Composable
fun AboutTasheelScreen(
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    BackHandler(onBack = onBack)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .testTag("about_tasheel_screen"),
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
            ) {
                if (onOpenMenu != null) {
                    IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("about_menu_button")) {
                        Icon(
                            Icons.Rounded.Menu,
                            contentDescription = stringResource(R.string.cd_open_menu),
                            tint = palette.textPrimary,
                        )
                    }
                } else {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = palette.textPrimary,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.nav_about),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
            }
        }

        item {
            val haloColor = palette.violet.copy(alpha = if (palette.isDark) 0.22f else 0.12f)
            QuietSurfaceBlock(padding = PaddingValues(vertical = 32.dp, horizontal = 20.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(haloColor, Color.Transparent),
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = size.minDimension * 0.56f,
                                    ),
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        TasheelLogoMark(
                            size = 76.dp,
                            variant = if (palette.isDark) LogoVariant.LIGHT_BADGE else LogoVariant.DARK_BADGE,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.brand_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    VioletAccentBadge(text = stringResource(R.string.about_version_badge))
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.about_philosophy),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSectionHeader(title = stringResource(R.string.about_architecture_title))
                QuietSurfaceBlock(padding = PaddingValues(0.dp)) {
                    Column {
                        AboutSpecRow(
                            icon = Icons.Rounded.Code,
                            title = stringResource(R.string.about_arch_native_title),
                            body = stringResource(R.string.about_arch_native_body),
                        )
                        HorizontalDivider(color = palette.border, thickness = 1.dp, modifier = Modifier.padding(start = 62.dp, end = 16.dp))
                        AboutSpecRow(
                            icon = Icons.Rounded.Storage,
                            title = stringResource(R.string.about_arch_storage_title),
                            body = stringResource(R.string.about_arch_storage_body),
                        )
                        HorizontalDivider(color = palette.border, thickness = 1.dp, modifier = Modifier.padding(start = 62.dp, end = 16.dp))
                        AboutSpecRow(
                            icon = Icons.Rounded.Lock,
                            title = stringResource(R.string.about_arch_ai_title),
                            body = stringResource(R.string.about_arch_ai_body),
                        )
                    }
                }
            }
        }

        item {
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

@Composable
private fun AboutSpecRow(
    icon: ImageVector,
    title: String,
    body: String,
) {
    val palette = TasheelThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(TasheelRadius.compact))
                .background(palette.surfaceSecondary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
        }
    }
}

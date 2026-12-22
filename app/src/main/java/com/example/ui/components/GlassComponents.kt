package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.TasheelMotion
import com.example.ui.theme.TasheelRadius
import com.example.ui.theme.TasheelThemeTokens

/**
 * Refined frosted-glass container inspired by layered modern OS materials.
 * Uses translucent fill + subtle specular top highlight + hairline border + soft ambient shadow.
 * Android 7+ safe: gracefully renders crisp frosted translucent fallback without requiring
 * destructive or unsupported full-window blur hooks.
 */
@Composable
fun glassSurfaceModifier(
    shape: Shape,
    strong: Boolean = false,
    elevation: Dp = 10.dp,
    violetEdge: Boolean = false,
): Modifier {
    val palette = TasheelThemeTokens.palette
    val fill = if (strong) palette.glassFillStrong else palette.glassFill
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            if (violetEdge) palette.violet.copy(alpha = 0.36f) else palette.glassBorder,
            if (palette.isDark) palette.border else palette.border.copy(alpha = 0.85f),
        ),
    )
    val sheenBrush = Brush.verticalGradient(
        colors = listOf(
            palette.glassHighlight.copy(alpha = if (palette.isDark) 0.10f else 0.42f),
            Color.Transparent,
        ),
    )
    return Modifier
        .shadow(
            elevation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) elevation else (elevation * 0.6f),
            shape = shape,
            ambientColor = palette.glassShadow,
            spotColor = palette.glassShadow,
        )
        .clip(shape)
        .background(fill)
        .background(sheenBrush)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
}

@Composable
fun TasheelGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(TasheelRadius.panel),
    strong: Boolean = false,
    elevation: Dp = 12.dp,
    violetEdge: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.then(glassSurfaceModifier(shape, strong, elevation, violetEdge)),
    ) {
        content()
    }
}

enum class LogoVariant {
    DARK_BADGE,     // White T + Violet cap on #171717 squircle
    LIGHT_BADGE,    // Obsidian T + Violet cap on #FFFFFF squircle
    MONOCHROME,     // Solid single-color T adapted to theme
}

/**
 * Refined geometric Tasheel 'T' monogram mark matching the launcher icon.
 * Recognizable at small sizes (20dp–96dp) with zero decorative clutter.
 */
@Composable
fun TasheelLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    variant: LogoVariant = LogoVariant.DARK_BADGE,
    showBadge: Boolean = true,
) {
    val palette = TasheelThemeTokens.palette
    val badgeBg = when (variant) {
        LogoVariant.DARK_BADGE -> Color(0xFF171717)
        LogoVariant.LIGHT_BADGE -> Color(0xFFFFFFFF)
        LogoVariant.MONOCHROME -> Color.Transparent
    }
    val strokeColor = when (variant) {
        LogoVariant.DARK_BADGE -> Color(0xFFFFFFFF)
        LogoVariant.LIGHT_BADGE -> Color(0xFF171717)
        LogoVariant.MONOCHROME -> palette.textPrimary
    }
    val accentColor = when (variant) {
        LogoVariant.MONOCHROME -> palette.textPrimary
        else -> if (palette.isDark) Color(0xFF8B80F2) else Color(0xFF6657D9)
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h)
        if (showBadge && variant != LogoVariant.MONOCHROME) {
            drawRoundRect(
                color = badgeBg,
                topLeft = Offset.Zero,
                size = Size(s, s),
                cornerRadius = CornerRadius(s * 0.26f, s * 0.26f),
            )
            if (variant == LogoVariant.LIGHT_BADGE) {
                drawRoundRect(
                    color = Color(0xFFE7E7EB),
                    topLeft = Offset(0.5f, 0.5f),
                    size = Size(s - 1f, s - 1f),
                    cornerRadius = CornerRadius(s * 0.26f, s * 0.26f),
                    style = Stroke(width = s * 0.015f),
                )
            }
        }
        val strokeW = s * 0.088f
        // Top crossbar
        drawLine(
            color = strokeColor,
            start = Offset(s * 0.24f, s * 0.31f),
            end = Offset(s * 0.62f, s * 0.31f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
        // Left architectural T bend
        val leftPath = Path().apply {
            moveTo(s * 0.24f, s * 0.42f)
            lineTo(s * 0.39f, s * 0.42f)
            quadraticTo(s * 0.455f, s * 0.42f, s * 0.455f, s * 0.485f)
            lineTo(s * 0.455f, s * 0.74f)
        }
        drawPath(
            path = leftPath,
            color = strokeColor,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // Right architectural T bend
        val rightPath = Path().apply {
            moveTo(s * 0.74f, s * 0.42f)
            lineTo(s * 0.61f, s * 0.42f)
            quadraticTo(s * 0.545f, s * 0.42f, s * 0.545f, s * 0.485f)
            lineTo(s * 0.545f, s * 0.74f)
        }
        drawPath(
            path = rightPath,
            color = strokeColor,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // Restrained Violet geometric quarter-circle terminal cap
        val capPath = Path().apply {
            moveTo(s * 0.675f, s * 0.265f)
            cubicTo(
                s * 0.728f, s * 0.265f,
                s * 0.768f, s * 0.305f,
                s * 0.768f, s * 0.358f,
            )
            lineTo(s * 0.675f, s * 0.358f)
            close()
        }
        drawPath(path = capPath, color = accentColor)
    }
}

/**
 * Refined animated circular progress indicator with monochrome track & violet arc.
 */
@Composable
fun AnimatedCircularProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    strokeWidth: Dp = 7.dp,
    trackColor: Color? = null,
    progressColor: Color? = null,
    centerContent: @Composable () -> Unit = {},
) {
    val palette = TasheelThemeTokens.palette
    val reducedMotion = TasheelThemeTokens.reducedMotion
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = TasheelMotion.screenSpec(reducedMotion),
        label = "circular_progress",
    )
    val track = trackColor ?: palette.surfaceTertiary
    val arc = progressColor ?: palette.violet

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (animatedProgress > 0.005f) {
                drawArc(
                    color = arc,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        centerContent()
    }
}

/**
 * Sophisticated frosted segmented pill control matching the monochrome + violet visual language.
 */
@Composable
fun <T> SegmentedPillControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    val reducedMotion = TasheelThemeTokens.reducedMotion
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TasheelRadius.pill))
            .background(palette.surfaceSecondary)
            .border(1.dp, palette.border, RoundedCornerShape(TasheelRadius.pill))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) palette.surfaceElevated else Color.Transparent,
                animationSpec = TasheelMotion.shortSpec(reducedMotion),
                label = "seg_bg",
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) palette.textPrimary else palette.textSecondary,
                animationSpec = TasheelMotion.shortSpec(reducedMotion),
                label = "seg_fg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .then(
                        if (isSelected) {
                            Modifier.shadow(2.dp, RoundedCornerShape(TasheelRadius.pill), ambientColor = palette.glassShadow, spotColor = palette.glassShadow)
                        } else Modifier,
                    )
                    .clip(RoundedCornerShape(TasheelRadius.pill))
                    .background(bg)
                    .then(
                        if (isSelected) Modifier.border(1.dp, palette.border.copy(alpha = 0.7f), RoundedCornerShape(TasheelRadius.pill)) else Modifier,
                    )
                    .clickable(role = Role.Tab) { onSelect(value) }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun VioletAccentBadge(
    text: String,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(TasheelRadius.pill),
        color = palette.violetSoft,
        border = BorderStroke(1.dp, palette.violet.copy(alpha = 0.20f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.violetStrong,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

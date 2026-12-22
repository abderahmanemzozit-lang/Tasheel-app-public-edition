package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.db.ChartDataPoint
import com.example.data.local.db.ChartKind
import com.example.ui.theme.TasheelThemeTokens
import kotlin.math.max

/**
 * Refined monochrome Canvas charts with restrained violet highlight for primary/peak data.
 * Zero rainbow gradients or cluttered chrome.
 */
@Composable
fun TasheelChartCanvas(
    kind: ChartKind,
    points: List<ChartDataPoint>,
    modifier: Modifier = Modifier,
) {
    val p = TasheelThemeTokens.palette
    val chartPalette = listOf(
        p.violet,
        p.textPrimary,
        p.textSecondary,
        p.violet.copy(alpha = 0.45f),
        p.borderStrong,
    )
    val trackColor = p.surfaceTertiary
    val safePoints = points.ifEmpty { listOf(ChartDataPoint("-", 0f)) }

    Column(modifier = modifier.fillMaxWidth()) {
        when (kind) {
            ChartKind.BAR -> {
                val maxVal = max(1f, safePoints.maxOf { it.value })
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .padding(vertical = 8.dp),
                ) {
                    val slotWidth = size.width / safePoints.size
                    val barWidth = (slotWidth * 0.44f).coerceIn(10f, 36f)
                    safePoints.forEachIndexed { idx, pt ->
                        val ratio = (pt.value / maxVal).coerceIn(0f, 1f)
                        val barHeight = if (pt.value <= 0f) 5f else max(10f, size.height * ratio)
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        val isPeak = pt.value > 0f && pt.value >= maxVal
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                        )
                        drawRoundRect(
                            color = when {
                                isPeak -> p.violet
                                pt.value > 0f -> p.textPrimary.copy(alpha = if (p.isDark) 0.82f else 0.86f)
                                else -> p.borderStrong.copy(alpha = 0.5f)
                            },
                            topLeft = Offset(left, size.height - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    safePoints.forEach { pt ->
                        val isPeak = pt.value > 0f && pt.value >= maxVal
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(
                                text = pt.value.toInt().toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isPeak) p.violet else p.textPrimary,
                            )
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            ChartKind.LINE -> {
                val maxVal = max(1f, safePoints.maxOf { it.value })
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                ) {
                    val stepX = if (safePoints.size <= 1) 0f else size.width / (safePoints.size - 1)
                    // Delicate horizontal guide hairlines
                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val gy = size.height * frac
                        drawLine(
                            color = p.border.copy(alpha = 0.65f),
                            start = Offset(0f, gy),
                            end = Offset(size.width, gy),
                            strokeWidth = 1f,
                        )
                    }
                    val linePath = Path()
                    val areaPath = Path()
                    safePoints.forEachIndexed { idx, pt ->
                        val x = idx * stepX
                        val y = size.height - ((pt.value / maxVal).coerceIn(0f, 1f) * size.height)
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            areaPath.moveTo(x, size.height)
                            areaPath.lineTo(x, y)
                        } else {
                            val prevX = (idx - 1) * stepX
                            val prevY = size.height - ((safePoints[idx - 1].value / maxVal).coerceIn(0f, 1f) * size.height)
                            val cx = (prevX + x) / 2f
                            linePath.cubicTo(cx, prevY, cx, y, x, y)
                            areaPath.cubicTo(cx, prevY, cx, y, x, y)
                        }
                        if (idx == safePoints.lastIndex) {
                            areaPath.lineTo(x, size.height)
                            areaPath.close()
                        }
                    }
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(p.violet.copy(alpha = 0.18f), Color.Transparent),
                        ),
                    )
                    drawPath(
                        path = linePath,
                        color = p.violet,
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    safePoints.forEachIndexed { idx, pt ->
                        val x = idx * stepX
                        val y = size.height - ((pt.value / maxVal).coerceIn(0f, 1f) * size.height)
                        drawCircle(color = p.surface, radius = 8f, center = Offset(x, y))
                        drawCircle(color = p.violet, radius = 4.5f, center = Offset(x, y))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    safePoints.forEach { pt ->
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            ChartKind.DONUT, ChartKind.PIE -> {
                val total = max(1f, safePoints.sumOf { it.value.toDouble() }.toFloat())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
                        Canvas(modifier = Modifier.size(116.dp)) {
                            var startAngle = -90f
                            safePoints.forEachIndexed { idx, pt ->
                                val sweep = (pt.value / total) * 360f
                                val color = chartPalette[idx % chartPalette.size]
                                if (kind == ChartKind.DONUT) {
                                    drawArc(
                                        color = color,
                                        startAngle = startAngle,
                                        sweepAngle = max(2f, sweep - 2f),
                                        useCenter = false,
                                        style = Stroke(width = 20f, cap = StrokeCap.Round),
                                    )
                                } else {
                                    drawArc(
                                        color = color,
                                        startAngle = startAngle,
                                        sweepAngle = max(2f, sweep),
                                        useCenter = true,
                                    )
                                }
                                startAngle += sweep
                            }
                        }
                        if (kind == ChartKind.DONUT) {
                            Text(
                                text = "${safePoints.sumOf { it.value.toInt() }}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = p.textPrimary,
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        safePoints.forEachIndexed { idx, pt ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(chartPalette[idx % chartPalette.size], CircleShape),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = pt.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = p.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "${pt.value.toInt()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 12-week Activity Grid driven by REAL completed tasks + focus sessions.
 * Uses subtle violet progression against neutral empty cells.
 */
@Composable
fun MonochromaticActivityGrid(
    dailyScores: List<Int>,
    lessLabel: String,
    moreLabel: String,
    modifier: Modifier = Modifier,
) {
    val palette = TasheelThemeTokens.palette
    val padded = if (dailyScores.size >= 84) dailyScores.takeLast(84) else List(84 - dailyScores.size) { 0 } + dailyScores
    val weeks = padded.chunked(7)

    fun colorForScore(score: Int) = when {
        score <= 0 -> palette.gridEmpty
        score == 1 -> palette.gridLevel1
        score in 2..3 -> palette.gridLevel2
        score in 4..5 -> palette.gridLevel3
        else -> palette.gridLevel4
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            weeks.forEach { week ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    week.forEach { score ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(colorForScore(score)),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(lessLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            Spacer(modifier = Modifier.width(6.dp))
            listOf(palette.gridEmpty, palette.gridLevel1, palette.gridLevel2, palette.gridLevel3, palette.gridLevel4).forEach { swatch ->
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(swatch),
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Spacer(modifier = Modifier.width(3.dp))
            Text(moreLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }
    }
}

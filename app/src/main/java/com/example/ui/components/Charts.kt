package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.models.ChartPoint
import com.example.ui.theme.CoolBlueBright
import com.example.ui.theme.CoolBluePrimary
import com.example.ui.theme.CoolDivider
import com.example.ui.theme.CoolError
import com.example.ui.theme.CoolSuccess
import com.example.ui.theme.CoolTextSecondary

/**
 * Compact decorative bar chart shown inside the Dashboard "Today's Sales" blue hero card.
 */
@Composable
fun HeroMiniBarChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier
) {
    val values = if (points.isEmpty()) listOf(0.3f, 0.5f, 0.4f, 0.7f, 0.9f) else {
        val max = points.maxOf { maxOf(it.income, 1.0) }
        points.takeLast(5).map { ((it.income / max).toFloat()).coerceIn(0.15f, 1f) }
    }
    Canvas(modifier = modifier) {
        val count = values.size.coerceAtLeast(1)
        val gap = size.width * 0.08f
        val barW = (size.width - gap * (count - 1)) / count
        values.forEachIndexed { idx, ratio ->
            val h = size.height * ratio
            val alpha = 0.45f + 0.55f * ((idx + 1f) / count)
            drawRoundRect(
                color = Color.White.copy(alpha = alpha),
                topLeft = Offset(idx * (barW + gap), size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
    }
}

/**
 * Grouped bar chart comparing Income (Sales) vs Expenses.
 */
@Composable
fun IncomeExpenseBarChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val maxVal = points.maxOf { maxOf(it.income, it.expenses, 1.0) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = CoolBluePrimary, label = "Sales")
            Spacer(Modifier.width(12.dp))
            LegendDot(color = CoolError, label = "Expenses")
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val gridLines = 3
            for (i in 0..gridLines) {
                val y = size.height * (i / gridLines.toFloat())
                drawLine(
                    color = CoolDivider,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2f
                )
            }
            val groupW = size.width / points.size.coerceAtLeast(1)
            val barW = (groupW * 0.28f).coerceAtLeast(8f)
            val gap = barW * 0.25f

            points.forEachIndexed { idx, p ->
                val centerX = idx * groupW + groupW / 2f
                val incH = ((p.income / maxVal).toFloat() * (size.height - 12f)).coerceAtLeast(if (p.income > 0) 6f else 2f)
                val expH = ((p.expenses / maxVal).toFloat() * (size.height - 12f)).coerceAtLeast(if (p.expenses > 0) 6f else 2f)

                drawRoundRect(
                    color = CoolBluePrimary,
                    topLeft = Offset(centerX - barW - gap / 2f, size.height - incH),
                    size = Size(barW, incH),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = CoolError.copy(alpha = 0.85f),
                    topLeft = Offset(centerX + gap / 2f, size.height - expH),
                    size = Size(barW, expH),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { p ->
                Text(
                    text = p.label.take(6),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = CoolTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

/**
 * Clean line chart matching Design 1 Reports visual style.
 */
@Composable
fun TrendLineChart(
    points: List<ChartPoint>,
    lineColor: Color = CoolBluePrimary,
    useExpenseSeries: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val values = points.map { if (useExpenseSeries) it.expenses else it.income }
    val maxVal = values.maxOf { maxOf(it, 1.0) }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
        ) {
            val padTop = 12f
            val padBottom = 8f
            val usableH = size.height - padTop - padBottom
            val stepX = if (values.size > 1) size.width / (values.size - 1) else size.width

            for (i in 0..3) {
                val y = padTop + usableH * (i / 3f)
                drawLine(CoolDivider, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f)
            }

            val coords = values.mapIndexed { idx, v ->
                val x = if (values.size > 1) idx * stepX else size.width / 2f
                val y = padTop + usableH * (1f - (v / maxVal).toFloat().coerceIn(0f, 1f))
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val fillPath = Path().apply {
                    moveTo(coords.first().x, size.height)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.24f), lineColor.copy(alpha = 0.01f))
                    )
                )

                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    coords.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }

            coords.forEach { pt ->
                drawCircle(color = Color.White, radius = 9f, center = pt)
                drawCircle(color = lineColor, radius = 6f, center = pt)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { p ->
                Text(
                    text = p.label.take(6),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = CoolTextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = CoolTextSecondary)
    }
}

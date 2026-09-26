package com.mobile.unifyhealth.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mobile.unifyhealth.model.ChartPoint
import com.mobile.unifyhealth.model.DashboardMetricState
import com.mobile.unifyhealth.model.HealthDataType
import com.mobile.unifyhealth.model.MetricInsight
import com.mobile.unifyhealth.ui.theme.SamsungDivider
import com.mobile.unifyhealth.ui.theme.SamsungMuted
import com.mobile.unifyhealth.ui.theme.SamsungSleepBlue
import com.mobile.unifyhealth.ui.theme.SamsungText

@Composable
internal fun SamsungDashboardMetricCard(
    state: DashboardMetricState,
    insight: MetricInsight,
    onClick: () -> Unit
) {
    SamsungHomeCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = insight.title,
                    color = SamsungText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = state.error ?: insight.subtitle,
                    color = SamsungMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Text(
                    text = insight.value,
                    color = SamsungSleepBlue,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        SamsungDashboardInsightChart(
            type = state.type,
            points = insight.chartPoints,
            modifier = Modifier.fillMaxWidth().height(132.dp)
        )

        if (insight.stats.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                insight.stats.forEach { stat ->
                    SamsungMiniStat(stat.label, stat.value, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SamsungMiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = SamsungMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = SamsungText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun SamsungDashboardInsightChart(
    type: HealthDataType,
    points: List<ChartPoint>,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val chartTop = size.height * 0.16f
            val chartBottom = size.height * 0.76f
            drawSamsungDashboardChartFrame(chartTop = chartTop, chartBottom = chartBottom)
            if (points.isEmpty()) return@Canvas

            val values = points.map { it.value }
            val minValue = values.minOrNull() ?: 0.0
            val maxValue = (values.maxOrNull() ?: 1.0).coerceAtLeast(minValue + 1.0)
            when (type) {
                HealthDataType.STEPS,
                HealthDataType.SLEEP,
                HealthDataType.ACTIVE_ENERGY_BURNED,
                HealthDataType.WATER,
                HealthDataType.NUTRITION -> drawSamsungDashboardColumns(
                    values = values,
                    chartTop = chartTop,
                    chartBottom = chartBottom,
                    minValue = 0.0,
                    maxValue = maxValue
                )
                else -> drawSamsungDashboardRangeLine(
                    values = values,
                    chartTop = chartTop,
                    chartBottom = chartBottom,
                    minValue = minValue,
                    maxValue = maxValue
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.firstOrNull()?.label.orEmpty().toSamsungAxisLabel(), color = SamsungMuted, fontSize = 11.sp)
            Text(points.getOrNull(points.size / 2)?.label.orEmpty().toSamsungAxisLabel(), color = SamsungMuted, fontSize = 11.sp)
            Text(points.lastOrNull()?.label.orEmpty().toSamsungAxisLabel(), color = SamsungMuted, fontSize = 11.sp)
        }
    }
}

private fun String.toSamsungAxisLabel(): String {
    val parts = split("-")
    return when (parts.size) {
        3 -> "${parts[1].trimStart('0').ifBlank { "0" }}/${parts[2].trimStart('0').ifBlank { "0" }}"
        2 -> "${parts[1].trimStart('0').ifBlank { "0" }}/${parts[0]}"
        else -> this
    }
}

private fun DrawScope.drawSamsungDashboardChartFrame(chartTop: Float, chartBottom: Float) {
    drawLine(SamsungDivider, Offset(0f, chartTop), Offset(size.width, chartTop), strokeWidth = 2f)
    drawLine(SamsungDivider, Offset(0f, chartBottom), Offset(size.width, chartBottom), strokeWidth = 2f)
    repeat(3) { index ->
        val y = chartTop + (chartBottom - chartTop) * ((index + 1) / 4f)
        drawLine(SamsungDivider.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
    }
}

private fun DrawScope.drawSamsungDashboardColumns(
    values: List<Double>,
    chartTop: Float,
    chartBottom: Float,
    minValue: Double,
    maxValue: Double
) {
    val slotWidth = size.width / values.size.coerceAtLeast(1)
    val barWidth = (slotWidth * 0.28f).coerceIn(5f, 13f)
    values.forEachIndexed { index, value ->
        val normalized = ((value - minValue) / (maxValue - minValue)).toFloat().coerceIn(0f, 1f)
        val barHeight = ((chartBottom - chartTop) * normalized).coerceAtLeast(10f)
        val centerX = slotWidth * index + slotWidth / 2f
        drawRoundRect(
            color = SamsungSleepBlue,
            topLeft = Offset(centerX - barWidth / 2f, chartBottom - barHeight),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(barWidth, barWidth)
        )
    }
}

private fun DrawScope.drawSamsungDashboardRangeLine(
    values: List<Double>,
    chartTop: Float,
    chartBottom: Float,
    minValue: Double,
    maxValue: Double
) {
    val points = values.toSamsungOffsets(chartTop, chartBottom, minValue, maxValue, size.width)
    points.forEachIndexed { index, offset ->
        val highlight = index % 7 == 0 && values.size > 8
        drawLine(
            color = if (highlight) SamsungSleepBlue else Color(0xFF5D5D62),
            start = Offset(offset.x, offset.y - 28f),
            end = Offset(offset.x, offset.y + 28f),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
    }
    if (points.size == 1) {
        drawCircle(SamsungSleepBlue, radius = 4f, center = points.first())
        return
    }
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { point -> lineTo(point.x, point.y) }
    }
    drawPath(path = path, color = Color(0xFF888B90), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
}

private fun List<Double>.toSamsungOffsets(
    chartTop: Float,
    chartBottom: Float,
    minValue: Double,
    maxValue: Double,
    width: Float
): List<Offset> {
    if (isEmpty()) return emptyList()
    val denominator = (size - 1).coerceAtLeast(1).toFloat()
    return mapIndexed { index, value ->
        val x = width * (index / denominator)
        val normalized = ((value - minValue) / (maxValue - minValue)).toFloat().coerceIn(0f, 1f)
        val y = chartBottom - normalized * (chartBottom - chartTop)
        Offset(x, y)
    }
}

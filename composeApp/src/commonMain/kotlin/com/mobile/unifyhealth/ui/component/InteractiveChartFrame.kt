package com.mobile.unifyhealth.ui.component

import com.mobile.unifyhealth.domain.*
import com.mobile.unifyhealth.model.*
import com.mobile.unifyhealth.ui.theme.*
import com.mobile.unifyhealth.util.*

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mobile.unifyhealth.model.HealthDataType
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
internal fun InteractiveChartFrame(
    type: HealthDataType,
    points: List<ChartPoint>,
    modifier: Modifier,
    chart: @Composable () -> Unit
) {
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val markerColor = type.chartMarkerColor()

    Box(
        modifier = modifier.pointerInput(points) {
            awaitEachGesture {
                if (points.isEmpty()) return@awaitEachGesture

                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                selectedIndex = down.position.x.nearestPointIndex(points.size, size.width.toFloat())
                down.consume()

                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val activeChange = event.changes.firstOrNull { it.pressed } ?: break
                    selectedIndex = activeChange.position.x.nearestPointIndex(points.size, size.width.toFloat())
                    activeChange.consume()
                }
            }
        }
    ) {
        chart()

        val index = selectedIndex
        if (index != null && points.isNotEmpty()) {
            ChartMarkerOverlay(
                type = type,
                points = points,
                selectedIndex = index.coerceIn(0, points.lastIndex),
                markerColor = markerColor,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
private fun ChartMarkerOverlay(
    type: HealthDataType,
    points: List<ChartPoint>,
    selectedIndex: Int,
    markerColor: Color,
    modifier: Modifier
) {
    val point = points[selectedIndex]
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val x = selectedIndex.indexX(points.size, size.width)
            val y = type.markerY(point.value, points, size.height)
            drawLine(
                color = markerColor.copy(alpha = 0.72f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 3f
            )
            drawCircle(
                color = Color.White,
                radius = 10f,
                center = Offset(x, y)
            )
            drawCircle(
                color = markerColor,
                radius = 7f,
                center = Offset(x, y)
            )
        }

        Surface(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(8.dp),
            shadowElevation = 3.dp
        ) {
            Text(
                text = "${point.label}  ${type.formatMarkerValue(point.value)}",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun Float.nearestPointIndex(pointCount: Int, width: Float): Int {
    if (pointCount <= 1 || width <= 0f) return 0
    val step = width / (pointCount - 1)
    return (this / step).roundToInt().coerceIn(0, pointCount - 1)
}

private fun Int.indexX(pointCount: Int, width: Float): Float =
    if (pointCount <= 1) width / 2f else this * (width / (pointCount - 1))

private fun HealthDataType.markerY(value: Double, points: List<ChartPoint>, height: Float): Float {
    return when (this) {
        HealthDataType.STEPS, HealthDataType.SLEEP -> {
            val maxValue = max(points.maxOf { it.value }, 1.0)
            height - ((value / maxValue).toFloat() * height)
        }
        else -> {
            val maxValue = max(points.maxOf { it.value }, 1.0)
            val minValue = points.minOf { it.value }
            val span = max(maxValue - minValue, 1.0)
            height - (((value - minValue) / span).toFloat() * height)
        }
    }.coerceIn(0f, height)
}

private fun HealthDataType.formatMarkerValue(value: Double): String = when (this) {
    HealthDataType.STEPS -> value.formatWhole()
    HealthDataType.HEART_RATE -> "${value.roundToInt()} bpm"
    HealthDataType.OXYGEN_SATURATION -> "${value.formatDecimal()}%"
    HealthDataType.SLEEP -> "${value.formatDecimal()}h"
    else -> value.formatDecimal()
}

private fun HealthDataType.chartMarkerColor(): Color = when (this) {
    HealthDataType.STEPS -> Color(0xFF17423A)
    HealthDataType.HEART_RATE -> Color(0xFFE97058)
    HealthDataType.OXYGEN_SATURATION -> Color(0xFF4267A1)
    HealthDataType.SLEEP -> Color(0xFF6F5AA8)
    else -> Color(0xFF17423A)
}

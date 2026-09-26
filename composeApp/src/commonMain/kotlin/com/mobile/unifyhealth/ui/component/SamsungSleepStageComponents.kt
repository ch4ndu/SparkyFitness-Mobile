package com.mobile.unifyhealth.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.SamsungSleepMovementMark
import com.mobile.unifyhealth.model.SamsungSleepSessionRenderState
import com.mobile.unifyhealth.model.SamsungSleepStage
import com.mobile.unifyhealth.model.SamsungSleepStageSegment
import com.mobile.unifyhealth.ui.theme.SamsungDeep
import com.mobile.unifyhealth.ui.theme.SamsungDivider
import com.mobile.unifyhealth.ui.theme.SamsungMuted
import com.mobile.unifyhealth.ui.theme.SamsungText
import com.mobile.unifyhealth.util.formattedClockTime
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun SamsungSleepStageDetailCard(
    sessions: List<HealthData.SleepSession>,
    selectedSessionIndex: Int,
    onSelectedSessionIndexChange: (Int) -> Unit,
    selectedSession: HealthData.SleepSession?,
    selectedSessionRenderState: SamsungSleepSessionRenderState?
) {
    SamsungSleepCard {
        if (sessions.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                sessions.forEachIndexed { index, session ->
                    SleepSessionPill(
                        label = "${session.startTime.formattedClockTime()} - ${session.endTime.formattedClockTime()}",
                        selected = index == selectedSessionIndex,
                        onClick = { onSelectedSessionIndexChange(index) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            selectedSession?.let { session ->
                SleepSessionPill(
                    label = "${session.startTime.formattedClockTime()} - ${session.endTime.formattedClockTime()}",
                    selected = true,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(0.48f)
                )
            }
        }
        SamsungSectionTitle("Sleep stages")
        SamsungSleepStageTimeline(
            segments = selectedSessionRenderState?.stageSegments.orEmpty(),
            modifier = Modifier.fillMaxWidth().height(124.dp)
        )
        selectedSessionRenderState?.let { renderState ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(renderState.session.startTime.formattedClockTime(), color = SamsungMuted, fontSize = 11.25f.sp)
                Text(renderState.midpoint.formattedClockTime(), color = SamsungMuted, fontSize = 11.25f.sp)
                Text(renderState.session.endTime.formattedClockTime(), color = SamsungMuted, fontSize = 11.25f.sp)
            }
        }
        SamsungDividerLineWide()
        SamsungMovementStrip(
            marks = selectedSessionRenderState?.movementMarks.orEmpty(),
            modifier = Modifier.fillMaxWidth().height(44.dp)
        )
        Text("Movement", color = SamsungMuted, fontSize = fontSizeSamsungBodyLocal())
        selectedSessionRenderState?.stageRows.orEmpty().forEach { row ->
            SamsungStagePercentRow(row)
        }
    }
}

@Composable
private fun SleepSessionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(if (selected) Color(0xFF3B3B40) else Color.Transparent, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) SamsungText else SamsungMuted.copy(alpha = 0.35f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = fontSizeSamsungBodyLocal()
        )
    }
}

@Composable
internal fun SamsungSleepStageTimeline(
    segments: List<SamsungSleepStageSegment>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val chartTop = size.height * 0.06f
        val chartBottom = size.height * 0.92f
        val chartHeight = chartBottom - chartTop
        drawSamsungStageGrid(chartTop = chartTop, chartBottom = chartBottom)
        if (segments.isEmpty()) return@Canvas
        drawStageConnectors(segments = segments, chartTop = chartTop, chartHeight = chartHeight)
        drawSleepStageBands(segments = segments, chartTop = chartTop, chartHeight = chartHeight)
        drawAwakeTicks(segments = segments, chartTop = chartTop, chartHeight = chartHeight)
        listOf(0f, 0.33f, 0.66f, 1f).forEach { fraction ->
            val x = size.width * fraction
            drawLine(
                color = SamsungMuted,
                start = Offset(x, chartBottom),
                end = Offset(x, chartBottom + 12f),
                strokeWidth = 2f
            )
        }
    }
}

@Composable
internal fun SamsungMovementStrip(
    marks: List<SamsungSleepMovementMark>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        val baseline = size.height * 0.54f
        drawLine(
            color = SamsungMuted.copy(alpha = 0.68f),
            start = Offset(0f, baseline),
            end = Offset(size.width, baseline),
            strokeWidth = 2f
        )
        marks.forEach { mark ->
            val height = (size.height * (0.12f + mark.intensity * 0.34f)).coerceIn(5f, size.height * 0.46f)
            val width = (size.width * mark.widthFraction).coerceIn(2f, 4f)
            drawRoundRect(
                color = SamsungDeep.copy(alpha = 0.22f + mark.intensity * 0.28f),
                topLeft = Offset((size.width * mark.fraction - width / 2f).coerceIn(0f, size.width - width), baseline - height),
                size = Size(width, height),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
    }
}

@Composable
private fun SamsungDividerLineWide() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(SamsungDivider.copy(alpha = 0.7f)))
}

private fun fontSizeSamsungBodyLocal(): TextUnit = 12.75f.sp

private fun DrawScope.drawSamsungStageGrid(chartTop: Float, chartBottom: Float) {
    val chartHeight = chartBottom - chartTop
    repeat(5) { index ->
        val y = chartTop + chartHeight * (index / 4f)
        if (index == 0 || index == 4) {
            drawLine(
                color = SamsungDivider.copy(alpha = 0.9f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2f
            )
        } else {
            drawDashedHorizontalLine(y = y)
        }
    }
    drawDashedVerticalLine(x = 0f, chartTop = chartTop, chartBottom = chartBottom)
    drawDashedVerticalLine(x = size.width, chartTop = chartTop, chartBottom = chartBottom)
}

private fun DrawScope.drawDashedHorizontalLine(y: Float) {
    val dashWidth = 4f
    val gapWidth = 9f
    var x = 0f
    while (x < size.width) {
        drawLine(
            color = SamsungDivider.copy(alpha = 0.55f),
            start = Offset(x, y),
            end = Offset(min(x + dashWidth, size.width), y),
            strokeWidth = 1.4f
        )
        x += dashWidth + gapWidth
    }
}

private fun DrawScope.drawDashedVerticalLine(x: Float, chartTop: Float, chartBottom: Float) {
    val dashHeight = 4f
    val gapHeight = 9f
    var y = chartTop
    while (y < chartBottom) {
        drawLine(
            color = SamsungDivider.copy(alpha = 0.45f),
            start = Offset(x, y),
            end = Offset(x, min(y + dashHeight, chartBottom)),
            strokeWidth = 1.2f
        )
        y += dashHeight + gapHeight
    }
}

private fun DrawScope.drawStageConnectors(
    segments: List<SamsungSleepStageSegment>,
    chartTop: Float,
    chartHeight: Float
) {
    val sleepSegments = segments.filter { it.stage != SamsungSleepStage.Awake }
    sleepSegments.zipWithNext().forEach { (previous, next) ->
        val x = (next.startFraction * size.width).coerceIn(0f, size.width)
        val previousCenter = previous.stage.stageCenter(chartTop, chartHeight)
        val nextCenter = next.stage.stageCenter(chartTop, chartHeight)
        if (previousCenter == nextCenter) return@forEach
        val top = min(previousCenter, nextCenter) - SamsungStageBandHeightPx / 2f
        val height = kotlin.math.abs(nextCenter - previousCenter) + SamsungStageBandHeightPx
        drawRoundRect(
            color = next.stage.color.copy(alpha = 0.72f),
            topLeft = Offset((x - SamsungStageConnectorWidthPx / 2f).coerceIn(0f, size.width - SamsungStageConnectorWidthPx), top),
            size = Size(SamsungStageConnectorWidthPx, height),
            cornerRadius = CornerRadius(5f, 5f)
        )
    }
}

private fun DrawScope.drawSleepStageBands(
    segments: List<SamsungSleepStageSegment>,
    chartTop: Float,
    chartHeight: Float
) {
    segments
        .filter { it.stage != SamsungSleepStage.Awake }
        .forEach { segment ->
            val x = (segment.startFraction * size.width).coerceIn(0f, size.width)
            val width = max((segment.endFraction - segment.startFraction) * size.width, 7f)
                .coerceAtMost(size.width - x)
            if (width <= 0f) return@forEach
            val y = segment.stage.stageCenter(chartTop, chartHeight) - SamsungStageBandHeightPx / 2f
            drawRoundRect(
                color = segment.stage.color,
                topLeft = Offset(x, y),
                size = Size(width, SamsungStageBandHeightPx),
                cornerRadius = CornerRadius(9f, 9f)
            )
        }
}

private fun DrawScope.drawAwakeTicks(
    segments: List<SamsungSleepStageSegment>,
    chartTop: Float,
    chartHeight: Float
) {
    val tickTop = chartTop + chartHeight * 0.11f
    val tickHeight = chartHeight * 0.11f
    segments
        .filter { it.stage == SamsungSleepStage.Awake }
        .forEach { segment ->
            val x = (segment.startFraction * size.width).coerceIn(0f, size.width)
            val width = max(segment.durationFraction * size.width, 3f).coerceAtMost(8f)
            drawRoundRect(
                color = segment.stage.color,
                topLeft = Offset((x - width / 2f).coerceIn(0f, size.width - width), tickTop),
                size = Size(width, tickHeight),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
}

private fun SamsungSleepStage.stageCenter(chartTop: Float, chartHeight: Float): Float =
    when (this) {
        SamsungSleepStage.Awake -> chartTop + chartHeight * 0.12f
        SamsungSleepStage.Rem -> chartTop + chartHeight * 0.37f
        SamsungSleepStage.Light -> chartTop + chartHeight * 0.60f
        SamsungSleepStage.Deep -> chartTop + chartHeight * 0.82f
    }

private const val SamsungStageBandHeightPx = 34f
private const val SamsungStageConnectorWidthPx = 4.5f

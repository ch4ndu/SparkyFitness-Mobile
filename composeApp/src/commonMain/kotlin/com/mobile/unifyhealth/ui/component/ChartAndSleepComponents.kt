@file:OptIn(ExperimentalMaterial3Api::class)

package com.mobile.unifyhealth.ui.component

import com.mobile.unifyhealth.domain.*
import com.mobile.unifyhealth.model.*
import com.mobile.unifyhealth.ui.theme.*
import com.mobile.unifyhealth.util.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.HealthDataType
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.days


@Composable
internal fun MetricChart(
    type: HealthDataType,
    points: List<ChartPoint>,
    modifier: Modifier
) {
    if (points.isEmpty()) {
        EmptyChart(modifier)
        return
    }
    VicoMetricChart(type, points, modifier)
}

@Composable
internal fun EmptyChart(modifier: Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("No chart data", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun SleepStageBreakdown(stages: List<ChartPoint>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader("Sleep stages", if (stages.isEmpty()) "Unavailable" else "${stages.size} stages")
            if (stages.isEmpty()) {
                Text(
                    "Stage details are not present in the synced sleep records.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                SleepStageTimeline(stages, Modifier.fillMaxWidth().height(42.dp))
                stages.forEach { stage ->
                    SleepStageRow(
                        stage = stage,
                        totalHours = stages.sumOf { it.value }
                    )
                }
            }
        }
    }
}

@Composable
internal fun SleepStageTimeline(stages: List<ChartPoint>, modifier: Modifier = Modifier) {
    val total = max(stages.sumOf { it.value }, 1.0)
    Canvas(modifier = modifier) {
        var startX = 0f
        stages.forEach { stage ->
            val width = (size.width * (stage.value / total)).toFloat()
            drawRoundRect(
                color = stage.label.sleepStageColor(),
                topLeft = androidx.compose.ui.geometry.Offset(startX, 0f),
                size = Size(width, size.height),
                cornerRadius = CornerRadius(10f, 10f)
            )
            startX += width
        }
    }
}

@Composable
internal fun SleepStageRow(stage: ChartPoint, totalHours: Double) {
    val percentage = if (totalHours <= 0.0) 0 else ((stage.value / totalHours) * 100).toInt()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(stage.label.sleepStageColor(), CircleShape)
                )
                Text(stage.label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "${stage.value.formatDecimal()}h / $percentage%",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun SleepCorrelationSection(insight: SleepCorrelationInsight?) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeader(
                "During sleep",
                insight?.sessions?.size?.let { "$it sessions" } ?: "Unavailable"
            )
            if (insight == null || insight.sessions.isEmpty()) {
                Text(
                    "Sleep sessions are needed before heart rate and oxygen can be matched to the night.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CorrelationMetricTile(
                    modifier = Modifier.weight(1f),
                    title = "Avg heart rate",
                    summary = insight.overallHeartRate,
                    unit = "bpm",
                    color = metricColor(HealthDataType.HEART_RATE)
                )
                CorrelationMetricTile(
                    modifier = Modifier.weight(1f),
                    title = "Avg SpO2",
                    summary = insight.overallOxygenSaturation,
                    unit = "%",
                    color = metricColor(HealthDataType.OXYGEN_SATURATION)
                )
            }

            if (!insight.hasAnyData) {
                Text(
                    "No heart rate or oxygen samples overlap the synced sleep sessions yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            insight.sessions.take(5).forEach { session ->
                SleepSessionCorrelationCard(session)
            }
        }
    }
}

@Composable
internal fun CorrelationMetricTile(
    modifier: Modifier = Modifier,
    title: String,
    summary: MetricRangeSummary,
    unit: String,
    color: Color
) {
    Surface(
        modifier = modifier.height(104.dp),
        color = color.copy(alpha = 0.11f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                summary.primaryLabel(unit),
                style = MaterialTheme.typography.titleLarge,
                color = color,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                summary.rangeLabel(unit),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun SleepSessionCorrelationCard(session: SleepSessionCorrelation) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(session.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        session.timeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(session.durationMinutes.formatDuration(), fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactCorrelationStat(
                    modifier = Modifier.weight(1f),
                    label = "Heart rate",
                    value = session.heartRate.primaryLabel("bpm")
                )
                CompactCorrelationStat(
                    modifier = Modifier.weight(1f),
                    label = "Oxygen",
                    value = session.oxygenSaturation.primaryLabel("%")
                )
            }

            val meaningfulStages = session.stages.filter { it.heartRate.hasData || it.oxygenSaturation.hasData }
            if (meaningfulStages.isNotEmpty()) {
                meaningfulStages.forEach { stage ->
                    SleepStageCorrelationRow(stage)
                }
            } else {
                Text(
                    "No overlapping vitals for the individual sleep stages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun CompactCorrelationStat(modifier: Modifier = Modifier, label: String, value: String) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun SleepStageCorrelationRow(stage: SleepStageCorrelation) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(stage.stage.sleepStageColor(), CircleShape)
        )
        Text(
            stage.stage,
            modifier = Modifier.weight(0.9f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            stage.durationMinutes.formatDuration(),
            modifier = Modifier.weight(0.8f),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            stage.heartRate.primaryLabel("bpm"),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            stage.oxygenSaturation.primaryLabel("%"),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


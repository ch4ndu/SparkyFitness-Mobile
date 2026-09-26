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
internal fun SamsungHomeHeader(
    isConnected: Boolean,
    isServiceAvailable: Boolean,
    isSyncing: Boolean,
    statusMessage: String,
    onConnect: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Samsung Health",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPillDark(
                    label = when {
                        isConnected -> "Connected"
                        !isServiceAvailable -> "Unavailable"
                        else -> "Setup needed"
                    },
                    active = isConnected
                )
                if (isSyncing) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            }
        }
        Text(
            statusMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!isConnected && isServiceAvailable) {
            Button(onClick = onConnect, shape = RoundedCornerShape(999.dp)) {
                Text("Connect health data", fontWeight = FontWeight.SemiBold)
            }
        } else if (isConnected) {
            OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(999.dp)) {
                Text("Refresh")
            }
        }
    }
}

@Composable
internal fun SamsungRestPromoCard() {
    SamsungHomeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "MAKE YOUR REST COUNT",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Daytime exercise leads to better sleep and recovery.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(
                        Brush.linearGradient(listOf(SamsungSleepBlue, SamsungAwake)),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("Zz", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.outline, CircleShape))
        }
    }
}

@Composable
internal fun SamsungEnergyScoreCard(
    sleep: SleepDetailsSummary,
    heart: MetricInsight
) {
    val score = sleep.sleepScore ?: 74
    val delta = if (score >= 70) "8" else "19"
    SamsungHomeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        score.toString(),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text("▼ $delta", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("Energy score", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Latest heart ${heart.value}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SamsungMoodBlob(attention = score < 65)
        }
    }
}

@Composable
internal fun SamsungActivityCard(
    steps: MetricInsight,
    activity: MetricInsight,
    calories: MetricInsight,
    onClick: () -> Unit
) {
    SamsungHomeCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SamsungActivityLine(color = Color(0xFF00D66F), value = steps.value, label = "steps")
                SamsungActivityLine(color = Color(0xFF55A9FF), value = activity.value, label = "active")
                SamsungActivityLine(color = Color(0xFFFF3D95), value = calories.value, label = "Cal")
            }
            SamsungActivityRings(modifier = Modifier.size(122.dp))
        }
    }
}

@Composable
internal fun SamsungActivityLine(color: Color, value: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(38.dp).background(color, CircleShape))
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun SamsungActivityRings(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 14f
        val base = Size(size.width - stroke, size.height - stroke)
        val topLeft = androidx.compose.ui.geometry.Offset(stroke / 2f, stroke / 2f)
        drawArc(Color(0xFF0F472D), -90f, 360f, false, topLeft, base, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        drawArc(Color(0xFF00D66F), -88f, 295f, false, topLeft, base, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        val midInset = 20f
        drawArc(
            Color(0xFF22345A),
            -70f,
            360f,
            false,
            androidx.compose.ui.geometry.Offset(topLeft.x + midInset, topLeft.y + midInset),
            Size(base.width - midInset * 2, base.height - midInset * 2),
            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke)
        )
        drawArc(
            Color(0xFF55A9FF),
            -70f,
            250f,
            false,
            androidx.compose.ui.geometry.Offset(topLeft.x + midInset, topLeft.y + midInset),
            Size(base.width - midInset * 2, base.height - midInset * 2),
            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke)
        )
        val innerInset = 40f
        drawArc(
            Color(0xFF4A1832),
            -45f,
            360f,
            false,
            androidx.compose.ui.geometry.Offset(topLeft.x + innerInset, topLeft.y + innerInset),
            Size(base.width - innerInset * 2, base.height - innerInset * 2),
            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke)
        )
        drawArc(
            Color(0xFFFF3D95),
            -45f,
            205f,
            false,
            androidx.compose.ui.geometry.Offset(topLeft.x + innerInset, topLeft.y + innerInset),
            Size(base.width - innerInset * 2, base.height - innerInset * 2),
            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke)
        )
    }
}

@Composable
internal fun SamsungDashboardRangeCard(
    selectedRange: DashboardRange,
    onRangeSelected: (DashboardRange) -> Unit
) {
    SamsungHomeCard {
        SectionHeader("Range", selectedRange.detail)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DashboardRange.entries) { range ->
                FilterChip(
                    selected = selectedRange == range,
                    onClick = { onRangeSelected(range) },
                    label = { Text(range.label) },
                    shape = RoundedCornerShape(999.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SamsungCardAlt,
                        selectedLabelColor = SamsungText,
                        containerColor = MaterialTheme.colorScheme.background,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedRange == range,
                        borderColor = MaterialTheme.colorScheme.outline,
                        selectedBorderColor = SamsungSleepBlue
                    )
                )
            }
        }
    }
}

@Composable
internal fun SamsungLatestExerciseCard(fitness: FitnessDetailsSummary) {
    SamsungHomeCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Latest exercise", fitness.latestWorkout?.let { it.startTime.formattedTime() } ?: "No workout")
            if (fitness.latestWorkout == null) {
                Text(
                    "Start or sync a workout to see Samsung Health-style exercise feedback here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            fitness.latestWorkout.name.ifBlank { "Workout" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${fitness.workoutCount} workouts in range",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        fitness.latestWorkout.durationMinutes.formatDuration(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = metricColor(HealthDataType.EXERCISE),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
internal fun SamsungDailyGoalsGrid(
    steps: MetricInsight,
    energy: MetricInsight,
    water: MetricInsight,
    food: MetricInsight
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader("Daily goals", "Steps, activity, water, food")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InsightTile("Steps", steps.value, "Movement", metricColor(HealthDataType.STEPS), Modifier.weight(1f))
            InsightTile("Activity", energy.value, "Active burn", metricColor(HealthDataType.ACTIVE_ENERGY_BURNED), Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InsightTile("Water", water.value, "Hydration", metricColor(HealthDataType.WATER), Modifier.weight(1f))
            InsightTile("Food", food.value, "Nutrition", metricColor(HealthDataType.NUTRITION), Modifier.weight(1f))
        }
    }
}

@Composable
internal fun SamsungSleepDetailPanel(summary: SleepDetailsSummary, onClick: () -> Unit) {
    SamsungHomeCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Sleep", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        summary.sleepScore?.let { "Score $it / ${summary.consistencyLabel}" } ?: "Tap for Samsung sleep details",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    summary.latestSession?.durationMinutes?.formatDuration() ?: "--",
                    style = MaterialTheme.typography.titleLarge,
                    color = metricColor(HealthDataType.SLEEP),
                    fontWeight = FontWeight.Bold
                )
            }
            if (summary.stageTotals.isNotEmpty()) {
                SleepStageTimeline(summary.stageTotals, Modifier.fillMaxWidth().height(34.dp))
                summary.stageTotals.take(4).forEach { stage ->
                    SleepStageRow(stage = stage, totalHours = summary.stageTotals.sumOf { it.value })
                }
            } else {
                Text(
                    "Tap to open the Samsung Health-style sleep dashboard with stages, score factors, vitals, and guidance.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun SamsungHomeCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

@Composable
internal fun SamsungMoodBlob(attention: Boolean) {
    Box(
        modifier = Modifier
            .size(92.dp)
            .background(if (attention) Color(0xFFFFA31A) else Color(0xFFFFD900), RoundedCornerShape(32.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(if (attention) "•  •\n  -" else "•  •\n  ⌣", color = Color(0xFF4A3210), fontWeight = FontWeight.Bold)
    }
}

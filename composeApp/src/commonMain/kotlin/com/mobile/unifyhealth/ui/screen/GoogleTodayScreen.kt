package com.mobile.unifyhealth.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mobile.unifyhealth.model.DashboardMetricState
import com.mobile.unifyhealth.model.DashboardRange
import com.mobile.unifyhealth.model.HealthDataType
import com.mobile.unifyhealth.model.MetricInsight
import com.mobile.unifyhealth.model.SleepDetailsSummary
import com.mobile.unifyhealth.model.dashboardTypes
import com.mobile.unifyhealth.ui.component.DashboardMetricCard
import com.mobile.unifyhealth.ui.component.GoogleHealthHero
import com.mobile.unifyhealth.ui.component.InsightTile
import com.mobile.unifyhealth.ui.component.RangeSelector
import com.mobile.unifyhealth.ui.component.SectionHeader
import com.mobile.unifyhealth.ui.component.TodayCoachCard
import com.mobile.unifyhealth.ui.component.metricColor
import com.mobile.unifyhealth.util.formatDuration

@Composable
internal fun GoogleTodayScreen(
    paddingValues: PaddingValues,
    isConnected: Boolean,
    isServiceAvailable: Boolean,
    isSyncing: Boolean,
    statusMessage: String,
    selectedRange: DashboardRange,
    metrics: Map<HealthDataType, DashboardMetricState>,
    stepsInsight: MetricInsight,
    sleepInsight: MetricInsight,
    sleepDetails: SleepDetailsSummary,
    heartInsight: MetricInsight,
    oxygenInsight: MetricInsight,
    onRangeSelected: (DashboardRange) -> Unit,
    onConnect: () -> Unit,
    onRefresh: () -> Unit,
    onOpenMetric: (HealthDataType) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(paddingValues),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GoogleHealthHero(
                isConnected = isConnected,
                isServiceAvailable = isServiceAvailable,
                isSyncing = isSyncing,
                statusMessage = statusMessage,
                title = "Your day, connected",
                detail = selectedRange.detail,
                onConnect = onConnect,
                onRefresh = onRefresh
            )
        }
        item {
                TodayCoachCard(
                    sleepScore = sleepDetails.sleepScore,
                    stepsValue = stepsInsight.value,
                    heartValue = heartInsight.value,
                    oxygenValue = oxygenInsight.value
                )
        }
        item {
            RangeSelector(selectedRange = selectedRange, onRangeSelected = onRangeSelected)
        }
        item {
            SectionHeader("Today", "Pinned metrics")
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InsightTile("Steps", stepsInsight.value, stepsInsight.subtitle, metricColor(HealthDataType.STEPS), Modifier.weight(1f))
                InsightTile(
                    "Sleep",
                    sleepDetails.latestSession?.durationMinutes?.formatDuration() ?: "No data",
                    sleepDetails.consistencyLabel,
                    metricColor(HealthDataType.SLEEP),
                    Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InsightTile("Heart", heartInsight.value, "Latest reading", metricColor(HealthDataType.HEART_RATE), Modifier.weight(1f))
                InsightTile("SpO2", oxygenInsight.value, "Blood oxygen", metricColor(HealthDataType.OXYGEN_SATURATION), Modifier.weight(1f))
            }
        }
        item {
            SectionHeader("Trends", "Tap for details")
        }
        items(dashboardTypes) { type ->
            DashboardMetricCard(
                state = metrics[type] ?: DashboardMetricState(type),
                insight = when (type) {
                    HealthDataType.STEPS -> stepsInsight
                    HealthDataType.HEART_RATE -> heartInsight
                    HealthDataType.OXYGEN_SATURATION -> oxygenInsight
                    HealthDataType.SLEEP -> sleepInsight
                    else -> stepsInsight
                },
                onClick = { onOpenMetric(type) }
            )
        }
    }
}

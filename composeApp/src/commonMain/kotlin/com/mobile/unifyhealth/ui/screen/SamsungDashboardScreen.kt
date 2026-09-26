package com.mobile.unifyhealth.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mobile.unifyhealth.model.DashboardMetricState
import com.mobile.unifyhealth.model.DashboardRange
import com.mobile.unifyhealth.model.HealthDataType
import com.mobile.unifyhealth.ui.component.SamsungActivityCard
import com.mobile.unifyhealth.ui.component.SamsungDashboardRangeCard
import com.mobile.unifyhealth.ui.component.SamsungDashboardMetricCard
import com.mobile.unifyhealth.ui.component.SamsungEnergyScoreCard
import com.mobile.unifyhealth.ui.component.SamsungHomeHeader
import com.mobile.unifyhealth.ui.component.SamsungLatestExerciseCard
import com.mobile.unifyhealth.ui.component.SamsungRestPromoCard
import com.mobile.unifyhealth.ui.component.SamsungSleepDetailPanel
import com.mobile.unifyhealth.ui.component.SectionHeader
import com.mobile.unifyhealth.viewmodel.DashboardDerivedState
import com.mobile.unifyhealth.viewmodel.emptyMetricInsight

@Composable
internal fun SamsungDashboardScreen(
    paddingValues: PaddingValues,
    isConnected: Boolean,
    isServiceAvailable: Boolean,
    isSyncing: Boolean,
    statusMessage: String,
    selectedRange: DashboardRange,
    metrics: Map<HealthDataType, DashboardMetricState>,
    derivedDashboard: DashboardDerivedState,
    onRangeSelected: (DashboardRange) -> Unit,
    onConnect: () -> Unit,
    onRefresh: () -> Unit,
    onOpenMetric: (HealthDataType) -> Unit,
    onOpenSamsungSleep: () -> Unit,
    onBrowseAll: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(paddingValues),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SamsungHomeHeader(
                isConnected = isConnected,
                isServiceAvailable = isServiceAvailable,
                isSyncing = isSyncing,
                statusMessage = statusMessage,
                onConnect = onConnect,
                onRefresh = onRefresh
            )
        }
        item {
            SamsungRestPromoCard()
        }
        item {
            SamsungEnergyScoreCard(
                sleep = derivedDashboard.sleepDetails,
                heart = derivedDashboard.metricInsights[HealthDataType.HEART_RATE] ?: emptyMetricInsight(HealthDataType.HEART_RATE)
            )
        }
        item {
            SamsungActivityCard(
                steps = derivedDashboard.metricInsights[HealthDataType.STEPS] ?: emptyMetricInsight(HealthDataType.STEPS),
                activity = derivedDashboard.metricInsights[HealthDataType.EXERCISE] ?: emptyMetricInsight(HealthDataType.EXERCISE),
                calories = derivedDashboard.metricInsights[HealthDataType.ACTIVE_ENERGY_BURNED]
                    ?: emptyMetricInsight(HealthDataType.ACTIVE_ENERGY_BURNED),
                onClick = { onOpenMetric(HealthDataType.STEPS) }
            )
        }
        item {
            SamsungSleepDetailPanel(
                summary = derivedDashboard.sleepDetails,
                onClick = onOpenSamsungSleep
            )
        }
        item {
            SamsungDashboardRangeCard(selectedRange = selectedRange, onRangeSelected = onRangeSelected)
        }
        item {
            SamsungLatestExerciseCard(
                fitness = derivedDashboard.fitnessDetails
            )
        }
        item {
            SectionHeader("Highlights", "Tap a card for details")
        }
        items(
            listOf(
                HealthDataType.STEPS,
                HealthDataType.SLEEP,
                HealthDataType.ACTIVE_ENERGY_BURNED,
                HealthDataType.WATER,
                HealthDataType.NUTRITION,
                HealthDataType.HEART_RATE,
                HealthDataType.OXYGEN_SATURATION
            )
        ) { type ->
            val state = metrics[type] ?: DashboardMetricState(type)
            SamsungDashboardMetricCard(
                state = state,
                insight = derivedDashboard.metricInsights[type] ?: emptyMetricInsight(type),
                onClick = { onOpenMetric(type) }
            )
        }
        item {
            OutlinedButton(
                onClick = onBrowseAll,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Browse every supported health data type")
            }
        }
    }
}

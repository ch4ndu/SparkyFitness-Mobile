package com.mobile.unifyhealth.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mobile.unifyhealth.model.DashboardMetricState
import com.mobile.unifyhealth.model.DashboardRange
import com.mobile.unifyhealth.model.HealthDataType
import com.mobile.unifyhealth.ui.component.DashboardMetricCard
import com.mobile.unifyhealth.ui.component.FitnessPlanSteps
import com.mobile.unifyhealth.ui.component.RangeSelector
import com.mobile.unifyhealth.ui.component.SectionHeader
import com.mobile.unifyhealth.ui.component.WeeklyPlanCard
import com.mobile.unifyhealth.viewmodel.DashboardDerivedState
import com.mobile.unifyhealth.viewmodel.emptyMetricInsight

@Composable
internal fun GoogleFitnessScreen(
    paddingValues: PaddingValues,
    selectedRange: DashboardRange,
    metrics: Map<HealthDataType, DashboardMetricState>,
    derivedDashboard: DashboardDerivedState,
    onRangeSelected: (DashboardRange) -> Unit,
    onOpenMetric: (HealthDataType) -> Unit
) {
    val fitness = derivedDashboard.fitnessDetails
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(paddingValues),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            WeeklyPlanCard(fitness, selectedRange)
        }
        item {
            RangeSelector(selectedRange = selectedRange, onRangeSelected = onRangeSelected)
        }
        item {
            SectionHeader("Plan", "This week")
        }
        item {
            FitnessPlanSteps(fitness)
        }
        item {
            SectionHeader("Fitness metrics", "Activity and effort")
        }
        items(listOf(HealthDataType.EXERCISE, HealthDataType.ACTIVE_ENERGY_BURNED, HealthDataType.STEPS)) { type ->
            DashboardMetricCard(
                state = metrics[type] ?: DashboardMetricState(type),
                insight = derivedDashboard.metricInsights[type] ?: emptyMetricInsight(type),
                onClick = { onOpenMetric(type) }
            )
        }
    }
}

package com.mobile.unifyhealth.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mobile.unifyhealth.model.HealthDataType
import com.mobile.unifyhealth.model.SamsungSleepDashboardState
import com.mobile.unifyhealth.ui.component.SamsungSleepBloodOxygenCard
import com.mobile.unifyhealth.ui.component.SamsungSleepDateRail
import com.mobile.unifyhealth.ui.component.SamsungSleepEmptyCard
import com.mobile.unifyhealth.ui.component.SamsungSleepHeartRateCard
import com.mobile.unifyhealth.ui.component.SamsungSleepRespiratoryRateCard
import com.mobile.unifyhealth.ui.component.SamsungSleepScoreCard
import com.mobile.unifyhealth.ui.component.SamsungSleepSkinTemperatureCard
import com.mobile.unifyhealth.ui.component.SamsungSleepSnoringCard
import com.mobile.unifyhealth.ui.component.SamsungSleepStageDetailCard
import com.mobile.unifyhealth.ui.component.SamsungSleepTimeCard
import com.mobile.unifyhealth.ui.theme.SamsungBlack

@Composable
internal fun SamsungSleepDashboardScreen(
    paddingValues: PaddingValues,
    state: SamsungSleepDashboardState,
    onDaySelected: (Int) -> Unit,
    onSessionSelected: (Int) -> Unit,
    onOpenMetric: (HealthDataType) -> Unit
) {
    val timelineDays = state.timelineDays
    val selectedDay = state.selectedDay

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SamsungBlack)
            .padding(paddingValues)
    ) {
        if (timelineDays.isNotEmpty()) {
            SamsungSleepDateRail(
                days = timelineDays,
                selectedIndex = state.selectedDayIndex,
                targetMinutes = 390,
                onActiveIndexChange = onDaySelected
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 5.dp, end = 5.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            if (selectedDay == null || selectedDay.sessions.isEmpty()) {
                item(key = "empty") {
                    SamsungSleepEmptyCard(onOpenMetric = { onOpenMetric(HealthDataType.SLEEP) })
                }
            } else {
                item(key = "sleep-time") {
                    SamsungSleepTimeCard(day = selectedDay)
                }
                item(key = "sleep-score") {
                    SamsungSleepScoreCard(day = selectedDay)
                }
                item(key = "sleep-stages") {
                    SamsungSleepStageDetailCard(
                        sessions = selectedDay.sessions,
                        selectedSessionIndex = state.selectedSessionIndex,
                        onSelectedSessionIndexChange = onSessionSelected,
                        selectedSession = state.selectedSession,
                        selectedSessionRenderState = state.selectedSessionRenderState
                    )
                }
                item(key = "blood-oxygen") {
                    SamsungSleepBloodOxygenCard(state = state.bloodOxygen)
                }
                item(key = "snoring") {
                    SamsungSleepSnoringCard()
                }
                item(key = "skin-temperature") {
                    SamsungSleepSkinTemperatureCard(state = state.skinTemperature)
                }
                item(key = "heart-rate") {
                    SamsungSleepHeartRateCard(state = state.heartRate)
                }
                item(key = "respiratory-rate") {
                    SamsungSleepRespiratoryRateCard(state = state.respiratoryRate)
                }
            }
        }
    }
}

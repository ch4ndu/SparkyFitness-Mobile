package com.mobile.unifyhealth.model

import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.HealthDataType
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

internal val dashboardTypes = listOf(
    HealthDataType.STEPS,
    HealthDataType.HEART_RATE,
    HealthDataType.OXYGEN_SATURATION,
    HealthDataType.SLEEP
)

internal val homeSyncTypes = listOf(
    HealthDataType.STEPS,
    HealthDataType.ACTIVE_ENERGY_BURNED,
    HealthDataType.EXERCISE,
    HealthDataType.HEART_RATE,
    HealthDataType.OXYGEN_SATURATION,
    HealthDataType.RESPIRATORY_RATE,
    HealthDataType.SLEEP,
    HealthDataType.BODY_TEMPERATURE,
    HealthDataType.WATER,
    HealthDataType.NUTRITION
)

internal enum class DashboardRange(
    val label: String,
    val detail: String,
    val days: Int,
    val bucketMode: BucketMode
) {
    SevenDays("7 days", "Last 7 days", 7, BucketMode.Day),
    Month("Month", "Last 30 days", 30, BucketMode.Day),
    Year("Year", "Last 12 months", 365, BucketMode.Month);

    fun bounds(now: Instant = Clock.System.now()): DateRangeBounds =
        DateRangeBounds(now.minus(days.days), now)
}

internal enum class BucketMode {
    Day,
    Month
}

internal data class DateRangeBounds(
    val start: Instant,
    val end: Instant
)

internal data class DashboardMetricState(
    val type: HealthDataType,
    val isLoading: Boolean = false,
    val data: List<HealthData> = emptyList(),
    val error: String? = null
) {
    val hasData: Boolean get() = data.isNotEmpty()
}

internal data class ChartPoint(
    val label: String,
    val value: Double
)

internal data class StatBlock(
    val label: String,
    val value: String
)

internal data class MetricInsight(
    val title: String,
    val value: String,
    val subtitle: String,
    val stats: List<StatBlock>,
    val chartPoints: List<ChartPoint>,
    val records: List<DataSummary> = emptyList(),
    val sleepStages: List<ChartPoint> = emptyList()
)

internal data class DataSummary(
    val title: String,
    val value: String,
    val detail: String,
    val timeLabel: String
)

internal data class MetricRangeSummary(
    val average: Double?,
    val minimum: Double?,
    val maximum: Double?,
    val latest: Double?,
    val sampleCount: Int
) {
    val hasData: Boolean get() = sampleCount > 0
}

internal data class SleepStageCorrelation(
    val stage: String,
    val durationMinutes: Long,
    val heartRate: MetricRangeSummary,
    val oxygenSaturation: MetricRangeSummary
)

internal data class SleepSessionCorrelation(
    val title: String,
    val timeLabel: String,
    val durationMinutes: Long,
    val heartRate: MetricRangeSummary,
    val oxygenSaturation: MetricRangeSummary,
    val stages: List<SleepStageCorrelation>
)

internal data class SleepCorrelationInsight(
    val sessions: List<SleepSessionCorrelation>,
    val overallHeartRate: MetricRangeSummary,
    val overallOxygenSaturation: MetricRangeSummary
) {
    val hasAnyData: Boolean get() = overallHeartRate.hasData || overallOxygenSaturation.hasData
}

internal data class SleepDetailsSummary(
    val latestSession: HealthData.SleepSession?,
    val averageMinutes: Long?,
    val totalMinutes: Long,
    val sessions: Int,
    val stageTotals: List<ChartPoint>,
    val consistencyLabel: String,
    val sleepScore: Int?
)

internal data class FitnessDetailsSummary(
    val steps: Long,
    val activeCalories: Double,
    val exerciseMinutes: Long,
    val workoutCount: Int,
    val latestWorkout: HealthData.ExerciseSession?
)

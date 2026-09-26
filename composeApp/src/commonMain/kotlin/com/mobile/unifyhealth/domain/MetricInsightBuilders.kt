package com.mobile.unifyhealth.domain

import com.mobile.unifyhealth.model.*
import com.mobile.unifyhealth.util.*

import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.HealthDataType
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Instant

internal fun buildMetricInsight(
    type: HealthDataType,
    data: List<HealthData>,
    range: DashboardRange
): MetricInsight = when (type) {
    HealthDataType.STEPS -> buildStepsInsight(data.filterIsInstance<HealthData.Steps>(), range)
    HealthDataType.ACTIVE_ENERGY_BURNED -> buildActiveEnergyInsight(data.filterIsInstance<HealthData.ActiveEnergyBurned>(), range)
    HealthDataType.EXERCISE -> buildExerciseInsight(data.filterIsInstance<HealthData.ExerciseSession>(), range)
    HealthDataType.HEART_RATE -> buildHeartRateInsight(data.filterIsInstance<HealthData.HeartRate>(), range)
    HealthDataType.OXYGEN_SATURATION -> buildOxygenInsight(data.filterIsInstance<HealthData.OxygenSaturation>(), range)
    HealthDataType.SLEEP -> buildSleepInsight(data.filterIsInstance<HealthData.SleepSession>(), range)
    HealthDataType.WATER -> buildWaterInsight(data.filterIsInstance<HealthData.Water>(), range)
    HealthDataType.NUTRITION -> buildNutritionInsight(data.filterIsInstance<HealthData.Nutrition>(), range)
    else -> MetricInsight(
        title = type.displayName(),
        value = "No data",
        subtitle = "Unsupported dashboard metric",
        stats = emptyList(),
        chartPoints = emptyList()
    )
}

private fun buildStepsInsight(
    records: List<HealthData.Steps>,
    range: DashboardRange
): MetricInsight {
    val buckets = records.bucketTotals(range) { it.count.toDouble() }
    val total = records.sumOf { it.count }
    val activeBuckets = buckets.count { it.value > 0.0 }
    val average = if (activeBuckets == 0) 0 else (total / activeBuckets)
    val best = buckets.maxByOrNull { it.value }
    return MetricInsight(
        title = "Steps",
        value = total.formatWhole(),
        subtitle = if (records.isEmpty()) "No step records in ${range.detail.lowercase()}" else "${activeBuckets} active ${range.bucketLabelPlural()}",
        stats = listOf(
            StatBlock("Average", average.formatWhole()),
            StatBlock("Best", best?.value?.formatWhole() ?: "0"),
            StatBlock("Records", records.size.toString())
        ),
        chartPoints = buckets,
        records = records.sortedByDescending { it.startTime }.map { it.summary() }
    )
}

private fun buildActiveEnergyInsight(
    records: List<HealthData.ActiveEnergyBurned>,
    range: DashboardRange
): MetricInsight {
    val buckets = records.bucketTotals(range) { it.calories }
    val total = records.sumOf { it.calories }
    return MetricInsight(
        title = "Active energy",
        value = "${total.roundToInt()} kcal",
        subtitle = if (records.isEmpty()) "No active energy in ${range.detail.lowercase()}" else "${records.size} calorie records",
        stats = listOf(
            StatBlock("Average", "${buckets.map { it.value }.averageDoubleOrNull()?.roundToInt() ?: 0} kcal"),
            StatBlock("Best", "${buckets.maxOfOrNull { it.value }?.roundToInt() ?: 0} kcal"),
            StatBlock("Records", records.size.toString())
        ),
        chartPoints = buckets,
        records = records.sortedByDescending { it.startTime }.map { it.summary() }
    )
}

private fun buildExerciseInsight(
    records: List<HealthData.ExerciseSession>,
    range: DashboardRange
): MetricInsight {
    val buckets = records.bucketTotals(range) { it.durationMinutes.toDouble() }
    val totalMinutes = records.sumOf { it.durationMinutes }
    val latest = records.maxByOrNull { it.startTime }
    return MetricInsight(
        title = "Fitness",
        value = totalMinutes.formatDuration(),
        subtitle = if (records.isEmpty()) "No workouts in ${range.detail.lowercase()}" else "${records.size} workouts logged",
        stats = listOf(
            StatBlock("Workouts", records.size.toString()),
            StatBlock("Average", (if (records.isEmpty()) 0 else totalMinutes / records.size).formatDuration()),
            StatBlock("Latest", latest?.durationMinutes?.formatDuration() ?: "-")
        ),
        chartPoints = buckets,
        records = records.sortedByDescending { it.startTime }.map { it.summary() }
    )
}

private fun buildHeartRateInsight(
    records: List<HealthData.HeartRate>,
    range: DashboardRange
): MetricInsight {
    val samples = records.flatMap { it.samples }.sortedBy { it.time }
    val values = samples.map { it.bpm }
    val average = values.averageLongOrNull()?.roundToInt()
    val latest = samples.lastOrNull()
    return MetricInsight(
        title = "Heart rate",
        value = latest?.let { "${it.bpm} bpm" } ?: "No data",
        subtitle = average?.let { "Average $it bpm across ${samples.size} samples" }
            ?: "No heart rate samples in ${range.detail.lowercase()}",
        stats = listOf(
            StatBlock("Average", average?.let { "$it bpm" } ?: "-"),
            StatBlock("Lowest", values.minOrNull()?.let { "$it bpm" } ?: "-"),
            StatBlock("Peak", values.maxOrNull()?.let { "$it bpm" } ?: "-")
        ),
        chartPoints = samples.map {
            ChartPoint(it.time.bucketLabel(BucketMode.Day), it.bpm.toDouble())
        },
        records = samples.takeLast(25).asReversed().map {
            DataSummary("Heart rate", "${it.bpm} bpm", "Sample", it.time.formattedTime())
        }
    )
}

private fun buildOxygenInsight(
    records: List<HealthData.OxygenSaturation>,
    range: DashboardRange
): MetricInsight {
    val sorted = records.sortedBy { it.time }
    val values = sorted.map { it.percentage.normalizedOxygenPercent() }
    val latest = sorted.lastOrNull()
    return MetricInsight(
        title = "Oxygen saturation",
        value = latest?.let { "${it.percentage.normalizedOxygenPercent().formatDecimal()}%" } ?: "No data",
        subtitle = values.averageDoubleOrNull()?.let { "Average ${it.formatDecimal()}% across ${records.size} readings" }
            ?: "No oxygen saturation readings in ${range.detail.lowercase()}",
        stats = listOf(
            StatBlock("Average", values.averageDoubleOrNull()?.let { "${it.formatDecimal()}%" } ?: "-"),
            StatBlock("Lowest", values.minOrNull()?.let { "${it.formatDecimal()}%" } ?: "-"),
            StatBlock("Highest", values.maxOrNull()?.let { "${it.formatDecimal()}%" } ?: "-")
        ),
        chartPoints = sorted.map {
            ChartPoint(it.time.bucketLabel(BucketMode.Day), it.percentage.normalizedOxygenPercent())
        },
        records = sorted.takeLast(25).asReversed().map { it.summary() }
    )
}

private fun buildWaterInsight(
    records: List<HealthData.Water>,
    range: DashboardRange
): MetricInsight {
    val buckets = records.bucketTotals(range) { it.liters }
    val total = records.sumOf { it.liters }
    return MetricInsight(
        title = "Water",
        value = "${total.formatDecimal()} L",
        subtitle = if (records.isEmpty()) "No water logged in ${range.detail.lowercase()}" else "${records.size} hydration logs",
        stats = listOf(
            StatBlock("Average", "${buckets.map { it.value }.averageDoubleOrNull()?.formatDecimal() ?: "0"} L"),
            StatBlock("Best", "${buckets.maxOfOrNull { it.value }?.formatDecimal() ?: "0"} L"),
            StatBlock("Records", records.size.toString())
        ),
        chartPoints = buckets,
        records = records.sortedByDescending { it.startTime }.map { it.summary() }
    )
}

private fun buildNutritionInsight(
    records: List<HealthData.Nutrition>,
    range: DashboardRange
): MetricInsight {
    val recordsWithCalories = records.filter { it.calories != null }
    val buckets = recordsWithCalories.bucketTotals(range) { it.calories ?: 0.0 }
    val total = recordsWithCalories.sumOf { it.calories ?: 0.0 }
    return MetricInsight(
        title = "Food",
        value = if (recordsWithCalories.isEmpty()) "No data" else "${total.roundToInt()} kcal",
        subtitle = if (records.isEmpty()) "No nutrition logged in ${range.detail.lowercase()}" else "${records.size} meal logs",
        stats = listOf(
            StatBlock("Meals", records.size.toString()),
            StatBlock("Protein", "${records.mapNotNull { it.proteinGrams }.sum().roundToInt()} g"),
            StatBlock("Carbs", "${records.mapNotNull { it.carbsGrams }.sum().roundToInt()} g")
        ),
        chartPoints = buckets,
        records = records.sortedByDescending { it.startTime }.map { it.summary() }
    )
}

internal fun <T : HealthData> List<T>.bucketTotals(
    range: DashboardRange,
    value: (T) -> Double
): List<ChartPoint> =
    groupBy { (it.startTime ?: it.time ?: it.endTime).bucketLabel(range.bucketMode) }
        .map { (label, items) -> ChartPoint(label, items.sumOf(value)) }
        .sortedBy { it.label }

private fun Instant?.bucketLabel(mode: BucketMode): String {
    if (this == null) return "Unknown"
    val local = toLocalDateTime(TimeZone.currentSystemDefault())
    val month = (local.month.ordinal + 1).toString().padStart(2, '0')
    val day = local.day.toString().padStart(2, '0')
    return when (mode) {
        BucketMode.Day -> "${local.year}-$month-$day"
        BucketMode.Month -> "${local.year}-$month"
    }
}

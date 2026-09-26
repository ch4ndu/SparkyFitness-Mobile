package com.mobile.unifyhealth.domain

import com.mobile.unifyhealth.model.*
import com.mobile.unifyhealth.util.*

import com.mobile.unifyhealth.model.HealthData
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt

internal fun buildSleepCorrelationInsight(
    sleepData: List<HealthData>,
    heartRateData: List<HealthData>,
    oxygenData: List<HealthData>
): SleepCorrelationInsight {
    val sleepSessions = sleepData.filterIsInstance<HealthData.SleepSession>().sortedByDescending { it.startTime }
    val heartSamples = heartRateData
        .filterIsInstance<HealthData.HeartRate>()
        .flatMap { it.samples }
        .sortedBy { it.time }
    val oxygenReadings = oxygenData
        .filterIsInstance<HealthData.OxygenSaturation>()
        .sortedBy { it.time }

    val sessions = sleepSessions.map { session ->
        val sessionHeart = heartSamples.filter { it.time in session.startTime..session.endTime }
        val sessionOxygen = oxygenReadings.filter { it.time in session.startTime..session.endTime }
        val stages = session.stages
            .groupBy { it.stage.normalizedSleepStageLabel() }
            .map { (stage, stageItems) ->
                val stageHeart = stageItems.flatMap { stageItem ->
                    heartSamples.filter { it.time in stageItem.startTime..stageItem.endTime }
                }
                val stageOxygen = stageItems.flatMap { stageItem ->
                    oxygenReadings.filter { it.time in stageItem.startTime..stageItem.endTime }
                }
                SleepStageCorrelation(
                    stage = stage,
                    durationMinutes = stageItems.sumOf { it.durationMinutes },
                    heartRate = stageHeart.map { it.bpm.toDouble() }.toMetricRangeSummary(),
                    oxygenSaturation = stageOxygen.map { it.percentage.normalizedOxygenPercent() }.toMetricRangeSummary()
                )
            }
            .sortedWith(compareBy<SleepStageCorrelation> { it.stage.sleepStageSortOrder() }.thenByDescending { it.durationMinutes })

        SleepSessionCorrelation(
            title = "Sleep session",
            timeLabel = "${session.startTime.formattedTime()} - ${session.endTime.formattedTime()}",
            durationMinutes = session.durationMinutes,
            heartRate = sessionHeart.map { it.bpm.toDouble() }.toMetricRangeSummary(),
            oxygenSaturation = sessionOxygen.map { it.percentage.normalizedOxygenPercent() }.toMetricRangeSummary(),
            stages = stages
        )
    }

    val allSleepHeartValues = heartSamples
        .filter { sample -> sleepSessions.any { sample.time in it.startTime..it.endTime } }
        .map { it.bpm.toDouble() }
    val allSleepOxygenValues = oxygenReadings
        .filter { reading -> sleepSessions.any { reading.time in it.startTime..it.endTime } }
        .map { it.percentage.normalizedOxygenPercent() }

    return SleepCorrelationInsight(
        sessions = sessions,
        overallHeartRate = allSleepHeartValues.toMetricRangeSummary(),
        overallOxygenSaturation = allSleepOxygenValues.toMetricRangeSummary()
    )
}

internal fun buildSleepDetailsSummary(sleepData: List<HealthData>): SleepDetailsSummary {
    val sessions = sleepData.filterIsInstance<HealthData.SleepSession>().sortedBy { it.startTime }
    val latest = sessions.lastOrNull()
    val totalMinutes = sessions.sumOf { it.durationMinutes }
    val averageMinutes = sessions.takeIf { it.isNotEmpty() }?.let { totalMinutes / it.size }
    val stageTotals = sessions
        .flatMap { it.stages }
        .groupBy { it.stage.normalizedSleepStageLabel() }
        .map { (stage, items) -> ChartPoint(stage, items.sumOf { it.durationMinutes }.toDouble() / 60.0) }
        .sortedWith(compareBy<ChartPoint> { it.label.sleepStageSortOrder() }.thenByDescending { it.value })
    val sleepScore = latest?.let { estimateSleepScore(it) }
    val consistencyLabel = when {
        sessions.size < 2 -> "More nights needed"
        sessions.map { it.startTime.toLocalDateTime(TimeZone.currentSystemDefault()).hour }.let { hours ->
            val spread = (hours.maxOrNull() ?: 0) - (hours.minOrNull() ?: 0)
            spread <= 1
        } -> "Very consistent"
        sessions.map { it.startTime.toLocalDateTime(TimeZone.currentSystemDefault()).hour }.let { hours ->
            val spread = (hours.maxOrNull() ?: 0) - (hours.minOrNull() ?: 0)
            spread <= 2
        } -> "Mostly consistent"
        else -> "Variable schedule"
    }
    return SleepDetailsSummary(
        latestSession = latest,
        averageMinutes = averageMinutes,
        totalMinutes = totalMinutes,
        sessions = sessions.size,
        stageTotals = stageTotals,
        consistencyLabel = consistencyLabel,
        sleepScore = sleepScore
    )
}

internal fun buildFitnessDetailsSummary(
    stepsData: List<HealthData>,
    energyData: List<HealthData>,
    exerciseData: List<HealthData>
): FitnessDetailsSummary {
    val exercises = exerciseData.filterIsInstance<HealthData.ExerciseSession>().sortedBy { it.startTime }
    return FitnessDetailsSummary(
        steps = stepsData.filterIsInstance<HealthData.Steps>().sumOf { it.count },
        activeCalories = energyData.filterIsInstance<HealthData.ActiveEnergyBurned>().sumOf { it.calories },
        exerciseMinutes = exercises.sumOf { it.durationMinutes },
        workoutCount = exercises.size,
        latestWorkout = exercises.lastOrNull()
    )
}

private fun estimateSleepScore(session: HealthData.SleepSession): Int {
    val durationScore = when {
        session.durationMinutes >= 420 -> 55
        session.durationMinutes >= 360 -> 45
        session.durationMinutes >= 300 -> 34
        else -> 24
    }
    val stageMinutes = session.stages.sumOf { it.durationMinutes }.takeIf { it > 0 } ?: session.durationMinutes
    val deepMinutes = session.stages
        .filter { it.stage.normalizedSleepStageLabel() == "Deep" }
        .sumOf { it.durationMinutes }
    val remMinutes = session.stages
        .filter { it.stage.normalizedSleepStageLabel() == "REM" }
        .sumOf { it.durationMinutes }
    val deepRatio = deepMinutes.toDouble() / stageMinutes
    val remRatio = remMinutes.toDouble() / stageMinutes
    val stageScore = ((deepRatio.coerceAtMost(0.22) / 0.22) * 22 + (remRatio.coerceAtMost(0.25) / 0.25) * 18).roundToInt()
    val awakePenalty = session.stages
        .filter { it.stage.normalizedSleepStageLabel() == "Awake" }
        .sumOf { it.durationMinutes }
        .let { (it / 10).toInt().coerceAtMost(8) }
    return (durationScore + stageScore - awakePenalty).coerceIn(1, 100)
}

internal fun buildSleepInsight(
    records: List<HealthData.SleepSession>,
    range: DashboardRange
): MetricInsight {
    val sorted = records.sortedBy { it.startTime }
    val buckets = sorted.bucketTotals(range) { it.durationMinutes.toDouble() / 60.0 }
    val totalMinutes = sorted.sumOf { it.durationMinutes }
    val averageMinutes = if (sorted.isEmpty()) 0 else totalMinutes / sorted.size
    val latest = sorted.lastOrNull()
    val stages = sorted
        .flatMap { it.stages }
        .groupBy { it.stage.normalizedSleepStageLabel() }
        .map { (stage, items) -> ChartPoint(stage, items.sumOf { it.durationMinutes }.toDouble() / 60.0) }
        .sortedWith(compareBy<ChartPoint> { it.label.sleepStageSortOrder() }.thenByDescending { it.value })
    return MetricInsight(
        title = "Sleep",
        value = latest?.durationMinutes?.formatDuration() ?: "No data",
        subtitle = if (sorted.isEmpty()) {
            "No sleep sessions in ${range.detail.lowercase()}"
        } else {
            "${totalMinutes.formatDuration()} total sleep"
        },
        stats = listOf(
            StatBlock("Average", averageMinutes.formatDuration()),
            StatBlock("Longest", sorted.maxOfOrNull { it.durationMinutes }?.formatDuration() ?: "-"),
            StatBlock("Sessions", sorted.size.toString())
        ),
        chartPoints = buckets,
        records = sorted.asReversed().map { it.summary() },
        sleepStages = stages
    )
}

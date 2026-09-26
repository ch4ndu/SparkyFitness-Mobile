package com.mobile.unifyhealth.model

import kotlinx.datetime.LocalDate
import kotlin.math.roundToInt
import kotlin.time.Instant

internal data class SamsungSleepDashboardState(
    val timelineDays: List<SamsungSleepDay> = emptyList(),
    val selectedDayIndex: Int = 0,
    val selectedSessionIndex: Int = 0,
    val selectedDay: SamsungSleepDay? = null,
    val selectedSession: HealthData.SleepSession? = null,
    val bloodOxygen: SamsungSleepBloodOxygenState = SamsungSleepBloodOxygenState(),
    val skinTemperature: SamsungSleepSkinTemperatureState = SamsungSleepSkinTemperatureState(),
    val heartRate: SamsungSleepHeartRateState = SamsungSleepHeartRateState(),
    val respiratoryRate: SamsungSleepRespiratoryRateState = SamsungSleepRespiratoryRateState(),
    val selectedSessionRenderState: SamsungSleepSessionRenderState? = null
)

internal data class SamsungTimedValue(
    val time: Instant,
    val value: Double
)

internal data class SamsungSleepBloodOxygenState(
    val values: List<SamsungTimedValue> = emptyList(),
    val averageLabel: String = "--",
    val showRecurringFluctuations: Boolean = false
)

internal data class SamsungSleepSkinTemperatureState(
    val values: List<SamsungTimedValue> = emptyList(),
    val rangeLabel: String = "-- to -- °F"
)

internal data class SamsungSleepHeartRateState(
    val values: List<SamsungTimedValue> = emptyList(),
    val averageLabel: String = "--",
    val fixedMin: Double? = null,
    val fixedMax: Double = 90.0
)

internal data class SamsungSleepRespiratoryRateState(
    val averageLabel: String = "--"
)

internal data class SamsungSleepDay(
    val date: LocalDate,
    val label: String,
    val start: Instant,
    val end: Instant,
    val sessions: List<HealthData.SleepSession>
) {
    val totalMinutes: Long = sessions.sumOf { it.durationMinutes }
    val actualSleepMinutes: Long = sessions.sumOf { it.actualSleepMinutes() }
    val napCount: Int = (sessions.size - 1).coerceAtLeast(0)
    val score: Int? = sessions.maxByOrNull { it.durationMinutes }?.estimateSamsungSleepScore()
    private val mainSession: HealthData.SleepSession? = sessions.maxByOrNull { it.durationMinutes }
    val actualSleepRatio: Float = (actualSleepMinutes.toFloat() / 480f).coerceIn(0f, 1f)
    val deepSleepRatio: Float = mainSession?.stageRatio(SamsungSleepStage.Deep) ?: 0f
    val remSleepRatio: Float = mainSession?.stageRatio(SamsungSleepStage.Rem) ?: 0f
    val restfulnessRatio: Float = 1f - (mainSession?.stageRatio(SamsungSleepStage.Awake) ?: 0f)
}

internal enum class SamsungSleepStage {
    Awake,
    Rem,
    Light,
    Deep
}

internal data class SamsungSleepStageRow(
    val stage: SamsungSleepStage,
    val minutes: Long,
    val percent: Int
)

internal data class SamsungSleepSessionRenderState(
    val session: HealthData.SleepSession,
    val midpoint: Instant,
    val stageRows: List<SamsungSleepStageRow>,
    val stageSegments: List<SamsungSleepStageSegment>,
    val movementMarks: List<SamsungSleepMovementMark>
)

internal data class SamsungSleepStageSegment(
    val stage: SamsungSleepStage,
    val startFraction: Float,
    val endFraction: Float,
    val durationFraction: Float
)

internal data class SamsungSleepMovementMark(
    val fraction: Float,
    val widthFraction: Float,
    val intensity: Float
)

internal fun HealthData.SleepSession.actualSleepMinutes(): Long =
    (durationMinutes - stages.filter { it.stage.normalizedSamsungStage() == SamsungSleepStage.Awake }.sumOf { it.durationMinutes })
        .coerceAtLeast(0)

internal fun HealthData.SleepSession.stageMinutes(stage: SamsungSleepStage): Long =
    stages.filter { it.stage.normalizedSamsungStage() == stage }.sumOf { it.durationMinutes }

internal fun HealthData.SleepSession.stageRatio(stage: SamsungSleepStage): Float =
    if (durationMinutes <= 0L) {
        0f
    } else {
        (stageMinutes(stage).toFloat() / durationMinutes.toFloat()).coerceIn(0f, 1f)
    }

internal fun HealthData.SleepSession.stageRows(): List<SamsungSleepStageRow> {
    val total = durationMinutes.coerceAtLeast(1L)
    return SamsungSleepStage.entries.mapNotNull { stage ->
        val minutes = stageMinutes(stage)
        if (minutes <= 0L) return@mapNotNull null
        SamsungSleepStageRow(
            stage = stage,
            minutes = minutes,
            percent = ((minutes.toDouble() / total.toDouble()) * 100.0).roundToInt()
        )
    }
}

internal fun String.normalizedSamsungStage(): SamsungSleepStage {
    val normalized = lowercase().replace(" ", "").replace("_", "")
    return when (normalized) {
        "awake", "awakeinbed", "outofbed", "inbed" -> SamsungSleepStage.Awake
        "rem" -> SamsungSleepStage.Rem
        "deep" -> SamsungSleepStage.Deep
        else -> SamsungSleepStage.Light
    }
}

internal fun HealthData.SleepSession.toSamsungSleepSessionRenderState(): SamsungSleepSessionRenderState =
    SamsungSleepSessionRenderState(
        session = this,
        midpoint = midpointTime(),
        stageRows = stageRows(),
        stageSegments = stageSegments(),
        movementMarks = movementMarks()
    )

private fun HealthData.SleepSession.midpointTime(): Instant {
    val startMs = startTime.toEpochMilliseconds()
    val endMs = endTime.toEpochMilliseconds()
    return Instant.fromEpochMilliseconds(startMs + (endMs - startMs) / 2L)
}

private fun HealthData.SleepSession.stageSegments(): List<SamsungSleepStageSegment> {
    val sessionStart = startTime.toEpochMilliseconds()
    val sessionEnd = endTime.toEpochMilliseconds()
    val duration = kotlin.math.max(sessionEnd - sessionStart, 1L).toDouble()
    return stages
        .sortedBy { it.startTime }
        .mapNotNull { stage ->
            val startMs = kotlin.math.max(stage.startTime.toEpochMilliseconds(), sessionStart)
            val endMs = kotlin.math.min(stage.endTime.toEpochMilliseconds(), sessionEnd)
            if (endMs <= startMs) return@mapNotNull null
            val startFraction = ((startMs - sessionStart) / duration).toFloat().coerceIn(0f, 1f)
            val endFraction = ((endMs - sessionStart) / duration).toFloat().coerceIn(0f, 1f)
            SamsungSleepStageSegment(
                stage = stage.stage.normalizedSamsungStage(),
                startFraction = startFraction,
                endFraction = endFraction,
                durationFraction = (endFraction - startFraction).coerceAtLeast(0f)
            )
        }
}

private fun HealthData.SleepSession.movementMarks(): List<SamsungSleepMovementMark> {
    val segments = stageSegments()
    if (segments.isEmpty()) return emptyList()
    val awakeRatio = stageRatio(SamsungSleepStage.Awake)
    val awakeMarks = segments
        .filter { it.stage == SamsungSleepStage.Awake }
        .map { segment ->
            SamsungSleepMovementMark(
                fraction = (segment.startFraction + segment.endFraction) / 2f,
                widthFraction = segment.durationFraction.coerceIn(0.006f, 0.025f),
                intensity = (0.45f + awakeRatio * 4.5f + segment.durationFraction * 5f).coerceIn(0.45f, 1f)
            )
        }
    val transitionMarks = segments
        .zipWithNext()
        .mapIndexedNotNull { index, (previous, next) ->
            if (previous.stage == next.stage || index % 2 != 0) return@mapIndexedNotNull null
            SamsungSleepMovementMark(
                fraction = next.startFraction,
                widthFraction = 0.004f,
                intensity = when {
                    previous.stage == SamsungSleepStage.Awake || next.stage == SamsungSleepStage.Awake -> 0.55f
                    previous.stage == SamsungSleepStage.Deep || next.stage == SamsungSleepStage.Deep -> 0.34f
                    else -> 0.26f
                }
            )
        }
    return (awakeMarks + transitionMarks).sortedBy { it.fraction }
}

private fun HealthData.SleepSession.estimateSamsungSleepScore(): Int {
    val actualRatio = (actualSleepMinutes().toDouble() / 480.0).coerceIn(0.0, 1.0)
    val remRatio = stageRatio(SamsungSleepStage.Rem).toDouble()
    val deepRatio = stageRatio(SamsungSleepStage.Deep).toDouble()
    val awakeRatio = stageRatio(SamsungSleepStage.Awake).toDouble()
    val score = 28 + (actualRatio * 35) + (remRatio.coerceAtMost(0.25) / 0.25 * 18) +
        (deepRatio.coerceAtMost(0.22) / 0.22 * 18) - (awakeRatio * 12)
    return score.roundToInt().coerceIn(1, 100)
}

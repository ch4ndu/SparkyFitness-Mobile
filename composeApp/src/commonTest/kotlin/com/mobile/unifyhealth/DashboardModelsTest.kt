package com.mobile.unifyhealth

import com.mobile.unifyhealth.domain.*
import com.mobile.unifyhealth.model.*
import com.mobile.unifyhealth.util.*

import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.HealthDataType
import kotlin.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class DashboardModelsTest {
    @Test
    fun stepsInsightTotalsRecordsAndBestBucket() {
        val data = listOf(
            HealthData.Steps(
                count = 1_200,
                startTime = Instant.parse("2026-05-01T08:00:00Z"),
                endTime = Instant.parse("2026-05-01T09:00:00Z")
            ),
            HealthData.Steps(
                count = 2_300,
                startTime = Instant.parse("2026-05-02T08:00:00Z"),
                endTime = Instant.parse("2026-05-02T09:00:00Z")
            )
        )

        val insight = buildMetricInsight(HealthDataType.STEPS, data, DashboardRange.SevenDays)

        assertEquals("3500", insight.value)
        assertEquals("2300", insight.stats.first { it.label == "Best" }.value)
        assertEquals(2, insight.chartPoints.size)
    }

    @Test
    fun heartRateInsightFlattensSamples() {
        val data = listOf(
            HealthData.HeartRate(
                samples = listOf(
                    HealthData.HeartRateSample(60, Instant.parse("2026-05-01T08:00:00Z")),
                    HealthData.HeartRateSample(90, Instant.parse("2026-05-01T09:00:00Z"))
                )
            )
        )

        val insight = buildMetricInsight(HealthDataType.HEART_RATE, data, DashboardRange.SevenDays)

        assertEquals("90 bpm", insight.value)
        assertEquals("75 bpm", insight.stats.first { it.label == "Average" }.value)
        assertEquals("60 bpm", insight.stats.first { it.label == "Lowest" }.value)
    }

    @Test
    fun oxygenInsightTracksLatestAndLow() {
        val data = listOf(
            HealthData.OxygenSaturation(96.0, Instant.parse("2026-05-01T08:00:00Z")),
            HealthData.OxygenSaturation(98.0, Instant.parse("2026-05-01T09:00:00Z"))
        )

        val insight = buildMetricInsight(HealthDataType.OXYGEN_SATURATION, data, DashboardRange.SevenDays)

        assertEquals("98%", insight.value)
        assertEquals("96%", insight.stats.first { it.label == "Lowest" }.value)
        assertEquals(2, insight.records.size)
    }

    @Test
    fun oxygenInsightNormalizesFractionalHealthKitPercentValues() {
        val data = listOf(
            HealthData.OxygenSaturation(0.96, Instant.parse("2026-05-01T08:00:00Z")),
            HealthData.OxygenSaturation(0.98, Instant.parse("2026-05-01T09:00:00Z"))
        )

        val insight = buildMetricInsight(HealthDataType.OXYGEN_SATURATION, data, DashboardRange.SevenDays)

        assertEquals("98%", insight.value)
        assertEquals("96%", insight.stats.first { it.label == "Lowest" }.value)
        assertEquals(98.0, insight.chartPoints.last().value)
    }

    @Test
    fun sleepInsightAggregatesDurationAndStages() {
        val data = listOf(
            HealthData.SleepSession(
                durationMinutes = 420,
                stages = listOf(
                    HealthData.SleepStage(
                        stage = "Deep",
                        durationMinutes = 90,
                        startTime = Instant.parse("2026-05-01T05:00:00Z"),
                        endTime = Instant.parse("2026-05-01T06:30:00Z")
                    )
                ),
                startTime = Instant.parse("2026-05-01T04:00:00Z"),
                endTime = Instant.parse("2026-05-01T11:00:00Z")
            )
        )

        val insight = buildMetricInsight(HealthDataType.SLEEP, data, DashboardRange.SevenDays)

        assertEquals("7h", insight.value)
        assertEquals("7h", insight.stats.first { it.label == "Average" }.value)
        assertEquals("Deep", insight.sleepStages.first().label)
    }

    @Test
    fun sleepStagesAreNormalizedAcrossHealthConnectAndHealthKitLabels() {
        val data = listOf(
            HealthData.SleepSession(
                durationMinutes = 240,
                stages = listOf(
                    HealthData.SleepStage(
                        stage = "Rem",
                        durationMinutes = 60,
                        startTime = Instant.parse("2026-05-01T05:00:00Z"),
                        endTime = Instant.parse("2026-05-01T06:00:00Z")
                    ),
                    HealthData.SleepStage(
                        stage = "REM",
                        durationMinutes = 30,
                        startTime = Instant.parse("2026-05-01T06:00:00Z"),
                        endTime = Instant.parse("2026-05-01T06:30:00Z")
                    ),
                    HealthData.SleepStage(
                        stage = "Core",
                        durationMinutes = 90,
                        startTime = Instant.parse("2026-05-01T06:30:00Z"),
                        endTime = Instant.parse("2026-05-01T08:00:00Z")
                    )
                ),
                startTime = Instant.parse("2026-05-01T04:00:00Z"),
                endTime = Instant.parse("2026-05-01T08:00:00Z")
            )
        )

        val insight = buildMetricInsight(HealthDataType.SLEEP, data, DashboardRange.SevenDays)

        assertEquals(1.5, insight.sleepStages.first { it.label == "REM" }.value)
        assertEquals(1.5, insight.sleepStages.first { it.label == "Light" }.value)
    }

    @Test
    fun sleepCorrelationMatchesHeartRateAndOxygenInsideSleepStages() {
        val sleep = listOf(
            HealthData.SleepSession(
                durationMinutes = 180,
                stages = listOf(
                    HealthData.SleepStage(
                        stage = "REM",
                        durationMinutes = 60,
                        startTime = Instant.parse("2026-05-01T05:00:00Z"),
                        endTime = Instant.parse("2026-05-01T06:00:00Z")
                    ),
                    HealthData.SleepStage(
                        stage = "Deep",
                        durationMinutes = 120,
                        startTime = Instant.parse("2026-05-01T06:00:00Z"),
                        endTime = Instant.parse("2026-05-01T08:00:00Z")
                    )
                ),
                startTime = Instant.parse("2026-05-01T05:00:00Z"),
                endTime = Instant.parse("2026-05-01T08:00:00Z")
            )
        )
        val heart = listOf(
            HealthData.HeartRate(
                samples = listOf(
                    HealthData.HeartRateSample(62, Instant.parse("2026-05-01T05:30:00Z")),
                    HealthData.HeartRateSample(58, Instant.parse("2026-05-01T06:30:00Z")),
                    HealthData.HeartRateSample(90, Instant.parse("2026-05-01T09:00:00Z"))
                )
            )
        )
        val oxygen = listOf(
            HealthData.OxygenSaturation(0.97, Instant.parse("2026-05-01T05:30:00Z")),
            HealthData.OxygenSaturation(0.95, Instant.parse("2026-05-01T06:30:00Z")),
            HealthData.OxygenSaturation(0.99, Instant.parse("2026-05-01T09:00:00Z"))
        )

        val insight = buildSleepCorrelationInsight(sleep, heart, oxygen)

        assertEquals(1, insight.sessions.size)
        assertEquals(60.0, insight.overallHeartRate.average)
        assertEquals(96.0, insight.overallOxygenSaturation.average)
        assertEquals(62.0, insight.sessions.first().stages.first { it.stage == "REM" }.heartRate.average)
        assertEquals(95.0, insight.sessions.first().stages.first { it.stage == "Deep" }.oxygenSaturation.average)
    }

    @Test
    fun sleepDetailsSummaryEstimatesScoreAndStageTotals() {
        val sleep = listOf(
            HealthData.SleepSession(
                durationMinutes = 450,
                stages = listOf(
                    HealthData.SleepStage(
                        stage = "Deep",
                        durationMinutes = 95,
                        startTime = Instant.parse("2026-05-01T05:00:00Z"),
                        endTime = Instant.parse("2026-05-01T06:35:00Z")
                    ),
                    HealthData.SleepStage(
                        stage = "REM",
                        durationMinutes = 100,
                        startTime = Instant.parse("2026-05-01T06:35:00Z"),
                        endTime = Instant.parse("2026-05-01T08:15:00Z")
                    ),
                    HealthData.SleepStage(
                        stage = "Light",
                        durationMinutes = 255,
                        startTime = Instant.parse("2026-05-01T08:15:00Z"),
                        endTime = Instant.parse("2026-05-01T12:30:00Z")
                    )
                ),
                startTime = Instant.parse("2026-05-01T05:00:00Z"),
                endTime = Instant.parse("2026-05-01T12:30:00Z")
            )
        )

        val summary = buildSleepDetailsSummary(sleep)

        assertEquals(450L, summary.latestSession?.durationMinutes)
        assertEquals(450L, summary.averageMinutes)
        assertEquals(1, summary.sessions)
        assertEquals(95.0 / 60.0, summary.stageTotals.first { it.label == "Deep" }.value)
        assertEquals(92, summary.sleepScore)
    }

    @Test
    fun fitnessDetailsSummaryCombinesActivityEnergyAndWorkouts() {
        val steps = listOf(
            HealthData.Steps(
                count = 4_000,
                startTime = Instant.parse("2026-05-01T08:00:00Z"),
                endTime = Instant.parse("2026-05-01T10:00:00Z")
            )
        )
        val energy = listOf(
            HealthData.ActiveEnergyBurned(
                calories = 320.0,
                startTime = Instant.parse("2026-05-01T08:00:00Z"),
                endTime = Instant.parse("2026-05-01T10:00:00Z")
            )
        )
        val workouts = listOf(
            HealthData.ExerciseSession(
                name = "Run",
                durationMinutes = 35,
                notes = null,
                segments = emptyList(),
                startTime = Instant.parse("2026-05-01T08:30:00Z"),
                endTime = Instant.parse("2026-05-01T09:05:00Z")
            )
        )

        val summary = buildFitnessDetailsSummary(steps, energy, workouts)

        assertEquals(4_000L, summary.steps)
        assertEquals(320.0, summary.activeCalories)
        assertEquals(35L, summary.exerciseMinutes)
        assertEquals("Run", summary.latestWorkout?.name)
    }
}

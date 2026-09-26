package com.mobile.unifyhealth.data

import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.HealthDataType
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.PI
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal object MockHealthDataFactory {
    fun readData(
        startTime: Instant,
        endTime: Instant,
        type: HealthDataType
    ): List<HealthData> {
        val allData = buildMockData()
        return allData.filter { item ->
            val itemStart = item.startTime ?: item.time ?: item.endTime
            val itemEnd = item.endTime ?: item.time ?: item.startTime
            itemStart != null && itemEnd != null && itemEnd >= startTime && itemStart <= endTime
        }.filter { item ->
            item.matchesType(type)
        }
    }

    private fun buildMockData(): List<HealthData> {
        val timeZone = TimeZone.currentSystemDefault()
        val today = Clock.System.now().toLocalDateTime(timeZone).date
        return buildList {
            (0..220).forEach { dayOffset ->
                val date = today.minus(DatePeriod(days = dayOffset))
                addAll(buildDailySleepData(date = date, dayOffset = dayOffset, timeZone = timeZone))
                addAll(buildDailyActivityData(date = date, dayOffset = dayOffset, timeZone = timeZone))
            }
        }
    }

    private fun buildDailySleepData(
        date: LocalDate,
        dayOffset: Int,
        timeZone: TimeZone
    ): List<HealthData> {
        val wakeStartOfDay = date.atStartOfDayIn(timeZone)
        val mainStart = wakeStartOfDay + 3.hours + ((30 + dayOffset % 24).toLong()).minutes
        val mainDuration = 300L + ((dayOffset * 17) % 92)
        val mainEnd = mainStart + mainDuration.minutes
        val mainSession = HealthData.SleepSession(
            durationMinutes = mainDuration,
            stages = buildSleepStages(mainStart, mainDuration, dayOffset),
            startTime = mainStart,
            endTime = mainEnd
        )
        val sessions = buildList {
            add(mainSession)
            if (dayOffset % 5 == 3) {
                val napStart = wakeStartOfDay + 15.hours + ((dayOffset * 3) % 18).minutes
                val napDuration = 150L + ((dayOffset * 9) % 55)
                add(
                    HealthData.SleepSession(
                        durationMinutes = napDuration,
                        stages = buildSleepStages(napStart, napDuration, dayOffset + 40),
                        startTime = napStart,
                        endTime = napStart + napDuration.minutes
                    )
                )
            }
        }

        return buildList {
            addAll(sessions)
            sessions.forEachIndexed { sessionIndex, session ->
                addAll(buildOxygen(session, seed = dayOffset + sessionIndex * 11))
                addAll(buildHeartRate(session, seed = dayOffset + sessionIndex * 13))
                addAll(buildRespiratoryRate(session, seed = dayOffset + sessionIndex * 17))
                addAll(buildBodyTemperature(session, seed = dayOffset + sessionIndex * 19))
            }
        }
    }

    private fun buildSleepStages(
        start: Instant,
        durationMinutes: Long,
        seed: Int
    ): List<HealthData.SleepStage> {
        val pattern = listOf(
            "Light" to 38L,
            "Deep" to 44L,
            "Light" to 36L,
            "REM" to 42L,
            "Light" to 48L,
            "Deep" to 52L,
            "Light" to 46L,
            "REM" to 50L,
            "Awake" to 8L
        )
        var cursor = start
        var remaining = durationMinutes
        var index = seed % pattern.size
        return buildList {
            while (remaining > 0L) {
                val (stage, baseMinutes) = pattern[index % pattern.size]
                val minutes = (baseMinutes + (index % 4) * 3L).coerceAtMost(remaining)
                add(
                    HealthData.SleepStage(
                        stage = stage,
                        durationMinutes = minutes,
                        startTime = cursor,
                        endTime = cursor + minutes.minutes
                    )
                )
                cursor += minutes.minutes
                remaining -= minutes
                index += 1
            }
        }
    }

    private fun buildOxygen(session: HealthData.SleepSession, seed: Int): List<HealthData.OxygenSaturation> =
        every(session.startTime, session.endTime, 8).mapIndexed { index, instant ->
            val dip = if ((index + seed) % 13 == 0) -4.0 else 0.0
            HealthData.OxygenSaturation(
                percentage = 90.0 + sin((index + seed) * PI / 7.0) * 3.5 + dip,
                time = instant
            )
        }

    private fun buildHeartRate(session: HealthData.SleepSession, seed: Int): List<HealthData.HeartRate> {
        val samples = every(session.startTime, session.endTime, 7).mapIndexed { index, instant ->
            HealthData.HeartRateSample(
                bpm = (68.0 + sin((index + seed) * PI / 6.0) * 8.0 + ((index + seed) % 9)).roundToLong(),
                time = instant
            )
        }
        return listOf(HealthData.HeartRate(samples = samples, startTime = session.startTime, endTime = session.endTime))
    }

    private fun buildRespiratoryRate(session: HealthData.SleepSession, seed: Int): List<HealthData.RespiratoryRate> =
        every(session.startTime, session.endTime, 18).mapIndexed { index, instant ->
            HealthData.RespiratoryRate(
                rpm = 15.2 + sin((index + seed) * PI / 5.0) * 1.1,
                time = instant
            )
        }

    private fun buildBodyTemperature(session: HealthData.SleepSession, seed: Int): List<HealthData.BodyTemperature> =
        every(session.startTime, session.endTime, 10).mapIndexed { index, instant ->
            HealthData.BodyTemperature(
                celsius = 36.4 + sin((index + seed) * PI / 9.0) * 0.34,
                time = instant
            )
        }

    private fun buildDailyActivityData(
        date: LocalDate,
        dayOffset: Int,
        timeZone: TimeZone
    ): List<HealthData> {
        val start = date.atStartOfDayIn(timeZone)
        val end = start + 1.days
        return listOf(
            HealthData.Steps(count = 6_800L + dayOffset * 29L % 3_200L, startTime = start, endTime = end),
            HealthData.ActiveEnergyBurned(calories = 420.0 + dayOffset % 120, startTime = start, endTime = end),
            HealthData.ExerciseSession(
                name = "Walk",
                durationMinutes = 28L + dayOffset % 22,
                notes = null,
                segments = emptyList(),
                startTime = start + 18.hours,
                endTime = start + 18.hours + (28L + dayOffset % 22).minutes
            ),
            HealthData.Water(liters = 1.8 + (dayOffset % 6) * 0.12, startTime = start, endTime = end),
            HealthData.Nutrition(
                mealType = "Daily total",
                calories = 1_900.0 + dayOffset % 260,
                proteinGrams = 92.0,
                fatGrams = 68.0,
                carbsGrams = 210.0,
                startTime = start,
                endTime = end
            )
        )
    }

    private fun every(start: Instant, end: Instant, stepMinutes: Int): List<Instant> {
        val result = mutableListOf<Instant>()
        var cursor = start
        while (cursor <= end) {
            result += cursor
            cursor += stepMinutes.minutes
        }
        return result
    }

    private fun HealthData.matchesType(type: HealthDataType): Boolean = when (type) {
        HealthDataType.STEPS -> this is HealthData.Steps
        HealthDataType.ACTIVE_ENERGY_BURNED -> this is HealthData.ActiveEnergyBurned
        HealthDataType.EXERCISE -> this is HealthData.ExerciseSession
        HealthDataType.HEART_RATE -> this is HealthData.HeartRate
        HealthDataType.OXYGEN_SATURATION -> this is HealthData.OxygenSaturation
        HealthDataType.RESPIRATORY_RATE -> this is HealthData.RespiratoryRate
        HealthDataType.SLEEP -> this is HealthData.SleepSession
        HealthDataType.BODY_TEMPERATURE -> this is HealthData.BodyTemperature
        HealthDataType.WATER -> this is HealthData.Water
        HealthDataType.NUTRITION -> this is HealthData.Nutrition
        else -> false
    }
}

package com.mobile.unifyhealth.util

import com.mobile.unifyhealth.model.*

import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.HealthDataType
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Instant

internal fun Instant.formattedTime(): String =
    toLocalDateTime(TimeZone.currentSystemDefault()).format(displayFormat)

internal fun Instant.formattedClockTime(): String {
    val local = toLocalDateTime(TimeZone.currentSystemDefault())
    val hour = local.hour
    val displayHour = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val minute = local.minute.toString().padStart(2, '0')
    val marker = if (hour < 12) "AM" else "PM"
    return "$displayHour:$minute $marker"
}

internal fun DashboardRange.bucketLabelPlural(): String =
    when (bucketMode) {
        BucketMode.Day -> "days"
        BucketMode.Month -> "months"
    }

internal fun Double.formatDecimal(): String =
    if (this % 1.0 == 0.0) roundToInt().toString() else ((this * 10).roundToInt() / 10.0).toString()

internal fun Double.formatWhole(): String = roundToInt().toString()

internal fun Double.normalizedOxygenPercent(): Double =
    if (this in 0.0..1.0) this * 100.0 else this

internal fun Long.formatWhole(): String = toString()

internal fun Int.formatDuration(): String {
    val hours = this / 60
    val minutes = this % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        else -> "${minutes}m"
    }
}

internal fun Long.formatDuration(): String = toInt().formatDuration()

internal fun String.normalizedSleepStageLabel(): String {
    val normalized = lowercase().replace(" ", "").replace("_", "")
    return when (normalized) {
        "rem" -> "REM"
        "deep" -> "Deep"
        "light", "core" -> "Light"
        "awake", "awakeinbed", "outofbed", "inbed" -> "Awake"
        "sleeping", "asleep" -> "Asleep"
        else -> "Unknown"
    }
}

internal fun String.sleepStageSortOrder(): Int = when (normalizedSleepStageLabel()) {
    "Awake" -> 0
    "REM" -> 1
    "Light" -> 2
    "Deep" -> 3
    "Asleep" -> 4
    else -> 5
}

internal fun Iterable<Long>.averageLongOrNull(): Double? {
    val values = toList()
    return if (values.isEmpty()) null else values.average()
}

internal fun Iterable<Double>.averageDoubleOrNull(): Double? {
    val values = toList()
    return if (values.isEmpty()) null else values.average()
}

internal fun List<Double>.toMetricRangeSummary(): MetricRangeSummary =
    MetricRangeSummary(
        average = averageDoubleOrNull(),
        minimum = minOrNull(),
        maximum = maxOrNull(),
        latest = lastOrNull(),
        sampleCount = size
    )


internal fun HealthDataType.displayName(): String =
    name.lowercase().split('_').joinToString(" ") { word ->
        word.replaceFirstChar { it.uppercase() }
    }

internal fun HealthData.summary(): DataSummary {
    val time = formattedRecordTime()
    return when (this) {
        is HealthData.Steps -> DataSummary("Steps", count.toString(), "Total steps recorded for this interval", time)
        is HealthData.Distance -> DataSummary("Distance", "${meters.roundToInt()} m", "Distance traveled", time)
        is HealthData.FloorsClimbed -> DataSummary("Floors climbed", floors.formatDecimal(), "Floors gained", time)
        is HealthData.ActiveEnergyBurned -> DataSummary("Active energy", "${calories.roundToInt()} kcal", "Calories burned while active", time)
        is HealthData.MoveMinutes -> DataSummary("Move minutes", "$minutes min", "Exercise and movement minutes", time)
        is HealthData.ExerciseSession -> DataSummary(
            if (name.isBlank()) "Exercise session" else name,
            "$durationMinutes min",
            buildList {
                notes?.takeIf { it.isNotBlank() }?.let { add(it) }
                if (segments.isNotEmpty()) add("${segments.size} segments")
            }.joinToString(" / "),
            time
        )
        is HealthData.Weight -> DataSummary("Weight", "${kilograms.formatDecimal()} kg", "Body weight", time)
        is HealthData.Height -> DataSummary("Height", "${meters.formatDecimal()} m", "Body height", time)
        is HealthData.BodyFatPercentage -> DataSummary("Body fat", "${percentage.formatDecimal()}%", "Body fat percentage", time)
        is HealthData.LeanBodyMass -> DataSummary("Lean body mass", "${kilograms.formatDecimal()} kg", "Lean mass estimate", time)
        is HealthData.BodyMassIndex -> DataSummary("Body mass index", value.formatDecimal(), "BMI reading", time)
        is HealthData.BodyTemperature -> DataSummary("Body temperature", "${celsius.formatDecimal()} C", "Temperature reading", time)
        is HealthData.BasalMetabolicRate -> DataSummary("Basal metabolic rate", "${kcalPerDay.roundToInt()} kcal", "Daily resting burn estimate", time)
        is HealthData.HeartRate -> {
            val average = samples.map { it.bpm }.averageLongOrNull()?.roundToInt()
            DataSummary(
                "Heart rate",
                average?.let { "$it bpm" } ?: "${samples.size} samples",
                "${samples.size} samples recorded",
                time
            )
        }
        is HealthData.HeartRateVariability -> DataSummary("Heart rate variability", "${ms.formatDecimal()} ms", "RMSSD", time)
        is HealthData.BloodPressure -> DataSummary(
            "Blood pressure",
            "${systolicMmhg.roundToInt()}/${diastolicMmhg.roundToInt()}",
            bodyPosition,
            time
        )
        is HealthData.BloodGlucose -> DataSummary("Blood glucose", "${mgdl.formatDecimal()} mg/dL", relationToMeal, time)
        is HealthData.OxygenSaturation -> DataSummary(
            "Oxygen saturation",
            "${percentage.normalizedOxygenPercent().formatDecimal()}%",
            "Blood oxygen",
            time
        )
        is HealthData.RespiratoryRate -> DataSummary("Respiratory rate", "${rpm.formatDecimal()} rpm", "Breaths per minute", time)
        is HealthData.Vo2Max -> DataSummary("VO2 max", mlPerKgPerMin.formatDecimal(), "ml/kg/min", time)
        is HealthData.SleepSession -> DataSummary(
            "Sleep",
            durationMinutes.formatDuration(),
            if (stages.isEmpty()) "No stages recorded" else "${stages.size} sleep stages",
            time
        )
        is HealthData.Water -> DataSummary("Water", "${liters.formatDecimal()} L", "Hydration logged", time)
        is HealthData.Nutrition -> DataSummary(
            "Nutrition",
            calories?.let { "${it.roundToInt()} kcal" } ?: "Logged",
            listOfNotNull(
                mealType.takeIf { it.isNotBlank() },
                proteinGrams?.let { "Protein ${it.formatDecimal()} g" },
                fatGrams?.let { "Fat ${it.formatDecimal()} g" },
                carbsGrams?.let { "Carbs ${it.formatDecimal()} g" }
            ).joinToString(" / "),
            time
        )
        is HealthData.Menstruation -> DataSummary("Menstruation", flow, "Flow recorded", time)
        is HealthData.OvulationTest -> DataSummary("Ovulation test", result, "Test result", time)
        is HealthData.CervicalMucus -> DataSummary("Cervical mucus", quality, sensation, time)
        is HealthData.SexualActivity -> DataSummary("Sexual activity", "Logged", "Protection: $protectionUsed", time)
        is HealthData.IntermenstrualBleeding -> DataSummary("Intermenstrual bleeding", "Logged", "Bleeding recorded", time)
    }
}

private fun HealthData.formattedRecordTime(): String {
    val instant = time ?: startTime ?: endTime
    return instant?.formattedTime() ?: "Time unavailable"
}

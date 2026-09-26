package com.mobile.unifyhealth.ui.component

import androidx.compose.ui.graphics.Color
import com.mobile.unifyhealth.model.HealthDataType
import com.mobile.unifyhealth.model.MetricRangeSummary
import com.mobile.unifyhealth.ui.theme.Blue
import com.mobile.unifyhealth.ui.theme.Coral
import com.mobile.unifyhealth.ui.theme.Forest
import com.mobile.unifyhealth.ui.theme.Gold
import com.mobile.unifyhealth.ui.theme.Muted
import com.mobile.unifyhealth.util.formatDecimal
import com.mobile.unifyhealth.util.normalizedSleepStageLabel

internal fun HealthDataType.caption(): String = when (this) {
    HealthDataType.STEPS, HealthDataType.DISTANCE, HealthDataType.FLOORS_CLIMBED -> "Movement"
    HealthDataType.ACTIVE_ENERGY_BURNED, HealthDataType.BASAL_ENERGY_BURNED -> "Energy"
    HealthDataType.MOVE_MINUTES, HealthDataType.EXERCISE -> "Workout"
    HealthDataType.WEIGHT, HealthDataType.HEIGHT, HealthDataType.BODY_MASS_INDEX -> "Measurements"
    HealthDataType.BODY_FAT_PERCENTAGE, HealthDataType.LEAN_BODY_MASS -> "Composition"
    HealthDataType.BODY_TEMPERATURE -> "Temperature"
    HealthDataType.HEART_RATE, HealthDataType.HEART_RATE_VARIABILITY -> "Cardio"
    HealthDataType.BLOOD_PRESSURE, HealthDataType.BLOOD_GLUCOSE -> "Clinical"
    HealthDataType.OXYGEN_SATURATION, HealthDataType.RESPIRATORY_RATE, HealthDataType.VO2_MAX -> "Performance"
    HealthDataType.SLEEP -> "Sleep stages"
    HealthDataType.WATER, HealthDataType.NUTRITION -> "Intake"
    HealthDataType.MENSTRUATION, HealthDataType.OVULATION_TEST, HealthDataType.CERVICAL_MUCUS,
    HealthDataType.SEXUAL_ACTIVITY, HealthDataType.INTERMENSTRUAL_BLEEDING -> "Cycle"
}

internal fun metricColor(type: HealthDataType): Color = when (type) {
    HealthDataType.STEPS -> Forest
    HealthDataType.ACTIVE_ENERGY_BURNED -> Gold
    HealthDataType.EXERCISE -> Color(0xFF2D7D6F)
    HealthDataType.HEART_RATE -> Coral
    HealthDataType.OXYGEN_SATURATION -> Blue
    HealthDataType.SLEEP -> Color(0xFF6F5AA8)
    HealthDataType.WATER -> Color(0xFF2F8DB3)
    HealthDataType.NUTRITION -> Color(0xFF7A6A2B)
    else -> Forest
}

internal fun String.sleepStageColor(): Color = when (normalizedSleepStageLabel()) {
    "Awake" -> Coral
    "REM" -> Color(0xFF8E5AD7)
    "Light" -> Blue
    "Deep" -> Color(0xFF243B73)
    "Asleep" -> Forest
    else -> Muted
}

internal fun MetricRangeSummary.primaryLabel(unit: String): String =
    average?.let { value ->
        if (unit == "%") "${value.formatDecimal()}%" else "${value.formatDecimal()} $unit"
    } ?: "-"

internal fun MetricRangeSummary.rangeLabel(unit: String): String {
    if (!hasData) return "No samples"
    val min = minimum?.formatDecimal() ?: "-"
    val max = maximum?.formatDecimal() ?: "-"
    val suffix = if (unit == "%") "%" else " $unit"
    return "Min $min$suffix / Max $max$suffix / $sampleCount samples"
}

@file:OptIn(ExperimentalMaterial3Api::class)

package com.mobile.unifyhealth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.HealthDataType
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.days

private val Forest = Color(0xFF17423A)
private val Mint = Color(0xFFBFE7D3)
private val Coral = Color(0xFFE97058)
private val Cloud = Color(0xFFF7F8F5)
private val Ink = Color(0xFF1F2A2E)
private val Muted = Color(0xFF687579)
private val Line = Color(0xFFDDE4DF)

private val appColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    secondary = Coral,
    onSecondary = Color.White,
    tertiary = Mint,
    background = Cloud,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEAF1EC),
    onSurfaceVariant = Muted,
    outline = Line
)

@Composable
fun App(healthService: HealthService?) {
    val coroutineScope = rememberCoroutineScope()
    var healthData by remember { mutableStateOf<List<HealthData>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf(HealthCategory.Activity) }
    var selectedType by remember { mutableStateOf(HealthDataType.STEPS) }
    var isLoading by remember { mutableStateOf(false) }
    var isServiceAvailable by remember { mutableStateOf(healthService != null) }
    var hasRequestedPermissions by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Checking health sources") }

    LaunchedEffect(healthService) {
        isLoading = true
        isServiceAvailable = healthService?.isAvailable() ?: false
        hasRequestedPermissions = if (healthService != null && isServiceAvailable) {
            healthService.hasPermissions(HealthDataType.entries.toSet())
        } else {
            false
        }
        statusMessage = when {
            healthService == null || !isServiceAvailable -> "No compatible health source found"
            hasRequestedPermissions -> "Connected and ready to sync"
            else -> "Connect a health source to begin"
        }
        isLoading = false
    }

    MaterialTheme(colorScheme = appColorScheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("UnifyHealth", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Mobile health tracker",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    ConnectionSummary(
                        isConnected = healthService != null && isServiceAvailable && hasRequestedPermissions,
                        isServiceAvailable = isServiceAvailable,
                        isLoading = isLoading,
                        statusMessage = statusMessage,
                        recordCount = healthData.size,
                        selectedType = selectedType,
                        onConnect = {
                            coroutineScope.launch {
                                isLoading = true
                                statusMessage = "Opening permission request"
                                healthService?.requestAuthorization(HealthDataType.entries.toSet())
                                hasRequestedPermissions = true
                                statusMessage = "Permission request sent. Choose a metric to sync"
                                isLoading = false
                            }
                        },
                        canConnect = healthService != null && isServiceAvailable && !hasRequestedPermissions
                    )
                }

                item {
                    CategorySelector(
                        selectedCategory = selectedCategory,
                        onSelect = { category ->
                            selectedCategory = category
                            selectedType = category.types.first()
                            healthData = emptyList()
                            statusMessage = "Choose a metric to sync"
                        }
                    )
                }

                item {
                    MetricSelector(
                        selectedType = selectedType,
                        types = selectedCategory.types,
                        enabled = healthService != null && isServiceAvailable && hasRequestedPermissions,
                        isLoading = isLoading,
                        onSelect = { selected ->
                            selectedType = selected
                            coroutineScope.launch {
                                isLoading = true
                                healthData = emptyList()
                                statusMessage = "Syncing ${selected.displayName()}"
                                val data = healthService?.readData(
                                    Clock.System.now().minus(15.days),
                                    Clock.System.now(),
                                    selected
                                ) ?: emptyList()
                                healthData = data
                                statusMessage = if (data.isEmpty()) {
                                    "No ${selected.displayName().lowercase()} found in the last 15 days"
                                } else {
                                    "${data.size} ${selected.displayName().lowercase()} records synced"
                                }
                                isLoading = false
                            }
                        }
                    )
                }

                item {
                    SectionHeader(
                        title = "Recent records",
                        detail = if (healthData.isEmpty()) "Last 15 days" else "${healthData.size} items"
                    )
                }

                if (healthData.isEmpty()) {
                    item {
                        EmptyResults(
                            enabled = healthService != null && isServiceAvailable && hasRequestedPermissions,
                            isLoading = isLoading,
                            selectedType = selectedType
                        )
                    }
                } else {
                    items(healthData) { dataPoint ->
                        HealthDataCard(dataPoint)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionSummary(
    isConnected: Boolean,
    isServiceAvailable: Boolean,
    isLoading: Boolean,
    statusMessage: String,
    recordCount: Int,
    selectedType: HealthDataType,
    onConnect: () -> Unit,
    canConnect: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(8.dp)
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    colors = listOf(MaterialTheme.colorScheme.primary, Color(0xFF236A55), Color(0xFF28506B))
                )
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = when {
                            isConnected -> "Connected"
                            !isServiceAvailable -> "Unavailable"
                            else -> "Setup needed"
                        },
                        active = isConnected
                    )
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Your health data in one place",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.84f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryStat(
                        modifier = Modifier.weight(1f),
                        label = "Current metric",
                        value = selectedType.displayName()
                    )
                    SummaryStat(
                        modifier = Modifier.weight(1f),
                        label = "Synced",
                        value = recordCount.toString()
                    )
                }

                if (canConnect) {
                    Button(
                        onClick = onConnect,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Connect health source", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, active: Boolean) {
    val dotColor = if (active) Mint else Coral
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        contentColor = Color.White,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(Modifier.size(8.dp).background(dotColor, CircleShape))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SummaryStat(modifier: Modifier = Modifier, label: String, value: String) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.13f),
        contentColor = Color.White,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier.height(76.dp).padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategorySelector(
    selectedCategory: HealthCategory,
    onSelect: (HealthCategory) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "Browse data", detail = "Grouped by use")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(HealthCategory.entries) { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { onSelect(category) },
                    label = { Text(category.label) },
                    shape = RoundedCornerShape(8.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedCategory == category,
                        borderColor = MaterialTheme.colorScheme.outline,
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }
    }
}

@Composable
private fun MetricSelector(
    selectedType: HealthDataType,
    types: List<HealthDataType>,
    enabled: Boolean,
    isLoading: Boolean,
    onSelect: (HealthDataType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "Metrics", detail = if (enabled) "Tap to sync" else "Connect first")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(types) { type ->
                MetricTile(
                    type = type,
                    selected = selectedType == type,
                    enabled = enabled && !isLoading,
                    onClick = { onSelect(type) }
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    type: HealthDataType,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val containerColor = if (selected) Color(0xFFE7F4EC) else MaterialTheme.colorScheme.surface
    Surface(
        modifier = Modifier
            .width(144.dp)
            .height(112.dp)
            .clickable(enabled = enabled, onClick = onClick),
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = if (selected) 2.dp else 0.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            MetricAccent(type)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    type.displayName(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    type.caption(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MetricAccent(type: HealthDataType) {
    val color = when (type.category()) {
        HealthCategory.Activity -> MaterialTheme.colorScheme.primary
        HealthCategory.Body -> Color(0xFF88613F)
        HealthCategory.Vitals -> MaterialTheme.colorScheme.secondary
        HealthCategory.Recovery -> Color(0xFF4267A1)
        HealthCategory.Cycle -> Color(0xFF8E4B7B)
    }
    Box(
        modifier = Modifier
            .width(36.dp)
            .height(4.dp)
            .background(color, RoundedCornerShape(999.dp))
    )
}

@Composable
private fun SectionHeader(title: String, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(detail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyResults(enabled: Boolean, isLoading: Boolean, selectedType: HealthDataType) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                when {
                    isLoading -> "Syncing ${selectedType.displayName()}"
                    enabled -> "No records loaded"
                    else -> "Connect to view records"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                when {
                    isLoading -> "The latest data from the last 15 days will appear here."
                    enabled -> "Choose any metric above to fetch recent health data."
                    else -> "Grant health permissions, then select a metric to sync."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HealthDataCard(data: HealthData) {
    val summary = data.summary()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(summary.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        summary.timeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    summary.value,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (summary.detail.isNotBlank()) {
                Text(
                    summary.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private enum class HealthCategory(val label: String, val types: List<HealthDataType>) {
    Activity(
        "Activity",
        listOf(
            HealthDataType.STEPS,
            HealthDataType.DISTANCE,
            HealthDataType.FLOORS_CLIMBED,
            HealthDataType.ACTIVE_ENERGY_BURNED,
            HealthDataType.BASAL_ENERGY_BURNED,
            HealthDataType.MOVE_MINUTES,
            HealthDataType.EXERCISE
        )
    ),
    Body(
        "Body",
        listOf(
            HealthDataType.WEIGHT,
            HealthDataType.HEIGHT,
            HealthDataType.BODY_FAT_PERCENTAGE,
            HealthDataType.LEAN_BODY_MASS,
            HealthDataType.BODY_MASS_INDEX,
            HealthDataType.BODY_TEMPERATURE
        )
    ),
    Vitals(
        "Vitals",
        listOf(
            HealthDataType.HEART_RATE,
            HealthDataType.HEART_RATE_VARIABILITY,
            HealthDataType.BLOOD_PRESSURE,
            HealthDataType.BLOOD_GLUCOSE,
            HealthDataType.OXYGEN_SATURATION,
            HealthDataType.RESPIRATORY_RATE,
            HealthDataType.VO2_MAX
        )
    ),
    Recovery(
        "Recovery",
        listOf(
            HealthDataType.SLEEP,
            HealthDataType.WATER,
            HealthDataType.NUTRITION
        )
    ),
    Cycle(
        "Cycle",
        listOf(
            HealthDataType.MENSTRUATION,
            HealthDataType.OVULATION_TEST,
            HealthDataType.CERVICAL_MUCUS,
            HealthDataType.SEXUAL_ACTIVITY,
            HealthDataType.INTERMENSTRUAL_BLEEDING
        )
    )
}

private data class DataSummary(
    val title: String,
    val value: String,
    val detail: String,
    val timeLabel: String
)

private fun HealthDataType.displayName(): String =
    name.lowercase().split('_').joinToString(" ") { word ->
        word.replaceFirstChar { it.uppercase() }
    }

private fun HealthDataType.caption(): String = when (this) {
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

private fun HealthDataType.category(): HealthCategory =
    HealthCategory.entries.first { category -> this in category.types }

private fun HealthData.summary(): DataSummary {
    val time = formattedTime()
    return when (this) {
        is HealthData.Steps -> DataSummary("Steps", count.toString(), "Total steps recorded for this interval", time)
        is HealthData.Distance -> DataSummary("Distance", "${meters.roundToInt()} m", "Distance traveled", time)
        is HealthData.FloorsClimbed -> DataSummary("Floors climbed", formatNumber(floors), "Floors gained", time)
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
        is HealthData.Weight -> DataSummary("Weight", "${formatNumber(kilograms)} kg", "Body weight", time)
        is HealthData.Height -> DataSummary("Height", "${formatNumber(meters)} m", "Body height", time)
        is HealthData.BodyFatPercentage -> DataSummary("Body fat", "${formatNumber(percentage)}%", "Body fat percentage", time)
        is HealthData.LeanBodyMass -> DataSummary("Lean body mass", "${formatNumber(kilograms)} kg", "Lean mass estimate", time)
        is HealthData.BodyMassIndex -> DataSummary("Body mass index", formatNumber(value), "BMI reading", time)
        is HealthData.BodyTemperature -> DataSummary("Body temperature", "${formatNumber(celsius)} C", "Temperature reading", time)
        is HealthData.BasalMetabolicRate -> DataSummary("Basal metabolic rate", "${kcalPerDay.roundToInt()} kcal", "Daily resting burn estimate", time)
        is HealthData.HeartRate -> {
            val average = samples.map { it.bpm }.average().takeIf { !it.isNaN() }?.roundToInt()
            DataSummary(
                "Heart rate",
                average?.let { "$it bpm" } ?: "${samples.size} samples",
                "${samples.size} samples recorded",
                time
            )
        }
        is HealthData.HeartRateVariability -> DataSummary("Heart rate variability", "${formatNumber(ms)} ms", "RMSSD", time)
        is HealthData.BloodPressure -> DataSummary(
            "Blood pressure",
            "${systolicMmhg.roundToInt()}/${diastolicMmhg.roundToInt()}",
            bodyPosition,
            time
        )
        is HealthData.BloodGlucose -> DataSummary("Blood glucose", "${formatNumber(mgdl)} mg/dL", relationToMeal, time)
        is HealthData.OxygenSaturation -> DataSummary("Oxygen saturation", "${formatNumber(percentage)}%", "Blood oxygen", time)
        is HealthData.RespiratoryRate -> DataSummary("Respiratory rate", "${formatNumber(rpm)} rpm", "Breaths per minute", time)
        is HealthData.Vo2Max -> DataSummary("VO2 max", "${formatNumber(mlPerKgPerMin)}", "ml/kg/min", time)
        is HealthData.SleepSession -> DataSummary(
            "Sleep",
            "$durationMinutes min",
            if (stages.isEmpty()) "No stages recorded" else "${stages.size} sleep stages",
            time
        )
        is HealthData.Water -> DataSummary("Water", "${formatNumber(liters)} L", "Hydration logged", time)
        is HealthData.Nutrition -> DataSummary(
            "Nutrition",
            calories?.let { "${it.roundToInt()} kcal" } ?: "Logged",
            listOfNotNull(
                mealType.takeIf { it.isNotBlank() },
                proteinGrams?.let { "Protein ${formatNumber(it)} g" },
                fatGrams?.let { "Fat ${formatNumber(it)} g" },
                carbsGrams?.let { "Carbs ${formatNumber(it)} g" }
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

private fun HealthData.formattedTime(): String {
    val instant = time ?: startTime ?: endTime
    return instant?.toLocalDateTime(TimeZone.currentSystemDefault())?.format(displayFormat) ?: "Time unavailable"
}

private fun formatNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.roundToInt().toString() else (value * 10).roundToInt().let {
        "${it / 10}.${it % 10}"
    }

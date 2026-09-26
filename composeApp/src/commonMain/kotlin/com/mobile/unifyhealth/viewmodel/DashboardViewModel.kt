package com.mobile.unifyhealth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mobile.unifyhealth.data.HealthService
import com.mobile.unifyhealth.domain.action.RequestHealthAuthorizationAction
import com.mobile.unifyhealth.domain.buildFitnessDetailsSummary
import com.mobile.unifyhealth.domain.buildMetricInsight
import com.mobile.unifyhealth.domain.buildSleepCorrelationInsight
import com.mobile.unifyhealth.domain.buildSleepDetailsSummary
import com.mobile.unifyhealth.domain.usecase.CheckHealthAvailabilityUseCase
import com.mobile.unifyhealth.domain.usecase.HasHealthPermissionsUseCase
import com.mobile.unifyhealth.domain.usecase.ReadHealthDataUseCase
import com.mobile.unifyhealth.model.DashboardMetricState
import com.mobile.unifyhealth.model.DashboardRange
import com.mobile.unifyhealth.model.DateRangeBounds
import com.mobile.unifyhealth.model.FitnessDetailsSummary
import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.HealthDataType
import com.mobile.unifyhealth.model.MetricInsight
import com.mobile.unifyhealth.model.MetricRangeSummary
import com.mobile.unifyhealth.model.SamsungSleepDashboardState
import com.mobile.unifyhealth.model.SamsungSleepBloodOxygenState
import com.mobile.unifyhealth.model.SamsungSleepDay
import com.mobile.unifyhealth.model.SamsungSleepHeartRateState
import com.mobile.unifyhealth.model.SamsungSleepRespiratoryRateState
import com.mobile.unifyhealth.model.SamsungSleepSkinTemperatureState
import com.mobile.unifyhealth.model.SamsungTimedValue
import com.mobile.unifyhealth.model.SleepCorrelationInsight
import com.mobile.unifyhealth.model.SleepDetailsSummary
import com.mobile.unifyhealth.model.homeSyncTypes
import com.mobile.unifyhealth.model.toSamsungSleepSessionRenderState
import com.mobile.unifyhealth.util.formatDecimal
import com.mobile.unifyhealth.util.normalizedOxygenPercent
import com.mobile.unifyhealth.util.displayName
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

internal data class DashboardUiState(
    val selectedRange: DashboardRange = DashboardRange.SevenDays,
    val isServiceAvailable: Boolean = false,
    val hasDashboardPermissions: Boolean = false,
    val hasAllPermissions: Boolean = false,
    val isSyncing: Boolean = false,
    val statusMessage: AppStatusMessage = AppStatusMessage.CheckingHealthSources,
    val metrics: Map<HealthDataType, DashboardMetricState> =
        homeSyncTypes.associateWith { DashboardMetricState(it) },
    val derived: DashboardDerivedState = DashboardDerivedState(),
    val samsungSleep: SamsungSleepDashboardState = SamsungSleepDashboardState()
) {
    val isConnected: Boolean get() = isServiceAvailable && hasDashboardPermissions
}

internal data class DashboardDerivedState(
    val metricInsights: Map<HealthDataType, MetricInsight> =
        homeSyncTypes.associateWith { emptyMetricInsight(it) },
    val sleepDetails: SleepDetailsSummary = emptySleepDetailsSummary(),
    val fitnessDetails: FitnessDetailsSummary = emptyFitnessDetailsSummary(),
    val sleepCorrelation: SleepCorrelationInsight = emptySleepCorrelationInsight()
)

internal class DashboardViewModel(
    private val healthService: HealthService?
) : ViewModel() {
    private val checkHealthAvailability = CheckHealthAvailabilityUseCase(healthService)
    private val hasHealthPermissions = HasHealthPermissionsUseCase(healthService)
    private val readHealthData = ReadHealthDataUseCase(healthService)
    private val requestHealthAuthorization = RequestHealthAuthorizationAction(healthService)

    private val _uiState = MutableStateFlow(
        DashboardUiState(isServiceAvailable = healthService != null)
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var syncJob: Job? = null
    private var rangeDerivationJob: Job? = null

    private val sleepDetailTypes = setOf(
        HealthDataType.SLEEP,
        HealthDataType.OXYGEN_SATURATION,
        HealthDataType.HEART_RATE,
        HealthDataType.BODY_TEMPERATURE,
        HealthDataType.RESPIRATORY_RATE
    )

    init {
        viewModelScope.launch {
            val available = checkHealthAvailability()
            val hasPermissions = if (available) hasHealthPermissions(homeSyncTypes.toSet()) else false
            _uiState.update {
                it.copy(
                    isServiceAvailable = available,
                    hasDashboardPermissions = hasPermissions,
                    statusMessage = when {
                        healthService == null || !available -> AppStatusMessage.NoCompatibleHealthSource
                        hasPermissions -> AppStatusMessage.ConnectedReady
                        else -> AppStatusMessage.ConnectHealthSources
                    }
                )
            }
            if (available && hasPermissions) syncDashboard()
        }
        viewModelScope.launch {
            healthService?.permissionsAvailable?.collect { granted ->
                if (granted) {
                    _uiState.update {
                        it.copy(
                            hasDashboardPermissions = true,
                            statusMessage = AppStatusMessage.ConnectedReady
                        )
                    }
                    syncDashboard()
                }
            }
        }
    }

    fun selectRange(range: DashboardRange) {
        _uiState.update { it.copy(selectedRange = range) }
        if (_uiState.value.isConnected) {
            syncDashboard()
        } else {
            deriveFromCurrentMetrics(range)
        }
    }

    fun connectDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = AppStatusMessage.OpeningPermissionRequest) }
            requestHealthAuthorization(homeSyncTypes.toSet())
        }
    }

    fun requestAllPermissions() {
        viewModelScope.launch {
            requestHealthAuthorization(HealthDataType.entries.toSet())
            _uiState.update { it.copy(hasAllPermissions = true) }
        }
    }

    fun syncDashboard() {
        if (healthService == null || !_uiState.value.isConnected) return

        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            val range = _uiState.value.selectedRange
            val selectedDayIndex = _uiState.value.samsungSleep.selectedDayIndex
            val selectedSessionIndex = _uiState.value.samsungSleep.selectedSessionIndex
            _uiState.update {
                it.copy(
                    isSyncing = true,
                    statusMessage = AppStatusMessage.Syncing(range.detail.lowercase()),
                    metrics = it.metrics.mapValues { (_, metricState) ->
                        metricState.copy(isLoading = true, error = null)
                    }
                )
            }

            val bounds = range.bounds()
            val yearBounds = DashboardRange.Year.bounds()
            val results = withContext(Dispatchers.Default) {
                homeSyncTypes.associateWith { type ->
                    val readBounds = if (type in sleepDetailTypes) yearBounds else bounds
                    try {
                        Result.success(readHealthData(readBounds.start, readBounds.end, type))
                    } catch (throwable: Throwable) {
                        if (throwable is CancellationException) throw throwable
                        Result.failure(throwable)
                    }
                }
            }

            val nextMetrics = _uiState.value.metrics.mapValues { (type, metricState) ->
                results[type]?.fold(
                    onSuccess = { data -> metricState.copy(isLoading = false, data = data, error = null) },
                    onFailure = {
                        metricState.copy(
                            isLoading = false,
                            data = emptyList(),
                            error = "Could not read ${type.displayName().lowercase()}"
                        )
                    }
                ) ?: metricState.copy(isLoading = false)
            }
            val nextDerived = withContext(Dispatchers.Default) {
                buildDerivedDashboardState(nextMetrics, range)
            }
            val nextSamsungSleep = withContext(Dispatchers.Default) {
                buildSamsungSleepDashboardState(
                    metrics = nextMetrics,
                    selectedDayIndex = selectedDayIndex,
                    selectedSessionIndex = selectedSessionIndex
                )
            }

            _uiState.update {
                it.copy(
                    metrics = nextMetrics,
                    derived = nextDerived,
                    samsungSleep = nextSamsungSleep,
                    isSyncing = false,
                    statusMessage = AppStatusMessage.Updated(range.detail.lowercase())
                )
            }
        }
    }

    fun metricInsight(type: HealthDataType): MetricInsight =
        _uiState.value.derived.metricInsights[type] ?: emptyMetricInsight(type)

    fun selectSamsungSleepDay(index: Int) {
        val current = _uiState.value
        val lastIndex = current.samsungSleep.timelineDays.lastIndex
        if (lastIndex < 0) return
        rebuildSamsungSleepState(
            metrics = current.metrics,
            selectedDayIndex = index.coerceIn(0, lastIndex),
            selectedSessionIndex = 0
        )
    }

    fun selectSamsungSleepSession(index: Int) {
        val current = _uiState.value
        val lastIndex = current.samsungSleep.selectedDay?.sessions?.lastIndex ?: return
        rebuildSamsungSleepState(
            metrics = current.metrics,
            selectedDayIndex = current.samsungSleep.selectedDayIndex,
            selectedSessionIndex = index.coerceIn(0, lastIndex)
        )
    }

    private fun deriveFromCurrentMetrics(range: DashboardRange) {
        rangeDerivationJob?.cancel()
        rangeDerivationJob = viewModelScope.launch {
            val currentMetrics = _uiState.value.metrics
            val derived = withContext(Dispatchers.Default) {
                buildDerivedDashboardState(currentMetrics, range)
            }
            val samsungSleep = withContext(Dispatchers.Default) {
                buildSamsungSleepDashboardState(
                    metrics = currentMetrics,
                    selectedDayIndex = _uiState.value.samsungSleep.selectedDayIndex,
                    selectedSessionIndex = _uiState.value.samsungSleep.selectedSessionIndex
                )
            }
            _uiState.update { it.copy(derived = derived, samsungSleep = samsungSleep) }
        }
    }

    private fun rebuildSamsungSleepState(
        metrics: Map<HealthDataType, DashboardMetricState>,
        selectedDayIndex: Int,
        selectedSessionIndex: Int
    ) {
        rangeDerivationJob?.cancel()
        rangeDerivationJob = viewModelScope.launch {
            val samsungSleep = withContext(Dispatchers.Default) {
                buildSamsungSleepDashboardState(
                    metrics = metrics,
                    selectedDayIndex = selectedDayIndex,
                    selectedSessionIndex = selectedSessionIndex
                )
            }
            _uiState.update { it.copy(samsungSleep = samsungSleep) }
        }
    }
}

internal fun emptyMetricInsight(type: HealthDataType): MetricInsight =
    MetricInsight(
        title = type.displayName(),
        value = "No data",
        subtitle = "No synced data",
        stats = emptyList(),
        chartPoints = emptyList(),
        records = emptyList(),
        sleepStages = emptyList()
    )

private fun emptySleepDetailsSummary(): SleepDetailsSummary =
    SleepDetailsSummary(
        latestSession = null,
        averageMinutes = null,
        totalMinutes = 0L,
        sessions = 0,
        stageTotals = emptyList(),
        consistencyLabel = "More nights needed",
        sleepScore = null
    )

private fun emptyFitnessDetailsSummary(): FitnessDetailsSummary =
    FitnessDetailsSummary(
        steps = 0L,
        activeCalories = 0.0,
        exerciseMinutes = 0L,
        workoutCount = 0,
        latestWorkout = null
    )

private fun emptySleepCorrelationInsight(): SleepCorrelationInsight =
    SleepCorrelationInsight(
        sessions = emptyList(),
        overallHeartRate = emptyMetricRangeSummary(),
        overallOxygenSaturation = emptyMetricRangeSummary()
    )

private fun emptyMetricRangeSummary(): MetricRangeSummary =
    MetricRangeSummary(
        average = null,
        minimum = null,
        maximum = null,
        latest = null,
        sampleCount = 0
    )

private fun buildDerivedDashboardState(
    metrics: Map<HealthDataType, DashboardMetricState>,
    range: DashboardRange
): DashboardDerivedState {
    val sleepData = metrics[HealthDataType.SLEEP]?.data.orEmpty()
    val heartRateData = metrics[HealthDataType.HEART_RATE]?.data.orEmpty()
    val oxygenData = metrics[HealthDataType.OXYGEN_SATURATION]?.data.orEmpty()

    return DashboardDerivedState(
        metricInsights = homeSyncTypes.associateWith { type ->
            buildMetricInsight(type, metrics[type]?.data.orEmpty().within(range.bounds()), range)
        },
        sleepDetails = buildSleepDetailsSummary(sleepData),
        fitnessDetails = buildFitnessDetailsSummary(
            stepsData = metrics[HealthDataType.STEPS]?.data.orEmpty(),
            energyData = metrics[HealthDataType.ACTIVE_ENERGY_BURNED]?.data.orEmpty(),
            exerciseData = metrics[HealthDataType.EXERCISE]?.data.orEmpty()
        ),
        sleepCorrelation = buildSleepCorrelationInsight(
            sleepData = sleepData,
            heartRateData = heartRateData,
            oxygenData = oxygenData
        )
    )
}

private fun List<HealthData>.within(bounds: DateRangeBounds): List<HealthData> =
    filter { data ->
        val start = data.startTime ?: data.time ?: data.endTime
        val end = data.endTime ?: data.time ?: data.startTime
        when {
            start == null && end == null -> false
            start == null -> {
                val currentEnd = end ?: return@filter false
                currentEnd in bounds.start..bounds.end
            }
            end == null -> {
                val currentStart = start
                currentStart in bounds.start..bounds.end
            }
            else -> start <= bounds.end && end >= bounds.start
        }
    }

private fun buildSamsungSleepDashboardState(
    metrics: Map<HealthDataType, DashboardMetricState>,
    selectedDayIndex: Int,
    selectedSessionIndex: Int
): SamsungSleepDashboardState {
    val sleepSessions = metrics[HealthDataType.SLEEP]?.data.orEmpty()
        .filterIsInstance<HealthData.SleepSession>()
        .sortedBy { it.startTime }
    val oxygenReadings = metrics[HealthDataType.OXYGEN_SATURATION]?.data.orEmpty()
        .filterIsInstance<HealthData.OxygenSaturation>()
        .sortedBy { it.time }
    val heartSamples = metrics[HealthDataType.HEART_RATE]?.data.orEmpty()
        .filterIsInstance<HealthData.HeartRate>()
        .flatMap { it.samples }
        .sortedBy { it.time }
    val skinTemperatures = metrics[HealthDataType.BODY_TEMPERATURE]?.data.orEmpty()
        .filterIsInstance<HealthData.BodyTemperature>()
        .sortedBy { it.time }
    val respiratoryRates = metrics[HealthDataType.RESPIRATORY_RATE]?.data.orEmpty()
        .filterIsInstance<HealthData.RespiratoryRate>()
        .sortedBy { it.time }

    val timeZone = TimeZone.currentSystemDefault()
    val today = kotlin.time.Clock.System.now().toLocalDateTime(timeZone).date
    val sessionsByWakeDate = sleepSessions.groupBy { it.endTime.toLocalDateTime(timeZone).date }
    val timelineDays = buildSamsungSleepTimelineDays(
        latestDate = today,
        sessionsByWakeDate = sessionsByWakeDate,
        timeZone = timeZone,
        historyDays = 3650
    )
    if (timelineDays.isEmpty()) return SamsungSleepDashboardState()

    val nextDayIndex = selectedDayIndex.coerceIn(0, timelineDays.lastIndex)
    val selectedDay = timelineDays[nextDayIndex]
    val nextSessionIndex = selectedSessionIndex.coerceIn(0, selectedDay.sessions.lastIndex.coerceAtLeast(0))
    val selectedSession = selectedDay.sessions.getOrNull(nextSessionIndex)
    val activeStart = selectedSession?.startTime ?: selectedDay.start
    val activeEnd = selectedSession?.endTime ?: selectedDay.end

    val dayOxygen = oxygenReadings.filter { it.time in activeStart..activeEnd }
    val dayHeart = heartSamples.filter { it.time in activeStart..activeEnd }
    val daySkinTemperature = skinTemperatures.filter { it.time in activeStart..activeEnd }
    val dayRespiratoryRate = respiratoryRates.filter { it.time in activeStart..activeEnd }

    return SamsungSleepDashboardState(
        timelineDays = timelineDays,
        selectedDayIndex = nextDayIndex,
        selectedSessionIndex = nextSessionIndex,
        selectedDay = selectedDay,
        selectedSession = selectedSession,
        bloodOxygen = buildSamsungBloodOxygenState(dayOxygen),
        skinTemperature = buildSamsungSkinTemperatureState(daySkinTemperature),
        heartRate = buildSamsungHeartRateState(dayHeart),
        respiratoryRate = buildSamsungRespiratoryRateState(dayRespiratoryRate),
        selectedSessionRenderState = selectedSession?.toSamsungSleepSessionRenderState()
    )
}

private fun buildSamsungBloodOxygenState(
    readings: List<HealthData.OxygenSaturation>
): SamsungSleepBloodOxygenState {
    val values = readings.map { SamsungTimedValue(it.time, it.percentage.normalizedOxygenPercent()) }
    val average = values.map { it.value }.averageOrNull()
    return SamsungSleepBloodOxygenState(
        values = values,
        averageLabel = average?.let { "${it.roundToInt()}%" } ?: "--",
        showRecurringFluctuations = values.size >= 8
    )
}

private fun buildSamsungSkinTemperatureState(
    readings: List<HealthData.BodyTemperature>
): SamsungSleepSkinTemperatureState {
    val baseline = readings.map { it.celsius }.averageOrNull()
    val values = readings.map { reading ->
        SamsungTimedValue(
            time = reading.time,
            value = baseline?.let { celsiusToFahrenheit(reading.celsius - it) } ?: 0.0
        )
    }
    val min = values.minOfOrNull { it.value }
    val max = values.maxOfOrNull { it.value }
    return SamsungSleepSkinTemperatureState(
        values = values,
        rangeLabel = if (min != null && max != null) {
            "${min.signedOneDecimal()} to ${max.signedOneDecimal()} °F"
        } else {
            "-- to -- °F"
        }
    )
}

private fun buildSamsungHeartRateState(
    samples: List<HealthData.HeartRateSample>
): SamsungSleepHeartRateState {
    val values = samples.map { SamsungTimedValue(it.time, it.bpm.toDouble()) }
    val average = values.map { it.value }.averageOrNull()
    return SamsungSleepHeartRateState(
        values = values,
        averageLabel = average?.let { "${it.roundToInt()} bpm" } ?: "--",
        fixedMin = values.minOfOrNull { it.value }?.minus(8.0),
        fixedMax = max(90.0, values.maxOfOrNull { it.value } ?: 90.0)
    )
}

private fun buildSamsungRespiratoryRateState(
    readings: List<HealthData.RespiratoryRate>
): SamsungSleepRespiratoryRateState {
    val average = readings.map { it.rpm }.averageOrNull()
    return SamsungSleepRespiratoryRateState(
        averageLabel = average?.let { "${it.formatDecimal()} times/min" } ?: "--"
    )
}

private fun List<Double>.averageOrNull(): Double? = if (isEmpty()) null else average()

private fun celsiusToFahrenheit(celsius: Double): Double = celsius * 9.0 / 5.0

private fun Double.signedOneDecimal(): String {
    val rounded = (this * 10.0).roundToInt() / 10.0
    val prefix = if (rounded > 0) "+" else ""
    return "$prefix${rounded.formatDecimal()}"
}

private fun buildSamsungSleepTimelineDays(
    latestDate: LocalDate,
    sessionsByWakeDate: Map<LocalDate, List<HealthData.SleepSession>>,
    timeZone: TimeZone,
    historyDays: Int
): List<SamsungSleepDay> =
    (historyDays - 1 downTo 0).map { offset ->
        val date = latestDate.minus(DatePeriod(days = offset))
        val nextDate = date.plus(DatePeriod(days = 1))
        SamsungSleepDay(
            date = date,
            label = "${date.month.ordinal + 1}/${date.day}",
            start = date.atStartOfDayIn(timeZone),
            end = nextDate.atStartOfDayIn(timeZone),
            sessions = sessionsByWakeDate[date].orEmpty().sortedBy { it.startTime }
        )
    }

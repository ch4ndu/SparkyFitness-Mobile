package com.mobile.unifyhealth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mobile.unifyhealth.data.HealthService
import com.mobile.unifyhealth.domain.usecase.ReadHealthDataUseCase
import com.mobile.unifyhealth.model.HealthCategory
import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.HealthDataType
import com.mobile.unifyhealth.util.displayName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

internal data class AllMetricsBrowserUiState(
    val healthData: List<HealthData> = emptyList(),
    val selectedCategory: HealthCategory = HealthCategory.Activity,
    val selectedType: HealthDataType = HealthDataType.STEPS,
    val isLoading: Boolean = false,
    val statusMessage: String = "Choose a metric to sync"
)

internal class AllMetricsBrowserViewModel(
    healthService: HealthService?
) : ViewModel() {
    private val readHealthData = ReadHealthDataUseCase(healthService)
    private val _uiState = MutableStateFlow(AllMetricsBrowserUiState())
    private var syncJob: Job? = null
    val uiState: StateFlow<AllMetricsBrowserUiState> = _uiState.asStateFlow()

    fun updateAccess(hasPermissions: Boolean) {
        _uiState.update {
            it.copy(
                statusMessage = if (hasPermissions) {
                    "Choose a metric to sync"
                } else {
                    "Request all-data permissions to browse every metric"
                }
            )
        }
    }

    fun selectCategory(category: HealthCategory) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                selectedType = category.types.first(),
                healthData = emptyList(),
                statusMessage = "Choose a metric to sync"
            )
        }
    }

    fun syncSelectedMetric() {
        val selected = _uiState.value.selectedType
        syncMetric(selected)
    }

    fun syncMetric(type: HealthDataType) {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedType = type,
                    isLoading = true,
                    healthData = emptyList(),
                    statusMessage = "Syncing ${type.displayName()}"
                )
            }
            val now = Clock.System.now()
            val result = withContext(Dispatchers.Default) {
                try {
                    Result.success(
                        readHealthData(
                            now.minus(15.days),
                            now,
                            type
                        )
                    )
                } catch (throwable: Throwable) {
                    if (throwable is CancellationException) throw throwable
                    Result.failure(throwable)
                }
            }
            val data = result.getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    healthData = data,
                    isLoading = false,
                    statusMessage = when {
                        result.isFailure -> "Could not sync ${type.displayName().lowercase()}"
                        data.isEmpty() -> "No ${type.displayName().lowercase()} found in the last 15 days"
                        else -> "${data.size} ${type.displayName().lowercase()} records synced"
                    }
                )
            }
        }
    }
}

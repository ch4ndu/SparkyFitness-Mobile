package com.mobile.unifyhealth.viewmodel

import androidx.lifecycle.ViewModel
import com.mobile.unifyhealth.model.HealthDataType
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.MutableStateFlow

internal sealed class AppScreen {
    data object Home : AppScreen()
    data object AllMetrics : AppScreen()
    data object SamsungSleepDashboard : AppScreen()
    data class Detail(val type: HealthDataType) : AppScreen()
}

internal enum class HealthHomeTab {
    Today,
    Fitness,
    Sleep,
    Dashboard
}

internal sealed class AppStatusMessage {
    data object CheckingHealthSources : AppStatusMessage()
    data object NoCompatibleHealthSource : AppStatusMessage()
    data object ConnectedReady : AppStatusMessage()
    data object ConnectHealthSources : AppStatusMessage()
    data object OpeningPermissionRequest : AppStatusMessage()
    data class Syncing(val rangeDetail: String) : AppStatusMessage()
    data class Updated(val rangeDetail: String) : AppStatusMessage()
}

internal data class AppUiState(
    val screen: AppScreen = AppScreen.Home,
    val selectedHomeTab: HealthHomeTab = HealthHomeTab.Today
)

internal class AppViewModel(
    initialScreen: AppScreen = AppScreen.Home
) : ViewModel() {
    private val backStack = mutableListOf<AppScreen>()
    private val _uiState = MutableStateFlow(
        AppUiState(
            screen = initialScreen
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    fun selectHomeTab(tab: HealthHomeTab) {
        _uiState.update { it.copy(selectedHomeTab = tab) }
    }

    fun navigateTo(nextScreen: AppScreen) {
        val current = _uiState.value.screen
        backStack += current
        _uiState.update { it.copy(screen = nextScreen) }
    }

    fun navigateBack() {
        val previous = backStack.removeLastOrNull()
        _uiState.update {
            it.copy(screen = previous ?: AppScreen.Home)
        }
    }
}

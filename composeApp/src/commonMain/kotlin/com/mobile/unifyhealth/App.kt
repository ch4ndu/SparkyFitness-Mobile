@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.mobile.unifyhealth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mobile.unifyhealth.data.HealthService
import com.mobile.unifyhealth.model.DashboardMetricState
import com.mobile.unifyhealth.model.DashboardRange
import com.mobile.unifyhealth.model.HealthDataType
import com.mobile.unifyhealth.platform.PlatformBackHandler
import com.mobile.unifyhealth.ui.screen.AllMetricsBrowserScreen
import com.mobile.unifyhealth.ui.screen.GoogleFitnessScreen
import com.mobile.unifyhealth.ui.screen.GoogleSleepScreen
import com.mobile.unifyhealth.ui.screen.GoogleTodayScreen
import com.mobile.unifyhealth.ui.screen.MetricDetailScreen
import com.mobile.unifyhealth.ui.screen.SamsungDashboardScreen
import com.mobile.unifyhealth.ui.screen.SamsungSleepDashboardScreen
import com.mobile.unifyhealth.ui.theme.UnifyHealthAppTheme
import com.mobile.unifyhealth.ui.theme.UnifyHealthTheme
import com.mobile.unifyhealth.ui.theme.SamsungBlack
import com.mobile.unifyhealth.ui.theme.SamsungText
import com.mobile.unifyhealth.util.displayName
import com.mobile.unifyhealth.viewmodel.AppScreen
import com.mobile.unifyhealth.viewmodel.AppStatusMessage
import com.mobile.unifyhealth.viewmodel.AppViewModel
import com.mobile.unifyhealth.viewmodel.DashboardDerivedState
import com.mobile.unifyhealth.viewmodel.DashboardViewModel
import com.mobile.unifyhealth.viewmodel.HealthHomeTab
import com.mobile.unifyhealth.viewmodel.emptyMetricInsight
import org.jetbrains.compose.resources.stringResource
import sparkyfitness_mobile.composeapp.generated.resources.Res
import sparkyfitness_mobile.composeapp.generated.resources.action_back
import sparkyfitness_mobile.composeapp.generated.resources.action_browse_all
import sparkyfitness_mobile.composeapp.generated.resources.screen_all_health_data
import sparkyfitness_mobile.composeapp.generated.resources.screen_all_health_data_subtitle
import sparkyfitness_mobile.composeapp.generated.resources.screen_detail_subtitle
import sparkyfitness_mobile.composeapp.generated.resources.screen_samsung_sleep
import sparkyfitness_mobile.composeapp.generated.resources.screen_samsung_sleep_subtitle
import sparkyfitness_mobile.composeapp.generated.resources.status_checking_health_sources
import sparkyfitness_mobile.composeapp.generated.resources.status_connect_health_sources
import sparkyfitness_mobile.composeapp.generated.resources.status_connected_ready
import sparkyfitness_mobile.composeapp.generated.resources.status_no_compatible_health_source
import sparkyfitness_mobile.composeapp.generated.resources.status_opening_permission_request
import sparkyfitness_mobile.composeapp.generated.resources.status_syncing
import sparkyfitness_mobile.composeapp.generated.resources.status_updated
import sparkyfitness_mobile.composeapp.generated.resources.tab_dashboard
import sparkyfitness_mobile.composeapp.generated.resources.tab_dashboard_subtitle
import sparkyfitness_mobile.composeapp.generated.resources.tab_fitness
import sparkyfitness_mobile.composeapp.generated.resources.tab_fitness_subtitle
import sparkyfitness_mobile.composeapp.generated.resources.tab_sleep
import sparkyfitness_mobile.composeapp.generated.resources.tab_sleep_subtitle
import sparkyfitness_mobile.composeapp.generated.resources.tab_today
import sparkyfitness_mobile.composeapp.generated.resources.tab_today_subtitle

@Composable
fun App(
    healthService: HealthService?,
    launchSamsungSleep: Boolean = false
) {
    val appViewModel = viewModel {
        AppViewModel(
            initialScreen = if (launchSamsungSleep) AppScreen.SamsungSleepDashboard else AppScreen.Home
        )
    }
    val dashboardViewModel = viewModel {
        DashboardViewModel(healthService = healthService)
    }
    val uiState by appViewModel.uiState.collectAsState()
    val dashboardState by dashboardViewModel.uiState.collectAsState()

    UnifyHealthAppTheme {
        PlatformBackHandler(
            enabled = uiState.screen != AppScreen.Home,
            onBack = appViewModel::navigateBack
        )
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                AppTopBar(
                    screen = uiState.screen,
                    selectedHomeTab = uiState.selectedHomeTab,
                    onBack = appViewModel::navigateBack,
                    onBrowseAll = { appViewModel.navigateTo(AppScreen.AllMetrics) }
                )
            },
            bottomBar = {
                if (uiState.screen == AppScreen.Home) {
                    HealthHomeBottomBar(
                        selectedTab = uiState.selectedHomeTab,
                        onTabSelected = appViewModel::selectHomeTab
                    )
                }
            }
        ) { paddingValues ->
            when (val currentScreen = uiState.screen) {
                AppScreen.Home -> MainHealthScreen(
                    paddingValues = paddingValues,
                    selectedTab = uiState.selectedHomeTab,
                    isConnected = healthService != null && dashboardState.isConnected,
                    isServiceAvailable = dashboardState.isServiceAvailable,
                    isSyncing = dashboardState.isSyncing,
                    statusMessage = dashboardState.statusMessage.text(),
                    selectedRange = dashboardState.selectedRange,
                    metrics = dashboardState.metrics,
                    derivedDashboard = dashboardState.derived,
                    onRangeSelected = dashboardViewModel::selectRange,
                    onConnect = dashboardViewModel::connectDashboard,
                    onRefresh = dashboardViewModel::syncDashboard,
                    onOpenMetric = { appViewModel.navigateTo(AppScreen.Detail(it)) },
                    onOpenSamsungSleep = { appViewModel.navigateTo(AppScreen.SamsungSleepDashboard) },
                    onBrowseAll = { appViewModel.navigateTo(AppScreen.AllMetrics) }
                )
                AppScreen.SamsungSleepDashboard -> SamsungSleepDashboardScreen(
                    paddingValues = paddingValues,
                    state = dashboardState.samsungSleep,
                    onDaySelected = dashboardViewModel::selectSamsungSleepDay,
                    onSessionSelected = dashboardViewModel::selectSamsungSleepSession,
                    onOpenMetric = { appViewModel.navigateTo(AppScreen.Detail(it)) }
                )
                is AppScreen.Detail -> MetricDetailScreen(
                    paddingValues = paddingValues,
                    type = currentScreen.type,
                    range = dashboardState.selectedRange,
                    state = dashboardState.metrics[currentScreen.type] ?: DashboardMetricState(currentScreen.type),
                    insight = dashboardState.derived.metricInsights[currentScreen.type] ?: emptyMetricInsight(currentScreen.type),
                    sleepCorrelation = dashboardState.derived.sleepCorrelation,
                    onBack = appViewModel::navigateBack
                )
                AppScreen.AllMetrics -> AllMetricsBrowserScreen(
                    paddingValues = paddingValues,
                    healthService = healthService,
                    isServiceAvailable = dashboardState.isServiceAvailable,
                    hasPermissions = dashboardState.hasAllPermissions,
                    onRequestPermissions = dashboardViewModel::requestAllPermissions
                )
            }
        }
    }
}

@Composable
private fun AppTopBar(
    screen: AppScreen,
    selectedHomeTab: HealthHomeTab,
    onBack: () -> Unit,
    onBrowseAll: () -> Unit
) {
    if (screen == AppScreen.SamsungSleepDashboard) {
        SamsungSleepTopBar(onBack = onBack)
        return
    }

    TopAppBar(
        title = {
            androidx.compose.foundation.layout.Column {
                Text(
                    when (screen) {
                        AppScreen.Home -> selectedHomeTab.titleText()
                        AppScreen.AllMetrics -> stringResource(Res.string.screen_all_health_data)
                        AppScreen.SamsungSleepDashboard -> stringResource(Res.string.screen_samsung_sleep)
                        is AppScreen.Detail -> screen.type.displayName()
                    },
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    when (screen) {
                        AppScreen.Home -> selectedHomeTab.subtitleText()
                        AppScreen.AllMetrics -> stringResource(Res.string.screen_all_health_data_subtitle)
                        AppScreen.SamsungSleepDashboard -> stringResource(Res.string.screen_samsung_sleep_subtitle)
                        is AppScreen.Detail -> stringResource(Res.string.screen_detail_subtitle)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        navigationIcon = {
            if (screen != AppScreen.Home) {
                TextButton(onClick = onBack) { Text(stringResource(Res.string.action_back)) }
            }
        },
        actions = {
            if (screen == AppScreen.Home) {
                TextButton(onClick = onBrowseAll) { Text(stringResource(Res.string.action_browse_all)) }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Composable
private fun SamsungSleepTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = {
            Text(
                "Sleep",
                color = SamsungText,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 21.sp
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                SamsungToolbarGlyph(SamsungToolbarIcon.Back)
            }
        },
        actions = {
            IconButton(onClick = {}) { SamsungToolbarGlyph(SamsungToolbarIcon.Share) }
            IconButton(onClick = {}) { SamsungToolbarGlyph(SamsungToolbarIcon.Chart) }
            IconButton(onClick = {}) { SamsungToolbarGlyph(SamsungToolbarIcon.More) }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = SamsungBlack,
            titleContentColor = SamsungText,
            navigationIconContentColor = SamsungText,
            actionIconContentColor = SamsungText
        )
    )
}

@Composable
private fun SamsungToolbarGlyph(icon: SamsungToolbarIcon) {
    Canvas(modifier = Modifier.size(30.dp)) {
        val stroke = 3.4f
        when (icon) {
            SamsungToolbarIcon.Back -> {
                drawLine(SamsungText, Offset(size.width * 0.70f, size.height * 0.14f), Offset(size.width * 0.30f, size.height * 0.50f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(SamsungText, Offset(size.width * 0.30f, size.height * 0.50f), Offset(size.width * 0.70f, size.height * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
            }
            SamsungToolbarIcon.Share -> {
                val a = Offset(size.width * 0.30f, size.height * 0.52f)
                val b = Offset(size.width * 0.70f, size.height * 0.26f)
                val c = Offset(size.width * 0.72f, size.height * 0.78f)
                drawLine(SamsungText, a, b, strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(SamsungText, a, c, strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(SamsungText, radius = 4.4f, center = a)
                drawCircle(SamsungText, radius = 4.4f, center = b)
                drawCircle(SamsungText, radius = 4.4f, center = c)
            }
            SamsungToolbarIcon.Chart -> {
                listOf(0.30f, 0.52f, 0.74f).forEachIndexed { index, x ->
                    val top = listOf(0.62f, 0.42f, 0.22f)[index]
                    drawLine(SamsungText, Offset(size.width * x, size.height * 0.82f), Offset(size.width * x, size.height * top), strokeWidth = stroke, cap = StrokeCap.Round)
                }
            }
            SamsungToolbarIcon.More -> {
                listOf(0.28f, 0.50f, 0.72f).forEach { y ->
                    drawCircle(SamsungText, radius = 3.3f, center = Offset(size.width * 0.50f, size.height * y))
                }
            }
        }
    }
}

private enum class SamsungToolbarIcon {
    Back,
    Share,
    Chart,
    More
}

@Composable
private fun HealthHomeBottomBar(
    selectedTab: HealthHomeTab,
    onTabSelected: (HealthHomeTab) -> Unit
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        HealthHomeTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onTabSelected(tab) },
                icon = { TabGlyph(tab = tab, selected = selectedTab == tab) },
                label = { Text(tab.labelText()) }
            )
        }
    }
}

@Composable
private fun TabGlyph(tab: HealthHomeTab, selected: Boolean) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val size = UnifyHealthTheme.dimens.bottomBarIcon
    Canvas(modifier = Modifier.size(size)) {
        when (tab) {
            HealthHomeTab.Today -> {
                drawCircle(color = color, radius = this.size.minDimension * 0.34f, center = center)
                drawCircle(color = Color.White, radius = this.size.minDimension * 0.18f, center = center)
            }
            HealthHomeTab.Fitness -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(this.size.width * 0.12f, this.size.height * 0.42f),
                    size = Size(this.size.width * 0.76f, this.size.height * 0.16f),
                    cornerRadius = CornerRadius(20f, 20f)
                )
                drawCircle(color = color, radius = this.size.minDimension * 0.16f, center = Offset(this.size.width * 0.18f, this.size.height * 0.5f))
                drawCircle(color = color, radius = this.size.minDimension * 0.16f, center = Offset(this.size.width * 0.82f, this.size.height * 0.5f))
            }
            HealthHomeTab.Sleep -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(this.size.width * 0.18f, this.size.height * 0.25f),
                    size = Size(this.size.width * 0.64f, this.size.height * 0.5f),
                    cornerRadius = CornerRadius(16f, 16f)
                )
            }
            HealthHomeTab.Dashboard -> {
                val cell = this.size.minDimension * 0.28f
                listOf(
                    Offset(this.size.width * 0.16f, this.size.height * 0.16f),
                    Offset(this.size.width * 0.56f, this.size.height * 0.16f),
                    Offset(this.size.width * 0.16f, this.size.height * 0.56f),
                    Offset(this.size.width * 0.56f, this.size.height * 0.56f)
                ).forEach {
                    drawRoundRect(color = color, topLeft = it, size = Size(cell, cell), cornerRadius = CornerRadius(8f, 8f))
                }
            }
        }
    }
}

@Composable
private fun MainHealthScreen(
    paddingValues: androidx.compose.foundation.layout.PaddingValues,
    selectedTab: HealthHomeTab,
    isConnected: Boolean,
    isServiceAvailable: Boolean,
    isSyncing: Boolean,
    statusMessage: String,
    selectedRange: DashboardRange,
    metrics: Map<HealthDataType, DashboardMetricState>,
    derivedDashboard: DashboardDerivedState,
    onRangeSelected: (DashboardRange) -> Unit,
    onConnect: () -> Unit,
    onRefresh: () -> Unit,
    onOpenMetric: (HealthDataType) -> Unit,
    onOpenSamsungSleep: () -> Unit,
    onBrowseAll: () -> Unit
) {
    when (selectedTab) {
        HealthHomeTab.Today -> GoogleTodayScreen(
            paddingValues = paddingValues,
            isConnected = isConnected,
            isServiceAvailable = isServiceAvailable,
            isSyncing = isSyncing,
            statusMessage = statusMessage,
            selectedRange = selectedRange,
            metrics = metrics,
            stepsInsight = derivedDashboard.metricInsights[HealthDataType.STEPS] ?: emptyMetricInsight(HealthDataType.STEPS),
            sleepInsight = derivedDashboard.metricInsights[HealthDataType.SLEEP] ?: emptyMetricInsight(HealthDataType.SLEEP),
            sleepDetails = derivedDashboard.sleepDetails,
            heartInsight = derivedDashboard.metricInsights[HealthDataType.HEART_RATE] ?: emptyMetricInsight(HealthDataType.HEART_RATE),
            oxygenInsight = derivedDashboard.metricInsights[HealthDataType.OXYGEN_SATURATION] ?: emptyMetricInsight(HealthDataType.OXYGEN_SATURATION),
            onRangeSelected = onRangeSelected,
            onConnect = onConnect,
            onRefresh = onRefresh,
            onOpenMetric = onOpenMetric
        )
        HealthHomeTab.Fitness -> GoogleFitnessScreen(
            paddingValues = paddingValues,
            selectedRange = selectedRange,
            metrics = metrics,
            derivedDashboard = derivedDashboard,
            onRangeSelected = onRangeSelected,
            onOpenMetric = onOpenMetric
        )
        HealthHomeTab.Sleep -> GoogleSleepScreen(
            paddingValues = paddingValues,
            selectedRange = selectedRange,
            sleepInsight = derivedDashboard.metricInsights[HealthDataType.SLEEP] ?: emptyMetricInsight(HealthDataType.SLEEP),
            sleepDetails = derivedDashboard.sleepDetails,
            sleepCorrelation = derivedDashboard.sleepCorrelation,
            onRangeSelected = onRangeSelected,
            onOpenMetric = onOpenMetric
        )
        HealthHomeTab.Dashboard -> SamsungDashboardScreen(
            paddingValues = paddingValues,
            isConnected = isConnected,
            isServiceAvailable = isServiceAvailable,
            isSyncing = isSyncing,
            statusMessage = statusMessage,
            selectedRange = selectedRange,
            metrics = metrics,
            derivedDashboard = derivedDashboard,
            onRangeSelected = onRangeSelected,
            onConnect = onConnect,
            onRefresh = onRefresh,
            onOpenMetric = onOpenMetric,
            onOpenSamsungSleep = onOpenSamsungSleep,
            onBrowseAll = onBrowseAll
        )
    }
}

@Composable
private fun HealthHomeTab.labelText(): String = when (this) {
    HealthHomeTab.Today -> stringResource(Res.string.tab_today)
    HealthHomeTab.Fitness -> stringResource(Res.string.tab_fitness)
    HealthHomeTab.Sleep -> stringResource(Res.string.tab_sleep)
    HealthHomeTab.Dashboard -> stringResource(Res.string.tab_dashboard)
}

@Composable
private fun HealthHomeTab.titleText(): String = labelText()

@Composable
private fun HealthHomeTab.subtitleText(): String = when (this) {
    HealthHomeTab.Today -> stringResource(Res.string.tab_today_subtitle)
    HealthHomeTab.Fitness -> stringResource(Res.string.tab_fitness_subtitle)
    HealthHomeTab.Sleep -> stringResource(Res.string.tab_sleep_subtitle)
    HealthHomeTab.Dashboard -> stringResource(Res.string.tab_dashboard_subtitle)
}

@Composable
private fun AppStatusMessage.text(): String = when (this) {
    AppStatusMessage.CheckingHealthSources -> stringResource(Res.string.status_checking_health_sources)
    AppStatusMessage.NoCompatibleHealthSource -> stringResource(Res.string.status_no_compatible_health_source)
    AppStatusMessage.ConnectedReady -> stringResource(Res.string.status_connected_ready)
    AppStatusMessage.ConnectHealthSources -> stringResource(Res.string.status_connect_health_sources)
    AppStatusMessage.OpeningPermissionRequest -> stringResource(Res.string.status_opening_permission_request)
    is AppStatusMessage.Syncing -> stringResource(Res.string.status_syncing, rangeDetail)
    is AppStatusMessage.Updated -> stringResource(Res.string.status_updated, rangeDetail)
}

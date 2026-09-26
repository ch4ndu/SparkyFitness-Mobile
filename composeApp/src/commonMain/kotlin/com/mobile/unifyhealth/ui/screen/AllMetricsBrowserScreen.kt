@file:OptIn(ExperimentalMaterial3Api::class)

package com.mobile.unifyhealth.ui.screen

import com.mobile.unifyhealth.data.*
import com.mobile.unifyhealth.domain.*
import com.mobile.unifyhealth.model.*
import com.mobile.unifyhealth.ui.component.*
import com.mobile.unifyhealth.ui.theme.*
import com.mobile.unifyhealth.util.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.HealthDataType
import com.mobile.unifyhealth.viewmodel.AllMetricsBrowserViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.days


@Composable
internal fun AllMetricsBrowserScreen(
    paddingValues: PaddingValues,
    healthService: HealthService?,
    isServiceAvailable: Boolean,
    hasPermissions: Boolean,
    onRequestPermissions: () -> Unit
) {
    val viewModel = viewModel { AllMetricsBrowserViewModel(healthService) }
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(hasPermissions) {
        viewModel.updateAccess(hasPermissions)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(paddingValues),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ConnectionSummary(
                isConnected = healthService != null && isServiceAvailable && hasPermissions,
                isServiceAvailable = isServiceAvailable,
                isLoading = uiState.isLoading,
                statusMessage = uiState.statusMessage,
                recordCount = uiState.healthData.size,
                selectedType = uiState.selectedType,
                onConnect = onRequestPermissions,
                canConnect = healthService != null && isServiceAvailable && !hasPermissions
            )
        }
        item {
            CategorySelector(
                selectedCategory = uiState.selectedCategory,
                onSelect = viewModel::selectCategory
            )
        }
        item {
            MetricSelector(
                selectedType = uiState.selectedType,
                types = uiState.selectedCategory.types,
                enabled = healthService != null && isServiceAvailable && hasPermissions,
                isLoading = uiState.isLoading,
                onSelect = viewModel::syncMetric
            )
        }
        item {
            SectionHeader("Recent records", if (uiState.healthData.isEmpty()) "Last 15 days" else "${uiState.healthData.size} items")
        }
        if (uiState.healthData.isEmpty()) {
            item {
                EmptyResults(
                    enabled = healthService != null && isServiceAvailable && hasPermissions,
                    isLoading = uiState.isLoading,
                    selectedType = uiState.selectedType
                )
            }
        } else {
            items(uiState.healthData) { dataPoint ->
                HealthDataSummaryCard(dataPoint.summary())
            }
        }
    }
}

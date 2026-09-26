@file:OptIn(ExperimentalMaterial3Api::class)

package com.mobile.unifyhealth.ui.component

import com.mobile.unifyhealth.domain.*
import com.mobile.unifyhealth.model.*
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
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.days


@Composable
internal fun CategorySelector(
    selectedCategory: HealthCategory,
    onSelect: (HealthCategory) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader("Browse data", "Grouped by use")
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
internal fun MetricSelector(
    selectedType: HealthDataType,
    types: List<HealthDataType>,
    enabled: Boolean,
    isLoading: Boolean,
    onSelect: (HealthDataType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader("Metrics", if (enabled) "Tap to sync" else "Connect first")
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
internal fun MetricTile(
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
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .background(metricColor(type), RoundedCornerShape(999.dp))
            )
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
internal fun EmptyResults(enabled: Boolean, isLoading: Boolean, selectedType: HealthDataType) {
    EmptyState(
        title = when {
            isLoading -> "Syncing ${selectedType.displayName()}"
            enabled -> "No records loaded"
            else -> "Connect to view records"
        },
        detail = when {
            isLoading -> "The latest data from the last 15 days will appear here."
            enabled -> "Choose any metric above to fetch recent health data."
            else -> "Grant health permissions, then select a metric to sync."
        }
    )
}

@Composable
internal fun ConnectionSummary(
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
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, Color(0xFF236A55))))
                .padding(18.dp),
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
            Text(statusMessage, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.84f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryStat(Modifier.weight(1f), "Current metric", selectedType.displayName())
                SummaryStat(Modifier.weight(1f), "Synced", recordCount.toString())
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
                    Text("Request all permissions", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}


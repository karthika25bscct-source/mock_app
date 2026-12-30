package com.tyretrack.app.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tyretrack.app.components.EmptyState
import com.tyretrack.app.components.ListRow
import com.tyretrack.app.presentation.DateRangeFilter
import com.tyretrack.app.presentation.PressureHistoryViewModel
import com.tyretrack.app.presentation.PressureHistoryViewModelFactory
import com.tyretrack.app.services.PressureService
import com.tyretrack.app.services.SupabasePressureLog
import com.tyretrack.app.services.TyreService
import com.tyretrack.app.services.VehicleService
import com.tyretrack.app.utils.PressureStatusHelper

private val HISTORY_POSITIONS = listOf("Front Left", "Front Right", "Rear Left", "Rear Right", "Spare")

@Composable
fun PressureHistoryScreen(
    pressureService: PressureService,
    vehicleService: VehicleService,
    tyreService: TyreService
) {
    val vm: PressureHistoryViewModel = viewModel(
        factory = PressureHistoryViewModelFactory(pressureService, vehicleService, tyreService)
    )
    val state by vm.state.collectAsState()
    val filteredLogs = remember(
        state.allLogs,
        state.selectedVehicleId,
        state.selectedPosition,
        state.dateFilter,
        state.tyres
    ) {
        state.filteredLogs
    }
    val vehicleById = remember(state.vehicles) { state.vehicles.associateBy { it.id } }
    val tyreById = remember(state.tyres) { state.tyres.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Pressure History", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Historical tyre readings from Supabase",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { vm.loadHistory() },
                    enabled = !state.isLoading
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh history")
                }
            }
        }

        if (state.isLoading && state.allLogs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            return@LazyColumn
        }

        state.error?.let { error ->
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedButton(onClick = { vm.loadHistory() }) {
                            Text("Retry")
                        }
                    }
                }
            }
        }

        item {
            Text("Date Range", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateRangeFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.dateFilter == filter,
                        onClick = { vm.selectDateFilter(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }
        }

        if (state.vehicles.isNotEmpty()) {
            item {
                Text("Vehicle", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedVehicleId == null,
                        onClick = { vm.selectVehicle(null) },
                        label = { Text("All Vehicles") }
                    )
                    state.vehicles.forEach { vehicle ->
                        FilterChip(
                            selected = state.selectedVehicleId == vehicle.id,
                            onClick = { vm.selectVehicle(vehicle.id) },
                            label = { Text(vehicle.name) }
                        )
                    }
                }
            }
        }

        item {
            Text("Tyre Position", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.selectedPosition == null,
                    onClick = { vm.selectPosition(null) },
                    label = { Text("All Positions") }
                )
                HISTORY_POSITIONS.forEach { pos ->
                    FilterChip(
                        selected = state.selectedPosition == pos,
                        onClick = { vm.selectPosition(pos) },
                        label = { Text(pos) }
                    )
                }
            }
        }

        if (filteredLogs.isNotEmpty()) {
            item {
                PressureHistoryChart(logs = filteredLogs.reversed())
            }
        }

        item {
            Text(
                "Records (${filteredLogs.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (filteredLogs.isEmpty()) {
            item { EmptyState("No pressure history records match the selected filters.") }
        } else {
            items(filteredLogs, key = { it.id }) { log ->
                val vehicle = vehicleById[log.vehicleId]
                val vehicleName = vehicle?.name ?: "Vehicle"
                val position = tyreById[log.tyreId]?.position ?: "Tyre"
                val status = PressureStatusHelper.evaluate(
                    recordedPressure = log.pressure,
                    recordedUnit = log.unit,
                    recommendedPressure = vehicle?.recommendedPressure,
                    recommendedUnit = vehicle?.recommendedPressureUnit
                )
                val noteSuffix = log.notes?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                ListRow(
                    title = "$vehicleName • $position (${status.label})",
                    subtitle = "${log.pressure} ${log.unit} • ${log.loggedAt.take(16).replace('T', ' ')}$noteSuffix"
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PressureHistoryChart(logs: List<SupabasePressureLog>) {
    // Normalize BAR to PSI for consistent trend plotting when units are mixed.
    val valuesPsi = remember(logs) {
        logs.map { log ->
            if (log.unit == "BAR") log.pressure * 14.5038 else log.pressure
        }
    }
    val minVal = valuesPsi.minOrNull() ?: 0.0
    val maxVal = valuesPsi.maxOrNull() ?: 0.0
    val avgVal = if (valuesPsi.isNotEmpty()) valuesPsi.average() else 0.0

    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Pressure Trend (PSI)", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Min: ${"%.1f".format(minVal)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Avg: ${"%.1f".format(avgVal)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Max: ${"%.1f".format(maxVal)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .padding(vertical = 8.dp)
            ) {
                val w = size.width
                val h = size.height
                val range = (maxVal - minVal).takeIf { it > 0.01 } ?: 1.0

                // Horizontal grid lines
                listOf(0f, 0.5f, 1f).forEach { fraction ->
                    val y = h * fraction
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (valuesPsi.size == 1) {
                    val center = Offset(w / 2f, h / 2f)
                    drawCircle(color = lineColor, radius = 5.dp.toPx(), center = center)
                    return@Canvas
                }

                val stepX = w / (valuesPsi.size - 1).coerceAtLeast(1)
                val path = Path()
                valuesPsi.forEachIndexed { index, value ->
                    val x = index * stepX
                    val normalizedY = ((value - minVal) / range).toFloat()
                    val y = h - (normalizedY * h)
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }

                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                valuesPsi.forEachIndexed { index, value ->
                    val x = index * stepX
                    val normalizedY = ((value - minVal) / range).toFloat()
                    val y = h - (normalizedY * h)
                    drawCircle(
                        color = lineColor,
                        radius = 4.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}

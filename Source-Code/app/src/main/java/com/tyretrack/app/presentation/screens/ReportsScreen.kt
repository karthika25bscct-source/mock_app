package com.tyretrack.app.presentation.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tyretrack.app.components.EmptyState
import com.tyretrack.app.components.ListRow
import com.tyretrack.app.presentation.ReportsViewModel
import com.tyretrack.app.presentation.ReportsViewModelFactory
import com.tyretrack.app.presentation.VehicleReportSummary
import com.tyretrack.app.services.MaintenanceReminderService
import com.tyretrack.app.services.PressureService
import com.tyretrack.app.services.RotationService
import com.tyretrack.app.services.TyreService
import com.tyretrack.app.services.VehicleService

@Composable
fun ReportsScreen(
    vehicleService: VehicleService,
    tyreService: TyreService,
    pressureService: PressureService,
    rotationService: RotationService,
    reminderService: MaintenanceReminderService
) {
    val vm: ReportsViewModel = viewModel(
        factory = ReportsViewModelFactory(
            vehicleService,
            tyreService,
            pressureService,
            rotationService,
            reminderService
        )
    )
    val state by vm.state.collectAsState()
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
                    Text("Maintenance Reports", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Vehicle-wise summaries, tyre age & history",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { vm.loadReport() },
                    enabled = !state.isLoading
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh reports")
                }
            }
        }

        if (state.isLoading && state.vehicleSummaries.isEmpty()) {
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
                        OutlinedButton(onClick = { vm.loadReport() }) {
                            Text("Retry")
                        }
                    }
                }
            }
        }

        if (state.vehicleSummaries.isNotEmpty()) {
            item {
                VehicleActivityBarChart(summaries = state.vehicleSummaries)
            }
        }

        item {
            Text("Vehicle-wise Summaries", style = MaterialTheme.typography.titleLarge)
        }
        if (state.vehicleSummaries.isEmpty()) {
            item { EmptyState("No vehicles found.") }
        } else {
            items(state.vehicleSummaries, key = { it.vehicle.id }) { summary ->
                VehicleSummaryCard(summary)
            }
        }

        item {
            Text("Upcoming Maintenance (${state.upcomingReminders.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (state.upcomingReminders.isEmpty()) {
            item { EmptyState("No upcoming maintenance reminders.") }
        } else {
            items(state.upcomingReminders.take(5), key = { it.id }) { reminder ->
                val vehicleName = vehicleById[reminder.vehicleId]?.name ?: "Vehicle"
                ListRow(
                    title = "$vehicleName • ${reminder.reminderType.replace('_', ' ').replaceFirstChar { it.uppercase() }}",
                    subtitle = "Due ${reminder.dueAt.take(10)} • Status: ${reminder.status}"
                )
            }
        }

        item {
            Text("Recent Pressure History (${state.pressureLogs.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (state.pressureLogs.isEmpty()) {
            item { EmptyState("No pressure logs recorded.") }
        } else {
            items(state.pressureLogs.take(5), key = { it.id }) { log ->
                val vehicleName = vehicleById[log.vehicleId]?.name ?: "Vehicle"
                val position = tyreById[log.tyreId]?.position ?: "Tyre"
                ListRow(
                    title = "$vehicleName • $position",
                    subtitle = "${log.pressure} ${log.unit} • ${log.loggedAt.take(10)}"
                )
            }
        }

        item {
            Text("Recent Rotation Records (${state.rotationRecords.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (state.rotationRecords.isEmpty()) {
            item { EmptyState("No rotation records logged.") }
        } else {
            items(state.rotationRecords.take(5), key = { it.id }) { record ->
                val vehicleName = vehicleById[record.vehicleId]?.name ?: "Vehicle"
                ListRow(
                    title = "$vehicleName • ${record.fromPosition} → ${record.toPosition}",
                    subtitle = "${record.performedAt.take(10)} • ${record.rotationPattern ?: "Standard"}"
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun VehicleActivityBarChart(summaries: List<VehicleReportSummary>) {
    val maxCount = summaries.maxOfOrNull { maxOf(it.pressureLogCount, it.rotationCount, 1) } ?: 1
    val pressureColor = MaterialTheme.colorScheme.primary
    val rotationColor = MaterialTheme.colorScheme.tertiary

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Vehicle Activity Chart", style = MaterialTheme.typography.titleMedium)
            Text(
                "Blue: Pressure Logs • Accent: Rotations",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .padding(top = 8.dp)
            ) {
                val groupWidth = size.width / summaries.size.coerceAtLeast(1)
                val barWidth = (groupWidth * 0.28f).coerceAtMost(36.dp.toPx())
                summaries.forEachIndexed { index, summary ->
                    val centerX = index * groupWidth + groupWidth / 2f
                    val pHeight = (summary.pressureLogCount.toFloat() / maxCount) * size.height
                    val rHeight = (summary.rotationCount.toFloat() / maxCount) * size.height

                    drawRect(
                        color = pressureColor,
                        topLeft = Offset(centerX - barWidth - 4.dp.toPx(), size.height - pHeight),
                        size = Size(barWidth, pHeight)
                    )
                    drawRect(
                        color = rotationColor,
                        topLeft = Offset(centerX + 4.dp.toPx(), size.height - rHeight),
                        size = Size(barWidth, rHeight)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                summaries.forEach { summary ->
                    Text(
                        text = summary.vehicle.name.take(10),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleSummaryCard(summary: VehicleReportSummary) {
    val avgText = summary.averagePressurePsi?.let { "${"%.1f".format(it)} PSI avg" } ?: "No pressure data"
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(summary.vehicle.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${summary.tyreCount} tyres • $avgText • ${summary.rotationCount} rotations • ${summary.upcomingMaintenanceCount} upcoming",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (summary.tyreAges.isNotEmpty()) {
                val agesText = summary.tyreAges.joinToString(" | ") { "${it.first}: ${it.second}" }
                Text(
                    "Tyre Ages: $agesText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

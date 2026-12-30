package com.tyretrack.app.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tyretrack.app.components.EmptyState
import com.tyretrack.app.components.ListRow
import com.tyretrack.app.components.StatCard
import com.tyretrack.app.presentation.DashboardViewModel
import com.tyretrack.app.presentation.DashboardViewModelFactory
import com.tyretrack.app.services.AlertSeverity
import com.tyretrack.app.services.DashboardAlert
import com.tyretrack.app.services.DashboardData
import com.tyretrack.app.services.DashboardService
import com.tyretrack.app.services.MaintenanceStatusSummary

@Composable
fun DashboardScreen(dashboardService: DashboardService) {
    val vm: DashboardViewModel = viewModel(
        factory = DashboardViewModelFactory(dashboardService)
    )
    val state by vm.state.collectAsState()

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
                    Text("TyreTrack", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Fleet & tyre health overview",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { vm.loadDashboard() },
                    enabled = !state.isLoading
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh dashboard")
                }
            }
        }

        if (state.isLoading && state.data == null) {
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

        state.error?.let { errorMessage ->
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
                            "Unable to load live data",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        OutlinedButton(onClick = { vm.loadDashboard() }) {
                            Text("Retry")
                        }
                    }
                }
            }
        }

        val data = state.data ?: return@LazyColumn

        item {
            SummaryKpiGrid(data)
        }

        item {
            SectionHeader("Tyre maintenance status", Icons.Default.TireRepair)
            Spacer(Modifier.height(8.dp))
            MaintenanceStatusCard(data.maintenanceStatus)
        }

        item {
            SectionHeader("Recent alerts", Icons.Default.Warning)
        }
        if (data.recentAlerts.isEmpty()) {
            item { EmptyState("No active alerts. All tyres and schedules look good.") }
        } else {
            items(data.recentAlerts, key = { it.id }) { alert ->
                AlertCard(alert)
            }
        }

        item {
            SectionHeader("Latest pressure readings", Icons.Default.Speed)
        }
        if (data.latestPressureReadings.isEmpty()) {
            item { EmptyState("No pressure readings logged yet.") }
        } else {
            items(data.latestPressureReadings, key = { it.id }) { reading ->
                ListRow(
                    title = "${reading.vehicleName} • ${reading.tyrePosition}",
                    subtitle = "${reading.pressure} ${reading.unit} • Logged ${reading.loggedAt}"
                )
            }
        }

        item {
            SectionHeader("Upcoming rotation dates", Icons.Default.Event)
        }
        if (data.upcomingRotations.isEmpty()) {
            item { EmptyState("No upcoming tyre rotations scheduled.") }
        } else {
            items(data.upcomingRotations, key = { it.id }) { rotation ->
                val noteSuffix = rotation.notes?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                ListRow(
                    title = "${rotation.vehicleName} • Due ${rotation.dueAt}",
                    subtitle = "Status: ${rotation.status.replaceFirstChar { it.uppercase() }}$noteSuffix"
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SummaryKpiGrid(data: DashboardData) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard("Total Vehicles", data.totalVehicles, Modifier.weight(1f))
            StatCard("Registered Tyres", data.registeredTyres, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard("Pending Tasks", data.maintenanceStatus.pendingCount, Modifier.weight(1f))
            StatCard("Recent Alerts", data.recentAlerts.size, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MaintenanceStatusCard(status: MaintenanceStatusSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StatusMetric("Pending", status.pendingCount)
            StatusMetric("Overdue", status.overdueCount, isWarning = status.overdueCount > 0)
            StatusMetric("Snoozed", status.snoozedCount)
            StatusMetric("Completed", status.completedCount)
        }
    }
}

@Composable
private fun StatusMetric(label: String, count: Int, isWarning: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AlertCard(alert: DashboardAlert) {
    val containerColor = when (alert.severity) {
        AlertSeverity.HIGH -> MaterialTheme.colorScheme.errorContainer
        AlertSeverity.MEDIUM -> MaterialTheme.colorScheme.secondaryContainer
        AlertSeverity.LOW -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when (alert.severity) {
        AlertSeverity.HIGH -> MaterialTheme.colorScheme.onErrorContainer
        AlertSeverity.MEDIUM -> MaterialTheme.colorScheme.onSecondaryContainer
        AlertSeverity.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    alert.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor
                )
                Text(
                    alert.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor
                )
                Text(
                    "Priority: ${alert.severity.label} • Status: ${alert.maintenanceStatus}",
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

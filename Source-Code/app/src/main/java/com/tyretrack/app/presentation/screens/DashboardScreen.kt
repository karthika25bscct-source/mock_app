package com.tyretrack.app.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tyretrack.app.components.EmptyState
import com.tyretrack.app.components.ListRow
import com.tyretrack.app.components.ScreenTitle
import com.tyretrack.app.models.Maintenance
import com.tyretrack.app.models.Tyre
import com.tyretrack.app.models.Vehicle

@Composable
fun DashboardScreen(vehicles: List<Vehicle>, tyres: List<Tyre>, maintenance: List<Maintenance>) {
    LazyColumn {
        item { ScreenTitle("TyreTrack") }
        item {
            BoxWithConstraints {
                val stats = @Composable {
                    Stat("Vehicles", vehicles.size)
                    Stat("Tyres", tyres.size)
                    Stat("Records", maintenance.size)
                }
                if (maxWidth < 360.dp) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { stats() }
                else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { stats() }
            }
        }
        item { Spacer(Modifier.height(24.dp)); Text("Maintenance overview", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.height(8.dp)) }
        if (maintenance.isEmpty()) item { EmptyState("Add a maintenance record to begin your service history.") }
        else items(maintenance.take(5)) { ListRow("${it.date} • ${it.type}", it.notes.ifBlank { "No notes" }) }
    }
}

@Composable private fun Stat(label: String, value: Int) {
    Column { Text(value.toString(), style = MaterialTheme.typography.headlineMedium); Text(label) }
}

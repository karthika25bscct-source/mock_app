package com.tyretrack.app.presentation.screens

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import com.tyretrack.app.components.EmptyState
import com.tyretrack.app.components.ListRow
import com.tyretrack.app.components.ScreenTitle
import com.tyretrack.app.models.Maintenance
import com.tyretrack.app.models.Vehicle

@Composable
fun MaintenanceScreen(items: List<Maintenance>, vehicles: List<Vehicle>) {
    ScreenTitle("Maintenance")
    if (items.isEmpty()) EmptyState("Add a maintenance record.")
    else LazyColumn {
        items(items) { item ->
            val vehicle = vehicles.firstOrNull { it.id == item.vehicleId }
            ListRow("${item.date} • ${item.type}", "${vehicle?.name ?: "Unknown vehicle"} • ${item.notes.ifBlank { "No notes" }}")
        }
    }
}

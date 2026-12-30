package com.tyretrack.app.presentation.screens

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import com.tyretrack.app.components.EmptyState
import com.tyretrack.app.components.ListRow
import com.tyretrack.app.components.ScreenTitle
import com.tyretrack.app.models.Vehicle

@Composable
fun VehiclesScreen(vehicles: List<Vehicle>) {
    ScreenTitle("Vehicles")
    if (vehicles.isEmpty()) EmptyState("Add your first vehicle.")
    else LazyColumn {
        items(vehicles) { ListRow(it.name, "${it.make} ${it.model} • ${it.registration}") }
    }
}

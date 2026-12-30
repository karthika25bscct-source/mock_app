package com.tyretrack.app.presentation.screens

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import com.tyretrack.app.components.EmptyState
import com.tyretrack.app.components.ListRow
import com.tyretrack.app.components.ScreenTitle
import com.tyretrack.app.models.Tyre
import com.tyretrack.app.models.Vehicle

@Composable
fun TyresScreen(tyres: List<Tyre>, vehicles: List<Vehicle>) {
    ScreenTitle("Tyres")
    if (tyres.isEmpty()) EmptyState("Add a vehicle to create four tyre positions.")
    else LazyColumn {
        items(tyres) { tyre ->
            val vehicle = vehicles.firstOrNull { it.id == tyre.vehicleId }
            ListRow("${tyre.position} • ${tyre.brand}", "${vehicle?.name ?: "Unknown vehicle"} • ${tyre.pressurePsi} PSI • installed ${tyre.installDate}")
        }
    }
}

package com.tyretrack.app.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tyretrack.app.components.AddMaintenanceDialog
import com.tyretrack.app.components.AddVehicleDialog
import com.tyretrack.app.presentation.MainViewModel
import com.tyretrack.app.presentation.MainViewModelFactory
import com.tyretrack.app.presentation.screens.DashboardScreen
import com.tyretrack.app.presentation.screens.MaintenanceScreen
import com.tyretrack.app.presentation.screens.SettingsScreen
import com.tyretrack.app.presentation.screens.TyresScreen
import com.tyretrack.app.presentation.screens.VehiclesScreen
import com.tyretrack.app.repositories.TyreTrackRepository

enum class AppDestination(val label: String, val icon: ImageVector) {
    Dashboard("Dashboard", Icons.Default.Home),
    Vehicles("Vehicles", Icons.Default.DirectionsCar),
    Tyres("Tyres", Icons.Default.TireRepair),
    Maintenance("Maintenance", Icons.Default.Build),
    Settings("Settings", Icons.Default.Settings)
}

@Composable
fun TyreTrackNavigation(repository: TyreTrackRepository) {
    val vm: MainViewModel = viewModel(factory = MainViewModelFactory(repository))
    val state by vm.state.collectAsState()
    var destination by rememberSaveable { mutableStateOf(AppDestination.Dashboard.name) }
    val selected = AppDestination.valueOf(destination)
    var showVehicleDialog by remember { mutableStateOf(false) }
    var showMaintenanceDialog by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.error) {
        state.error?.let { snackbar.showSnackbar(it); vm.clearError() }
    }

    BoxWithConstraints {
        val wide = maxWidth >= 600.dp
        Row(Modifier.fillMaxSize()) {
            if (wide) NavigationRail(selected) { destination = it.name }
            Scaffold(
                modifier = Modifier.weight(1f),
                bottomBar = { if (!wide) NavigationBar(selected) { destination = it.name } },
                floatingActionButton = {
                    if (selected == AppDestination.Vehicles || selected == AppDestination.Maintenance) {
                        FloatingActionButton(onClick = {
                            if (selected == AppDestination.Vehicles) showVehicleDialog = true else showMaintenanceDialog = true
                        }) { Icon(Icons.Default.Add, contentDescription = "Add") }
                    }
                },
                snackbarHost = { SnackbarHost(snackbar) }
            ) { padding ->
                androidx.compose.foundation.layout.Column(Modifier.padding(padding).padding(16.dp)) {
                    when (selected) {
                        AppDestination.Dashboard -> DashboardScreen(state.vehicles, state.tyres, state.maintenance)
                        AppDestination.Vehicles -> VehiclesScreen(state.vehicles)
                        AppDestination.Tyres -> TyresScreen(state.tyres, state.vehicles)
                        AppDestination.Maintenance -> MaintenanceScreen(state.maintenance, state.vehicles)
                        AppDestination.Settings -> SettingsScreen()
                    }
                }
            }
        }
    }

    if (showVehicleDialog) AddVehicleDialog({ showVehicleDialog = false }) { name, reg, make, model ->
        vm.addVehicle(name, reg, make, model); showVehicleDialog = false
    }
    if (showMaintenanceDialog) AddMaintenanceDialog(state.vehicles, { showMaintenanceDialog = false }) { id, type, date, notes ->
        vm.addMaintenance(id, type, date, notes); showMaintenanceDialog = false
    }
}

@Composable private fun NavigationBar(selected: AppDestination, onSelected: (AppDestination) -> Unit) {
    NavigationBar {
        AppDestination.entries.forEach {
            NavigationBarItem(selected == it, { onSelected(it) }, { Icon(it.icon, null) }, label = { Text(it.label) })
        }
    }
}

@Composable private fun NavigationRail(selected: AppDestination, onSelected: (AppDestination) -> Unit) {
    NavigationRail {
        AppDestination.entries.forEach {
            NavigationRailItem(selected == it, { onSelected(it) }, { Icon(it.icon, null) }, label = { Text(it.label) })
        }
    }
}

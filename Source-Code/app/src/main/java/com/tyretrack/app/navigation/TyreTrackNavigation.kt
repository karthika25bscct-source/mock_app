package com.tyretrack.app.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tyretrack.app.components.AddMaintenanceDialog
import com.tyretrack.app.components.AddVehicleDialog
import com.tyretrack.app.presentation.MainViewModel
import com.tyretrack.app.presentation.MainViewModelFactory
import com.tyretrack.app.presentation.screens.DashboardScreen
import com.tyretrack.app.presentation.screens.MaintenanceScreen
import com.tyretrack.app.presentation.screens.PressureHistoryScreen
import com.tyretrack.app.presentation.screens.PressureScreen
import com.tyretrack.app.presentation.screens.ReportsScreen
import com.tyretrack.app.presentation.screens.SettingsScreen
import com.tyretrack.app.presentation.screens.TyresScreen
import com.tyretrack.app.presentation.screens.VehiclesScreen
import com.tyretrack.app.repositories.TyreTrackRepository
import com.tyretrack.app.services.AuthService
import com.tyretrack.app.services.DashboardService
import com.tyretrack.app.services.MaintenanceReminderService
import com.tyretrack.app.services.PressureService
import com.tyretrack.app.services.ProfileStore
import com.tyretrack.app.services.RotationService
import com.tyretrack.app.services.TyreService
import com.tyretrack.app.services.VehicleService

enum class AppDestination(val route: String, val label: String, val icon: ImageVector) {
    Dashboard("dashboard", "Dashboard", Icons.Default.Home),
    Vehicles("vehicles", "Vehicles", Icons.Default.DirectionsCar),
    Tyres("tyres", "Tyres", Icons.Default.TireRepair),
    Pressure("pressure", "Pressure", Icons.Default.Speed),
    History("history", "History", Icons.Default.ShowChart),
    Maintenance("maintenance", "Maintenance", Icons.Default.Build),
    Reports("reports", "Reports", Icons.Default.Assessment),
    Settings("settings", "Settings", Icons.Default.Settings)
}

@Composable
fun TyreTrackNavigation(
    repository: TyreTrackRepository,
    supabaseConfigured: Boolean,
    dashboardService: DashboardService,
    vehicleService: VehicleService,
    tyreService: TyreService,
    pressureService: PressureService,
    rotationService: RotationService,
    reminderService: MaintenanceReminderService,
    authService: AuthService,
    profileStore: ProfileStore,
    onLoggedOut: () -> Unit
) {
    val vm: MainViewModel = viewModel(factory = MainViewModelFactory(repository))
    val state by vm.state.collectAsState()
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val selected = AppDestination.entries.firstOrNull { it.route == backStack?.destination?.route }
        ?: AppDestination.Dashboard
    var showVehicleDialog by remember { mutableStateOf(false) }
    var showMaintenanceDialog by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.error) {
        state.error?.let { snackbar.showSnackbar(it); vm.clearError() }
    }

    fun navigate(destination: AppDestination) {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints {
        val wide = maxWidth >= 600.dp
        Row(Modifier.fillMaxSize()) {
            if (wide) AppNavigationRail(selected, ::navigate)
            Scaffold(
                modifier = Modifier.weight(1f),
                bottomBar = { if (!wide) AppNavigationBar(selected, ::navigate) },
                floatingActionButton = {
                    if (selected == AppDestination.Vehicles || selected == AppDestination.Maintenance) {
                        FloatingActionButton(onClick = {
                            if (selected == AppDestination.Vehicles) showVehicleDialog = true
                            else showMaintenanceDialog = true
                        }) { Icon(Icons.Default.Add, contentDescription = "Add") }
                    }
                },
                snackbarHost = { SnackbarHost(snackbar) }
            ) { padding ->
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppDestination.Dashboard.route,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 1200.dp).padding(16.dp)
                    ) {
                        composable(AppDestination.Dashboard.route) {
                            DashboardScreen(dashboardService)
                        }
                        composable(AppDestination.Vehicles.route) { VehiclesScreen(vehicleService) }
                        composable(AppDestination.Tyres.route) { TyresScreen(tyreService, vehicleService) }
                        composable(AppDestination.Pressure.route) {
                            PressureScreen(pressureService, vehicleService, tyreService)
                        }
                        composable(AppDestination.History.route) {
                            PressureHistoryScreen(pressureService, vehicleService, tyreService)
                        }
                        composable(AppDestination.Maintenance.route) {
                            MaintenanceScreen(rotationService, vehicleService, tyreService)
                        }
                        composable(AppDestination.Reports.route) {
                            ReportsScreen(vehicleService, tyreService, pressureService, rotationService, reminderService)
                        }
                        composable(AppDestination.Settings.route) {
                            SettingsScreen(supabaseConfigured, authService, profileStore, onLoggedOut)
                        }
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

@Composable
private fun AppNavigationBar(selected: AppDestination, onSelected: (AppDestination) -> Unit) {
    NavigationBar {
        AppDestination.entries.forEach {
            NavigationBarItem(
                selected = selected == it,
                onClick = { onSelected(it) },
                icon = { Icon(it.icon, contentDescription = it.label) },
                label = { Text(it.label) }
            )
        }
    }
}

@Composable
private fun AppNavigationRail(selected: AppDestination, onSelected: (AppDestination) -> Unit) {
    NavigationRail {
        AppDestination.entries.forEach {
            NavigationRailItem(
                selected = selected == it,
                onClick = { onSelected(it) },
                icon = { Icon(it.icon, contentDescription = it.label) },
                label = { Text(it.label) }
            )
        }
    }
}

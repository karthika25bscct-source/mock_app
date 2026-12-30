package com.tyretrack.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.tyretrack.app.data.Maintenance
import com.tyretrack.app.data.Tyre
import com.tyretrack.app.data.TyreTrackRepository
import com.tyretrack.app.data.Vehicle
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class Tab(val label: String, val icon: ImageVector) {
    Dashboard("Dashboard", Icons.Default.Home),
    Vehicles("Vehicles", Icons.Default.DirectionsCar),
    Tyres("Tyres", Icons.Default.TireRepair),
    Maintenance("Maintenance", Icons.Default.Build),
    Settings("Settings", Icons.Default.Settings)
}

@Composable
fun TyreTrackApp(repository: TyreTrackRepository) {
    var tab by remember { mutableStateOf(Tab.Dashboard) }
    val vehicles by repository.vehicles().collectAsState(initial = emptyList())
    val tyres by repository.tyres().collectAsState(initial = emptyList())
    val maintenance by repository.maintenance().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showVehicleDialog by remember { mutableStateOf(false) }
    var showMaintenanceDialog by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach {
                    NavigationBarItem(
                        selected = tab == it,
                        onClick = { tab = it },
                        icon = { Icon(it.icon, contentDescription = it.label) },
                        label = { Text(it.label) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (tab == Tab.Vehicles || tab == Tab.Maintenance) {
                FloatingActionButton(onClick = {
                    if (tab == Tab.Vehicles) showVehicleDialog = true else showMaintenanceDialog = true
                }) { Icon(Icons.Default.Add, contentDescription = "Add") }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            when (tab) {
                Tab.Dashboard -> Dashboard(vehicles, tyres, maintenance)
                Tab.Vehicles -> VehicleList(vehicles)
                Tab.Tyres -> TyreList(tyres, vehicles)
                Tab.Maintenance -> MaintenanceList(maintenance, vehicles)
                Tab.Settings -> Settings()
            }
        }
    }

    if (showVehicleDialog) {
        AddVehicleDialog(onDismiss = { showVehicleDialog = false }, onSave = { name, reg, make, model ->
            scope.launch { repository.addVehicle(name, reg, make, model) }
            showVehicleDialog = false
        })
    }
    if (showMaintenanceDialog) {
        AddMaintenanceDialog(vehicles, onDismiss = { showMaintenanceDialog = false }, onSave = { vehicleId, type, date, notes ->
            scope.launch { repository.addMaintenance(vehicleId, type, date, notes) }
            showMaintenanceDialog = false
        })
    }
}

@Composable private fun Dashboard(vehicles: List<Vehicle>, tyres: List<Tyre>, maintenance: List<Maintenance>) {
    Text("TyreTrack", style = androidx.compose.material3.MaterialTheme.typography.headlineLarge)
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard("Vehicles", vehicles.size.toString(), Modifier.weight(1f))
        StatCard("Tyres", tyres.size.toString(), Modifier.weight(1f))
        StatCard("Records", maintenance.size.toString(), Modifier.weight(1f))
    }
    Spacer(Modifier.height(24.dp))
    Text("Maintenance overview", style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(8.dp))
    if (maintenance.isEmpty()) Text("Add a maintenance record to begin your service history.")
    else maintenance.take(5).forEach { Text("${it.date} • ${it.type}: ${it.notes}") }
}

@Composable private fun StatCard(label: String, value: String, modifier: Modifier) {
    Card(modifier) { Column(Modifier.padding(16.dp)) { Text(value, style = androidx.compose.material3.MaterialTheme.typography.headlineMedium); Text(label) } }
}

@Composable private fun VehicleList(vehicles: List<Vehicle>) {
    Text("Vehicles", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium)
    LazyColumn {
        items(vehicles) { vehicle ->
            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(vehicle.name, style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
                    Text("${vehicle.make} ${vehicle.model} • ${vehicle.registration}")
                }
            }
        }
    }
}

@Composable private fun TyreList(tyres: List<Tyre>, vehicles: List<Vehicle>) {
    Text("Tyres", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium)
    LazyColumn {
        items(tyres) { tyre ->
            val vehicle = vehicles.firstOrNull { it.id == tyre.vehicleId }
            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("${tyre.position} • ${tyre.brand}", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                    Text("${vehicle?.name ?: "Unknown vehicle"} • ${tyre.pressurePsi} PSI • installed ${tyre.installDate}")
                }
            }
        }
    }
}

@Composable private fun MaintenanceList(items: List<Maintenance>, vehicles: List<Vehicle>) {
    Text("Maintenance", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium)
    LazyColumn {
        items(items) { item ->
            val vehicle = vehicles.firstOrNull { it.id == item.vehicleId }
            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("${item.date} • ${item.type}", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                    Text("${vehicle?.name ?: "Unknown vehicle"} • ${item.notes}")
                }
            }
        }
    }
}

@Composable private fun Settings() {
    Text("Settings", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(12.dp))
    Text("TyreTrack stores vehicles, tyres and maintenance records locally on this device.")
    Text("Pressure values are entered by the user. TyreTrack does not invent recommended PSI values.")
}

@Composable private fun AddVehicleDialog(onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }; var reg by remember { mutableStateOf("") }
    var make by remember { mutableStateOf("") }; var model by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add vehicle") }, text = {
        Column {
            OutlinedTextField(name, { name = it }, label = { Text("Vehicle name") })
            OutlinedTextField(reg, { reg = it }, label = { Text("Registration") })
            OutlinedTextField(make, { make = it }, label = { Text("Make") })
            OutlinedTextField(model, { model = it }, label = { Text("Model") })
        }
    }, confirmButton = {
        TextButton(onClick = { onSave(name, reg, make, model) }, enabled = name.isNotBlank()) { Text("Save") }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable private fun AddMaintenanceDialog(vehicles: List<Vehicle>, onDismiss: () -> Unit, onSave: (Long, String, String, String) -> Unit) {
    var selected by remember { mutableStateOf(vehicles.firstOrNull()?.id ?: 0L) }
    var type by remember { mutableStateOf("Pressure check") }; var date by remember { mutableStateOf(LocalDate.now().toString()) }; var notes by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add maintenance") }, text = {
        Column {
            Text("Vehicle ID: $selected")
            OutlinedTextField(type, { type = it }, label = { Text("Type") })
            OutlinedTextField(date, { date = it }, label = { Text("Date YYYY-MM-DD") })
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") })
        }
    }, confirmButton = {
        TextButton(onClick = { onSave(selected, type, date, notes) }, enabled = selected > 0 && type.isNotBlank()) { Text("Save") }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

package com.tyretrack.app.presentation.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tyretrack.app.components.EmptyState
import com.tyretrack.app.presentation.VehiclesViewModel
import com.tyretrack.app.presentation.VehiclesViewModelFactory
import com.tyretrack.app.services.SupabaseVehicle
import com.tyretrack.app.services.VehicleInput
import com.tyretrack.app.services.VehicleService

@Composable
fun VehiclesScreen(vehicleService: VehicleService) {
    val vm: VehiclesViewModel = viewModel(
        factory = VehiclesViewModelFactory(vehicleService)
    )
    val state by vm.state.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var viewingVehicle by remember { mutableStateOf<SupabaseVehicle?>(null) }
    var editingVehicle by remember { mutableStateOf<SupabaseVehicle?>(null) }
    var deletingVehicle by remember { mutableStateOf<SupabaseVehicle?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Vehicles", style = MaterialTheme.typography.headlineMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { vm.loadVehicles() },
                    enabled = !state.isLoading
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh vehicles")
                }
                Button(
                    onClick = { showAddDialog = true },
                    enabled = !state.isSaving
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Add", modifier = Modifier.padding(start = 4.dp))
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        state.error?.let { error ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        error,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { vm.clearError() }) {
                        Text("Dismiss")
                    }
                }
            }
        }

        when {
            state.isLoading && state.vehicles.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.vehicles.isEmpty() -> {
                EmptyState("Add your first vehicle to get started.")
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.vehicles, key = { it.id }) { vehicle ->
                        VehicleCard(
                            vehicle = vehicle,
                            onView = { viewingVehicle = vehicle },
                            onEdit = { editingVehicle = vehicle },
                            onDelete = { deletingVehicle = vehicle }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        VehicleFormDialog(
            title = "Add Vehicle",
            confirmLabel = if (state.isSaving) "Saving…" else "Add Vehicle",
            isSaving = state.isSaving,
            initialVehicle = null,
            onDismiss = { showAddDialog = false },
            onSave = { input ->
                vm.addVehicle(input) { showAddDialog = false }
            }
        )
    }

    viewingVehicle?.let { vehicle ->
        VehicleDetailDialog(
            vehicle = vehicle,
            onDismiss = { viewingVehicle = null },
            onEdit = {
                viewingVehicle = null
                editingVehicle = vehicle
            },
            onDelete = {
                viewingVehicle = null
                deletingVehicle = vehicle
            }
        )
    }

    editingVehicle?.let { vehicle ->
        VehicleFormDialog(
            title = "Edit Vehicle",
            confirmLabel = if (state.isSaving) "Saving…" else "Save Changes",
            isSaving = state.isSaving,
            initialVehicle = vehicle,
            onDismiss = { editingVehicle = null },
            onSave = { input ->
                vm.updateVehicle(vehicle.id, input) { editingVehicle = null }
            }
        )
    }

    deletingVehicle?.let { vehicle ->
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) deletingVehicle = null },
            title = { Text("Delete Vehicle") },
            text = {
                Text("Are you sure you want to delete \"${vehicle.name}\"? This will also remove its associated tyres and records.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteVehicle(vehicle.id) { deletingVehicle = null }
                    },
                    enabled = !state.isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(if (state.isSaving) "Deleting…" else "Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingVehicle = null },
                    enabled = !state.isSaving
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VehicleCard(
    vehicle: SupabaseVehicle,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val details = listOfNotNull(
        vehicle.registration?.takeIf { it.isNotBlank() },
        vehicle.model?.takeIf { it.isNotBlank() },
        vehicle.vehicleType?.takeIf { it.isNotBlank() },
        vehicle.manufacturingYear?.toString()
    ).joinToString(" • ").ifBlank { "No additional details" }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onView)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(vehicle.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit ${vehicle.name}")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete ${vehicle.name}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleDetailDialog(
    vehicle: SupabaseVehicle,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(vehicle.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow("Registration Number", vehicle.registration)
                DetailRow("Model", vehicle.model)
                DetailRow("Vehicle Type", vehicle.vehicleType)
                DetailRow("Manufacturing Year", vehicle.manufacturingYear?.toString())
                DetailRow(
                    "Recommended Pressure",
                    vehicle.recommendedPressure?.let { "$it ${vehicle.recommendedPressureUnit}" }
                )
            }
        },
        confirmButton = {
            Button(onClick = onEdit) {
                Text("Edit")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete")
                }
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String?) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value?.takeIf { it.isNotBlank() } ?: "Not specified",
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun VehicleFormDialog(
    title: String,
    confirmLabel: String,
    isSaving: Boolean,
    initialVehicle: SupabaseVehicle?,
    onDismiss: () -> Unit,
    onSave: (VehicleInput) -> Unit
) {
    var name by remember(initialVehicle) { mutableStateOf(initialVehicle?.name.orEmpty()) }
    var registration by remember(initialVehicle) { mutableStateOf(initialVehicle?.registration.orEmpty()) }
    var model by remember(initialVehicle) { mutableStateOf(initialVehicle?.model.orEmpty()) }
    var vehicleType by remember(initialVehicle) { mutableStateOf(initialVehicle?.vehicleType.orEmpty()) }
    var yearText by remember(initialVehicle) {
        mutableStateOf(initialVehicle?.manufacturingYear?.toString().orEmpty())
    }
    var recommendedPressureText by remember(initialVehicle) {
        mutableStateOf(initialVehicle?.recommendedPressure?.toString().orEmpty())
    }
    var recommendedUnit by remember(initialVehicle) {
        mutableStateOf(initialVehicle?.recommendedPressureUnit ?: "PSI")
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text("Vehicle Name *") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = registration,
                    onValueChange = { registration = it },
                    label = { Text("Registration Number") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = vehicleType,
                    onValueChange = { vehicleType = it },
                    label = { Text("Vehicle Type (e.g. SUV, Sedan, Truck)") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = yearText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 4) {
                            yearText = input
                            validationError = null
                        }
                    },
                    label = { Text("Manufacturing Year") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = recommendedPressureText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                recommendedPressureText = input
                                validationError = null
                            }
                        },
                        label = { Text("Recommended ($recommendedUnit)") },
                        singleLine = true,
                        enabled = !isSaving,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            recommendedUnit = if (recommendedUnit == "PSI") "BAR" else "PSI"
                            validationError = null
                        },
                        enabled = !isSaving
                    ) {
                        Text(recommendedUnit)
                    }
                }
                validationError?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        validationError = "Vehicle name is required."
                        return@Button
                    }
                    val parsedYear = if (yearText.isBlank()) {
                        null
                    } else {
                        val y = yearText.toIntOrNull()
                        if (y == null || y !in 1900..2100) {
                            validationError = "Enter a valid year between 1900 and 2100."
                            return@Button
                        }
                        y
                    }
                    val parsedRecommended = if (recommendedPressureText.isBlank()) {
                        null
                    } else {
                        val p = recommendedPressureText.toDoubleOrNull()
                        val validRange = if (recommendedUnit == "PSI") 1.0..150.0 else 0.1..10.3
                        if (p == null || p !in validRange) {
                            val rangeMsg = if (recommendedUnit == "PSI") "1 to 150 PSI" else "0.1 to 10.3 BAR"
                            validationError = "Recommended pressure must be between $rangeMsg."
                            return@Button
                        }
                        p
                    }
                    onSave(
                        VehicleInput(
                            name = name,
                            registration = registration,
                            model = model,
                            vehicleType = vehicleType,
                            manufacturingYear = parsedYear,
                            recommendedPressure = parsedRecommended,
                            recommendedPressureUnit = recommendedUnit
                        )
                    )
                },
                enabled = !isSaving
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}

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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import com.tyretrack.app.presentation.RotationViewModel
import com.tyretrack.app.presentation.RotationViewModelFactory
import com.tyretrack.app.services.RotationService
import com.tyretrack.app.services.SupabaseRotationRecord
import com.tyretrack.app.services.SupabaseVehicle
import com.tyretrack.app.services.TyreService
import com.tyretrack.app.services.VehicleService
import com.tyretrack.app.utils.CalculatedRotationReminder
import java.time.LocalDate

private val ROTATION_POSITIONS = listOf("Front Left", "Front Right", "Rear Left", "Rear Right", "Spare")
private val ROTATION_PATTERNS = listOf(
    "Front-to-Rear",
    "Cross-Rotation",
    "Side-to-Side",
    "5-Tyre Rotation",
    "Custom"
)

@Composable
fun MaintenanceScreen(
    rotationService: RotationService,
    vehicleService: VehicleService,
    tyreService: TyreService
) {
    val vm: RotationViewModel = viewModel(
        factory = RotationViewModelFactory(rotationService, vehicleService, tyreService)
    )
    val state by vm.state.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var deletingRecord by remember { mutableStateOf<SupabaseRotationRecord?>(null) }
    var editingScheduleVehicle by remember { mutableStateOf<SupabaseVehicle?>(null) }

    val vehicleById = remember(state.vehicles) { state.vehicles.associateBy { it.id } }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Tyre Rotations", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Rotation history & maintenance notes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { vm.loadData() },
                    enabled = !state.isLoading
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh rotation records")
                }
                Button(
                    onClick = { showAddDialog = true },
                    enabled = !state.isSaving && state.vehicles.isNotEmpty()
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
            state.isLoading && state.records.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.vehicles.isEmpty() -> {
                EmptyState("Register a vehicle and tyres first to log rotation records.")
            }

            state.records.isEmpty() -> {
                EmptyState("No tyre rotation records yet. Tap Add to log a rotation.")
            }

            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Rotation Reminders", style = MaterialTheme.typography.titleLarge)
                            TextButton(
                                onClick = { editingScheduleVehicle = state.vehicles.firstOrNull() }
                            ) {
                                Text("Edit Schedule")
                            }
                        }
                    }
                    if (state.reminders.isEmpty()) {
                        item {
                            EmptyState("No rotation intervals configured. Tap Edit Schedule to set mileage or time intervals.")
                        }
                    } else {
                        items(state.reminders, key = { "rem-${it.vehicleId}" }) { reminder ->
                            RotationReminderCard(
                                reminder = reminder,
                                onEditSchedule = {
                                    editingScheduleVehicle = state.vehicles.firstOrNull { it.id == reminder.vehicleId }
                                }
                            )
                        }
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        Text("Rotation History", style = MaterialTheme.typography.titleLarge)
                    }
                    items(state.records, key = { it.id }) { record ->
                        RotationRecordCard(
                            record = record,
                            vehicleName = vehicleById[record.vehicleId]?.name ?: "Vehicle",
                            onDelete = { deletingRecord = record }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddRotationDialog(
            vehicles = state.vehicles,
            isSaving = state.isSaving,
            onDismiss = { showAddDialog = false },
            onSave = { vehicleId, fromPos, toPos, date, mileage, pattern, notes ->
                vm.addRotationRecord(
                    vehicleId = vehicleId,
                    fromPosition = fromPos,
                    toPosition = toPos,
                    date = date,
                    mileageText = mileage,
                    rotationPattern = pattern,
                    notes = notes
                ) {
                    showAddDialog = false
                }
            }
        )
    }

    deletingRecord?.let { record ->
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) deletingRecord = null },
            title = { Text("Delete Rotation Record") },
            text = {
                Text("Delete the ${record.fromPosition} → ${record.toPosition} rotation record?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteRotationRecord(record.id) { deletingRecord = null }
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
                    onClick = { deletingRecord = null },
                    enabled = !state.isSaving
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    editingScheduleVehicle?.let { initialVehicle ->
        EditReminderScheduleDialog(
            vehicles = state.vehicles,
            initialVehicle = initialVehicle,
            isSaving = state.isSaving,
            onDismiss = { editingScheduleVehicle = null },
            onSave = { vehicleId, daysText, mileageText ->
                vm.updateReminderSchedule(vehicleId, daysText, mileageText) {
                    editingScheduleVehicle = null
                }
            }
        )
    }
}

@Composable
private fun RotationReminderCard(
    reminder: CalculatedRotationReminder,
    onEditSchedule: () -> Unit
) {
    val containerColor = if (reminder.isOverdue) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (reminder.isOverdue) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val statusLabel = if (reminder.isOverdue) "OVERDUE" else "UPCOMING"
    val details = buildList {
        reminder.nextDueDate?.let { add("Due $it") }
        reminder.nextDueMileage?.let { add("Due at $it km/mi") }
    }.joinToString(" • ")

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${reminder.vehicleName} • $statusLabel",
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor
                )
                if (details.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        details,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor
                    )
                }
            }
            IconButton(onClick = onEditSchedule) {
                Icon(Icons.Default.Edit, contentDescription = "Edit schedule", tint = contentColor)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditReminderScheduleDialog(
    vehicles: List<SupabaseVehicle>,
    initialVehicle: SupabaseVehicle,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var selectedVehicle by remember(initialVehicle) { mutableStateOf(initialVehicle) }
    var daysText by remember(selectedVehicle) {
        mutableStateOf(selectedVehicle.rotationIntervalDays?.toString().orEmpty())
    }
    var mileageText by remember(selectedVehicle) {
        mutableStateOf(selectedVehicle.rotationIntervalMileage?.toString().orEmpty())
    }
    var vehicleMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Edit Reminder Schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(
                    expanded = vehicleMenuExpanded,
                    onExpandedChange = { if (!isSaving) vehicleMenuExpanded = !vehicleMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedVehicle.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Vehicle") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = vehicleMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = vehicleMenuExpanded,
                        onDismissRequest = { vehicleMenuExpanded = false }
                    ) {
                        vehicles.forEach { vehicle ->
                            DropdownMenuItem(
                                text = { Text(vehicle.name) },
                                onClick = {
                                    selectedVehicle = vehicle
                                    vehicleMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { input -> if (input.all { it.isDigit() }) daysText = input },
                    label = { Text("Time Interval (days, e.g. 180)") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mileageText,
                    onValueChange = { input -> if (input.all { it.isDigit() }) mileageText = input },
                    label = { Text("Mileage Interval (e.g. 10000)") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedVehicle.id, daysText, mileageText) },
                enabled = !isSaving
            ) {
                Text(if (isSaving) "Saving…" else "Save Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun RotationRecordCard(
    record: SupabaseRotationRecord,
    vehicleName: String,
    onDelete: () -> Unit
) {
    val dateText = record.performedAt.take(10)
    val patternText = record.rotationPattern?.takeIf { it.isNotBlank() }
    val mileageText = record.mileage?.let { "$it km/mi" }
    val metaLine = listOfNotNull(dateText, patternText, mileageText).joinToString(" • ")

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "$vehicleName • ${record.fromPosition} → ${record.toPosition}",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    metaLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                record.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete rotation record",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddRotationDialog(
    vehicles: List<SupabaseVehicle>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit
) {
    var selectedVehicleId by remember { mutableStateOf(vehicles.firstOrNull()?.id.orEmpty()) }
    var fromPosition by remember { mutableStateOf("Front Left") }
    var toPosition by remember { mutableStateOf("Rear Left") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var mileage by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf(ROTATION_PATTERNS.first()) }
    var notes by remember { mutableStateOf("") }

    var vehicleMenuExpanded by remember { mutableStateOf(false) }
    var fromMenuExpanded by remember { mutableStateOf(false) }
    var toMenuExpanded by remember { mutableStateOf(false) }
    var patternMenuExpanded by remember { mutableStateOf(false) }

    val selectedVehicleName = vehicles.firstOrNull { it.id == selectedVehicleId }?.name ?: "Select vehicle"

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Log Tyre Rotation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(
                    expanded = vehicleMenuExpanded,
                    onExpandedChange = { if (!isSaving) vehicleMenuExpanded = !vehicleMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedVehicleName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Vehicle") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = vehicleMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = vehicleMenuExpanded,
                        onDismissRequest = { vehicleMenuExpanded = false }
                    ) {
                        vehicles.forEach { vehicle ->
                            DropdownMenuItem(
                                text = { Text(vehicle.name) },
                                onClick = {
                                    selectedVehicleId = vehicle.id
                                    vehicleMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = fromMenuExpanded,
                    onExpandedChange = { if (!isSaving) fromMenuExpanded = !fromMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = fromPosition,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("From Position") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = fromMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = fromMenuExpanded,
                        onDismissRequest = { fromMenuExpanded = false }
                    ) {
                        ROTATION_POSITIONS.forEach { pos ->
                            DropdownMenuItem(
                                text = { Text(pos) },
                                onClick = {
                                    fromPosition = pos
                                    fromMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = toMenuExpanded,
                    onExpandedChange = { if (!isSaving) toMenuExpanded = !toMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = toPosition,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("To Position") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = toMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = toMenuExpanded,
                        onDismissRequest = { toMenuExpanded = false }
                    ) {
                        ROTATION_POSITIONS.forEach { pos ->
                            DropdownMenuItem(
                                text = { Text(pos) },
                                onClick = {
                                    toPosition = pos
                                    toMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = patternMenuExpanded,
                    onExpandedChange = { if (!isSaving) patternMenuExpanded = !patternMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Rotation Pattern") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = patternMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = patternMenuExpanded,
                        onDismissRequest = { patternMenuExpanded = false }
                    ) {
                        ROTATION_PATTERNS.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item) },
                                onClick = {
                                    pattern = item
                                    patternMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Rotation Date (YYYY-MM-DD)") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mileage,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() }) mileage = input
                    },
                    label = { Text("Mileage (optional)") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Maintenance Notes (optional)") },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        selectedVehicleId,
                        fromPosition,
                        toPosition,
                        date,
                        mileage,
                        pattern,
                        notes
                    )
                },
                enabled = !isSaving
            ) {
                Text(if (isSaving) "Saving…" else "Save Rotation")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}

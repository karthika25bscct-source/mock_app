package com.tyretrack.app.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tyretrack.app.components.EmptyState
import com.tyretrack.app.presentation.TyresViewModel
import com.tyretrack.app.presentation.TyresViewModelFactory
import com.tyretrack.app.services.SupabaseTyre
import com.tyretrack.app.services.SupabaseVehicle
import com.tyretrack.app.services.TyreInput
import com.tyretrack.app.services.TyreService
import com.tyretrack.app.services.VehicleService
import com.tyretrack.app.utils.TyreAgeHelper

private val TYRE_POSITIONS = listOf("Front Left", "Front Right", "Rear Left", "Rear Right", "Spare")
private val TYRE_STATUSES = listOf("active", "spare", "removed")

@Composable
fun TyresScreen(tyreService: TyreService, vehicleService: VehicleService) {
    val vm: TyresViewModel = viewModel(
        factory = TyresViewModelFactory(tyreService, vehicleService)
    )
    val state by vm.state.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingTyre by remember { mutableStateOf<SupabaseTyre?>(null) }
    var deletingTyre by remember { mutableStateOf<SupabaseTyre?>(null) }

    val vehicleById = remember(state.vehicles) { state.vehicles.associateBy { it.id } }
    val filteredTyres = remember(state.tyres, state.selectedVehicleId) {
        if (state.selectedVehicleId == null) state.tyres
        else state.tyres.filter { it.vehicleId == state.selectedVehicleId }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tyres", style = MaterialTheme.typography.headlineMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { vm.loadData() },
                    enabled = !state.isLoading
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh tyres")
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

        if (state.vehicles.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.selectedVehicleId == null,
                    onClick = { vm.selectVehicle(null) },
                    label = { Text("All Vehicles") }
                )
                state.vehicles.forEach { vehicle ->
                    FilterChip(
                        selected = state.selectedVehicleId == vehicle.id,
                        onClick = { vm.selectVehicle(vehicle.id) },
                        label = { Text(vehicle.name) }
                    )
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
            state.isLoading && state.tyres.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.vehicles.isEmpty() -> {
                EmptyState("Register a vehicle first to manage its tyres.")
            }

            filteredTyres.isEmpty() -> {
                EmptyState("No tyre records found. Tap Add to register a tyre.")
            }

            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filteredTyres, key = { it.id }) { tyre ->
                        TyreRecordCard(
                            tyre = tyre,
                            vehicleName = vehicleById[tyre.vehicleId]?.name ?: "Unknown vehicle",
                            onEdit = { editingTyre = tyre },
                            onDelete = { deletingTyre = tyre }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        TyreFormDialog(
            title = "Add Tyre Record",
            confirmLabel = if (state.isSaving) "Saving…" else "Add Tyre",
            isSaving = state.isSaving,
            vehicles = state.vehicles,
            initialVehicleId = state.selectedVehicleId ?: state.vehicles.firstOrNull()?.id.orEmpty(),
            initialTyre = null,
            onDismiss = { showAddDialog = false },
            onSave = { input ->
                vm.addTyre(input) { showAddDialog = false }
            }
        )
    }

    editingTyre?.let { tyre ->
        TyreFormDialog(
            title = "Edit Tyre Record",
            confirmLabel = if (state.isSaving) "Saving…" else "Save Changes",
            isSaving = state.isSaving,
            vehicles = state.vehicles,
            initialVehicleId = tyre.vehicleId,
            initialTyre = tyre,
            onDismiss = { editingTyre = null },
            onSave = { input ->
                vm.updateTyre(tyre.id, input) { editingTyre = null }
            }
        )
    }

    deletingTyre?.let { tyre ->
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) deletingTyre = null },
            title = { Text("Delete Tyre Record") },
            text = {
                Text("Remove the ${tyre.position} tyre record?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteTyre(tyre.id) { deletingTyre = null }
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
                    onClick = { deletingTyre = null },
                    enabled = !state.isSaving
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun TyreRecordCard(
    tyre: SupabaseTyre,
    vehicleName: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val brandModel = listOfNotNull(
        tyre.brand?.takeIf { it.isNotBlank() },
        tyre.model?.takeIf { it.isNotBlank() }
    ).joinToString(" ").ifBlank { "Brand/model not set" }

    val ageText = TyreAgeHelper.formatAge(tyre.installDate)
    val installText = tyre.installDate?.takeIf { it.isNotBlank() }?.let { date ->
        if (ageText != null) "Installed $date ($ageText)" else "Installed $date"
    }
    val replaceDateText = tyre.replacementDate?.takeIf { it.isNotBlank() }?.let { "Replace by $it" }
    val replacementText = tyre.replacementInfo?.takeIf { it.isNotBlank() }?.let { "Notes: $it" }
    val metaLine = listOfNotNull(installText, replaceDateText, replacementText).joinToString(" • ")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${tyre.position} • ${tyre.status.replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "$vehicleName • $brandModel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (metaLine.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit ${tyre.position}")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete ${tyre.position}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TyreFormDialog(
    title: String,
    confirmLabel: String,
    isSaving: Boolean,
    vehicles: List<SupabaseVehicle>,
    initialVehicleId: String,
    initialTyre: SupabaseTyre?,
    onDismiss: () -> Unit,
    onSave: (TyreInput) -> Unit
) {
    var selectedVehicleId by remember(initialVehicleId) { mutableStateOf(initialVehicleId) }
    var position by remember(initialTyre) {
        mutableStateOf(initialTyre?.position ?: TYRE_POSITIONS.first())
    }
    var brand by remember(initialTyre) { mutableStateOf(initialTyre?.brand.orEmpty()) }
    var model by remember(initialTyre) { mutableStateOf(initialTyre?.model.orEmpty()) }
    var installDate by remember(initialTyre) { mutableStateOf(initialTyre?.installDate.orEmpty()) }
    var replacementDate by remember(initialTyre) { mutableStateOf(initialTyre?.replacementDate.orEmpty()) }
    var replacementInfo by remember(initialTyre) {
        mutableStateOf(initialTyre?.replacementInfo.orEmpty())
    }
    var status by remember(initialTyre) { mutableStateOf(initialTyre?.status ?: "active") }

    var vehicleMenuExpanded by remember { mutableStateOf(false) }
    var positionMenuExpanded by remember { mutableStateOf(false) }
    var statusMenuExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val selectedVehicleName = vehicles.firstOrNull { it.id == selectedVehicleId }?.name ?: "Select vehicle"

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (initialTyre == null) {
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
                }

                ExposedDropdownMenuBox(
                    expanded = positionMenuExpanded,
                    onExpandedChange = { if (!isSaving) positionMenuExpanded = !positionMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = position,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tyre Position") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = positionMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = positionMenuExpanded,
                        onDismissRequest = { positionMenuExpanded = false }
                    ) {
                        TYRE_POSITIONS.forEach { pos ->
                            DropdownMenuItem(
                                text = { Text(pos) },
                                onClick = {
                                    position = pos
                                    positionMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand") },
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
                    value = installDate,
                    onValueChange = { installDate = it; validationError = null },
                    label = { Text("Installation Date (YYYY-MM-DD)") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = replacementDate,
                    onValueChange = { replacementDate = it; validationError = null },
                    label = { Text("Replacement Date (YYYY-MM-DD)") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = replacementInfo,
                    onValueChange = { replacementInfo = it },
                    label = { Text("Replacement Info") },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = statusMenuExpanded,
                    onExpandedChange = { if (!isSaving) statusMenuExpanded = !statusMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = status.replaceFirstChar { it.uppercase() },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Status") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = statusMenuExpanded,
                        onDismissRequest = { statusMenuExpanded = false }
                    ) {
                        TYRE_STATUSES.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.replaceFirstChar { it.uppercase() }) },
                                onClick = {
                                    status = item
                                    statusMenuExpanded = false
                                }
                            )
                        }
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
                    val trimmedDate = installDate.trim()
                    if (trimmedDate.isNotEmpty() && !DATE_REGEX.matches(trimmedDate)) {
                        validationError = "Use YYYY-MM-DD format for installation date."
                        return@Button
                    }
                    val trimmedReplaceDate = replacementDate.trim()
                    if (trimmedReplaceDate.isNotEmpty() && !DATE_REGEX.matches(trimmedReplaceDate)) {
                        validationError = "Use YYYY-MM-DD format for replacement date."
                        return@Button
                    }
                    onSave(
                        TyreInput(
                            vehicleId = selectedVehicleId,
                            position = position,
                            brand = brand,
                            model = model,
                            installDate = trimmedDate,
                            replacementDate = trimmedReplaceDate,
                            replacementInfo = replacementInfo,
                            status = status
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

private val DATE_REGEX = Regex("\\d{4}-\\d{2}-\\d{2}")

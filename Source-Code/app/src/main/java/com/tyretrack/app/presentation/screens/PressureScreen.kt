package com.tyretrack.app.presentation.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.tyretrack.app.components.ListRow
import com.tyretrack.app.presentation.PressureViewModel
import com.tyretrack.app.presentation.PressureViewModelFactory
import com.tyretrack.app.services.PressureService
import com.tyretrack.app.services.TyreService
import com.tyretrack.app.services.VehicleService
import com.tyretrack.app.utils.PressureStatusHelper
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun PressureScreen(
    pressureService: PressureService,
    vehicleService: VehicleService,
    tyreService: TyreService
) {
    val vm: PressureViewModel = viewModel(
        factory = PressureViewModelFactory(pressureService, vehicleService, tyreService)
    )
    val state by vm.state.collectAsState()

    var unit by remember { mutableStateOf("PSI") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var time by remember {
        mutableStateOf(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")))
    }
    var frontLeft by remember { mutableStateOf("") }
    var frontRight by remember { mutableStateOf("") }
    var rearLeft by remember { mutableStateOf("") }
    var rearRight by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val vehicleById = remember(state.vehicles) { state.vehicles.associateBy { it.id } }
    val tyreById = remember(state.tyres) { state.tyres.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Pressure", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Record PSI or BAR readings for all four tyres",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { vm.loadData() },
                    enabled = !state.isLoading
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh pressure logs")
                }
            }
        }

        if (state.isLoading && state.vehicles.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            return@LazyColumn
        }

        if (state.vehicles.isEmpty()) {
            item {
                EmptyState("Register a vehicle and its tyres first to record pressure readings.")
            }
            return@LazyColumn
        }

        item {
            Text("Vehicle", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.vehicles.forEach { vehicle ->
                    FilterChip(
                        selected = state.selectedVehicleId == vehicle.id,
                        onClick = { vm.selectVehicle(vehicle.id) },
                        label = { Text(vehicle.name) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Unit:", style = MaterialTheme.typography.labelLarge)
                listOf("PSI", "BAR").forEach { option ->
                    FilterChip(
                        selected = unit == option,
                        onClick = { unit = option; vm.clearMessages() },
                        label = { Text(option) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it; vm.clearMessages() },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it; vm.clearMessages() },
                    label = { Text("Time (HH:MM)") },
                    singleLine = true,
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PressureInputField(
                        label = "Front Left ($unit)",
                        value = frontLeft,
                        onValueChange = { frontLeft = it; vm.clearMessages() },
                        enabled = !state.isSaving,
                        modifier = Modifier.weight(1f)
                    )
                    PressureInputField(
                        label = "Front Right ($unit)",
                        value = frontRight,
                        onValueChange = { frontRight = it; vm.clearMessages() },
                        enabled = !state.isSaving,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PressureInputField(
                        label = "Rear Left ($unit)",
                        value = rearLeft,
                        onValueChange = { rearLeft = it; vm.clearMessages() },
                        enabled = !state.isSaving,
                        modifier = Modifier.weight(1f)
                    )
                    PressureInputField(
                        label = "Rear Right ($unit)",
                        value = rearRight,
                        onValueChange = { rearRight = it; vm.clearMessages() },
                        enabled = !state.isSaving,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth()
            )
        }

        state.error?.let { error ->
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        error,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        state.successMessage?.let { message ->
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        message,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    vm.saveReadings(
                        readingsByPosition = mapOf(
                            "Front Left" to frontLeft,
                            "Front Right" to frontRight,
                            "Rear Left" to rearLeft,
                            "Rear Right" to rearRight
                        ),
                        unit = unit,
                        date = date,
                        time = time,
                        notes = notes
                    ) {
                        frontLeft = ""
                        frontRight = ""
                        rearLeft = ""
                        rearRight = ""
                        notes = ""
                    }
                },
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.isSaving) "Saving…" else "Save Pressure Readings")
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("Recent readings", style = MaterialTheme.typography.titleLarge)
        }

        if (state.recentLogs.isEmpty()) {
            item { EmptyState("No pressure readings recorded yet.") }
        } else {
            items(state.recentLogs, key = { it.id }) { log ->
                val vehicle = vehicleById[log.vehicleId]
                val vehicleName = vehicle?.name ?: "Vehicle"
                val position = tyreById[log.tyreId]?.position ?: "Tyre"
                val status = PressureStatusHelper.evaluate(
                    recordedPressure = log.pressure,
                    recordedUnit = log.unit,
                    recommendedPressure = vehicle?.recommendedPressure,
                    recommendedUnit = vehicle?.recommendedPressureUnit
                )
                ListRow(
                    title = "$vehicleName • $position (${status.label})",
                    subtitle = "${log.pressure} ${log.unit} • ${log.loggedAt.take(16).replace('T', ' ')}"
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PressureInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                onValueChange(input)
            }
        },
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

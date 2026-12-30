package com.tyretrack.app.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tyretrack.app.models.Vehicle
import com.tyretrack.app.utils.DateUtils
import com.tyretrack.app.components.AutoTextField
import com.tyretrack.app.components.PrimaryButton
import com.tyretrack.app.components.SecondaryButton

@Composable
fun AddVehicleDialog(onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var registration by remember { mutableStateOf("") }
    var make by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add vehicle") },
        text = {
            Column {
                AutoTextField(name, { name = it }, "Vehicle name")
                AutoTextField(registration, { registration = it }, "Registration")
                AutoTextField(make, { make = it }, "Make")
                AutoTextField(model, { model = it }, "Model")
            }
        },
        confirmButton = {
            PrimaryButton("Save", { onSave(name, registration, make, model) }, enabled = name.isNotBlank())
        },
        dismissButton = { SecondaryButton("Cancel", onDismiss) }
    )
}

@Composable
fun AddMaintenanceDialog(
    vehicles: List<Vehicle>,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String) -> Unit
) {
    var selected by remember { mutableStateOf(vehicles.firstOrNull()?.id ?: 0L) }
    var type by remember { mutableStateOf("Pressure check") }
    var date by remember { mutableStateOf(DateUtils.today()) }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add maintenance") },
        text = {
            Column {
                VehiclePicker(vehicles, selected) { selected = it }
                Spacer(Modifier.height(8.dp))
                AutoTextField(type, { type = it }, "Type")
                AutoTextField(date, { date = it }, "Date YYYY-MM-DD")
                AutoTextField(notes, { notes = it }, "Notes")
            }
        },
        confirmButton = {
            PrimaryButton("Save", { onSave(selected, type, date, notes) }, enabled = selected > 0 && type.isNotBlank())
        },
        dismissButton = { SecondaryButton("Cancel", onDismiss) }
    )
}

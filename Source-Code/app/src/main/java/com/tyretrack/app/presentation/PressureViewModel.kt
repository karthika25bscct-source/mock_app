package com.tyretrack.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tyretrack.app.services.PressureLogInput
import com.tyretrack.app.services.PressureService
import com.tyretrack.app.services.SupabasePressureLog
import com.tyretrack.app.services.SupabaseTyre
import com.tyretrack.app.services.SupabaseVehicle
import com.tyretrack.app.services.TyreService
import com.tyretrack.app.services.VehicleService
import com.tyretrack.app.utils.ErrorHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class PressureUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val vehicles: List<SupabaseVehicle> = emptyList(),
    val tyres: List<SupabaseTyre> = emptyList(),
    val selectedVehicleId: String? = null,
    val recentLogs: List<SupabasePressureLog> = emptyList(),
    val error: String? = null,
    val successMessage: String? = null
)

class PressureViewModel(
    private val pressureService: PressureService,
    private val vehicleService: VehicleService,
    private val tyreService: TyreService
) : ViewModel() {
    private val _state = MutableStateFlow(PressureUiState())
    val state: StateFlow<PressureUiState> = _state.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val vehicles = vehicleService.getVehicles()
                val tyres = tyreService.getTyres()
                val logs = pressureService.getRecentLogs()
                _state.update { state ->
                    val selected = state.selectedVehicleId?.takeIf { id ->
                        vehicles.any { it.id == id }
                    } ?: vehicles.firstOrNull()?.id
                    state.copy(
                        isLoading = false,
                        vehicles = vehicles,
                        tyres = tyres,
                        selectedVehicleId = selected,
                        recentLogs = logs
                    )
                }
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = ErrorHandler.toUserMessage(exception)
                    )
                }
            }
        }
    }

    fun selectVehicle(vehicleId: String) {
        _state.update {
            it.copy(
                selectedVehicleId = vehicleId,
                error = null,
                successMessage = null
            )
        }
    }

    fun saveReadings(
        readingsByPosition: Map<String, String>,
        unit: String,
        date: String,
        time: String,
        notes: String,
        onSuccess: () -> Unit = {}
    ) {
        val vehicleId = _state.value.selectedVehicleId
        if (vehicleId == null) {
            _state.update { it.copy(error = "Select a vehicle first.") }
            return
        }

        val trimmedDate = date.trim()
        val trimmedTime = time.trim()
        val parsedDate = runCatching { LocalDate.parse(trimmedDate) }.getOrNull()
        if (parsedDate == null) {
            _state.update { it.copy(error = "Enter a valid date in YYYY-MM-DD format.") }
            return
        }
        val parsedTime = runCatching {
            LocalTime.parse(trimmedTime, DateTimeFormatter.ofPattern("HH:mm"))
        }.getOrNull()
        if (parsedTime == null) {
            _state.update { it.copy(error = "Enter a valid time in HH:MM (24-hour) format.") }
            return
        }

        val nonBlankEntries = readingsByPosition.filterValues { it.isNotBlank() }
        if (nonBlankEntries.isEmpty()) {
            _state.update { it.copy(error = "Enter at least one tyre pressure reading.") }
            return
        }

        val vehicleTyresByPosition = _state.value.tyres
            .filter { it.vehicleId == vehicleId && it.status != "removed" }
            .associateBy { it.position }

        val inputs = mutableListOf<PressureLogInput>()
        val loggedAtIso = "${parsedDate}T${parsedTime.format(DateTimeFormatter.ofPattern("HH:mm"))}:00Z"

        for ((position, rawValue) in nonBlankEntries) {
            val value = rawValue.trim().toDoubleOrNull()
            if (value == null) {
                _state.update { it.copy(error = "Enter a valid number for $position.") }
                return
            }
            val inRange = if (unit == "PSI") value in 1.0..150.0 else value in 0.1..10.3
            if (!inRange) {
                val rangeText = if (unit == "PSI") "1 to 150 PSI" else "0.1 to 10.3 BAR"
                _state.update { it.copy(error = "$position reading must be between $rangeText.") }
                return
            }
            val tyre = vehicleTyresByPosition[position]
            if (tyre == null) {
                _state.update {
                    it.copy(error = "$position tyre is not registered for this vehicle. Register it in Tyres first.")
                }
                return
            }
            inputs.add(
                PressureLogInput(
                    vehicleId = vehicleId,
                    tyreId = tyre.id,
                    pressure = value,
                    unit = unit,
                    loggedAtIso = loggedAtIso,
                    notes = notes
                )
            )
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null, successMessage = null) }
            try {
                val saved = pressureService.savePressureLogs(inputs)
                _state.update { state ->
                    state.copy(
                        isSaving = false,
                        recentLogs = (saved + state.recentLogs).take(20),
                        successMessage = "Saved ${saved.size} pressure reading(s) to Supabase."
                    )
                }
                onSuccess()
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        error = ErrorHandler.toUserMessage(exception)
                    )
                }
            }
        }
    }

    fun clearMessages() = _state.update { it.copy(error = null, successMessage = null) }
}

class PressureViewModelFactory(
    private val pressureService: PressureService,
    private val vehicleService: VehicleService,
    private val tyreService: TyreService
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        PressureViewModel(pressureService, vehicleService, tyreService) as T
}

package com.tyretrack.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tyretrack.app.services.MaintenanceReminderService
import com.tyretrack.app.services.PressureService
import com.tyretrack.app.services.RemoteMaintenanceReminder
import com.tyretrack.app.services.RotationService
import com.tyretrack.app.services.SupabasePressureLog
import com.tyretrack.app.services.SupabaseRotationRecord
import com.tyretrack.app.services.SupabaseTyre
import com.tyretrack.app.services.SupabaseVehicle
import com.tyretrack.app.services.TyreService
import com.tyretrack.app.services.VehicleService
import com.tyretrack.app.utils.ErrorHandler
import com.tyretrack.app.utils.TyreAgeHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VehicleReportSummary(
    val vehicle: SupabaseVehicle,
    val tyreCount: Int,
    val pressureLogCount: Int,
    val averagePressurePsi: Double?,
    val rotationCount: Int,
    val upcomingMaintenanceCount: Int,
    val tyreAges: List<Pair<String, String>>
)

data class ReportsUiState(
    val isLoading: Boolean = false,
    val vehicleSummaries: List<VehicleReportSummary> = emptyList(),
    val pressureLogs: List<SupabasePressureLog> = emptyList(),
    val rotationRecords: List<SupabaseRotationRecord> = emptyList(),
    val upcomingReminders: List<RemoteMaintenanceReminder> = emptyList(),
    val vehicles: List<SupabaseVehicle> = emptyList(),
    val tyres: List<SupabaseTyre> = emptyList(),
    val error: String? = null
)

class ReportsViewModel(
    private val vehicleService: VehicleService,
    private val tyreService: TyreService,
    private val pressureService: PressureService,
    private val rotationService: RotationService,
    private val reminderService: MaintenanceReminderService
) : ViewModel() {
    private val _state = MutableStateFlow(ReportsUiState())
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    init {
        loadReport()
    }

    fun loadReport() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val vehicles = vehicleService.getVehicles()
                val tyres = tyreService.getTyres()
                val logs = pressureService.getRecentLogs(limit = 200)
                val rotations = rotationService.getRotationRecords()
                val reminders = reminderService.getReminders()
                val upcoming = reminders.filter { it.status == "pending" || it.status == "snoozed" }

                val summaries = vehicles.map { vehicle ->
                    val vTyres = tyres.filter { it.vehicleId == vehicle.id && it.status != "removed" }
                    val vLogs = logs.filter { it.vehicleId == vehicle.id }
                    val avgPsi = if (vLogs.isNotEmpty()) {
                        vLogs.map { if (it.unit == "BAR") it.pressure * 14.5038 else it.pressure }.average()
                    } else null
                    val vRotations = rotations.filter { it.vehicleId == vehicle.id }
                    val vUpcoming = upcoming.filter { it.vehicleId == vehicle.id }
                    val ages = vTyres.map { tyre ->
                        val age = TyreAgeHelper.formatAge(tyre.installDate) ?: "Unknown"
                        tyre.position to age
                    }

                    VehicleReportSummary(
                        vehicle = vehicle,
                        tyreCount = vTyres.size,
                        pressureLogCount = vLogs.size,
                        averagePressurePsi = avgPsi,
                        rotationCount = vRotations.size,
                        upcomingMaintenanceCount = vUpcoming.size,
                        tyreAges = ages
                    )
                }

                _state.update {
                    it.copy(
                        isLoading = false,
                        vehicleSummaries = summaries,
                        pressureLogs = logs,
                        rotationRecords = rotations,
                        upcomingReminders = upcoming,
                        vehicles = vehicles,
                        tyres = tyres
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
}

class ReportsViewModelFactory(
    private val vehicleService: VehicleService,
    private val tyreService: TyreService,
    private val pressureService: PressureService,
    private val rotationService: RotationService,
    private val reminderService: MaintenanceReminderService
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        ReportsViewModel(
            vehicleService,
            tyreService,
            pressureService,
            rotationService,
            reminderService
        ) as T
}

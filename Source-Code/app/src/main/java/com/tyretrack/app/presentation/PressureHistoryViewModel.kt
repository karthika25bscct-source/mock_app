package com.tyretrack.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
import java.time.Instant
import java.time.temporal.ChronoUnit

enum class DateRangeFilter(val label: String, val days: Long?) {
    ALL("All Time", null),
    LAST_7_DAYS("Last 7 Days", 7),
    LAST_30_DAYS("Last 30 Days", 30),
    LAST_90_DAYS("Last 90 Days", 90)
}

data class PressureHistoryUiState(
    val isLoading: Boolean = false,
    val vehicles: List<SupabaseVehicle> = emptyList(),
    val tyres: List<SupabaseTyre> = emptyList(),
    val allLogs: List<SupabasePressureLog> = emptyList(),
    val selectedVehicleId: String? = null,
    val selectedPosition: String? = null,
    val dateFilter: DateRangeFilter = DateRangeFilter.ALL,
    val error: String? = null
) {
    val filteredLogs: List<SupabasePressureLog>
        get() {
            val tyreById = tyres.associateBy { it.id }
            val cutoff = dateFilter.days?.let { Instant.now().minus(it, ChronoUnit.DAYS) }
            return allLogs.filter { log ->
                val matchesVehicle = selectedVehicleId == null || log.vehicleId == selectedVehicleId
                val position = tyreById[log.tyreId]?.position
                val matchesPosition = selectedPosition == null || position == selectedPosition
                val matchesDate = cutoff == null || runCatching {
                    !Instant.parse(log.loggedAt).isBefore(cutoff)
                }.getOrDefault(true)
                matchesVehicle && matchesPosition && matchesDate
            }
        }
}

class PressureHistoryViewModel(
    private val pressureService: PressureService,
    private val vehicleService: VehicleService,
    private val tyreService: TyreService
) : ViewModel() {
    private val _state = MutableStateFlow(PressureHistoryUiState())
    val state: StateFlow<PressureHistoryUiState> = _state.asStateFlow()

    init {
        loadHistory()
    }

    fun loadHistory() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val vehicles = vehicleService.getVehicles()
                val tyres = tyreService.getTyres()
                val logs = pressureService.getRecentLogs(limit = 200)
                _state.update {
                    it.copy(
                        isLoading = false,
                        vehicles = vehicles,
                        tyres = tyres,
                        allLogs = logs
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

    fun selectVehicle(vehicleId: String?) = _state.update { it.copy(selectedVehicleId = vehicleId) }

    fun selectPosition(position: String?) = _state.update { it.copy(selectedPosition = position) }

    fun selectDateFilter(filter: DateRangeFilter) = _state.update { it.copy(dateFilter = filter) }
}

class PressureHistoryViewModelFactory(
    private val pressureService: PressureService,
    private val vehicleService: VehicleService,
    private val tyreService: TyreService
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        PressureHistoryViewModel(pressureService, vehicleService, tyreService) as T
}

package com.tyretrack.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tyretrack.app.services.RotationRecordInput
import com.tyretrack.app.services.RotationService
import com.tyretrack.app.services.SupabaseRotationRecord
import com.tyretrack.app.services.SupabaseTyre
import com.tyretrack.app.services.SupabaseVehicle
import com.tyretrack.app.services.TyreService
import com.tyretrack.app.services.VehicleService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class RotationUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val vehicles: List<SupabaseVehicle> = emptyList(),
    val tyres: List<SupabaseTyre> = emptyList(),
    val records: List<SupabaseRotationRecord> = emptyList(),
    val error: String? = null
)

class RotationViewModel(
    private val rotationService: RotationService,
    private val vehicleService: VehicleService,
    private val tyreService: TyreService
) : ViewModel() {
    private val _state = MutableStateFlow(RotationUiState())
    val state: StateFlow<RotationUiState> = _state.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val vehicles = vehicleService.getVehicles()
                val tyres = tyreService.getTyres()
                val records = rotationService.getRotationRecords()
                _state.update {
                    it.copy(
                        isLoading = false,
                        vehicles = vehicles,
                        tyres = tyres,
                        records = records
                    )
                }
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = exception.message ?: "Could not load rotation records."
                    )
                }
            }
        }
    }

    fun addRotationRecord(
        vehicleId: String,
        fromPosition: String,
        toPosition: String,
        date: String,
        mileageText: String,
        rotationPattern: String,
        notes: String,
        onSuccess: () -> Unit = {}
    ) {
        if (fromPosition == toPosition) {
            _state.update { it.copy(error = "From and To positions must be different.") }
            return
        }
        val parsedDate = runCatching { LocalDate.parse(date.trim()) }.getOrNull()
        if (parsedDate == null) {
            _state.update { it.copy(error = "Enter a valid rotation date in YYYY-MM-DD format.") }
            return
        }
        val parsedMileage = if (mileageText.isBlank()) {
            null
        } else {
            val m = mileageText.trim().toIntOrNull()
            if (m == null || m < 0) {
                _state.update { it.copy(error = "Mileage must be a non-negative whole number.") }
                return
            }
            m
        }
        val tyre = _state.value.tyres.firstOrNull {
            it.vehicleId == vehicleId && it.position == fromPosition && it.status != "removed"
        }
        if (tyre == null) {
            _state.update {
                it.copy(error = "$fromPosition tyre is not registered for this vehicle. Register it in Tyres first.")
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            try {
                val created = rotationService.addRotationRecord(
                    RotationRecordInput(
                        vehicleId = vehicleId,
                        tyreId = tyre.id,
                        fromPosition = fromPosition,
                        toPosition = toPosition,
                        performedAtIso = "${parsedDate}T00:00:00Z",
                        mileage = parsedMileage,
                        rotationPattern = rotationPattern,
                        notes = notes
                    )
                )
                _state.update {
                    it.copy(
                        isSaving = false,
                        records = listOf(created) + it.records
                    )
                }
                onSuccess()
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        error = exception.message ?: "Could not save rotation record."
                    )
                }
            }
        }
    }

    fun deleteRotationRecord(id: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            try {
                rotationService.deleteRotationRecord(id)
                _state.update { state ->
                    state.copy(
                        isSaving = false,
                        records = state.records.filterNot { it.id == id }
                    )
                }
                onSuccess()
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        error = exception.message ?: "Could not delete rotation record."
                    )
                }
            }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }
}

class RotationViewModelFactory(
    private val rotationService: RotationService,
    private val vehicleService: VehicleService,
    private val tyreService: TyreService
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        RotationViewModel(rotationService, vehicleService, tyreService) as T
}

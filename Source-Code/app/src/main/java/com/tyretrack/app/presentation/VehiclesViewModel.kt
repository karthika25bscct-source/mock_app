package com.tyretrack.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tyretrack.app.services.SupabaseVehicle
import com.tyretrack.app.services.VehicleInput
import com.tyretrack.app.services.VehicleService
import com.tyretrack.app.utils.ErrorHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VehiclesUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val vehicles: List<SupabaseVehicle> = emptyList(),
    val error: String? = null
)

class VehiclesViewModel(
    private val vehicleService: VehicleService
) : ViewModel() {
    private val _state = MutableStateFlow(VehiclesUiState())
    val state: StateFlow<VehiclesUiState> = _state.asStateFlow()

    init {
        loadVehicles()
    }

    fun loadVehicles() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val vehicles = vehicleService.getVehicles()
                _state.update { it.copy(isLoading = false, vehicles = vehicles) }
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

    fun addVehicle(input: VehicleInput, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            try {
                val created = vehicleService.addVehicle(input)
                _state.update {
                    it.copy(
                        isSaving = false,
                        vehicles = listOf(created) + it.vehicles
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

    fun updateVehicle(id: String, input: VehicleInput, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            try {
                val updated = vehicleService.updateVehicle(id, input)
                _state.update { state ->
                    state.copy(
                        isSaving = false,
                        vehicles = state.vehicles.map { if (it.id == id) updated else it }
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

    fun deleteVehicle(id: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            try {
                vehicleService.deleteVehicle(id)
                _state.update { state ->
                    state.copy(
                        isSaving = false,
                        vehicles = state.vehicles.filterNot { it.id == id }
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

    fun clearError() = _state.update { it.copy(error = null) }
}

class VehiclesViewModelFactory(
    private val vehicleService: VehicleService
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        VehiclesViewModel(vehicleService) as T
}

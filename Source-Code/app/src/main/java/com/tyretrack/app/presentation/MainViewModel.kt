package com.tyretrack.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tyretrack.app.domain.AddMaintenanceUseCase
import com.tyretrack.app.domain.AddVehicleUseCase
import com.tyretrack.app.models.Maintenance
import com.tyretrack.app.models.Tyre
import com.tyretrack.app.models.Vehicle
import com.tyretrack.app.repositories.TyreTrackRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUiState(
    val vehicles: List<Vehicle> = emptyList(),
    val tyres: List<Tyre> = emptyList(),
    val maintenance: List<Maintenance> = emptyList(),
    val isSaving: Boolean = false,
    val error: String? = null
)

class MainViewModel(repository: TyreTrackRepository) : ViewModel() {
    private val addVehicleUseCase = AddVehicleUseCase(repository)
    private val addMaintenanceUseCase = AddMaintenanceUseCase(repository)
    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.vehicles(), repository.tyres(), repository.maintenance()) {
                    vehicles, tyres, maintenance ->
                Triple(vehicles, tyres, maintenance)
            }.collect { (vehicles, tyres, maintenance) ->
                _state.update {
                    it.copy(vehicles = vehicles, tyres = tyres, maintenance = maintenance)
                }
            }
        }
    }

    fun addVehicle(name: String, registration: String, make: String, model: String) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            try {
                addVehicleUseCase(name, registration, make, model)
            } catch (exception: Exception) {
                _state.update { it.copy(error = exception.message ?: "Could not add vehicle") }
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    fun addMaintenance(vehicleId: Long, type: String, date: String, notes: String) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            try {
                addMaintenanceUseCase(vehicleId, type, date, notes)
            } catch (exception: Exception) {
                _state.update { it.copy(error = exception.message ?: "Could not add maintenance") }
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }
}

class MainViewModelFactory(private val repository: TyreTrackRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        MainViewModel(repository) as T
}

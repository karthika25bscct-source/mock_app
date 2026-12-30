package com.tyretrack.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tyretrack.app.services.SupabaseTyre
import com.tyretrack.app.services.SupabaseVehicle
import com.tyretrack.app.services.TyreInput
import com.tyretrack.app.services.TyreService
import com.tyretrack.app.services.VehicleService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TyresUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val vehicles: List<SupabaseVehicle> = emptyList(),
    val tyres: List<SupabaseTyre> = emptyList(),
    val selectedVehicleId: String? = null,
    val error: String? = null
)

class TyresViewModel(
    private val tyreService: TyreService,
    private val vehicleService: VehicleService
) : ViewModel() {
    private val _state = MutableStateFlow(TyresUiState())
    val state: StateFlow<TyresUiState> = _state.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val vehicles = vehicleService.getVehicles()
                val tyres = tyreService.getTyres()
                _state.update { state ->
                    val validSelected = state.selectedVehicleId?.takeIf { id ->
                        vehicles.any { it.id == id }
                    }
                    state.copy(
                        isLoading = false,
                        vehicles = vehicles,
                        tyres = tyres,
                        selectedVehicleId = validSelected
                    )
                }
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = exception.message ?: "Could not load tyres."
                    )
                }
            }
        }
    }

    fun selectVehicle(vehicleId: String?) {
        _state.update { it.copy(selectedVehicleId = vehicleId) }
    }

    fun addTyre(input: TyreInput, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            try {
                val created = tyreService.addTyre(input)
                _state.update {
                    it.copy(
                        isSaving = false,
                        tyres = listOf(created) + it.tyres
                    )
                }
                onSuccess()
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        error = exception.message ?: "Could not add tyre record."
                    )
                }
            }
        }
    }

    fun updateTyre(id: String, input: TyreInput, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            try {
                val updated = tyreService.updateTyre(id, input)
                _state.update { state ->
                    state.copy(
                        isSaving = false,
                        tyres = state.tyres.map { if (it.id == id) updated else it }
                    )
                }
                onSuccess()
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        error = exception.message ?: "Could not update tyre record."
                    )
                }
            }
        }
    }

    fun deleteTyre(id: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            try {
                tyreService.deleteTyre(id)
                _state.update { state ->
                    state.copy(
                        isSaving = false,
                        tyres = state.tyres.filterNot { it.id == id }
                    )
                }
                onSuccess()
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        error = exception.message ?: "Could not delete tyre record."
                    )
                }
            }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }
}

class TyresViewModelFactory(
    private val tyreService: TyreService,
    private val vehicleService: VehicleService
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        TyresViewModel(tyreService, vehicleService) as T
}

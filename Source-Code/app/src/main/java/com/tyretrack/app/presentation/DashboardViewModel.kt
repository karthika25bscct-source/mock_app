package com.tyretrack.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tyretrack.app.services.DashboardData
import com.tyretrack.app.services.DashboardService
import com.tyretrack.app.utils.ErrorHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val isLoading: Boolean = false,
    val data: DashboardData? = null,
    val error: String? = null
)

class DashboardViewModel(
    private val dashboardService: DashboardService
) : ViewModel() {
    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val data = dashboardService.fetchDashboardData()
                _state.update { it.copy(isLoading = false, data = data) }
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

class DashboardViewModelFactory(
    private val dashboardService: DashboardService
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        DashboardViewModel(dashboardService) as T
}

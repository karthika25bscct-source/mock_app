package com.tyretrack.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tyretrack.app.services.AuthService
import com.tyretrack.app.services.ProfileStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegistrationUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val requiresEmailConfirmation: Boolean = false,
    val registered: Boolean = false
)

class RegistrationViewModel(
    private val authService: AuthService,
    private val profileStore: ProfileStore
) : ViewModel() {
    private val _state = MutableStateFlow(RegistrationUiState())
    val state: StateFlow<RegistrationUiState> = _state.asStateFlow()

    fun register(fullName: String, email: String, password: String) {
        val trimmedName = fullName.trim()
        val trimmedEmail = email.trim()
        val error = validate(trimmedName, trimmedEmail, password)
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val result = authService.register(trimmedName, trimmedEmail, password)
                profileStore.save(trimmedName, trimmedEmail, result.userId)
                _state.update {
                    it.copy(
                        isLoading = false,
                        requiresEmailConfirmation = result.requiresEmailConfirmation,
                        registered = true
                    )
                }
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = exception.message ?: "Could not create account"
                    )
                }
            }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    private fun validate(fullName: String, email: String, password: String): String? {
        if (fullName.length < 2) return "Enter your full name."
        if (!EMAIL_REGEX.matches(email)) return "Enter a valid email address."
        if (password.length < 8) return "Password must be at least 8 characters."
        if (!password.any(Char::isUpperCase)) return "Password must include an uppercase letter."
        if (!password.any(Char::isLowerCase)) return "Password must include a lowercase letter."
        if (!password.any(Char::isDigit)) return "Password must include a number."
        return null
    }

    companion object {
        private val EMAIL_REGEX = Regex("[A-Za-z0-9+._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    }
}

class RegistrationViewModelFactory(
    private val authService: AuthService,
    private val profileStore: ProfileStore
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        RegistrationViewModel(authService, profileStore) as T
}

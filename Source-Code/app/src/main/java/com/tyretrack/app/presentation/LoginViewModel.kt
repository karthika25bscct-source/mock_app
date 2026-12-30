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

data class LoginUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val signedIn: Boolean = false,
    val isSendingReset: Boolean = false,
    val resetError: String? = null,
    val resetEmailSentTo: String? = null
)

class LoginViewModel(
    private val authService: AuthService,
    private val profileStore: ProfileStore
) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun login(email: String, password: String) {
        val trimmedEmail = email.trim()
        val error = validate(trimmedEmail, password)
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val result = authService.login(trimmedEmail, password)
                profileStore.updateSession(result.email, result.userId, result.fullName)
                _state.update { it.copy(isLoading = false, signedIn = true) }
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = mapError(exception)
                    )
                }
            }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    fun sendPasswordReset(email: String) {
        val trimmedEmail = email.trim()
        if (!EMAIL_REGEX.matches(trimmedEmail)) {
            _state.update { it.copy(resetError = "Enter a valid email address.") }
            return
        }

        viewModelScope.launch {
            _state.update {
                it.copy(
                    isSendingReset = true,
                    resetError = null,
                    resetEmailSentTo = null
                )
            }
            try {
                authService.sendPasswordResetEmail(trimmedEmail)
                _state.update {
                    it.copy(
                        isSendingReset = false,
                        resetEmailSentTo = trimmedEmail
                    )
                }
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        isSendingReset = false,
                        resetError = mapResetError(exception)
                    )
                }
            }
        }
    }

    fun clearResetState() = _state.update {
        it.copy(
            isSendingReset = false,
            resetError = null,
            resetEmailSentTo = null
        )
    }

    private fun validate(email: String, password: String): String? {
        if (!EMAIL_REGEX.matches(email)) return "Enter a valid email address."
        if (password.isBlank()) return "Enter your password."
        return null
    }

    private fun mapError(exception: Exception): String {
        val message = exception.message.orEmpty().lowercase()
        return when {
            "invalid login credentials" in message || "invalid credentials" in message ->
                "Email or password is incorrect."
            "email not confirmed" in message || "confirm your email" in message ->
                "Confirm your email address before signing in."
            "network" in message || "connection" in message || "timeout" in message ->
                "Check your internet connection and try again."
            "not configured" in message ->
                "Supabase is not configured. Add the URL and publishable key."
            else -> "Could not sign in. Check your details and try again."
        }
    }

    private fun mapResetError(exception: Exception): String {
        val message = exception.message.orEmpty().lowercase()
        return when {
            "rate limit" in message || "too many requests" in message ->
                "Too many reset requests. Please wait a moment and try again."
            "network" in message || "connection" in message || "timeout" in message ->
                "Check your internet connection and try again."
            "not configured" in message ->
                "Supabase is not configured. Add the URL and publishable key."
            else -> "Could not send recovery email. Check your email and try again."
        }
    }

    companion object {
        private val EMAIL_REGEX = Regex("[A-Za-z0-9+._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    }
}

class LoginViewModelFactory(
    private val authService: AuthService,
    private val profileStore: ProfileStore
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        LoginViewModel(authService, profileStore) as T
}

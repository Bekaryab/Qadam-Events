package com.bekaryab.qadamevents.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bekaryab.qadamevents.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RegisterViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState = _uiState.asStateFlow()

    fun resetState() {
        _uiState.value = AuthUiState()
    }

    fun register(
        email: String,
        password: String,
        confirmPassword: String
    ) {
        val normalizedEmail = email.trim()

        val validationError = AuthValidator.emailError(normalizedEmail)
            ?: AuthValidator.passwordError(password)
            ?: AuthValidator.confirmPasswordError(password, confirmPassword)
        if (validationError != null) {
            showError(validationError)
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)

            val result = authRepository.register(
                email = normalizedEmail,
                password = password
            )

            _uiState.value = result.fold(
                onSuccess = { user ->
                    AuthUiState(
                        user = user,
                        successMessage = "Account created"
                    )
                },
                onFailure = { error ->
                    _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.toAuthErrorMessage()
                    )
                }
            )
        }
    }

    private fun showError(message: String) {
        _uiState.value = AuthUiState(errorMessage = message)
    }
}

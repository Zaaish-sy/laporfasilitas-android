package com.saidtudio.laporfasilitas.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RegisterViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun onNameChange(value: String) = edit(RegisterField.NAME) { it.copy(name = value) }

    fun onEmailChange(value: String) = edit(RegisterField.EMAIL) { it.copy(email = value) }

    fun onPasswordChange(value: String) = edit(RegisterField.PASSWORD) { it.copy(password = value) }

    fun onPasswordConfirmationChange(value: String) =
        edit(RegisterField.CONFIRMATION) { it.copy(passwordConfirmation = value) }

    /**
     * On success nothing else happens here: the token is saved, [AuthRepository.isLoggedIn] flips,
     * and the app root swaps to the signed-in screens.
     */
    fun submit() {
        val current = _state.value
        if (current.isLoading) return

        val problems = validate(current)
        if (problems.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = problems, error = null) }
            return
        }

        _state.update { it.copy(isLoading = true, fieldErrors = emptyMap(), error = null) }
        viewModelScope.launch {
            val result = authRepository.register(
                name = current.name.trim(),
                email = current.email.trim(),
                password = current.password,
                passwordConfirmation = current.passwordConfirmation,
            )
            _state.update { it.withResult(result) }
        }
    }

    /** Typing in a field clears its own error and any general one, and leaves the other fields' errors. */
    private fun edit(field: RegisterField, change: (RegisterUiState) -> RegisterUiState) {
        _state.update { change(it).copy(fieldErrors = it.fieldErrors - field, error = null) }
    }

    private fun RegisterUiState.withResult(result: ApiResult<*>): RegisterUiState {
        if (result !is ApiResult.Failure) return copy(isLoading = false)
        val serverErrors = (result.error as? ApiError.Validation)?.let { serverFieldErrors(it.fieldErrors) }.orEmpty()
        // A validation error on a field we do not show still needs a message, so it stays a general one.
        return copy(
            isLoading = false,
            fieldErrors = serverErrors,
            error = if (serverErrors.isEmpty()) result.error else null,
        )
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { RegisterViewModel(authRepository) }
        }
    }
}

package com.saidtudio.laporfasilitas.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.model.User
import com.saidtudio.laporfasilitas.data.repository.ProfileSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = true,
    val user: User? = null,
    val error: ApiError? = null,
    val isLoggingOut: Boolean = false,
)

class ProfileViewModel(private val source: ProfileSource) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var initialLoadClaimed = false

    /** True only for the first caller, so a rotation does not start the first load again. */
    fun claimInitialLoad(): Boolean {
        if (initialLoadClaimed) return false
        initialLoadClaimed = true
        return true
    }

    fun load() {
        loadJob?.cancel()
        _state.update { it.copy(isLoading = true, error = null) }
        loadJob = viewModelScope.launch {
            val loaded = resolve()
            _state.update { it.copy(isLoading = loaded.isLoading, user = loaded.user, error = loaded.error) }
        }
    }

    internal suspend fun resolve(): ProfileUiState = when (val result = source.me()) {
        is ApiResult.Success -> ProfileUiState(isLoading = false, user = result.value)
        is ApiResult.Failure -> ProfileUiState(isLoading = false, error = result.error)
    }

    /** Signing out clears the token, and that is what takes the user to the login screen. */
    fun logout() {
        if (_state.value.isLoggingOut) return
        _state.update { it.copy(isLoggingOut = true) }
        viewModelScope.launch { source.logout() }
    }

    companion object {
        fun factory(source: ProfileSource): ViewModelProvider.Factory = viewModelFactory {
            initializer { ProfileViewModel(source) }
        }
    }
}

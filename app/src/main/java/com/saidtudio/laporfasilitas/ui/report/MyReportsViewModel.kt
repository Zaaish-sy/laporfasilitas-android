package com.saidtudio.laporfasilitas.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.repository.MyReportsSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MyReportsUiState(
    val isLoading: Boolean = true,
    val reports: List<Report> = emptyList(),
    val error: ApiError? = null,
)

class MyReportsViewModel(private val source: MyReportsSource) : ViewModel() {

    private val _state = MutableStateFlow(MyReportsUiState())
    val state: StateFlow<MyReportsUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var initialLoadClaimed = false

    /**
     * True only for the first caller, so a rotation does not start the first load again.
     * Loading is started by the screen, not in init: a coroutine launched there would need the
     * Main dispatcher, which unit tests on the JVM do not have.
     */
    fun claimInitialLoad(): Boolean {
        if (initialLoadClaimed) return false
        initialLoadClaimed = true
        return true
    }

    fun load() {
        loadJob?.cancel()
        _state.update { it.copy(isLoading = true, error = null) }
        loadJob = viewModelScope.launch { _state.value = resolve() }
    }

    internal suspend fun resolve(): MyReportsUiState = when (val result = source.mine()) {
        is ApiResult.Success -> MyReportsUiState(isLoading = false, reports = result.value.data)
        is ApiResult.Failure -> MyReportsUiState(isLoading = false, error = result.error)
    }

    companion object {
        fun factory(source: MyReportsSource): ViewModelProvider.Factory = viewModelFactory {
            initializer { MyReportsViewModel(source) }
        }
    }
}

package com.saidtudio.laporfasilitas.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.StatusEvent
import com.saidtudio.laporfasilitas.data.repository.ReportDetailSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReportDetailUiState(
    val isLoading: Boolean = true,
    val report: Report? = null,
    /** Oldest first. */
    val history: List<StatusEvent> = emptyList(),
    /** Set when only the history failed: the report is still shown without it. */
    val historyError: ApiError? = null,
    /** Set when the report itself could not be loaded. */
    val error: ApiError? = null,
)

class ReportDetailViewModel(
    private val reportId: String,
    private val source: ReportDetailSource,
) : ViewModel() {

    private val _state = MutableStateFlow(ReportDetailUiState())
    val state: StateFlow<ReportDetailUiState> = _state.asStateFlow()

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
        _state.update { it.copy(isLoading = true, error = null, historyError = null) }
        loadJob = viewModelScope.launch { _state.value = resolve() }
    }

    /** The history is only asked for once the report is known, and its failure does not hide the report. */
    internal suspend fun resolve(): ReportDetailUiState {
        val report = when (val result = source.detail(reportId)) {
            is ApiResult.Success -> result.value
            is ApiResult.Failure -> return ReportDetailUiState(isLoading = false, error = result.error)
        }
        return when (val history = source.statusHistory(reportId)) {
            is ApiResult.Success -> ReportDetailUiState(
                isLoading = false,
                report = report,
                history = history.value.sortedBy { it.createdAt },
            )
            is ApiResult.Failure -> ReportDetailUiState(isLoading = false, report = report, historyError = history.error)
        }
    }

    companion object {
        fun factory(reportId: String, source: ReportDetailSource): ViewModelProvider.Factory = viewModelFactory {
            initializer { ReportDetailViewModel(reportId, source) }
        }
    }
}

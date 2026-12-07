package com.saidtudio.laporfasilitas.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.location.Coordinates
import com.saidtudio.laporfasilitas.data.location.LocationSource
import com.saidtudio.laporfasilitas.data.model.Category
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.ResolutionStatus
import com.saidtudio.laporfasilitas.data.repository.ReportFeed
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Shown in this order in the filter; a status the app does not know yet goes last. */
private val KNOWN_STATUS_ORDER = listOf(
    ResolutionStatus.NOT_STARTED,
    ResolutionStatus.AWAITING_ACTION,
    ResolutionStatus.IN_PROGRESS,
    ResolutionStatus.AWAITING_CONFIRMATION,
    ResolutionStatus.RESOLVED,
    ResolutionStatus.REOPENED,
)

/**
 * [reports] is everything that was loaded. The filters only narrow what [visible] returns, so
 * changing a filter never asks the server again, and the filter choices come from the data itself.
 */
data class MapUiState(
    val isLoading: Boolean = true,
    val reports: List<Report> = emptyList(),
    val categoryId: String? = null,
    val resolutionStatus: String? = null,
    val selectedId: String? = null,
    /** Null until the permission is granted and a position is read. */
    val userLocation: Coordinates? = null,
    val error: ApiError? = null,
) {
    val visible: List<Report>
        get() = reports.filter { report ->
            (categoryId == null || report.category?.id == categoryId) &&
                (resolutionStatus == null || report.resolutionStatus == resolutionStatus)
        }

    val categories: List<Category>
        get() = reports.mapNotNull { it.category }.distinctBy { it.id }.sortedBy { it.name }

    val statuses: List<String>
        get() = reports.map { it.resolutionStatus }.distinct().sortedBy { status ->
            KNOWN_STATUS_ORDER.indexOf(status).let { if (it < 0) KNOWN_STATUS_ORDER.size else it }
        }

    /** Null when nothing is selected, or when the filter now hides the selected report. */
    val selected: Report?
        get() = visible.firstOrNull { it.id == selectedId }
}

class MapViewModel(
    private val feed: ReportFeed,
    private val location: LocationSource,
) : ViewModel() {

    private val _state = MutableStateFlow(MapUiState())
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var initialLoadClaimed = false

    /** True only for the first caller, so a rotation does not repeat the first permission check. */
    fun claimInitialLoad(): Boolean {
        if (initialLoadClaimed) return false
        initialLoadClaimed = true
        return true
    }

    /**
     * Loads the published reports, then the user's position. The markers appear as soon as the
     * reports are there; the position can take seconds and only adds the user's dot afterwards.
     */
    fun load(locationGranted: Boolean) {
        loadJob?.cancel()
        _state.update { it.copy(isLoading = true, error = null) }
        loadJob = viewModelScope.launch {
            loadReports()
            if (locationGranted && _state.value.error == null) loadUserLocation()
        }
    }

    internal suspend fun loadReports() {
        when (val result = feed.published()) {
            is ApiResult.Success -> _state.update { it.copy(isLoading = false, reports = result.value.data, error = null) }
            is ApiResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
        }
    }

    internal suspend fun loadUserLocation() {
        val here = location.currentLocation() ?: return
        _state.update { it.copy(userLocation = here) }
    }

    fun selectCategory(categoryId: String?) = _state.update { it.copy(categoryId = categoryId) }

    fun selectStatus(status: String?) = _state.update { it.copy(resolutionStatus = status) }

    fun select(reportId: String) = _state.update { it.copy(selectedId = reportId) }

    fun clearSelection() = _state.update { it.copy(selectedId = null) }

    companion object {
        fun factory(feed: ReportFeed, location: LocationSource): ViewModelProvider.Factory = viewModelFactory {
            initializer { MapViewModel(feed, location) }
        }
    }
}

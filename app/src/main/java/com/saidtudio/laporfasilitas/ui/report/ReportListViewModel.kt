package com.saidtudio.laporfasilitas.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.location.LocationConfig
import com.saidtudio.laporfasilitas.data.location.LocationSource
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.repository.ReportFeed
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Why the list shows every published report instead of the ones near the user. */
enum class FallbackReason { PERMISSION_DENIED, LOCATION_UNAVAILABLE, NOTHING_NEARBY }

data class ReportListUiState(
    val isLoading: Boolean = true,
    val reports: List<Report> = emptyList(),
    /** Null while the list is the nearby result. */
    val fallback: FallbackReason? = null,
    val error: ApiError? = null,
) {
    /**
     * True when the list is the nearby result: a finished load, no error, no fallback. The screen
     * then says the list is limited by distance, so a report that is not shown is not a mystery.
     */
    val isNearbyList: Boolean
        get() = !isLoading && error == null && fallback == null && reports.isNotEmpty()
}

class ReportListViewModel(
    private val feed: ReportFeed,
    private val location: LocationSource,
) : ViewModel() {

    private val _state = MutableStateFlow(ReportListUiState())
    val state: StateFlow<ReportListUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var initialLoadClaimed = false

    /**
     * True only for the first caller. The screen uses it to run the first permission check once,
     * not again after a rotation (this ViewModel survives rotation, the composition does not).
     */
    fun claimInitialLoad(): Boolean {
        if (initialLoadClaimed) return false
        initialLoadClaimed = true
        return true
    }

    fun load(locationGranted: Boolean) {
        loadJob?.cancel()
        _state.value = ReportListUiState(isLoading = true)
        loadJob = viewModelScope.launch { _state.value = resolve(locationGranted) }
    }

    /**
     * Nearby reports when the position is known and there are some. Otherwise all published reports,
     * with the reason. A failed nearby request is shown as an error, not hidden behind the fallback,
     * because a broken connection would fail the fallback request too.
     */
    internal suspend fun resolve(locationGranted: Boolean): ReportListUiState {
        if (!locationGranted) return allReports(FallbackReason.PERMISSION_DENIED)
        val here = location.currentLocation() ?: return allReports(FallbackReason.LOCATION_UNAVAILABLE)

        return when (val nearby = feed.nearby(here.latitude, here.longitude, LocationConfig.NEARBY_RADIUS_METERS)) {
            is ApiResult.Success ->
                if (nearby.value.data.isEmpty()) {
                    allReports(FallbackReason.NOTHING_NEARBY)
                } else {
                    ReportListUiState(isLoading = false, reports = nearby.value.data)
                }
            is ApiResult.Failure -> ReportListUiState(isLoading = false, error = nearby.error)
        }
    }

    private suspend fun allReports(reason: FallbackReason): ReportListUiState =
        when (val all = feed.published()) {
            is ApiResult.Success -> ReportListUiState(isLoading = false, reports = all.value.data, fallback = reason)
            is ApiResult.Failure -> ReportListUiState(isLoading = false, error = all.error)
        }

    companion object {
        fun factory(feed: ReportFeed, location: LocationSource): ViewModelProvider.Factory = viewModelFactory {
            initializer { ReportListViewModel(feed, location) }
        }
    }
}

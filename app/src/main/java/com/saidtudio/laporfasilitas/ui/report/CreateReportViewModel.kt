package com.saidtudio.laporfasilitas.ui.report

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.saidtudio.laporfasilitas.data.api.ApiConfig
import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.image.CameraPhotoStore
import com.saidtudio.laporfasilitas.data.location.Coordinates
import com.saidtudio.laporfasilitas.data.location.LocationAccuracy
import com.saidtudio.laporfasilitas.data.location.LocationSource
import com.saidtudio.laporfasilitas.data.model.Category
import com.saidtudio.laporfasilitas.data.repository.ReportDraft
import com.saidtudio.laporfasilitas.data.repository.ReportRepository
import com.saidtudio.laporfasilitas.data.repository.ReportSubmission
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PhotoNotice { LIMIT_REACHED }

sealed interface LocationState {
    data object Loading : LocationState
    data class Found(val coordinates: Coordinates) : LocationState
    data object Unavailable : LocationState
    data object PermissionDenied : LocationState
}

data class CreateReportUiState(
    val isLoadingCategories: Boolean = true,
    val categories: List<Category> = emptyList(),
    val categoriesError: ApiError? = null,
    val categoryId: String? = null,
    val title: String = "",
    val description: String = "",
    val address: String = "",
    val photos: List<Uri> = emptyList(),
    val photoNotice: PhotoNotice? = null,
    val location: LocationState = LocationState.Loading,
    val isSubmitting: Boolean = false,
    val isSubmitted: Boolean = false,
    val fieldErrors: Map<CreateField, CreateError> = emptyMap(),
    /** A problem that belongs to no single field: network, rate limit, server. */
    val error: ApiError? = null,
) {
    val canAddPhoto: Boolean get() = photos.size < ApiConfig.MAX_PHOTOS_PER_REPORT && !isSubmitting
}

class CreateReportViewModel(
    private val reportRepository: ReportRepository,
    private val locationSource: LocationSource,
    private val cameraPhotos: CameraPhotoStore,
) : ViewModel() {

    private val _state = MutableStateFlow(CreateReportUiState())
    val state: StateFlow<CreateReportUiState> = _state.asStateFlow()

    private var initialLoadClaimed = false
    private var locationJob: Job? = null

    /**
     * The attempt being sent. It remembers which photos are already uploaded and holds the
     * Idempotency-Key, so retrying after a failure never creates a second report. Any edit drops it.
     */
    private var submission: ReportSubmission? = null

    /** True only for the first caller, so a rotation does not start the first load again. */
    fun claimInitialLoad(): Boolean {
        if (initialLoadClaimed) return false
        initialLoadClaimed = true
        return true
    }

    fun loadCategories() {
        _state.update { it.copy(isLoadingCategories = true, categoriesError = null) }
        viewModelScope.launch {
            when (val result = reportRepository.categories()) {
                is ApiResult.Success -> _state.update { it.copy(isLoadingCategories = false, categories = result.value) }
                is ApiResult.Failure -> _state.update { it.copy(isLoadingCategories = false, categoriesError = result.error) }
            }
        }
    }

    fun resolveLocation(permissionGranted: Boolean) {
        locationJob?.cancel()
        submission = null
        if (!permissionGranted) {
            _state.update { it.copy(location = LocationState.PermissionDenied) }
            return
        }
        _state.update { it.copy(location = LocationState.Loading, fieldErrors = it.fieldErrors - CreateField.LOCATION) }
        locationJob = viewModelScope.launch {
            val here = locationSource.currentLocation(LocationAccuracy.HIGH)
            _state.update { it.copy(location = if (here != null) LocationState.Found(here) else LocationState.Unavailable) }
        }
    }

    fun onCategoryChange(id: String) = edit(CreateField.CATEGORY) { it.copy(categoryId = id) }

    fun onTitleChange(value: String) = edit(CreateField.TITLE) { it.copy(title = value) }

    fun onDescriptionChange(value: String) = edit(CreateField.DESCRIPTION) { it.copy(description = value) }

    fun onAddressChange(value: String) = edit(CreateField.ADDRESS) { it.copy(address = value) }

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val update = mergePhotos(_state.value.photos, uris, ApiConfig.MAX_PHOTOS_PER_REPORT)
        edit(CreateField.PHOTOS) {
            it.copy(photos = update.photos, photoNotice = if (update.droppedCount > 0) PhotoNotice.LIMIT_REACHED else null)
        }
    }

    fun removePhoto(uri: Uri) {
        cameraPhotos.delete(uri)
        edit(CreateField.PHOTOS) { it.copy(photos = it.photos - uri, photoNotice = null) }
    }

    /** A file for the camera app to write into. Call [discardCameraPhoto] if no photo was taken. */
    fun newCameraPhoto(): Uri = cameraPhotos.newPhoto()

    fun discardCameraPhoto(uri: Uri) = cameraPhotos.delete(uri)

    fun submit() {
        val current = _state.value
        if (current.isSubmitting || current.isSubmitted) return

        val categoryId = current.categoryId
        val coordinates = (current.location as? LocationState.Found)?.coordinates
        val problems = validate(current.toInput(hasLocation = coordinates != null))
        if (problems.isNotEmpty() || categoryId == null || coordinates == null) {
            _state.update { it.copy(fieldErrors = problems, error = null) }
            return
        }

        val attempt = submission ?: ReportSubmission(
            ReportDraft(
                categoryId = categoryId,
                title = current.title.trim(),
                description = current.description.trim(),
                latitude = coordinates.latitude,
                longitude = coordinates.longitude,
                address = current.address.trim().ifEmpty { null },
                photos = current.photos,
            ),
        ).also { submission = it }

        _state.update { it.copy(isSubmitting = true, fieldErrors = emptyMap(), error = null) }
        viewModelScope.launch {
            when (val result = reportRepository.submit(attempt)) {
                is ApiResult.Success -> {
                    submission = null
                    cameraPhotos.clear()
                    _state.update { it.copy(isSubmitting = false, isSubmitted = true) }
                }
                is ApiResult.Failure -> _state.update { it.copy(isSubmitting = false, error = result.error) }
            }
        }
    }

    override fun onCleared() {
        cameraPhotos.clear()
    }

    /** Any edit clears that field's error and the general one, and starts a new attempt. */
    private fun edit(field: CreateField, change: (CreateReportUiState) -> CreateReportUiState) {
        submission = null
        _state.update { current -> change(current).copy(fieldErrors = current.fieldErrors - field, error = null) }
    }

    private fun CreateReportUiState.toInput(hasLocation: Boolean) = CreateReportInput(
        categoryId = categoryId,
        title = title,
        description = description,
        address = address,
        photoCount = photos.size,
        hasLocation = hasLocation,
    )

    companion object {
        fun factory(
            reportRepository: ReportRepository,
            locationSource: LocationSource,
            cameraPhotos: CameraPhotoStore,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { CreateReportViewModel(reportRepository, locationSource, cameraPhotos) }
        }
    }
}

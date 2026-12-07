package com.saidtudio.laporfasilitas.ui.report

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.image.CameraPhotoStore
import com.saidtudio.laporfasilitas.data.repository.ResubmitDraft
import com.saidtudio.laporfasilitas.data.repository.ResubmitSource
import com.saidtudio.laporfasilitas.data.repository.ResubmitSubmission
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ResubmitReportViewModel(
    private val reportId: String,
    private val source: ResubmitSource,
    private val cameraPhotos: CameraPhotoStore,
) : ViewModel() {

    private val _state = MutableStateFlow(ResubmitUiState())
    val state: StateFlow<ResubmitUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var initialLoadClaimed = false

    /**
     * The attempt being sent. It remembers which photos are already uploaded and holds the
     * Idempotency-Key, so retrying after a failure never moves the report twice. Any edit drops it.
     */
    private var submission: ResubmitSubmission? = null

    /** True only for the first caller, so a rotation does not start the first load again. */
    fun claimInitialLoad(): Boolean {
        if (initialLoadClaimed) return false
        initialLoadClaimed = true
        return true
    }

    /** Also the way out of a conflict: it drops unsent edits and shows the report as the server has it. */
    fun load() {
        loadJob?.cancel()
        submission = null
        cameraPhotos.clear()
        _state.update { it.copy(isLoading = true, loadError = null) }
        loadJob = viewModelScope.launch { _state.value = loadResubmitState(reportId, source) }
    }

    fun onCategoryChange(id: String) = edit(ResubmitField.CATEGORY) { it.copy(categoryId = id) }

    fun onTitleChange(value: String) = edit(ResubmitField.TITLE) { it.copy(title = value) }

    fun onDescriptionChange(value: String) = edit(ResubmitField.DESCRIPTION) { it.copy(description = value) }

    fun onAddressChange(value: String) = edit(ResubmitField.ADDRESS) { it.copy(address = value) }

    fun onNoteChange(value: String) = edit(ResubmitField.NOTE) { it.copy(note = value) }

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val current = _state.value
        val update = mergePhotos(current.newPhotos, uris, remainingPhotoSlots(current.existingPhotoCount))
        edit(ResubmitField.PHOTOS) {
            it.copy(newPhotos = update.photos, photoNotice = if (update.droppedCount > 0) PhotoNotice.LIMIT_REACHED else null)
        }
    }

    fun removePhoto(uri: Uri) {
        cameraPhotos.delete(uri)
        edit(ResubmitField.PHOTOS) { it.copy(newPhotos = it.newPhotos - uri, photoNotice = null) }
    }

    /** A file for the camera app to write into. Call [discardCameraPhoto] if no photo was taken. */
    fun newCameraPhoto(): Uri = cameraPhotos.newPhoto()

    fun discardCameraPhoto(uri: Uri) = cameraPhotos.delete(uri)

    fun submit() {
        val current = _state.value
        val report = current.report
        val version = report?.version
        if (report == null || version == null || !current.canResubmit) return
        if (current.isSubmitting || current.isSubmitted) return

        val problems = validateResubmit(
            ResubmitInput(
                title = current.title,
                description = current.description,
                address = current.address,
                note = current.note,
                existingPhotoCount = current.existingPhotoCount,
                newPhotoCount = current.newPhotos.size,
            ),
        )
        if (problems.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = problems, error = null) }
            return
        }

        val attempt = submission ?: ResubmitSubmission(
            ResubmitDraft(
                reportId = report.id,
                expectedVersion = version,
                changes = resubmitChanges(
                    original = report,
                    categoryId = current.categoryId,
                    title = current.title,
                    description = current.description,
                    address = current.address,
                    note = current.note,
                ),
                newPhotos = current.newPhotos,
            ),
        ).also { submission = it }

        _state.update { it.copy(isSubmitting = true, fieldErrors = emptyMap(), error = null) }
        viewModelScope.launch {
            when (val result = source.resubmit(attempt)) {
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
    private fun edit(field: ResubmitField, change: (ResubmitUiState) -> ResubmitUiState) {
        submission = null
        _state.update { current -> change(current).copy(fieldErrors = current.fieldErrors - field, error = null) }
    }

    companion object {
        fun factory(
            reportId: String,
            source: ResubmitSource,
            cameraPhotos: CameraPhotoStore,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ResubmitReportViewModel(reportId, source, cameraPhotos) }
        }
    }
}

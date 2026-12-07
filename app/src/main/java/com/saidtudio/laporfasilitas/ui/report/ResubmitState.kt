package com.saidtudio.laporfasilitas.ui.report

import android.net.Uri
import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.api.getOrNull
import com.saidtudio.laporfasilitas.data.model.Category
import com.saidtudio.laporfasilitas.data.model.ModerationStatus
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.repository.ResubmitSource

data class ResubmitUiState(
    val isLoading: Boolean = true,
    /** Set when the report itself could not be loaded. */
    val loadError: ApiError? = null,
    val report: Report? = null,
    /** False when the report is not waiting for a revision (any more), so the form must not be offered. */
    val canResubmit: Boolean = false,
    /** What the moderator asked for, from the status history. */
    val revisionNote: String? = null,
    val categories: List<Category> = emptyList(),
    val categoryId: String? = null,
    val title: String = "",
    val description: String = "",
    val address: String = "",
    /** The author's own note to the moderator. */
    val note: String = "",
    val newPhotos: List<Uri> = emptyList(),
    val photoNotice: PhotoNotice? = null,
    val isSubmitting: Boolean = false,
    val isSubmitted: Boolean = false,
    val fieldErrors: Map<ResubmitField, ResubmitError> = emptyMap(),
    /** A problem that belongs to no single field: network, rate limit, conflict, server. */
    val error: ApiError? = null,
) {
    val existingPhotoCount: Int get() = report?.images?.size ?: 0

    val canAddPhoto: Boolean get() = newPhotos.size < remainingPhotoSlots(existingPhotoCount) && !isSubmitting
}

/**
 * Loads the report with the moderator's note and the categories, and fills the form with what the
 * report says now. The history and the categories are extras: when either fails the form is still
 * offered, just without the note or without the category list.
 */
internal suspend fun loadResubmitState(reportId: String, source: ResubmitSource): ResubmitUiState {
    val report = when (val result = source.detail(reportId)) {
        is ApiResult.Success -> result.value
        is ApiResult.Failure -> return ResubmitUiState(isLoading = false, loadError = result.error)
    }
    val history = source.statusHistory(reportId).getOrNull().orEmpty()
    val categories = source.categories().getOrNull().orEmpty()

    return ResubmitUiState(
        isLoading = false,
        report = report,
        canResubmit = report.moderationStatus == ModerationStatus.NEEDS_REVISION && report.version != null,
        revisionNote = latestRevisionNote(history),
        categories = categories,
        categoryId = report.category?.id,
        title = report.title,
        description = report.description,
        address = report.location.address.orEmpty(),
    )
}

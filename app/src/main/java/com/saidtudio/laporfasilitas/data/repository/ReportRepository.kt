package com.saidtudio.laporfasilitas.data.repository

import com.saidtudio.laporfasilitas.data.api.ApiCaller
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.api.LaporFasilitasApi
import com.saidtudio.laporfasilitas.data.model.Category
import com.saidtudio.laporfasilitas.data.model.CreateReportRequest
import com.saidtudio.laporfasilitas.data.model.CreatedReport
import com.saidtudio.laporfasilitas.data.model.Location
import com.saidtudio.laporfasilitas.data.model.Page
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.ReportImageInput
import com.saidtudio.laporfasilitas.data.model.ResubmitImageInput
import com.saidtudio.laporfasilitas.data.model.ResubmitReportRequest
import com.saidtudio.laporfasilitas.data.model.StatusEvent

class ReportRepository(
    private val api: LaporFasilitasApi,
    private val caller: ApiCaller,
    private val mediaRepository: MediaRepository,
) {
    suspend fun categories(): ApiResult<List<Category>> = caller.call { api.categories().data }

    suspend fun reports(
        categoryId: String? = null,
        resolutionStatus: String? = null,
        query: String? = null,
        sort: String? = null,
        page: Int? = null,
    ): ApiResult<Page<Report>> =
        caller.call { api.reports(categoryId, resolutionStatus, query, sort, page = page) }

    suspend fun nearby(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int? = null,
        page: Int? = null,
    ): ApiResult<Page<Report>> =
        caller.call { api.nearby(latitude, longitude, radiusMeters, page = page) }

    suspend fun mine(page: Int? = null): ApiResult<Page<Report>> =
        caller.call { api.myReports(page = page) }

    suspend fun detail(id: String): ApiResult<Report> = caller.call { api.report(id).data }

    suspend fun statusHistory(id: String): ApiResult<List<StatusEvent>> =
        caller.call { api.statusHistory(id).data }

    /**
     * Uploads the photos that are not uploaded yet, then creates the report. Safe to call again
     * with the same [submission] after any failure.
     */
    suspend fun submit(submission: ReportSubmission): ApiResult<CreatedReport> {
        val draft = submission.draft

        for (uri in draft.photos) {
            if (uri in submission.uploadedMediaIds) continue
            when (val upload = mediaRepository.upload(uri)) {
                is ApiResult.Success -> submission.uploadedMediaIds[uri] = upload.value.mediaFileId
                is ApiResult.Failure -> return upload
            }
        }

        val request = CreateReportRequest(
            categoryId = draft.categoryId,
            title = draft.title,
            description = draft.description,
            location = Location(draft.latitude, draft.longitude, draft.address),
            images = draft.photos.mapIndexed { index, uri ->
                ReportImageInput(
                    mediaFileId = submission.uploadedMediaIds.getValue(uri),
                    displayOrder = index,
                    isPrimary = index == 0,
                )
            },
        )
        return caller.call { api.createReport(submission.idempotencyKey, request).data }
    }

    /**
     * Uploads the added photos that are not uploaded yet, then answers the revision request.
     * Safe to call again with the same [submission] after any failure: the same Idempotency-Key
     * is sent, so the server never moves the report twice.
     */
    suspend fun resubmit(submission: ResubmitSubmission): ApiResult<Report> {
        val draft = submission.draft

        for (uri in draft.newPhotos) {
            if (uri in submission.uploadedMediaIds) continue
            when (val upload = mediaRepository.upload(uri)) {
                is ApiResult.Success -> submission.uploadedMediaIds[uri] = upload.value.mediaFileId
                is ApiResult.Failure -> return upload
            }
        }

        val changes = draft.changes
        val request = ResubmitReportRequest(
            expectedVersion = draft.expectedVersion,
            note = changes.note,
            categoryId = changes.categoryId,
            title = changes.title,
            description = changes.description,
            location = changes.location,
            images = draft.newPhotos
                .map { ResubmitImageInput(submission.uploadedMediaIds.getValue(it)) }
                .takeIf { it.isNotEmpty() },
        )
        return caller.call { api.resubmitReport(draft.reportId, submission.idempotencyKey, request).data }
    }
}

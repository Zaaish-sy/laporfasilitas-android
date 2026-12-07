package com.saidtudio.laporfasilitas.data.repository

import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.model.Category
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.StatusEvent

/** Everything the revision screen needs. An interface so its logic can be tested without a network. */
interface ResubmitSource {
    suspend fun detail(id: String): ApiResult<Report>

    suspend fun statusHistory(id: String): ApiResult<List<StatusEvent>>

    suspend fun categories(): ApiResult<List<Category>>

    suspend fun resubmit(submission: ResubmitSubmission): ApiResult<Report>
}

class RepositoryResubmitSource(private val repository: ReportRepository) : ResubmitSource {

    override suspend fun detail(id: String): ApiResult<Report> = repository.detail(id)

    override suspend fun statusHistory(id: String): ApiResult<List<StatusEvent>> = repository.statusHistory(id)

    override suspend fun categories(): ApiResult<List<Category>> = repository.categories()

    override suspend fun resubmit(submission: ResubmitSubmission): ApiResult<Report> = repository.resubmit(submission)
}

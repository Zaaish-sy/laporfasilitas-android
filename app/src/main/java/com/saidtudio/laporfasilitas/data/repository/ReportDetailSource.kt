package com.saidtudio.laporfasilitas.data.repository

import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.StatusEvent

/** One report and the history of its statuses. An interface so the screen's logic can be tested without a network. */
interface ReportDetailSource {
    suspend fun detail(id: String): ApiResult<Report>

    suspend fun statusHistory(id: String): ApiResult<List<StatusEvent>>
}

class RepositoryReportDetailSource(private val repository: ReportRepository) : ReportDetailSource {

    override suspend fun detail(id: String): ApiResult<Report> = repository.detail(id)

    override suspend fun statusHistory(id: String): ApiResult<List<StatusEvent>> = repository.statusHistory(id)
}

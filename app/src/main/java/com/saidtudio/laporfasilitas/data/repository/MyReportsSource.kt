package com.saidtudio.laporfasilitas.data.repository

import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.model.Page
import com.saidtudio.laporfasilitas.data.model.Report

/** The signed-in user's own reports, newest first. Only the first page is read. */
interface MyReportsSource {
    suspend fun mine(): ApiResult<Page<Report>>
}

class RepositoryMyReportsSource(private val repository: ReportRepository) : MyReportsSource {

    override suspend fun mine(): ApiResult<Page<Report>> = repository.mine()
}

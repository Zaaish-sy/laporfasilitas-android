package com.saidtudio.laporfasilitas.data.repository

import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.model.Page
import com.saidtudio.laporfasilitas.data.model.Report

/** The two ways the report list is filled. Only the first page is read, which is enough for the demo data. */
interface ReportFeed {
    suspend fun nearby(latitude: Double, longitude: Double, radiusMeters: Int): ApiResult<Page<Report>>

    suspend fun published(): ApiResult<Page<Report>>
}

class RepositoryReportFeed(private val repository: ReportRepository) : ReportFeed {

    override suspend fun nearby(latitude: Double, longitude: Double, radiusMeters: Int): ApiResult<Page<Report>> =
        repository.nearby(latitude, longitude, radiusMeters)

    override suspend fun published(): ApiResult<Page<Report>> = repository.reports()
}

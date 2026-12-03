package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.model.Location
import com.saidtudio.laporfasilitas.data.model.Page
import com.saidtudio.laporfasilitas.data.model.PageLinks
import com.saidtudio.laporfasilitas.data.model.PageMeta
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.ResolutionStatus
import com.saidtudio.laporfasilitas.data.repository.MyReportsSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the "my reports" screen shows for each answer the server can give. */
class MyReportsViewModelTest {

    private fun report(id: String) = Report(
        id = id,
        title = "Laporan $id",
        description = "d",
        location = Location(latitude = -1.2379, longitude = 116.8529),
        resolutionStatus = ResolutionStatus.NOT_STARTED,
        createdAt = "2026-12-02T10:51:29.000000Z",
    )

    private fun pageOf(vararg reports: Report): ApiResult<Page<Report>> = ApiResult.Success(
        Page(
            data = reports.toList(),
            links = PageLinks(),
            meta = PageMeta(currentPage = 1, lastPage = 1, perPage = 20, total = reports.size),
        ),
    )

    private class FakeSource(private val result: ApiResult<Page<Report>>) : MyReportsSource {
        var calls = 0
            private set

        override suspend fun mine(): ApiResult<Page<Report>> {
            calls++
            return result
        }
    }

    @Test
    fun `the reports of the author are shown in the order the server sent them`() = runBlocking<Unit> {
        val source = FakeSource(pageOf(report("newer"), report("older")))

        val state = MyReportsViewModel(source).resolve()

        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(listOf("newer", "older"), state.reports.map { it.id })
        assertEquals(1, source.calls)
    }

    @Test
    fun `an author with no reports gets an empty list, not an error`() = runBlocking<Unit> {
        val state = MyReportsViewModel(FakeSource(pageOf())).resolve()

        assertFalse(state.isLoading)
        assertNull(state.error)
        assertTrue(state.reports.isEmpty())
    }

    @Test
    fun `a failed request is an error with no reports`() = runBlocking<Unit> {
        val state = MyReportsViewModel(FakeSource(ApiResult.Failure(ApiError.Network))).resolve()

        assertFalse(state.isLoading)
        assertEquals(ApiError.Network, state.error)
        assertTrue(state.reports.isEmpty())
    }

    @Test
    fun `the initial load is claimed only once`() {
        val viewModel = MyReportsViewModel(FakeSource(pageOf()))

        assertTrue(viewModel.claimInitialLoad())
        assertFalse(viewModel.claimInitialLoad())
    }
}

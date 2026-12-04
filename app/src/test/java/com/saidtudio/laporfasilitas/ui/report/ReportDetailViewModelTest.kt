package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.model.Actor
import com.saidtudio.laporfasilitas.data.model.Location
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.ResolutionStatus
import com.saidtudio.laporfasilitas.data.model.StatusEvent
import com.saidtudio.laporfasilitas.data.model.StatusType
import com.saidtudio.laporfasilitas.data.repository.ReportDetailSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the detail screen shows for each answer the server can give. */
class ReportDetailViewModelTest {

    private val report = Report(
        id = "r1",
        title = "Jalan berlubang",
        description = "Lubang besar.",
        location = Location(latitude = -1.2379, longitude = 116.8529),
        resolutionStatus = ResolutionStatus.NOT_STARTED,
        createdAt = "2026-12-02T10:51:29.000000Z",
    )

    private fun event(id: String, at: String, reason: String? = null) = StatusEvent(
        id = id,
        statusType = StatusType.MODERATION,
        oldStatus = "pending_review",
        newStatus = "rejected",
        reason = reason,
        actor = Actor(id = "admin", name = "Admin"),
        createdAt = at,
    )

    private class FakeSource(
        private val detail: ApiResult<Report>,
        private val history: ApiResult<List<StatusEvent>>,
    ) : ReportDetailSource {
        var detailCalls = 0
            private set
        var historyCalls = 0
            private set
        var lastId: String? = null
            private set

        override suspend fun detail(id: String): ApiResult<Report> {
            detailCalls++
            lastId = id
            return detail
        }

        override suspend fun statusHistory(id: String): ApiResult<List<StatusEvent>> {
            historyCalls++
            return history
        }
    }

    @Test
    fun `the report and its history are shown, oldest event first`() = runBlocking<Unit> {
        val source = FakeSource(
            detail = ApiResult.Success(report),
            history = ApiResult.Success(
                listOf(
                    event("late", "2026-12-03T08:00:00.000000Z", reason = "Lokasi tidak jelas"),
                    event("early", "2026-12-01T08:00:00.000000Z"),
                ),
            ),
        )

        val state = ReportDetailViewModel("r1", source).resolve()

        assertFalse(state.isLoading)
        assertNull(state.error)
        assertNull(state.historyError)
        assertEquals(report, state.report)
        assertEquals(listOf("early", "late"), state.history.map { it.id })
        assertEquals("Lokasi tidak jelas", state.history.last().reason)
    }

    @Test
    fun `the report that was asked for is the one requested`() = runBlocking<Unit> {
        val source = FakeSource(ApiResult.Success(report), ApiResult.Success(emptyList()))

        ReportDetailViewModel("r1", source).resolve()

        assertEquals("r1", source.lastId)
    }

    @Test
    fun `a report with no history is shown with an empty history, not an error`() = runBlocking<Unit> {
        val source = FakeSource(ApiResult.Success(report), ApiResult.Success(emptyList()))

        val state = ReportDetailViewModel("r1", source).resolve()

        assertEquals(report, state.report)
        assertTrue(state.history.isEmpty())
        assertNull(state.historyError)
    }

    @Test
    fun `a failed report is an error and the history is not even asked for`() = runBlocking<Unit> {
        val source = FakeSource(ApiResult.Failure(ApiError.NotFound), ApiResult.Success(emptyList()))

        val state = ReportDetailViewModel("r1", source).resolve()

        assertEquals(ApiError.NotFound, state.error)
        assertNull(state.report)
        assertEquals(0, source.historyCalls)
    }

    @Test
    fun `a failed history does not hide the report`() = runBlocking<Unit> {
        val source = FakeSource(ApiResult.Success(report), ApiResult.Failure(ApiError.Network))

        val state = ReportDetailViewModel("r1", source).resolve()

        assertEquals(report, state.report)
        assertEquals(ApiError.Network, state.historyError)
        assertNull(state.error)
        assertTrue(state.history.isEmpty())
    }

    @Test
    fun `the initial load is claimed only once`() {
        val viewModel = ReportDetailViewModel("r1", FakeSource(ApiResult.Success(report), ApiResult.Success(emptyList())))

        assertTrue(viewModel.claimInitialLoad())
        assertFalse(viewModel.claimInitialLoad())
    }
}

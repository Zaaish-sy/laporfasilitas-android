package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.location.Coordinates
import com.saidtudio.laporfasilitas.data.location.LocationAccuracy
import com.saidtudio.laporfasilitas.data.location.LocationConfig
import com.saidtudio.laporfasilitas.data.location.LocationSource
import com.saidtudio.laporfasilitas.data.model.Location
import com.saidtudio.laporfasilitas.data.model.Page
import com.saidtudio.laporfasilitas.data.model.PageLinks
import com.saidtudio.laporfasilitas.data.model.PageMeta
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.ResolutionStatus
import com.saidtudio.laporfasilitas.data.repository.ReportFeed
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The fallback rules of the report list, checked without a phone, a network, or Play services. */
class ReportListViewModelTest {

    private val here = Coordinates(latitude = -1.2379, longitude = 116.8529)
    private val nearbyReport = report("near")
    private val publishedReport = report("published")

    @Test
    fun `without permission the list falls back to all published reports and never asks for the position`() = runBlocking<Unit> {
        val location = FakeLocation(here)
        val feed = FakeFeed(nearby = pageOf(nearbyReport), published = pageOf(publishedReport))

        val state = ReportListViewModel(feed, location).resolve(locationGranted = false)

        assertEquals(FallbackReason.PERMISSION_DENIED, state.fallback)
        assertEquals(listOf("published"), state.reports.map { it.id })
        assertEquals(0, location.calls)
        assertEquals(0, feed.nearbyCalls)
    }

    @Test
    fun `an unreadable position falls back to all published reports`() = runBlocking<Unit> {
        val feed = FakeFeed(nearby = pageOf(nearbyReport), published = pageOf(publishedReport))

        val state = ReportListViewModel(feed, FakeLocation(null)).resolve(locationGranted = true)

        assertEquals(FallbackReason.LOCATION_UNAVAILABLE, state.fallback)
        assertEquals(listOf("published"), state.reports.map { it.id })
        assertEquals(0, feed.nearbyCalls)
    }

    @Test
    fun `nearby results are shown as they are, from the right position and radius`() = runBlocking<Unit> {
        val feed = FakeFeed(nearby = pageOf(nearbyReport), published = pageOf(publishedReport))

        val state = ReportListViewModel(feed, FakeLocation(here)).resolve(locationGranted = true)

        assertNull(state.fallback)
        assertNull(state.error)
        assertFalse(state.isLoading)
        assertEquals(listOf("near"), state.reports.map { it.id })
        assertEquals(here, feed.lastPosition)
        assertEquals(LocationConfig.NEARBY_RADIUS_METERS, feed.lastRadius)
        assertEquals(0, feed.publishedCalls)
    }

    @Test
    fun `an empty nearby result falls back to all published reports`() = runBlocking<Unit> {
        val feed = FakeFeed(nearby = pageOf(), published = pageOf(publishedReport))

        val state = ReportListViewModel(feed, FakeLocation(here)).resolve(locationGranted = true)

        assertEquals(FallbackReason.NOTHING_NEARBY, state.fallback)
        assertEquals(listOf("published"), state.reports.map { it.id })
    }

    @Test
    fun `a failed nearby request is an error and does not fall back`() = runBlocking<Unit> {
        val feed = FakeFeed(nearby = ApiResult.Failure(ApiError.Network), published = pageOf(publishedReport))

        val state = ReportListViewModel(feed, FakeLocation(here)).resolve(locationGranted = true)

        assertEquals(ApiError.Network, state.error)
        assertNull(state.fallback)
        assertTrue(state.reports.isEmpty())
        assertEquals(0, feed.publishedCalls)
    }

    @Test
    fun `a failed fallback request is an error`() = runBlocking<Unit> {
        val feed = FakeFeed(nearby = pageOf(), published = ApiResult.Failure(ApiError.Server(httpStatus = 500)))

        val state = ReportListViewModel(feed, FakeLocation(here)).resolve(locationGranted = true)

        assertEquals(ApiError.Server(httpStatus = 500), state.error)
        assertNull(state.fallback)
    }

    @Test
    fun `a finished nearby result is flagged as a nearby list`() = runBlocking<Unit> {
        val feed = FakeFeed(nearby = pageOf(nearbyReport), published = pageOf(publishedReport))

        val state = ReportListViewModel(feed, FakeLocation(here)).resolve(locationGranted = true)

        assertTrue(state.isNearbyList)
    }

    @Test
    fun `a fallback list is not flagged as a nearby list`() = runBlocking<Unit> {
        val feed = FakeFeed(nearby = pageOf(), published = pageOf(publishedReport))
        val viewModel = ReportListViewModel(feed, FakeLocation(here))

        assertFalse(viewModel.resolve(locationGranted = true).isNearbyList)
        assertFalse(viewModel.resolve(locationGranted = false).isNearbyList)
    }

    @Test
    fun `an error or a list still loading is not flagged as a nearby list`() = runBlocking<Unit> {
        val failing = FakeFeed(nearby = ApiResult.Failure(ApiError.Network), published = pageOf(publishedReport))

        assertFalse(ReportListViewModel(failing, FakeLocation(here)).resolve(locationGranted = true).isNearbyList)
        assertFalse(ReportListUiState().isNearbyList)
    }

    @Test
    fun `the initial load is claimed only once`() {
        val viewModel = ReportListViewModel(FakeFeed(pageOf(), pageOf()), FakeLocation(here))

        assertTrue(viewModel.claimInitialLoad())
        assertFalse(viewModel.claimInitialLoad())
    }

    private fun report(id: String) = Report(
        id = id,
        title = "Laporan $id",
        description = "d",
        location = Location(latitude = -1.2379, longitude = 116.8529),
        resolutionStatus = ResolutionStatus.AWAITING_ACTION,
        createdAt = "2026-11-19T01:35:17.000000Z",
    )

    private fun pageOf(vararg reports: Report): ApiResult<Page<Report>> = ApiResult.Success(
        Page(
            data = reports.toList(),
            links = PageLinks(),
            meta = PageMeta(currentPage = 1, lastPage = 1, perPage = 20, total = reports.size),
        ),
    )

    private class FakeLocation(private val position: Coordinates?) : LocationSource {
        var calls = 0
            private set

        override suspend fun currentLocation(accuracy: LocationAccuracy): Coordinates? {
            calls++
            return position
        }
    }

    private class FakeFeed(
        private val nearby: ApiResult<Page<Report>>,
        private val published: ApiResult<Page<Report>>,
    ) : ReportFeed {
        var nearbyCalls = 0
            private set
        var publishedCalls = 0
            private set
        var lastPosition: Coordinates? = null
            private set
        var lastRadius: Int? = null
            private set

        override suspend fun nearby(latitude: Double, longitude: Double, radiusMeters: Int): ApiResult<Page<Report>> {
            nearbyCalls++
            lastPosition = Coordinates(latitude, longitude)
            lastRadius = radiusMeters
            return nearby
        }

        override suspend fun published(): ApiResult<Page<Report>> {
            publishedCalls++
            return published
        }
    }
}

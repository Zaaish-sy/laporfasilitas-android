package com.saidtudio.laporfasilitas.ui.map

import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.location.Coordinates
import com.saidtudio.laporfasilitas.data.location.LocationAccuracy
import com.saidtudio.laporfasilitas.data.location.LocationSource
import com.saidtudio.laporfasilitas.data.model.Category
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

/** The map's data rules, checked without a phone, a network, or the map library. */
class MapViewModelTest {

    private val road = Category(id = "c1", name = "Jalan", slug = "jalan")
    private val light = Category(id = "c2", name = "Lampu", slug = "lampu")
    private val here = Coordinates(latitude = -0.5022, longitude = 117.1536)

    private val reports = listOf(
        report("a", road, ResolutionStatus.AWAITING_ACTION),
        report("b", light, ResolutionStatus.RESOLVED),
        report("c", road, ResolutionStatus.RESOLVED),
    )

    private fun loaded(location: Coordinates? = null): MapViewModel = MapViewModel(
        FakeFeed(pageOf(*reports.toTypedArray())),
        FakeLocation(location),
    ).also { runBlocking { it.loadReports() } }

    @Test
    fun `loaded reports are all visible and loading is over`() {
        val state = loaded().state.value

        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(listOf("a", "b", "c"), state.visible.map { it.id })
    }

    @Test
    fun `a failed load is an error and keeps the screen out of loading`() = runBlocking<Unit> {
        val viewModel = MapViewModel(FakeFeed(ApiResult.Failure(ApiError.Network)), FakeLocation(here))

        viewModel.loadReports()

        assertEquals(ApiError.Network, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.visible.isEmpty())
    }

    @Test
    fun `the category filter narrows the visible reports`() {
        val viewModel = loaded()

        viewModel.selectCategory("c1")

        assertEquals(listOf("a", "c"), viewModel.state.value.visible.map { it.id })
    }

    @Test
    fun `the status filter narrows the visible reports`() {
        val viewModel = loaded()

        viewModel.selectStatus(ResolutionStatus.RESOLVED)

        assertEquals(listOf("b", "c"), viewModel.state.value.visible.map { it.id })
    }

    @Test
    fun `both filters apply together and clearing them shows everything again`() {
        val viewModel = loaded()

        viewModel.selectCategory("c1")
        viewModel.selectStatus(ResolutionStatus.RESOLVED)
        assertEquals(listOf("c"), viewModel.state.value.visible.map { it.id })

        viewModel.selectCategory(null)
        viewModel.selectStatus(null)
        assertEquals(3, viewModel.state.value.visible.size)
    }

    @Test
    fun `filter choices come from the loaded reports, each once`() {
        val state = loaded().state.value

        assertEquals(listOf("Jalan", "Lampu"), state.categories.map { it.name })
        assertEquals(
            listOf(ResolutionStatus.AWAITING_ACTION, ResolutionStatus.RESOLVED),
            state.statuses,
        )
    }

    @Test
    fun `an unknown status is offered after the known ones instead of being dropped`() = runBlocking<Unit> {
        val viewModel = MapViewModel(
            FakeFeed(pageOf(report("x", road, "brand_new"), report("y", road, ResolutionStatus.RESOLVED))),
            FakeLocation(null),
        )

        viewModel.loadReports()

        assertEquals(listOf(ResolutionStatus.RESOLVED, "brand_new"), viewModel.state.value.statuses)
    }

    @Test
    fun `selecting a report exposes it and clearing removes it`() {
        val viewModel = loaded()

        viewModel.select("b")
        assertEquals("b", viewModel.state.value.selected?.id)

        viewModel.clearSelection()
        assertNull(viewModel.state.value.selected)
    }

    @Test
    fun `a filter that hides the selected report also hides its summary`() {
        val viewModel = loaded()
        viewModel.select("b")

        viewModel.selectCategory("c1")

        assertNull(viewModel.state.value.selected)
    }

    @Test
    fun `reloading keeps the chosen filters`() = runBlocking<Unit> {
        val viewModel = loaded()
        viewModel.selectCategory("c1")

        viewModel.loadReports()

        assertEquals("c1", viewModel.state.value.categoryId)
        assertEquals(listOf("a", "c"), viewModel.state.value.visible.map { it.id })
    }

    @Test
    fun `the user's position is stored when it can be read`() = runBlocking<Unit> {
        val viewModel = loaded(location = here)

        viewModel.loadUserLocation()

        assertEquals(here, viewModel.state.value.userLocation)
    }

    @Test
    fun `an unreadable position leaves the user's dot out`() = runBlocking<Unit> {
        val viewModel = loaded(location = null)

        viewModel.loadUserLocation()

        assertNull(viewModel.state.value.userLocation)
    }

    @Test
    fun `the initial load is claimed only once`() {
        val viewModel = loaded()

        assertTrue(viewModel.claimInitialLoad())
        assertFalse(viewModel.claimInitialLoad())
    }

    private fun report(id: String, category: Category, status: String) = Report(
        id = id,
        category = category,
        title = "Laporan $id",
        description = "d",
        location = Location(latitude = -0.5, longitude = 117.1),
        resolutionStatus = status,
        createdAt = "2026-11-19T01:35:17.000000Z",
    )

    private fun pageOf(vararg items: Report): ApiResult<Page<Report>> = ApiResult.Success(
        Page(
            data = items.toList(),
            links = PageLinks(),
            meta = PageMeta(currentPage = 1, lastPage = 1, perPage = 20, total = items.size),
        ),
    )

    private class FakeLocation(private val position: Coordinates?) : LocationSource {
        override suspend fun currentLocation(accuracy: LocationAccuracy): Coordinates? = position
    }

    private class FakeFeed(private val published: ApiResult<Page<Report>>) : ReportFeed {
        override suspend fun nearby(latitude: Double, longitude: Double, radiusMeters: Int): ApiResult<Page<Report>> =
            error("The map does not use the nearby endpoint")

        override suspend fun published(): ApiResult<Page<Report>> = published
    }
}

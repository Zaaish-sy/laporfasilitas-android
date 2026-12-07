package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.model.Actor
import com.saidtudio.laporfasilitas.data.model.Category
import com.saidtudio.laporfasilitas.data.model.Location
import com.saidtudio.laporfasilitas.data.model.ModerationStatus
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.ReportImage
import com.saidtudio.laporfasilitas.data.model.ResolutionStatus
import com.saidtudio.laporfasilitas.data.model.StatusEvent
import com.saidtudio.laporfasilitas.data.model.StatusType
import com.saidtudio.laporfasilitas.data.repository.ResubmitSource
import com.saidtudio.laporfasilitas.data.repository.ResubmitSubmission
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the revision screen starts from, for each answer the server can give. */
class ResubmitReportStateTest {

    private val category = Category(id = "c1", name = "Jalan", slug = "jalan")

    private val report = Report(
        id = "r1",
        category = category,
        title = "Uji 1",
        description = "Lubang besar.",
        location = Location(latitude = -0.5022, longitude = 117.1537, address = "Depan toko"),
        moderationStatus = ModerationStatus.NEEDS_REVISION,
        publicationStatus = "unpublished",
        version = 2,
        resolutionStatus = ResolutionStatus.NOT_STARTED,
        createdAt = "2026-12-02T10:51:29.000000Z",
    )

    private val revisionEvent = StatusEvent(
        id = "e1",
        statusType = StatusType.MODERATION,
        oldStatus = "pending_review",
        newStatus = "needs_revision",
        reason = "Mohon tambahkan foto dari sudut lain.",
        actor = Actor(id = "admin", name = "Admin"),
        createdAt = "2026-12-05T15:39:28.000000Z",
    )

    private class FakeSource(
        private val detail: ApiResult<Report>,
        private val history: ApiResult<List<StatusEvent>>,
        private val categories: ApiResult<List<Category>>,
    ) : ResubmitSource {
        var historyCalls = 0
            private set

        override suspend fun detail(id: String) = detail

        override suspend fun statusHistory(id: String): ApiResult<List<StatusEvent>> {
            historyCalls++
            return history
        }

        override suspend fun categories() = categories

        override suspend fun resubmit(submission: ResubmitSubmission): ApiResult<Report> =
            error("Loading the form never sends anything")
    }

    @Test
    fun `the form starts filled with the report and shows the moderators note`() = runBlocking<Unit> {
        val source = FakeSource(
            ApiResult.Success(report),
            ApiResult.Success(listOf(revisionEvent)),
            ApiResult.Success(listOf(category)),
        )

        val state = loadResubmitState("r1", source)

        assertFalse(state.isLoading)
        assertTrue(state.canResubmit)
        assertEquals("Mohon tambahkan foto dari sudut lain.", state.revisionNote)
        assertEquals("c1", state.categoryId)
        assertEquals("Uji 1", state.title)
        assertEquals("Lubang besar.", state.description)
        assertEquals("Depan toko", state.address)
        assertEquals("", state.note)
        assertTrue(state.newPhotos.isEmpty())
        assertEquals(listOf(category), state.categories)
    }

    @Test
    fun `a report that is not waiting for revision cannot be resubmitted`() = runBlocking<Unit> {
        for (status in listOf(ModerationStatus.PENDING_REVIEW, ModerationStatus.APPROVED, ModerationStatus.REJECTED, null)) {
            val source = FakeSource(
                ApiResult.Success(report.copy(moderationStatus = status)),
                ApiResult.Success(emptyList()),
                ApiResult.Success(emptyList()),
            )

            assertFalse("status $status", loadResubmitState("r1", source).canResubmit)
        }
    }

    @Test
    fun `without a version the report cannot be resubmitted`() = runBlocking<Unit> {
        val source = FakeSource(
            ApiResult.Success(report.copy(version = null)),
            ApiResult.Success(emptyList()),
            ApiResult.Success(emptyList()),
        )

        assertFalse(loadResubmitState("r1", source).canResubmit)
    }

    @Test
    fun `a failed report is an error and nothing else is asked for`() = runBlocking<Unit> {
        val source = FakeSource(
            ApiResult.Failure(ApiError.NotFound),
            ApiResult.Success(emptyList()),
            ApiResult.Success(emptyList()),
        )

        val state = loadResubmitState("r1", source)

        assertEquals(ApiError.NotFound, state.loadError)
        assertNull(state.report)
        assertFalse(state.canResubmit)
        assertEquals(0, source.historyCalls)
    }

    @Test
    fun `a failed history or category list does not block the form`() = runBlocking<Unit> {
        val source = FakeSource(
            ApiResult.Success(report),
            ApiResult.Failure(ApiError.Network),
            ApiResult.Failure(ApiError.Network),
        )

        val state = loadResubmitState("r1", source)

        assertTrue(state.canResubmit)
        assertNull(state.loadError)
        assertNull(state.revisionNote)
        assertTrue(state.categories.isEmpty())
        assertEquals("c1", state.categoryId)
    }

    @Test
    fun `photos can be added only while the report has room`() {
        fun photos(count: Int) = List(count) { ReportImage(id = "i$it", url = "u$it", isPrimary = it == 0, displayOrder = it) }

        val one = ResubmitUiState(isLoading = false, report = report.copy(images = photos(1)))
        assertEquals(1, one.existingPhotoCount)
        assertTrue(one.canAddPhoto)

        val full = ResubmitUiState(isLoading = false, report = report.copy(images = photos(5)))
        assertEquals(5, full.existingPhotoCount)
        assertFalse(full.canAddPhoto)

        val busy = one.copy(isSubmitting = true)
        assertFalse(busy.canAddPhoto)
    }
}

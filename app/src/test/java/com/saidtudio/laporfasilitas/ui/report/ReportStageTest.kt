package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.model.ModerationStatus
import com.saidtudio.laporfasilitas.data.model.PublicationStatus
import org.junit.Assert.assertEquals
import org.junit.Test

/** How a report's two server statuses become the one stage its author sees. */
class ReportStageTest {

    @Test
    fun `a report waiting for review is pending whatever its publication says`() {
        assertEquals(
            ReportStage.PENDING_REVIEW,
            reportStage(ModerationStatus.PENDING_REVIEW, PublicationStatus.UNPUBLISHED),
        )
    }

    @Test
    fun `a report that needs changes or was rejected keeps that stage`() {
        assertEquals(ReportStage.NEEDS_REVISION, reportStage(ModerationStatus.NEEDS_REVISION, PublicationStatus.UNPUBLISHED))
        assertEquals(ReportStage.REJECTED, reportStage(ModerationStatus.REJECTED, PublicationStatus.UNPUBLISHED))
    }

    @Test
    fun `an approved report takes its stage from its publication`() {
        assertEquals(ReportStage.PUBLISHED, reportStage(ModerationStatus.APPROVED, PublicationStatus.PUBLISHED))
        assertEquals(ReportStage.HIDDEN, reportStage(ModerationStatus.APPROVED, PublicationStatus.HIDDEN))
        assertEquals(ReportStage.ARCHIVED, reportStage(ModerationStatus.APPROVED, PublicationStatus.ARCHIVED))
    }

    @Test
    fun `an approved report that is not published is not guessed at`() {
        assertEquals(ReportStage.UNKNOWN, reportStage(ModerationStatus.APPROVED, PublicationStatus.UNPUBLISHED))
        assertEquals(ReportStage.UNKNOWN, reportStage(ModerationStatus.APPROVED, null))
    }

    @Test
    fun `missing statuses mean the stage is unknown`() {
        assertEquals(ReportStage.UNKNOWN, reportStage(null, null))
        assertEquals(ReportStage.UNKNOWN, reportStage(null, PublicationStatus.PUBLISHED))
    }

    @Test
    fun `a status the app does not know yet is unknown, not a crash`() {
        assertEquals(ReportStage.UNKNOWN, reportStage("escalated", PublicationStatus.PUBLISHED))
        assertEquals(ReportStage.UNKNOWN, reportStage(ModerationStatus.APPROVED, "scheduled"))
    }
}

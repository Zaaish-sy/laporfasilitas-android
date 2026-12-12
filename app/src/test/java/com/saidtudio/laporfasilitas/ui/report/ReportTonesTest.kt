package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.model.ResolutionStatus
import com.saidtudio.laporfasilitas.ui.common.StatusTone
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which badge tone each stage and repair status gets. */
class ReportTonesTest {

    @Test
    fun `each stage has its own tone and a published report is teal`() {
        assertEquals(StatusTone.Pending, ReportStage.PENDING_REVIEW.tone())
        assertEquals(StatusTone.Revision, ReportStage.NEEDS_REVISION.tone())
        assertEquals(StatusTone.Negative, ReportStage.REJECTED.tone())
        assertEquals(StatusTone.Published, ReportStage.PUBLISHED.tone())
    }

    @Test
    fun `a hidden, archived or unknown report is neutral`() {
        assertEquals(StatusTone.Neutral, ReportStage.HIDDEN.tone())
        assertEquals(StatusTone.Neutral, ReportStage.ARCHIVED.tone())
        assertEquals(StatusTone.Neutral, ReportStage.UNKNOWN.tone())
    }

    @Test
    fun `repair statuses map to their tones and an unknown one is neutral`() {
        assertEquals(StatusTone.Neutral, resolutionTone(ResolutionStatus.NOT_STARTED))
        assertEquals(StatusTone.Pending, resolutionTone(ResolutionStatus.AWAITING_ACTION))
        assertEquals(StatusTone.Info, resolutionTone(ResolutionStatus.IN_PROGRESS))
        assertEquals(StatusTone.Pending, resolutionTone(ResolutionStatus.AWAITING_CONFIRMATION))
        assertEquals(StatusTone.Positive, resolutionTone(ResolutionStatus.RESOLVED))
        assertEquals(StatusTone.Revision, resolutionTone(ResolutionStatus.REOPENED))
        assertEquals(StatusTone.Neutral, resolutionTone("status_from_the_future"))
    }
}

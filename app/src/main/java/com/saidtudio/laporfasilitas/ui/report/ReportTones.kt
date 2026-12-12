package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.model.ResolutionStatus
import com.saidtudio.laporfasilitas.ui.common.StatusTone

/** The tone a stage badge takes. A published report is teal whatever its repair status says. */
fun ReportStage.tone(): StatusTone = when (this) {
    ReportStage.PENDING_REVIEW -> StatusTone.Pending
    ReportStage.NEEDS_REVISION -> StatusTone.Revision
    ReportStage.REJECTED -> StatusTone.Negative
    ReportStage.PUBLISHED -> StatusTone.Published
    ReportStage.HIDDEN, ReportStage.ARCHIVED, ReportStage.UNKNOWN -> StatusTone.Neutral
}

/** The tone of a repair status. A status the server adds later is shown neutral instead of failing. */
fun resolutionTone(status: String): StatusTone = when (status) {
    ResolutionStatus.AWAITING_ACTION, ResolutionStatus.AWAITING_CONFIRMATION -> StatusTone.Pending
    ResolutionStatus.IN_PROGRESS -> StatusTone.Info
    ResolutionStatus.RESOLVED -> StatusTone.Positive
    ResolutionStatus.REOPENED -> StatusTone.Revision
    else -> StatusTone.Neutral
}

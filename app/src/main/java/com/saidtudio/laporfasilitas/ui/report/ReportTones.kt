package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.model.ModerationStatus
import com.saidtudio.laporfasilitas.data.model.PublicationStatus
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

/** The tone of a moderation decision. */
fun moderationTone(status: String): StatusTone = when (status) {
    ModerationStatus.PENDING_REVIEW -> StatusTone.Pending
    ModerationStatus.NEEDS_REVISION -> StatusTone.Revision
    ModerationStatus.APPROVED -> StatusTone.Positive
    ModerationStatus.REJECTED -> StatusTone.Negative
    else -> StatusTone.Neutral
}

/** Only a report that is on the public list stands out; one that is off it, for any reason, stays neutral. */
fun publicationTone(status: String): StatusTone =
    if (status == PublicationStatus.PUBLISHED) StatusTone.Published else StatusTone.Neutral

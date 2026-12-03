package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.model.ModerationStatus
import com.saidtudio.laporfasilitas.data.model.PublicationStatus

/**
 * Where a report stands, in the terms its author cares about. The API keeps moderation and
 * publication apart; the author only needs to know if it is waiting, needs changes, was turned
 * down, or is live.
 */
enum class ReportStage { PENDING_REVIEW, NEEDS_REVISION, REJECTED, PUBLISHED, HIDDEN, ARCHIVED, UNKNOWN }

/**
 * Both statuses are sent to the report's author only, so a missing or new value means we do not
 * know the stage, and the screen says so instead of guessing.
 */
internal fun reportStage(moderationStatus: String?, publicationStatus: String?): ReportStage =
    when (moderationStatus) {
        ModerationStatus.PENDING_REVIEW -> ReportStage.PENDING_REVIEW
        ModerationStatus.NEEDS_REVISION -> ReportStage.NEEDS_REVISION
        ModerationStatus.REJECTED -> ReportStage.REJECTED
        ModerationStatus.APPROVED -> when (publicationStatus) {
            PublicationStatus.PUBLISHED -> ReportStage.PUBLISHED
            PublicationStatus.HIDDEN -> ReportStage.HIDDEN
            PublicationStatus.ARCHIVED -> ReportStage.ARCHIVED
            else -> ReportStage.UNKNOWN
        }
        else -> ReportStage.UNKNOWN
    }

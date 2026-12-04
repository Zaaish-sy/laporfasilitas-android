package com.saidtudio.laporfasilitas.ui.report

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.location.LocationConfig
import com.saidtudio.laporfasilitas.data.model.ModerationStatus
import com.saidtudio.laporfasilitas.data.model.PublicationStatus
import com.saidtudio.laporfasilitas.data.model.ResolutionStatus
import com.saidtudio.laporfasilitas.data.model.StatusType

/** The server may add statuses later; an unknown one is shown as sent instead of crashing or hiding. */
@Composable
fun resolutionStatusLabel(status: String): String {
    val label: Int? = when (status) {
        ResolutionStatus.NOT_STARTED -> R.string.resolution_not_started
        ResolutionStatus.AWAITING_ACTION -> R.string.resolution_awaiting_action
        ResolutionStatus.IN_PROGRESS -> R.string.resolution_in_progress
        ResolutionStatus.AWAITING_CONFIRMATION -> R.string.resolution_awaiting_confirmation
        ResolutionStatus.RESOLVED -> R.string.resolution_resolved
        ResolutionStatus.REOPENED -> R.string.resolution_reopened
        else -> null
    }
    return if (label != null) stringResource(label) else status
}

@Composable
fun formatDistance(meters: Int): String =
    if (meters < LocationConfig.METERS_PER_KILOMETER) {
        stringResource(R.string.distance_meters, meters)
    } else {
        stringResource(R.string.distance_kilometers, meters / LocationConfig.METERS_PER_KILOMETER.toDouble())
    }

/** The stage of a report in the author's terms. A published report also says how its repair stands. */
@Composable
fun stageLabel(stage: ReportStage, resolutionStatus: String): String = when (stage) {
    ReportStage.PENDING_REVIEW -> stringResource(R.string.stage_pending_review)
    ReportStage.NEEDS_REVISION -> stringResource(R.string.stage_needs_revision)
    ReportStage.REJECTED -> stringResource(R.string.stage_rejected)
    ReportStage.PUBLISHED ->
        stringResource(R.string.stage_published_with_resolution, resolutionStatusLabel(resolutionStatus))
    ReportStage.HIDDEN -> stringResource(R.string.stage_hidden)
    ReportStage.ARCHIVED -> stringResource(R.string.stage_archived)
    ReportStage.UNKNOWN -> stringResource(R.string.stage_unknown)
}

@Composable
fun statusTypeLabel(statusType: String): String {
    val label: Int? = when (statusType) {
        StatusType.MODERATION -> R.string.status_type_moderation
        StatusType.PUBLICATION -> R.string.status_type_publication
        StatusType.RESOLUTION -> R.string.status_type_resolution
        else -> null
    }
    return if (label != null) stringResource(label) else statusType
}

/** One status value as the history shows it. Like the other labels, an unknown value is shown as sent. */
@Composable
fun statusLabel(statusType: String, status: String): String {
    val label: Int? = when (statusType) {
        StatusType.MODERATION -> when (status) {
            ModerationStatus.PENDING_REVIEW -> R.string.moderation_pending_review
            ModerationStatus.NEEDS_REVISION -> R.string.moderation_needs_revision
            ModerationStatus.APPROVED -> R.string.moderation_approved
            ModerationStatus.REJECTED -> R.string.moderation_rejected
            else -> null
        }
        StatusType.PUBLICATION -> when (status) {
            PublicationStatus.UNPUBLISHED -> R.string.publication_unpublished
            PublicationStatus.PUBLISHED -> R.string.publication_published
            PublicationStatus.HIDDEN -> R.string.publication_hidden
            PublicationStatus.ARCHIVED -> R.string.publication_archived
            else -> null
        }
        StatusType.RESOLUTION -> return resolutionStatusLabel(status)
        else -> null
    }
    return if (label != null) stringResource(label) else status
}

/** Timestamps from the API are ISO 8601, so the date is the first ten characters (2026-12-02). */
private const val ISO_DATE_LENGTH = 10

fun isoDate(timestamp: String): String = timestamp.take(ISO_DATE_LENGTH)

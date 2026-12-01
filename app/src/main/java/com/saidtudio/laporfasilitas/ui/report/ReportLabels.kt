package com.saidtudio.laporfasilitas.ui.report

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.location.LocationConfig
import com.saidtudio.laporfasilitas.data.model.ResolutionStatus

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

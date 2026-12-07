package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.api.ApiConfig
import com.saidtudio.laporfasilitas.data.model.Location
import com.saidtudio.laporfasilitas.data.model.ModerationStatus
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.StatusEvent
import com.saidtudio.laporfasilitas.data.model.StatusType
import com.saidtudio.laporfasilitas.data.repository.ResubmitChanges

/** Limits of the API's resubmission rules. Title, description and address share [ReportRules]. */
object ResubmitRules {
    const val MAX_NOTE_LENGTH = 2000
}

enum class ResubmitField { CATEGORY, TITLE, DESCRIPTION, ADDRESS, NOTE, PHOTOS }

/** Each problem belongs to one field. The screen turns it into Indonesian text. */
enum class ResubmitError(val field: ResubmitField) {
    TITLE_REQUIRED(ResubmitField.TITLE),
    TITLE_TOO_LONG(ResubmitField.TITLE),
    DESCRIPTION_REQUIRED(ResubmitField.DESCRIPTION),
    DESCRIPTION_TOO_LONG(ResubmitField.DESCRIPTION),
    ADDRESS_TOO_LONG(ResubmitField.ADDRESS),
    NOTE_TOO_LONG(ResubmitField.NOTE),
    TOO_MANY_PHOTOS(ResubmitField.PHOTOS),
}

/** What the rules need to know, without the photos themselves: only how many there are. */
data class ResubmitInput(
    val title: String,
    val description: String,
    val address: String,
    val note: String,
    val existingPhotoCount: Int,
    val newPhotoCount: Int,
)

/** Checks done before any request, because resubmitting is limited to a few an hour. */
internal fun validateResubmit(input: ResubmitInput): Map<ResubmitField, ResubmitError> = buildMap {
    val title = input.title.trim()
    if (title.isEmpty()) {
        put(ResubmitField.TITLE, ResubmitError.TITLE_REQUIRED)
    } else if (title.length > ReportRules.MAX_TITLE_LENGTH) {
        put(ResubmitField.TITLE, ResubmitError.TITLE_TOO_LONG)
    }

    val description = input.description.trim()
    if (description.isEmpty()) {
        put(ResubmitField.DESCRIPTION, ResubmitError.DESCRIPTION_REQUIRED)
    } else if (description.length > ReportRules.MAX_DESCRIPTION_LENGTH) {
        put(ResubmitField.DESCRIPTION, ResubmitError.DESCRIPTION_TOO_LONG)
    }

    if (input.address.trim().length > ReportRules.MAX_ADDRESS_LENGTH) {
        put(ResubmitField.ADDRESS, ResubmitError.ADDRESS_TOO_LONG)
    }
    if (input.note.trim().length > ResubmitRules.MAX_NOTE_LENGTH) {
        put(ResubmitField.NOTE, ResubmitError.NOTE_TOO_LONG)
    }
    if (input.existingPhotoCount + input.newPhotoCount > ApiConfig.MAX_PHOTOS_PER_REPORT) {
        put(ResubmitField.PHOTOS, ResubmitError.TOO_MANY_PHOTOS)
    }
}

/** How many more photos the report can take: photos can only be added, never removed. */
internal fun remainingPhotoSlots(existingPhotoCount: Int): Int =
    (ApiConfig.MAX_PHOTOS_PER_REPORT - existingPhotoCount).coerceAtLeast(0)

/**
 * Only what differs from the stored report. The place is never re-read from GPS: the author may
 * be somewhere else now, and the spot of the damage has not moved. The address is the only part
 * of the location they can edit, so a changed address is sent with the original coordinates.
 */
internal fun resubmitChanges(
    original: Report,
    categoryId: String?,
    title: String,
    description: String,
    address: String,
    note: String,
): ResubmitChanges {
    val newAddress = address.trim().ifEmpty { null }
    val oldAddress = original.location.address?.trim()?.ifEmpty { null }
    return ResubmitChanges(
        categoryId = categoryId?.takeIf { it != original.category?.id },
        title = title.trim().takeIf { it != original.title },
        description = description.trim().takeIf { it != original.description },
        location = if (newAddress != oldAddress) {
            Location(original.location.latitude, original.location.longitude, newAddress)
        } else {
            null
        },
        note = note.trim().ifEmpty { null },
    )
}

/**
 * Why the moderator sent the report back: the reason of the most recent move to "needs revision".
 * Older revision rounds are ignored, and a blank reason counts as none.
 */
internal fun latestRevisionNote(history: List<StatusEvent>): String? =
    history
        .filter { it.statusType == StatusType.MODERATION && it.newStatus == ModerationStatus.NEEDS_REVISION }
        .maxByOrNull { it.createdAt }
        ?.reason
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

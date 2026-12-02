package com.saidtudio.laporfasilitas.ui.report

/** Limits of the API's create-report rules, in one place. */
object ReportRules {
    const val MAX_TITLE_LENGTH = 140
    const val MAX_DESCRIPTION_LENGTH = 3000
    const val MAX_ADDRESS_LENGTH = 1000
}

enum class CreateField { CATEGORY, TITLE, DESCRIPTION, ADDRESS, PHOTOS, LOCATION }

/** Each problem belongs to one field. The screen turns it into Indonesian text. */
enum class CreateError(val field: CreateField) {
    CATEGORY_REQUIRED(CreateField.CATEGORY),
    TITLE_REQUIRED(CreateField.TITLE),
    TITLE_TOO_LONG(CreateField.TITLE),
    DESCRIPTION_REQUIRED(CreateField.DESCRIPTION),
    DESCRIPTION_TOO_LONG(CreateField.DESCRIPTION),
    ADDRESS_TOO_LONG(CreateField.ADDRESS),
    PHOTO_REQUIRED(CreateField.PHOTOS),
    LOCATION_REQUIRED(CreateField.LOCATION),
}

/** What the rules need to know, without the photos themselves: only how many there are. */
data class CreateReportInput(
    val categoryId: String?,
    val title: String,
    val description: String,
    val address: String,
    val photoCount: Int,
    val hasLocation: Boolean,
)

/** Checks done before any request, because creating a report is limited to 5 an hour. */
internal fun validate(input: CreateReportInput): Map<CreateField, CreateError> = buildMap {
    if (input.categoryId == null) put(CreateField.CATEGORY, CreateError.CATEGORY_REQUIRED)

    val title = input.title.trim()
    if (title.isEmpty()) {
        put(CreateField.TITLE, CreateError.TITLE_REQUIRED)
    } else if (title.length > ReportRules.MAX_TITLE_LENGTH) {
        put(CreateField.TITLE, CreateError.TITLE_TOO_LONG)
    }

    val description = input.description.trim()
    if (description.isEmpty()) {
        put(CreateField.DESCRIPTION, CreateError.DESCRIPTION_REQUIRED)
    } else if (description.length > ReportRules.MAX_DESCRIPTION_LENGTH) {
        put(CreateField.DESCRIPTION, CreateError.DESCRIPTION_TOO_LONG)
    }

    if (input.address.trim().length > ReportRules.MAX_ADDRESS_LENGTH) {
        put(CreateField.ADDRESS, CreateError.ADDRESS_TOO_LONG)
    }
    if (input.photoCount < 1) put(CreateField.PHOTOS, CreateError.PHOTO_REQUIRED)
    if (!input.hasLocation) put(CreateField.LOCATION, CreateError.LOCATION_REQUIRED)
}

class PhotoUpdate<T>(val photos: List<T>, val droppedCount: Int)

/** Adds new photos in order, skipping ones already chosen, and keeps at most [max]. */
internal fun <T> mergePhotos(current: List<T>, added: List<T>, max: Int): PhotoUpdate<T> {
    val fresh = added.distinct().filter { it !in current }
    val room = (max - current.size).coerceAtLeast(0)
    val accepted = fresh.take(room)
    return PhotoUpdate(photos = current + accepted, droppedCount = fresh.size - accepted.size)
}

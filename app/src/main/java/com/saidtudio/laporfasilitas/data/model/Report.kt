package com.saidtudio.laporfasilitas.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Category(
    val id: String,
    val name: String,
    val slug: String,
    val description: String? = null,
    val aiSupported: Boolean = false,
)

@Serializable
data class Location(
    val latitude: Double,
    val longitude: Double,
    val address: String? = null,
)

@Serializable
data class ReportImage(
    val id: String,
    val url: String,
    val isPrimary: Boolean,
    val displayOrder: Int,
)

/**
 * [moderationStatus], [publicationStatus] and [version] are only sent to the owner, admins and
 * volunteers. [distanceMeters] only exists on the nearby endpoint.
 */
@Serializable
data class Report(
    val id: String,
    val category: Category? = null,
    val title: String,
    val description: String,
    val location: Location,
    val images: List<ReportImage> = emptyList(),
    val moderationStatus: String? = null,
    val publicationStatus: String? = null,
    val version: Long? = null,
    val resolutionStatus: String,
    val distanceM: Int? = null,
    val createdAt: String,
    val updatedAt: String? = null,
) {
    val primaryImage: ReportImage? get() = images.firstOrNull { it.isPrimary } ?: images.firstOrNull()
}

@Serializable
data class MediaUpload(
    val mediaFileId: String,
    val mimeType: String,
    val fileSize: Long,
    val previewUrl: String,
)

@Serializable
data class ReportImageInput(
    val mediaFileId: String,
    val displayOrder: Int,
    val isPrimary: Boolean,
)

@Serializable
data class CreateReportRequest(
    val categoryId: String,
    val title: String,
    val description: String,
    val location: Location,
    val images: List<ReportImageInput>,
)

@Serializable
data class CreatedReport(
    val id: String,
    val title: String,
    val moderationStatus: String,
    val publicationStatus: String,
    val resolutionStatus: String,
    val aiProcessingStatus: String,
    val createdAt: String,
)

@Serializable
data class ResubmitImageInput(val mediaFileId: String)

/**
 * The author's answer to a "needs revision" decision. Only what changed is sent: a field left
 * null is not in the JSON at all, and the server then keeps its current value.
 */
@Serializable
data class ResubmitReportRequest(
    val expectedVersion: Long,
    val note: String? = null,
    val categoryId: String? = null,
    val title: String? = null,
    val description: String? = null,
    val location: Location? = null,
    val images: List<ResubmitImageInput>? = null,
)

@Serializable
data class Actor(val id: String, val name: String)

/** [reason] and [actor] are only sent to the owner, admins and volunteers. */
@Serializable
data class StatusEvent(
    val id: String,
    val statusType: String,
    val oldStatus: String? = null,
    val newStatus: String,
    val reason: String? = null,
    val actor: Actor? = null,
    val createdAt: String,
)

object ModerationStatus {
    const val PENDING_REVIEW = "pending_review"
    const val NEEDS_REVISION = "needs_revision"
    const val APPROVED = "approved"
    const val REJECTED = "rejected"
}

object PublicationStatus {
    const val UNPUBLISHED = "unpublished"
    const val PUBLISHED = "published"
    const val HIDDEN = "hidden"
    const val ARCHIVED = "archived"
}

object ResolutionStatus {
    const val NOT_STARTED = "not_started"
    const val AWAITING_ACTION = "awaiting_action"
    const val IN_PROGRESS = "in_progress"
    const val AWAITING_CONFIRMATION = "awaiting_confirmation"
    const val RESOLVED = "resolved"
    const val REOPENED = "reopened"
}

object ReportSort {
    const val LATEST = "latest"
    const val OLDEST = "oldest"
}

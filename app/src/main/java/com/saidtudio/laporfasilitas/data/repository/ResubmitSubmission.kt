package com.saidtudio.laporfasilitas.data.repository

import android.net.Uri
import com.saidtudio.laporfasilitas.data.api.ApiConfig
import com.saidtudio.laporfasilitas.data.model.Location
import java.util.UUID

/** The fields the author changed. A null field is left out of the request, so the server keeps it. */
data class ResubmitChanges(
    val categoryId: String? = null,
    val title: String? = null,
    val description: String? = null,
    val location: Location? = null,
    val note: String? = null,
)

/**
 * What the author sends back. [expectedVersion] is the version the author last saw: if the
 * report changed since, the server answers 409 instead of overwriting. Photos can only be added,
 * and the report already has at least one, so at most one fewer than the limit.
 */
data class ResubmitDraft(
    val reportId: String,
    val expectedVersion: Long,
    val changes: ResubmitChanges,
    val newPhotos: List<Uri>,
) {
    init {
        require(newPhotos.size < ApiConfig.MAX_PHOTOS_PER_REPORT) { "Foto tambahan terlalu banyak" }
        require(newPhotos.distinct().size == newPhotos.size) { "Foto yang sama dipilih dua kali" }
    }
}

/**
 * One "Ajukan ulang" action. Keep the same instance while retrying after a failure: it remembers
 * which photos are already uploaded and reuses the same Idempotency-Key. Create a new instance
 * when the author edits anything, because the request body would differ.
 */
class ResubmitSubmission(val draft: ResubmitDraft) {
    val idempotencyKey: String = UUID.randomUUID().toString()
    internal val uploadedMediaIds = mutableMapOf<Uri, String>()
}

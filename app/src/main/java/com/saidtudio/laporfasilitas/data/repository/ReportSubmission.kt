package com.saidtudio.laporfasilitas.data.repository

import android.net.Uri
import com.saidtudio.laporfasilitas.data.api.ApiConfig
import java.util.UUID

/** What the user filled in. The first photo becomes the primary one. */
data class ReportDraft(
    val categoryId: String,
    val title: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val address: String?,
    val photos: List<Uri>,
) {
    init {
        require(photos.size in 1..ApiConfig.MAX_PHOTOS_PER_REPORT) {
            "Laporan butuh 1 sampai ${ApiConfig.MAX_PHOTOS_PER_REPORT} foto"
        }
        require(photos.distinct().size == photos.size) { "Foto yang sama dipilih dua kali" }
    }
}

/**
 * One "Kirim" action. Keep the same instance while retrying after a failure: it remembers which
 * photos are already uploaded and reuses the same Idempotency-Key, so a retry can never create a
 * second report. Create a new instance when the user edits the draft or starts a new report.
 */
class ReportSubmission(val draft: ReportDraft) {
    val idempotencyKey: String = UUID.randomUUID().toString()
    internal val uploadedMediaIds = mutableMapOf<Uri, String>()
}

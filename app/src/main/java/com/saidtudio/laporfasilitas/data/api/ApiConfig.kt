package com.saidtudio.laporfasilitas.data.api

/** Single place for every network and upload constant. */
object ApiConfig {
    const val BASE_URL = "https://laporfasilitas-api.vercel.app/api/v1/"

    const val CONNECT_TIMEOUT_SECONDS = 15L
    const val READ_TIMEOUT_SECONDS = 30L
    const val WRITE_TIMEOUT_SECONDS = 60L

    const val MAX_PHOTOS_PER_REPORT = 5

    // The server accepts up to 4 MB and Vercel rejects request bodies above roughly 4.5 MB.
    const val UPLOAD_HARD_LIMIT_BYTES = 3_500_000
    const val UPLOAD_TARGET_BYTES = 1_500_000
    const val MAX_IMAGE_EDGE_PX = 2048
    const val MIN_IMAGE_EDGE_PX = 640
    const val EDGE_SHRINK_FACTOR = 0.75
    const val JPEG_QUALITY_START = 85
    const val JPEG_QUALITY_MIN = 50
    const val JPEG_QUALITY_STEP = 10

    const val HEADER_IDEMPOTENCY_KEY = "Idempotency-Key"
    const val HEADER_RETRY_AFTER = "Retry-After"
    const val MEDIA_PATH_SEGMENT = "media"
}

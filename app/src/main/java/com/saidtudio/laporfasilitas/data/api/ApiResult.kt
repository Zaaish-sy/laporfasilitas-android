package com.saidtudio.laporfasilitas.data.api

/** What every repository call returns: a value, or a failure the UI can act on. No exceptions leak out. */
sealed interface ApiResult<out T> {
    data class Success<out T>(val value: T) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(value))
    is ApiResult.Failure -> this
}

fun <T> ApiResult<T>.getOrNull(): T? = when (this) {
    is ApiResult.Success -> value
    is ApiResult.Failure -> null
}

/** Server error codes carried by [ApiError.Conflict]. */
object ConflictCode {
    const val VERSION_CONFLICT = "VERSION_CONFLICT"
    const val INVALID_STATUS_TRANSITION = "INVALID_STATUS_TRANSITION"
    const val IDEMPOTENCY_CONFLICT = "IDEMPOTENCY_CONFLICT"
    const val IDEMPOTENCY_IN_PROGRESS = "IDEMPOTENCY_IN_PROGRESS"
}

sealed interface ApiError {
    /** The token is missing or revoked. The session is ended automatically, so show the login screen. */
    data object Unauthenticated : ApiError

    /** Wrong email or password. */
    data object InvalidCredentials : ApiError

    data object Forbidden : ApiError

    data object NotFound : ApiError

    /** Field keys use the server's dot notation, for example `location.latitude` or `images.0.media_file_id`. */
    data class Validation(val fieldErrors: Map<String, List<String>>) : ApiError

    /** See [ConflictCode]. */
    data class Conflict(val code: String) : ApiError

    /** Wait [retryAfterSeconds] (when the server sent it) before trying again. */
    data class RateLimited(val retryAfterSeconds: Long?) : ApiError

    /** HTTP 413 from the platform: the photo is too large even after compression. */
    data object PayloadTooLarge : ApiError

    data class Server(val httpStatus: Int) : ApiError

    /** No connection, timeout, or DNS failure. */
    data object Network : ApiError

    /** The picked photo could not be read or shrunk below the upload limit. */
    data object InvalidImage : ApiError

    data class Unknown(val httpStatus: Int?, val code: String?) : ApiError
}

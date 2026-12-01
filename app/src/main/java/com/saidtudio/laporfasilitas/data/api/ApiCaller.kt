package com.saidtudio.laporfasilitas.data.api

import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException

/** Runs a Retrofit call and turns every failure into an [ApiError]. Cancellation is never swallowed. */
class ApiCaller(private val json: Json) {

    suspend fun <T> call(block: suspend () -> T): ApiResult<T> = try {
        ApiResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        ApiResult.Failure(e.toApiError())
    } catch (e: SerializationException) {
        ApiResult.Failure(ApiError.Unknown(httpStatus = null, code = null))
    } catch (e: IOException) {
        ApiResult.Failure(ApiError.Network)
    }

    private fun HttpException.toApiError(): ApiError {
        val status = code()
        val detail = response()?.errorBody()?.string()?.let { decodeErrorBody(it) }
        val errorCode = detail?.code

        return when {
            status == 401 && errorCode == CODE_INVALID_CREDENTIALS -> ApiError.InvalidCredentials
            status == 401 -> ApiError.Unauthenticated
            status == 403 -> ApiError.Forbidden
            status == 404 -> ApiError.NotFound
            status == 409 -> ApiError.Conflict(errorCode ?: CODE_CONFLICT_FALLBACK)
            status == 413 -> ApiError.PayloadTooLarge
            status == 422 && errorCode == CODE_VALIDATION -> ApiError.Validation(detail?.details.orEmpty())
            status == 429 -> ApiError.RateLimited(retryAfterSeconds())
            status in SERVER_ERROR_RANGE -> ApiError.Server(status)
            else -> ApiError.Unknown(status, errorCode)
        }
    }

    private fun HttpException.retryAfterSeconds(): Long? =
        response()?.headers()?.get(ApiConfig.HEADER_RETRY_AFTER)?.toLongOrNull()

    // Not every error body follows the API format (for example the platform's 413 or a plain 500).
    private fun decodeErrorBody(body: String): ApiErrorDetail? =
        runCatching { json.decodeFromString<ApiErrorBody>(body).error }.getOrNull()

    private companion object {
        const val CODE_INVALID_CREDENTIALS = "INVALID_CREDENTIALS"
        const val CODE_VALIDATION = "VALIDATION_ERROR"
        const val CODE_CONFLICT_FALLBACK = "CONFLICT"
        val SERVER_ERROR_RANGE = 500..599
    }
}

@Serializable
internal data class ApiErrorBody(val error: ApiErrorDetail? = null)

@Serializable
internal data class ApiErrorDetail(
    val code: String? = null,
    val message: String? = null,
    val details: Map<String, List<String>>? = null,
    val requestId: String? = null,
)

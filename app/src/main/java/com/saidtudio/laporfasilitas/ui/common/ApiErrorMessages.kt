package com.saidtudio.laporfasilitas.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.api.ApiError

/** User-facing text for an error. The server's own messages are English, so only its codes are used. */
@Composable
fun ApiError.asMessage(): String {
    val waitSeconds = (this as? ApiError.RateLimited)?.retryAfterSeconds
    return if (waitSeconds != null) {
        stringResource(R.string.error_rate_limited_wait, waitSeconds)
    } else {
        stringResource(messageRes())
    }
}

@StringRes
private fun ApiError.messageRes(): Int = when (this) {
    ApiError.Unauthenticated -> R.string.error_unauthenticated
    ApiError.InvalidCredentials -> R.string.error_invalid_credentials
    ApiError.Forbidden -> R.string.error_forbidden
    ApiError.NotFound -> R.string.error_not_found
    is ApiError.Validation -> R.string.error_validation
    is ApiError.Conflict -> R.string.error_conflict
    is ApiError.RateLimited -> R.string.error_rate_limited
    ApiError.PayloadTooLarge -> R.string.error_payload_too_large
    is ApiError.Server -> R.string.error_server
    ApiError.Network -> R.string.error_network
    ApiError.InvalidImage -> R.string.error_invalid_image
    is ApiError.Unknown -> R.string.error_unknown
}

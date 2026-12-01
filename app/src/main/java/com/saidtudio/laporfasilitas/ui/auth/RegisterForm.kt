package com.saidtudio.laporfasilitas.ui.auth

import com.saidtudio.laporfasilitas.data.api.ApiError

enum class RegisterField { NAME, EMAIL, PASSWORD, CONFIRMATION }

/** Each problem belongs to one field. The screen turns it into Indonesian text. */
enum class RegisterError(val field: RegisterField) {
    NAME_REQUIRED(RegisterField.NAME),
    NAME_TOO_LONG(RegisterField.NAME),
    NAME_REJECTED(RegisterField.NAME),
    EMAIL_REQUIRED(RegisterField.EMAIL),
    EMAIL_REJECTED(RegisterField.EMAIL),
    PASSWORD_TOO_SHORT(RegisterField.PASSWORD),
    PASSWORD_REJECTED(RegisterField.PASSWORD),
    PASSWORDS_DIFFER(RegisterField.CONFIRMATION),
}

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val passwordConfirmation: String = "",
    val isLoading: Boolean = false,
    val fieldErrors: Map<RegisterField, RegisterError> = emptyMap(),
    /** A problem that belongs to no single field: network, rate limit, server. */
    val error: ApiError? = null,
)

/**
 * Cheap checks done before any request, because registering is limited to 6 tries a minute.
 * Whether the email is valid or taken is left to the server.
 */
internal fun validate(state: RegisterUiState): Map<RegisterField, RegisterError> = buildMap {
    val name = state.name.trim()
    if (name.isEmpty()) {
        put(RegisterField.NAME, RegisterError.NAME_REQUIRED)
    } else if (name.length > AuthRules.MAX_NAME_LENGTH) {
        put(RegisterField.NAME, RegisterError.NAME_TOO_LONG)
    }
    if (state.email.isBlank()) put(RegisterField.EMAIL, RegisterError.EMAIL_REQUIRED)
    if (state.password.length < AuthRules.MIN_PASSWORD_LENGTH) {
        put(RegisterField.PASSWORD, RegisterError.PASSWORD_TOO_SHORT)
    }
    if (state.passwordConfirmation != state.password) {
        put(RegisterField.CONFIRMATION, RegisterError.PASSWORDS_DIFFER)
    }
}

/** Names of the fields in the API's validation errors. Their messages are English, so only the names are read. */
private object ServerField {
    const val NAME = "name"
    const val EMAIL = "email"
    const val PASSWORD = "password"
}

/** Maps the fields the server rejected to our own errors. Fields we do not show are dropped. */
internal fun serverFieldErrors(fieldErrors: Map<String, List<String>>): Map<RegisterField, RegisterError> = buildMap {
    for (serverField in fieldErrors.keys) {
        when (serverField) {
            ServerField.NAME -> put(RegisterField.NAME, RegisterError.NAME_REJECTED)
            ServerField.EMAIL -> put(RegisterField.EMAIL, RegisterError.EMAIL_REJECTED)
            ServerField.PASSWORD -> put(RegisterField.PASSWORD, RegisterError.PASSWORD_REJECTED)
        }
    }
}

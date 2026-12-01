package com.saidtudio.laporfasilitas.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The register form's rules, checked without a phone or a network. */
class RegisterFormTest {

    private val valid = RegisterUiState(
        name = "Budi",
        email = "budi@example.com",
        password = "a".repeat(AuthRules.MIN_PASSWORD_LENGTH),
        passwordConfirmation = "a".repeat(AuthRules.MIN_PASSWORD_LENGTH),
    )

    @Test
    fun `a complete form has no problems`() {
        assertTrue(validate(valid).isEmpty())
    }

    @Test
    fun `a name of only spaces counts as missing`() {
        val problems = validate(valid.copy(name = "   "))

        assertEquals(mapOf(RegisterField.NAME to RegisterError.NAME_REQUIRED), problems)
    }

    @Test
    fun `a name is too long only past the limit, and spaces around it do not count`() {
        val atLimit = "a".repeat(AuthRules.MAX_NAME_LENGTH)

        assertTrue(validate(valid.copy(name = " $atLimit ")).isEmpty())
        assertEquals(
            mapOf(RegisterField.NAME to RegisterError.NAME_TOO_LONG),
            validate(valid.copy(name = atLimit + "a")),
        )
    }

    @Test
    fun `a blank email is required, and its validity is left to the server`() {
        assertEquals(
            mapOf(RegisterField.EMAIL to RegisterError.EMAIL_REQUIRED),
            validate(valid.copy(email = " ")),
        )
        assertTrue(validate(valid.copy(email = "not-an-email")).isEmpty())
    }

    @Test
    fun `a password is short only below the minimum`() {
        val oneShort = "a".repeat(AuthRules.MIN_PASSWORD_LENGTH - 1)

        assertEquals(
            mapOf(RegisterField.PASSWORD to RegisterError.PASSWORD_TOO_SHORT),
            validate(valid.copy(password = oneShort, passwordConfirmation = oneShort)),
        )
    }

    @Test
    fun `a mismatched confirmation is reported on its own field`() {
        assertEquals(
            mapOf(RegisterField.CONFIRMATION to RegisterError.PASSWORDS_DIFFER),
            validate(valid.copy(passwordConfirmation = "different-password")),
        )
    }

    @Test
    fun `a short password and a mismatch are both reported`() {
        val problems = validate(valid.copy(password = "short", passwordConfirmation = "other"))

        assertEquals(RegisterError.PASSWORD_TOO_SHORT, problems[RegisterField.PASSWORD])
        assertEquals(RegisterError.PASSWORDS_DIFFER, problems[RegisterField.CONFIRMATION])
    }

    @Test
    fun `an empty form reports every field`() {
        assertEquals(
            setOf(RegisterField.NAME, RegisterField.EMAIL, RegisterField.PASSWORD),
            validate(RegisterUiState()).keys,
        )
    }

    @Test
    fun `server field errors map to our own and ignore the English messages`() {
        val problems = serverFieldErrors(
            mapOf(
                "email" to listOf("The email has already been taken."),
                "password" to listOf("The password field confirmation does not match."),
            ),
        )

        assertEquals(RegisterError.EMAIL_REJECTED, problems[RegisterField.EMAIL])
        assertEquals(RegisterError.PASSWORD_REJECTED, problems[RegisterField.PASSWORD])
        assertEquals(2, problems.size)
    }

    @Test
    fun `server fields the form does not show are dropped`() {
        assertTrue(serverFieldErrors(mapOf("device_name" to listOf("too long"))).isEmpty())
        assertTrue(serverFieldErrors(emptyMap()).isEmpty())
    }

    @Test
    fun `every error belongs to the field it is shown under`() {
        assertEquals(RegisterField.CONFIRMATION, RegisterError.PASSWORDS_DIFFER.field)
        assertEquals(RegisterField.NAME, RegisterError.NAME_REJECTED.field)
    }
}

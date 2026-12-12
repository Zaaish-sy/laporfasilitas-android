package com.saidtudio.laporfasilitas.ui.profile

import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.model.User
import com.saidtudio.laporfasilitas.data.repository.ProfileSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the profile screen shows for each answer the server can give. */
class ProfileViewModelTest {

    private val user = User(
        id = "1",
        name = "Syahida Syakira",
        email = "syahida@example.com",
        phone = null,
        createdAt = "2026-12-02T10:51:29.000000Z",
    )

    private class FakeSource(private val result: ApiResult<User>) : ProfileSource {
        override suspend fun me(): ApiResult<User> = result

        override suspend fun logout(): ApiResult<Unit> = ApiResult.Success(Unit)
    }

    @Test
    fun `the signed-in user is shown once the profile loads`() = runBlocking<Unit> {
        val state = ProfileViewModel(FakeSource(ApiResult.Success(user))).resolve()

        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(user, state.user)
    }

    @Test
    fun `a failed request is an error with no user`() = runBlocking<Unit> {
        val state = ProfileViewModel(FakeSource(ApiResult.Failure(ApiError.Network))).resolve()

        assertFalse(state.isLoading)
        assertEquals(ApiError.Network, state.error)
        assertNull(state.user)
    }

    @Test
    fun `the initial load is claimed only once`() {
        val viewModel = ProfileViewModel(FakeSource(ApiResult.Success(user)))

        assertTrue(viewModel.claimInitialLoad())
        assertFalse(viewModel.claimInitialLoad())
    }

    @Test
    fun `the avatar shows the first letters of the first two words of the name`() {
        assertEquals("SS", initialsOf("Syahida Syakira"))
        assertEquals("SS", initialsOf("  syahida   syakira  binti  x "))
        assertEquals("B", initialsOf("budi"))
        assertEquals("?", initialsOf("   "))
    }
}

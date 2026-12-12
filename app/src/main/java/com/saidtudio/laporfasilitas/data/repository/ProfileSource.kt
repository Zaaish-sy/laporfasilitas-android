package com.saidtudio.laporfasilitas.data.repository

import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.model.User

/** What the profile screen needs: who is signed in, and signing out. */
interface ProfileSource {
    suspend fun me(): ApiResult<User>

    suspend fun logout(): ApiResult<Unit>
}

class RepositoryProfileSource(private val repository: AuthRepository) : ProfileSource {

    override suspend fun me(): ApiResult<User> = repository.currentUser()

    override suspend fun logout(): ApiResult<Unit> = repository.logout()
}

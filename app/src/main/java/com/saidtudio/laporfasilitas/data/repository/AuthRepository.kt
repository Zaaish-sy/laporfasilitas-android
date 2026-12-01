package com.saidtudio.laporfasilitas.data.repository

import android.os.Build
import com.saidtudio.laporfasilitas.data.api.ApiCaller
import com.saidtudio.laporfasilitas.data.api.ApiResult
import com.saidtudio.laporfasilitas.data.api.LaporFasilitasApi
import com.saidtudio.laporfasilitas.data.api.map
import com.saidtudio.laporfasilitas.data.model.AuthPayload
import com.saidtudio.laporfasilitas.data.model.LoginRequest
import com.saidtudio.laporfasilitas.data.model.RegisterRequest
import com.saidtudio.laporfasilitas.data.model.UpdateProfileRequest
import com.saidtudio.laporfasilitas.data.model.User
import com.saidtudio.laporfasilitas.data.token.TokenStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AuthRepository(
    private val api: LaporFasilitasApi,
    private val caller: ApiCaller,
    private val tokenStore: TokenStore,
) {
    /** Emits false as soon as the token is cleared, including when the server revokes it. */
    val isLoggedIn: Flow<Boolean> = tokenStore.token.map { it != null }

    suspend fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String = password,
        deviceName: String = Build.MODEL,
    ): ApiResult<User> = authenticate {
        api.register(RegisterRequest(name, email, password, passwordConfirmation, deviceName)).data
    }

    suspend fun login(email: String, password: String, deviceName: String = Build.MODEL): ApiResult<User> =
        authenticate { api.login(LoginRequest(email, password, deviceName)).data }

    /** The local session always ends, even if the request fails (for example when offline). */
    suspend fun logout(): ApiResult<Unit> {
        val result = caller.call { api.logout() }
        tokenStore.clear()
        return result.map { }
    }

    suspend fun currentUser(): ApiResult<User> = caller.call { api.me().data }

    suspend fun updateProfile(name: String? = null, phone: String? = null): ApiResult<User> =
        caller.call { api.updateProfile(UpdateProfileRequest(name, phone)).data }

    private suspend fun authenticate(request: suspend () -> AuthPayload): ApiResult<User> =
        caller.call(request).map { payload ->
            tokenStore.save(payload.token)
            payload.user
        }
}

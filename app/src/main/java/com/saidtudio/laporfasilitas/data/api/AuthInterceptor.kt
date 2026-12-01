package com.saidtudio.laporfasilitas.data.api

import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/** What the network layer needs from the token storage. */
interface SessionTokens {
    suspend fun current(): String?
    suspend fun clear()
}

/**
 * Adds the bearer token, but only for requests to the API host so it never reaches another server.
 * OkHttp calls interceptors on its own threads, so blocking on the token read is fine here.
 */
class AuthInterceptor(
    private val tokens: SessionTokens,
    private val apiHost: String,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.host != apiHost) return chain.proceed(request)

        val builder = request.newBuilder()
        // Photos are fetched from /media/{id} and must not be asked for as JSON.
        if (!request.isPhotoFetch()) builder.header("Accept", "application/json")
        runBlocking { tokens.current() }?.let { builder.header("Authorization", "Bearer $it") }
        return chain.proceed(builder.build())
    }

    private fun Request.isPhotoFetch(): Boolean =
        method == "GET" && ApiConfig.MEDIA_PATH_SEGMENT in url.pathSegments
}

/**
 * A 401 on a request that carried a token means the token was revoked: end the local session.
 * A 401 without a token is a failed login and must reach the caller untouched.
 */
class SessionAuthenticator(
    private val tokens: SessionTokens,
    private val onSessionExpired: () -> Unit,
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.request.header("Authorization") == null) return null
        runBlocking { tokens.clear() }
        onSessionExpired()
        return null
    }
}

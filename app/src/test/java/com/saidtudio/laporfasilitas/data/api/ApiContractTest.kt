package com.saidtudio.laporfasilitas.data.api

import com.saidtudio.laporfasilitas.data.model.CreateReportRequest
import com.saidtudio.laporfasilitas.data.model.Location
import com.saidtudio.laporfasilitas.data.model.LoginRequest
import com.saidtudio.laporfasilitas.data.model.ReportImageInput
import com.saidtudio.laporfasilitas.data.model.ResubmitImageInput
import com.saidtudio.laporfasilitas.data.model.ResubmitReportRequest
import java.net.InetAddress
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Runs the real Retrofit stack against a fake server that answers with the exact JSON shapes of
 * the LaporFasilitas API, so a contract change shows up as a failing test.
 */
class ApiContractTest {

    private lateinit var server: MockWebServer

    // An address literal, so no test depends on a name lookup that can answer differently
    // from one machine or network to the next.
    private val loopback: InetAddress = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
    private val apiHost: String = loopback.hostAddress
    private val tokens = FakeTokens("secret-token")
    private val caller = ApiCaller(json)

    @Before
    fun setUp() {
        server = MockWebServer().apply { start(loopback, 0) }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `categories are unwrapped from the data envelope`() = runBlocking<Unit> {
        server.enqueue(
            ok("""{"data":[{"id":"c1","name":"Jalan berlubang","slug":"jalan-berlubang","description":"d","ai_supported":false}]}"""),
        )

        val result = caller.call { apiWith(authClient()).categories().data }

        assertEquals("Jalan berlubang", (result as ApiResult.Success).value.single().name)
    }

    @Test
    fun `a page of reports keeps its internal fields and pagination`() = runBlocking<Unit> {
        server.enqueue(
            ok(
                """{"data":[{"id":"r1","category":{"id":"c1","name":"Jalan","slug":"jalan","description":"d","ai_supported":false},
                "title":"Jalan berlubang","description":"d","location":{"latitude":-1.2379,"longitude":116.8529,"address":"Balikpapan"},
                "images":[{"id":"i1","url":"https://x/api/v1/media/m1","is_primary":true,"display_order":0}],
                "moderation_status":"approved","publication_status":"published","resolution_status":"awaiting_action","version":2,
                "distance_m":120,"created_at":"2026-11-19T01:35:17.000000Z","updated_at":"2026-11-21T17:32:15.896154Z"}],
                "links":{"first":"f","last":"l","prev":null,"next":"n"},
                "meta":{"current_page":1,"last_page":3,"per_page":20,"total":42,"from":1,"to":20,"path":"p","links":[]}}""",
            ),
        )

        val page = (caller.call { apiWith(authClient()).nearby(-1.2379, 116.8529) } as ApiResult.Success).value

        val report = page.data.single()
        assertEquals(2L, report.version)
        assertEquals(120, report.distanceM)
        assertEquals("m1", report.primaryImage?.url?.substringAfterLast('/'))
        assertTrue(page.hasNext)
    }

    @Test
    fun `creating a report sends the idempotency key and a snake case body`() = runBlocking<Unit> {
        server.enqueue(
            MockResponse().setResponseCode(202).setHeader("Content-Type", "application/json").setBody(
                """{"data":{"id":"r1","title":"t","moderation_status":"pending_review","publication_status":"unpublished",
                "resolution_status":"not_started","ai_processing_status":"queued","created_at":"2026-01-01T00:00:00Z"}}""",
            ),
        )
        val request = CreateReportRequest(
            categoryId = "c1",
            title = "t",
            description = "d",
            location = Location(-1.0, 116.0),
            images = listOf(ReportImageInput("m1", 0, true)),
        )

        caller.call { apiWith(authClient()).createReport("key-123", request) }

        val recorded = server.takeRequest()
        val body = recorded.body.readUtf8()
        assertEquals("key-123", recorded.getHeader("Idempotency-Key"))
        assertEquals("Bearer secret-token", recorded.getHeader("Authorization"))
        assertTrue(body.contains(""""category_id":"c1""""))
        assertTrue(body.contains(""""is_primary":true"""))
        assertTrue("a null address must not be sent", !body.contains("address"))
    }

    @Test
    fun `resubmitting posts to the author path with the key and only what changed`() = runBlocking<Unit> {
        server.enqueue(
            ok(
                """{"data":{"id":"r1","title":"Uji 1","description":"d","location":{"latitude":-0.5,"longitude":117.1},
                "moderation_status":"pending_review","publication_status":"unpublished","version":3,
                "resolution_status":"not_started","created_at":"2026-01-01T00:00:00Z"}}""",
            ),
        )
        val request = ResubmitReportRequest(
            expectedVersion = 2,
            note = "Sudah diperbaiki.",
            images = listOf(ResubmitImageInput("m2")),
        )

        val result = caller.call { apiWith(authClient()).resubmitReport("r1", "key-456", request).data }

        val recorded = server.takeRequest()
        val body = recorded.body.readUtf8()
        assertEquals("POST", recorded.method)
        assertEquals("/api/v1/me/reports/r1/resubmissions", recorded.path)
        assertEquals("key-456", recorded.getHeader("Idempotency-Key"))
        assertEquals("Bearer secret-token", recorded.getHeader("Authorization"))
        assertTrue(body.contains(""""expected_version":2"""))
        assertTrue(body.contains(""""note":"Sudah diperbaiki.""""))
        assertTrue(body.contains(""""media_file_id":"m2""""))
        assertTrue("unchanged fields must not be sent", !body.contains("title") && !body.contains("description"))
        assertTrue("no location unless the address changed", !body.contains("location"))
        assertTrue("no category unless it changed", !body.contains("category_id"))
        assertEquals(3L, (result as ApiResult.Success).value.version)
    }

    @Test
    fun `resubmitting a stale version keeps the conflict code`() = runBlocking<Unit> {
        server.enqueue(error(409, """{"error":{"code":"VERSION_CONFLICT","message":"Report changed."}}"""))

        val result = caller.call {
            apiWith(authClient()).resubmitReport("r1", "key-789", ResubmitReportRequest(expectedVersion = 1)).data
        }

        assertEquals(ApiError.Conflict(ConflictCode.VERSION_CONFLICT), (result as ApiResult.Failure).error)
    }

    @Test
    fun `401 tells a failed login from a revoked token`() = runBlocking<Unit> {
        server.enqueue(error(401, """{"error":{"code":"INVALID_CREDENTIALS","message":"Email atau password tidak sesuai."}}"""))
        server.enqueue(error(401, """{"error":{"code":"UNAUTHENTICATED","message":"Silakan login terlebih dahulu.","request_id":"x"}}"""))
        val api = apiWith(authClient())

        val login = caller.call { api.login(LoginRequest("a@b.c", "wrong", "test")) }
        val me = caller.call { api.me() }

        assertEquals(ApiResult.Failure(ApiError.InvalidCredentials), login)
        assertEquals(ApiResult.Failure(ApiError.Unauthenticated), me)
    }

    @Test
    fun `409 keeps the server code`() = runBlocking<Unit> {
        server.enqueue(error(409, """{"error":{"code":"VERSION_CONFLICT","message":"m","request_id":"x"}}"""))

        val result = caller.call { apiWith(authClient()).me() }

        assertEquals(ApiResult.Failure(ApiError.Conflict(ConflictCode.VERSION_CONFLICT)), result)
    }

    @Test
    fun `422 exposes the messages per field`() = runBlocking<Unit> {
        server.enqueue(
            error(
                422,
                """{"error":{"code":"VALIDATION_ERROR","message":"m","details":{"images":["Tepat satu foto harus ditandai sebagai foto utama."],"location.latitude":["x"]},"request_id":"x"}}""",
            ),
        )

        val result = caller.call { apiWith(authClient()).me() } as ApiResult.Failure

        val validation = result.error as ApiError.Validation
        assertEquals(setOf("images", "location.latitude"), validation.fieldErrors.keys)
    }

    @Test
    fun `429 exposes how long to wait`() = runBlocking<Unit> {
        server.enqueue(
            error(429, """{"error":{"code":"RATE_LIMITED","message":"m","request_id":"x"}}""").setHeader("Retry-After", "58"),
        )

        val result = caller.call { apiWith(authClient()).me() }

        assertEquals(ApiResult.Failure(ApiError.RateLimited(58)), result)
    }

    @Test
    fun `the platform 413 and a plain 500 are mapped by their status`() = runBlocking<Unit> {
        server.enqueue(error(413, """{"error": {"code": "413", "message": "Request Entity Too Large"}}"""))
        server.enqueue(error(500, """{"message":"Server Error"}"""))
        val api = apiWith(authClient())

        assertEquals(ApiResult.Failure(ApiError.PayloadTooLarge), caller.call { api.me() })
        assertEquals(ApiResult.Failure(ApiError.Server(500)), caller.call { api.me() })
    }

    @Test
    fun `a refused connection becomes a network error`() = runBlocking<Unit> {
        val unreachable = Retrofit.Builder()
            .baseUrl("http://localhost:1/api/v1/")
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(LaporFasilitasApi::class.java)

        assertEquals(ApiResult.Failure(ApiError.Network), caller.call { unreachable.me() })
    }

    @Test
    fun `the token is only sent to the api host`() = runBlocking<Unit> {
        server.enqueue(ok("""{"data":[]}"""))
        val foreignHostClient = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokens, apiHost = "some-other-host.example"))
            .build()

        caller.call { apiWith(foreignHostClient).categories() }

        assertNull(server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `a revoked token ends the session but a failed login does not`() = runBlocking<Unit> {
        val expired = AtomicInteger()
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokens, apiHost))
            .authenticator(SessionAuthenticator(tokens) { expired.incrementAndGet() })
            .build()
        val api = apiWith(client)

        server.enqueue(error(401, """{"error":{"code":"UNAUTHENTICATED","message":"m"}}"""))
        caller.call { api.me() }
        assertEquals(1, expired.get())
        assertNull(tokens.current())

        // No token any more: the 401 of a wrong password must pass through without side effects.
        server.enqueue(error(401, """{"error":{"code":"INVALID_CREDENTIALS","message":"m"}}"""))
        caller.call { api.login(LoginRequest("a@b.c", "wrong", "test")) }
        assertEquals(1, expired.get())
    }

    private fun authClient() = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(tokens, apiHost))
        .build()

    private fun apiWith(client: OkHttpClient): LaporFasilitasApi = Retrofit.Builder()
        .baseUrl("http://$apiHost:${server.port}/api/v1/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(LaporFasilitasApi::class.java)

    private fun ok(body: String) = MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(body)

    private fun error(status: Int, body: String) =
        MockResponse().setResponseCode(status).setHeader("Content-Type", "application/json").setBody(body)

    private class FakeTokens(private var token: String?) : SessionTokens {
        override suspend fun current() = token
        override suspend fun clear() {
            token = null
        }
    }

    private companion object {
        @OptIn(ExperimentalSerializationApi::class)
        val json = Json {
            ignoreUnknownKeys = true
            namingStrategy = JsonNamingStrategy.SnakeCase
        }
    }
}

package com.saidtudio.laporfasilitas.data.api

import com.saidtudio.laporfasilitas.data.model.AuthPayload
import com.saidtudio.laporfasilitas.data.model.Category
import com.saidtudio.laporfasilitas.data.model.CreateReportRequest
import com.saidtudio.laporfasilitas.data.model.CreatedReport
import com.saidtudio.laporfasilitas.data.model.Envelope
import com.saidtudio.laporfasilitas.data.model.LoginRequest
import com.saidtudio.laporfasilitas.data.model.MediaUpload
import com.saidtudio.laporfasilitas.data.model.MessageResponse
import com.saidtudio.laporfasilitas.data.model.Page
import com.saidtudio.laporfasilitas.data.model.RegisterRequest
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.ResubmitReportRequest
import com.saidtudio.laporfasilitas.data.model.StatusEvent
import com.saidtudio.laporfasilitas.data.model.UpdateProfileRequest
import com.saidtudio.laporfasilitas.data.model.User
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/** One method per endpoint of the LaporFasilitas API v1. Paths are relative to [ApiConfig.BASE_URL]. */
interface LaporFasilitasApi {

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Envelope<AuthPayload>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Envelope<AuthPayload>

    @POST("auth/logout")
    suspend fun logout(): MessageResponse

    @GET("me")
    suspend fun me(): Envelope<User>

    @PATCH("me")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): Envelope<User>

    @GET("categories")
    suspend fun categories(): Envelope<List<Category>>

    @Multipart
    @POST("media")
    suspend fun uploadMedia(@Part file: MultipartBody.Part): Envelope<MediaUpload>

    @POST("reports")
    suspend fun createReport(
        @Header(ApiConfig.HEADER_IDEMPOTENCY_KEY) idempotencyKey: String,
        @Body body: CreateReportRequest,
    ): Envelope<CreatedReport>

    @GET("reports")
    suspend fun reports(
        @Query("category_id") categoryId: String? = null,
        @Query("resolution_status") resolutionStatus: String? = null,
        @Query("q") query: String? = null,
        @Query("sort") sort: String? = null,
        @Query("per_page") perPage: Int? = null,
        @Query("page") page: Int? = null,
    ): Page<Report>

    @GET("reports/nearby")
    suspend fun nearby(
        @Query("lat") latitude: Double,
        @Query("lng") longitude: Double,
        @Query("radius_m") radiusMeters: Int? = null,
        @Query("per_page") perPage: Int? = null,
        @Query("page") page: Int? = null,
    ): Page<Report>

    @GET("reports/{id}")
    suspend fun report(@Path("id") id: String): Envelope<Report>

    @GET("reports/{id}/status-history")
    suspend fun statusHistory(@Path("id") id: String): Envelope<List<StatusEvent>>

    @POST("me/reports/{id}/resubmissions")
    suspend fun resubmitReport(
        @Path("id") id: String,
        @Header(ApiConfig.HEADER_IDEMPOTENCY_KEY) idempotencyKey: String,
        @Body body: ResubmitReportRequest,
    ): Envelope<Report>

    @GET("me/reports")
    suspend fun myReports(
        @Query("per_page") perPage: Int? = null,
        @Query("page") page: Int? = null,
    ): Page<Report>
}

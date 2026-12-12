package com.saidtudio.laporfasilitas

import android.content.Context
import com.saidtudio.laporfasilitas.data.api.ApiCaller
import com.saidtudio.laporfasilitas.data.api.ApiConfig
import com.saidtudio.laporfasilitas.data.api.AuthInterceptor
import com.saidtudio.laporfasilitas.data.api.LaporFasilitasApi
import com.saidtudio.laporfasilitas.data.api.SessionAuthenticator
import com.saidtudio.laporfasilitas.data.image.CameraPhotoStore
import com.saidtudio.laporfasilitas.data.image.ImageCompressor
import com.saidtudio.laporfasilitas.data.location.FusedLocationSource
import com.saidtudio.laporfasilitas.data.location.LocationSource
import com.saidtudio.laporfasilitas.data.repository.AuthRepository
import com.saidtudio.laporfasilitas.data.repository.MediaRepository
import com.saidtudio.laporfasilitas.data.repository.MyReportsSource
import com.saidtudio.laporfasilitas.data.repository.ProfileSource
import com.saidtudio.laporfasilitas.data.repository.ReportDetailSource
import com.saidtudio.laporfasilitas.data.repository.ReportFeed
import com.saidtudio.laporfasilitas.data.repository.ReportRepository
import com.saidtudio.laporfasilitas.data.repository.RepositoryMyReportsSource
import com.saidtudio.laporfasilitas.data.repository.RepositoryProfileSource
import com.saidtudio.laporfasilitas.data.repository.RepositoryReportDetailSource
import com.saidtudio.laporfasilitas.data.repository.RepositoryReportFeed
import com.saidtudio.laporfasilitas.data.repository.RepositoryResubmitSource
import com.saidtudio.laporfasilitas.data.repository.ResubmitSource
import com.saidtudio.laporfasilitas.data.token.TokenStore
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** Manual dependency container: one instance per process, created in [LaporFasilitasApp]. */
class AppContainer(context: Context, isDebug: Boolean) {

    private val appContext = context.applicationContext

    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        namingStrategy = JsonNamingStrategy.SnakeCase
    }

    val tokenStore = TokenStore(appContext)

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits when the server revokes the token. Collect it in the UI and go to the login screen. */
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    /** Shared with the image loader so photos of your own unpublished reports can be shown. */
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(ApiConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(ApiConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(ApiConfig.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .addInterceptor(AuthInterceptor(tokenStore, ApiConfig.BASE_URL.toHttpUrl().host))
        .authenticator(SessionAuthenticator(tokenStore) { _sessionExpired.tryEmit(Unit) })
        .apply { if (isDebug) addInterceptor(loggingInterceptor()) }
        .build()

    private val api: LaporFasilitasApi = Retrofit.Builder()
        .baseUrl(ApiConfig.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(LaporFasilitasApi::class.java)

    private val caller = ApiCaller(json)

    val authRepository by lazy { AuthRepository(api, caller, tokenStore) }

    private val mediaRepository by lazy { MediaRepository(api, caller, ImageCompressor(appContext)) }

    val reportRepository by lazy { ReportRepository(api, caller, mediaRepository) }

    val reportFeed: ReportFeed by lazy { RepositoryReportFeed(reportRepository) }

    val myReportsSource: MyReportsSource by lazy { RepositoryMyReportsSource(reportRepository) }

    val profileSource: ProfileSource by lazy { RepositoryProfileSource(authRepository) }

    val reportDetailSource: ReportDetailSource by lazy { RepositoryReportDetailSource(reportRepository) }

    val resubmitSource: ResubmitSource by lazy { RepositoryResubmitSource(reportRepository) }

    val locationSource: LocationSource by lazy { FusedLocationSource(appContext) }

    val cameraPhotoStore by lazy { CameraPhotoStore(appContext) }

    // Never log bodies: they contain passwords and tokens.
    private fun loggingInterceptor() = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.HEADERS
        redactHeader("Authorization")
    }
}

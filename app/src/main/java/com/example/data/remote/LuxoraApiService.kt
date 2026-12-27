package com.example.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class HealthResponse(
    val status: String? = null,
    val service: String? = null,
    val database: String? = null,
    val mode: String? = null,
    val timestamp: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthRegisterRequest(
    val fullName: String,
    val email: String,
    val password: String,
    val referralCode: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthLoginRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordRequest(
    val email: String
)

@JsonClass(generateAdapter = true)
data class SandboxTransactionRequest(
    val amountPaise: Long,
    val paymentRail: String,
    val idempotencyKey: String,
    val description: String
)

@JsonClass(generateAdapter = true)
data class ApiMessageResponse(
    val ok: Boolean = false,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class LeaderboardEntryDto(
    val rank: Int = 0,
    val uidMasked: String = "",
    val displayName: String = "",
    val totalPaise: String = "0"
)

@JsonClass(generateAdapter = true)
data class LeaderboardResponse(
    val ok: Boolean = false,
    val sandbox: Boolean = true,
    val updatedAt: String? = null,
    val nextRefreshAt: String? = null,
    val entries: List<LeaderboardEntryDto> = emptyList(),
    val note: String? = null
)

interface LuxoraApiService {
    @GET("health")
    suspend fun checkHealth(): Response<HealthResponse>

    @GET("api/v1/leaderboard/top10")
    suspend fun getTopTenLeaderboard(): Response<LeaderboardResponse>

    @POST("api/v1/auth/register")
    suspend fun register(@Body body: AuthRegisterRequest): Response<ApiMessageResponse>

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: AuthLoginRequest): Response<ApiMessageResponse>

    @POST("api/v1/auth/forgot-password")
    suspend fun forgotPassword(@Body body: ForgotPasswordRequest): Response<ApiMessageResponse>

    @POST("api/v1/transactions/sandbox-deposit")
    suspend fun submitSandboxDeposit(
        @Header("Authorization") bearer: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: SandboxTransactionRequest
    ): Response<ApiMessageResponse>

    @POST("api/v1/transactions/sandbox-withdraw")
    suspend fun submitSandboxWithdraw(
        @Header("Authorization") bearer: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: SandboxTransactionRequest
    ): Response<ApiMessageResponse>
}

object LuxoraApiClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    fun create(baseUrl: String): LuxoraApiService {
        val safeUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(safeUrl)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(LuxoraApiService::class.java)
    }
}

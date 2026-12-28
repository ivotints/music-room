package com.musicroom.android.data.remote

import kotlinx.serialization.Serializable
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val displayName: String,
)

@Serializable
data class GoogleRequest(val idToken: String)

@Serializable
data class AuthTokensResponse(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val expiresInSeconds: Long,
    val user: AuthUserSummary,
)

@Serializable
data class AuthUserSummary(
    val id: String,
    val email: String,
    val displayName: String,
    val emailVerified: Boolean,
    val linkedProviders: List<String>,
)

@Serializable
data class MessageResponse(val message: String)

interface AuthApi {
    @POST("api/v1/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthUserSummary

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthTokensResponse

    @POST("api/v1/auth/google")
    suspend fun google(@Body body: GoogleRequest): AuthTokensResponse

    @POST("api/v1/auth/refresh")
    fun refresh(@Body body: RefreshRequest): Call<AuthTokensResponse>

    @POST("api/v1/auth/logout")
    suspend fun logout(@Body body: RefreshRequest): MessageResponse
}

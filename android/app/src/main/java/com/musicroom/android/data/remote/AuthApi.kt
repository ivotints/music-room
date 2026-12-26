package com.musicroom.android.data.remote

import kotlinx.serialization.Serializable
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class TokensResponse(val accessToken: String, val refreshToken: String)

interface AuthApi {
    @POST("api/v1/auth/refresh")
    fun refresh(@Body body: RefreshRequest): Call<TokensResponse>
}

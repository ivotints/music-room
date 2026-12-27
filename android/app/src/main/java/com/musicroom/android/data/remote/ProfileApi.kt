package com.musicroom.android.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH

@Serializable
data class ProfileResponse(
    val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val emailVerified: Boolean = false,
    val publicBio: String? = null,
    val avatarUrl: String? = null,
    val friendsInfo: String? = null,
    val privateInfo: String? = null,
    val musicPreferences: List<String> = emptyList(),
    val version: Long = 0,
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class ProfileUpdateRequest(
    val displayName: String,
    val publicBio: String?,
    val avatarUrl: String?,
    val friendsInfo: String?,
    val privateInfo: String?,
    val musicPreferences: List<String>,
)

interface ProfileApi {
    @GET("api/v1/me")
    suspend fun getProfile(): ProfileResponse

    @PATCH("api/v1/me")
    suspend fun updateProfile(@Body request: ProfileUpdateRequest): ProfileResponse
}

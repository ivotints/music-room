package com.musicroom.android.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

@Serializable
data class PlaybackCommandRequest(
    val action: String,
    val trackId: String? = null,
    val positionMs: Long? = null,
)

@Serializable
data class PlaybackStateUpdateRequest(
    val trackId: String? = null,
    val isPlaying: Boolean,
    val positionMs: Long,
)

@Serializable
data class DevicePlaybackStateResponse(
    val deviceId: String,
    val ownerId: String,
    val deviceName: String,
    val platform: String,
    val currentTrack: TrackResponse? = null,
    val isPlaying: Boolean,
    val positionMs: Long,
    val updatedBy: String? = null,
    val updatedAt: String,
)

@Serializable
data class DeviceDelegationResponse(
    val deviceId: String,
    val delegateUserId: String,
    val delegateEmail: String,
    val delegateDisplayName: String,
    val createdAt: String,
)

@Serializable
data class DelegatedDeviceResponse(
    val deviceId: String,
    val ownerId: String,
    val ownerDisplayName: String,
    val deviceName: String,
    val platform: String,
    val state: DevicePlaybackStateResponse,
)

interface DelegationApi {
    @GET("api/v1/delegations/devices")
    suspend fun listDelegatedToMe(): List<DelegatedDeviceResponse>

    @GET("api/v1/devices/{deviceId}/delegations")
    suspend fun listDeviceDelegations(
        @Path("deviceId") deviceId: String,
    ): List<DeviceDelegationResponse>

    @POST("api/v1/devices/{deviceId}/delegations/{friendUserId}")
    suspend fun grant(
        @Path("deviceId") deviceId: String,
        @Path("friendUserId") friendUserId: String,
    ): List<DeviceDelegationResponse>

    @DELETE("api/v1/devices/{deviceId}/delegations/{friendUserId}")
    suspend fun revoke(
        @Path("deviceId") deviceId: String,
        @Path("friendUserId") friendUserId: String,
    ): List<DeviceDelegationResponse>

    @GET("api/v1/devices/{deviceId}/playback")
    suspend fun getState(
        @Path("deviceId") deviceId: String,
    ): DevicePlaybackStateResponse

    @POST("api/v1/devices/{deviceId}/playback/command")
    suspend fun sendCommand(
        @Path("deviceId") deviceId: String,
        @Body request: PlaybackCommandRequest,
    ): DevicePlaybackStateResponse

    @PUT("api/v1/devices/{deviceId}/playback/state")
    suspend fun updateState(
        @Path("deviceId") deviceId: String,
        @Body request: PlaybackStateUpdateRequest,
    ): DevicePlaybackStateResponse
}

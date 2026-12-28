package com.musicroom.android.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

@Serializable
data class DeviceRegisterRequest(
    val clientDeviceId: String,
    val name: String,
    val platform: String,
    val appVersion: String? = null,
)

@Serializable
data class DeviceUpdateRequest(
    val name: String? = null,
    val platform: String? = null,
    val appVersion: String? = null,
)

@Serializable
data class DeviceResponse(
    val id: String,
    val clientDeviceId: String,
    val name: String,
    val platform: String,
    val appVersion: String? = null,
    val lastSeenAt: String,
    val createdAt: String,
)

interface DevicesApi {
    @GET("api/v1/devices")
    suspend fun listDevices(): List<DeviceResponse>

    @POST("api/v1/devices")
    suspend fun registerDevice(
        @Body request: DeviceRegisterRequest,
    ): DeviceResponse

    @PATCH("api/v1/devices/{id}")
    suspend fun updateDevice(
        @Path("id") id: String,
        @Body request: DeviceUpdateRequest,
    ): DeviceResponse

    @DELETE("api/v1/devices/{id}")
    suspend fun deleteDevice(
        @Path("id") id: String,
    )
}

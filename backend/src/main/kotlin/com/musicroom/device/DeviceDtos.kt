package com.musicroom.device

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class DeviceRegisterRequest(
    @field:NotBlank
    @field:Size(max = 128)
    val clientDeviceId: String,

    @field:NotBlank
    @field:Size(max = 128)
    val name: String,

    @field:NotBlank
    @field:Size(max = 32)
    val platform: String,

    @field:Size(max = 32)
    val appVersion: String? = null,
)

data class DeviceUpdateRequest(
    @field:Size(max = 128)
    val name: String? = null,

    @field:Size(max = 32)
    val platform: String? = null,

    @field:Size(max = 32)
    val appVersion: String? = null,
)

data class DeviceResponse(
    val id: UUID,
    val clientDeviceId: String,
    val name: String,
    val platform: String,
    val appVersion: String?,
    val lastSeenAt: Instant,
    val createdAt: Instant,
)

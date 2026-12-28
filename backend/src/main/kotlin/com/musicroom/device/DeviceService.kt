package com.musicroom.device

import com.musicroom.common.error.ApiException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class DeviceService(
    private val deviceRepository: DeviceRepository,
) {
    @Transactional
    fun register(userId: UUID, request: DeviceRegisterRequest): DeviceResponse {
        val now = Instant.now()
        val existing = deviceRepository.findByUserIdAndClientDeviceId(
            userId,
            request.clientDeviceId,
        )

        val device = if (existing == null) {
            DeviceEntity(
                userId = userId,
                clientDeviceId = request.clientDeviceId,
                name = request.name,
                platform = request.platform,
                appVersion = request.appVersion,
                lastSeenAt = now,
            )
        } else {
            existing.name = request.name
            existing.platform = request.platform
            existing.appVersion = request.appVersion
            existing.lastSeenAt = now
            existing
        }

        return toResponse(deviceRepository.save(device))
    }

    @Transactional(readOnly = true)
    fun list(userId: UUID): List<DeviceResponse> =
        deviceRepository.findByUserIdOrderByLastSeenAtDesc(userId).map(::toResponse)

    @Transactional
    fun update(
        userId: UUID,
        deviceId: UUID,
        request: DeviceUpdateRequest,
    ): DeviceResponse {
        val device = findDevice(userId, deviceId)
        request.name?.let { device.name = it.trim() }
        request.platform?.let { device.platform = it.trim() }
        if (request.appVersion != null) {
            device.appVersion = request.appVersion.trim().ifBlank { null }
        }
        device.lastSeenAt = Instant.now()
        return toResponse(deviceRepository.save(device))
    }

    @Transactional
    fun delete(userId: UUID, deviceId: UUID) {
        val device = findDevice(userId, deviceId)
        deviceRepository.delete(device)
    }

    private fun findDevice(userId: UUID, deviceId: UUID): DeviceEntity =
        deviceRepository.findByIdAndUserId(deviceId, userId)
            ?: throw ApiException(HttpStatus.NOT_FOUND, "DEVICE_NOT_FOUND", "Device not found")

    private fun toResponse(device: DeviceEntity): DeviceResponse =
        DeviceResponse(
            id = device.id,
            clientDeviceId = device.clientDeviceId,
            name = device.name,
            platform = device.platform,
            appVersion = device.appVersion,
            lastSeenAt = device.lastSeenAt,
            createdAt = device.createdAt,
        )
}

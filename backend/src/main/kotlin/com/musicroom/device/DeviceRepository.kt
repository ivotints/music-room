package com.musicroom.device

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DeviceRepository : JpaRepository<DeviceEntity, UUID> {
    fun findByUserIdAndClientDeviceId(
        userId: UUID,
        clientDeviceId: String,
    ): DeviceEntity?

    fun findByIdAndUserId(id: UUID, userId: UUID): DeviceEntity?

    fun findByUserIdOrderByLastSeenAtDesc(userId: UUID): List<DeviceEntity>
}

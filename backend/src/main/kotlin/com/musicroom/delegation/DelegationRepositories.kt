package com.musicroom.delegation

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DeviceDelegationRepository : JpaRepository<DeviceDelegationEntity, DeviceDelegationId> {
    fun existsByDeviceIdAndDelegateUserId(deviceId: UUID, delegateUserId: UUID): Boolean
    fun findByDeviceIdOrderByCreatedAtAsc(deviceId: UUID): List<DeviceDelegationEntity>
    fun findByDelegateUserIdOrderByCreatedAtDesc(delegateUserId: UUID): List<DeviceDelegationEntity>
    fun deleteByDeviceIdAndDelegateUserId(deviceId: UUID, delegateUserId: UUID)
}

interface DevicePlaybackStateRepository : JpaRepository<DevicePlaybackStateEntity, UUID>

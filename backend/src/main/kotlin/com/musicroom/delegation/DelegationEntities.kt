package com.musicroom.delegation

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import java.io.Serializable
import java.time.Instant
import java.util.UUID

data class DeviceDelegationId(
    var deviceId: UUID = UUID.randomUUID(),
    var delegateUserId: UUID = UUID.randomUUID(),
) : Serializable

@Entity
@IdClass(DeviceDelegationId::class)
@Table(name = "device_delegations")
class DeviceDelegationEntity(
    @Id
    @Column(name = "device_id", nullable = false)
    val deviceId: UUID,

    @Id
    @Column(name = "delegate_user_id", nullable = false)
    val delegateUserId: UUID,

    @Column(name = "owner_id", nullable = false)
    val ownerId: UUID,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
)

@Entity
@Table(name = "device_playback_states")
class DevicePlaybackStateEntity(
    @Id
    @Column(name = "device_id", nullable = false)
    val deviceId: UUID,

    @Column(name = "current_track_id")
    var currentTrackId: UUID? = null,

    @Column(name = "is_playing", nullable = false)
    var isPlaying: Boolean = false,

    @Column(name = "position_ms", nullable = false)
    var positionMs: Long = 0L,

    @Column(name = "updated_by")
    var updatedBy: UUID? = null,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is DevicePlaybackStateEntity && deviceId == other.deviceId)

    override fun hashCode(): Int = deviceId.hashCode()
}

package com.musicroom.device

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "devices")
class DeviceEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    @Column(name = "user_id", nullable = false)
    val userId: UUID,

    @Column(name = "client_device_id", nullable = false, length = 128)
    var clientDeviceId: String,

    @Column(name = "name", nullable = false, length = 128)
    var name: String,

    @Column(name = "platform", nullable = false, length = 32)
    var platform: String,

    @Column(name = "app_version", length = 32)
    var appVersion: String? = null,

    @Column(name = "last_seen_at", nullable = false)
    var lastSeenAt: Instant = Instant.now(),

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is DeviceEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}

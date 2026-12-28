package com.musicroom.event

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

enum class EventVisibility { PUBLIC, PRIVATE }

enum class VoteLicense { EVERYONE, INVITED, GEO }

@Entity
@Table(name = "events")
class EventEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    @Column(name = "owner_id", nullable = false)
    val ownerId: UUID,

    @Column(name = "title", nullable = false, length = 255)
    var title: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 16)
    var visibility: EventVisibility,

    @Enumerated(EnumType.STRING)
    @Column(name = "vote_license", nullable = false, length = 16)
    var voteLicense: VoteLicense,

    @Column(name = "latitude")
    var latitude: Double? = null,

    @Column(name = "longitude")
    var longitude: Double? = null,

    @Column(name = "radius_meters")
    var radiusMeters: Int? = null,

    @Column(name = "starts_at")
    var startsAt: Instant? = null,

    @Column(name = "ends_at")
    var endsAt: Instant? = null,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is EventEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}

package com.musicroom.friend

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

enum class FriendshipStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
}

@Entity
@Table(name = "friendships")
class FriendshipEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    @Column(name = "requester_id", nullable = false)
    var requesterId: UUID,

    @Column(name = "addressee_id", nullable = false)
    var addresseeId: UUID,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    var status: FriendshipStatus,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is FriendshipEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}

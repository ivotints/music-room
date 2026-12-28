package com.musicroom.event

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import java.io.Serializable
import java.time.Instant
import java.util.UUID

data class EventTrackId(
    var eventId: UUID = UUID.randomUUID(),
    var trackId: UUID = UUID.randomUUID(),
) : Serializable

@Entity
@IdClass(EventTrackId::class)
@Table(name = "event_tracks")
class EventTrackEntity(
    @Id
    @Column(name = "event_id", nullable = false)
    val eventId: UUID,

    @Id
    @Column(name = "track_id", nullable = false)
    val trackId: UUID,

    @Column(name = "position", nullable = false)
    var position: Int,

    @Column(name = "added_by", nullable = false)
    val addedBy: UUID,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
)

data class EventVoteId(
    var eventId: UUID = UUID.randomUUID(),
    var trackId: UUID = UUID.randomUUID(),
    var userId: UUID = UUID.randomUUID(),
) : Serializable

@Entity
@IdClass(EventVoteId::class)
@Table(name = "event_votes")
class EventVoteEntity(
    @Id
    @Column(name = "event_id", nullable = false)
    val eventId: UUID,

    @Id
    @Column(name = "track_id", nullable = false)
    val trackId: UUID,

    @Id
    @Column(name = "user_id", nullable = false)
    val userId: UUID,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
)

data class EventInviteId(
    var eventId: UUID = UUID.randomUUID(),
    var userId: UUID = UUID.randomUUID(),
) : Serializable

@Entity
@IdClass(EventInviteId::class)
@Table(name = "event_invites")
class EventInviteEntity(
    @Id
    @Column(name = "event_id", nullable = false)
    val eventId: UUID,

    @Id
    @Column(name = "user_id", nullable = false)
    val userId: UUID,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
)

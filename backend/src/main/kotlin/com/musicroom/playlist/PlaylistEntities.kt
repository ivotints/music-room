package com.musicroom.playlist

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.io.Serializable
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

enum class PlaylistVisibility { PUBLIC, PRIVATE }

enum class PlaylistEditLicense { EVERYONE, INVITED }

@Entity
@Table(name = "playlists")
class PlaylistEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    @Column(name = "owner_id", nullable = false)
    val ownerId: UUID,

    @Column(name = "title", nullable = false, length = 255)
    var title: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 16)
    var visibility: PlaylistVisibility = PlaylistVisibility.PUBLIC,

    @Enumerated(EnumType.STRING)
    @Column(name = "edit_license", nullable = false, length = 16)
    var editLicense: PlaylistEditLicense = PlaylistEditLicense.EVERYONE,

    @Version
    @Column(name = "version", nullable = false)
    var version: Long = 0,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is PlaylistEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}

data class PlaylistTrackId(
    var playlistId: UUID = UUID.randomUUID(),
    var trackId: UUID = UUID.randomUUID(),
) : Serializable

@Entity
@IdClass(PlaylistTrackId::class)
@Table(name = "playlist_tracks")
class PlaylistTrackEntity(
    @Id
    @Column(name = "playlist_id", nullable = false)
    val playlistId: UUID,

    @Id
    @Column(name = "track_id", nullable = false)
    val trackId: UUID,

    @Column(name = "position", nullable = false, precision = 38, scale = 18)
    var position: BigDecimal,

    @Column(name = "added_by", nullable = false)
    val addedBy: UUID,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
)

data class PlaylistInviteId(
    var playlistId: UUID = UUID.randomUUID(),
    var userId: UUID = UUID.randomUUID(),
) : Serializable

@Entity
@IdClass(PlaylistInviteId::class)
@Table(name = "playlist_invites")
class PlaylistInviteEntity(
    @Id
    @Column(name = "playlist_id", nullable = false)
    val playlistId: UUID,

    @Id
    @Column(name = "user_id", nullable = false)
    val userId: UUID,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
)

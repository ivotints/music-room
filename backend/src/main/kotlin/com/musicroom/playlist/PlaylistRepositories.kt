package com.musicroom.playlist

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.UUID

interface PlaylistRepository : JpaRepository<PlaylistEntity, UUID> {
    fun findAllByOwnerIdOrderByCreatedAtDesc(ownerId: UUID): List<PlaylistEntity>
    fun findAllByOrderByCreatedAtDesc(): List<PlaylistEntity>
}

interface PlaylistTrackRepository : JpaRepository<PlaylistTrackEntity, PlaylistTrackId> {
    @Query(
        """
        SELECT p FROM PlaylistTrackEntity p
        WHERE p.playlistId = :playlistId
        ORDER BY p.position ASC, p.createdAt ASC, p.trackId ASC
        """,
    )
    fun findByPlaylistIdOrdered(playlistId: UUID): List<PlaylistTrackEntity>

    fun existsByPlaylistIdAndTrackId(playlistId: UUID, trackId: UUID): Boolean

    fun findByPlaylistIdAndTrackId(playlistId: UUID, trackId: UUID): PlaylistTrackEntity?
}

interface PlaylistInviteRepository : JpaRepository<PlaylistInviteEntity, PlaylistInviteId> {
    fun existsByPlaylistIdAndUserId(playlistId: UUID, userId: UUID): Boolean
    fun findByPlaylistId(playlistId: UUID): List<PlaylistInviteEntity>
    fun deleteByPlaylistIdAndUserId(playlistId: UUID, userId: UUID)
}

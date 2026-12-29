package com.musicroom.playlist

import com.musicroom.common.error.ApiException
import com.musicroom.track.TrackEntity
import com.musicroom.track.TrackRepository
import com.musicroom.track.TrackResponse
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Component
class PlaylistSnapshotLoader(
    private val playlistRepository: PlaylistRepository,
    private val playlistTrackRepository: PlaylistTrackRepository,
    private val playlistInviteRepository: PlaylistInviteRepository,
    private val trackRepository: TrackRepository,
) {
    @Transactional(readOnly = true)
    fun load(playlistId: UUID): PlaylistResponse {
        val playlist = playlistRepository.findById(playlistId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "PLAYLIST_NOT_FOUND", "Playlist not found")
        }
        val playlistTracks = playlistTrackRepository.findByPlaylistIdOrdered(playlistId)
        val invitedUserIds = playlistInviteRepository.findByPlaylistId(playlistId).map { it.userId }
        val tracksById = trackRepository.findAllById(
            playlistTracks.map { it.trackId },
        ).associateBy { it.id }

        return PlaylistResponse(
            id = playlist.id,
            ownerId = playlist.ownerId,
            title = playlist.title,
            visibility = playlist.visibility,
            editLicense = playlist.editLicense,
            invitedUserIds = invitedUserIds,
            version = playlist.version,
            tracks = playlistTracks.map { playlistTrack ->
                val track = tracksById[playlistTrack.trackId]
                    ?: throw ApiException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "PLAYLIST_TRACK_MISSING",
                        "Playlist track is missing",
                    )
                PlaylistTrackResponse(
                    track = track.toResponse(),
                    position = playlistTrack.position,
                    addedBy = playlistTrack.addedBy,
                    createdAt = playlistTrack.createdAt,
                )
            },
            createdAt = playlist.createdAt,
            updatedAt = playlist.updatedAt,
        )
    }

    private fun TrackEntity.toResponse(): TrackResponse =
        TrackResponse(
            id = id,
            title = title,
            artist = artist,
            mediaPath = mediaPath,
            durationMs = durationMs,
            license = license,
            sourceUrl = sourceUrl,
            createdAt = createdAt,
        )
}

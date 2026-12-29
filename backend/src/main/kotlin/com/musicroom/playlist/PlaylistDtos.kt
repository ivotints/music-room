package com.musicroom.playlist

import com.musicroom.track.TrackResponse
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class PlaylistCreateRequest(
    @field:NotBlank
    @field:Size(max = 255)
    val title: String,
    val visibility: PlaylistVisibility = PlaylistVisibility.PUBLIC,
    val editLicense: PlaylistEditLicense = PlaylistEditLicense.EVERYONE,
)

data class PlaylistUpdateRequest(
    @field:NotBlank
    @field:Size(max = 255)
    val title: String,
    val visibility: PlaylistVisibility? = null,
    val editLicense: PlaylistEditLicense? = null,
    @field:Min(0)
    val version: Long,
)

data class PlaylistTrackAddRequest(
    val trackId: UUID,
    val beforeTrackId: UUID? = null,
    val afterTrackId: UUID? = null,
    @field:Min(0)
    val version: Long,
)

data class PlaylistTrackMoveRequest(
    val beforeTrackId: UUID? = null,
    val afterTrackId: UUID? = null,
    @field:Min(0)
    val version: Long,
)

data class PlaylistTrackResponse(
    val track: TrackResponse,
    val position: BigDecimal,
    val addedBy: UUID,
    val createdAt: Instant,
)

data class PlaylistResponse(
    val id: UUID,
    val ownerId: UUID,
    val title: String,
    val visibility: PlaylistVisibility = PlaylistVisibility.PUBLIC,
    val editLicense: PlaylistEditLicense = PlaylistEditLicense.EVERYONE,
    val invitedUserIds: List<UUID> = emptyList(),
    val version: Long,
    val tracks: List<PlaylistTrackResponse>,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class PlaylistConflictResponse(
    val code: String = "PLAYLIST_CONFLICT",
    val message: String = "Playlist was modified concurrently, please retry with fresh state",
    val playlist: PlaylistResponse,
    val timestamp: Instant = Instant.now(),
)

package com.musicroom.playlist

import com.musicroom.auth.AuthPrincipal
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/playlists")
@Tag(name = "Playlists", description = "Collaborative Music Playlist Editor")
class PlaylistController(
    private val playlistService: PlaylistService,
) {
    @GetMapping
    fun list(
        @AuthenticationPrincipal principal: AuthPrincipal,
    ): List<PlaylistResponse> =
        playlistService.list(principal.userId)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @Valid @RequestBody request: PlaylistCreateRequest,
    ): PlaylistResponse =
        playlistService.create(principal.userId, request)

    @GetMapping("/{id}")
    fun get(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
    ): PlaylistResponse =
        playlistService.get(principal.userId, id)

    @PatchMapping("/{id}")
    fun update(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
        @Valid @RequestBody request: PlaylistUpdateRequest,
    ): PlaylistResponse =
        playlistService.update(principal.userId, id, request)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
        @RequestParam version: Long,
    ) {
        playlistService.delete(principal.userId, id, version)
    }

    @PostMapping("/{id}/tracks")
    fun addTrack(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
        @Valid @RequestBody request: PlaylistTrackAddRequest,
    ): PlaylistResponse =
        playlistService.addTrack(principal.userId, id, request)

    @DeleteMapping("/{id}/tracks/{trackId}")
    fun removeTrack(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
        @PathVariable trackId: UUID,
        @RequestParam version: Long,
    ): PlaylistResponse =
        playlistService.removeTrack(principal.userId, id, trackId, version)

    @PutMapping("/{id}/tracks/{trackId}/position")
    fun moveTrack(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
        @PathVariable trackId: UUID,
        @Valid @RequestBody request: PlaylistTrackMoveRequest,
    ): PlaylistResponse =
        playlistService.moveTrack(principal.userId, id, trackId, request)

    @PostMapping("/{id}/invite/{userId}")
    fun invite(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
        @PathVariable userId: UUID,
    ): PlaylistResponse =
        playlistService.invite(principal.userId, id, userId)

    @DeleteMapping("/{id}/invite/{userId}")
    fun uninvite(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
        @PathVariable userId: UUID,
    ): PlaylistResponse =
        playlistService.uninvite(principal.userId, id, userId)
}

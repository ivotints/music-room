package com.musicroom.event

import com.musicroom.auth.AuthPrincipal
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/events")
@Tag(name = "Events", description = "Music Track Vote events")
class EventController(
    private val eventService: EventService,
) {
    @GetMapping
    fun list(
        @AuthenticationPrincipal principal: AuthPrincipal,
    ): List<EventResponse> =
        eventService.list(principal.userId)

    @PostMapping
    fun create(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @Valid @RequestBody request: EventCreateRequest,
    ): EventResponse =
        eventService.create(principal.userId, request)

    @GetMapping("/{id}")
    fun get(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
    ): EventResponse =
        eventService.get(principal.userId, id)

    @PostMapping("/{id}/invite/{userId}")
    fun invite(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
        @PathVariable userId: UUID,
    ) {
        eventService.invite(principal.userId, id, userId)
    }

    @GetMapping("/{id}/queue")
    fun queue(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
    ): EventQueueResponse =
        eventService.queue(principal.userId, id)

    @PostMapping("/{id}/vote/{trackId}")
    fun vote(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
        @PathVariable trackId: UUID,
        @Valid @RequestBody(required = false) request: VoteRequest?,
    ): EventQueueResponse =
        eventService.vote(principal.userId, id, trackId, request ?: VoteRequest())

    @DeleteMapping("/{id}/vote/{trackId}")
    fun unvote(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
        @PathVariable trackId: UUID,
    ): EventQueueResponse =
        eventService.unvote(principal.userId, id, trackId)
}

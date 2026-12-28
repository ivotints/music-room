package com.musicroom.track

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/tracks")
@Tag(name = "Tracks", description = "Track catalog and search")
class TrackController(
    private val trackService: TrackService,
) {
    @GetMapping
    @Operation(summary = "List or search tracks")
    fun list(
        @RequestParam(required = false) q: String?,
    ): List<TrackResponse> =
        trackService.list(q)

    @GetMapping("/{id}")
    @Operation(summary = "Get a track")
    fun get(
        @PathVariable id: UUID,
    ): TrackResponse =
        trackService.get(id)
}

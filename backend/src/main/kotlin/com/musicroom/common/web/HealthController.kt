package com.musicroom.common.web

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Health", description = "Service health check")
class HealthController {
    data class HealthResponse(
        val status: String,
        val service: String,
        val timestamp: Instant,
    )

    @GetMapping
    @Operation(summary = "Check API liveness")
    fun health(): HealthResponse = HealthResponse(
        status = "ok",
        service = "music-room-backend",
        timestamp = Instant.now(),
    )
}

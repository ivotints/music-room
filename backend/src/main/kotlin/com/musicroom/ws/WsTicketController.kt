package com.musicroom.ws

import com.musicroom.auth.AuthPrincipal
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/ws-ticket")
@Tag(name = "WebSocket", description = "Single-use WebSocket authentication tickets")
class WsTicketController(
    private val ticketService: WsTicketService,
) {
    @PostMapping
    @Operation(summary = "Create a single-use WebSocket ticket")
    fun create(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @RequestBody(required = false) request: WsTicketRequest?,
    ): WsTicketResponse =
        ticketService.create(principal.userId, request?.deviceId)
}

package com.musicroom.delegation

import com.musicroom.auth.AuthPrincipal
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Delegation", description = "Music Control Delegation across user devices")
class DelegationController(
    private val delegationService: DelegationService,
) {
    @GetMapping("/delegations/devices")
    fun listDelegatedToMe(
        @AuthenticationPrincipal principal: AuthPrincipal,
    ): List<DelegatedDeviceResponse> =
        delegationService.listDelegatedToMe(principal.userId)

    @GetMapping("/devices/{deviceId}/delegations")
    fun listDeviceDelegations(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable deviceId: UUID,
    ): List<DeviceDelegationResponse> =
        delegationService.listDeviceDelegations(principal.userId, deviceId)

    @PostMapping("/devices/{deviceId}/delegations/{friendUserId}")
    fun grant(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable deviceId: UUID,
        @PathVariable friendUserId: UUID,
    ): List<DeviceDelegationResponse> =
        delegationService.grant(principal.userId, deviceId, friendUserId)

    @DeleteMapping("/devices/{deviceId}/delegations/{friendUserId}")
    fun revoke(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable deviceId: UUID,
        @PathVariable friendUserId: UUID,
    ): List<DeviceDelegationResponse> =
        delegationService.revoke(principal.userId, deviceId, friendUserId)

    @GetMapping("/devices/{deviceId}/playback")
    fun getState(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable deviceId: UUID,
    ): DevicePlaybackStateResponse =
        delegationService.getState(principal.userId, deviceId)

    @PostMapping("/devices/{deviceId}/playback/command")
    fun sendCommand(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable deviceId: UUID,
        @Valid @RequestBody request: PlaybackCommandRequest,
    ): DevicePlaybackStateResponse =
        delegationService.sendCommand(principal.userId, deviceId, request)

    @PutMapping("/devices/{deviceId}/playback/state")
    fun updateState(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable deviceId: UUID,
        @Valid @RequestBody request: PlaybackStateUpdateRequest,
    ): DevicePlaybackStateResponse =
        delegationService.updateState(principal.userId, deviceId, request)
}

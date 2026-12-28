package com.musicroom.device

import com.musicroom.auth.AuthPrincipal
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/devices")
@Tag(name = "Devices", description = "Device registration and management")
class DeviceController(
    private val deviceService: DeviceService,
) {
    @GetMapping
    @Operation(summary = "List authenticated user's devices")
    fun list(
        @AuthenticationPrincipal principal: AuthPrincipal,
    ): List<DeviceResponse> =
        deviceService.list(principal.userId)

    @PostMapping
    @Operation(summary = "Register or update a device")
    fun register(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @Valid @RequestBody request: DeviceRegisterRequest,
    ): DeviceResponse =
        deviceService.register(principal.userId, request)

    @PatchMapping("/{id}")
    @Operation(summary = "Update a device and its last-seen timestamp")
    fun update(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
        @Valid @RequestBody request: DeviceUpdateRequest,
    ): DeviceResponse =
        deviceService.update(principal.userId, id, request)

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a device")
    fun delete(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
    ) {
        deviceService.delete(principal.userId, id)
    }
}

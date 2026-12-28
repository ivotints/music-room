package com.musicroom.user

import com.musicroom.auth.AuthPrincipal
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Profiles", description = "Current-user profile and privacy-filtered public profiles")
class ProfileController(
    private val profileService: ProfileService,
) {
    @GetMapping("/me")
    @Operation(summary = "Get the authenticated user's complete profile")
    fun getMe(@AuthenticationPrincipal principal: AuthPrincipal): ProfileResponse =
        profileService.getMe(principal.userId)

    @PatchMapping("/me")
    @Operation(summary = "Update the authenticated user's profile")
    fun updateMe(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @Valid @RequestBody request: ProfileUpdateRequest,
    ): ProfileResponse =
        profileService.updateMe(principal.userId, request)

    @GetMapping("/users/{id}")
    @Operation(summary = "Get a privacy-filtered profile")
    fun getUser(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable id: UUID,
    ): ProfileResponse =
        profileService.getPublicProfile(principal.userId, id)
}

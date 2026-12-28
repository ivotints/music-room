package com.musicroom.user

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class ProfileResponse(
    val id: UUID,
    val email: String?,
    val displayName: String,
    val emailVerified: Boolean?,
    val publicBio: String?,
    val avatarUrl: String?,
    val friendsInfo: String?,
    val privateInfo: String?,
    val musicPreferences: List<String>,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class ProfileUpdateRequest(
    @field:Size(min = 2, max = 100)
    val displayName: String? = null,

    val publicBio: String? = null,

    @field:Size(max = 500)
    val avatarUrl: String? = null,

    val friendsInfo: String? = null,

    val privateInfo: String? = null,

    val musicPreferences: List<@NotBlank String>? = null,
)

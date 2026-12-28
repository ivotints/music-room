package com.musicroom.friend

import java.time.Instant
import java.util.UUID

data class FriendUserResponse(
    val id: UUID,
    val displayName: String,
    val avatarUrl: String?,
)

data class FriendshipResponse(
    val id: UUID,
    val status: FriendshipStatus,
    val requester: FriendUserResponse,
    val addressee: FriendUserResponse,
    val createdAt: Instant,
    val updatedAt: Instant,
)

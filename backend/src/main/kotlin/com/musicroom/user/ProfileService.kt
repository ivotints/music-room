package com.musicroom.user

import com.musicroom.common.error.ApiException
import com.musicroom.friend.FriendshipRepository
import com.musicroom.friend.FriendshipStatus
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ProfileService(
    private val userRepository: UserRepository,
    private val friendshipRepository: FriendshipRepository,
) {
    @Transactional(readOnly = true)
    fun getMe(userId: UUID): ProfileResponse {
        val user = findUser(userId)
        return toResponse(user, includePrivate = true)
    }

    @Transactional(readOnly = true)
    fun getPublicProfile(viewerId: UUID, targetId: UUID): ProfileResponse {
        val target = findUser(targetId)
        if (viewerId == targetId) {
            return toResponse(target, includePrivate = true)
        }

        val isFriend = friendshipRepository.findByUserPair(viewerId, targetId)
            ?.status == FriendshipStatus.ACCEPTED

        return toResponse(
            user = target,
            includePrivate = false,
            includeFriends = isFriend,
        )
    }

    @Transactional
    fun updateMe(userId: UUID, request: ProfileUpdateRequest): ProfileResponse {
        val user = findUser(userId)
        val now = Instant.now()

        request.displayName?.let {
            user.displayName = it.trim()
        }
        user.publicBio = request.publicBio?.trim()?.ifBlank { null }
        user.avatarUrl = request.avatarUrl?.trim()?.ifBlank { null }
        user.friendsInfo = request.friendsInfo?.trim()?.ifBlank { null }
        user.privateInfo = request.privateInfo?.trim()?.ifBlank { null }
        request.musicPreferences?.let { preferences ->
            if (preferences.any { it.length > 64 }) {
                throw ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_MUSIC_PREFERENCE",
                    "Music preference must be at most 64 characters",
                )
            }
            user.musicPreferences.clear()
            user.musicPreferences.addAll(preferences.map(String::trim).filter(String::isNotBlank).distinct())
        }

        user.updatedAt = now
        userRepository.save(user)
        return toResponse(user, includePrivate = true)
    }

    private fun findUser(userId: UUID): UserEntity =
        userRepository.findById(userId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found")
        }

    private fun toResponse(
        user: UserEntity,
        includePrivate: Boolean,
        includeFriends: Boolean = false,
    ): ProfileResponse =
        ProfileResponse(
            id = user.id,
            email = if (includePrivate) user.email else null,
            displayName = user.displayName,
            emailVerified = if (includePrivate) user.emailVerified else null,
            publicBio = user.publicBio,
            avatarUrl = user.avatarUrl,
            friendsInfo = if (includePrivate || includeFriends) user.friendsInfo else null,
            privateInfo = if (includePrivate) user.privateInfo else null,
            musicPreferences = user.musicPreferences.sorted(),
            version = user.version,
            createdAt = user.createdAt,
            updatedAt = user.updatedAt,
        )
}

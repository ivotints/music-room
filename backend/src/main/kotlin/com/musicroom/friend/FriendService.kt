package com.musicroom.friend

import com.musicroom.common.error.ApiException
import com.musicroom.user.UserEntity
import com.musicroom.user.UserRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class FriendService(
    private val friendshipRepository: FriendshipRepository,
    private val userRepository: UserRepository,
) {
    @Transactional
    fun sendRequest(userId: UUID, targetUserId: UUID): FriendshipResponse {
        if (userId == targetUserId) {
            throw ApiException(
                HttpStatus.BAD_REQUEST,
                "CANNOT_FRIEND_SELF",
                "You cannot send a friend request to yourself",
            )
        }

        findUser(targetUserId)
        val existing = friendshipRepository.findByUserPair(userId, targetUserId)
        val now = Instant.now()

        if (existing != null) {
            when (existing.status) {
                FriendshipStatus.ACCEPTED ->
                    throw ApiException(
                        HttpStatus.CONFLICT,
                        "FRIENDSHIP_ALREADY_EXISTS",
                        "Users are already friends",
                    )
                FriendshipStatus.PENDING -> {
                    if (existing.requesterId == userId) {
                        throw ApiException(
                            HttpStatus.CONFLICT,
                            "FRIEND_REQUEST_ALREADY_SENT",
                            "Friend request was already sent",
                        )
                    }
                    throw ApiException(
                        HttpStatus.CONFLICT,
                        "FRIEND_REQUEST_ALREADY_RECEIVED",
                        "This user already sent you a friend request",
                    )
                }
                FriendshipStatus.REJECTED -> {
                    existing.requesterId = userId
                    existing.addresseeId = targetUserId
                    existing.status = FriendshipStatus.PENDING
                    existing.updatedAt = now
                    return toResponse(friendshipRepository.save(existing))
                }
            }
        }

        val friendship = FriendshipEntity(
            requesterId = userId,
            addresseeId = targetUserId,
            status = FriendshipStatus.PENDING,
        )
        return toResponse(friendshipRepository.save(friendship))
    }

    @Transactional
    fun acceptRequest(userId: UUID, friendshipId: UUID): FriendshipResponse {
        val friendship = findPendingIncoming(userId, friendshipId)
        friendship.status = FriendshipStatus.ACCEPTED
        friendship.updatedAt = Instant.now()
        return toResponse(friendshipRepository.save(friendship))
    }

    @Transactional
    fun rejectRequest(userId: UUID, friendshipId: UUID): FriendshipResponse {
        val friendship = findPendingIncoming(userId, friendshipId)
        friendship.status = FriendshipStatus.REJECTED
        friendship.updatedAt = Instant.now()
        return toResponse(friendshipRepository.save(friendship))
    }

    @Transactional
    fun removeFriend(userId: UUID, targetUserId: UUID) {
        val friendship = friendshipRepository.findByUserPair(userId, targetUserId)
            ?: throw ApiException(
                HttpStatus.NOT_FOUND,
                "FRIENDSHIP_NOT_FOUND",
                "Friendship not found",
            )

        if (friendship.status != FriendshipStatus.ACCEPTED) {
            throw ApiException(
                HttpStatus.CONFLICT,
                "FRIENDSHIP_NOT_ACCEPTED",
                "Users are not friends",
            )
        }
        friendshipRepository.delete(friendship)
    }

    @Transactional(readOnly = true)
    fun listFriends(userId: UUID): List<FriendshipResponse> =
        friendshipRepository.findByUserAndStatus(userId, FriendshipStatus.ACCEPTED)
            .map(::toResponse)

    @Transactional(readOnly = true)
    fun listIncomingRequests(userId: UUID): List<FriendshipResponse> =
        friendshipRepository.findIncomingByUserAndStatus(userId, FriendshipStatus.PENDING)
            .map(::toResponse)

    private fun findPendingIncoming(userId: UUID, friendshipId: UUID): FriendshipEntity {
        val friendship = friendshipRepository.findById(friendshipId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "FRIEND_REQUEST_NOT_FOUND", "Friend request not found")
        }
        if (friendship.addresseeId != userId || friendship.status != FriendshipStatus.PENDING) {
            throw ApiException(
                HttpStatus.FORBIDDEN,
                "FRIEND_REQUEST_NOT_FOR_USER",
                "Friend request does not belong to the authenticated user",
            )
        }
        return friendship
    }

    private fun findUser(userId: UUID): UserEntity =
        userRepository.findById(userId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found")
        }

    private fun toResponse(friendship: FriendshipEntity): FriendshipResponse {
        val requester = findUser(friendship.requesterId)
        val addressee = findUser(friendship.addresseeId)
        return FriendshipResponse(
            id = friendship.id,
            status = friendship.status,
            requester = requester.toFriendUserResponse(),
            addressee = addressee.toFriendUserResponse(),
            createdAt = friendship.createdAt,
            updatedAt = friendship.updatedAt,
        )
    }

    private fun UserEntity.toFriendUserResponse(): FriendUserResponse =
        FriendUserResponse(
            id = id,
            displayName = displayName,
            avatarUrl = avatarUrl,
        )
}

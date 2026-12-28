package com.musicroom.friend

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.UUID

interface FriendshipRepository : JpaRepository<FriendshipEntity, UUID> {
    @Query(
        """
        SELECT f FROM FriendshipEntity f
        WHERE (f.requesterId = :first AND f.addresseeId = :second)
           OR (f.requesterId = :second AND f.addresseeId = :first)
        """,
    )
    fun findByUserPair(first: UUID, second: UUID): FriendshipEntity?

    @Query(
        """
        SELECT f FROM FriendshipEntity f
        WHERE f.status = :status
          AND (f.requesterId = :userId OR f.addresseeId = :userId)
        ORDER BY f.updatedAt DESC
        """,
    )
    fun findByUserAndStatus(userId: UUID, status: FriendshipStatus): List<FriendshipEntity>

    @Query(
        """
        SELECT f FROM FriendshipEntity f
        WHERE f.status = :status AND f.addresseeId = :userId
        ORDER BY f.updatedAt DESC
        """,
    )
    fun findIncomingByUserAndStatus(
        userId: UUID,
        status: FriendshipStatus,
    ): List<FriendshipEntity>
}

package com.musicroom.auth

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant
import java.util.UUID

interface RefreshTokenRepository : JpaRepository<RefreshTokenEntity, UUID> {
    fun findByTokenHash(tokenHash: String): RefreshTokenEntity?

    @Modifying
    @Query(
        "UPDATE RefreshTokenEntity r SET r.revokedAt = :now " +
            "WHERE r.familyId = :familyId AND r.revokedAt IS NULL",
    )
    fun revokeFamily(familyId: UUID, now: Instant): Int

    @Modifying
    @Query(
        "UPDATE RefreshTokenEntity r SET r.revokedAt = :now " +
            "WHERE r.userId = :userId AND r.revokedAt IS NULL",
    )
    fun revokeAllForUser(userId: UUID, now: Instant): Int
}

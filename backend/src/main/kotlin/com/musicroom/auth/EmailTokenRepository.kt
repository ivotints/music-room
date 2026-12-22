package com.musicroom.auth

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant
import java.util.UUID

interface EmailTokenRepository : JpaRepository<EmailTokenEntity, UUID> {
    fun findByTokenHashAndPurpose(
        tokenHash: String,
        purpose: EmailTokenPurpose,
    ): EmailTokenEntity?

    @Modifying
    @Query(
        "UPDATE EmailTokenEntity t SET t.usedAt = :now " +
            "WHERE t.userId = :userId AND t.purpose = :purpose AND t.usedAt IS NULL",
    )
    fun invalidateAllActive(
        userId: UUID,
        purpose: EmailTokenPurpose,
        now: Instant,
    ): Int
}

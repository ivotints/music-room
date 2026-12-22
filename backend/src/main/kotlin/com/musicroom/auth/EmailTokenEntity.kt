package com.musicroom.auth

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

enum class EmailTokenPurpose {
    VERIFY_EMAIL,
    RESET_PASSWORD,
}

@Entity
@Table(name = "email_tokens")
class EmailTokenEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    @Column(name = "user_id", nullable = false)
    val userId: UUID,

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    val tokenHash: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "purpose", nullable = false, length = 32)
    val purpose: EmailTokenPurpose,

    @Column(name = "expires_at", nullable = false)
    val expiresAt: Instant,

    @Column(name = "used_at")
    var usedAt: Instant? = null,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is EmailTokenEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}

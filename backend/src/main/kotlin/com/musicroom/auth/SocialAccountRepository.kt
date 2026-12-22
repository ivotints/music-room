package com.musicroom.auth

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SocialAccountRepository : JpaRepository<SocialAccountEntity, UUID> {
    fun findByProviderAndProviderUserId(
        provider: SocialProvider,
        providerUserId: String,
    ): SocialAccountEntity?

    fun findByUserIdAndProvider(
        userId: UUID,
        provider: SocialProvider,
    ): SocialAccountEntity?

    fun findAllByUserId(userId: UUID): List<SocialAccountEntity>

    fun countByUserId(userId: UUID): Long
}

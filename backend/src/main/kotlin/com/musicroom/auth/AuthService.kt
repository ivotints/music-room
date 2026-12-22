package com.musicroom.auth

import com.musicroom.common.error.ApiException
import com.musicroom.user.UserEntity
import com.musicroom.user.UserRepository
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val socialAccountRepository: SocialAccountRepository,
    private val emailTokenRepository: EmailTokenRepository,
    private val refreshTokenRepository: RefreshTokenRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtService: JwtService,
    private val googleTokenVerifier: GoogleTokenVerifierService,
    private val emailService: EmailService,
    private val loginAttemptService: LoginAttemptService,
) {
    companion object {
        private val VERIFY_EMAIL_TTL: Duration = Duration.ofHours(24)
        private val RESET_PASSWORD_TTL: Duration = Duration.ofHours(1)
    }

    data class AuthTokensResponse(
        val accessToken: String,
        val refreshToken: String,
        val tokenType: String = "Bearer",
        val expiresInSeconds: Long,
        val user: AuthUserSummary,
    )

    data class AuthUserSummary(
        val id: UUID,
        val email: String,
        val displayName: String,
        val emailVerified: Boolean,
        val linkedProviders: List<String>,
    )

    @Transactional
    fun register(email: String, password: String, displayName: String): AuthUserSummary {
        val normalizedEmail = email.trim().lowercase()
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw ApiException(
                status = HttpStatus.CONFLICT,
                code = "EMAIL_ALREADY_EXISTS",
                message = "An account with this email already exists",
            )
        }

        val user = userRepository.save(
            UserEntity(
                email = normalizedEmail,
                passwordHash = passwordEncoder.encode(password),
                emailVerified = false,
                displayName = displayName.trim(),
            ),
        )

        val rawToken = createEmailToken(user.id, EmailTokenPurpose.VERIFY_EMAIL, VERIFY_EMAIL_TTL)
        emailService.sendVerificationEmail(user.email, rawToken)

        return toSummary(user)
    }

    @Transactional
    fun verifyEmail(rawToken: String) {
        val tokenEntity = findValidEmailToken(rawToken, EmailTokenPurpose.VERIFY_EMAIL)
        val user = userRepository.findById(tokenEntity.userId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found")
        }
        val now = Instant.now()
        tokenEntity.usedAt = now
        user.emailVerified = true
        user.updatedAt = now
    }

    @Transactional
    fun resendVerification(email: String) {
        val normalizedEmail = email.trim().lowercase()
        val user = userRepository.findByEmail(normalizedEmail) ?: return
        if (user.emailVerified) return

        val rawToken = createEmailToken(user.id, EmailTokenPurpose.VERIFY_EMAIL, VERIFY_EMAIL_TTL)
        emailService.sendVerificationEmail(user.email, rawToken)
    }

    @Transactional
    fun login(email: String, password: String): AuthTokensResponse {
        val normalizedEmail = email.trim().lowercase()
        if (loginAttemptService.isBlocked(normalizedEmail)) {
            throw ApiException(
                status = HttpStatus.TOO_MANY_REQUESTS,
                code = "ACCOUNT_TEMPORARILY_LOCKED",
                message = "Too many failed login attempts. Please try again later.",
            )
        }

        val user = userRepository.findByEmail(normalizedEmail)
        val passwordHash = user?.passwordHash
        if (user == null || passwordHash == null || !passwordEncoder.matches(password, passwordHash)) {
            loginAttemptService.recordFailure(normalizedEmail)
            throw ApiException(
                status = HttpStatus.UNAUTHORIZED,
                code = "INVALID_CREDENTIALS",
                message = "Invalid email or password",
            )
        }

        if (!user.emailVerified) {
            throw ApiException(
                status = HttpStatus.FORBIDDEN,
                code = "EMAIL_NOT_VERIFIED",
                message = "Please verify your email address before signing in",
            )
        }

        loginAttemptService.clearFailures(normalizedEmail)
        return issueTokenPair(user, familyId = UUID.randomUUID())
    }

    @Transactional
    fun refresh(rawRefreshToken: String): AuthTokensResponse {
        val now = Instant.now()
        val tokenHash = TokenUtils.sha256Hex(rawRefreshToken)
        val existing = refreshTokenRepository.findByTokenHash(tokenHash)
            ?: throw ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Invalid refresh token")

        if (existing.revokedAt != null) {
            // Reuse of a rotated/revoked token indicates potential theft: revoke entire family (V.6)
            refreshTokenRepository.revokeFamily(existing.familyId, now)
            throw ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_REUSED", "Session revoked due to token reuse")
        }

        if (existing.expiresAt.isBefore(now)) {
            existing.revokedAt = now
            throw ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_EXPIRED", "Refresh token has expired")
        }

        val user = userRepository.findById(existing.userId).orElseThrow {
            ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "User no longer exists")
        }

        existing.revokedAt = now
        return issueTokenPair(user, familyId = existing.familyId)
    }

    @Transactional
    fun logout(rawRefreshToken: String) {
        val tokenHash = TokenUtils.sha256Hex(rawRefreshToken)
        val existing = refreshTokenRepository.findByTokenHash(tokenHash) ?: return
        refreshTokenRepository.revokeFamily(existing.familyId, Instant.now())
    }

    @Transactional
    fun forgotPassword(email: String) {
        val normalizedEmail = email.trim().lowercase()
        val user = userRepository.findByEmail(normalizedEmail) ?: return
        val rawToken = createEmailToken(user.id, EmailTokenPurpose.RESET_PASSWORD, RESET_PASSWORD_TTL)
        emailService.sendPasswordResetEmail(user.email, rawToken)
    }

    @Transactional
    fun resetPassword(rawToken: String, newPassword: String) {
        val tokenEntity = findValidEmailToken(rawToken, EmailTokenPurpose.RESET_PASSWORD)
        val user = userRepository.findById(tokenEntity.userId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found")
        }
        val now = Instant.now()
        tokenEntity.usedAt = now
        user.passwordHash = passwordEncoder.encode(newPassword)
        user.emailVerified = true
        user.updatedAt = now
        // Invalidate all existing sessions after password reset (V.6)
        refreshTokenRepository.revokeAllForUser(user.id, now)
        loginAttemptService.clearFailures(user.email)
    }

    @Transactional
    fun loginWithGoogle(idToken: String): AuthTokensResponse {
        val profile = googleTokenVerifier.verify(idToken)
        val existingSocial = socialAccountRepository.findByProviderAndProviderUserId(
            SocialProvider.GOOGLE,
            profile.subject,
        )

        if (existingSocial != null) {
            val user = userRepository.findById(existingSocial.userId).orElseThrow {
                ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Linked user not found")
            }
            return issueTokenPair(user, familyId = UUID.randomUUID())
        }

        // Prevent silent auto-linking against an existing email/password account
        if (userRepository.existsByEmail(profile.email)) {
            throw ApiException(
                status = HttpStatus.CONFLICT,
                code = "ACCOUNT_EXISTS_LINK_REQUIRED",
                message = "An account with this email already exists. Sign in with password and link Google in your profile.",
            )
        }

        val user = userRepository.save(
            UserEntity(
                email = profile.email,
                passwordHash = null,
                emailVerified = true,
                displayName = profile.displayName,
                avatarUrl = profile.pictureUrl,
            ),
        )
        socialAccountRepository.save(
            SocialAccountEntity(
                userId = user.id,
                provider = SocialProvider.GOOGLE,
                providerUserId = profile.subject,
                providerEmail = profile.email,
            ),
        )

        return issueTokenPair(user, familyId = UUID.randomUUID())
    }

    @Transactional
    fun linkGoogleAccount(userId: UUID, idToken: String): AuthUserSummary {
        val user = userRepository.findById(userId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found")
        }
        val profile = googleTokenVerifier.verify(idToken)

        val linkedByProviderUid = socialAccountRepository.findByProviderAndProviderUserId(
            SocialProvider.GOOGLE,
            profile.subject,
        )
        if (linkedByProviderUid != null) {
            if (linkedByProviderUid.userId == userId) {
                return toSummary(user)
            }
            throw ApiException(
                status = HttpStatus.CONFLICT,
                code = "SOCIAL_ALREADY_LINKED",
                message = "This Google account is already linked to another user",
            )
        }

        val existingForUser = socialAccountRepository.findByUserIdAndProvider(userId, SocialProvider.GOOGLE)
        if (existingForUser != null) {
            throw ApiException(
                status = HttpStatus.CONFLICT,
                code = "PROVIDER_ALREADY_LINKED",
                message = "A different Google account is already linked to your profile",
            )
        }

        socialAccountRepository.save(
            SocialAccountEntity(
                userId = userId,
                provider = SocialProvider.GOOGLE,
                providerUserId = profile.subject,
                providerEmail = profile.email,
            ),
        )

        return toSummary(user)
    }

    @Transactional
    fun unlinkSocialAccount(userId: UUID, provider: SocialProvider): AuthUserSummary {
        val user = userRepository.findById(userId).orElseThrow {
            ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found")
        }
        val social = socialAccountRepository.findByUserIdAndProvider(userId, provider)
            ?: throw ApiException(HttpStatus.NOT_FOUND, "SOCIAL_NOT_LINKED", "Provider is not linked")

        val remainingSocials = socialAccountRepository.countByUserId(userId) - 1
        if (user.passwordHash == null && remainingSocials <= 0) {
            throw ApiException(
                status = HttpStatus.BAD_REQUEST,
                code = "CANNOT_UNLINK_LAST_LOGIN_METHOD",
                message = "Set a password before unlinking your only login method",
            )
        }

        socialAccountRepository.delete(social)
        return toSummary(user)
    }

    private fun issueTokenPair(user: UserEntity, familyId: UUID): AuthTokensResponse {
        val now = Instant.now()
        val accessToken = jwtService.issueAccessToken(user.id, user.email)
        val rawRefreshToken = TokenUtils.generateOpaqueToken()

        refreshTokenRepository.save(
            RefreshTokenEntity(
                userId = user.id,
                tokenHash = TokenUtils.sha256Hex(rawRefreshToken),
                familyId = familyId,
                expiresAt = now.plusSeconds(jwtService.refreshExpSeconds),
            ),
        )

        return AuthTokensResponse(
            accessToken = accessToken,
            refreshToken = rawRefreshToken,
            expiresInSeconds = jwtService.accessExpSeconds,
            user = toSummary(user),
        )
    }

    private fun createEmailToken(userId: UUID, purpose: EmailTokenPurpose, ttl: Duration): String {
        val now = Instant.now()
        emailTokenRepository.invalidateAllActive(userId, purpose, now)
        val rawToken = TokenUtils.generateOpaqueToken()
        emailTokenRepository.save(
            EmailTokenEntity(
                userId = userId,
                tokenHash = TokenUtils.sha256Hex(rawToken),
                purpose = purpose,
                expiresAt = now.plus(ttl),
            ),
        )
        return rawToken
    }

    private fun findValidEmailToken(rawToken: String, purpose: EmailTokenPurpose): EmailTokenEntity {
        val tokenHash = TokenUtils.sha256Hex(rawToken.trim())
        val entity = emailTokenRepository.findByTokenHashAndPurpose(tokenHash, purpose)
            ?: throw ApiException(HttpStatus.BAD_REQUEST, "INVALID_TOKEN", "Invalid token")
        if (entity.usedAt != null) {
            throw ApiException(HttpStatus.BAD_REQUEST, "TOKEN_ALREADY_USED", "Token has already been used")
        }
        if (entity.expiresAt.isBefore(Instant.now())) {
            throw ApiException(HttpStatus.BAD_REQUEST, "TOKEN_EXPIRED", "Token has expired")
        }
        return entity
    }

    private fun toSummary(user: UserEntity): AuthUserSummary {
        val providers = socialAccountRepository.findAllByUserId(user.id).map { it.provider.name }
        return AuthUserSummary(
            id = user.id,
            email = user.email,
            displayName = user.displayName,
            emailVerified = user.emailVerified,
            linkedProviders = providers,
        )
    }
}

package com.musicroom.auth

import com.musicroom.common.error.ApiException
import com.musicroom.user.UserEntity
import com.musicroom.user.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.time.Instant
import java.util.Base64
import java.util.Optional
import java.util.UUID

class AuthServiceTest {
    private lateinit var userRepository: UserRepository
    private lateinit var socialAccountRepository: SocialAccountRepository
    private lateinit var emailTokenRepository: EmailTokenRepository
    private lateinit var refreshTokenRepository: RefreshTokenRepository
    private lateinit var googleTokenVerifier: GoogleTokenVerifierService
    private lateinit var emailService: EmailService
    private lateinit var loginAttemptService: LoginAttemptService
    private lateinit var authService: AuthService

    private val passwordEncoder = BCryptPasswordEncoder()
    private val jwtSecret = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".toByteArray())

    private fun <T> anyNonNull(clazz: Class<T>, fallback: T): T {
        any(clazz)
        return fallback
    }

    private fun <T> eqNonNull(value: T): T {
        eq(value)
        return value
    }

    @BeforeEach
    fun setUp() {
        userRepository = mock(UserRepository::class.java)
        socialAccountRepository = mock(SocialAccountRepository::class.java)
        emailTokenRepository = mock(EmailTokenRepository::class.java)
        refreshTokenRepository = mock(RefreshTokenRepository::class.java)
        googleTokenVerifier = mock(GoogleTokenVerifierService::class.java)
        emailService = mock(EmailService::class.java)
        loginAttemptService = mock(LoginAttemptService::class.java)

        authService = AuthService(
            userRepository = userRepository,
            socialAccountRepository = socialAccountRepository,
            emailTokenRepository = emailTokenRepository,
            refreshTokenRepository = refreshTokenRepository,
            passwordEncoder = passwordEncoder,
            jwtService = JwtService(jwtSecret, 900, 1209600),
            googleTokenVerifier = googleTokenVerifier,
            emailService = emailService,
            loginAttemptService = loginAttemptService,
        )

        `when`(socialAccountRepository.findAllByUserId(anyNonNull(UUID::class.java, UUID.randomUUID())))
            .thenReturn(emptyList())
    }

    @Test
    fun `register creates unverified user and sends verification email`() {
        `when`(userRepository.existsByEmail("alice@example.com")).thenReturn(false)
        `when`(
            userRepository.save(
                anyNonNull(UserEntity::class.java, UserEntity(email = "", displayName = "")),
            ),
        ).thenAnswer { it.arguments[0] }
        `when`(
            emailTokenRepository.save(
                anyNonNull(
                    EmailTokenEntity::class.java,
                    EmailTokenEntity(
                        userId = UUID.randomUUID(),
                        tokenHash = "",
                        purpose = EmailTokenPurpose.VERIFY_EMAIL,
                        expiresAt = Instant.now(),
                    ),
                ),
            ),
        ).thenAnswer { it.arguments[0] }

        val summary = authService.register("  Alice@Example.com ", "StrongPass123", "Alice")

        assertEquals("alice@example.com", summary.email)
        assertEquals(false, summary.emailVerified)
        verify(emailService).sendVerificationEmail(
            eqNonNull("alice@example.com"),
            anyNonNull(String::class.java, ""),
        )
    }

    @Test
    fun `login rejects unverified email`() {
        val user = UserEntity(
            email = "bob@example.com",
            passwordHash = passwordEncoder.encode("Secret123!"),
            emailVerified = false,
            displayName = "Bob",
        )
        `when`(loginAttemptService.isBlocked("bob@example.com")).thenReturn(false)
        `when`(userRepository.findByEmail("bob@example.com")).thenReturn(user)

        val ex = assertThrows(ApiException::class.java) {
            authService.login("bob@example.com", "Secret123!")
        }
        assertEquals(HttpStatus.FORBIDDEN, ex.status)
        assertEquals("EMAIL_NOT_VERIFIED", ex.code)
    }

    @Test
    fun `refresh token reuse revokes entire family`() {
        val familyId = UUID.randomUUID()
        val raw = "stale-refresh-token"
        val revoked = RefreshTokenEntity(
            userId = UUID.randomUUID(),
            tokenHash = TokenUtils.sha256Hex(raw),
            familyId = familyId,
            expiresAt = Instant.now().plusSeconds(3600),
            revokedAt = Instant.now().minusSeconds(10),
        )
        `when`(refreshTokenRepository.findByTokenHash(TokenUtils.sha256Hex(raw))).thenReturn(revoked)

        val ex = assertThrows(ApiException::class.java) {
            authService.refresh(raw)
        }
        assertEquals(HttpStatus.UNAUTHORIZED, ex.status)
        assertEquals("REFRESH_TOKEN_REUSED", ex.code)
        verify(refreshTokenRepository).revokeFamily(
            eqNonNull(familyId),
            anyNonNull(Instant::class.java, Instant.now()),
        )
    }

    @Test
    fun `reset password updates hash and revokes all user sessions`() {
        val userId = UUID.randomUUID()
        val user = UserEntity(
            id = userId,
            email = "carol@example.com",
            passwordHash = passwordEncoder.encode("OldPass123"),
            emailVerified = true,
            displayName = "Carol",
        )
        val rawToken = "reset-token"
        val tokenEntity = EmailTokenEntity(
            userId = userId,
            tokenHash = TokenUtils.sha256Hex(rawToken),
            purpose = EmailTokenPurpose.RESET_PASSWORD,
            expiresAt = Instant.now().plusSeconds(600),
        )
        `when`(
            emailTokenRepository.findByTokenHashAndPurpose(
                TokenUtils.sha256Hex(rawToken),
                EmailTokenPurpose.RESET_PASSWORD,
            ),
        ).thenReturn(tokenEntity)
        `when`(userRepository.findById(userId)).thenReturn(Optional.of(user))

        authService.resetPassword(rawToken, "NewPass456!")

        assertTrue(passwordEncoder.matches("NewPass456!", user.passwordHash))
        verify(refreshTokenRepository).revokeAllForUser(
            eqNonNull(userId),
            anyNonNull(Instant::class.java, Instant.now()),
        )
    }

    @Test
    fun `google login refuses silent auto-link when email account exists`() {
        `when`(googleTokenVerifier.verify("valid-id-token")).thenReturn(
            VerifiedGoogleProfile(
                subject = "google-sub-123",
                email = "dave@example.com",
                displayName = "Dave",
                pictureUrl = null,
            ),
        )
        `when`(socialAccountRepository.findByProviderAndProviderUserId(SocialProvider.GOOGLE, "google-sub-123"))
            .thenReturn(null)
        `when`(userRepository.existsByEmail("dave@example.com")).thenReturn(true)

        val ex = assertThrows(ApiException::class.java) {
            authService.loginWithGoogle("valid-id-token")
        }
        assertEquals(HttpStatus.CONFLICT, ex.status)
        assertEquals("ACCOUNT_EXISTS_LINK_REQUIRED", ex.code)
    }

    @Test
    fun `unlink social fails when it is the only login method`() {
        val userId = UUID.randomUUID()
        val user = UserEntity(
            id = userId,
            email = "eve@example.com",
            passwordHash = null,
            emailVerified = true,
            displayName = "Eve",
        )
        val social = SocialAccountEntity(
            userId = userId,
            provider = SocialProvider.GOOGLE,
            providerUserId = "google-sub-eve",
        )
        `when`(userRepository.findById(userId)).thenReturn(Optional.of(user))
        `when`(socialAccountRepository.findByUserIdAndProvider(userId, SocialProvider.GOOGLE)).thenReturn(social)
        `when`(socialAccountRepository.countByUserId(userId)).thenReturn(1L)

        val ex = assertThrows(ApiException::class.java) {
            authService.unlinkSocialAccount(userId, SocialProvider.GOOGLE)
        }
        assertEquals(HttpStatus.BAD_REQUEST, ex.status)
        assertEquals("CANNOT_UNLINK_LAST_LOGIN_METHOD", ex.code)
    }
}

package com.musicroom.auth

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.util.Base64
import java.util.UUID

class JwtServiceTest {
    private val secret = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".toByteArray())
    private val otherSecret = Base64.getEncoder().encodeToString("fedcba9876543210fedcba9876543210".toByteArray())

    @Test
    fun `issue and parse valid access token`() {
        val service = JwtService(secret, 900, 1209600)
        val userId = UUID.randomUUID()

        val token = service.issueAccessToken(userId, "alice@example.com")
        val claims = service.parseAccessToken(token)

        assertNotNull(claims)
        assertEquals(userId, claims?.userId)
        assertEquals("alice@example.com", claims?.email)
    }

    @Test
    fun `parse rejects token signed with different key`() {
        val issuer = JwtService(secret, 900, 1209600)
        val verifier = JwtService(otherSecret, 900, 1209600)

        val token = issuer.issueAccessToken(UUID.randomUUID(), "alice@example.com")
        assertNull(verifier.parseAccessToken(token))
    }

    @Test
    fun `parse rejects malformed token`() {
        val service = JwtService(secret, 900, 1209600)
        assertNull(service.parseAccessToken("not.a.jwt"))
    }

    @Test
    fun `rejects secret shorter than 32 bytes`() {
        val shortSecret = Base64.getEncoder().encodeToString("short-secret".toByteArray())
        assertThrows(IllegalArgumentException::class.java) {
            JwtService(shortSecret, 900, 1209600)
        }
    }
}

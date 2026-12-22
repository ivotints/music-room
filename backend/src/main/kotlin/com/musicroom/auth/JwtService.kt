package com.musicroom.auth

import io.jsonwebtoken.JwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.io.Decoders
import io.jsonwebtoken.security.Keys
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.Date
import java.util.UUID
import javax.crypto.SecretKey

@Service
class JwtService(
    @Value("\${app.jwt.secret}")
    base64Secret: String,
    @Value("\${app.jwt.access-exp-seconds:900}")
    val accessExpSeconds: Long,
    @Value("\${app.jwt.refresh-exp-seconds:1209600}")
    val refreshExpSeconds: Long,
) {
    private val secretKey: SecretKey = run {
        val keyBytes = Decoders.BASE64.decode(base64Secret)
        require(keyBytes.size >= 32) {
            "app.jwt.secret must decode to at least 32 bytes for HS256"
        }
        Keys.hmacShaKeyFor(keyBytes)
    }

    data class AccessTokenClaims(
        val userId: UUID,
        val email: String,
    )

    fun issueAccessToken(userId: UUID, email: String): String {
        val now = Instant.now()
        val exp = now.plusSeconds(accessExpSeconds)
        return Jwts.builder()
            .subject(userId.toString())
            .claim("email", email)
            .issuedAt(Date.from(now))
            .expiration(Date.from(exp))
            .signWith(secretKey, Jwts.SIG.HS256)
            .compact()
    }

    fun parseAccessToken(token: String): AccessTokenClaims? {
        return try {
            val claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .payload
            val userId = UUID.fromString(claims.subject)
            val email = claims.get("email", String::class.java) ?: return null
            AccessTokenClaims(userId = userId, email = email)
        } catch (_: JwtException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}

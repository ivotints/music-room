package com.musicroom.auth

import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.musicroom.common.error.ApiException
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service

data class VerifiedGoogleProfile(
    val subject: String,
    val email: String,
    val displayName: String,
    val pictureUrl: String?,
)

@Service
class GoogleTokenVerifierService(
    @Value("\${app.google.web-client-id:}")
    private val webClientId: String,
) {
    private val verifier: GoogleIdTokenVerifier? by lazy {
        if (webClientId.isBlank()) {
            null
        } else {
            GoogleIdTokenVerifier.Builder(NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(listOf(webClientId))
                .build()
        }
    }

    fun verify(idTokenString: String): VerifiedGoogleProfile {
        val activeVerifier = verifier
            ?: throw ApiException(
                status = HttpStatus.SERVICE_UNAVAILABLE,
                code = "GOOGLE_AUTH_NOT_CONFIGURED",
                message = "Google authentication is not configured on this server",
            )

        val idToken = activeVerifier.verify(idTokenString)
            ?: throw ApiException(
                status = HttpStatus.UNAUTHORIZED,
                code = "INVALID_GOOGLE_TOKEN",
                message = "Invalid or expired Google ID token",
            )

        val payload = idToken.payload
        val emailVerified = payload.emailVerified == true
        val email = payload.email?.trim()?.lowercase()
            ?: throw ApiException(
                status = HttpStatus.UNAUTHORIZED,
                code = "INVALID_GOOGLE_TOKEN",
                message = "Google token does not contain an email",
            )

        if (!emailVerified) {
            throw ApiException(
                status = HttpStatus.UNAUTHORIZED,
                code = "GOOGLE_EMAIL_NOT_VERIFIED",
                message = "Google account email is not verified",
            )
        }

        val name = (payload["name"] as? String)?.trim()?.ifBlank { null }
            ?: email.substringBefore("@")

        return VerifiedGoogleProfile(
            subject = payload.subject,
            email = email,
            displayName = name.take(100),
            pictureUrl = (payload["picture"] as? String)?.take(500),
        )
    }
}

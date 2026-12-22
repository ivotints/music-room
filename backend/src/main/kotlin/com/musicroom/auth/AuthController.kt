package com.musicroom.auth

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth", description = "Registration, email verification, password reset, JWT, and Google account linking")
class AuthController(
    private val authService: AuthService,
) {
    data class RegisterRequest(
        @field:Email
        @field:NotBlank
        val email: String,
        @field:NotBlank
        @field:Size(min = 8, max = 128)
        val password: String,
        @field:NotBlank
        @field:Size(min = 2, max = 100)
        val displayName: String,
    )

    data class TokenRequest(
        @field:NotBlank
        val token: String,
    )

    data class EmailRequest(
        @field:Email
        @field:NotBlank
        val email: String,
    )

    data class LoginRequest(
        @field:Email
        @field:NotBlank
        val email: String,
        @field:NotBlank
        val password: String,
    )

    data class RefreshRequest(
        @field:NotBlank
        val refreshToken: String,
    )

    data class ResetPasswordRequest(
        @field:NotBlank
        val token: String,
        @field:NotBlank
        @field:Size(min = 8, max = 128)
        val newPassword: String,
    )

    data class GoogleIdTokenRequest(
        @field:NotBlank
        val idToken: String,
    )

    data class MessageResponse(
        val message: String,
    )

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new email/password account (sends verification email)")
    fun register(@Valid @RequestBody req: RegisterRequest): AuthService.AuthUserSummary =
        authService.register(req.email, req.password, req.displayName)

    @PostMapping("/verify-email")
    @Operation(summary = "Verify email address using token from email")
    fun verifyEmail(@Valid @RequestBody req: TokenRequest): MessageResponse {
        authService.verifyEmail(req.token)
        return MessageResponse("Email verified successfully")
    }

    @PostMapping("/resend-verification")
    @Operation(summary = "Resend email verification link (always returns 200 to prevent enumeration)")
    fun resendVerification(@Valid @RequestBody req: EmailRequest): MessageResponse {
        authService.resendVerification(req.email)
        return MessageResponse("If the account exists and is unverified, a verification email has been sent")
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with verified email and password")
    fun login(@Valid @RequestBody req: LoginRequest): AuthService.AuthTokensResponse =
        authService.login(req.email, req.password)

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue a new access/refresh pair")
    fun refresh(@Valid @RequestBody req: RefreshRequest): AuthService.AuthTokensResponse =
        authService.refresh(req.refreshToken)

    @PostMapping("/logout")
    @Operation(summary = "Revoke refresh token session family")
    fun logout(@Valid @RequestBody req: RefreshRequest): MessageResponse {
        authService.logout(req.refreshToken)
        return MessageResponse("Logged out")
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request password reset email (always returns 200 to prevent enumeration)")
    fun forgotPassword(@Valid @RequestBody req: EmailRequest): MessageResponse {
        authService.forgotPassword(req.email)
        return MessageResponse("If the account exists, a password reset email has been sent")
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password using token from email and revoke existing sessions")
    fun resetPassword(@Valid @RequestBody req: ResetPasswordRequest): MessageResponse {
        authService.resetPassword(req.token, req.newPassword)
        return MessageResponse("Password has been reset successfully")
    }

    @PostMapping("/google")
    @Operation(summary = "Sign in or register using a Google ID token")
    fun googleSignIn(@Valid @RequestBody req: GoogleIdTokenRequest): AuthService.AuthTokensResponse =
        authService.loginWithGoogle(req.idToken)

    @PostMapping("/google/link")
    @Operation(summary = "Link a Google account to the authenticated user")
    fun linkGoogle(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @Valid @RequestBody req: GoogleIdTokenRequest,
    ): AuthService.AuthUserSummary =
        authService.linkGoogleAccount(principal.userId, req.idToken)

    @DeleteMapping("/social/{provider}")
    @Operation(summary = "Unlink a social provider from the authenticated user")
    fun unlinkSocial(
        @AuthenticationPrincipal principal: AuthPrincipal,
        @PathVariable provider: SocialProvider,
    ): AuthService.AuthUserSummary =
        authService.unlinkSocialAccount(principal.userId, provider)
}

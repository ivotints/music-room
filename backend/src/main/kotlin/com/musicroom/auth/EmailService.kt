package com.musicroom.auth

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service

@Service
class EmailService(
    private val mailSender: JavaMailSender,
    @Value("\${app.mail.from:noreply@musicroom.local}")
    private val fromAddress: String,
    @Value("\${app.public-url:http://localhost:8080}")
    private val publicUrl: String,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Async
    fun sendVerificationEmail(toEmail: String, rawToken: String) {
        val link = "${publicUrl.trimEnd('/')}/verify-email?token=$rawToken"
        send(
            to = toEmail,
            subject = "Music Room — Verify your email",
            body = """
                Welcome to Music Room!

                Please verify your email address using the link or token below (valid for 24 hours):

                Link: $link
                Token: $rawToken

                If you did not create an account, you can safely ignore this message.
            """.trimIndent(),
        )
    }

    @Async
    fun sendPasswordResetEmail(toEmail: String, rawToken: String) {
        val link = "${publicUrl.trimEnd('/')}/reset-password?token=$rawToken"
        send(
            to = toEmail,
            subject = "Music Room — Reset your password",
            body = """
                A password reset was requested for your Music Room account.

                Use the link or token below to choose a new password (valid for 1 hour):

                Link: $link
                Token: $rawToken

                If you did not request a reset, you can safely ignore this message.
            """.trimIndent(),
        )
    }

    private fun send(to: String, subject: String, body: String) {
        try {
            val message = SimpleMailMessage().apply {
                from = fromAddress
                setTo(to)
                this.subject = subject
                text = body
            }
            mailSender.send(message)
        } catch (ex: Exception) {
            log.warn("Failed to send email '{}' to {}: {}", subject, to, ex.message)
        }
    }
}

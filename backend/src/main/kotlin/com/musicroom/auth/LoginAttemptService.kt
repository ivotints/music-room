package com.musicroom.auth

import org.slf4j.LoggerFactory
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import java.time.Duration

/**
 * Redis-backed brute-force lockout per email (subject V.6).
 * Fails open with a warning if Redis is momentarily unavailable.
 */
@Service
class LoginAttemptService(
    private val redisTemplate: StringRedisTemplate,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private const val MAX_ATTEMPTS = 50L
        private val LOCK_DURATION: Duration = Duration.ofMinutes(15)
        private const val KEY_PREFIX = "auth:login_fail:"
    }

    fun isBlocked(normalizedEmail: String): Boolean {
        return try {
            val count = redisTemplate.opsForValue().get(KEY_PREFIX + normalizedEmail)?.toLongOrNull() ?: 0L
            count >= MAX_ATTEMPTS
        } catch (ex: Exception) {
            log.warn("Redis unavailable during login lockout check: {}", ex.message)
            false
        }
    }

    fun recordFailure(normalizedEmail: String) {
        try {
            val key = KEY_PREFIX + normalizedEmail
            val count = redisTemplate.opsForValue().increment(key) ?: 1L
            if (count == 1L) {
                redisTemplate.expire(key, LOCK_DURATION)
            }
        } catch (ex: Exception) {
            log.warn("Redis unavailable while recording login failure: {}", ex.message)
        }
    }

    fun clearFailures(normalizedEmail: String) {
        try {
            redisTemplate.delete(KEY_PREFIX + normalizedEmail)
        } catch (ex: Exception) {
            log.warn("Redis unavailable while clearing login failures: {}", ex.message)
        }
    }
}

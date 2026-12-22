package com.musicroom.auth

import com.fasterxml.jackson.databind.ObjectMapper
import com.musicroom.common.error.GlobalExceptionHandler
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.http.MediaType
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Duration

/**
 * Redis-backed fixed-window IP rate limiter for /api/v1/auth/ endpoints (subject V.6).
 * Registered explicitly inside SecurityConfig to avoid double servlet registration.
 */
class AuthRateLimitFilter(
    private val redisTemplate: StringRedisTemplate,
    private val objectMapper: ObjectMapper,
    private val maxRequestsPerMinute: Long = 30L,
) : OncePerRequestFilter() {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun shouldNotFilter(request: HttpServletRequest): Boolean =
        !request.requestURI.startsWith("/api/v1/auth/")

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val ip = request.remoteAddr ?: "unknown"
        val key = "auth:ratelimit:$ip"
        val allowed = try {
            val count = redisTemplate.opsForValue().increment(key) ?: 1L
            if (count == 1L) {
                redisTemplate.expire(key, Duration.ofMinutes(1))
            }
            count <= maxRequestsPerMinute
        } catch (ex: Exception) {
            log.warn("Redis unavailable during auth rate limit check: {}", ex.message)
            true
        }

        if (!allowed) {
            response.status = 429
            response.contentType = MediaType.APPLICATION_JSON_VALUE
            objectMapper.writeValue(
                response.writer,
                GlobalExceptionHandler.ErrorResponse(
                    code = "RATE_LIMITED",
                    message = "Too many authentication requests. Please slow down.",
                ),
            )
            return
        }

        filterChain.doFilter(request, response)
    }
}

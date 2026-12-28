package com.musicroom.ws

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import java.time.Duration
import java.util.UUID

@Service
class WsTicketService(
    private val redisTemplate: StringRedisTemplate,
    private val objectMapper: ObjectMapper,
) {
    companion object {
        private const val KEY_PREFIX = "ws:ticket:"
        private val TTL: Duration = Duration.ofSeconds(30)
    }

    fun create(userId: UUID, deviceId: String?): WsTicketResponse {
        val ticket = UUID.randomUUID().toString()
        val data = WsTicketData(userId = userId.toString(), deviceId = deviceId)
        redisTemplate.opsForValue().set(
            KEY_PREFIX + ticket,
            objectMapper.writeValueAsString(data),
            TTL,
        )
        return WsTicketResponse(ticket = ticket)
    }

    fun consume(ticket: String): WsTicketData? {
        val value = redisTemplate.opsForValue().getAndDelete(KEY_PREFIX + ticket)
            ?: return null
        return try {
            objectMapper.readValue(value, WsTicketData::class.java)
        } catch (_: Exception) {
            null
        }
    }
}

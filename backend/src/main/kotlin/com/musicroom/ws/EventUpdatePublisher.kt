package com.musicroom.ws

import com.fasterxml.jackson.databind.ObjectMapper
import com.musicroom.event.EventQueueResponse
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

@Component
class EventUpdatePublisher(
    private val redisTemplate: StringRedisTemplate,
    private val objectMapper: ObjectMapper,
) {
    fun publish(eventId: UUID, queue: EventQueueResponse) {
        val envelope = mapOf(
            "type" to "event.queue.updated",
            "eventId" to eventId.toString(),
            "timestamp" to Instant.now().toString(),
            "payload" to queue,
        )
        redisTemplate.convertAndSend(
            "musicroom:event:$eventId",
            objectMapper.writeValueAsString(envelope),
        )
    }
}

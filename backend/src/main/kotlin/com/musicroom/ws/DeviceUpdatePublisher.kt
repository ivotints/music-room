package com.musicroom.ws

import com.fasterxml.jackson.databind.ObjectMapper
import com.musicroom.delegation.DevicePlaybackStateResponse
import com.musicroom.delegation.PlaybackAction
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

@Component
class DeviceUpdatePublisher(
    private val redisTemplate: StringRedisTemplate,
    private val objectMapper: ObjectMapper,
) {
    fun publishCommand(
        deviceId: UUID,
        action: PlaybackAction,
        trackId: UUID?,
        positionMs: Long?,
        issuedBy: UUID,
        state: DevicePlaybackStateResponse,
    ) {
        val envelope = mapOf(
            "type" to "device.command",
            "deviceId" to deviceId.toString(),
            "timestamp" to Instant.now().toString(),
            "payload" to mapOf(
                "action" to action.name,
                "trackId" to trackId,
                "positionMs" to positionMs,
                "issuedBy" to issuedBy,
                "state" to state,
            ),
        )
        redisTemplate.convertAndSend(
            "musicroom:device:$deviceId",
            objectMapper.writeValueAsString(envelope),
        )
    }

    fun publishState(
        deviceId: UUID,
        state: DevicePlaybackStateResponse,
    ) {
        val envelope = mapOf(
            "type" to "device.state",
            "deviceId" to deviceId.toString(),
            "timestamp" to Instant.now().toString(),
            "payload" to mapOf(
                "state" to state,
            ),
        )
        redisTemplate.convertAndSend(
            "musicroom:device:$deviceId",
            objectMapper.writeValueAsString(envelope),
        )
    }
}

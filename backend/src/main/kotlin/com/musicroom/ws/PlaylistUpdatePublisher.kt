package com.musicroom.ws

import com.fasterxml.jackson.databind.ObjectMapper
import com.musicroom.playlist.PlaylistResponse
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Component
class PlaylistUpdatePublisher(
    private val redisTemplate: StringRedisTemplate,
    private val objectMapper: ObjectMapper,
) {
    fun publish(
        playlistId: UUID,
        type: String,
        playlist: PlaylistResponse,
        trackId: UUID? = null,
        position: BigDecimal? = null,
    ) {
        val envelope = mapOf(
            "type" to type,
            "playlistId" to playlistId.toString(),
            "version" to playlist.version,
            "timestamp" to Instant.now().toString(),
            "payload" to mapOf(
                "playlist" to playlist,
                "trackId" to trackId,
                "position" to position,
            ),
        )
        redisTemplate.convertAndSend(
            "musicroom:playlist:$playlistId",
            objectMapper.writeValueAsString(envelope),
        )
    }

    fun publishDeleted(playlistId: UUID, version: Long) {
        val envelope = mapOf(
            "type" to "playlist.deleted",
            "playlistId" to playlistId.toString(),
            "version" to version,
            "timestamp" to Instant.now().toString(),
            "payload" to emptyMap<String, Any>(),
        )
        redisTemplate.convertAndSend(
            "musicroom:playlist:$playlistId",
            objectMapper.writeValueAsString(envelope),
        )
    }
}

package com.musicroom.ws

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.data.redis.connection.Message
import org.springframework.data.redis.connection.MessageListener
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.TextMessage
import org.springframework.web.socket.WebSocketSession
import org.springframework.web.socket.handler.TextWebSocketHandler
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

class EventWebSocketHandler(
    private val ticketService: WsTicketService,
    private val objectMapper: ObjectMapper,
) : TextWebSocketHandler(), MessageListener {
    private val subscriptions = ConcurrentHashMap<String, MutableSet<WebSocketSession>>()
    private val sessionSubscriptions = ConcurrentHashMap<WebSocketSession, MutableSet<String>>()

    override fun afterConnectionEstablished(session: WebSocketSession) {
        val ticket = session.uri?.query
            ?.split("&")
            ?.mapNotNull { parameter ->
                val parts = parameter.split("=", limit = 2)
                if (parts.size == 2 && parts[0] == "ticket") parts[1] else null
            }
            ?.firstOrNull()

        if (ticket == null || ticketService.consume(ticket) == null) {
            session.close(CloseStatus.POLICY_VIOLATION)
        }
    }

    override fun handleTextMessage(session: WebSocketSession, message: TextMessage) {
        val root = try {
            objectMapper.readTree(message.payload)
        } catch (_: Exception) {
            return
        }

        when (root.path("type").asText()) {
            "subscribe.event" -> {
                val eventId = root.path("payload").path("eventId").asText()
                if (eventId.isNotBlank()) {
                    subscribe(session, "event:$eventId")
                }
            }
            "subscribe.playlist" -> {
                val playlistId = root.path("payload").path("playlistId").asText()
                if (playlistId.isNotBlank()) {
                    subscribe(session, "playlist:$playlistId")
                }
            }
            "subscribe.device" -> {
                val deviceId = root.path("payload").path("deviceId").asText()
                if (deviceId.isNotBlank()) {
                    subscribe(session, "device:$deviceId")
                }
            }
            "ping" -> session.sendMessage(TextMessage("""{"type":"pong"}"""))
        }
    }

    private fun subscribe(session: WebSocketSession, subscriptionKey: String) {
        subscriptions.computeIfAbsent(subscriptionKey) {
            ConcurrentHashMap.newKeySet()
        }.add(session)
        sessionSubscriptions.computeIfAbsent(session) {
            ConcurrentHashMap.newKeySet()
        }.add(subscriptionKey)
    }

    override fun afterConnectionClosed(session: WebSocketSession, status: CloseStatus) {
        sessionSubscriptions.remove(session)?.forEach { subscriptionKey ->
            subscriptions[subscriptionKey]?.remove(session)
        }
    }

    override fun onMessage(message: Message, pattern: ByteArray?) {
        val channel = String(message.channel, StandardCharsets.UTF_8)
        val subscriptionKey = when {
            channel.startsWith("musicroom:event:") ->
                "event:${channel.substringAfter("musicroom:event:", "")}"
            channel.startsWith("musicroom:playlist:") ->
                "playlist:${channel.substringAfter("musicroom:playlist:", "")}"
            channel.startsWith("musicroom:device:") ->
                "device:${channel.substringAfter("musicroom:device:", "")}"
            else -> ""
        }
        if (subscriptionKey.endsWith(":")) return

        subscriptions[subscriptionKey]?.forEach { session ->
            if (session.isOpen) {
                try {
                    session.sendMessage(TextMessage(String(message.body, StandardCharsets.UTF_8)))
                } catch (_: Exception) {
                    sessionSubscriptions.remove(session)?.forEach { subscribedKey ->
                        subscriptions[subscribedKey]?.remove(session)
                    }
                }
            }
        }
    }
}

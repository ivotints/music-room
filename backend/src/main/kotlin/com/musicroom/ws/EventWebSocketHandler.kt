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
    private val sessionEvents = ConcurrentHashMap<WebSocketSession, MutableSet<String>>()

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
                    subscriptions.computeIfAbsent(eventId) {
                        ConcurrentHashMap.newKeySet()
                    }.add(session)
                    sessionEvents.computeIfAbsent(session) {
                        ConcurrentHashMap.newKeySet()
                    }.add(eventId)
                }
            }
            "ping" -> session.sendMessage(TextMessage("""{"type":"pong"}"""))
        }
    }

    override fun afterConnectionClosed(session: WebSocketSession, status: CloseStatus) {
        sessionEvents.remove(session)?.forEach { eventId ->
            subscriptions[eventId]?.remove(session)
        }
    }

    override fun onMessage(message: Message, pattern: ByteArray?) {
        val channel = String(message.channel, StandardCharsets.UTF_8)
        val eventId = channel.substringAfter("musicroom:event:", "")
        if (eventId.isBlank()) return

        subscriptions[eventId]?.forEach { session ->
            if (session.isOpen) {
                try {
                    session.sendMessage(TextMessage(String(message.body, StandardCharsets.UTF_8)))
                } catch (_: Exception) {
                    sessionEvents.remove(session)?.forEach { subscribedEvent ->
                        subscriptions[subscribedEvent]?.remove(session)
                    }
                }
            }
        }
    }
}

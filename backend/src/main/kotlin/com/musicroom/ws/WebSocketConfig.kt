package com.musicroom.ws

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.listener.PatternTopic
import org.springframework.data.redis.listener.RedisMessageListenerContainer
import org.springframework.web.socket.config.annotation.EnableWebSocket
import org.springframework.web.socket.config.annotation.WebSocketConfigurer
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry

@Configuration
@EnableWebSocket
class WebSocketConfig(
    private val ticketService: WsTicketService,
    private val objectMapper: ObjectMapper,
) : WebSocketConfigurer {
    private val eventWebSocketHandler = EventWebSocketHandler(ticketService, objectMapper)

    override fun registerWebSocketHandlers(registry: WebSocketHandlerRegistry) {
        registry.addHandler(eventWebSocketHandler, "/ws")
            .setAllowedOrigins("*")
    }

    @Bean
    fun eventWebSocketHandler(): EventWebSocketHandler = eventWebSocketHandler

    @Bean
    fun redisMessageListenerContainer(
        connectionFactory: RedisConnectionFactory,
    ): RedisMessageListenerContainer =
        RedisMessageListenerContainer().apply {
            setConnectionFactory(connectionFactory)
            addMessageListener(
                eventWebSocketHandler,
                PatternTopic("musicroom:event:*"),
            )
            addMessageListener(
                eventWebSocketHandler,
                PatternTopic("musicroom:playlist:*"),
            )
            addMessageListener(
                eventWebSocketHandler,
                PatternTopic("musicroom:device:*"),
            )
        }
}

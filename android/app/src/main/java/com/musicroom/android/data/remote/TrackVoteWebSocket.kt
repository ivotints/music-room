package com.musicroom.android.data.remote

import com.musicroom.android.data.local.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class TrackVoteWebSocket(
    private val settings: SettingsStore,
    private val repository: TrackVoteRepository,
    private val client: OkHttpClient,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val json = Json { ignoreUnknownKeys = true }
    private var socket: WebSocket? = null
    private var activeEventId: String? = null
    private var activeOnQueue: ((EventQueueResponse) -> Unit)? = null
    private var reconnectJob: Job? = null
    private var reconnectDelayMs = 1_000L

    suspend fun connect(
        eventId: String,
        onQueue: (EventQueueResponse) -> Unit,
    ) {
        disconnect()
        activeEventId = eventId
        activeOnQueue = onQueue
        reconnectDelayMs = 1_000L
        connectInternal(eventId, onQueue)
    }

    private suspend fun connectInternal(
        eventId: String,
        onQueue: (EventQueueResponse) -> Unit,
    ) {
        val ticket = repository.createWsTicket().ticket
        val base = settings.backendUrl.first().toHttpUrlOrNull()
            ?: throw IllegalStateException("Invalid backend URL")
        val url = base.newBuilder()
            .addPathSegment("ws")
            .addQueryParameter("ticket", ticket)
            .build()

        socket = client.newWebSocket(
            Request.Builder().url(url).build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    reconnectDelayMs = 1_000L
                    val subscribe = """
                        {
                          "type": "subscribe.event",
                          "payload": {"eventId": "$eventId"}
                        }
                    """.trimIndent()
                    webSocket.send(subscribe)
                    scope.launch {
                        try {
                            onQueue(repository.getQueue(eventId))
                        } catch (_: Exception) {
                            // The REST queue load in the ViewModel remains the fallback.
                        }
                    }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val root = try {
                        json.parseToJsonElement(text).jsonObject
                    } catch (_: Exception) {
                        return
                    }
                    if (
                        root["type"]?.jsonPrimitive?.content != "event.queue.updated"
                    ) {
                        return
                    }
                    val payload = root["payload"] ?: return
                    val queue = try {
                        json.decodeFromJsonElement(EventQueueResponse.serializer(), payload)
                    } catch (_: Exception) {
                        return
                    }
                    scope.launch {
                        onQueue(queue)
                    }
                }

                override fun onFailure(
                    webSocket: WebSocket,
                    t: Throwable,
                    response: Response?,
                ) {
                    scheduleReconnect()
                }

                override fun onClosed(
                    webSocket: WebSocket,
                    code: Int,
                    reason: String,
                ) {
                    scheduleReconnect()
                }
            },
        )
    }

    private fun scheduleReconnect() {
        val eventId = activeEventId ?: return
        val onQueue = activeOnQueue ?: return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(reconnectDelayMs)
            reconnectDelayMs = (reconnectDelayMs * 2).coerceAtMost(30_000L)
            try {
                connectInternal(eventId, onQueue)
            } catch (_: Exception) {
                scheduleReconnect()
            }
        }
    }

    fun disconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
        socket?.close(1000, "Stopped")
        socket = null
        activeEventId = null
        activeOnQueue = null
    }
}

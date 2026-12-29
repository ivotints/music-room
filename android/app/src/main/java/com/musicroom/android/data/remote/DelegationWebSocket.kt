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

class DelegationWebSocket(
    private val settings: SettingsStore,
    private val delegationRepository: DelegationRepository,
    private val ticketRepository: TrackVoteRepository,
    private val client: OkHttpClient,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val json = Json { ignoreUnknownKeys = true }
    private var socket: WebSocket? = null
    private var activeDeviceId: String? = null
    private var activeOnState: ((String, DevicePlaybackStateResponse) -> Unit)? = null
    private var reconnectJob: Job? = null
    private var reconnectDelayMs = 1_000L

    suspend fun connect(
        deviceId: String,
        onEvent: (action: String, state: DevicePlaybackStateResponse) -> Unit,
    ) {
        disconnect()
        activeDeviceId = deviceId
        activeOnState = onEvent
        reconnectDelayMs = 1_000L
        connectInternal(deviceId, onEvent)
    }

    private suspend fun connectInternal(
        deviceId: String,
        onEvent: (action: String, state: DevicePlaybackStateResponse) -> Unit,
    ) {
        val ticket = ticketRepository.createWsTicket().ticket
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
                    webSocket.send(
                        """{"type":"subscribe.device","payload":{"deviceId":"$deviceId"}}""",
                    )
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val root = try {
                        json.parseToJsonElement(text).jsonObject
                    } catch (_: Exception) {
                        return
                    }
                    val type = root["type"]?.jsonPrimitive?.content ?: return
                    if (type != "device.command" && type != "device.state") return
                    val payload = root["payload"]?.jsonObject ?: return
                    val action = payload["action"]?.jsonPrimitive?.content ?: "STATE"
                    val stateElement = payload["state"] ?: return
                    val state = try {
                        json.decodeFromJsonElement(
                            DevicePlaybackStateResponse.serializer(),
                            stateElement,
                        )
                    } catch (_: Exception) {
                        return
                    }
                    scope.launch {
                        onEvent(action, state)
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    scheduleReconnect()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    scheduleReconnect()
                }
            },
        )
    }

    private fun scheduleReconnect() {
        val deviceId = activeDeviceId ?: return
        val onEvent = activeOnState ?: return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(reconnectDelayMs)
            reconnectDelayMs = (reconnectDelayMs * 2).coerceAtMost(15_000L)
            try {
                val fresh = delegationRepository.getState(deviceId)
                onEvent("STATE", fresh)
                connectInternal(deviceId, onEvent)
            } catch (_: Exception) {
                scheduleReconnect()
            }
        }
    }

    fun disconnect() {
        activeDeviceId = null
        activeOnState = null
        reconnectJob?.cancel()
        reconnectJob = null
        socket?.close(1000, "closed")
        socket = null
    }
}

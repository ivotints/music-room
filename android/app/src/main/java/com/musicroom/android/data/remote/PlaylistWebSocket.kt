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

class PlaylistWebSocket(
    private val settings: SettingsStore,
    private val playlistRepository: PlaylistRepository,
    private val ticketRepository: TrackVoteRepository,
    private val client: OkHttpClient,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val json = Json { ignoreUnknownKeys = true }
    private var socket: WebSocket? = null
    private var activePlaylistId: String? = null
    private var activeOnPlaylist: ((PlaylistResponse) -> Unit)? = null
    private var reconnectJob: Job? = null
    private var reconnectDelayMs = 1_000L

    suspend fun connect(
        playlistId: String,
        onPlaylist: (PlaylistResponse) -> Unit,
    ) {
        disconnect()
        activePlaylistId = playlistId
        activeOnPlaylist = onPlaylist
        reconnectDelayMs = 1_000L
        connectInternal(playlistId, onPlaylist)
    }

    private suspend fun connectInternal(
        playlistId: String,
        onPlaylist: (PlaylistResponse) -> Unit,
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
                        """
                            {
                              "type": "subscribe.playlist",
                              "payload": {"playlistId": "$playlistId"}
                            }
                        """.trimIndent(),
                    )
                    scope.launch {
                        try {
                            onPlaylist(playlistRepository.get(playlistId))
                        } catch (_: Exception) {
                            // REST loading in the ViewModel remains the fallback.
                        }
                    }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val root = try {
                        json.parseToJsonElement(text).jsonObject
                    } catch (_: Exception) {
                        return
                    }
                    val type = root["type"]?.jsonPrimitive?.content.orEmpty()
                    if (!type.startsWith("playlist.")) return
                    val playlistElement = root["payload"]
                        ?.jsonObject
                        ?.get("playlist")
                        ?: return
                    val playlist = try {
                        json.decodeFromJsonElement(PlaylistResponse.serializer(), playlistElement)
                    } catch (_: Exception) {
                        return
                    }
                    scope.launch { onPlaylist(playlist) }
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
        val playlistId = activePlaylistId ?: return
        val onPlaylist = activeOnPlaylist ?: return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(reconnectDelayMs)
            reconnectDelayMs = (reconnectDelayMs * 2).coerceAtMost(30_000L)
            try {
                connectInternal(playlistId, onPlaylist)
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
        activePlaylistId = null
        activeOnPlaylist = null
    }
}

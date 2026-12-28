package com.musicroom.ws

data class WsTicketRequest(
    val deviceId: String? = null,
)

data class WsTicketResponse(
    val ticket: String,
    val expiresInSeconds: Long = 30,
)

data class WsTicketData(
    val userId: String,
    val deviceId: String?,
)

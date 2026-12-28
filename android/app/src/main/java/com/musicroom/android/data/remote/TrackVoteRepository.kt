package com.musicroom.android.data.remote

class TrackVoteRepository(
    private val api: TrackVoteApi,
) {
    suspend fun listTracks(query: String?): List<TrackResponse> =
        api.listTracks(query)

    suspend fun listEvents(): List<EventResponse> =
        api.listEvents()

    suspend fun createEvent(
        title: String,
        trackIds: List<String>,
    ): EventResponse =
        api.createEvent(
            EventCreateRequest(
                title = title.trim(),
                trackIds = trackIds,
            ),
        )

    suspend fun getQueue(eventId: String): EventQueueResponse =
        api.getQueue(eventId)

    suspend fun vote(eventId: String, trackId: String): EventQueueResponse =
        api.vote(eventId, trackId, VoteRequest())

    suspend fun unvote(eventId: String, trackId: String): EventQueueResponse =
        api.unvote(eventId, trackId)

    suspend fun createWsTicket(): WsTicketResponse =
        api.createWsTicket(WsTicketRequest())
}

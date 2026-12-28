package com.musicroom.android.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
enum class EventVisibility { PUBLIC, PRIVATE }

@Serializable
enum class VoteLicense { EVERYONE, INVITED, GEO }

@Serializable
data class TrackResponse(
    val id: String,
    val title: String,
    val artist: String,
    val mediaPath: String,
    val durationMs: Long? = null,
    val license: String,
    val sourceUrl: String? = null,
    val createdAt: String,
)

@Serializable
data class EventCreateRequest(
    val title: String,
    val visibility: EventVisibility = EventVisibility.PUBLIC,
    val voteLicense: VoteLicense = VoteLicense.EVERYONE,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Int? = null,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val trackIds: List<String>,
)

@Serializable
data class EventResponse(
    val id: String,
    val ownerId: String,
    val title: String,
    val visibility: EventVisibility,
    val voteLicense: VoteLicense,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Int? = null,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class VoteRequest(
    val latitude: Double? = null,
    val longitude: Double? = null,
)

@Serializable
data class QueueItemResponse(
    val track: TrackResponse,
    val position: Int,
    val voteCount: Long,
    val votedByMe: Boolean,
)

@Serializable
data class EventQueueResponse(
    val eventId: String,
    val items: List<QueueItemResponse>,
)

@Serializable
data class WsTicketRequest(val deviceId: String? = null)

@Serializable
data class WsTicketResponse(
    val ticket: String,
    val expiresInSeconds: Long,
)

interface TrackVoteApi {
    @GET("api/v1/tracks")
    suspend fun listTracks(@Query("q") query: String? = null): List<TrackResponse>

    @GET("api/v1/events")
    suspend fun listEvents(): List<EventResponse>

    @POST("api/v1/events")
    suspend fun createEvent(@Body request: EventCreateRequest): EventResponse

    @GET("api/v1/events/{id}/queue")
    suspend fun getQueue(@Path("id") eventId: String): EventQueueResponse

    @POST("api/v1/events/{id}/vote/{trackId}")
    suspend fun vote(
        @Path("id") eventId: String,
        @Path("trackId") trackId: String,
        @Body request: VoteRequest,
    ): EventQueueResponse

    @DELETE("api/v1/events/{id}/vote/{trackId}")
    suspend fun unvote(
        @Path("id") eventId: String,
        @Path("trackId") trackId: String,
    ): EventQueueResponse

    @POST("api/v1/ws-ticket")
    suspend fun createWsTicket(
        @Body request: WsTicketRequest,
    ): WsTicketResponse
}

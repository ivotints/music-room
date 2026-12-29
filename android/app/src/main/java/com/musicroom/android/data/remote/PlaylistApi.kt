package com.musicroom.android.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class PlaylistCreateRequest(
    val title: String,
    val visibility: String = "PUBLIC",
    val editLicense: String = "EVERYONE",
)

@Serializable
data class PlaylistUpdateRequest(
    val title: String,
    val visibility: String? = null,
    val editLicense: String? = null,
    val version: Long,
)

@Serializable
data class PlaylistTrackAddRequest(
    val trackId: String,
    val beforeTrackId: String? = null,
    val afterTrackId: String? = null,
    val version: Long,
)

@Serializable
data class PlaylistTrackMoveRequest(
    val beforeTrackId: String? = null,
    val afterTrackId: String? = null,
    val version: Long,
)

@Serializable
data class PlaylistTrackResponse(
    val track: TrackResponse,
    val position: Double,
    val addedBy: String,
    val createdAt: String,
)

@Serializable
data class PlaylistResponse(
    val id: String,
    val ownerId: String,
    val title: String,
    val visibility: String = "PUBLIC",
    val editLicense: String = "EVERYONE",
    val invitedUserIds: List<String> = emptyList(),
    val version: Long,
    val tracks: List<PlaylistTrackResponse>,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class PlaylistConflictResponse(
    val code: String,
    val message: String,
    val playlist: PlaylistResponse,
)

interface PlaylistApi {
    @GET("api/v1/playlists")
    suspend fun list(): List<PlaylistResponse>

    @POST("api/v1/playlists")
    suspend fun create(@Body request: PlaylistCreateRequest): PlaylistResponse

    @GET("api/v1/playlists/{id}")
    suspend fun get(@Path("id") playlistId: String): PlaylistResponse

    @PATCH("api/v1/playlists/{id}")
    suspend fun update(
        @Path("id") playlistId: String,
        @Body request: PlaylistUpdateRequest,
    ): PlaylistResponse

    @DELETE("api/v1/playlists/{id}")
    suspend fun delete(
        @Path("id") playlistId: String,
        @Query("version") version: Long,
    )

    @POST("api/v1/playlists/{id}/tracks")
    suspend fun addTrack(
        @Path("id") playlistId: String,
        @Body request: PlaylistTrackAddRequest,
    ): PlaylistResponse

    @DELETE("api/v1/playlists/{id}/tracks/{trackId}")
    suspend fun removeTrack(
        @Path("id") playlistId: String,
        @Path("trackId") trackId: String,
        @Query("version") version: Long,
    ): PlaylistResponse

    @PUT("api/v1/playlists/{id}/tracks/{trackId}/position")
    suspend fun moveTrack(
        @Path("id") playlistId: String,
        @Path("trackId") trackId: String,
        @Body request: PlaylistTrackMoveRequest,
    ): PlaylistResponse

    @POST("api/v1/playlists/{id}/invite/{userId}")
    suspend fun invite(
        @Path("id") playlistId: String,
        @Path("userId") userId: String,
    ): PlaylistResponse

    @DELETE("api/v1/playlists/{id}/invite/{userId}")
    suspend fun uninvite(
        @Path("id") playlistId: String,
        @Path("userId") userId: String,
    ): PlaylistResponse
}

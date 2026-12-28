package com.musicroom.android.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

@Serializable
enum class FriendshipStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
}

@Serializable
data class FriendUserResponse(
    val id: String,
    val displayName: String,
    val avatarUrl: String? = null,
)

@Serializable
data class FriendshipResponse(
    val id: String,
    val status: FriendshipStatus,
    val requester: FriendUserResponse,
    val addressee: FriendUserResponse,
    val createdAt: String,
    val updatedAt: String,
)

interface FriendsApi {
    @GET("api/v1/friends")
    suspend fun listFriends(): List<FriendshipResponse>

    @GET("api/v1/friends/requests")
    suspend fun listRequests(): List<FriendshipResponse>

    @POST("api/v1/friends/requests/{userId}")
    suspend fun sendRequest(
        @Path("userId") userId: String,
    ): FriendshipResponse

    @POST("api/v1/friends/requests/{friendshipId}/accept")
    suspend fun acceptRequest(
        @Path("friendshipId") friendshipId: String,
    ): FriendshipResponse

    @POST("api/v1/friends/requests/{friendshipId}/reject")
    suspend fun rejectRequest(
        @Path("friendshipId") friendshipId: String,
    ): FriendshipResponse

    @DELETE("api/v1/friends/{userId}")
    suspend fun removeFriend(
        @Path("userId") userId: String,
    )
}

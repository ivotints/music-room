package com.musicroom.android.data.remote

import com.musicroom.android.data.local.TokenStore

class FriendsRepository(
    private val api: FriendsApi,
    private val tokens: TokenStore,
) {
    suspend fun currentUserId(): String? = tokens.userId()

    suspend fun listFriends(): List<FriendshipResponse> = api.listFriends()

    suspend fun listRequests(): List<FriendshipResponse> = api.listRequests()

    suspend fun sendRequest(userId: String): FriendshipResponse =
        api.sendRequest(userId)

    suspend fun acceptRequest(friendshipId: String): FriendshipResponse =
        api.acceptRequest(friendshipId)

    suspend fun rejectRequest(friendshipId: String): FriendshipResponse =
        api.rejectRequest(friendshipId)

    suspend fun removeFriend(userId: String) {
        api.removeFriend(userId)
    }
}

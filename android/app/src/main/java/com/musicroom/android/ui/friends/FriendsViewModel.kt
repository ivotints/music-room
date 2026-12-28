package com.musicroom.android.ui.friends

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicroom.android.data.remote.FriendUserResponse
import com.musicroom.android.data.remote.FriendsRepository
import kotlinx.coroutines.launch

data class FriendsUiState(
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val targetUserId: String = "",
    val friends: List<FriendUserResponse> = emptyList(),
    val requests: List<FriendRequestUi> = emptyList(),
    val error: String = "",
    val message: String = "",
)

data class FriendRequestUi(
    val friendshipId: String,
    val requester: FriendUserResponse,
)

class FriendsViewModel(private val repository: FriendsRepository) : ViewModel() {
    var state by mutableStateOf(FriendsUiState())
        private set

    init {
        load()
    }

    fun onTargetUserIdChange(value: String) {
        state = state.copy(targetUserId = value, error = "", message = "")
    }

    fun load() {
        viewModelScope.launch {
            state = state.copy(isLoading = true, error = "", message = "")
            try {
                val currentUserId = repository.currentUserId()
                val friendships = repository.listFriends()
                val friendUsers = friendships.mapNotNull { friendship ->
                    when (currentUserId) {
                        friendship.requester.id -> friendship.addressee
                        friendship.addressee.id -> friendship.requester
                        else -> null
                    }
                }
                val requests = repository.listRequests().map {
                    FriendRequestUi(
                        friendshipId = it.id,
                        requester = it.requester,
                    )
                }
                state = state.copy(
                    isLoading = false,
                    friends = friendUsers,
                    requests = requests,
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isLoading = false,
                    error = exception.message ?: "Unable to load friends",
                )
            }
        }
    }

    fun sendRequest() {
        val targetUserId = state.targetUserId.trim()
        if (targetUserId.isBlank()) {
            state = state.copy(error = "Enter a target user ID")
            return
        }

        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                repository.sendRequest(targetUserId)
                state = state.copy(
                    isWorking = false,
                    targetUserId = "",
                    message = "Friend request sent",
                )
                load()
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = exception.message ?: "Unable to send friend request",
                )
            }
        }
    }

    fun acceptRequest(friendshipId: String) {
        runRequestAction(friendshipId, "Friend request accepted") {
            repository.acceptRequest(friendshipId)
        }
    }

    fun rejectRequest(friendshipId: String) {
        runRequestAction(friendshipId, "Friend request rejected") {
            repository.rejectRequest(friendshipId)
        }
    }

    fun removeFriend(userId: String) {
        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                repository.removeFriend(userId)
                state = state.copy(
                    isWorking = false,
                    message = "Friend removed",
                )
                load()
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = exception.message ?: "Unable to remove friend",
                )
            }
        }
    }

    private fun runRequestAction(
        friendshipId: String,
        successMessage: String,
        action: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                action()
                state = state.copy(
                    isWorking = false,
                    message = successMessage,
                )
                load()
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = exception.message ?: "Unable to update friend request",
                )
            }
        }
    }
}

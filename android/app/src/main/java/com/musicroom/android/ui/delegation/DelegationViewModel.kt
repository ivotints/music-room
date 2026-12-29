package com.musicroom.android.ui.delegation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicroom.android.data.remote.DelegatedDeviceResponse
import com.musicroom.android.data.remote.DelegationRepository
import com.musicroom.android.data.remote.DelegationWebSocket
import com.musicroom.android.data.remote.DeviceDelegationResponse
import com.musicroom.android.data.remote.DevicePlaybackStateResponse
import com.musicroom.android.data.remote.DeviceResponse
import com.musicroom.android.data.remote.DevicesRepository
import com.musicroom.android.data.remote.FriendUserResponse
import com.musicroom.android.data.remote.FriendsRepository
import com.musicroom.android.data.remote.ProfileRepository
import com.musicroom.android.data.remote.TrackResponse
import com.musicroom.android.data.remote.TrackVoteRepository
import com.musicroom.android.data.remote.friendlyApiError
import com.musicroom.android.player.PlayerRepository
import com.musicroom.android.player.TrackCatalog
import kotlinx.coroutines.launch

data class DelegationUiState(
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val myDevices: List<DeviceResponse> = emptyList(),
    val selectedMyDeviceId: String? = null,
    val deviceDelegations: List<DeviceDelegationResponse> = emptyList(),
    val friends: List<FriendUserResponse> = emptyList(),
    val delegatedToMe: List<DelegatedDeviceResponse> = emptyList(),
    val selectedRemoteDeviceId: String? = null,
    val remoteState: DevicePlaybackStateResponse? = null,
    val listeningDeviceId: String? = null,
    val tracks: List<TrackResponse> = emptyList(),
    val error: String = "",
    val message: String = "",
)

class DelegationViewModel(
    private val delegationRepository: DelegationRepository,
    private val devicesRepository: DevicesRepository,
    private val friendsRepository: FriendsRepository,
    private val profileRepository: ProfileRepository,
    private val trackRepository: TrackVoteRepository,
    private val playerRepository: PlayerRepository,
    private val webSocket: DelegationWebSocket,
) : ViewModel() {
    var state by mutableStateOf(DelegationUiState())
        private set

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            state = state.copy(isLoading = true, error = "", message = "")
            try {
                val me = profileRepository.getProfile()
                val myDevices = devicesRepository.list()
                val friendships = friendsRepository.listFriends()
                val friends = friendships.map { friendship ->
                    if (friendship.requester.id == me.id) friendship.addressee else friendship.requester
                }
                val delegatedToMe = delegationRepository.listDelegatedToMe()
                val tracks = trackRepository.listTracks(null)

                val selectedMyDeviceId = state.selectedMyDeviceId
                    ?.takeIf { id -> myDevices.any { it.id == id } }
                    ?: myDevices.firstOrNull()?.id
                val delegations = if (selectedMyDeviceId != null) {
                    delegationRepository.listDeviceDelegations(selectedMyDeviceId)
                } else {
                    emptyList()
                }

                state = state.copy(
                    isLoading = false,
                    myDevices = myDevices,
                    selectedMyDeviceId = selectedMyDeviceId,
                    deviceDelegations = delegations,
                    friends = friends,
                    delegatedToMe = delegatedToMe,
                    tracks = tracks,
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isLoading = false,
                    error = friendlyApiError(exception, "load delegation data"),
                )
            }
        }
    }

    fun selectMyDevice(deviceId: String) {
        viewModelScope.launch {
            state = state.copy(isWorking = true, selectedMyDeviceId = deviceId, error = "", message = "")
            try {
                val delegations = delegationRepository.listDeviceDelegations(deviceId)
                state = state.copy(isWorking = false, deviceDelegations = delegations)
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = friendlyApiError(exception, "load device delegations"),
                )
            }
        }
    }

    fun grantFriend(friendUserId: String) {
        val deviceId = state.selectedMyDeviceId ?: return
        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                val updated = delegationRepository.grant(deviceId, friendUserId)
                state = state.copy(
                    isWorking = false,
                    deviceDelegations = updated,
                    message = "Control granted",
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = friendlyApiError(exception, "grant control"),
                )
            }
        }
    }

    fun revokeFriend(friendUserId: String) {
        val deviceId = state.selectedMyDeviceId ?: return
        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                val updated = delegationRepository.revoke(deviceId, friendUserId)
                state = state.copy(
                    isWorking = false,
                    deviceDelegations = updated,
                    message = "Control revoked",
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = friendlyApiError(exception, "revoke control"),
                )
            }
        }
    }

    fun toggleListenAsOwnerDevice() {
        val deviceId = state.selectedMyDeviceId ?: return
        if (state.listeningDeviceId == deviceId) {
            webSocket.disconnect()
            state = state.copy(listeningDeviceId = null, message = "Stopped listening for remote commands")
            return
        }
        viewModelScope.launch {
            try {
                webSocket.connect(deviceId) { action, remoteState ->
                    viewModelScope.launch {
                        applyRemoteCommandToLocalPlayer(action, remoteState)
                    }
                }
                state = state.copy(
                    listeningDeviceId = deviceId,
                    message = "Listening for friend commands on this device",
                )
            } catch (exception: Exception) {
                state = state.copy(error = friendlyApiError(exception, "listen for commands"))
            }
        }
    }

    fun selectRemoteDevice(deviceId: String) {
        viewModelScope.launch {
            state = state.copy(isWorking = true, selectedRemoteDeviceId = deviceId, error = "", message = "")
            try {
                val remoteState = delegationRepository.getState(deviceId)
                state = state.copy(isWorking = false, remoteState = remoteState)
                webSocket.connect(deviceId) { _, updated ->
                    if (state.selectedRemoteDeviceId == updated.deviceId) {
                        state = state.copy(remoteState = updated)
                    }
                }
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = friendlyApiError(exception, "connect to remote device"),
                )
            }
        }
    }

    fun sendRemoteCommand(action: String, trackId: String? = null, positionMs: Long? = null) {
        val deviceId = state.selectedRemoteDeviceId ?: return
        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                val updated = delegationRepository.sendCommand(deviceId, action, trackId, positionMs)
                state = state.copy(
                    isWorking = false,
                    remoteState = updated,
                    message = "Sent $action",
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = friendlyApiError(exception, "send command"),
                )
            }
        }
    }

    private suspend fun applyRemoteCommandToLocalPlayer(
        action: String,
        remoteState: DevicePlaybackStateResponse,
    ) {
        val trackDto = remoteState.currentTrack
        val catalogTrack = trackDto?.let { dto ->
            TrackCatalog.tracks.firstOrNull {
                dto.mediaPath.endsWith(it.filename) || it.title.equals(dto.title, ignoreCase = true)
            }
        }
        when (action) {
            "SET_TRACK", "NEXT", "PREVIOUS" -> {
                if (catalogTrack != null) {
                    playerRepository.play(catalogTrack)
                }
            }
            "PLAY" -> {
                if (playerRepository.state.value.currentTrack == null && catalogTrack != null) {
                    playerRepository.play(catalogTrack)
                } else if (!playerRepository.state.value.isPlaying) {
                    playerRepository.togglePlayPause()
                }
            }
            "PAUSE" -> {
                if (playerRepository.state.value.isPlaying) {
                    playerRepository.togglePlayPause()
                }
            }
            "SEEK" -> {
                playerRepository.seekTo(remoteState.positionMs)
            }
        }
    }

    override fun onCleared() {
        webSocket.disconnect()
        super.onCleared()
    }
}

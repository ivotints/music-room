package com.musicroom.android.ui.playlist

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicroom.android.data.remote.PlaylistConflictException
import com.musicroom.android.data.remote.PlaylistResponse
import com.musicroom.android.data.remote.PlaylistRepository
import com.musicroom.android.data.remote.PlaylistWebSocket
import com.musicroom.android.data.remote.TrackResponse
import com.musicroom.android.data.remote.TrackVoteRepository
import com.musicroom.android.data.remote.friendlyApiError
import kotlinx.coroutines.launch

data class PlaylistUiState(
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val query: String = "",
    val newPlaylistTitle: String = "",
    val newVisibility: String = "PUBLIC",
    val newEditLicense: String = "EVERYONE",
    val playlistTitle: String = "",
    val inviteUserId: String = "",
    val playlists: List<PlaylistResponse> = emptyList(),
    val tracks: List<TrackResponse> = emptyList(),
    val selectedPlaylistId: String? = null,
    val playlist: PlaylistResponse? = null,
    val error: String = "",
    val message: String = "",
)

class PlaylistViewModel(
    private val repository: PlaylistRepository,
    private val trackRepository: TrackVoteRepository,
    private val webSocket: PlaylistWebSocket,
) : ViewModel() {
    var state by mutableStateOf(PlaylistUiState())
        private set

    init {
        load()
    }

    fun onQueryChange(value: String) {
        state = state.copy(query = value, error = "", message = "")
    }

    fun onNewPlaylistTitleChange(value: String) {
        state = state.copy(newPlaylistTitle = value, error = "", message = "")
    }

    fun onPlaylistTitleChange(value: String) {
        state = state.copy(playlistTitle = value, error = "", message = "")
    }

    fun onNewVisibilityChange(value: String) {
        state = state.copy(newVisibility = value, error = "", message = "")
    }

    fun onNewEditLicenseChange(value: String) {
        state = state.copy(newEditLicense = value, error = "", message = "")
    }

    fun onInviteUserIdChange(value: String) {
        state = state.copy(inviteUserId = value, error = "", message = "")
    }

    fun load() {
        viewModelScope.launch {
            state = state.copy(isLoading = true, error = "", message = "")
            try {
                val playlists = repository.list()
                val tracks = trackRepository.listTracks(
                    state.query.trim().ifBlank { null },
                )
                state = state.copy(
                    isLoading = false,
                    playlists = playlists,
                    tracks = tracks,
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isLoading = false,
                    error = friendlyApiError(exception, "load playlists"),
                )
            }
        }
    }

    fun createPlaylist() {
        val title = state.newPlaylistTitle.trim()
        if (title.isBlank()) {
            state = state.copy(error = "Enter a playlist title")
            return
        }
        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                val playlist = repository.create(
                    title = title,
                    visibility = state.newVisibility,
                    editLicense = state.newEditLicense,
                )
                state = state.copy(
                    isWorking = false,
                    newPlaylistTitle = "",
                    playlists = listOf(playlist) + state.playlists,
                    selectedPlaylistId = playlist.id,
                    playlist = playlist,
                    playlistTitle = playlist.title,
                    message = "Playlist created",
                )
                connect(playlist.id)
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = friendlyApiError(exception, "create playlist"),
                )
            }
        }
    }

    fun selectPlaylist(playlistId: String) {
        viewModelScope.launch {
            state = state.copy(
                isWorking = true,
                selectedPlaylistId = playlistId,
                error = "",
                message = "",
            )
            try {
                val playlist = repository.get(playlistId)
                applyPlaylist(playlist)
                connect(playlistId)
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = friendlyApiError(exception, "load playlist"),
                )
            }
        }
    }

    fun renamePlaylist() {
        val playlist = state.playlist ?: return
        val title = state.playlistTitle.trim()
        if (title.isBlank()) {
            state = state.copy(error = "Enter a playlist title")
            return
        }
        runAction("Playlist renamed") {
            repository.update(
                playlistId = playlist.id,
                title = title,
                visibility = playlist.visibility,
                editLicense = playlist.editLicense,
                version = playlist.version,
            )
        }
    }

    fun toggleVisibility() {
        val playlist = state.playlist ?: return
        val next = if (playlist.visibility == "PUBLIC") "PRIVATE" else "PUBLIC"
        runAction("Visibility set to $next") {
            repository.update(
                playlistId = playlist.id,
                title = playlist.title,
                visibility = next,
                editLicense = playlist.editLicense,
                version = playlist.version,
            )
        }
    }

    fun toggleEditLicense() {
        val playlist = state.playlist ?: return
        val next = if (playlist.editLicense == "EVERYONE") "INVITED" else "EVERYONE"
        runAction("Edit license set to $next") {
            repository.update(
                playlistId = playlist.id,
                title = playlist.title,
                visibility = playlist.visibility,
                editLicense = next,
                version = playlist.version,
            )
        }
    }

    fun inviteUser() {
        val playlist = state.playlist ?: return
        val userId = state.inviteUserId.trim()
        if (userId.isBlank()) {
            state = state.copy(error = "Enter user ID to invite")
            return
        }
        runAction("User invited") {
            val updated = repository.invite(playlist.id, userId)
            state = state.copy(inviteUserId = "")
            updated
        }
    }

    fun deletePlaylist() {
        val playlist = state.playlist ?: return
        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                repository.delete(playlist.id, playlist.version)
                webSocket.disconnect()
                state = state.copy(
                    isWorking = false,
                    playlists = state.playlists.filterNot { it.id == playlist.id },
                    selectedPlaylistId = null,
                    playlist = null,
                    playlistTitle = "",
                    message = "Playlist deleted",
                )
            } catch (exception: Exception) {
                handleException(exception, "delete playlist")
            }
        }
    }

    fun addTrack(trackId: String) {
        val playlist = state.playlist ?: return
        runAction("Track added") {
            repository.addTrack(playlist.id, trackId, playlist.version)
        }
    }

    fun removeTrack(trackId: String) {
        val playlist = state.playlist ?: return
        runAction("Track removed") {
            repository.removeTrack(playlist.id, trackId, playlist.version)
        }
    }

    fun moveUp(trackId: String) {
        val playlist = state.playlist ?: return
        val index = playlist.tracks.indexOfFirst { it.track.id == trackId }
        if (index <= 0) return
        runAction("Track moved") {
            repository.moveTrack(
                playlist.id,
                trackId,
                beforeTrackId = playlist.tracks[index - 1].track.id,
                afterTrackId = null,
                version = playlist.version,
            )
        }
    }

    fun moveDown(trackId: String) {
        val playlist = state.playlist ?: return
        val index = playlist.tracks.indexOfFirst { it.track.id == trackId }
        if (index < 0 || index >= playlist.tracks.lastIndex) return
        runAction("Track moved") {
            repository.moveTrack(
                playlist.id,
                trackId,
                beforeTrackId = null,
                afterTrackId = playlist.tracks[index + 1].track.id,
                version = playlist.version,
            )
        }
    }

    private fun runAction(
        successMessage: String,
        action: suspend () -> PlaylistResponse,
    ) {
        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                applyPlaylist(action())
                state = state.copy(isWorking = false, message = successMessage)
            } catch (exception: Exception) {
                handleException(exception, "update playlist")
            }
        }
    }

    private fun handleException(exception: Exception, operation: String) {
        if (exception is PlaylistConflictException) {
            applyPlaylist(exception.playlist)
            state = state.copy(
                isWorking = false,
                error = "Playlist changed. The latest version is shown.",
            )
        } else {
            state = state.copy(
                isWorking = false,
                error = friendlyApiError(exception, operation),
            )
        }
    }

    private fun applyPlaylist(playlist: PlaylistResponse) {
        state = state.copy(
            isWorking = false,
            selectedPlaylistId = playlist.id,
            playlist = playlist,
            playlistTitle = playlist.title,
            playlists = state.playlists.map {
                if (it.id == playlist.id) playlist else it
            }.ifEmpty { listOf(playlist) },
        )
    }

    private fun connect(playlistId: String) {
        viewModelScope.launch {
            try {
                webSocket.connect(playlistId) { playlist ->
                    if (state.selectedPlaylistId == playlist.id) {
                        applyPlaylist(playlist)
                    }
                }
            } catch (exception: Exception) {
                state = state.copy(
                    error = friendlyApiError(exception, "connect to live updates"),
                )
            }
        }
    }

    override fun onCleared() {
        webSocket.disconnect()
        super.onCleared()
    }
}

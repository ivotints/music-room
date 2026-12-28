package com.musicroom.android.ui.vote

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicroom.android.data.remote.EventResponse
import com.musicroom.android.data.remote.QueueItemResponse
import com.musicroom.android.data.remote.TrackResponse
import com.musicroom.android.data.remote.TrackVoteRepository
import com.musicroom.android.data.remote.TrackVoteWebSocket
import com.musicroom.android.data.remote.friendlyApiError
import kotlinx.coroutines.launch

data class TrackVoteUiState(
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val query: String = "",
    val eventTitle: String = "",
    val tracks: List<TrackResponse> = emptyList(),
    val events: List<EventResponse> = emptyList(),
    val selectedEventId: String? = null,
    val queue: List<QueueItemResponse> = emptyList(),
    val error: String = "",
    val message: String = "",
)

class TrackVoteViewModel(
    private val repository: TrackVoteRepository,
    private val webSocket: TrackVoteWebSocket,
) : ViewModel() {
    var state by mutableStateOf(TrackVoteUiState())
        private set

    init {
        load()
    }

    fun onQueryChange(value: String) {
        state = state.copy(query = value, error = "", message = "")
    }

    fun onEventTitleChange(value: String) {
        state = state.copy(eventTitle = value, error = "", message = "")
    }

    fun load() {
        viewModelScope.launch {
            state = state.copy(isLoading = true, error = "", message = "")
            try {
                val tracks = repository.listTracks(state.query.trim().ifBlank { null })
                val events = repository.listEvents()
                state = state.copy(
                    isLoading = false,
                    tracks = tracks,
                    events = events,
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isLoading = false,
                    error = friendlyApiError(exception, "load Track Vote"),
                )
            }
        }
    }

    fun createEvent() {
        val title = state.eventTitle.trim()
        if (title.isBlank()) {
            state = state.copy(error = "Enter an event title")
            return
        }

        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                val trackIds = state.tracks.map(TrackResponse::id)
                val event = repository.createEvent(title, trackIds)
                state = state.copy(
                    isWorking = false,
                    eventTitle = "",
                    selectedEventId = event.id,
                    message = "Event created",
                )
                connectWebSocket(event.id)
                loadEvent(event.id)
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = friendlyApiError(exception, "create event"),
                )
            }
        }
    }

    fun selectEvent(eventId: String) {
        connectWebSocket(eventId)
        loadEvent(eventId)
    }

    fun vote(trackId: String) {
        val eventId = state.selectedEventId ?: return
        runQueueAction("Vote added") {
            repository.vote(eventId, trackId)
        }
    }

    fun unvote(trackId: String) {
        val eventId = state.selectedEventId ?: return
        runQueueAction("Vote removed") {
            repository.unvote(eventId, trackId)
        }
    }

    private fun loadEvent(eventId: String) {
        viewModelScope.launch {
            state = state.copy(
                isWorking = true,
                selectedEventId = eventId,
                error = "",
                message = "",
            )
            try {
                val queue = repository.getQueue(eventId)
                state = state.copy(
                    isWorking = false,
                    queue = queue.items,
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = friendlyApiError(exception, "load event queue"),
                )
            }

        }
    }

    private fun connectWebSocket(eventId: String) {
        viewModelScope.launch {
            try {
                webSocket.connect(eventId) { queue ->
                    state = state.copy(
                        queue = queue.items,
                        message = "Queue updated",
                    )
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

    private fun runQueueAction(
        successMessage: String,
        action: suspend () -> com.musicroom.android.data.remote.EventQueueResponse,
    ) {
        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                val queue = action()
                state = state.copy(
                    isWorking = false,
                    queue = queue.items,
                    message = successMessage,
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = friendlyApiError(exception, "update vote"),
                )
            }
        }
    }
}

package com.musicroom.android.player

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlayerState(
    val isReady: Boolean = false,
    val isPlaying: Boolean = false,
    val currentTrack: Track? = null,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
)

class PlayerRepository(
    private val context: Context,
    private val urlResolver: MediaUrlResolver,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var positionJob: Job? = null

    init {
        val token = SessionToken(
            context,
            ComponentName(context, MusicPlayerService::class.java),
        )
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                controller = future.get()
                controller?.addListener(controllerListener)
                _state.value = _state.value.copy(isReady = true)
                updatePlayerState()
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    suspend fun play(track: Track) {
        val items = TrackCatalog.tracks.map { catalogTrack ->
            MediaItem.Builder()
                .setUri(urlResolver.resolve(catalogTrack.filename))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(catalogTrack.title)
                        .setArtist(catalogTrack.artist)
                        .build(),
                )
                .build()
        }
        val trackIndex = TrackCatalog.tracks.indexOf(track)
        controller?.setMediaItems(items, trackIndex, 0)
        controller?.prepare()
        controller?.play()
        _state.value = _state.value.copy(currentTrack = track)
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0))
    }

    fun next() {
        controller?.seekToNext()
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    private val controllerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.value = _state.value.copy(isPlaying = isPlaying)
            if (isPlaying) startPositionUpdates() else positionJob?.cancel()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            updatePlayerState()
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            val title = mediaMetadata.title?.toString()
            val track = TrackCatalog.tracks.firstOrNull { it.title == title }
            _state.value = _state.value.copy(currentTrack = track)
        }
    }

    private fun updatePlayerState() {
        val player = controller ?: return
        _state.value = _state.value.copy(
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0),
            durationMs = player.duration.coerceAtLeast(0),
        )
    }

    private fun startPositionUpdates() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (true) {
                updatePlayerState()
                delay(500)
            }
        }
    }
}

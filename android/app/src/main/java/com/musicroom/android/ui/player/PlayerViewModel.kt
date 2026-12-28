package com.musicroom.android.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicroom.android.player.PlayerRepository
import com.musicroom.android.player.Track
import kotlinx.coroutines.launch

class PlayerViewModel(private val repository: PlayerRepository) : ViewModel() {
    val state = repository.state

    fun play(track: Track) {
        viewModelScope.launch {
            repository.play(track)
        }
    }

    fun togglePlayPause() {
        repository.togglePlayPause()
    }

    fun seekTo(positionMs: Long) {
        repository.seekTo(positionMs)
    }

    fun next() {
        repository.next()
    }

    fun previous() {
        repository.previous()
    }
}

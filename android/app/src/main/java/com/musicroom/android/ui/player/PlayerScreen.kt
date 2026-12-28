package com.musicroom.android.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.musicroom.android.player.Track
import com.musicroom.android.player.TrackCatalog
import org.koin.androidx.compose.koinViewModel

@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel = koinViewModel(),
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Music Player", style = MaterialTheme.typography.headlineMedium)

            val currentTrack = state.currentTrack
            Text(
                currentTrack?.let { "${it.title} — ${it.artist}" }
                    ?: "No track selected",
                style = MaterialTheme.typography.titleMedium,
            )

            if (state.durationMs > 0) {
                Slider(
                    value = state.positionMs.coerceAtMost(state.durationMs).toFloat(),
                    onValueChange = { viewModel.seekTo(it.toLong()) },
                    valueRange = 0f..state.durationMs.toFloat(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = viewModel::previous,
                    enabled = state.isReady,
                ) {
                    Text("Previous")
                }
                Button(
                    onClick = viewModel::togglePlayPause,
                    enabled = state.isReady && state.currentTrack != null,
                ) {
                    Text(if (state.isPlaying) "Pause" else "Play")
                }
                OutlinedButton(
                    onClick = viewModel::next,
                    enabled = state.isReady,
                ) {
                    Text("Next")
                }
            }

            Text("Tracks", style = MaterialTheme.typography.titleMedium)
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(TrackCatalog.tracks, key = { it.filename }) { track ->
                    TrackCard(
                        track = track,
                        isCurrent = track.filename == currentTrack?.filename,
                        onPlay = { viewModel.play(track) },
                    )
                }
            }

            OutlinedButton(onClick = onBack) {
                Text("Back")
            }
        }
    }
}

@Composable
private fun TrackCard(
    track: Track,
    isCurrent: Boolean,
    onPlay: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium)
                Text(track.artist)
            }
            Button(onClick = onPlay) {
                Text(if (isCurrent) "Restart" else "Play")
            }
        }
    }
}

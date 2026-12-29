package com.musicroom.android.ui.playlist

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.musicroom.android.data.remote.PlaylistResponse
import com.musicroom.android.data.remote.PlaylistTrackResponse
import com.musicroom.android.data.remote.TrackResponse
import org.koin.androidx.compose.koinViewModel

@Composable
fun PlaylistScreen(
    viewModel: PlaylistViewModel = koinViewModel(),
    onBack: () -> Unit,
) {
    val state = viewModel.state

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Playlist Editor", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = state.newPlaylistTitle,
                onValueChange = viewModel::onNewPlaylistTitleChange,
                label = { Text("New playlist title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.onNewVisibilityChange(
                            if (state.newVisibility == "PUBLIC") "PRIVATE" else "PUBLIC",
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Visibility: ${state.newVisibility}")
                }
                OutlinedButton(
                    onClick = {
                        viewModel.onNewEditLicenseChange(
                            if (state.newEditLicense == "EVERYONE") "INVITED" else "EVERYONE",
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Edit: ${state.newEditLicense}")
                }
            }
            Button(
                onClick = viewModel::createPlaylist,
                enabled = !state.isWorking,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Create playlist")
            }

            if (state.error.isNotBlank()) {
                Text(state.error, color = MaterialTheme.colorScheme.error)
            }
            if (state.message.isNotBlank()) {
                Text(state.message)
            }

            if (state.isLoading) {
                CircularProgressIndicator()
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text("My playlists", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.playlists.isEmpty()) {
                        item { Text("No playlists") }
                    } else {
                        items(state.playlists, key = { it.id }) { playlist ->
                            PlaylistCard(
                                playlist = playlist,
                                selected = playlist.id == state.selectedPlaylistId,
                                onSelect = { viewModel.selectPlaylist(playlist.id) },
                            )
                        }
                    }

                    val playlist = state.playlist
                    if (playlist != null) {
                        item {
                            Text("Selected playlist", style = MaterialTheme.typography.titleMedium)
                        }
                        item {
                            OutlinedTextField(
                                value = state.playlistTitle,
                                onValueChange = viewModel::onPlaylistTitleChange,
                                label = { Text("Playlist title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = viewModel::renamePlaylist,
                                    enabled = !state.isWorking,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Rename")
                                }
                                OutlinedButton(
                                    onClick = viewModel::deletePlaylist,
                                    enabled = !state.isWorking,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Delete")
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = viewModel::toggleVisibility,
                                    enabled = !state.isWorking,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Visibility: ${playlist.visibility}")
                                }
                                OutlinedButton(
                                    onClick = viewModel::toggleEditLicense,
                                    enabled = !state.isWorking,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Edit: ${playlist.editLicense}")
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = state.inviteUserId,
                                    onValueChange = viewModel::onInviteUserIdChange,
                                    label = { Text("Invite user ID (${playlist.invitedUserIds.size} invited)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(
                                    onClick = viewModel::inviteUser,
                                    enabled = !state.isWorking,
                                ) {
                                    Text("Invite")
                                }
                            }
                        }
                        items(
                            playlist.tracks,
                            key = { "playlist-track:${it.track.id}" },
                        ) { item ->
                            PlaylistTrackCard(
                                item = item,
                                canMoveUp = playlist.tracks.first().track.id != item.track.id,
                                canMoveDown = playlist.tracks.last().track.id != item.track.id,
                                onRemove = { viewModel.removeTrack(item.track.id) },
                                onMoveUp = { viewModel.moveUp(item.track.id) },
                                onMoveDown = { viewModel.moveDown(item.track.id) },
                            )
                        }
                    }

                    item {
                        Text("Available tracks", style = MaterialTheme.typography.titleMedium)
                    }
                    item {
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = viewModel::onQueryChange,
                            label = { Text("Search tracks") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item {
                        OutlinedButton(
                            onClick = viewModel::load,
                            enabled = !state.isWorking,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Search")
                        }
                    }
                    items(
                        state.tracks,
                        key = { "available-track:${it.id}" },
                    ) { track ->
                        AvailableTrackCard(
                            track = track,
                            enabled = state.playlist != null && !state.isWorking,
                            onAdd = { viewModel.addTrack(track.id) },
                        )
                    }
                }
            }

            OutlinedButton(onClick = onBack) {
                Text("Back")
            }
        }
    }
}

@Composable
private fun PlaylistCard(
    playlist: PlaylistResponse,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist.title, style = MaterialTheme.typography.titleMedium)
                Text("${playlist.tracks.size} tracks")
            }
            Button(onClick = onSelect) {
                Text(if (selected) "Selected" else "Open")
            }
        }
    }
}

@Composable
private fun PlaylistTrackCard(
    item: PlaylistTrackResponse,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(item.track.title, style = MaterialTheme.typography.titleMedium)
            Text(item.track.artist)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onMoveUp, enabled = canMoveUp) {
                    Text("Up")
                }
                OutlinedButton(onClick = onMoveDown, enabled = canMoveDown) {
                    Text("Down")
                }
                OutlinedButton(onClick = onRemove) {
                    Text("Remove")
                }
            }
        }
    }
}

@Composable
private fun AvailableTrackCard(
    track: TrackResponse,
    enabled: Boolean,
    onAdd: () -> Unit,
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
            Button(onClick = onAdd, enabled = enabled) {
                Text("Add")
            }
        }
    }
}

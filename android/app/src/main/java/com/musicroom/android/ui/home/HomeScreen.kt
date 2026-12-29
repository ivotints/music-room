package com.musicroom.android.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.musicroom.android.ui.auth.AuthViewModel

@Composable
fun HomeScreen(
    viewModel: AuthViewModel,
    onProfile: () -> Unit,
    onFriends: () -> Unit,
    onDevices: () -> Unit,
    onPlayer: () -> Unit,
    onTrackVote: () -> Unit,
    onPlaylist: () -> Unit,
    onDelegation: () -> Unit,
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
            Text("You are signed in to Music Room", style = MaterialTheme.typography.headlineMedium)
            if (state.error.isNotBlank()) {
                Text(state.error, color = MaterialTheme.colorScheme.error)
            }
            if (state.isLoading) {
                CircularProgressIndicator()
            } else {
                Button(onClick = onProfile) {
                    Text("Profile")
                }
                Button(onClick = onFriends) {
                    Text("Friends")
                }
                Button(onClick = onDevices) {
                    Text("Devices")
                }
                Button(onClick = onPlayer) {
                    Text("Music Player")
                }
                Button(onClick = onTrackVote) {
                    Text("Track Vote")
                }
                Button(onClick = onPlaylist) {
                    Text("Playlist Editor")
                }
                Button(onClick = onDelegation) {
                    Text("Control Delegation")
                }
                Button(onClick = viewModel::logout) {
                    Text("Sign out")
                }
            }
        }
    }
}

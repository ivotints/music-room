package com.musicroom.android.ui.delegation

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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.koin.androidx.compose.koinViewModel

@Composable
fun DelegationScreen(
    viewModel: DelegationViewModel = koinViewModel(),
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
            Text("Music Control Delegation", style = MaterialTheme.typography.headlineMedium)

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
                        Text("My Devices (Grant / Revoke)", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.myDevices.isEmpty()) {
                        item { Text("Register a device in Devices screen first") }
                    } else {
                        items(state.myDevices, key = { "my:${it.id}" }) { device ->
                            val selected = device.id == state.selectedMyDeviceId
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text("${device.name} (${device.platform})", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { viewModel.selectMyDevice(device.id) }) {
                                            Text(if (selected) "Selected" else "Manage")
                                        }
                                        if (selected) {
                                            Button(onClick = viewModel::toggleListenAsOwnerDevice) {
                                                Text(
                                                    if (state.listeningDeviceId == device.id) {
                                                        "Stop Listening"
                                                    } else {
                                                        "Listen on Device"
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (state.selectedMyDeviceId != null) {
                            item {
                                Text("Friends Access", style = MaterialTheme.typography.titleSmall)
                            }
                            if (state.friends.isEmpty()) {
                                item { Text("Add friends first to delegate control") }
                            } else {
                                items(state.friends, key = { "friend:${it.id}" }) { friend ->
                                    val isDelegated = state.deviceDelegations.any {
                                        it.delegateUserId == friend.id
                                    }
                                    Card(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(friend.displayName)
                                            if (isDelegated) {
                                                OutlinedButton(
                                                    onClick = { viewModel.revokeFriend(friend.id) },
                                                    enabled = !state.isWorking,
                                                ) {
                                                    Text("Revoke")
                                                }
                                            } else {
                                                Button(
                                                    onClick = { viewModel.grantFriend(friend.id) },
                                                    enabled = !state.isWorking,
                                                ) {
                                                    Text("Grant")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Delegated to Me (Remote Control)", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.delegatedToMe.isEmpty()) {
                        item { Text("No friends have delegated a device to you yet") }
                    } else {
                        items(state.delegatedToMe, key = { "remote:${it.deviceId}" }) { remote ->
                            val selected = remote.deviceId == state.selectedRemoteDeviceId
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        "${remote.deviceName} (${remote.ownerDisplayName})",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    OutlinedButton(onClick = { viewModel.selectRemoteDevice(remote.deviceId) }) {
                                        Text(if (selected) "Controlling" else "Control Device")
                                    }
                                }
                            }
                        }
                    }

                    val remoteState = state.remoteState
                    if (remoteState != null) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("Remote: ${remoteState.deviceName}", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Track: ${remoteState.currentTrack?.title ?: "None"} | " +
                                            if (remoteState.isPlaying) "Playing" else "Paused",
                                    )
                                    Text("Position: ${remoteState.positionMs / 1000}s")
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { viewModel.sendRemoteCommand("PREVIOUS") }) {
                                            Text("Prev")
                                        }
                                        Button(
                                            onClick = {
                                                viewModel.sendRemoteCommand(
                                                    if (remoteState.isPlaying) "PAUSE" else "PLAY",
                                                )
                                            },
                                        ) {
                                            Text(if (remoteState.isPlaying) "Pause" else "Play")
                                        }
                                        Button(onClick = { viewModel.sendRemoteCommand("NEXT") }) {
                                            Text("Next")
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.sendRemoteCommand(
                                                    "SEEK",
                                                    positionMs = (remoteState.positionMs - 10_000L).coerceAtLeast(0L),
                                                )
                                            },
                                        ) {
                                            Text("-10s")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.sendRemoteCommand(
                                                    "SEEK",
                                                    positionMs = remoteState.positionMs + 10_000L,
                                                )
                                            },
                                        ) {
                                            Text("+10s")
                                        }
                                    }
                                }
                            }
                        }

                        items(state.tracks, key = { "remote-track:${it.id}" }) { track ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(track.title, style = MaterialTheme.typography.titleSmall)
                                        Text(track.artist, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Button(
                                        onClick = { viewModel.sendRemoteCommand("SET_TRACK", trackId = track.id) },
                                        enabled = !state.isWorking,
                                    ) {
                                        Text("Play")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(onClick = onBack) {
                Text("Back")
            }
        }
    }
}

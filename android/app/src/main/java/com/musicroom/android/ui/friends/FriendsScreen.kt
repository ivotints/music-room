package com.musicroom.android.ui.friends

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
import com.musicroom.android.data.remote.FriendUserResponse
import org.koin.androidx.compose.koinViewModel

@Composable
fun FriendsScreen(
    viewModel: FriendsViewModel = koinViewModel(),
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
            Text("Friends", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = state.targetUserId,
                onValueChange = viewModel::onTargetUserIdChange,
                label = { Text("Target user ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = viewModel::sendRequest,
                enabled = !state.isWorking,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Send friend request")
            }

            if (state.error.isNotBlank()) {
                Text(state.error, color = MaterialTheme.colorScheme.error)
            }
            if (state.message.isNotBlank()) {
                Text(state.message)
            }

            if (state.isLoading || state.isWorking) {
                CircularProgressIndicator()
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text("Incoming requests", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.requests.isEmpty()) {
                        item { Text("No incoming requests") }
                    } else {
                        items(state.requests, key = { it.friendshipId }) { request ->
                            RequestCard(
                                request = request,
                                onAccept = { viewModel.acceptRequest(request.friendshipId) },
                                onReject = { viewModel.rejectRequest(request.friendshipId) },
                            )
                        }
                    }

                    item {
                        Text("Accepted friends", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.friends.isEmpty()) {
                        item { Text("No accepted friends") }
                    } else {
                        items(state.friends, key = { it.id }) { friend ->
                            FriendCard(
                                friend = friend,
                                onRemove = { viewModel.removeFriend(friend.id) },
                            )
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

@Composable
private fun RequestCard(
    request: FriendRequestUi,
    onAccept: () -> Unit,
    onReject: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(request.requester.displayName, style = MaterialTheme.typography.titleMedium)
            Text(request.requester.id)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAccept) { Text("Accept") }
                OutlinedButton(onClick = onReject) { Text("Reject") }
            }
        }
    }
}

@Composable
private fun FriendCard(
    friend: FriendUserResponse,
    onRemove: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(friend.displayName, style = MaterialTheme.typography.titleMedium)
            Text(friend.id)
            OutlinedButton(onClick = onRemove) { Text("Remove") }
        }
    }
}

package com.musicroom.android.ui.vote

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
import com.musicroom.android.data.remote.EventResponse
import com.musicroom.android.data.remote.QueueItemResponse
import org.koin.androidx.compose.koinViewModel

@Composable
fun TrackVoteScreen(
    viewModel: TrackVoteViewModel = koinViewModel(),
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
            Text("Track Vote", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                label = { Text("Search tracks") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = viewModel::load,
                enabled = !state.isWorking,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Search")
            }

            OutlinedTextField(
                value = state.eventTitle,
                onValueChange = viewModel::onEventTitleChange,
                label = { Text("New event title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = viewModel::createEvent,
                enabled = !state.isWorking,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Create event with current tracks")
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
                        Text("Events", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.events.isEmpty()) {
                        item { Text("No events") }
                    } else {
                        items(state.events, key = { it.id }) { event ->
                            EventCard(
                                event = event,
                                selected = event.id == state.selectedEventId,
                                onSelect = { viewModel.selectEvent(event.id) },
                            )
                        }
                    }

                    item {
                        Text("Queue", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.queue.isEmpty()) {
                        item { Text("Select an event to view its queue") }
                    } else {
                        items(state.queue, key = { it.track.id }) { item ->
                            QueueCard(
                                item = item,
                                onVote = { viewModel.vote(item.track.id) },
                                onUnvote = { viewModel.unvote(item.track.id) },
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
private fun EventCard(
    event: EventResponse,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(event.title, style = MaterialTheme.typography.titleMedium)
                Text("${event.visibility} / ${event.voteLicense}")
            }
            Button(onClick = onSelect) {
                Text(if (selected) "Selected" else "Open")
            }
        }
    }
}

@Composable
private fun QueueCard(
    item: QueueItemResponse,
    onVote: () -> Unit,
    onUnvote: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(item.track.title, style = MaterialTheme.typography.titleMedium)
            Text(item.track.artist)
            Text("Votes: ${item.voteCount}")
            if (item.votedByMe) {
                OutlinedButton(onClick = onUnvote) { Text("Remove vote") }
            } else {
                Button(onClick = onVote) { Text("Vote") }
            }
        }
    }
}

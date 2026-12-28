package com.musicroom.android.ui.devices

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.musicroom.android.data.remote.DeviceResponse
import org.koin.androidx.compose.koinViewModel

@Composable
fun DevicesScreen(
    viewModel: DevicesViewModel = koinViewModel(),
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
            Text("Devices", style = MaterialTheme.typography.headlineMedium)
            Button(
                onClick = viewModel::registerCurrentDevice,
                enabled = !state.isWorking,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Register current device")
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
                    if (state.devices.isEmpty()) {
                        item { Text("No devices registered") }
                    } else {
                        items(state.devices, key = { it.id }) { device ->
                            DeviceCard(
                                device = device,
                                onUpdate = viewModel::update,
                                onDelete = viewModel::delete,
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
private fun DeviceCard(
    device: DeviceResponse,
    onUpdate: (DeviceResponse, String, String?) -> Unit,
    onDelete: (String) -> Unit,
) {
    var name by remember(device.id) { mutableStateOf(device.name) }
    var appVersion by remember(device.id) {
        mutableStateOf(device.appVersion.orEmpty())
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(device.platform, style = MaterialTheme.typography.titleMedium)
            Text("ID: ${device.clientDeviceId}")
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Device name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = appVersion,
                onValueChange = { appVersion = it },
                label = { Text("App version") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onUpdate(device, name, appVersion) }) {
                    Text("Save")
                }
                OutlinedButton(onClick = { onDelete(device.id) }) {
                    Text("Delete")
                }
            }
        }
    }
}

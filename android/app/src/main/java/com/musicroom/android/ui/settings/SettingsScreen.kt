package com.musicroom.android.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.musicroom.android.data.local.SettingsStore
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = koinViewModel(),
    onBack: () -> Unit = {},
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Настройки", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(
                value = viewModel.url,
                onValueChange = viewModel::onUrlChange,
                label = { Text("Backend URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ viewModel.onUrlChange(SettingsStore.EMULATOR_URL) }) { Text("Emulator") }
                OutlinedButton({ viewModel.onUrlChange(SettingsStore.PHONE_URL) }) { Text("Phone") }
            }
            Button(onClick = viewModel::save) { Text("Сохранить") }
            Text(viewModel.message)
            OutlinedButton(onClick = onBack) { Text("Назад") }
        }
    }
}
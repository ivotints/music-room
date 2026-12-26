package com.musicroom.android.ui.settings

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicroom.android.data.local.SettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class SettingsViewModel(private val store: SettingsStore) : ViewModel() {
    var url by mutableStateOf("")
        private set
    var message by mutableStateOf("")
        private set

    init {
        viewModelScope.launch { url = store.backendUrl.first() }
    }

    fun onUrlChange(value: String) {
        url = value
        message = ""
    }

    fun save() {
        val value = url.trim()
        if (value.toHttpUrlOrNull() == null) {
            message = "Неверный адрес"
            return
        }
        viewModelScope.launch {
            store.saveBackendUrl(value)
            message = "Сохранено"
        }
    }
}
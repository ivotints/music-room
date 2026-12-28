package com.musicroom.android.ui.devices

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicroom.android.data.remote.DeviceResponse
import com.musicroom.android.data.remote.DevicesRepository
import kotlinx.coroutines.launch

data class DevicesUiState(
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val devices: List<DeviceResponse> = emptyList(),
    val error: String = "",
    val message: String = "",
)

class DevicesViewModel(private val repository: DevicesRepository) : ViewModel() {
    var state by mutableStateOf(DevicesUiState())
        private set

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            state = state.copy(isLoading = true, error = "", message = "")
            try {
                val devices = repository.list()
                state = state.copy(isLoading = false, devices = devices)
            } catch (exception: Exception) {
                state = state.copy(
                    isLoading = false,
                    error = exception.message ?: "Unable to load devices",
                )
            }
        }
    }

    fun registerCurrentDevice() {
        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                repository.registerCurrentDevice()
                state = state.copy(
                    isWorking = false,
                    message = "Current device registered",
                )
                load()
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = exception.message ?: "Unable to register current device",
                )
            }
        }
    }

    fun update(device: DeviceResponse, name: String, appVersion: String?) {
        if (name.trim().isBlank()) {
            state = state.copy(error = "Device name is required")
            return
        }

        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                repository.update(device.id, name, appVersion)
                state = state.copy(
                    isWorking = false,
                    message = "Device updated",
                )
                load()
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = exception.message ?: "Unable to update device",
                )
            }
        }
    }

    fun delete(deviceId: String) {
        viewModelScope.launch {
            state = state.copy(isWorking = true, error = "", message = "")
            try {
                repository.delete(deviceId)
                state = state.copy(
                    isWorking = false,
                    message = "Device deleted",
                )
                load()
            } catch (exception: Exception) {
                state = state.copy(
                    isWorking = false,
                    error = exception.message ?: "Unable to delete device",
                )
            }
        }
    }
}

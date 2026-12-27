package com.musicroom.android.ui.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicroom.android.data.remote.ProfileRepository
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val displayName: String = "",
    val email: String = "",
    val publicBio: String = "",
    val avatarUrl: String = "",
    val friendsInfo: String = "",
    val privateInfo: String = "",
    val musicPreferences: String = "",
    val error: String = "",
    val message: String = "",
)

class ProfileViewModel(private val repository: ProfileRepository) : ViewModel() {
    var state by mutableStateOf(ProfileUiState())
        private set

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            state = state.copy(isLoading = true, error = "", message = "")
            try {
                val profile = repository.getProfile()
                state = state.copy(
                    isLoading = false,
                    displayName = profile.displayName,
                    email = profile.email,
                    publicBio = profile.publicBio.orEmpty(),
                    avatarUrl = profile.avatarUrl.orEmpty(),
                    friendsInfo = profile.friendsInfo.orEmpty(),
                    privateInfo = profile.privateInfo.orEmpty(),
                    musicPreferences = profile.musicPreferences.joinToString(", "),
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isLoading = false,
                    error = exception.message ?: "Unable to load profile",
                )
            }
        }
    }

    fun onDisplayNameChange(value: String) {
        state = state.copy(displayName = value, error = "", message = "")
    }

    fun onPublicBioChange(value: String) {
        state = state.copy(publicBio = value, error = "", message = "")
    }

    fun onAvatarUrlChange(value: String) {
        state = state.copy(avatarUrl = value, error = "", message = "")
    }

    fun onFriendsInfoChange(value: String) {
        state = state.copy(friendsInfo = value, error = "", message = "")
    }

    fun onPrivateInfoChange(value: String) {
        state = state.copy(privateInfo = value, error = "", message = "")
    }

    fun onMusicPreferencesChange(value: String) {
        state = state.copy(musicPreferences = value, error = "", message = "")
    }

    fun save() {
        if (state.displayName.trim().isBlank()) {
            state = state.copy(error = "Display name is required")
            return
        }

        viewModelScope.launch {
            state = state.copy(isSaving = true, error = "", message = "")
            try {
                val preferences = state.musicPreferences
                    .split(',')
                    .map(String::trim)
                    .filter(String::isNotBlank)
                    .distinct()
                repository.updateProfile(
                    displayName = state.displayName,
                    publicBio = state.publicBio,
                    avatarUrl = state.avatarUrl,
                    friendsInfo = state.friendsInfo,
                    privateInfo = state.privateInfo,
                    musicPreferences = preferences,
                )
                state = state.copy(
                    isSaving = false,
                    message = "Profile saved",
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isSaving = false,
                    error = exception.message ?: "Unable to save profile",
                )
            }
        }
    }
}

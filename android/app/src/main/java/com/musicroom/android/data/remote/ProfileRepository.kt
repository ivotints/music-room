package com.musicroom.android.data.remote

class ProfileRepository(private val api: ProfileApi) {
    suspend fun getProfile(): ProfileResponse = api.getProfile()

    suspend fun updateProfile(
        displayName: String,
        publicBio: String?,
        avatarUrl: String?,
        friendsInfo: String?,
        privateInfo: String?,
        musicPreferences: List<String>,
    ): ProfileResponse =
        api.updateProfile(
            ProfileUpdateRequest(
                displayName = displayName.trim(),
                publicBio = publicBio?.trim()?.ifBlank { null },
                avatarUrl = avatarUrl?.trim()?.ifBlank { null },
                friendsInfo = friendsInfo?.trim()?.ifBlank { null },
                privateInfo = privateInfo?.trim()?.ifBlank { null },
                musicPreferences = musicPreferences,
            ),
        )
}

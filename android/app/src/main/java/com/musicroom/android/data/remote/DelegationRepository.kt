package com.musicroom.android.data.remote

class DelegationRepository(
    private val api: DelegationApi,
) {
    suspend fun listDelegatedToMe(): List<DelegatedDeviceResponse> =
        api.listDelegatedToMe()

    suspend fun listDeviceDelegations(deviceId: String): List<DeviceDelegationResponse> =
        api.listDeviceDelegations(deviceId)

    suspend fun grant(deviceId: String, friendUserId: String): List<DeviceDelegationResponse> =
        api.grant(deviceId, friendUserId)

    suspend fun revoke(deviceId: String, friendUserId: String): List<DeviceDelegationResponse> =
        api.revoke(deviceId, friendUserId)

    suspend fun getState(deviceId: String): DevicePlaybackStateResponse =
        api.getState(deviceId)

    suspend fun sendCommand(
        deviceId: String,
        action: String,
        trackId: String? = null,
        positionMs: Long? = null,
    ): DevicePlaybackStateResponse =
        api.sendCommand(
            deviceId,
            PlaybackCommandRequest(
                action = action,
                trackId = trackId,
                positionMs = positionMs,
            ),
        )

    suspend fun updateState(
        deviceId: String,
        trackId: String?,
        isPlaying: Boolean,
        positionMs: Long,
    ): DevicePlaybackStateResponse =
        api.updateState(
            deviceId,
            PlaybackStateUpdateRequest(
                trackId = trackId,
                isPlaying = isPlaying,
                positionMs = positionMs,
            ),
        )
}

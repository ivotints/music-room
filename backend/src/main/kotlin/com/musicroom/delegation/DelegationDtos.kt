package com.musicroom.delegation

import com.musicroom.track.TrackResponse
import jakarta.validation.constraints.Min
import java.time.Instant
import java.util.UUID

enum class PlaybackAction {
    PLAY,
    PAUSE,
    SEEK,
    NEXT,
    PREVIOUS,
    SET_TRACK,
}

data class PlaybackCommandRequest(
    val action: PlaybackAction,
    val trackId: UUID? = null,
    @field:Min(0)
    val positionMs: Long? = null,
)

data class PlaybackStateUpdateRequest(
    val trackId: UUID? = null,
    val isPlaying: Boolean,
    @field:Min(0)
    val positionMs: Long,
)

data class DevicePlaybackStateResponse(
    val deviceId: UUID,
    val ownerId: UUID,
    val deviceName: String,
    val platform: String,
    val currentTrack: TrackResponse? = null,
    val isPlaying: Boolean,
    val positionMs: Long,
    val updatedBy: UUID? = null,
    val updatedAt: Instant,
)

data class DeviceDelegationResponse(
    val deviceId: UUID,
    val delegateUserId: UUID,
    val delegateEmail: String,
    val delegateDisplayName: String,
    val createdAt: Instant,
)

data class DelegatedDeviceResponse(
    val deviceId: UUID,
    val ownerId: UUID,
    val ownerDisplayName: String,
    val deviceName: String,
    val platform: String,
    val state: DevicePlaybackStateResponse,
)
